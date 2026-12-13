package dev.dfd.oxydesk;

interface IOxyUserService {
    void destroy();
    String execCommand(String command);
    boolean launchFreeform(String componentName, int displayId, int left, int top, int right, int bottom);
    boolean resizeTask(int taskId, int left, int top, int right, int bottom);
    boolean focusTask(int taskId, String componentName);
    boolean minimizeTask(int taskId);
    boolean removeTask(int taskId);
    String getRunningTasksJson();
    void setTimestatsEnabled(boolean enabled);
    String readFastHardwareTelemetryJson();
    String readFpsTimestatsJson(String foregroundPackage);
    boolean setRefreshRate(int displayId, int width, int height, int hz);
    int getBrightnessPercent(int displayId);
    boolean setBrightnessPercent(int displayId, int percent);
    boolean setGameMode(String packageName, String mode);
}
