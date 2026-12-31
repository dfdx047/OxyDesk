// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.shizuku

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * Mantém um único processo shell persistente serializado em thread dedicada,
 * eliminando fork/exec repetido por comando em UID 2000.
 */
object PersistentShell {

    private val lock = Any()
    private val seq = AtomicLong(0L)
    private val readerExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "OxyPersistentShellReader").apply { isDaemon = true }
    }

    private var process: Process? = null
    private var writer: BufferedWriter? = null
    private var reader: BufferedReader? = null

    fun exec(command: String, timeoutMs: Long = 2500L): String {
        if (command.isBlank()) return ""
        synchronized(lock) {
            ensureAlive()
            val w = writer ?: return ""
            val r = reader ?: return ""
            val marker = "__OXY_DONE_${seq.incrementAndGet()}__"

            return runCatching {
                w.write(command)
                w.newLine()
                w.write("echo $marker")
                w.newLine()
                w.flush()

                val future = readerExecutor.submit<String> {
                    val sb = StringBuilder()
                    while (true) {
                        val line = r.readLine() ?: break
                        if (line == marker) break
                        if (sb.isNotEmpty()) sb.append('\n')
                        sb.append(line)
                    }
                    sb.toString()
                }
                future.get(timeoutMs, TimeUnit.MILLISECONDS)
            }.getOrElse {
                destroyInternal()
                ""
            }
        }
    }

    fun close() {
        synchronized(lock) {
            destroyInternal()
        }
    }

    private fun ensureAlive() {
        val p = process
        if (p != null && p.isAlive) return
        destroyInternal()
        runCatching {
            val proc = ProcessBuilder("sh")
                .redirectErrorStream(true)
                .start()
            process = proc
            writer = BufferedWriter(OutputStreamWriter(proc.outputStream))
            reader = BufferedReader(InputStreamReader(proc.inputStream))
        }
    }

    private fun destroyInternal() {
        runCatching { writer?.close() }
        runCatching { reader?.close() }
        runCatching { process?.destroyForcibly() }
        writer = null
        reader = null
        process = null
    }
}
