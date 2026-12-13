package dev.thezexquex.yasmpp.data.adapter;

import dev.thezexquex.yasmpp.data.entity.WorldLocation;
import org.bukkit.Location;
import org.bukkit.Server;

public class LocationAdapter  {

    public static WorldLocation asData(Location location) {
        return new WorldLocation(
                location.getWorld().getName(),
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch()
        );
    }

    public static Location adapt(WorldLocation data, Server server) {
        var world = data.world();
        var x = data.x();
        var y = data.y();
        var z = data.z();
        var yaw = data.yaw();
        var pitch = data.pitch();

        return new Location(server.getWorld(world), x, y, z, yaw, pitch);
    }
}
