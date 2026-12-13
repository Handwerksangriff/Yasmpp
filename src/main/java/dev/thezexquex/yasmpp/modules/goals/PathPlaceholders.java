package dev.thezexquex.yasmpp.modules.goals;

import dev.thezexquex.yasmpp.placeholder.PlaceholderHandler;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Goal path placeholders, {@code %yasmpp_path_<path id>_<field>%} with the fields
 * {@code name}, {@code step} (number of the current step), {@code steps} (number of steps), {@code goal} (id of the current step),
 * {@code goal_name} (name of the current step) and {@code completed}.
 * The current step is the first one not completed, or the last one if the path is completed.
 */
public class PathPlaceholders implements PlaceholderHandler {
    public static final String PREFIX = "path_";
    private static final LegacyComponentSerializer SERIALIZER = LegacyComponentSerializer.legacySection();

    private final GoalService goalService;

    public PathPlaceholders(GoalService goalService) {
        this.goalService = goalService;
    }

    @Override
    public @Nullable String resolve(@Nullable OfflinePlayer player, String params) {
        // Path ids may contain underscores, so the id is matched instead of split off
        for (var path : goalService.paths()) {
            if (params.startsWith(path.id() + "_")) {
                return resolve(path, params.substring(path.id().length() + 1));
            }
        }
        return null;
    }

    private @Nullable String resolve(LoadedPath path, String field) {
        var current = goalService.currentStep(path);
        return switch (field) {
            // PlaceholderAPI may ask without a player, so names are always in the default language
            case "name" -> SERIALIZER.serialize(goalService.displayName(path, goalService.defaultLanguage()));
            case "step" -> String.valueOf(current.index() + 1);
            case "steps" -> String.valueOf(path.steps().size());
            case "goal" -> current.id();
            case "goal_name" -> SERIALIZER.serialize(goalService.displayName(current, goalService.defaultLanguage()));
            case "completed" -> String.valueOf(goalService.isCompleted(path));
            default -> null;
        };
    }
}
