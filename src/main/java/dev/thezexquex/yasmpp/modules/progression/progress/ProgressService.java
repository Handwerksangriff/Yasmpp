package dev.thezexquex.yasmpp.modules.progression.progress;

import de.unknowncity.astralib.common.service.Service;
import de.unknowncity.astralib.paper.api.plugin.PaperAstraPlugin;
import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.data.database.dao.ProgressDao;
import dev.thezexquex.yasmpp.data.database.dao.ProgressDao.ContributionRow;
import dev.thezexquex.yasmpp.data.database.dao.ProgressDao.ProgressRow;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * Shared progress counters (e.g. global goals), identified by a free-form key such as {@code goal:mine-stone}.
 * <p>
 * Progress changes very often (every mined block), so the in-memory state is the source of truth while the
 * plugin runs and is only written to the database by {@link #flush()}, every 30 seconds and on shutdown.
 * Writes run on a single thread, which keeps them in the order they were issued.
 * <p>
 * Changes must only be made on the main thread. Reading is safe from any thread, e.g. for placeholders.
 */
public class ProgressService implements Service<PaperAstraPlugin> {
    private static final long FLUSH_INTERVAL_TICKS = 30 * 20;

    private final YasmpPlugin plugin;
    private final ProgressDao dao;
    private final ExecutorService writer = Executors.newSingleThreadExecutor(runnable -> new Thread(runnable, "Yasmpp-Progress-Writer"));

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final Set<String> dirtyProgress = new HashSet<>();
    private final Map<String, Set<UUID>> dirtyContributions = new HashMap<>();
    private BukkitTask flushTask;

    public ProgressService(YasmpPlugin plugin, ProgressDao dao) {
        this.plugin = plugin;
        this.dao = dao;
    }

    /**
     * Loads all progress blocking, so that no contribution can be counted against an empty state.
     */
    @Override
    public void startup() {
        load();
        flushTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::flush, FLUSH_INTERVAL_TICKS, FLUSH_INTERVAL_TICKS);
    }

    private void load() {
        entries.clear();
        dao.getProgress().forEach(row -> {
            var entry = entry(row.key());
            entry.value = row.value();
            entry.stage = row.stage();
        });
        dao.getContributions().forEach(row -> entry(row.key()).contributions.put(row.playerId(), row.amount()));
    }

    public long value(String key) {
        var entry = entries.get(key);
        return entry == null ? 0 : entry.value;
    }

    public int stage(String key) {
        var entry = entries.get(key);
        return entry == null ? 0 : entry.stage;
    }

    /**
     * @return the new value
     */
    public long add(String key, UUID playerId, long amount) {
        var entry = entry(key);
        entry.value += amount;
        entry.contributions.merge(playerId, amount, Long::sum);
        dirtyProgress.add(key);
        dirtyContributions.computeIfAbsent(key, _ -> new HashSet<>()).add(playerId);
        return entry.value;
    }

    /**
     * Sets the value without touching the contributions, e.g. for admin corrections.
     */
    public void setValue(String key, long value) {
        entry(key).value = value;
        dirtyProgress.add(key);
    }

    /**
     * Stages usually mark granted rewards, so they are written right away to never grant a reward twice.
     */
    public void setStage(String key, int stage) {
        entry(key).stage = stage;
        dirtyProgress.add(key);
        flush();
    }

    public long contribution(String key, UUID playerId) {
        var entry = entries.get(key);
        return entry == null ? 0 : entry.contributions.getOrDefault(playerId, 0L);
    }

    /**
     * @return the highest contributions first
     */
    public List<Contribution> topContributions(String key, int limit) {
        var entry = entries.get(key);
        if (entry == null) {
            return List.of();
        }
        return entry.contributions.entrySet().stream()
                .map(contribution -> new Contribution(contribution.getKey(), contribution.getValue()))
                .sorted(Comparator.comparingLong(Contribution::amount).reversed())
                .limit(limit)
                .toList();
    }

    public void reset(String key) {
        entries.remove(key);
        dirtyProgress.remove(key);
        dirtyContributions.remove(key);
        submit(() -> dao.deleteProgress(key));
    }

    public void resetAll() {
        entries.clear();
        dirtyProgress.clear();
        dirtyContributions.clear();
        submit(dao::deleteAllProgress);
    }

    /**
     * Writes all changes since the last flush. The rows are captured here, so the write itself never reads the live state.
     */
    public void flush() {
        var progressRows = new ArrayList<ProgressRow>();
        dirtyProgress.forEach(key -> {
            var entry = entries.get(key);
            progressRows.add(new ProgressRow(key, entry.value, entry.stage));
        });

        var contributionRows = new ArrayList<ContributionRow>();
        dirtyContributions.forEach((key, playerIds) -> {
            var entry = entries.get(key);
            playerIds.forEach(playerId -> contributionRows.add(new ContributionRow(key, playerId, entry.contributions.get(playerId))));
        });

        dirtyProgress.clear();
        dirtyContributions.clear();

        if (progressRows.isEmpty() && contributionRows.isEmpty()) {
            return;
        }
        submit(() -> {
            dao.saveProgress(progressRows);
            dao.saveContributions(contributionRows);
        });
    }

    /**
     * Flushes pending changes and waits for all writes to finish.
     */
    @Override
    public void shutdown() {
        if (flushTask != null) {
            flushTask.cancel();
            flushTask = null;
        }
        flush();
        writer.shutdown();
        try {
            if (!writer.awaitTermination(10, TimeUnit.SECONDS)) {
                YasmpPlugin.LOGGER.warning("Timed out while saving progress, recent progress may be lost");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void submit(Runnable write) {
        writer.execute(() -> {
            try {
                write.run();
            } catch (Exception e) {
                YasmpPlugin.LOGGER.log(Level.SEVERE, "Failed to save progress", e);
            }
        });
    }

    private Entry entry(String key) {
        return entries.computeIfAbsent(key, _ -> new Entry());
    }

    private static final class Entry {
        private volatile long value;
        private volatile int stage;
        private final Map<UUID, Long> contributions = new ConcurrentHashMap<>();
    }
}