package dev.thezexquex.yasmpp.modules.speaker;

import dev.thezexquex.yasmpp.YasmpPlugin;
import io.papermc.paper.event.player.PlayerUntrackEntityEvent;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.sound.SoundStop;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Plays the playlists to every player on their own: the playback starts with a new track as soon as a player comes
 * within the activation radius of a speaker, so players never wait for silence to end. All speakers of the playlist
 * play the player's track at the same time, players walking from one speaker to the next hear them crossfade.
 * <p>
 * The client only starts a sound bound to an entity it knows, so the sound entities are never farther away from the
 * player than {@code soundEntityDistance}. Speakers farther away get their entity parked at that distance in their
 * direction, silent but playing, so the track is at the right position once the player comes near.
 */
public class PlaybackService implements Listener {
    /** Time the client needs to know newly spawned entities before sounds can be bound to them. */
    private static final long ENTITY_SPAWN_DELAY_MILLIS = 500;
    /** Ticks between checking which players are within the activation radius of a playlist. */
    private static final int ACTIVATION_CHECK_TICKS = 10;
    private static final double MIN_MOVE_SQUARED = 0.05 * 0.05;
    /**
     * An entity stays at its speaker until another speaker is this much nearer to the player, so that it does not
     * jump back and forth while the player stands where two speakers are about equally far away.
     */
    private static final double SWITCH_HYSTERESIS = 2;

    private final YasmpPlugin plugin;
    private final SpeakerService speakerService;
    private final NamespacedKey soundEntityKey;

    private final Map<UUID, Map<String, ListeningSession>> sessions = new HashMap<>();
    private final Map<UUID, ListeningSession> byEntity = new HashMap<>();
    private @Nullable BukkitTask task;
    private int ticksSinceActivationCheck;

    public PlaybackService(YasmpPlugin plugin, SpeakerService speakerService) {
        this.plugin = plugin;
        this.speakerService = speakerService;
        this.soundEntityKey = new NamespacedKey(plugin, "speaker_sound");
    }

    public void start() {
        restartTask();
    }

    /**
     * Applies changed settings: ends the playback of playlists that were removed, stopped or have no tracks left.
     */
    public void reload() {
        for (var session : allSessions()) {
            if (playableOrNull(session.playlistId) == null) {
                end(session);
            }
        }
        restartTask();
    }

    public void shutdown() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        allSessions().forEach(this::end);
    }

    /**
     * Skips to the next track of the playlist, only for this player.
     *
     * @return false if the player does not hear the playlist right now
     */
    public boolean skip(Player player, String playlistId) {
        var session = session(player, playlistId);
        var playlist = playableOrNull(playlistId);
        if (session == null || playlist == null) {
            return false;
        }
        stopSound(session);
        var now = System.currentTimeMillis();
        if (session.phase == ListeningSession.Phase.WAITING_FOR_ENTITIES) {
            // Starts with the next track once the entities are known to the client
            session.current = nextTrack(session, playlist);
            return true;
        }
        startTrack(session, playlist, nextTrack(session, playlist), now);
        return true;
    }

    /**
     * @return the track the player hears from the playlist right now, empty during pauses
     */
    public Optional<Track> currentTrack(Player player, String playlistId) {
        var session = session(player, playlistId);
        if (session == null || session.phase != ListeningSession.Phase.PLAYING) {
            return Optional.empty();
        }
        return Optional.ofNullable(session.current);
    }

    public boolean isListening(Player player, String playlistId) {
        return session(player, playlistId) != null;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        endAll(event.getPlayer());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        endAll(event.getPlayer());
    }

    /**
     * The client stops a sound once it forgets its entity, e.g. on respawn or a teleport far away. The playback is
     * started again with a new track on the next check if the player is still near a speaker.
     */
    @EventHandler
    public void onUntrack(PlayerUntrackEntityEvent event) {
        var session = byEntity.get(event.getEntity().getUniqueId());
        if (session == null || !session.player.equals(event.getPlayer())) {
            return;
        }
        // Not removed during the event, the entity tracker is iterating
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (session(session.player, session.playlistId) == session) {
                end(session);
            }
        });
    }

    private void restartTask() {
        if (task != null) {
            task.cancel();
        }
        var interval = plugin.speakersConfiguration().main().updateIntervalTicks();
        ticksSinceActivationCheck = ACTIVATION_CHECK_TICKS;
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> tick(interval), 1, interval);
    }

    private void tick(int interval) {
        var now = System.currentTimeMillis();
        ticksSinceActivationCheck += interval;
        if (ticksSinceActivationCheck >= ACTIVATION_CHECK_TICKS) {
            ticksSinceActivationCheck = 0;
            checkActivation(now);
        }
        for (var session : allSessions()) {
            var playlist = playableOrNull(session.playlistId);
            if (playlist == null) {
                end(session);
                continue;
            }
            moveEntities(session);
            advance(session, playlist, now);
        }
    }

    /**
     * Starts the playback for players who came near a speaker, ends it for those who left long enough ago.
     */
    private void checkActivation(long now) {
        var playlists = plugin.speakersConfiguration().main().playlists();
        for (var player : plugin.getServer().getOnlinePlayers()) {
            var location = player.getLocation();
            for (var entry : playlists.entrySet()) {
                var playlistId = entry.getKey();
                var playlist = entry.getValue();
                var session = session(player, playlistId);
                if (!isPlayable(playlist)) {
                    if (session != null) {
                        end(session);
                    }
                    continue;
                }
                var speakers = speakerService.speakersOf(playlistId, player.getWorld());
                var radius = playlist.activationRadius();
                var inside = speakers.stream()
                        .anyMatch(speaker -> distanceSquared(speaker.soundLocation(player.getWorld()), location) <= radius * radius);
                if (inside) {
                    if (session == null) {
                        begin(player, playlistId, now);
                    } else {
                        session.lastInsideAt = now;
                    }
                } else if (session != null
                        && (speakers.isEmpty() || now - session.lastInsideAt > playlist.lingerDuration().toMillis())) {
                    end(session);
                }
            }
        }
    }

    private void begin(Player player, String playlistId, long now) {
        var session = new ListeningSession(player, playlistId, now);
        sessions.computeIfAbsent(player.getUniqueId(), _ -> new HashMap<>()).put(playlistId, session);
        adjustEntityCount(session);
        moveEntities(session);
        session.phase = ListeningSession.Phase.WAITING_FOR_ENTITIES;
        session.phaseEndsAt = now + ENTITY_SPAWN_DELAY_MILLIS;
    }

    private void advance(ListeningSession session, Playlist playlist, long now) {
        if (now < session.phaseEndsAt) {
            return;
        }
        switch (session.phase) {
            case WAITING_FOR_ENTITIES -> {
                // A skip during the wait already chose the next track
                var track = session.current != null && playlist.validTracks().contains(session.current)
                        ? session.current
                        : nextTrack(session, playlist);
                startTrack(session, playlist, track, now);
            }
            case PLAYING -> {
                var pause = playlist.pause().random().toMillis();
                if (pause <= 0) {
                    beginNextTrack(session, playlist, now);
                } else {
                    session.phase = ListeningSession.Phase.PAUSED;
                    session.phaseEndsAt = now + pause;
                }
            }
            case PAUSED -> beginNextTrack(session, playlist, now);
        }
    }

    /**
     * Starts the next track, after giving the client time to know new entities if speakers were added.
     */
    private void beginNextTrack(ListeningSession session, Playlist playlist, long now) {
        if (adjustEntityCount(session)) {
            moveEntities(session);
            session.current = nextTrack(session, playlist);
            session.phase = ListeningSession.Phase.WAITING_FOR_ENTITIES;
            session.phaseEndsAt = now + ENTITY_SPAWN_DELAY_MILLIS;
            return;
        }
        startTrack(session, playlist, nextTrack(session, playlist), now);
    }

    private void startTrack(ListeningSession session, Playlist playlist, Track track, long now) {
        session.current = track;
        session.phase = ListeningSession.Phase.PLAYING;
        session.phaseEndsAt = now + track.parsedLength().orElseThrow().toMillis();
        var source = Sound.Source.NAMES.valueOr(plugin.speakersConfiguration().main().soundSource(), Sound.Source.RECORD);
        var sound = Sound.sound(track.soundKey().orElseThrow(), source, playlist.volume(), 1);
        moveEntities(session);
        for (var soundEntity : session.entities) {
            session.player.playSound(sound, soundEntity.entity());
        }
    }

    /**
     * @return the track after the current one, in the order of the list or shuffled
     */
    private Track nextTrack(ListeningSession session, Playlist playlist) {
        var tracks = playlist.validTracks();
        var last = session.current;
        if (!playlist.shuffle()) {
            var index = last == null ? -1 : tracks.indexOf(last);
            return tracks.get((index + 1) % tracks.size());
        }
        while (true) {
            if (session.shuffleQueue.isEmpty()) {
                var shuffled = new ArrayList<>(tracks);
                Collections.shuffle(shuffled);
                // Never the same track twice in a row when a new round begins
                if (shuffled.size() > 1 && shuffled.getFirst().equals(last)) {
                    Collections.swap(shuffled, 0, 1 + (int) (Math.random() * (shuffled.size() - 1)));
                }
                session.shuffleQueue.addAll(shuffled);
            }
            var track = session.shuffleQueue.poll();
            // Tracks removed from the playlist since the queue was filled are skipped
            if (tracks.contains(track)) {
                return track;
            }
        }
    }

    /**
     * Spawns or removes entities so there is one per speaker, at most {@code soundEntitiesPerPlayer}.
     * New entities only play from the next track on, so this is only called between tracks.
     *
     * @return whether entities were spawned
     */
    private boolean adjustEntityCount(ListeningSession session) {
        var settings = plugin.speakersConfiguration().main();
        var speakerCount = speakerService.speakersOf(session.playlistId, session.player.getWorld()).size();
        var wanted = Math.max(1, Math.min(settings.soundEntitiesPerPlayer(), speakerCount));
        while (session.entities.size() > wanted) {
            removeEntity(session, session.entities.removeLast());
        }
        var spawned = false;
        while (session.entities.size() < wanted) {
            session.entities.add(new ListeningSession.SoundEntity(spawnEntity(session), null));
            spawned = true;
        }
        return spawned;
    }

    private ItemDisplay spawnEntity(ListeningSession session) {
        var player = session.player;
        var entity = player.getWorld().spawn(parkingLocation(player), ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            // No interpolation: the client would move the sound through every point between two speakers, which may
            // be right next to the player and cause a loud crack
            display.setTeleportDuration(0);
            display.getPersistentDataContainer().set(soundEntityKey, PersistentDataType.BOOLEAN, true);
        });
        player.showEntity(plugin, entity);
        byEntity.put(entity.getUniqueId(), session);
        return entity;
    }

    /**
     * Moves the entities to the speakers nearest to the player. An entity stays at its speaker until another speaker
     * is clearly nearer, so that sounds only jump when the player walks on to other speakers.
     */
    private void moveEntities(ListeningSession session) {
        var player = session.player;
        var world = player.getWorld();
        var eye = player.getEyeLocation();
        var sorted = speakerService.speakersOf(session.playlistId, world).stream()
                .sorted(Comparator.comparingDouble(speaker -> distanceSquared(speaker.soundLocation(world), eye)))
                .toList();
        var nearest = sorted.stream().limit(session.entities.size()).toList();
        // Distance of the farthest speaker that would get an entity, assigned speakers up to the hysteresis beyond keep theirs
        var keepDistance = nearest.isEmpty() ? 0 : Math.sqrt(distanceSquared(nearest.getLast().soundLocation(world), eye)) + SWITCH_HYSTERESIS;

        var assigned = new HashSet<Long>();
        for (var i = 0; i < session.entities.size(); i++) {
            var soundEntity = session.entities.get(i);
            var speaker = soundEntity.speakerId() == null ? null : speakerService.speaker(soundEntity.speakerId())
                    .filter(candidate -> candidate.isIn(world) && session.playlistId.equals(candidate.playlistId()))
                    .orElse(null);
            if (speaker != null && Math.sqrt(distanceSquared(speaker.soundLocation(world), eye)) <= keepDistance
                    && assigned.add(speaker.id())) {
                continue;
            }
            session.entities.set(i, soundEntity.withSpeaker(null));
        }
        // Entities that lost their speaker go to the nearest speakers without an entity
        var free = sorted.stream().filter(speaker -> !assigned.contains(speaker.id())).iterator();
        for (var i = 0; i < session.entities.size() && free.hasNext(); i++) {
            if (session.entities.get(i).speakerId() == null) {
                session.entities.set(i, session.entities.get(i).withSpeaker(free.next().id()));
            }
        }

        var maxDistance = plugin.speakersConfiguration().main().soundEntityDistance();
        for (var soundEntity : session.entities) {
            var target = soundEntity.speakerId() == null
                    ? parkingLocation(player)
                    : speakerService.speaker(soundEntity.speakerId())
                    .map(speaker -> clamp(eye, speaker.soundLocation(world), maxDistance))
                    .orElseGet(() -> parkingLocation(player));
            teleport(soundEntity.entity(), target);
        }
    }

    /**
     * @return the target, or the point at the maximum distance in its direction if it is farther away
     */
    private static Location clamp(Location eye, Location target, double maxDistance) {
        var offset = target.toVector().subtract(eye.toVector());
        if (offset.lengthSquared() <= maxDistance * maxDistance) {
            return target;
        }
        return eye.clone().add(offset.normalize().multiply(maxDistance));
    }

    /**
     * Above the player at the maximum distance: out of hearing range, but known to the client. Used for entities
     * without a speaker, e.g. after a speaker was removed during a track.
     */
    private Location parkingLocation(Player player) {
        var distance = plugin.speakersConfiguration().main().soundEntityDistance();
        return player.getEyeLocation().add(new Vector(0, distance, 0));
    }

    private static void teleport(ItemDisplay entity, Location target) {
        if (!entity.isValid() || entity.getLocation().distanceSquared(target) < MIN_MOVE_SQUARED) {
            return;
        }
        var world = target.getWorld();
        if (!world.isChunkLoaded(target.getBlockX() >> 4, target.getBlockZ() >> 4)) {
            return;
        }
        entity.teleport(target);
    }

    private void end(ListeningSession session) {
        var playerSessions = sessions.get(session.player.getUniqueId());
        if (playerSessions != null && playerSessions.get(session.playlistId) == session) {
            playerSessions.remove(session.playlistId);
            if (playerSessions.isEmpty()) {
                sessions.remove(session.player.getUniqueId());
            }
        }
        stopSound(session);
        session.entities.forEach(soundEntity -> removeEntity(session, soundEntity));
        session.entities.clear();
    }

    private void endAll(Player player) {
        var playerSessions = sessions.get(player.getUniqueId());
        if (playerSessions != null) {
            List.copyOf(playerSessions.values()).forEach(this::end);
        }
    }

    private void removeEntity(ListeningSession session, ListeningSession.SoundEntity soundEntity) {
        // Forgotten before removing, so the untrack event of the removal does not end the session
        byEntity.remove(soundEntity.entity().getUniqueId());
        soundEntity.entity().remove();
    }

    private static void stopSound(ListeningSession session) {
        if (session.current != null && session.player.isOnline()) {
            session.current.soundKey().ifPresent(key -> session.player.stopSound(SoundStop.named(key)));
        }
    }

    private @Nullable ListeningSession session(Player player, String playlistId) {
        var playerSessions = sessions.get(player.getUniqueId());
        return playerSessions == null ? null : playerSessions.get(playlistId);
    }

    private List<ListeningSession> allSessions() {
        var all = new ArrayList<ListeningSession>();
        sessions.values().forEach(playerSessions -> all.addAll(playerSessions.values()));
        return all;
    }

    private @Nullable Playlist playableOrNull(String playlistId) {
        var playlist = plugin.speakersConfiguration().main().playlists().get(playlistId);
        return playlist != null && isPlayable(playlist) ? playlist : null;
    }

    private static boolean isPlayable(Playlist playlist) {
        return playlist.enabled() && !playlist.validTracks().isEmpty();
    }

    private static double distanceSquared(Location a, Location b) {
        if (!a.getWorld().equals(b.getWorld())) {
            return Double.MAX_VALUE;
        }
        return a.distanceSquared(b);
    }
}
