package dev.thezexquex.yasmpp.modules.speaker;

import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.data.database.dao.SpeakerDao;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.Nullable;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * The speakers placed in the world and their entities: an item display showing the model from speakers.yml and an
 * interaction entity players right-click to open the gui. The entities are not saved with the world and spawned
 * whenever the speaker's chunk is loaded, so a changed model applies to existing speakers as well.
 * <p>
 * Database writes run on a single thread in the order they are issued.
 */
public class SpeakerService implements Listener {
    private final YasmpPlugin plugin;
    private final SpeakerDao dao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> new Thread(runnable, "Yasmpp-Speaker"));
    private final NamespacedKey speakerKey;

    private final Map<Long, Speaker> speakers = new LinkedHashMap<>();
    private final Map<UUID, Speaker> byEntity = new HashMap<>();

    public SpeakerService(YasmpPlugin plugin, SpeakerDao dao) {
        this.plugin = plugin;
        this.dao = dao;
        this.speakerKey = new NamespacedKey(plugin, "speaker");
    }

    /**
     * Loads all speakers and spawns the entities of those in loaded chunks.
     */
    public void load() {
        dao.getSpeakers().forEach(data -> speakers.put(data.id(), new Speaker(data)));
        speakers.values().forEach(this::spawnIfLoaded);
    }

    public Collection<Speaker> speakers() {
        return speakers.values();
    }

    public Optional<Speaker> speaker(long id) {
        return Optional.ofNullable(speakers.get(id));
    }

    public Optional<Speaker> byEntity(Entity entity) {
        return Optional.ofNullable(byEntity.get(entity.getUniqueId()));
    }

    /**
     * @return the speakers of the playlist in the world
     */
    public List<Speaker> speakersOf(String playlistId, World world) {
        var result = new ArrayList<Speaker>();
        for (var speaker : speakers.values()) {
            if (playlistId.equals(speaker.playlistId()) && speaker.isIn(world)) {
                result.add(speaker);
            }
        }
        return result;
    }

    public long countUsing(String playlistId) {
        return speakers.values().stream().filter(speaker -> playlistId.equals(speaker.playlistId())).count();
    }

    /**
     * @return the speaker nearest to the location within the distance
     */
    public Optional<Speaker> nearest(Location location, double maxDistance) {
        var world = location.getWorld();
        return speakers.values().stream()
                .filter(speaker -> speaker.isIn(world))
                .filter(speaker -> distanceSquared(speaker, location) <= maxDistance * maxDistance)
                .min(Comparator.comparingDouble(speaker -> distanceSquared(speaker, location)));
    }

    private static double distanceSquared(Speaker speaker, Location location) {
        var dx = speaker.x() - location.getX();
        var dy = speaker.y() - location.getY();
        var dz = speaker.z() - location.getZ();
        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * Saves a new speaker and spawns it. Completes on the main thread, empty if it could not be saved.
     */
    public CompletableFuture<Optional<Speaker>> place(Location location, @Nullable String playlistId) {
        var world = location.getWorld().getName();
        var x = location.getX();
        var y = location.getY();
        var z = location.getZ();
        var yaw = location.getYaw();
        var result = new CompletableFuture<Optional<Speaker>>();
        executor.execute(() -> {
            Optional<Long> id;
            try {
                id = dao.insert(world, x, y, z, yaw, playlistId);
            } catch (Exception e) {
                YasmpPlugin.LOGGER.log(Level.SEVERE, "Failed to save speaker", e);
                id = Optional.empty();
            }
            var savedId = id;
            plugin.getServer().getScheduler().runTask(plugin, () -> result.complete(savedId.map(speakerId -> {
                var speaker = new Speaker(new SpeakerData(speakerId, world, x, y, z, yaw, playlistId));
                speakers.put(speakerId, speaker);
                spawnIfLoaded(speaker);
                return speaker;
            })));
        });
        return result;
    }

    public void remove(Speaker speaker) {
        speakers.remove(speaker.id());
        despawn(speaker);
        run(() -> dao.delete(speaker.id()));
    }

    public void setPlaylist(Speaker speaker, @Nullable String playlistId) {
        speaker.playlistId(playlistId);
        run(() -> dao.setPlaylist(speaker.id(), playlistId));
    }

    /**
     * Applies model, scale and hitbox size from speakers.yml to all spawned speakers.
     */
    public void refreshEntities() {
        for (var speaker : speakers.values()) {
            if (speaker.display != null && speaker.display.isValid()) {
                applyDisplaySettings(speaker.display);
            }
            if (speaker.interaction != null && speaker.interaction.isValid()) {
                applyInteractionSettings(speaker.interaction);
            }
        }
    }

    public void shutdown() {
        speakers.values().forEach(this::despawn);
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                YasmpPlugin.LOGGER.warning("Timed out while saving speakers, recent changes may be lost");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        var chunk = event.getChunk();
        var inChunk = speakers.values().stream().filter(speaker -> isIn(speaker, chunk)).toList();
        if (inChunk.isEmpty()) {
            return;
        }
        // Spawned a tick later, the entities of a chunk are loaded after the chunk itself
        plugin.getServer().getScheduler().runTask(plugin, () -> inChunk.forEach(speaker -> {
            if (speakers.containsKey(speaker.id())) {
                spawnIfLoaded(speaker);
            }
        }));
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        // The entities are not persistent and vanish with the chunk, forget them so they are spawned again on load
        var chunk = event.getChunk();
        for (var speaker : speakers.values()) {
            if (isIn(speaker, chunk)) {
                despawn(speaker);
            }
        }
    }

    private static boolean isIn(Speaker speaker, Chunk chunk) {
        return speaker.isIn(chunk.getWorld()) && speaker.chunkX() == chunk.getX() && speaker.chunkZ() == chunk.getZ();
    }

    private void spawnIfLoaded(Speaker speaker) {
        var world = speaker.world();
        if (world == null || !world.isChunkLoaded(speaker.chunkX(), speaker.chunkZ())) {
            return;
        }
        if (speaker.display != null && speaker.display.isValid() && speaker.interaction != null && speaker.interaction.isValid()) {
            return;
        }
        despawn(speaker);
        var location = speaker.location();
        speaker.display = world.spawn(location.clone().add(0, 0.5, 0), ItemDisplay.class, display -> {
            prepare(display, speaker);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            applyDisplaySettings(display);
        });
        speaker.interaction = world.spawn(location, Interaction.class, interaction -> {
            prepare(interaction, speaker);
            applyInteractionSettings(interaction);
        });
        byEntity.put(speaker.display.getUniqueId(), speaker);
        byEntity.put(speaker.interaction.getUniqueId(), speaker);
    }

    private void prepare(Entity entity, Speaker speaker) {
        entity.setPersistent(false);
        entity.getPersistentDataContainer().set(speakerKey, PersistentDataType.LONG, speaker.id());
    }

    private void applyDisplaySettings(ItemDisplay display) {
        var settings = plugin.speakersConfiguration().main();
        var item = new ItemStack(Material.JUKEBOX);
        var model = NamespacedKey.fromString(settings.itemModel());
        if (model != null) {
            item.editMeta(meta -> meta.setItemModel(model));
        } else {
            YasmpPlugin.LOGGER.warning("Invalid speaker item model " + settings.itemModel() + ", using a jukebox");
        }
        display.setItemStack(item);
        var scale = settings.displayScale();
        display.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
        display.setBillboard(Display.Billboard.FIXED);
    }

    private void applyInteractionSettings(Interaction interaction) {
        var settings = plugin.speakersConfiguration().main();
        interaction.setInteractionWidth(settings.interactionWidth());
        interaction.setInteractionHeight(settings.interactionHeight());
        interaction.setResponsive(true);
    }

    private void despawn(Speaker speaker) {
        if (speaker.display != null) {
            byEntity.remove(speaker.display.getUniqueId());
            speaker.display.remove();
            speaker.display = null;
        }
        if (speaker.interaction != null) {
            byEntity.remove(speaker.interaction.getUniqueId());
            speaker.interaction.remove();
            speaker.interaction = null;
        }
    }

    private void run(Runnable write) {
        executor.execute(() -> {
            try {
                write.run();
            } catch (Exception e) {
                YasmpPlugin.LOGGER.log(Level.SEVERE, "Failed to save speaker", e);
            }
        });
    }
}
