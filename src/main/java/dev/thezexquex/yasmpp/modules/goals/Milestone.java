package dev.thezexquex.yasmpp.modules.goals;

import dev.thezexquex.yasmpp.modules.progression.reward.Reward;

import java.util.List;

/**
 * @param amount  the total progress needed to reach this milestone
 * @param rewards granted once when the milestone is reached
 */
public record Milestone(long amount, List<Reward> rewards) {
}
