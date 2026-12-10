package dev.thezexquex.yasmpp.modules.goals;

import dev.thezexquex.yasmpp.modules.progression.trigger.Trigger;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A goal all players work on together, e.g. mining 100.000 stone. Every goal is a step of a {@link GoalPath}.
 *
 * @param id          unique across all paths, used for commands, placeholders and the stored progress
 * @param displayName name shown to players, path in the language file separated by dots
 * @param icon        material shown in the goal overview, the path's icon if not set
 * @param trigger     which actions count towards the goal
 * @param milestones  the amounts at which rewards are granted, the last one completes the goal
 */
public record GlobalGoal(
        String id,
        String displayName,
        @Nullable String icon,
        Trigger trigger,
        List<Milestone> milestones
) {
}
