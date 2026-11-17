package dev.thezexquex.yasmpp.modules.goals;

import dev.thezexquex.yasmpp.modules.progression.trigger.TriggerType;
import org.bukkit.GameMode;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;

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
}
