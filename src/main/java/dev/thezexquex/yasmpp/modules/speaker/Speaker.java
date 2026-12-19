package dev.thezexquex.yasmpp.modules.speaker;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.jetbrains.annotations.Nullable;

/**
 * A speaker in the world. Its entities are not saved with the world, the {@link SpeakerService} spawns them whenever
 * the chunk is loaded.
 */
public final class Speaker {
    /** Sounds come from the middle of the model, not from the ground it stands on. */
    private static final double SOUND_HEIGHT = 0.5;

    private final long id;
    private final String world;
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private @Nullable String playlistId;

    @Nullable ItemDisplay display;
    @Nullable Interaction interaction;

    Speaker(SpeakerData data) {
        this.id = data.id();
        this.world = data.world();
        this.x = data.x();
        this.y = data.y();
        this.z = data.z();
        this.yaw = data.yaw();
        this.playlistId = data.playlist();
    }

    public long id() {
        return id;
    }

    public String worldName() {
        return world;
    }

    public @Nullable World world() {
        return Bukkit.getWorld(world);
    }

    public boolean isIn(World world) {
        return this.world.equals(world.getName());
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double z() {
        return z;
    }

    public float yaw() {
        return yaw;
    }

    /**
     * @return where the speaker stands, null if its world is not loaded
     */
    public @Nullable Location location() {
        var bukkitWorld = world();
        return bukkitWorld == null ? null : new Location(bukkitWorld, x, y, z, yaw, 0);
    }

    /**
     * @return where its sounds come from, in the given world which must be the speaker's
     */
    public Location soundLocation(World world) {
        return new Location(world, x, y + SOUND_HEIGHT, z);
    }

    public int chunkX() {
        return (int) Math.floor(x) >> 4;
    }

    public int chunkZ() {
        return (int) Math.floor(z) >> 4;
    }

    public @Nullable String playlistId() {
        return playlistId;
    }

    void playlistId(@Nullable String playlistId) {
        this.playlistId = playlistId;
    }
}
