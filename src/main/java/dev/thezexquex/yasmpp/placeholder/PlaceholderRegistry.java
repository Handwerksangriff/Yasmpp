package dev.thezexquex.yasmpp.placeholder;

import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Collects the placeholders of all modules, so that they can share the {@code yasmpp} identifier.
 * Free of PlaceholderAPI classes, so modules can register handlers whether it is installed or not.
 */
public class PlaceholderRegistry {
    private final Map<String, PlaceholderHandler> handlers = new ConcurrentHashMap<>();

    /**
     * @param prefix e.g. {@code goal_} for {@code %yasmpp_goal_...%}
     */
    public void register(String prefix, PlaceholderHandler handler) {
        handlers.put(prefix, handler);
    }

    public @Nullable String resolve(@Nullable OfflinePlayer player, String params) {
        for (var entry : handlers.entrySet()) {
            if (params.startsWith(entry.getKey())) {
                return entry.getValue().resolve(player, params.substring(entry.getKey().length()));
            }
        }
        return null;
    }
}
