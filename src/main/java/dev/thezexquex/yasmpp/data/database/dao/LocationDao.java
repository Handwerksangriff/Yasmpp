package dev.thezexquex.yasmpp.data.database.dao;

import de.chojo.sadu.queries.api.call.Call;
import de.chojo.sadu.queries.api.configuration.QueryConfiguration;
import de.unknowncity.astralib.common.database.QueryConfigHolder;
import dev.thezexquex.yasmpp.data.entity.NamedPosition;
import org.intellij.lang.annotations.Language;

import java.util.List;
import java.util.Optional;

public class LocationDao extends QueryConfigHolder {

    public LocationDao(QueryConfiguration queryConfiguration) {
        super(queryConfiguration);
    }

    public Optional<NamedPosition> getLocation(String id) {

        @Language("sql")
        var query = """
                SELECT id, world, x, y, z, yaw, pitch FROM location WHERE id = :id
                """;

        return config
                .query(query)
                .single(Call.call().bind("id", id))
                .mapAs(NamedPosition.class)
                .first();
    }

    public List<NamedPosition> getLocations() {

        @Language("sql")
        var query = """
                SELECT id, world, x, y, z, yaw, pitch FROM location
                """;

        return config
                .query(query)
                .single()
                .mapAs(NamedPosition.class)
                .all();
    }

    public boolean saveLocation(NamedPosition namedPosition) {

        @Language("sql")
        var query = """
                INSERT OR REPLACE INTO location(id, world, x, y, z, yaw, pitch) VALUES(:id, :world, :x, :y, :z, :yaw, :pitch)
                """;

        var location = namedPosition.worldLocation();
        var id = namedPosition.name();

        return config
                .query(query)
                .single(Call.call()
                        .bind("id", id)
                        .bind("world", location.world())
                        .bind("x", location.x())
                        .bind("y", location.y())
                        .bind("z", location.z())
                        .bind("yaw", location.yaw())
                        .bind("pitch", location.pitch())
                )
                .insert()
                .changed();
    }

    public boolean deleteLocation(String id) {

        @Language("sql")
        var query = """
                DELETE FROM location WHERE id = :id
                """;

        return config
                .query(query)
                .single(Call.call().bind("id", id))
                .delete()
                .changed();
    }
}
