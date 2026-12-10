package dev.thezexquex.yasmpp.modules.goals;

import dev.thezexquex.yasmpp.YasmpPlugin;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * A configured path prepared for use, with its steps in the order they are unlocked.
 */
public record LoadedPath(String id, GoalPath path, Material icon, List<LoadedGoal> steps) {

    /**
     * @param usedGoalIds ids of the goals of the paths loaded so far, goal ids must be unique across all paths
     * @return empty if the path can not be used, the reason is logged. A path is only used if all its steps are valid,
     * since skipping a step would change which step unlocks which.
     */
    public static Optional<LoadedPath> load(String id, GoalPath path, Set<String> usedGoalIds) {
        if (path == null || path.steps() == null || path.steps().isEmpty()) {
            YasmpPlugin.LOGGER.warning("Goal path '" + id + "' needs at least one step, ignoring it");
            return Optional.empty();
        }
        var pathIcon = path.icon() == null ? null : Material.matchMaterial(path.icon());
        var icon = pathIcon == null ? Material.PAPER : pathIcon;

        var steps = new ArrayList<LoadedGoal>();
        for (var i = 0; i < path.steps().size(); i++) {
            var step = LoadedGoal.load(id, i, path.steps().get(i), icon);
            if (step.isEmpty()) {
                YasmpPlugin.LOGGER.warning("Goal path '" + id + "' has an invalid step, ignoring it");
                return Optional.empty();
            }
            var goalId = step.get().id();
            if (usedGoalIds.contains(goalId) || steps.stream().anyMatch(other -> other.id().equals(goalId))) {
                YasmpPlugin.LOGGER.warning("Goal id '" + goalId + "' of path '" + id + "' is used twice, ignoring the path");
                return Optional.empty();
            }
            steps.add(step.get());
        }
        return Optional.of(new LoadedPath(id, path, icon, List.copyOf(steps)));
    }

    public LoadedGoal lastStep() {
        return steps.getLast();
    }
}
