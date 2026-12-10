package dev.thezexquex.yasmpp.modules.mail;

import de.unknowncity.astralib.paper.api.item.ItemBuilder;
import dev.thezexquex.yasmpp.YasmpPlugin;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.spongepowered.configurate.NodePath;
import xyz.xenondevs.invui.gui.Markers;
import xyz.xenondevs.invui.gui.PagedGui;
import xyz.xenondevs.invui.gui.Structure;
import xyz.xenondevs.invui.item.BoundItem;
import xyz.xenondevs.invui.item.Item;
import xyz.xenondevs.invui.item.ItemWrapper;
import xyz.xenondevs.invui.window.Window;

import java.util.ArrayList;
import java.util.List;

/**
 * The mailbox of a player. Clicking an item moves it into the inventory, what does not fit stays in the mailbox.
 */
public class MailboxGui {
    private static final String[] STRUCTURE = {
            "x x x x x x x x x",
            "x . . . . . . . x",
            "x . . . . . . . x",
            "x . . . . . . . x",
            "x x < x a x > x x"
    };

    private final YasmpPlugin plugin;
    private final MailService mailService;
    private final Player player;
    private final List<MailItem> items;
    private PagedGui<Item> gui;

    private MailboxGui(YasmpPlugin plugin, MailService mailService, Player player, List<MailItem> items) {
        this.plugin = plugin;
        this.mailService = mailService;
        this.player = player;
        this.items = new ArrayList<>(items);
    }

    /**
     * Loads the mailbox and opens it, or tells the player that it is empty.
     */
    public static void open(YasmpPlugin plugin, MailService mailService, Player player) {
        mailService.mailbox(player.getUniqueId()).thenAccept(items ->
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (!player.isOnline()) {
                        return;
                    }
                    if (items.isEmpty()) {
                        plugin.messenger().sendMessage(player, NodePath.path("command", "post", "empty"));
                        return;
                    }
                    new MailboxGui(plugin, mailService, player, items).show();
                }));
    }

    private void show() {
        var borderItem = ItemBuilder.of(Material.BLACK_STAINED_GLASS_PANE).name(Component.empty()).item();
        var backgroundItem = ItemBuilder.of(Material.GRAY_STAINED_GLASS_PANE).name(Component.empty()).item();

        var structure = new Structure(STRUCTURE)
                .addIngredient('x', Item.simple(borderItem))
                .addIngredient('.', Markers.CONTENT_LIST_SLOT_HORIZONTAL)
                .addIngredient('<', pageButton(-1, "previous"))
                .addIngredient('>', pageButton(1, "next"))
                .addIngredient('a', Item.builder()
                        .setItemProvider(ItemBuilder.of(Material.CHEST)
                                .name(plugin.messenger().component(player, NodePath.path("gui", "mail", "take-all")))
                                .item())
                        .addClickHandler(_ -> takeAll())
                        .build());

        gui = PagedGui.ofItems(structure, contentItems());
        gui.setBackground(new ItemWrapper(backgroundItem));

        Window.builder()
                .setUpperGui(gui)
                .setTitle(plugin.messenger().component(player, NodePath.path("gui", "mail", "title")))
                .build(player)
                .open();
    }

    private Item pageButton(int direction, String name) {
        return BoundItem.pagedBuilder()
                .setItemProvider(new ItemWrapper(ItemBuilder.of(Material.ARROW)
                        .name(plugin.messenger().component(player, NodePath.path("gui", "page", name)))
                        .item()))
                .addClickHandler((_, pagedGui, _) -> {
                    var page = pagedGui.getPage() + direction;
                    if (page >= 0 && page < pagedGui.getPageCount()) {
                        pagedGui.setPage(page);
                    }
                })
                .build();
    }

    private List<Item> contentItems() {
        return items.stream()
                .map(mailItem -> Item.builder()
                        .setItemProvider(mailItem.item().clone())
                        .addClickHandler(_ -> {
                            if (!take(mailItem.deliveryId())) {
                                plugin.messenger().sendMessage(player, NodePath.path("command", "post", "inventory-full"));
                            }
                            gui.setContent(contentItems());
                        })
                        .build())
                .toList();
    }

    private void takeAll() {
        for (var mailItem : List.copyOf(items)) {
            if (!take(mailItem.deliveryId())) {
                plugin.messenger().sendMessage(player, NodePath.path("command", "post", "inventory-full"));
                break;
            }
        }
        gui.setContent(contentItems());
    }

    /**
     * Moves as much of the delivery into the inventory as fits.
     *
     * @return whether anything was taken
     */
    private boolean take(long deliveryId) {
        var index = indexOf(deliveryId);
        if (index < 0) {
            return true;
        }
        var stack = items.get(index).item();
        var leftover = player.getInventory().addItem(stack.clone()).values().stream()
                .mapToInt(ItemStack::getAmount)
                .sum();
        if (leftover >= stack.getAmount()) {
            return false;
        }
        mailService.setRemaining(player.getUniqueId(), deliveryId, leftover);
        if (leftover == 0) {
            items.remove(index);
        } else {
            items.set(index, new MailItem(deliveryId, stack.asQuantity(leftover)));
        }
        return leftover == 0;
    }

    private int indexOf(long deliveryId) {
        for (var i = 0; i < items.size(); i++) {
            if (items.get(i).deliveryId() == deliveryId) {
                return i;
            }
        }
        return -1;
    }
}
