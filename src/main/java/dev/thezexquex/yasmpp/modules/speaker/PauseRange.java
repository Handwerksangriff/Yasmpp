package dev.thezexquex.yasmpp.modules.speaker;

import dev.thezexquex.yasmpp.util.DurationFormat;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Silence between two tracks, chosen at random between min and max for every pause.
 *
 * @param min e.g. {@code 5s}
 * @param max e.g. {@code 20s}, min if smaller than min
 */
public record PauseRange(String min, String max) {
    public static final PauseRange NONE = new PauseRange("0s", "0s");

    public Duration minDuration() {
        return DurationFormat.parse(min).orElse(Duration.ZERO);
    }

    public Duration maxDuration() {
        var maxDuration = DurationFormat.parse(max).orElse(Duration.ZERO);
        return maxDuration.compareTo(minDuration()) < 0 ? minDuration() : maxDuration;
    }

    public Duration random() {
        var minMillis = minDuration().toMillis();
        var maxMillis = maxDuration().toMillis();
        if (maxMillis <= minMillis) {
            return Duration.ofMillis(minMillis);
        }
        return Duration.ofMillis(ThreadLocalRandom.current().nextLong(minMillis, maxMillis + 1));
    }
}
