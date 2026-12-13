package dev.thezexquex.yasmpp.modules.progression.reward;

import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.modules.mail.MailService;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.spongepowered.configurate.NodePath;

import java.util.List;

/**
 * Delivers items to the mailbox of every player, players who join later included. Each player can collect them once with {@code /post}.
 *
 * @param items the items every player receives
 */
public record ItemReward(List<ConfiguredItem> items) implements Reward {

    @Override
    public void grant(YasmpPlugin plugin, TagResolver placeholders) {
        var mailService = plugin.serviceRegistry().getRegistered(MailService.class);
        if (mailService.isEmpty()) {
            YasmpPlugin.LOGGER.warning("Can not grant item reward, the mail service is not running");
            return;
        }
        try {
            mailService.get().deliver(items.stream().flatMap(item -> item.toItemStacks().stream()).toList());
        } catch (IllegalArgumentException e) {
            YasmpPlugin.LOGGER.warning("Can not grant item reward: " + e.getMessage());
            return;
        }
        plugin.messenger().broadcastMessage(NodePath.path("event", "mail", "delivered"), placeholders);
    }

    @Override
    public void validate() {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("An item reward needs at least one item");
        }
        items.forEach(ConfiguredItem::toItemStack);
    }
}
