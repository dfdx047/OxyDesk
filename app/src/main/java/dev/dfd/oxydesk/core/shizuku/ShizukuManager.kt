// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.DeadObjectException
import android.os.IBinder
import android.util.Log
import dev.dfd.oxydesk.BuildConfig
import dev.dfd.oxydesk.IOxyUserService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

enum class ShizukuStatus(val labelPtBr: String) {
    NOT_INSTALLED("Não instalado"),
    NOT_RUNNING("Serviço parado"),
    PERMISSION_REQUIRED("Aguardando permissão"),
    CONNECTING("Conectando..."),
    CONNECTED("Conectado (UID 2000)"),
}

object ShizukuManager {

    private const val TAG = "OxyDeskShizuku"
    private const val REQUEST_CODE_SHIZUKU = 1042
    private const val IPC_TIMEOUT_MS = 2500L

    private val _status = MutableStateFlow(ShizukuStatus.NOT_RUNNING)
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    @Volatile
    private var userService: IOxyUserService? = null

    @Volatile
    private var initialized = false

    @Volatile
    private var bindingInFlight = false

    private var appContext: Context? = null

    private val userServiceArgs by lazy {
        val ctx = requireNotNull(appContext)
        Shizuku.UserServiceArgs(ComponentName(ctx.packageName, OxyUserService::class.java.name))
            .daemon(false)
            .processNameSuffix("oxydesk_service")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            bindingInFlight = false
            userService = IOxyUserService.Stub.asInterface(service)
            _status.value = if (userService != null) ShizukuStatus.CONNECTED else ShizukuStatus.NOT_RUNNING
            Log.i(TAG, "OxyUserService conectado")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            bindingInFlight = false
            userService = null
            refreshStatus()
            Log.w(TAG, "OxyUserService desconectado")
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener { refreshStatus() }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        userService = null
        bindingInFlight = false
        refreshStatus()
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQUEST_CODE_SHIZUKU) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                bindServiceIfReady()
            } else {
                _status.value = ShizukuStatus.PERMISSION_REQUIRED
            }
        }
    }

    fun init(context: Context) {
        if (initialized) {
            refreshStatus()
            return
        }
        initialized = true
        appContext = context.applicationContext
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        refreshStatus()
    }

    fun refreshStatus() {
        val ctx = appContext ?: return
        if (!isShizukuInstalled(ctx)) {
            _status.value = ShizukuStatus.NOT_INSTALLED
            return
        }
        if (!Shizuku.pingBinder()) {
            _status.value = ShizukuStatus.NOT_RUNNING
            return
        }
        val granted = runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)
        if (!granted) {
            _status.value = ShizukuStatus.PERMISSION_REQUIRED
            return
        }
        if (userService?.asBinder()?.isBinderAlive == true) {
            _status.value = ShizukuStatus.CONNECTED
        } else {
            bindServiceIfReady()
        }
    }

    fun requestPermission() {
        val ctx = appContext ?: return
        if (!isShizukuInstalled(ctx) || !Shizuku.pingBinder()) {
            refreshStatus()
            return
        }
        val granted = runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)
        if (granted) {
            bindServiceIfReady()
        } else if (!Shizuku.isPreV11()) {
            runCatching { Shizuku.requestPermission(REQUEST_CODE_SHIZUKU) }
        }
    }

    private fun bindServiceIfReady() {
        if (bindingInFlight || userService?.asBinder()?.isBinderAlive == true) return
        if (!Shizuku.pingBinder()) {
            _status.value = ShizukuStatus.NOT_RUNNING
            return
        }
        bindingInFlight = true
        _status.value = ShizukuStatus.CONNECTING
        runCatching {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
        }.onFailure { err ->
            bindingInFlight = false
            Log.e(TAG, "Falha ao conectar UserService", err)
            _status.value = ShizukuStatus.NOT_RUNNING
        }
    }

    private fun isShizukuInstalled(context: Context): Boolean {
        val pm = context.packageManager
        return runCatching {
            pm.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        }.getOrElse {
            runCatching {
                pm.getPackageInfo("moe.shizuku.manager", 0)
                true
            }.getOrDefault(false)
        }
    }

    private suspend fun <T> withService(default: T, block: (IOxyUserService) -> T): T =
        withTimeoutOrNull(IPC_TIMEOUT_MS) {
            withContext(Dispatchers.IO) {
                val svc = userService ?: return@withContext default
                if (!svc.asBinder().isBinderAlive) {
                    userService = null
                    refreshStatus()
                    return@withContext default
                }
                runCatching { block(svc) }.getOrElse { err ->
                    Log.w(TAG, "Erro IPC no OxyUserService: ${err.message}")
                    if (err is DeadObjectException) {
                        userService = null
                        refreshStatus()
                    }
                    default
                }
            }
        } ?: default

    suspend fun launchFreeform(componentName: String, displayId: Int, bounds: Rect): Boolean =
        withService(false) { svc ->
            svc.launchFreeform(componentName, displayId, bounds.left, bounds.top, bounds.right, bounds.bottom)
        }

    suspend fun launchFullscreen(componentName: String, displayId: Int = 0): Boolean {
        val target = componentName.trim()
        if (target.isBlank()) return false
        val safeDisplay = displayId.coerceAtLeast(0)
        val quotedTarget = "'${target.replace("'", "'\"'\"'")}'"
        val cmd = if (target.contains('/')) {
            "am start --display $safeDisplay --windowingMode 1 -n $quotedTarget"
        } else {
            "am start --display $safeDisplay --windowingMode 1 -a android.intent.action.MAIN -c android.intent.category.LAUNCHER $quotedTarget"
        }
        val out = withService("") { svc -> svc.execCommand(cmd).orEmpty() }
        return out.isNotBlank() && (!out.contains("Error:") || out.contains("Warning: Activity not started"))
    }

    suspend fun resizeTask(taskId: Int, bounds: Rect): Boolean =
        withService(false) { svc ->
            svc.resizeTask(taskId, bounds.left, bounds.top, bounds.right, bounds.bottom)
        }

    suspend fun focusTask(taskId: Int, componentName: String): Boolean =
        withService(false) { svc ->
            svc.focusTask(taskId, componentName)
        }

    suspend fun minimizeTask(taskId: Int): Boolean =
        withService(false) { svc ->
            svc.minimizeTask(taskId)
        }

    suspend fun removeTask(taskId: Int): Boolean =
        withService(false) { svc ->
            svc.removeTask(taskId)
        }

    suspend fun getRunningTasksJson(): String =
        withService("[]") { svc ->
            svc.runningTasksJson ?: "[]"
        }

    suspend fun setTimestatsEnabled(enabled: Boolean) {
        withService(Unit) { svc ->
            svc.setTimestatsEnabled(enabled)
        }
    }

    suspend fun readFastHardwareTelemetryJson(): String =
        withService("") { svc ->
            svc.readFastHardwareTelemetryJson().orEmpty()
        }

    suspend fun readFpsTimestatsJson(foregroundPackage: String): String =
        withService("{}") { svc ->
            svc.readFpsTimestatsJson(foregroundPackage).orEmpty()
        }

    suspend fun setRefreshRate(displayId: Int, width: Int, height: Int, hz: Int): Boolean =
        withService(false) { svc ->
            svc.setRefreshRate(displayId, width, height, hz)
        }

    suspend fun getBrightnessPercent(displayId: Int): Int =
        withService(50) { svc ->
            svc.getBrightnessPercent(displayId)
        }

    suspend fun setBrightnessPercent(displayId: Int, percent: Int): Boolean =
        withService(false) { svc ->
            svc.setBrightnessPercent(displayId, percent)
        }

    suspend fun setGameMode(packageName: String, mode: String): Boolean =
        withService(false) { svc ->
            svc.setGameMode(packageName, mode)
        }
}
