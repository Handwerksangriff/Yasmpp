package dev.thezexquex.yasmpp.modules.goals;

import dev.thezexquex.yasmpp.modules.progression.trigger.TriggerType;
import org.bukkit.GameMode;
import org.bukkit.Statistic;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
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
        var placed = placedBlockTracker.consume(block);
        var harvested = harvested(block, placed);
        var player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        if (!placed) {
            goalService.contribute(player, TriggerType.BLOCK_BREAK, block.getType());
        }
        goalService.contribute(player, TriggerType.HARVEST, block.getType(), harvested);
    }

    /**
     * Must be called while the block and the stalk above it are still there. Consumes the marks of the stalk blocks above,
     * since they break without an event of their own.
     *
     * @param placed whether the block was placed by a player
     * @return how many plants breaking the block harvests, see {@link Harvest}
     */
    private int harvested(Block block, boolean placed) {
        var type = block.getType();
        if (!goalService.tracks(TriggerType.HARVEST, type)) {
            return 0;
        }
        if (Harvest.isStalk(type)) {
            var count = placed ? 0 : 1;
            for (var above = block.getRelative(BlockFace.UP); above.getType() == type; above = above.getRelative(BlockFace.UP)) {
                if (!placedBlockTracker.consume(above)) {
                    count++;
                }
            }
            return count;
        }
        if (block.getBlockData() instanceof Ageable ageable) {
            return ageable.getAge() == ageable.getMaximumAge() ? 1 : 0;
        }
        return placed ? 0 : 1;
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
