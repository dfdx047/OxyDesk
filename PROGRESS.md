# OxyDesk — Progresso do Projeto (OnePlus Pad 2)

## Fase 1.5 (Otimização, Launcher Home Padrão e Tema Liquid Glass — Concluída)
- **Performance (Etapa 2):** Criado `PersistentShell` único + Binder direto (`IActivityTaskManager.getTasks/resizeTask/removeTask` e `moveTaskToFront`), Acessibilidade cirúrgica (`typeWindowStateChanged` + debounce 250 ms), `TelemetryCollector` em 2 loops (0% CPU quando oculto) e `BatteryBadgeState` passivo.
- **Launcher Padrão (Etapa 3):** Criada `DesktopLauncherActivity` (`MAIN`/`HOME`/`DEFAULT`) sobre o papel de parede do sistema, atalhos persistidos, menu contextual de toque longo/botão direito e seletor no Dashboard (`Settings.ACTION_HOME_SETTINGS`).
- **Liquid Glass (Etapa 4):** Implementados `OxyVisualTheme` (`Liquid Glass`, `Escuro Fosco`, `AMOLED`), gradiente translúcido com borda especular de 1 dp, hover para mouse e Floating Liquid Glass Dock compacta (`WRAP_CONTENT`, sem `FLAG_BLUR_BEHIND` fullscreen).
- **Resultados Reais (Antes → Depois):** `oxydesk` CPU `6.4% → <0.9%`, `surfaceflinger` `21% → 12%`, picos de `4.150 ms → 250 ms` máx., **0 ANRs** e **0 crashes**. APK em `APK/debug/OxyDesk-fase1.5-liquidglass-debug.apk`.

## Próximos Passos — Fase 2
- Snapping automático por arraste nas bordas/cantos com ghost preview (`ACTION_UP`).
- Barra de título customizada, atalhos completos de teclado físico/mouse (`Alt+Tab`), detecção de monitor externo (DisplayPort/WFD) e perfis por jogo.
