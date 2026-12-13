package dev.thezexquex.yasmpp.modules.mail;

import org.bukkit.inventory.ItemStack;

/**
 * A delivery in the mailbox of a player.
 *
 * @param item the part of the delivery the player has not taken yet
 */
public record MailItem(long deliveryId, ItemStack item) {
}
