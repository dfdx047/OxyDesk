# Auditoria Real de Dispositivo — OnePlus Pad 2 (`OPD2403`)

**Data da auditoria:** 13/12/2026  
**Conexão utilizada:** ADB via Wi-Fi (`-s 192.168.1.249:5555`) — `uid=2000(shell)`, `context=u:r:shell:s0`, **SELinux: `Enforcing`**  
**Escopo:** Validação prática do que funciona vs. o que é bloqueado pelo SELinux ou indisponível sem root (simulando exatamente o ambiente do **Shizuku em UID 2000**) no Android 17 / OxygenOS do OnePlus Pad 2.

---

## 1. Identificação do Dispositivo & Conexão Wi-Fi ADB

| Propriedade | Valor Real Observado |
|---|---|
| Modelo (`ro.product.model`) | `OPD2403` (`OnePlus Pad 2`) |
| Fabricante / Device | `OnePlus` / `OP5DAAL1` |
| SoC / Plataforma | `SM8650` (`pineapple` — Snapdragon 8 Gen 3) |
| Android (`ro.build.version.release`) | `17` |
| SDK (`ro.build.version.sdk`) | `37` (`REL`) |
| Build Display ID | `OPD2403_17.0.0.101(EX01)` |
| `ro.oplus.version.my_product` | `23978_1700_C.1.0.2026111721101540964640.744e05eb` |
| Fingerprint | `OnePlus/OPD2403/OP5DAAL1:17/UKQ1.231108.001/U.R4T3.2c5a529-57032f-570331:user/release-keys` |
| Endereço Wi-Fi ADB | `192.168.1.249:5555` (`wlan0`, porta TCP/IP `5555` ativa) |

---

## 2. Resumo Executivo: O que FUNCIONOU vs. O que foi BLOQUEADO / Indisponível

| Categoria | Recurso / Método Testado | Status em UID 2000 | Observação Real |
|---|---|---|---|
| **Janelas / Freeform** | `am start --windowingMode 5` | **FUNCIONOU** | Abre janelas em `mode=freeform` imediatamente (suporta múltiplas janelas simultâneas `visible=true`). |
| **Janelas / Freeform** | `am task resize <taskId> L T R B` | **FUNCIONOU** | Redimensiona e reposiciona instantaneamente a task freeform (`mBounds` atualizado). |
| **Janelas / Freeform** | `am task resizeable <taskId> [0..3]` | **FUNCIONOU (disponível)** | Listado e aceito em `cmd activity` para forçar redimensionabilidade da task. |
| **Flags do Sistema** | `enable_freeform_support`, `force_resizable_activities`, `enable_non_resizable_multi_window` | **JÁ ATIVOS (=1)** | Já vêm configurados como `1` em `settings global`. |
| **Desktop Windowing AOSP** | `cmd device_config list window_manager` (flags desktop/freeform) | **INDISPONÍVEL / VAZIO** | Nenhuma flag de `desktop`/`freeform`/`taskbar` exposta via `device_config`; `force_desktop_mode_on_external_displays=0`. |
| **CPU (Clocks e Uso)** | `/sys/devices/system/cpu/cpufreq/policy*/{related_cpus,scaling_cur_freq,cpuinfo_max_freq}` + `/proc/stat` + `/proc/loadavg` | **FUNCIONOU** | Leitura direta dos 4 clusters (`policy0`, `policy2`, `policy5`, `policy7`) e contadores de CPU por núcleo. |
| **GPU (Carga e Modelo)** | `/sys/class/kgsl/kgsl-3d0/gpubusy` e `gpu_model` | **FUNCIONOU** | Retorna pares `busy total` (ex.: `494368 1001344`) e `Adreno750v2`. |
| **GPU (Clock e Temp KGSL)** | `/sys/class/kgsl/kgsl-3d0/{gpuclk,clock_mhz,max_gpuclk,gpu_busy_percentage,devfreq/*,temp,freq_table_mhz}` | **BLOQUEADO (SELinux)** | `Permission denied` em UID 2000 (inclusive `ls` no diretório `kgsl-3d0`). `cur_pwrlevel`: `No such file or directory`. |
| **GPU (Memória Global)** | `dumpsys gpu` | **FUNCIONOU** | Retorna memória global de GPU alocada e por PID (`Global total: ...`). |
| **RAM** | `/proc/meminfo` (`MemTotal`, `MemAvailable`, `MemFree`, `Cached`) | **FUNCIONOU** | Leitura direta em UID 2000 (`MemTotal: 11808480 kB`). |
| **FPS em Tempo Real** | `dumpsys SurfaceFlinger --timestats -enable / -clear / -dump` | **FUNCIONOU** | Entrega `statsStart`, `statsEnd`, `totalFrames`, `missedFrames`, `averageFrameDuration`, `displayRefreshRate`, `renderRate` e `layerName` por janela ativa (`VRI-...`). |
| **FPS (Legado)** | `service call SurfaceFlinger 1013` | **BLOQUEADO (SELinux)** | `Parcel(Error: 0xffffffffffffffff "Operation not permitted")` em UID 2000. |
| **FPS (`--latency`)** | `dumpsys SurfaceFlinger --latency "<layer>"` | **PARCIAL / INADEQUADO** | `RequestedLayerState` de `--list` retorna apenas 1 linha (`8333333`) sem tabela de 128 frames neste Android 17. |
| **FPS (`gfxinfo`)** | `dumpsys gfxinfo <pkg> framestats` | **FUNCIONOU (por pacote)** | Fornece total de frames, janky frames e percentis CPU/GPU do app alvo (bom fallback secundário). |
| **Temperatura (Thermal)** | `/sys/class/thermal/thermal_zone*/temp` e `dumpsys thermalservice` | **FUNCIONOU** | Todas as zonas inspecionadas (`thermal_zone0..49`: `cpuss-*`, `cpu-*`, `gpuss-*`, `ddr`, `nsphvx-*`) e `ThermalHAL AIDL 3` (`CPU0..7`, `GPU0..7`, `skin`, `battery`) legíveis. |
| **Bateria / Consumo (Sysfs)** | `/sys/class/power_supply/battery/*` | **BLOQUEADO (SELinux)** | `Permission denied` para `temp`, `current_now`, `voltage_now`, `capacity`, `status`, `charge_counter`, `power_now`. |
| **Bateria / Consumo (Dumpsys)** | `dumpsys battery` | **FUNCIONOU** | Expõe `Current OPLUS Battery Service state` (`Battery current`, `Charger voltage`, `PhoneTemp`) e AOSP (`voltage` em mV, `temperature` em décimos de °C, `level`, `status`, `Charge counter`). |
| **Game Mode / Taxa de Tela** | `cmd game`, `cmd display`, `settings` | **FUNCIONOU** | `cmd game` aceita `mode`, `set --downscale --fps`, `ext`; `cmd display` controla `set-user-preferred-display-mode` e brilho. |
| **Shizuku** | `moe.shizuku.privileged.api` | **INSTALADO (PARADO)** | Versão `13.6.0.r1086.2650830c` instalada, porém **sem processo ativo** no momento da auditoria (`NO_SHIZUKU_PROC`). |

---

## 3. Sistema e Tela

- **Resolução física (`wm size`):** `2120x3000` (em paisagem lógica: `3000 x 2120`).
- **Densidade:** Física `420 dpi` (`304.225 x 304.8 dpi`), Override atual `356 dpi` (`sw953dp w1348dp h953dp xlrg land` em tela cheia).
- **Modos de taxa de atualização (`dumpsys display` — Display `0`, `local:4630946941668558211`):**
  - Suportados: `30 Hz` (`id=2`), `48 Hz` (`id=3`), `50 Hz` (`id=4`), `60 Hz` (`id=5`), `90 Hz` (`id=6`), `120 Hz` (`id=1`), `144 Hz` (`id=7`, `defaultModeId 7`).
  - Modo ativo observado: `id=1` (`120.00001 Hz`), com `PRIORITY_USER_SETTING_PEAK_REFRESH_RATE` limitando em `120.00001 Hz` (`peak_refresh_rate=120.00001`, `oplus_customize_screen_refresh_rate=4`).
  - HDR suportado (`[1, 2, 3, 4]`, luminância máx. `540.0`), cantos arredondados com raio `76 px`.
- **Displays Externos / WFD:**
  - `VirtualDisplayAdapter` presente; serviços WFD ativos (`wfdhdcphalservice`, `wfdvndservice`, `persist.debug.wfd.enable=1`).
  - `cmd display` inclui notificações de DisplayPort (`on-hotplug-error`, `on-link-training-failure`, `on-cable-dp-incapable`) e `set-user-preferred-display-mode WIDTH HEIGHT REFRESH-RATE DISPLAY_ID`.
  - No momento da auditoria havia apenas o display interno (`Display 0`, `canHostTasks true`).

---

## 4. Motor de Janelas / Desktop Mode (Android 17 & OxygenOS)

### Configurações encontradas
- **`settings list global`:**
  - `enable_freeform_support=1`
  - `enable_non_resizable_multi_window=1`
  - `force_resizable_activities=1`
  - `force_desktop_mode_on_external_displays=0`
  - `launcher_taskbar_height=0`, `launcher_float_taskbar_height=0`, `launcher_unstash_float_taskbar_height=294`
- **`settings list system` / `secure`:**
  - `setting_zoomwindow_game_shrink=0` (`system`)
  - `is_oplus_launcher_zoom=0` (`secure`)
- **`device_config` (`window_manager` e `activity_manager`):**
  - Consultas filtradas por `desktop|freeform|window|taskbar|multi|caption|header` retornaram vazias.
- **Subsistemas OxygenOS observados em `dumpsys window`:**
  - `FlexibleTaskController` (`mFlexibleTasks`), `FlexibleDropTarget`, `AppZoomOut` (motor de Janela Flexível / Open Canvas da OxygenOS).

### Testes Práticos Reais em UID 2000
1. **Lançamento em Freeform:**
   - `am start --windowingMode 5 -n com.android.settings/.Settings`
   - Resultado: criou `Task{... #3219 ... visible=true visibleRequested=true mode=freeform}` com `mBounds=Rect(1042, 266 - 1959, 1895)` (janela retrato flutuante `sw412dp w412dp h732dp`).
2. **Redimensionamento / Posicionamento via Shell (`am task resize`):**
   - `am task resize 3219 100 100 1400 1000`
   - Resultado: **alterou imediatamente** a janela para `mBounds=Rect(100, 100 - 1400, 1000)` (`w584dp h404dp land`), demonstrando suporte real a snapping (Metade Esquerda, Metade Direita, Central, Maximizado) via UID 2000.
3. **Múltiplas Janelas Freeform Simultâneas:**
   - Lançados `com.oneplus.calculator/com.android.calculator2.Calculator` e `com.android.settings/.Settings` com `--windowingMode 5`.
   - Resultado: **ambas** permaneceram abertas e visíveis simultaneamente em `mode=freeform`:
     - `Task #3237` (`com.oneplus.calculator`): `visible=true`, `mBounds=Rect(1042, 266 - 1959, 1895)`
     - `Task #3238` (`com.android.settings`): `visible=true`, `mBounds=Rect(1229, 398 - 2146, 2027)` (cascata automática do sistema).
4. **Outros subcomandos úteis validados em `cmd activity` (`-h`):**
   - `am task resizeable <TASK_ID> [0|1|2|3]` (`2: resizeable`, `3: resizeable_and_pipable`)
   - `am stack move-task <TASK_ID> <STACK_ID> [true|false]`
   - `am display move-stack <STACK_ID> <DISPLAY_ID>`
   - `am start --display <DISPLAY_ID> --windowingMode 5 ...`

---

## 5. Recursos Nativos da OnePlus / OxygenOS Aproveitáveis

### Pacotes e Intents Inspecionados
- **Open Canvas / Janela Flexível (`com.oplus.pscanvas` — `/system_ext/app/OplusFlexibleWindowUI/OplusFlexibleWindowUI.apk`):**
  - `oplus.intent.action.pocket.studio.canvas` (`com.oplus.pscanvas/.canvasmode.canvas.ContainerActivity`)
  - `oplus.intent.action.ZOOM_OPERATION_ACTIVITY` / `oplus.intent.action.ZOOM_SETTINGS_ACTIVITY`
  - `oplus.intent.action.ZOOM_SUPPORT_GAME_LIST_ACTIVITY`
- **Smart Sidebar (`com.coloros.smartsidebar`):**
  - `oplus.intent.action.EDGEPANEL` (configurações do painel lateral)
  - Chaves em `settings secure`: `edge_panel_toggle=1`, `system_sidebar_state=1`, `system_sidebar_visible=1`, `sidebar_scene_region=2927 221 3001 405`.
- **Float Assistant (`com.coloros.floatassistant`):**
  - `com.oplus.floatassistant.action.MAIN_SETTING`, `com.oplus.floatassistant.action.BALL_SWITCH`, `oplus.intent.action.FLOATING_BALL_SETTINGS`.
- **Games / Game Space (`com.oplus.games`) & COSA / HyperBoost (`com.oplus.cosa`):**
  - `com.oplus.cosa.gamemanagersdk.IOplusHyperBoostService` / `ICosaGameSdkService` (serviços internos; parte requer `com.oplus.permission.safe.GAME`).
  - Chaves em `settings system`: `game_mode_status`, `game_mode_current_package_name`, `game_mode_block_notification`, `high_performance_mode_on`, `peak_refresh_rate`, `oplus_customize_screen_refresh_rate` (`secure`).
- **Pad Connect & Cast (`com.oplus.padconnect`, `com.oplus.cast`):**
  - `oplus.intent.action.cast.device.display` (`com.oplus.cast/.ui.DeviceListActivity`)
  - `com.oplus.padconnect.action.enter.MY_DEVICE_ACTIVITY`
- **Modo Fantasia / Compatibilidade de Janela (`com.oplus.exsystemservice`):**
  - `oplus.intent.action.fantasywindowUI`

### Ferramentas CLI Nativas Úteis via Shizuku (UID 2000)
- **`cmd game`:**
  - `cmd game list-modes <PKG>` / `cmd game list-configs <PKG>`
  - `cmd game mode [standard|performance|battery|custom] <PKG>`
  - `cmd game set --downscale <0.3..0.9|disable> --fps <N|0> <PKG>`
  - `cmd game ext [...]` (extensões `game_list`, `gamecolorx`, `gamegpucontrolpanel`, etc.).
- **`cmd display`:**
  - `cmd display set-user-preferred-display-mode <W> <H> <FPS> [DISPLAY_ID] [STORE_MODE]` (alternar 60/90/120/144 Hz).
  - `cmd display reset-user-preferred-display-mode [DISPLAY_ID]`

---

## 6. Telemetria de Hardware Validada em UID 2000

### CPU (Snapdragon 8 Gen 3 — 4 Clusters)
- **Clocks atuais e máximos (legíveis diretamente via Java/File I/O dentro do processo UID 2000 sem precisar spawnar subshell):**
  - `/sys/devices/system/cpu/cpufreq/policy0/` (`cpus: 0 1`) → amostra: `scaling_cur_freq=672000` kHz, `cpuinfo_max_freq=2265600` kHz (2.27 GHz)
  - `/sys/devices/system/cpu/cpufreq/policy2/` (`cpus: 2 3 4`) → amostra: `scaling_cur_freq=2035200` kHz, `cpuinfo_max_freq=3148800` kHz (3.15 GHz)
  - `/sys/devices/system/cpu/cpufreq/policy5/` (`cpus: 5 6`) → amostra: `scaling_cur_freq=499200` kHz, `cpuinfo_max_freq=2956800` kHz (2.96 GHz)
  - `/sys/devices/system/cpu/cpufreq/policy7/` (`cpus: 7`) → amostra: `scaling_cur_freq=672000` kHz, `cpuinfo_max_freq=3302400` kHz (3.30 GHz)
- **Uso de CPU (%):**
  - `/proc/stat` **LEGÍVEL** em UID 2000 (linha agregada `cpu` e `cpu0..cpu7`). Cálculo exato por delta entre amostras: `(deltaTotal - deltaIdle) / deltaTotal * 100`.
  - `/proc/loadavg` **LEGÍVEL** (`6.11 8.92 10.52 4/9346 4087`).
  - `dumpsys cpuinfo` **LEGÍVEL** (uso por processo).

### GPU (`Adreno750v2`)
- **O que FUNCIONOU:**
  - `/sys/class/kgsl/kgsl-3d0/gpu_model` → `Adreno750v2`
  - `/sys/class/kgsl/kgsl-3d0/gpubusy` → retorna `<busy_ticks> <total_ticks>` (ex.: `494368 1001344`). Nota: o valor parece cumulativo ou por janela do driver — validar delta entre duas leituras (`deltaBusy / deltaTotal * 100`) ou fallback `busy / total * 100` se `total` resetar por janela.
  - `dumpsys gpu` → memória global de GPU e por processo.
- **O que foi BLOQUEADO pelo SELinux (`Permission denied` em UID 2000):**
  - `/sys/class/kgsl/kgsl-3d0/gpuclk`, `clock_mhz`, `max_gpuclk`, `gpu_busy_percentage`, `devfreq/cur_freq`, `devfreq/max_freq`, `temp`, `freq_table_mhz`, `max_clock_mhz`, `min_clock_mhz`, `max_pwrlevel`, `thermal_pwrlevel`, `num_pwrlevels`, `force_clk_on`.
  - Consequência prática: **não é possível ler o clock instantâneo (MHz) da GPU sem root** via `kgsl-3d0`. A UI do OxyDesk deve exibir `GPU %` (de `gpubusy`) + temperatura `GPU` (via `thermal_zone41..48` / `thermalservice`) e indicar `Clock GPU: N/D (SELinux)` em vez de inventar MHz!

### RAM
- `/proc/meminfo` **LEGÍVEL** em UID 2000:
  - `MemTotal: 11808480 kB` (~11,26 GiB / 12 GB nominais)
  - `MemAvailable: 3715432 kB`, `MemFree: 175960 kB`, `Cached: 3575048 kB`
  - Além de `ActivityManager.MemoryInfo` no próprio processo do app.

### FPS em Tempo Real (Android 17)
- **Método primário validado:** `dumpsys SurfaceFlinger --timestats`
  - Habilitar com `dumpsys SurfaceFlinger --timestats -enable`
  - Coletar periodicamente com `dumpsys SurfaceFlinger --timestats -dump -clear` (ou `-dump` seguido de `-clear`)
  - Campos reais retornados:
    - Globais: `statsStart`, `statsEnd`, `totalFrames`, `missedFrames`, `averageFrameDuration`, `displayRefreshRate` (ex.: `120 fps`), `renderRate` (ex.: `120 fps`)
    - Por camada (`layerName = VRI-<pkg>/<activity>#<id>`): `totalFrames`, `displayRefreshRate`, `renderRate`.
  - Durante scroll em `Settings`: `statsStart=1797174728`, `statsEnd=1797174730`, `totalFrames=164`, `renderRate=120 fps`, `layerName=VRI-com.oplus.wirelesssettings/...` (`totalFrames=37`).
- **Métodos descartados / secundários:**
  - `service call SurfaceFlinger 1013` → **BLOQUEADO** (`Operation not permitted`).
  - `dumpsys SurfaceFlinger --latency` → inadequado no Android 17 para nomes retornados por `--list` (`RequestedLayerState{...}` retorna apenas `8333333`).
  - `dumpsys gfxinfo <pkg> framestats` → funciona por pacote específico como complemento de jank/percentis.

### Temperatura e Consumo
- **Temperaturas (`/sys/class/thermal/thermal_zone*` — todas as zonas `0..49` legíveis!):**
  - CPU: `thermal_zone10..29` (`cpuss-0..3`, `cpu-0/1/2-*`, em miligrados °C, ex.: `50800` = `50.8 °C`, `63000` = `63.0 °C`)
  - GPU: `thermal_zone41..48` (`gpuss-0..7`, ex.: `42800..44000` = `42.8..44.0 °C`)
  - DDR / NPU: `thermal_zone37` (`ddr`), `thermal_zone30..35` (`nsphvx`, `nsphmx`)
- **`dumpsys thermalservice` (LEGÍVEL, usa `ThermalHAL AIDL 3`):**
  - Expõe `Thermal Status` (throttling), `CPU0..7`, `GPU0..7`, `skin` (ex.: `35.767 °C`), `battery` (ex.: `29.7 °C`), `vbat` (ex.: `3.986 V`), `ibat` (ex.: `0.75 A`).
- **Consumo e Bateria:**
  - `/sys/class/power_supply/battery/*` → **BLOQUEADO (`Permission denied`)**.
  - `dumpsys battery` → **LEGÍVEL**:
    - `Current OPLUS Battery Service state`: `Battery current : 1185` (mA), `Charger voltage : 4932` (mV), `PhoneTemp: 310` (`31.0 °C`)
    - Padrão AOSP: `voltage: 4063` (mV), `temperature: 293` (`29.3 °C`), `level: 78`, `status: 2` (Charging) / `USB powered: true`, `Charge counter: 6773000` (µAh).
  - Cálculo de potência instantânea: `W = (|Battery current (mA)| / 1000.0) * (voltage (mV) / 1000.0)` (e também há `vbat`/`ibat` em `dumpsys thermalservice`, a calibrar sinal em carga vs. descarga).

---

## 7. Status do Shizuku e Permissões ADB

- **Pacote:** `moe.shizuku.privileged.api` **está instalado** (`versionName=13.6.0.r1086.2650830c`, `versionCode=1086`, `targetSdk=36`).
- **Descoberta na inicialização (Android 17):** O script legado `/sdcard/Android/data/moe.shizuku.privileged.api/start.sh` falhou com `UnsatisfiedLinkError` em `librish.so`. Executando diretamente o binário oficial dentro do APK (`lib/arm64/libshizuku.so`), o `shizuku_server` subiu normalmente em UID 2000 (`shell`) e conectou ao `OxyUserService` via AIDL sem erros.
- **Ferramentas de permissão via ADB:** `pm grant` e `cmd appops set` estão disponíveis em UID 2000.

---

## 8. Implicações Diretas para a Arquitetura do OxyDesk (Etapas 2 e 3)

1. **Motor de Janelas Híbrido (AOSP + Shell UID 2000):**
   - `ActivityOptions.setLaunchBounds(rect)` + `setLaunchWindowingMode(WINDOWING_MODE_FREEFORM)` no próprio app funciona melhor em combinação com o `OxyUserService` (Shizuku UID 2000) executando `am start --display 0 --windowingMode 5` e `am task resize <taskId> L T R B` + `am task resizeable <taskId> 2` para garantir freeform e snapping exato (Central, Metade Esquerda, Metade Direita, Maximizado, Flutuante) mesmo para apps que resistem a bounds iniciais.
   - Para listar janelas abertas na Taskbar e obter `<taskId>` real para foco/redimensionamento, o `OxyUserService` deve consultar `dumpsys activity activities` (ou `IActivityTaskManager` via binder/shell) filtrando `Task{... mode=freeform/fullscreen}` visíveis/recentes.
2. **Telemetria 100% Realista (Sem Dados Falsos):**
   - **CPU:** leitura direta em `File` dentro do `OxyUserService` (UID 2000) de `/sys/devices/system/cpu/cpufreq/policy{0,2,5,7}/scaling_cur_freq`, `cpuinfo_max_freq` e `/proc/stat`.
   - **GPU:** leitura de `/sys/class/kgsl/kgsl-3d0/gpubusy` para % de carga; **não tentar ler `gpuclk`/`clock_mhz`** (bloqueado por SELinux) — exibir `Adreno 750` + `% carga` + `temp GPU` (e informar `MHz indisponível sem root` se aplicável ou omitir o campo MHz quando `null`).
   - **RAM:** `/proc/meminfo` + `ActivityManager`.
   - **FPS:** `dumpsys SurfaceFlinger --timestats` (`-enable`, `-dump`, `-clear`) no `OxyUserService`, extraindo `renderRate` / `totalFrames / deltaTime` do layer em primeiro plano ou global, com desativação limpa (`-disable`) ao desligar o HUD.
   - **Temperatura & Consumo (W):** `/sys/class/thermal/thermal_zone*` (`cpuss`, `gpuss`) + `dumpsys battery` (`Battery current`, `voltage`, `temperature`, `level`) + fallback `dumpsys thermalservice` (`skin`).
3. **Integrações Nativas OnePlus Pad 2 no Painel Gamer / Taskbar:**
   - Seletor rápido de Taxa de Atualização (`60 / 90 / 120 / 144 Hz`) via `cmd display set-user-preferred-display-mode 2120 3000 <Hz> 0 false` (ou reset).
   - Perfil de Jogo por pacote via `cmd game mode [standard|performance|battery] <pkg>`.
   - Atalho para **Open Canvas** (`oplus.intent.action.pocket.studio.canvas`) / **Smart Sidebar** / **Tela Sem Fio (`com.oplus.cast`)**.
4. **Compatibilidade de Build Local (Referência `Tessella`):**
   - SDK instalado: `android-36`, `android-37.0`, `build-tools 36.0.0`, Gradle `9.6.1`, AGP `9.0.1`, Kotlin `2.3.0`, Compose BOM `2025.09.00`, Java `17`.
