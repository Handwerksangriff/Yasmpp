package dev.thezexquex.yasmpp.modules.border;

import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.data.adapter.LocationAdapter;
import org.bukkit.Location;

/**
 * Sizes the world border of the spawn world during the game.
 */
public final class GameBorder {
    // How long the border takes to grow to a size unlocked by a goal
    private static final long RESIZE_TICKS = 30 * 20;

    private GameBorder() {
    }

    /**
     * Sets the border to the game phase diameter right away, e.g. when the game starts.
     *
     * @param spawn the center of the border
     */
    public static void applyGameStart(YasmpPlugin plugin, Location spawn) {
        var worldBorder = spawn.getWorld().getWorldBorder();
        var diameter = plugin.configuration().main().general().border().effectiveBorderDiameterGamePhase();
        if (diameter == -1) {
            worldBorder.reset();
            worldBorder.setCenter(spawn);
        } else {
            worldBorder.setSize(diameter);
        }
    }

    /**
     * Grows or shrinks the border to the game phase diameter over a short time, e.g. after a goal unlocked a larger one.
     * Nothing changes in the lobby phase, which is recognized by the border having the lobby diameter,
     * the new diameter is used when the game starts.
     */
    public static void resizeDuringGame(YasmpPlugin plugin) {
        var spawn = plugin.locationService().getLocation("spawn");
        if (spawn.isEmpty()) {
            return;
        }
        var location = LocationAdapter.adapt(spawn.get().worldLocation(), plugin.getServer());
        var worldBorder = location.getWorld().getWorldBorder();
        var border = plugin.configuration().main().general().border();
        if (Math.round(worldBorder.getSize()) == border.borderDiameterLobbyPhase()) {
            return;
        }
        var diameter = border.effectiveBorderDiameterGamePhase();
        if (diameter == -1) {
            worldBorder.reset();
            worldBorder.setCenter(location);
        } else {
            worldBorder.changeSize(diameter, RESIZE_TICKS);
        }
    }
}
