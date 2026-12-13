# OxyDesk — Progresso do Projeto (OnePlus Pad 2)

## Fase 1.5 (Otimização, Launcher Home Padrão e Liquid Glass — Concluída)
- `PersistentShell` + Binder direto (`IActivityTaskManager`), `DesktopLauncherActivity` como Home, Liquid Glass e CPU reduzida (`< 0.9%`, 0 ANRs). APK: `APK/debug/OxyDesk-fase1.5-liquidglass-debug.apk`.

## Fase 2 (Modo Desktop Completo Estilo Samsung DeX — Concluída)
- Taskbar DeX inteligente, atalhos globais (`Alt+Tab`, `Meta+Setas/D`), Central de Controle Liquid Glass, `DisplayMonitor` externo e `GameProfileManager`. APK: `APK/debug/OxyDesk-fase2-dex-debug.apk`.

## Fase 2.1 (Redesign de Janelas, Taskbar Fixa DeX e Correção do Menu Iniciar — Concluída)
- **Menu Iniciar (`StartMenuUi.kt`):** Layout vertical limpo (`10.dp`), chips em `horizontalScroll` (`maxLines = 1, softWrap = false, Ellipsis`), dimensionamento dinâmico e `GridCells.Adaptive(96.dp)` — zero buraco vazio e zero quebra de linha.
- **Área Útil Real & Auto-Hide Fullscreen (`WindowBoundsCalculator.getDesktopWorkArea`):** Janelas maximizadas/presets respeitam status bar, Taskbar (Fixa ou Flutuante) e respiro de `10.dp`; Taskbar recolhe automaticamente em apps fullscreen (validado no YouTube).
- **Taskbar Personalizável (`TaskbarConfig` + Dashboard):** Estilo **Barra Fixa (DeX)** 100% largura com borda `1.dp` (padrão) vs **Dock Flutuante**, alinhamento Centralizado/Esquerda, densidade `44/52/60 dp` e switches individuais do tray + Mini-Telemetria em tempo real.
- **Redesign de Janelas (`WindowTitleBarUi.kt`):** Auditoria UID 2000 confirmou `--windowingMode 100` indisponível para apps terceiros (`fullscreen` fallback), mantendo **Freeform AOSP** com barra de título Liquid Glass de `28.dp` sobre a janela em foco (oculta durante arraste para 0 lag).
- **Validação Real (`OPD2403`, USB `35c710e6`):** `BUILD SUCCESSFUL`, **0 crashes**, `oxydesk_service` 3.4% CPU, `systemui` 3%, `50th frame 10 ms` (`GPU 2 ms`), screenshots `14`–`17` e APK em `APK/debug/OxyDesk-fase2.1-redesign-debug.apk`.
