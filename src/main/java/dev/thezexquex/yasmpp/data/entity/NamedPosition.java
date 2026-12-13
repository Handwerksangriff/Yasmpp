package dev.thezexquex.yasmpp.data.entity;

import de.chojo.sadu.mapper.annotation.MappingProvider;
import de.chojo.sadu.mapper.rowmapper.RowMapping;

public record NamedPosition(
        String name,
        WorldLocation worldLocation
) {
    @MappingProvider({"id", "world", "x", "y", "z", "yaw", "pitch"})
    public static RowMapping<NamedPosition> map() {
        return row -> new NamedPosition(
                row.getString("id"),
                new WorldLocation(
                        row.getString("world"),
                        row.getDouble("x"),
                        row.getDouble("y"),
                        row.getDouble("z"),
                        row.getFloat("yaw"),
                        row.getFloat("pitch")
                )
        );
    }
}