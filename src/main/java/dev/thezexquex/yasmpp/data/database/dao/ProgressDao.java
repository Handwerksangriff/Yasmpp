package dev.thezexquex.yasmpp.data.database.dao;

import de.chojo.sadu.queries.api.call.Call;
import de.chojo.sadu.queries.api.configuration.QueryConfiguration;
import de.chojo.sadu.queries.call.adapter.UUIDAdapter;
import de.unknowncity.astralib.common.database.QueryConfigHolder;
import org.intellij.lang.annotations.Language;

import java.util.List;
import java.util.UUID;

public class ProgressDao extends QueryConfigHolder {

    public record ProgressRow(String key, long value, int stage) {
    }

    public record ContributionRow(String key, UUID playerId, long amount) {
    }

    public ProgressDao(QueryConfiguration config) {
        super(config);
    }

    public List<ProgressRow> getProgress() {
        @Language("sqlite")
        var query = """
                SELECT progress_key, value, stage FROM progress
                """;
        return config.query(query)
                .single()
                .map(row -> new ProgressRow(row.getString("progress_key"), row.getLong("value"), row.getInt("stage")))
                .all();
    }

    public List<ContributionRow> getContributions() {
        @Language("sqlite")
        var query = """
                SELECT progress_key, player_id, amount FROM progress_contribution
                """;
        return config.query(query)
                .single()
                .map(row -> new ContributionRow(
                        row.getString("progress_key"),
                        UUID.fromString(row.getString("player_id")),
                        row.getLong("amount")
                ))
                .all();
    }

    public void saveProgress(List<ProgressRow> rows) {
        if (rows.isEmpty()) {
            return;
        }
        @Language("sqlite")
        var query = """
                INSERT INTO progress (progress_key, value, stage) VALUES (:key, :value, :stage)
                ON CONFLICT (progress_key) DO UPDATE SET value = excluded.value, stage = excluded.stage
                """;
        config.query(query)
                .batch(rows.stream().map(row -> Call.call()
                        .bind("key", row.key())
                        .bind("value", row.value())
                        .bind("stage", row.stage())
                ))
                .insert();
    }

    public void saveContributions(List<ContributionRow> rows) {
        if (rows.isEmpty()) {
            return;
        }
        @Language("sqlite")
        var query = """
                INSERT INTO progress_contribution (progress_key, player_id, amount) VALUES (:key, :player_id, :amount)
                ON CONFLICT (progress_key, player_id) DO UPDATE SET amount = excluded.amount
                """;
        config.query(query)
                .batch(rows.stream().map(row -> Call.call()
                        .bind("key", row.key())
                        .bind("player_id", row.playerId(), UUIDAdapter.AS_STRING)
                        .bind("amount", row.amount())
                ))
                .insert();
    }

    public void deleteProgress(String key) {
        @Language("sqlite")
        var progressQuery = """
                DELETE FROM progress WHERE progress_key = :key
                """;
        @Language("sqlite")
        var contributionQuery = """
                DELETE FROM progress_contribution WHERE progress_key = :key
                """;
        config.query(progressQuery).single(Call.call().bind("key", key)).delete();
        config.query(contributionQuery).single(Call.call().bind("key", key)).delete();
    }

    public void deleteAllProgress() {
        @Language("sqlite")
        var progressQuery = """
                DELETE FROM progress
                """;
        @Language("sqlite")
        var contributionQuery = """
                DELETE FROM progress_contribution
                """;
        config.query(progressQuery).single().delete();
        config.query(contributionQuery).single().delete();
    }
}
