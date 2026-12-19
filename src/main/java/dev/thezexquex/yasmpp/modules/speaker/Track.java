package dev.thezexquex.yasmpp.modules.speaker;

import dev.thezexquex.yasmpp.util.DurationFormat;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.time.Duration;
import java.util.Optional;

/**
 * A sound of the resource pack in a playlist. The server can not know how long a sound is, so it is part of the track.
 *
 * @param sound  key of the sound, e.g. {@code yasmpp:music.spawn_theme}
 * @param length how long the sound plays, e.g. {@code 3m25s}
 * @param name   name shown in commands and the gui, MiniMessage
 */
public record Track(String sound, String length, String name) {

    /**
     * @return the key of the sound, empty if it is not a valid key
     */
    public Optional<Key> soundKey() {
        if (sound == null || !Key.parseable(sound)) {
            return Optional.empty();
        }
        return Optional.of(Key.key(sound));
    }

    /**
     * @return the length, empty if it is missing, invalid or zero
     */
    public Optional<Duration> parsedLength() {
        return DurationFormat.parse(length).filter(duration -> !duration.isZero());
    }

    public boolean valid() {
        return soundKey().isPresent() && parsedLength().isPresent();
    }

    public String displayName() {
        return name == null || name.isBlank() ? sound : name;
    }

    public Component displayComponent() {
        return name == null || name.isBlank() ? Component.text(String.valueOf(sound)) : MiniMessage.miniMessage().deserialize(name);
    }
}
