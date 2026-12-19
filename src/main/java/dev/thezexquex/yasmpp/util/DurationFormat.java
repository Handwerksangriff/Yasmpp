package dev.thezexquex.yasmpp.util;

import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Short durations as written in configs and commands, e.g. {@code 3m25s}, {@code 1h}, {@code 1.5s} or {@code 90} (seconds).
 */
public final class DurationFormat {
    private static final Pattern PART = Pattern.compile("(\\d+(?:\\.\\d+)?)([hms]?)");

    private DurationFormat() {
    }

    /**
     * @return the duration, empty if the text is not a valid duration
     */
    public static Optional<Duration> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        var input = text.trim().toLowerCase(Locale.ROOT);
        if (input.isEmpty()) {
            return Optional.empty();
        }
        var matcher = PART.matcher(input);
        var millis = 0.0;
        var position = 0;
        while (position < input.length()) {
            if (!matcher.find(position) || matcher.start() != position) {
                return Optional.empty();
            }
            var value = Double.parseDouble(matcher.group(1));
            var unit = matcher.group(2);
            // A number without unit is only allowed on its own, "1m30" is most likely a typo
            if (unit.isEmpty() && (position != 0 || matcher.end() != input.length())) {
                return Optional.empty();
            }
            millis += value * switch (unit) {
                case "h" -> 3_600_000;
                case "m" -> 60_000;
                default -> 1_000;
            };
            position = matcher.end();
        }
        return Optional.of(Duration.ofMillis(Math.round(millis)));
    }

    /**
     * @return the duration in the format {@link #parse(String)} reads, e.g. {@code 3m25s}
     */
    public static String format(Duration duration) {
        var totalMillis = duration.toMillis();
        if (totalMillis == 0) {
            return "0s";
        }
        var hours = totalMillis / 3_600_000;
        var minutes = totalMillis / 60_000 % 60;
        var millis = totalMillis % 60_000;
        var builder = new StringBuilder();
        if (hours > 0) {
            builder.append(hours).append('h');
        }
        if (minutes > 0) {
            builder.append(minutes).append('m');
        }
        if (millis > 0) {
            if (millis % 1000 == 0) {
                builder.append(millis / 1000);
            } else {
                builder.append(String.format(Locale.ROOT, "%.3f", millis / 1000.0).replaceAll("0+$", ""));
            }
            builder.append('s');
        }
        return builder.toString();
    }
}
