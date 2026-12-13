package dev.thezexquex.yasmpp.modules.goals;

import dev.thezexquex.yasmpp.modules.progression.trigger.TriggerType;
import org.bukkit.GameMode;
import org.bukkit.Statistic;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerStatisticIncrementEvent;

public class GoalListener implements Listener {
    private final GoalService goalService;
    private final PlacedBlockTracker placedBlockTracker;

    public GoalListener(GoalService goalService, PlacedBlockTracker placedBlockTracker) {
        this.goalService = goalService;
        this.placedBlockTracker = placedBlockTracker;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        var block = event.getBlock();
        // Consumed in every game mode, otherwise the mark would stay at an empty position
        if (placedBlockTracker.consume(block)) {
            return;
        }
        var player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        goalService.contribute(player, TriggerType.BLOCK_BREAK, block.getType());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        var killer = event.getEntity().getKiller();
        if (killer == null || killer.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        goalService.contribute(killer, TriggerType.ENTITY_KILL, event.getEntityType());
    }

    /**
     * The crafted statistic counts every item a player takes out of a crafting grid or a furnace, shift-clicks included,
     * so it is split by the inventory the player has open.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStatisticIncrement(PlayerStatisticIncrementEvent event) {
        if (event.getStatistic() != Statistic.CRAFT_ITEM || event.getMaterial() == null) {
            return;
        }
        var player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        var type = switch (player.getOpenInventory().getTopInventory().getType()) {
            case CRAFTING, WORKBENCH -> TriggerType.CRAFT_ITEM;
            case FURNACE, SMOKER, BLAST_FURNACE -> TriggerType.SMELT_ITEM;
            default -> null;
        };
        if (type != null) {
            goalService.contribute(player, type, event.getMaterial(), event.getNewValue() - event.getPreviousValue());
        }
    }
}
