package dev.thezexquex.yasmpp.modules.goals;

import java.util.List;

/**
 * Goals that are worked on one after another: a step only counts once the step before it is completed.
 * A single goal is a path with one step.
 *
 * @param displayName name shown to players, path in the language file separated by dots
 * @param icon        material shown in the goal overview
 * @param steps       the goals in the order they are unlocked
 */
public record GoalPath(String displayName, String icon, List<GlobalGoal> steps) {
}
