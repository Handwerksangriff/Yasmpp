package dev.thezexquex.yasmpp.modules.mail;

import de.unknowncity.astralib.common.service.Service;
import de.unknowncity.astralib.paper.api.plugin.PaperAstraPlugin;
import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.data.database.dao.MailDao;
import org.bukkit.inventory.ItemStack;

import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * The mailbox at spawn. Deliveries are made once for the whole server and every player can take each of them once,
 * players who join for the first time later included.
 * <p>
 * All reads and writes run on a single thread in the order they are issued, so that a mailbox opened right after
 * taking an item never shows the item again.
 */
public class MailService implements Service<PaperAstraPlugin> {
    private final MailDao dao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> new Thread(runnable, "Yasmpp-Mail"));

    public MailService(MailDao dao) {
        this.dao = dao;
    }

    /**
     * Delivers the items to every player.
     */
    public void deliver(List<ItemStack> items) {
        var serialized = items.stream()
                .map(item -> Base64.getEncoder().encodeToString(item.serializeAsBytes()))
                .toList();
        run(() -> dao.insertDeliveries(serialized));
    }

    /**
     * @return the items the player has not taken yet, oldest first. Completes on the mail thread.
     */
    public CompletableFuture<List<MailItem>> mailbox(UUID playerId) {
        return CompletableFuture.supplyAsync(() -> dao.getMailbox(playerId).stream()
                .map(row -> {
                    try {
                        var item = ItemStack.deserializeBytes(Base64.getDecoder().decode(row.item()));
                        return new MailItem(row.deliveryId(), row.remaining() < 0 ? item : item.asQuantity(row.remaining()));
                    } catch (RuntimeException e) {
                        YasmpPlugin.LOGGER.log(Level.WARNING, "Can not read mail delivery " + row.deliveryId(), e);
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .toList(), executor);
    }

    /**
     * Saves how much of a delivery the player has left after taking from it.
     */
    public void setRemaining(UUID playerId, long deliveryId, int remaining) {
        run(() -> dao.setRemaining(playerId, deliveryId, remaining));
    }

    /**
     * Removes all deliveries, e.g. when the game is reset.
     */
    public void clear() {
        run(dao::deleteAll);
    }

    @Override
    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                YasmpPlugin.LOGGER.warning("Timed out while saving mail, recent changes may be lost");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void run(Runnable write) {
        executor.execute(() -> {
            try {
                write.run();
            } catch (Exception e) {
                YasmpPlugin.LOGGER.log(Level.SEVERE, "Failed to save mail", e);
            }
        });
    }
}
