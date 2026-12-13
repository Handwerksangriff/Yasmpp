package dev.thezexquex.yasmpp.modules.goals;

import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.modules.progression.trigger.Trigger.TargetMatcher;
import org.bukkit.Keyed;
import org.bukkit.Material;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * A configured goal prepared for use: targets are resolved and milestones are in ascending order.
 * The index of a milestone is the stage of the goal's progress once it is reached.
 *
 * @param pathId  the id of the path the goal belongs to
 * @param index   the position of the goal in its path, the first step is unlocked from the start
 * @param targets the resolved blocks, items or entities of the trigger, in the configured order
 */
public record LoadedGoal(String id, String pathId, int index, GlobalGoal goal, Material icon, List<Keyed> targets, TargetMatcher matcher,
                         List<Milestone> milestones) {
    private static final String KEY_PREFIX = "goal:";

    /**
     * @return empty if the goal can not be used, the reason is logged
     */
    public static Optional<LoadedGoal> load(String pathId, int index, GlobalGoal goal, Material pathIcon) {
        if (goal == null || goal.id() == null || goal.id().isBlank()) {
            YasmpPlugin.LOGGER.warning("Step " + (index + 1) + " of path '" + pathId + "' needs an id");
            return Optional.empty();
        }
        if (goal.trigger() == null || goal.milestones() == null || goal.milestones().isEmpty()) {
            YasmpPlugin.LOGGER.warning("Goal '" + goal.id() + "' needs a trigger and at least one milestone");
            return Optional.empty();
        }
        goal.milestones().stream()
                .flatMap(milestone -> milestone.rewards().stream())
                .forEach(reward -> {
                    try {
                        reward.validate();
                    } catch (IllegalArgumentException e) {
                        YasmpPlugin.LOGGER.warning("Invalid reward of goal '" + goal.id() + "': " + e.getMessage());
                    }
                });
        var milestones = goal.milestones().stream()
                .sorted(Comparator.comparingLong(Milestone::amount))
                .toList();
        var icon = goal.icon() == null ? null : Material.matchMaterial(goal.icon());
        var targets = goal.trigger().resolveTargets();
        return Optional.of(new LoadedGoal(goal.id(), pathId, index, goal, icon == null ? pathIcon : icon, targets,
                goal.trigger().matcher(targets), milestones));
    }

    public String progressKey() {
        return KEY_PREFIX + id;
    }

    public long finalAmount() {
        return milestones.getLast().amount();
    }

    /**
     * @param stage the number of reached milestones
     * @return the milestone to reach next, or the last one if all are reached
     */
    public Milestone milestoneAt(int stage) {
        return milestones.get(Math.min(stage, milestones.size() - 1));
    }

    public boolean isCompleted(int stage) {
        return stage >= milestones.size();
    }
}
