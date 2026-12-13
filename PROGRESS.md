# OxyDesk — Progresso do Projeto (OnePlus Pad 2)

## Fase 1.5 (Otimização, Launcher Home Padrão e Liquid Glass — Concluída)
- `PersistentShell` + Binder direto (`IActivityTaskManager`), `DesktopLauncherActivity` como Home, tema Liquid Glass e CPU reduzida (`< 0.9%`, 0 ANRs). APK: `APK/debug/OxyDesk-fase1.5-liquidglass-debug.apk`.

## Fase 2 (Modo Desktop Completo Estilo Samsung DeX — Concluída)
- **Taskbar DeX Inteligente:** Largura responsiva (92% até 1160 dp), apps fixados vs janelas dinâmicas com destaque de foco, clique minimiza/foca, menu contextual Liquid Glass (metades, 4 cantos, centro, maximizar, fixar, fechar), Auto-Hide na borda inferior, "Mostrar Área de Trabalho" e organizador de layouts (`50/50`, `60/40`, `Grade 2×2`, `Cascata`).
- **Atalhos Globais & Switcher `Alt+Tab`:** `OxyAccessibilityService` com `canRequestFilterKeyEvents="true"` (`Meta`, `Meta+Setas`, `Meta+D`, `Alt+Tab`, `Alt+F4`, `Alt+Espaço`, `Esc`) + overlay `AltTabSwitcherUi` acessível por teclado físico e menu da Taskbar.
- **Central de Controle Liquid Glass:** Popover no System Tray com sliders de mídia e brilho (`cmd display`), taxa de atualização (`Auto/60/90/120/144 Hz`), seletor de monitor alvo e atalhos (Open Canvas, HeyCast, Dashboard, Launcher).
- **Monitor Externo (`DisplayMonitor`):** `DisplayListener` orientado a eventos com detecção USB-C/HDMI e roteamento `--display <id>`.
- **Modo Gamer Evoluído:** `GameProfileManager` aplica/restaura perfis por jogo (Hz, `cmd game mode`, HUD automático `Barra Fina`/`Card Compacto`) e até 6 apps flutuantes editáveis.
- **Validação Real (`OPD2403`, USB `35c710e6`):** `BUILD SUCCESSFUL`, **0 crashes/ANRs** (`systemui` 3.8%, `oxydesk_service` 3.6%, 50th frame 10 ms / GPU 4 ms), screenshots `09`–`13` e APK em `APK/debug/OxyDesk-fase2-dex-debug.apk`.
