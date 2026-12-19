package dev.thezexquex.yasmpp.modules.speaker;

import dev.thezexquex.yasmpp.Permissions;
import dev.thezexquex.yasmpp.YasmpPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Right-clicking a speaker opens its gui for admins.
 */
public class SpeakerInteractListener implements Listener {
    private final YasmpPlugin plugin;
    private final SpeakerService speakerService;
    private final PlaybackService playbackService;

    public SpeakerInteractListener(YasmpPlugin plugin, SpeakerService speakerService, PlaybackService playbackService) {
        this.plugin = plugin;
        this.speakerService = speakerService;
        this.playbackService = playbackService;
    }

    @EventHandler
    public void onInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        var player = event.getPlayer();
        speakerService.byEntity(event.getRightClicked()).ifPresent(speaker -> {
            event.setCancelled(true);
            if (player.hasPermission(Permissions.SPEAKER_MANAGE)) {
                SpeakerGui.open(plugin, speakerService, playbackService, player, speaker);
            }
        });
    }
}
