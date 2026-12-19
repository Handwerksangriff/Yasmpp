package dev.thezexquex.yasmpp.configuration.settings;

public class HomeSettings {
    // Unlocked by a global goal
    private boolean enabled = false;
    private int teleportCoolDownInSeconds = 10;
    // How many homes every player can set, raised by global goals
    private int limit = 1;

    public boolean enabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int teleportCoolDownInSeconds() {
        return teleportCoolDownInSeconds;
    }

    public void setTeleportCoolDownInSeconds(int teleportCoolDownInSeconds) {
        this.teleportCoolDownInSeconds = teleportCoolDownInSeconds;
    }

    public int limit() {
        return limit;
    }

    public void setLimit(int limit) {
        this.limit = limit;
    }
}
