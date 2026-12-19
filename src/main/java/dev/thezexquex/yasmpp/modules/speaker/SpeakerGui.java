package dev.thezexquex.yasmpp.modules.speaker;

import de.unknowncity.astralib.paper.api.item.ItemBuilder;
import dev.thezexquex.yasmpp.YasmpPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.NodePath;
import xyz.xenondevs.invui.gui.Gui;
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
 * Settings of a speaker: its playlist, starting and stopping the playlist for everyone, skipping a track for the admin
 * and removing the speaker.
 */
public class SpeakerGui {
    private static final String[] STRUCTURE = {
            "x x x x x x x x x",
            "x p x s x k x r x",
            "x x x x x x x x x"
    };
    private static final String[] SELECT_STRUCTURE = {
            "x x x x x x x x x",
            "x . . . . . . . x",
            "x . . . . . . . x",
            "x x < b n x > x x"
    };

    private final YasmpPlugin plugin;
    private final SpeakerService speakerService;
    private final PlaybackService playbackService;
    private final Player player;
    private final Speaker speaker;
    private final Item borderItem;

    private SpeakerGui(YasmpPlugin plugin, SpeakerService speakerService, PlaybackService playbackService, Player player, Speaker speaker) {
        this.plugin = plugin;
        this.speakerService = speakerService;
        this.playbackService = playbackService;
        this.player = player;
        this.speaker = speaker;
        this.borderItem = Item.simple(ItemBuilder.of(Material.BLACK_STAINED_GLASS_PANE).name(Component.empty()).item());
    }

    public static void open(YasmpPlugin plugin, SpeakerService speakerService, PlaybackService playbackService, Player player, Speaker speaker) {
        new SpeakerGui(plugin, speakerService, playbackService, player, speaker).showMain();
    }

    private void showMain() {
        var structure = new Structure(STRUCTURE)
                .addIngredient('x', borderItem)
                .addIngredient('p', Item.builder()
                        .setItemProvider(playlistItem())
                        .addClickHandler(_ -> showSelect())
                        .build())
                .addIngredient('s', Item.builder()
                        .setItemProvider(toggleItem())
                        .addClickHandler(_ -> toggle())
                        .build())
                .addIngredient('k', Item.builder()
                        .setItemProvider(skipItem())
                        .addClickHandler(_ -> skip())
                        .build())
                .addIngredient('r', Item.builder()
                        .setItemProvider(ItemBuilder.of(Material.BARRIER)
                                .name(message("remove", "name"))
                                .lore(messages("remove", "lore"))
                                .item())
                        .addClickHandler(click -> remove(click.clickType()))
                        .build());
        open(Gui.of(structure), message("title"));
    }

    private void showSelect() {
        var playlists = plugin.speakersConfiguration().main().playlists();
        var content = new ArrayList<Item>();
        playlists.forEach((id, playlist) -> content.add(Item.builder()
                .setItemProvider(ItemBuilder.of(id.equals(speaker.playlistId()) ? Material.MUSIC_DISC_CAT : Material.MUSIC_DISC_13)
                        .name(message("select", "entry", "name", playlistResolver(id, playlist)))
                        .lore(messages("select", "entry", "lore", playlistResolver(id, playlist)))
                        .glow(id.equals(speaker.playlistId()))
                        .item())
                .addClickHandler(_ -> assign(id))
                .build()));

        var structure = new Structure(SELECT_STRUCTURE)
                .addIngredient('x', borderItem)
                .addIngredient('.', Markers.CONTENT_LIST_SLOT_HORIZONTAL)
                .addIngredient('<', pageButton(-1, "previous"))
                .addIngredient('>', pageButton(1, "next"))
                .addIngredient('b', Item.builder()
                        .setItemProvider(ItemBuilder.of(Material.ARROW).name(message("select", "back")).item())
                        .addClickHandler(_ -> showMain())
                        .build())
                .addIngredient('n', Item.builder()
                        .setItemProvider(ItemBuilder.of(Material.STRUCTURE_VOID).name(message("select", "none")).item())
                        .addClickHandler(_ -> assign(null))
                        .build());
        open(PagedGui.ofItems(structure, content), message("select", "title"));
    }

    private void assign(@Nullable String playlistId) {
        speakerService.setPlaylist(speaker, playlistId);
        showMain();
    }

    private void toggle() {
        var playlistId = speaker.playlistId();
        var playlists = plugin.speakersConfiguration().main().playlists();
        var playlist = playlistId == null ? null : playlists.get(playlistId);
        if (playlist == null) {
            return;
        }
        playlists.put(playlistId, playlist.withEnabled(!playlist.enabled()));
        plugin.speakersConfiguration().save();
        playbackService.reload();
        showMain();
    }

    private void skip() {
        var playlistId = speaker.playlistId();
        if (playlistId == null || !playbackService.skip(player, playlistId)) {
            plugin.messenger().sendMessage(player, NodePath.path("command", "speaker", "not-listening"));
            return;
        }
        showMain();
    }

    private void remove(ClickType clickType) {
        if (!clickType.isShiftClick()) {
            return;
        }
        speakerService.remove(speaker);
        player.closeInventory();
        plugin.messenger().sendMessage(player, NodePath.path("command", "speaker", "removed"),
                Placeholder.unparsed("id", String.valueOf(speaker.id())));
    }

    private ItemWrapper playlistItem() {
        var playlistId = speaker.playlistId();
        var playlist = playlistId == null ? null : plugin.speakersConfiguration().main().playlists().get(playlistId);
        if (playlist == null) {
            return new ItemWrapper(ItemBuilder.of(Material.NOTE_BLOCK)
                    .name(message("playlist", "name", Placeholder.component("playlist", message("playlist", "none"))))
                    .lore(messages("playlist", "lore-none"))
                    .item());
        }
        return new ItemWrapper(ItemBuilder.of(Material.NOTE_BLOCK)
                .name(message("playlist", "name", playlistResolver(playlistId, playlist)))
                .lore(messages("playlist", "lore", playlistResolver(playlistId, playlist)))
                .item());
    }

    private ItemWrapper toggleItem() {
        var playlistId = speaker.playlistId();
        var playlist = playlistId == null ? null : plugin.speakersConfiguration().main().playlists().get(playlistId);
        if (playlist == null) {
            return new ItemWrapper(ItemBuilder.of(Material.GRAY_DYE).name(message("toggle", "no-playlist")).item());
        }
        var state = playlist.enabled() ? "enabled" : "disabled";
        return new ItemWrapper(ItemBuilder.of(playlist.enabled() ? Material.LIME_DYE : Material.RED_DYE)
                .name(message("toggle", state, "name"))
                .lore(messages("toggle", state, "lore"))
                .item());
    }

    private ItemWrapper skipItem() {
        var playlistId = speaker.playlistId();
        var builder = ItemBuilder.of(Material.FEATHER).name(message("skip", "name"));
        if (playlistId == null || !playbackService.isListening(player, playlistId)) {
            return new ItemWrapper(builder.lore(messages("skip", "lore-idle")).item());
        }
        var track = playbackService.currentTrack(player, playlistId)
                .map(Track::displayComponent)
                .orElseGet(() -> message("skip", "pause"));
        return new ItemWrapper(builder.lore(messages("skip", "lore", Placeholder.component("track", track))).item());
    }

    private TagResolver playlistResolver(String id, Playlist playlist) {
        return TagResolver.resolver(
                Placeholder.component("playlist", playlist.displayComponent(id)),
                Placeholder.unparsed("playlist-id", id),
                Placeholder.unparsed("tracks", String.valueOf(playlist.tracks().size())),
                Placeholder.unparsed("volume", String.valueOf(playlist.volume())),
                Placeholder.unparsed("speakers", String.valueOf(speakerService.countUsing(id))),
                Placeholder.component("state", message("state", playlist.enabled() ? "enabled" : "disabled"))
        );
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

    private void open(Gui gui, Component title) {
        Window.builder()
                .setUpperGui(gui)
                .setTitle(title)
                .build(player)
                .open();
    }

    private Component message(Object... path) {
        return message(path, TagResolver.empty());
    }

    private Component message(String first, String second, TagResolver resolver) {
        return message(new Object[]{first, second}, resolver);
    }

    private Component message(String first, String second, String third, TagResolver resolver) {
        return message(new Object[]{first, second, third}, resolver);
    }

    private Component message(Object[] path, TagResolver resolver) {
        return plugin.messenger().component(player, guiPath(path), resolver, idResolver());
    }

    private List<Component> messages(Object... path) {
        return messages(path, TagResolver.empty());
    }

    private List<Component> messages(String first, String second, TagResolver resolver) {
        return messages(new Object[]{first, second}, resolver);
    }

    private List<Component> messages(String first, String second, String third, TagResolver resolver) {
        return messages(new Object[]{first, second, third}, resolver);
    }

    private List<Component> messages(Object[] path, TagResolver resolver) {
        return plugin.messenger().componentList(player, guiPath(path), resolver, idResolver());
    }

    private TagResolver idResolver() {
        return Placeholder.unparsed("id", String.valueOf(speaker.id()));
    }

    private static NodePath guiPath(Object[] path) {
        var full = new Object[path.length + 2];
        full[0] = "gui";
        full[1] = "speaker";
        System.arraycopy(path, 0, full, 2, path.length);
        return NodePath.path(full);
    }
}
