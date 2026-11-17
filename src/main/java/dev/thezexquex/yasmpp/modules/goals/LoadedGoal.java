package dev.thezexquex.yasmpp.modules.goals;

import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.modules.progression.trigger.Trigger.TargetMatcher;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * A configured goal prepared for use: targets are resolved and milestones are in ascending order.
 * The index of a milestone is the stage of the goal's progress once it is reached.
 */
public record LoadedGoal(String id, GlobalGoal goal, TargetMatcher matcher, List<Milestone> milestones) {
    private static final String KEY_PREFIX = "goal:";

    /**
     * @return empty if the goal can not be used, the reason is logged
     */
    public static Optional<LoadedGoal> load(String id, GlobalGoal goal) {
        if (goal.trigger() == null || goal.milestones() == null || goal.milestones().isEmpty()) {
            YasmpPlugin.LOGGER.warning("Goal '" + id + "' needs a trigger and at least one milestone, ignoring it");
            return Optional.empty();
        }
        var milestones = goal.milestones().stream()
                .sorted(Comparator.comparingLong(Milestone::amount))
                .toList();
        return Optional.of(new LoadedGoal(id, goal, goal.trigger().matcher(), milestones));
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
