package dev.thezexquex.yasmpp.modules.goals;

import dev.thezexquex.yasmpp.modules.progression.reward.Reward;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * @param amount      the total progress needed to reach this milestone
 * @param description what the milestone unlocks, shown in the goal overview, path in the language file separated by dots
 * @param rewards     granted once when the milestone is reached
 */
public record Milestone(long amount, @Nullable String description, List<Reward> rewards) {
}
