package dev.thezexquex.yasmpp.configuration.settings;

public class SpawnSettings {
    // Unlocked by a global goal
    private boolean enabled = false;
    private int teleportCoolDownInSeconds = 20;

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
}
