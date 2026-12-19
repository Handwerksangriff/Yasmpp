package dev.thezexquex.yasmpp.data.database.dao;

import de.chojo.sadu.queries.api.call.Call;
import de.chojo.sadu.queries.api.configuration.QueryConfiguration;
import de.unknowncity.astralib.common.database.QueryConfigHolder;
import dev.thezexquex.yasmpp.modules.speaker.SpeakerData;
import org.intellij.lang.annotations.Language;

import java.util.List;
import java.util.Optional;

public class SpeakerDao extends QueryConfigHolder {

    public SpeakerDao(QueryConfiguration config) {
        super(config);
    }

    public List<SpeakerData> getSpeakers() {
        @Language("sqlite")
        var query = """
                SELECT id, world, x, y, z, yaw, playlist FROM speaker
                """;
        return config.query(query)
                .single()
                .map(row -> new SpeakerData(
                        row.getLong("id"),
                        row.getString("world"),
                        row.getDouble("x"),
                        row.getDouble("y"),
                        row.getDouble("z"),
                        row.getFloat("yaw"),
                        row.getString("playlist")))
                .all();
    }

    /**
     * @return the id of the new speaker
     */
    public Optional<Long> insert(String world, double x, double y, double z, float yaw, String playlist) {
        @Language("sqlite")
        var query = """
                INSERT INTO speaker (world, x, y, z, yaw, playlist) VALUES (:world, :x, :y, :z, :yaw, :playlist)
                """;
        return config.query(query)
                .single(Call.call()
                        .bind("world", world)
                        .bind("x", x)
                        .bind("y", y)
                        .bind("z", z)
                        .bind("yaw", yaw)
                        .bind("playlist", playlist))
                .insertAndGetKeys()
                .keys()
                .stream()
                .findFirst();
    }

    public void setPlaylist(long id, String playlist) {
        @Language("sqlite")
        var query = """
                UPDATE speaker SET playlist = :playlist WHERE id = :id
                """;
        config.query(query)
                .single(Call.call().bind("id", id).bind("playlist", playlist))
                .update();
    }

    public void delete(long id) {
        @Language("sqlite")
        var query = """
                DELETE FROM speaker WHERE id = :id
                """;
        config.query(query)
                .single(Call.call().bind("id", id))
                .delete();
    }
}
