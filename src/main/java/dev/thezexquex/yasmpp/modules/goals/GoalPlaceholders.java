package dev.thezexquex.yasmpp.modules.goals;

import dev.thezexquex.yasmpp.placeholder.PlaceholderHandler;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Goal placeholders, {@code %yasmpp_goal_<goal id>_<field>%} with the fields
 * {@code name}, {@code progress}, {@code target} (next milestone), {@code final} (last milestone), {@code percent}
 * (towards the next milestone), {@code stage} (reached milestones), {@code unlocked}, {@code completed} and {@code contribution} (of the player).
 */
public class GoalPlaceholders implements PlaceholderHandler {
    public static final String PREFIX = "goal_";

    private final GoalService goalService;

    public GoalPlaceholders(GoalService goalService) {
        this.goalService = goalService;
    }

    @Override
    public @Nullable String resolve(@Nullable OfflinePlayer player, String params) {
        // Goal ids may contain underscores, so the id is matched instead of split off
        for (var goal : goalService.goals()) {
            if (params.startsWith(goal.id() + "_")) {
                return resolve(player, goal, params.substring(goal.id().length() + 1));
            }
        }
        return null;
    }

    private @Nullable String resolve(@Nullable OfflinePlayer player, LoadedGoal goal, String field) {
        var progress = goalService.progress(goal);
        var stage = goalService.stage(goal);
        var target = goal.milestoneAt(stage).amount();
        return switch (field) {
            // PlaceholderAPI may ask without a player, so the name is always in the default language
            case "name" -> LegacyComponentSerializer.legacySection().serialize(goalService.displayName(goal, goalService.defaultLanguage()));
            case "progress" -> GoalService.format(progress);
            case "target" -> GoalService.format(target);
            case "final" -> GoalService.format(goal.finalAmount());
            case "percent" -> String.valueOf(GoalService.percent(progress, target));
            case "stage" -> String.valueOf(stage);
            case "unlocked" -> String.valueOf(goalService.isUnlocked(goal));
            case "completed" -> String.valueOf(goal.isCompleted(stage));
            case "contribution" -> player == null ? "" : GoalService.format(goalService.contribution(goal, player.getUniqueId()));
            default -> null;
        };
    }
}
