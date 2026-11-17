package dev.thezexquex.yasmpp.modules.progression.reward;

import dev.thezexquex.yasmpp.YasmpPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.NodePath;

import java.time.Duration;

/**
 * Announces a reward to all online players. Every part is optional.
 *
 * @param message  path of the chat message in the language file, separated by dots
 * @param title    path of the title in the language file, separated by dots
 * @param subtitle path of the subtitle in the language file, separated by dots
 * @param sound    sound key, e.g. {@code minecraft:ui.toast.challenge_complete}
 */
public record BroadcastReward(
        @Nullable String message,
        @Nullable String title,
        @Nullable String subtitle,
        @Nullable String sound
) implements Reward {

    @Override
    public void grant(YasmpPlugin plugin, TagResolver placeholders) {
        if (message != null) {
            plugin.messenger().broadcastMessage(path(message), placeholders);
        }
        plugin.getServer().getOnlinePlayers().forEach(player -> {
            if (title != null || subtitle != null) {
                player.showTitle(Title.title(
                        component(plugin, player, title, placeholders),
                        component(plugin, player, subtitle, placeholders),
                        Title.Times.times(Duration.ofSeconds(1), Duration.ofSeconds(3), Duration.ofSeconds(1))
                ));
            }
            if (sound != null) {
                player.playSound(player, sound, 1.0f, 1.0f);
            }
        });
    }

    private static Component component(YasmpPlugin plugin, Player player, @Nullable String dotted, TagResolver placeholders) {
        return dotted == null ? Component.empty() : plugin.messenger().component(player, path(dotted), placeholders);
    }

    private static NodePath path(String dotted) {
        return NodePath.path((Object[]) dotted.split("\\."));
    }
}
