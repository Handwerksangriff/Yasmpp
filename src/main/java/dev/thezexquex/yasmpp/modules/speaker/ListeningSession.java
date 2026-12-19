package dev.thezexquex.yasmpp.modules.speaker;

import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * The playback of a playlist for one player. The sounds come from invisible entities only the player sees, each moved
 * to one of the speakers nearest to the player. Since every speaker plays the same track at the same time, it does not
 * matter which entity is at which speaker.
 */
final class ListeningSession {
    enum Phase {
        /** New entities were spawned, the client needs a moment to know them before a sound can be bound to them. */
        WAITING_FOR_ENTITIES,
        PLAYING,
        PAUSED
    }

    /**
     * @param speakerId the speaker the entity is at, null if the entity is parked out of hearing range
     */
    record SoundEntity(ItemDisplay entity, @Nullable Long speakerId) {
        SoundEntity withSpeaker(@Nullable Long speakerId) {
            return new SoundEntity(entity, speakerId);
        }
    }

    final Player player;
    final String playlistId;
    final List<SoundEntity> entities = new ArrayList<>();
    /** Tracks left in the shuffled order, refilled when empty. */
    final Deque<Track> shuffleQueue = new ArrayDeque<>();

    Phase phase = Phase.WAITING_FOR_ENTITIES;
    long phaseEndsAt;
    long lastInsideAt;
    @Nullable Track current;

    ListeningSession(Player player, String playlistId, long now) {
        this.player = player;
        this.playlistId = playlistId;
        this.lastInsideAt = now;
    }
}
