package dev.thezexquex.yasmpp.modules.progression.progress;

import java.util.OptionalInt;

public final class PercentThresholds {
    private PercentThresholds() {
    }

    /**
     * @param percents the thresholds in ascending order, e.g. {@code 25, 50, 75, 100}
     * @return the highest threshold passed when the value moved from {@code before} to {@code after}
     */
    public static OptionalInt highestCrossed(long before, long after, long total, int... percents) {
        if (total <= 0 || after <= before) {
            return OptionalInt.empty();
        }
        for (var i = percents.length - 1; i >= 0; i--) {
            var threshold = Math.ceilDiv(total * percents[i], 100);
            if (before < threshold && after >= threshold) {
                return OptionalInt.of(percents[i]);
            }
        }
        return OptionalInt.empty();
    }
}
