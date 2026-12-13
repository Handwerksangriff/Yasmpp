package dev.thezexquex.yasmpp.modules.progression.display;

import dev.thezexquex.yasmpp.YasmpPlugin;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Shows a player's contribution to a progress for a short time. Every further contribution extends the time,
 * so the bar stays visible while the player keeps mining and disappears shortly after.
 * <p>
 * Must only be accessed from the main thread.
 */
public class ProgressBossBar {
    private final YasmpPlugin plugin;
    private final Duration visibleFor;
    private final BossBar.Color color;
    private final Map<BarKey, ShownBar> shown = new HashMap<>();
    private BukkitTask expiryTask;

    public ProgressBossBar(YasmpPlugin plugin, Duration visibleFor, BossBar.Color color) {
        this.plugin = plugin;
        this.visibleFor = visibleFor;
        this.color = color;
    }

    /**
     * @param key      identifies the progress, a player can see one bar per key at the same time
     * @param progress between 0 and 1, clamped otherwise
     */
    public void show(Player player, String key, Component name, float progress) {
        var expiresAt = System.currentTimeMillis() + visibleFor.toMillis();
        var clamped = Math.clamp(progress, 0f, 1f);
        var barKey = new BarKey(player.getUniqueId(), key);

        var existing = shown.get(barKey);
        if (existing != null) {
            existing.bar.name(name);
            existing.bar.progress(clamped);
            existing.expiresAt = expiresAt;
            return;
        }

        var bar = BossBar.bossBar(name, clamped, color, BossBar.Overlay.PROGRESS);
        shown.put(barKey, new ShownBar(bar, expiresAt));
        player.showBossBar(bar);
        startExpiryTask();
    }

    public void hideAll() {
        shown.forEach((barKey, shownBar) -> hide(barKey, shownBar));
        shown.clear();
        stopExpiryTask();
    }

    private void hideExpired() {
        var now = System.currentTimeMillis();
        shown.entrySet().removeIf(entry -> {
            if (entry.getValue().expiresAt > now) {
                return false;
            }
            hide(entry.getKey(), entry.getValue());
            return true;
        });
        if (shown.isEmpty()) {
            stopExpiryTask();
        }
    }

    private void hide(BarKey barKey, ShownBar shownBar) {
        // Players that left already lost the bar on disconnect
        var player = plugin.getServer().getPlayer(barKey.playerId());
        if (player != null) {
            player.hideBossBar(shownBar.bar);
        }
    }

    private void startExpiryTask() {
        if (expiryTask == null || expiryTask.isCancelled()) {
            expiryTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::hideExpired, 10, 10);
        }
    }

    private void stopExpiryTask() {
        if (expiryTask != null) {
            expiryTask.cancel();
            expiryTask = null;
        }
    }

    private record BarKey(UUID playerId, String key) {
    }

    private static final class ShownBar {
        private final BossBar bar;
        private long expiresAt;

        private ShownBar(BossBar bar, long expiresAt) {
            this.bar = bar;
            this.expiresAt = expiresAt;
        }
    }
}
