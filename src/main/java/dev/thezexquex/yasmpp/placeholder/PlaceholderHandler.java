package dev.thezexquex.yasmpp.placeholder;

import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.Nullable;

@FunctionalInterface
public interface PlaceholderHandler {

    /**
     * May be called off the main thread.
     *
     * @param params the placeholder without the {@code yasmpp_} identifier and the handler's prefix
     * @return the value, or null if the placeholder is unknown
     */
    @Nullable String resolve(@Nullable OfflinePlayer player, String params);
}
