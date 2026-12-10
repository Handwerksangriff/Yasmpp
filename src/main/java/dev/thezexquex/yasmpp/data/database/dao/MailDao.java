package dev.thezexquex.yasmpp.data.database.dao;

import de.chojo.sadu.queries.api.call.Call;
import de.chojo.sadu.queries.api.configuration.QueryConfiguration;
import de.chojo.sadu.queries.call.adapter.UUIDAdapter;
import de.unknowncity.astralib.common.database.QueryConfigHolder;
import org.intellij.lang.annotations.Language;

import java.util.List;
import java.util.UUID;

/**
 * Items are stored as Base64 of {@link org.bukkit.inventory.ItemStack#serializeAsBytes()}.
 */
public class MailDao extends QueryConfigHolder {

    /**
     * @param remaining the amount the player has left, -1 if the player has not taken anything yet
     */
    public record MailRow(long deliveryId, String item, int remaining) {
    }

    public MailDao(QueryConfiguration config) {
        super(config);
    }

    public void insertDeliveries(List<String> items) {
        if (items.isEmpty()) {
            return;
        }
        @Language("sqlite")
        var query = """
                INSERT INTO mail_delivery (item) VALUES (:item)
                """;
        config.query(query)
                .batch(items.stream().map(item -> Call.call().bind("item", item)))
                .insert();
    }

    /**
     * @return the deliveries the player has not taken completely, oldest first
     */
    public List<MailRow> getMailbox(UUID playerId) {
        @Language("sqlite")
        var query = """
                SELECT d.id, d.item, COALESCE(r.remaining, -1) AS remaining
                FROM mail_delivery d
                LEFT JOIN mail_receipt r ON r.delivery_id = d.id AND r.player_id = :player_id
                WHERE r.remaining IS NULL OR r.remaining > 0
                ORDER BY d.id
                """;
        return config.query(query)
                .single(Call.call().bind("player_id", playerId, UUIDAdapter.AS_STRING))
                .map(row -> new MailRow(row.getLong("id"), row.getString("item"), row.getInt("remaining")))
                .all();
    }

    public void setRemaining(UUID playerId, long deliveryId, int remaining) {
        @Language("sqlite")
        var query = """
                INSERT INTO mail_receipt (player_id, delivery_id, remaining) VALUES (:player_id, :delivery_id, :remaining)
                ON CONFLICT (player_id, delivery_id) DO UPDATE SET remaining = excluded.remaining
                """;
        config.query(query)
                .single(Call.call()
                        .bind("player_id", playerId, UUIDAdapter.AS_STRING)
                        .bind("delivery_id", deliveryId)
                        .bind("remaining", remaining))
                .insert();
    }

    public void deleteAll() {
        @Language("sqlite")
        var receiptQuery = """
                DELETE FROM mail_receipt
                """;
        @Language("sqlite")
        var deliveryQuery = """
                DELETE FROM mail_delivery
                """;
        config.query(receiptQuery).single().delete();
        config.query(deliveryQuery).single().delete();
    }
}
