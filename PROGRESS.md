# OxyDesk — Progresso do Projeto (OnePlus Pad 2)

## Fases 1.5, 2 e 2.1 (Concluídas)
- `PersistentShell` + Binder direto (`IActivityTaskManager`), `DesktopLauncherActivity` como Home, Liquid Glass, atalhos globais (`Alt+Tab`, `Meta+Setas/D`), Central de Controle, `DisplayMonitor`, `GameProfileManager`, Menu Iniciar corrigido e Taskbar Fixa DeX personalizável. APKs em `APK/debug/`.

## Fase 2.2 (Ajustes Finais de UX, Auto-Hide Opcional, HUD e Tela Cheia — Concluída)
- **Remoção da Barra de Título Flutuante:** `WindowTitleBarUi.kt` e toda a lógica de acompanhamento removidos; janelas freeform usam apenas a moldura nativa original do sistema sem atraso no arraste.
- **Auto-Hide Opcional + Retorno Automático:** Adicionado switch `"Ocultar Taskbar em tela cheia (Auto-Hide)"` (`TaskbarConfig.autoHideInFullscreen`, padrão `false`) no Dashboard e Central de Controle. Com `isAutoHiddenByFullscreen` separado e filtro de `event.className` em `OxyAccessibilityService`, a barra recolhe ao abrir apps fullscreen e **reaparece sozinha** ao retornar para o Desktop Home ou janela livre.
- **3 Modos Coerentes de HUD (`TelemetryHudUi.kt`):** **Barra Fina** (1 linha discreta: `FPS • CPU% • GPU% • Temp`), **Card Compacto** (2 linhas curtas enxutas) e **Card Completo** (métricas expandidas com Hz, MHz, GPU, RAM e Bateria/W), atualizado no Dashboard, Painel Gamer e `GameProfile`.
- **Abrir Apps em Tela Cheia:** Preferência `launchAppsInFullscreen` (Dashboard e Central de Controle) + preset `Tela Cheia` no Menu Iniciar via `ShizukuManager.launchFullscreen(..., --windowingMode 1)`.
- **Validação Real (`OPD2403`, USB `35c710e6`):** `BUILD SUCCESSFUL in 9s`, **0 crashes**, `systemui` `2.7%` CPU, screenshots `18`–`24` e APK em `APK/debug/OxyDesk-fase2.2-ux-debug.apk`.
