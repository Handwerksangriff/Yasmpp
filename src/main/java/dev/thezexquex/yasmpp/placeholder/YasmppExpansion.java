package dev.thezexquex.yasmpp.placeholder;

import dev.thezexquex.yasmpp.YasmpPlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Must only be created if PlaceholderAPI is installed.
 */
public class YasmppExpansion extends PlaceholderExpansion {
    private final YasmpPlugin plugin;
    private final PlaceholderRegistry registry;

    public YasmppExpansion(YasmpPlugin plugin, PlaceholderRegistry registry) {
        this.plugin = plugin;
        this.registry = registry;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "yasmpp";
    }

    @Override
    public @NotNull String getAuthor() {
        return String.join(", ", plugin.getPluginMeta().getAuthors());
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        return registry.resolve(player, params);
    }
}
