package dev.thezexquex.yasmpp.configuration;

import dev.thezexquex.yasmpp.modules.speaker.PauseRange;
import dev.thezexquex.yasmpp.modules.speaker.Playlist;
import dev.thezexquex.yasmpp.modules.speaker.Track;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SpeakersConfiguration {
    // Not final, final fields are not filled from the file

    // Model of the speakers in the world, applied to existing speakers on reload
    private String itemModel = "minecraft:jukebox";
    private float displayScale = 1;
    // Size of the hitbox players right-click to open the gui
    private float interactionWidth = 1;
    private float interactionHeight = 1;

    // Sounds come from invisible entities of every player, moved to the speakers nearest to the player.
    // How many speakers a player hears at the same time
    private int soundEntitiesPerPlayer = 3;
    // A sound only starts if the client knows its entity, so the entities never are farther away from the player.
    // Must be below entity-tracking-range.display in spigot.yml and above the hearing range of every playlist.
    private double soundEntityDistance = 96;
    // Ticks between moving the sound entities to the nearest speakers
    private int updateIntervalTicks = 2;
    // Volume slider of the client the sounds are played on, e.g. record, music, master
    private String soundSource = "record";

    private Map<String, Playlist> playlists = defaultPlaylists();

    private static Map<String, Playlist> defaultPlaylists() {
        var playlists = new LinkedHashMap<String, Playlist>();
        playlists.put("spawn", new Playlist("<gold>Spawn", true, true, 1, 32, "30s", new PauseRange("5s", "20s"), List.of(
                new Track("minecraft:music_disc.cat", "3m5s", "C418 - cat"),
                new Track("minecraft:music_disc.mall", "3m17s", "C418 - mall")
        )));
        return playlists;
    }

    public String itemModel() {
        return itemModel;
    }

    public float displayScale() {
        return displayScale;
    }

    public float interactionWidth() {
        return interactionWidth;
    }

    public float interactionHeight() {
        return interactionHeight;
    }

    public int soundEntitiesPerPlayer() {
        return Math.max(1, soundEntitiesPerPlayer);
    }

    public double soundEntityDistance() {
        return soundEntityDistance;
    }

    public int updateIntervalTicks() {
        return Math.max(1, updateIntervalTicks);
    }

    public String soundSource() {
        return soundSource;
    }

    /**
     * Modifiable, save the configuration after changing it.
     */
    public Map<String, Playlist> playlists() {
        if (!(playlists instanceof LinkedHashMap)) {
            playlists = playlists == null ? new LinkedHashMap<>() : new LinkedHashMap<>(playlists);
        }
        return playlists;
    }
}
