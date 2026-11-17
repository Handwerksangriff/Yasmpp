package dev.thezexquex.yasmpp.modules.goals;

import dev.thezexquex.yasmpp.modules.progression.trigger.Trigger;

import java.util.List;

/**
 * A goal all players work on together, e.g. mining 100.000 stone.
 *
 * @param displayName name shown to players, path in the language file separated by dots
 * @param icon        material shown in the goal overview
 * @param trigger     which actions count towards the goal
 * @param milestones  the amounts at which rewards are granted, the last one completes the goal
 */
public record GlobalGoal(
        String displayName,
        String icon,
        Trigger trigger,
        List<Milestone> milestones
) {
}
