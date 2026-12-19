package dev.thezexquex.yasmpp.modules.speaker;

import dev.thezexquex.yasmpp.util.DurationFormat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Tracks played by all speakers assigned to the playlist. Every player has their own playback: it starts as soon as the
 * player comes within {@code activationRadius} of one of the speakers, and every speaker plays the player's current
 * track at the same time.
 *
 * @param displayName      name shown in commands and the gui, MiniMessage
 * @param enabled          false if the playlist was stopped, no player hears it then
 * @param shuffle          random order, otherwise the tracks are played in the order of the list
 * @param volume           volume of the sound, players hear it within about 16 * volume blocks
 * @param activationRadius distance to the nearest speaker at which the playback of a player starts
 * @param linger           how long the playback goes on silently after the player left the activation radius, so that
 *                         coming back soon continues the same track
 * @param pause            silence between two tracks
 * @param tracks           the tracks in their order
 */
public record Playlist(
        String displayName,
        Boolean enabled,
        boolean shuffle,
        float volume,
        double activationRadius,
        String linger,
        PauseRange pause,
        List<Track> tracks
) {
    public Playlist {
        // Boxed, so that a playlist written by hand without the field is enabled
        enabled = enabled == null || enabled;
        pause = pause == null ? PauseRange.NONE : pause;
        tracks = tracks == null ? List.of() : List.copyOf(tracks);
        linger = linger == null ? "30s" : linger;
        volume = volume <= 0 ? 1 : volume;
        activationRadius = activationRadius <= 0 ? 32 : activationRadius;
    }

    public static Playlist create(String displayName) {
        return new Playlist(displayName, true, true, 1, 32, "30s", new PauseRange("5s", "20s"), List.of());
    }

    /**
     * @param id shown if the playlist has no display name
     */
    public Component displayComponent(String id) {
        return displayName == null || displayName.isBlank() ? Component.text(id) : MiniMessage.miniMessage().deserialize(displayName);
    }

    public Duration lingerDuration() {
        return DurationFormat.parse(linger).orElse(Duration.ZERO);
    }

    /**
     * Players hear a sound within 16 blocks, louder sounds are not louder but can be heard from farther away.
     */
    public double hearingRange() {
        return 16 * Math.max(volume, 1);
    }

    public List<Track> validTracks() {
        return tracks.stream().filter(Track::valid).toList();
    }

    public Playlist withDisplayName(String displayName) {
        return new Playlist(displayName, enabled, shuffle, volume, activationRadius, linger, pause, tracks);
    }

    public Playlist withEnabled(boolean enabled) {
        return new Playlist(displayName, enabled, shuffle, volume, activationRadius, linger, pause, tracks);
    }

    public Playlist withShuffle(boolean shuffle) {
        return new Playlist(displayName, enabled, shuffle, volume, activationRadius, linger, pause, tracks);
    }

    public Playlist withVolume(float volume) {
        return new Playlist(displayName, enabled, shuffle, volume, activationRadius, linger, pause, tracks);
    }

    public Playlist withActivationRadius(double activationRadius) {
        return new Playlist(displayName, enabled, shuffle, volume, activationRadius, linger, pause, tracks);
    }

    public Playlist withLinger(String linger) {
        return new Playlist(displayName, enabled, shuffle, volume, activationRadius, linger, pause, tracks);
    }

    public Playlist withPause(PauseRange pause) {
        return new Playlist(displayName, enabled, shuffle, volume, activationRadius, linger, pause, tracks);
    }

    public Playlist withTracks(List<Track> tracks) {
        return new Playlist(displayName, enabled, shuffle, volume, activationRadius, linger, pause, tracks);
    }

    public Playlist withTrackAdded(Track track) {
        var newTracks = new ArrayList<>(tracks);
        newTracks.add(track);
        return withTracks(newTracks);
    }
}
