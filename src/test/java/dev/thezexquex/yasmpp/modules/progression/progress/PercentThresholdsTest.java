package dev.thezexquex.yasmpp.modules.progression.progress;

import org.junit.jupiter.api.Test;

import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PercentThresholdsTest {
    private static final int[] PERCENTS = {25, 50, 75, 100};

    @Test
    void crossingAThresholdReportsIt() {
        assertEquals(OptionalInt.of(25), PercentThresholds.highestCrossed(24, 25, 100, PERCENTS));
        assertEquals(OptionalInt.of(100), PercentThresholds.highestCrossed(99, 100, 100, PERCENTS));
    }

    @Test
    void stayingBetweenThresholdsReportsNothing() {
        assertEquals(OptionalInt.empty(), PercentThresholds.highestCrossed(25, 26, 100, PERCENTS));
        assertEquals(OptionalInt.empty(), PercentThresholds.highestCrossed(100, 101, 100, PERCENTS));
    }

    @Test
    void skippingThresholdsReportsTheHighest() {
        assertEquals(OptionalInt.of(75), PercentThresholds.highestCrossed(0, 80, 100, PERCENTS));
    }

    @Test
    void thresholdsAreRoundedUp() {
        // 25 % of 10 is 2.5, so 2 is not enough
        assertEquals(OptionalInt.empty(), PercentThresholds.highestCrossed(1, 2, 10, PERCENTS));
        assertEquals(OptionalInt.of(25), PercentThresholds.highestCrossed(2, 3, 10, PERCENTS));
    }

    @Test
    void invalidInputReportsNothing() {
        assertEquals(OptionalInt.empty(), PercentThresholds.highestCrossed(0, 10, 0, PERCENTS));
        assertEquals(OptionalInt.empty(), PercentThresholds.highestCrossed(10, 5, 100, PERCENTS));
    }
}
