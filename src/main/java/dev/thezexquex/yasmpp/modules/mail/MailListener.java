package dev.thezexquex.yasmpp.modules.mail;

import dev.thezexquex.yasmpp.YasmpPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.spongepowered.configurate.NodePath;

/**
 * Reminds players of the items waiting in their mailbox.
 */
public class MailListener implements Listener {
    private final YasmpPlugin plugin;
    private final MailService mailService;

    public MailListener(YasmpPlugin plugin, MailService mailService) {
        this.plugin = plugin;
        this.mailService = mailService;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        var player = event.getPlayer();
        mailService.mailbox(player.getUniqueId()).thenAccept(items -> {
            if (items.isEmpty()) {
                return;
            }
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) {
                    plugin.messenger().sendMessage(player, NodePath.path("event", "mail", "waiting"));
                }
            });
        });
    }
}
