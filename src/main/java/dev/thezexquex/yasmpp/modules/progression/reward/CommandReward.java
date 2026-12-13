package dev.thezexquex.yasmpp.modules.progression.reward;

import dev.thezexquex.yasmpp.YasmpPlugin;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * Runs a command as the console, for everything the other rewards do not cover.
 *
 * @param command the command without the leading slash
 */
public record CommandReward(String command) implements Reward {

    @Override
    public void grant(YasmpPlugin plugin, TagResolver placeholders) {
        var server = plugin.getServer();
        server.dispatchCommand(server.getConsoleSender(), command);
    }
}
