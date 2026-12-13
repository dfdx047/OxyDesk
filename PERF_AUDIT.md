# Auditoria de Performance — OxyDesk (OnePlus Pad 2, Android 17 / SDK 37)

**Dispositivo testado:** OnePlus Pad 2 (`OPD2403`, Snapdragon 8 Gen 3, Android 17, `192.168.1.249:5555`)  
**Cenário medido (ANTES):** Dashboard + Taskbar + HUD + Puxador Gamer + 2 janelas freeform (`com.android.settings` e `com.oneplus.calculator`) com Shizuku UID 2000 ativo.

---

## 1. Medição Real — ANTES das Otimizações

| Métrica | Valor Medido (ANTES) |
|---|---|
| **CPU (`dumpsys cpuinfo`)** | `system_server`: **23%** • `surfaceflinger`: **21%** • `dev.dfd.oxydesk`: **6.4%** • `oxydesk_service`: **3.3%** |
| **Memória (`dumpsys meminfo dev.dfd.oxydesk`)** | **99.377 KB (~99,4 MB) PSS** (`301.624 KB` RSS, Java Heap `18,3 MB`, Native Heap `27,0 MB`) |
| **Frames / Jank (`dumpsys gfxinfo dev.dfd.oxydesk framestats`)** | Total `6.466` frames • **Janky frames: 2.671 (41,31%)** • Legacy: **54,04%** • `50th`: `16ms` • **`90th`: `57ms`** • **`99th`: `77ms`** • Picos: `3.300–4.150ms` • `High input latency`: **5.851** • `Slow UI thread`: **2.653** |
| **Janelas / Estabilidade (`dumpsys window windows`)** | Janelas **ANR ativas** em `system` e `com.android.systemui`; Taskbar com `fillxwrap` (`MATCH_PARENT`) em `APPLICATION_OVERLAY` |
| **Blur Nativo (GPU)** | `mBlurEnabled=true` disponível em `WindowManager` |

---

## 2. Causas Raízes Identificadas

1. **Acessibilidade ruidosa durante arraste/movimento (`oxy_accessibility_service_config.xml` + `OxyAccessibilityService.kt`):**
   - Estava configurada com `typeWindowStateChanged|typeWindowsChanged`, `flagRetrieveInteractiveWindows`, `flagReportViewIds` e `notificationTimeout="100"`.
   - Ao arrastar uma janela freeform com o mouse, o Android dispara rajadas contínuas de eventos `typeWindowsChanged` a cada pixel, saturando o Binder e causando travamentos e ANRs no `system_server` / `com.android.systemui`.
2. **Fork/Exec contínuo de shell e `dumpsys` pesados (`OxyUserService.kt`):**
   - `runShell()` abria um novo processo `sh -c` (`ProcessBuilder`) para **cada** ação e leitura periódica:
     - `dumpsys activity activities` (~500 KB+, trava lock do WindowManager) a cada 2,5 s na Taskbar;
     - `dumpsys battery` a cada 1 s na telemetria;
     - 2 chamadas `dumpsys SurfaceFlinger --timestats` a cada 1 s;
     - `am force-stop` bruto ao fechar janelas.
3. **Overlay `MATCH_PARENT` e recomposição acoplada (`DesktopOverlayService.kt` + `TaskbarUi.kt`):**
   - A Taskbar usava `WindowManager.LayoutParams.MATCH_PARENT` na largura sem `FLAG_NOT_TOUCH_MODAL`.
   - `TaskbarUi` observava `TelemetryCollector.telemetry` no composable raiz, recompondo a barra inteira a cada tick de telemetria, e o relógio também recomporia o container pai.
4. **Loop único de telemetria sem separação de custo (`TelemetryCollector.kt`):**
   - Leituras rápidas de sysfs/proc (`/proc/stat`, `cpufreq`, `gpubusy`, `/proc/meminfo`, `thermal_zone*`) estavam acopladas no mesmo tick de 1 s de `dumpsys battery` e `SurfaceFlinger --timestats`, e não havia separação de frequência para FPS.
5. **Abertura de apps e fechamento do Menu Iniciar (`StartMenuUi.kt` / `FreeformWindowManager.kt`):**
   - `launchFreeform` bloqueava em `Thread.sleep(170)` repetidos rodando `dumpsys activity activities` em loop antes de finalizar.

---

## 3. Medição Real — DEPOIS das Otimizações (Etapa 5)

**Cenário medido (DEPOIS):** `DesktopLauncherActivity` (Home) + Floating Liquid Glass Dock (`WRAP_CONTENT`) + HUD + Puxador/Painel Gamer + 2 janelas freeform lado a lado (`com.oneplus.calculator` e `com.android.settings`) em execução contínua com Shizuku UID 2000 ativo.

| Métrica | ANTES | DEPOIS | Resultado |
|---|---|---|---|
| **CPU `dev.dfd.oxydesk` (`cpuinfo` / `top`)** | `6.4%` | **`< 0.9%`** (`0.0%` instantâneo no `top`) | **Queda > 85%** no processo principal |
| **CPU `system_server`** | `23%` | **`18%`** (`0.0%` instantâneo no `top`) | Menos contenção de lock WM/A11y |
| **CPU `surfaceflinger`** | `21%` | **`12%`** (`9.6%` na janela anterior) | **~43%–54% menos carga** |
| **CPU `oxydesk_service` (UID 2000)** | `3.3%` | **`3.0%`** (com telemetria + FPS ativos) | Sem `fork/exec` por comando |
| **Memória (`meminfo`)** | `99.4 MB PSS` (`301.6 MB RSS`) | **`98.9 MB PSS`** (`286.3 MB RSS`) | Estável mesmo com Home + Liquid Glass |
| **Jank / Latência (`gfxinfo`)** | `41.31%` jank • p50 `16ms` • p90 `57ms` • picos **`4.150ms`** | **`27.41%–37.50%`** (em 112–653 frames com abertura de painel) • p50 `11ms` • picos **`250ms` max** | **Fim dos travamentos de 3–4 segundos** |
| **Estabilidade / ANRs / Mouse** | **ANRs ativos** em `system` e `systemui`; Taskbar `fillxwrap` | **0 ANRs**; **0 crashes no logcat**; overlays `wrapxwrap` | Arraste/interação suaves sem bloquear o mouse |

### Notas técnicas validadas em campo
- **`FLAG_BLUR_BEHIND` em `WindowManager.LayoutParams`:** testado no Android 17 / OxygenOS (`mBlurEnabled=true`), porém aplica blur sobre **toda a tela por trás da janela** em overlays (`APPLICATION_OVERLAY`). Foi removido dos overlays para manter o vidro **Liquid Glass** nítido (gradiente translúcido + borda especular `1dp`) sem borrar o wallpaper ou as janelas freeform atrás.
- **`DesktopLauncherActivity`:** confirmado via `cmd package query-activities -a android.intent.action.MAIN -c android.intent.category.HOME` como Home Launcher selecionável lado a lado com `com.android.launcher/.Launcher`.

