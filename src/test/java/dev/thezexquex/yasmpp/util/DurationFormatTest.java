package dev.thezexquex.yasmpp.util;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DurationFormatTest {

    @Test
    void parsesUnits() {
        assertEquals(Optional.of(Duration.ofSeconds(205)), DurationFormat.parse("3m25s"));
        assertEquals(Optional.of(Duration.ofHours(1)), DurationFormat.parse("1h"));
        assertEquals(Optional.of(Duration.ofMillis(1500)), DurationFormat.parse("1.5s"));
        assertEquals(Optional.of(Duration.ofSeconds(90)), DurationFormat.parse("90"));
        assertEquals(Optional.of(Duration.ofSeconds(90)), DurationFormat.parse(" 1M30S "));
    }

    @Test
    void rejectsInvalid() {
        assertEquals(Optional.empty(), DurationFormat.parse(""));
        assertEquals(Optional.empty(), DurationFormat.parse(null));
        assertEquals(Optional.empty(), DurationFormat.parse("abc"));
        assertEquals(Optional.empty(), DurationFormat.parse("1m30"));
        assertEquals(Optional.empty(), DurationFormat.parse("3m 25s"));
        assertEquals(Optional.empty(), DurationFormat.parse("-5s"));
    }

    @Test
    void formatsReadably() {
        assertEquals("3m25s", DurationFormat.format(Duration.ofSeconds(205)));
        assertEquals("1h", DurationFormat.format(Duration.ofHours(1)));
        assertEquals("1.5s", DurationFormat.format(Duration.ofMillis(1500)));
        assertEquals("0s", DurationFormat.format(Duration.ZERO));
    }
}
