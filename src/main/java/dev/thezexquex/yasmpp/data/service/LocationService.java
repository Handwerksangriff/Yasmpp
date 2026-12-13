package dev.thezexquex.yasmpp.data.service;

import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.data.adapter.LocationAdapter;
import dev.thezexquex.yasmpp.data.database.dao.LocationDao;
import dev.thezexquex.yasmpp.data.entity.NamedPosition;
import org.bukkit.Location;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class LocationService {
    private final LocationDao locationDao;
    private final Map<String, NamedPosition> locationCache;

    public LocationService(LocationDao locationDao) {
        this.locationDao = locationDao;
        this.locationCache = new ConcurrentHashMap<>();
    }

    public Optional<NamedPosition> getLocation(String id) {
        return Optional.ofNullable(locationCache.get(id));
    }

    public void loadLocations() {
        CompletableFuture.supplyAsync(locationDao::getLocations)
                .thenAccept(locations -> locations.forEach(position -> locationCache.putIfAbsent(position.name(), position)))
                .exceptionally(throwable -> {
                    YasmpPlugin.LOGGER.log(Level.SEVERE, "Failed to load locations", throwable);
                    return null;
                });
    }

    public CompletableFuture<Boolean> saveLocation(String id, Location location) {
        var namedPosition = new NamedPosition(id, LocationAdapter.asData(location));

        locationCache.put(id, namedPosition);
        return CompletableFuture.supplyAsync(() -> locationDao.saveLocation(namedPosition))
                .exceptionally(throwable -> {
                    YasmpPlugin.LOGGER.log(Level.SEVERE, "Failed to save location ", throwable);
                    return false;
                });
    }

    public CompletableFuture<Boolean> deleteLocation(String id) {
        locationCache.remove(id);
        return CompletableFuture.supplyAsync(() -> locationDao.deleteLocation(id))
                .exceptionally(throwable -> {
                    YasmpPlugin.LOGGER.log(Level.SEVERE, "Failed to delete location ", throwable);
                    return false;
                });
    }
}
