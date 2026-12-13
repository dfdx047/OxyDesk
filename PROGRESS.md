# OxyDesk — Progresso do Projeto (OnePlus Pad 2)

## Fase 1 (MVP Concluído e Validado no Tablet)
- **Auditoria Real (Etapa 1):** Validados sem root (UID 2000) em `DEVICE_AUDIT_OP_PAD2.md` o freeform (`--windowingMode 5` + `am task resize`), `cpufreq`, `/proc/stat`, `kgsl/gpubusy`, `/proc/meminfo`, `thermal_zone*`, `SurfaceFlinger --timestats` (FPS) e `dumpsys battery`.
- **Arquitetura Modular (Etapa 2):** Criado projeto Kotlin + Jetpack Compose + Material 3 (`core/shizuku` + AIDL `OxyUserService`, `core/windowing`, `core/telemetry`, `core/state`, `desktop/`, `gamemode/`, `ui/`).
- **Entregas Validadas (Etapa 3):** Dashboard PT-BR com status ao vivo de permissões, Quick Settings Tile "OxyDesk", Taskbar persistente com Menu Iniciar e busca, lançamento/snap em janela livre, Puxador Gamer + Painel lateral (taxa de 60–144 Hz, `cmd game`, atalhos Open Canvas/Sidebar/Cast) e HUD flutuante com telemetria real (FPS, CPU, GPU, RAM, Temp, W).
- **APK gerado:** `APK/debug/OxyDesk-fase1-debug.apk` (testado via Wi-Fi ADB em `192.168.1.249:5555`, zero crashes).

## Plano da Fase 2
- Snapping automático por arraste nas bordas e cantos da tela (esquerda, direita, quadrantes).
- Barra de título customizada/controles rápidos sobre janelas freeform e agrupamento por app na Taskbar.
- Atalhos completos de teclado físico e mouse (Alt+Tab visual, clique direito com menu de contexto, foco por teclado).
- Detecção automática de monitor externo (DisplayPort USB-C / WFD) com troca de perfil de resolução e DPI.
- Perfis automáticos por jogo (FPS/Hz/modo desempenho e lista de apps flutuantes favoritos por jogo).
