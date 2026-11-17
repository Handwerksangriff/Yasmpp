package dev.thezexquex.yasmpp.configuration.settings;

import dev.thezexquex.yasmpp.homes.HomeSlot;
import org.bukkit.Material;

import java.util.List;

public class HomeSettings {
    // Unlocked by a global goal
    private boolean enabled = false;
    private int teleportCoolDownInSeconds = 10;
    private final List<HomeSlot> homeSlots = List.of(
            new HomeSlot(1, Material.DIAMOND.name(), 64),
            new HomeSlot(2, Material.DIAMOND.name(), 256),
            new HomeSlot(3, Material.DIAMOND.name(), 512),
            new HomeSlot(4, Material.DIAMOND.name(), 512)
    );

    private final String lockedHomeSlotMaterial = Material.IRON_BARS.name();
    private final String unlockedHomeSlotMaterial = Material.SLIME_BALL.name();
    private final List<String> homeShopGuiStructure = List.of(
            "x x x x x x x x x",
            "x . . . . . . . x",
            "x x x x x x x x x"
    );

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

    public List<HomeSlot> homeSlots() {
        return homeSlots;
    }

    public String lockedHomeSlotMaterial() {
        return lockedHomeSlotMaterial;
    }

    public String unlockedHomeSlotMaterial() {
        return unlockedHomeSlotMaterial;
    }

    public List<String> homeShopGuiStructure() {
        return homeShopGuiStructure;
    }
}
