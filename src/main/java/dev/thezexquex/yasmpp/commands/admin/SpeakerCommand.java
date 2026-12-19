package dev.thezexquex.yasmpp.commands.admin;

import de.unknowncity.astralib.paper.api.command.PaperCommand;
import dev.thezexquex.yasmpp.Permissions;
import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.modules.speaker.PlaybackService;
import dev.thezexquex.yasmpp.modules.speaker.Speaker;
import dev.thezexquex.yasmpp.modules.speaker.SpeakerGui;
import dev.thezexquex.yasmpp.modules.speaker.SpeakerService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.suggestion.Suggestion;
import org.spongepowered.configurate.NodePath;

import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.incendo.cloud.parser.standard.LongParser.longParser;
import static org.incendo.cloud.parser.standard.StringParser.stringParser;

/**
 * Placing and removing speakers. Everything else about a speaker is set in its gui, opened by right-clicking it.
 */
public class SpeakerCommand extends PaperCommand<YasmpPlugin> {
    /** Distance within which /speaker remove and /speaker gui find the nearest speaker. */
    private static final double NEARBY_DISTANCE = 5;

    private final SpeakerService speakerService;
    private final PlaybackService playbackService;

    public SpeakerCommand(YasmpPlugin plugin, SpeakerService speakerService, PlaybackService playbackService) {
        super(plugin);
        this.speakerService = speakerService;
        this.playbackService = playbackService;
    }

    @Override
    public void apply(CommandManager<CommandSender> commandManager) {
        var base = commandManager.commandBuilder("speaker").permission(Permissions.SPEAKER_MANAGE);

        commandManager.command(base.literal("place")
                .required("playlist", stringParser(), (_, _) -> PlaylistCommand.playlistSuggestions(plugin))
                .senderType(Player.class)
                .handler(this::handlePlace));

        commandManager.command(base.literal("remove")
                .optional("id", longParser(1))
                .senderType(Player.class)
                .handler(this::handleRemove));

        commandManager.command(base.literal("gui")
                .optional("id", longParser(1))
                .senderType(Player.class)
                .handler(this::handleGui));

        commandManager.command(base.literal("list")
                .handler(this::handleList));

        commandManager.command(base.literal("tp")
                .required("id", longParser(1), (_, _) -> speakerSuggestions())
                .senderType(Player.class)
                .handler(this::handleTeleport));
    }

    private void handlePlace(@NonNull CommandContext<Player> context) {
        var player = context.sender();
        String playlistId = context.get("playlist");
        if (!plugin.speakersConfiguration().main().playlists().containsKey(playlistId)) {
            plugin.messenger().sendMessage(player, NodePath.path("command", "playlist", "not-found"),
                    Placeholder.unparsed("playlist-id", playlistId));
            return;
        }
        speakerService.place(player.getLocation(), playlistId).thenAccept(speaker -> {
            if (speaker.isEmpty()) {
                plugin.messenger().sendMessage(player, NodePath.path("command", "speaker", "place-failed"));
                return;
            }
            plugin.messenger().sendMessage(player, NodePath.path("command", "speaker", "placed"), resolver(player, speaker.get()));
        });
    }

    private void handleRemove(@NonNull CommandContext<Player> context) {
        var player = context.sender();
        find(context).ifPresent(speaker -> {
            speakerService.remove(speaker);
            plugin.messenger().sendMessage(player, NodePath.path("command", "speaker", "removed"), resolver(player, speaker));
        });
    }

    private void handleGui(@NonNull CommandContext<Player> context) {
        find(context).ifPresent(speaker -> SpeakerGui.open(plugin, speakerService, playbackService, context.sender(), speaker));
    }

    private void handleList(@NonNull CommandContext<CommandSender> context) {
        var sender = context.sender();
        var speakers = speakerService.speakers();
        if (speakers.isEmpty()) {
            plugin.messenger().sendMessage(sender, NodePath.path("command", "speaker", "list-empty"));
            return;
        }
        plugin.messenger().sendMessage(sender, NodePath.path("command", "speaker", "list-header"),
                Placeholder.unparsed("count", String.valueOf(speakers.size())));
        for (var speaker : speakers) {
            plugin.messenger().sendMessage(sender, NodePath.path("command", "speaker", "list-entry"), resolver(sender, speaker));
        }
    }

    private void handleTeleport(@NonNull CommandContext<Player> context) {
        var player = context.sender();
        long id = context.get("id");
        var speaker = speakerService.speaker(id);
        var location = speaker.map(Speaker::location).orElse(null);
        if (location == null) {
            plugin.messenger().sendMessage(player, NodePath.path("command", "speaker", "not-found"),
                    Placeholder.unparsed("id", String.valueOf(id)));
            return;
        }
        player.teleportAsync(location).thenAccept(success -> {
            if (success) {
                plugin.messenger().sendMessage(player, NodePath.path("command", "speaker", "teleported"), resolver(player, speaker.get()));
            }
        });
    }

    /**
     * @return the speaker with the given id, or the nearest one if no id was given. Tells the player if there is none.
     */
    private Optional<Speaker> find(CommandContext<Player> context) {
        var player = context.sender();
        Optional<Long> id = context.optional("id");
        if (id.isPresent()) {
            var speaker = speakerService.speaker(id.get());
            if (speaker.isEmpty()) {
                plugin.messenger().sendMessage(player, NodePath.path("command", "speaker", "not-found"),
                        Placeholder.unparsed("id", String.valueOf(id.get())));
            }
            return speaker;
        }
        var speaker = speakerService.nearest(player.getLocation(), NEARBY_DISTANCE);
        if (speaker.isEmpty()) {
            plugin.messenger().sendMessage(player, NodePath.path("command", "speaker", "none-nearby"));
        }
        return speaker;
    }

    private TagResolver resolver(CommandSender sender, Speaker speaker) {
        var playlistId = speaker.playlistId();
        var playlist = playlistId == null ? null : plugin.speakersConfiguration().main().playlists().get(playlistId);
        Component playlistName;
        if (playlist != null) {
            playlistName = playlist.displayComponent(playlistId);
        } else if (playlistId != null) {
            playlistName = Component.text(playlistId);
        } else {
            playlistName = plugin.messenger().component(plugin.language(sender), NodePath.path("command", "speaker", "no-playlist"));
        }
        return TagResolver.resolver(
                // Parsed, so that it is resolved in click events as well
                Placeholder.parsed("id", String.valueOf(speaker.id())),
                Placeholder.component("playlist", playlistName),
                Placeholder.unparsed("world", speaker.worldName()),
                Placeholder.unparsed("x", String.format(Locale.ROOT, "%.1f", speaker.x())),
                Placeholder.unparsed("y", String.format(Locale.ROOT, "%.1f", speaker.y())),
                Placeholder.unparsed("z", String.format(Locale.ROOT, "%.1f", speaker.z()))
        );
    }

    private CompletableFuture<Iterable<Suggestion>> speakerSuggestions() {
        return CompletableFuture.completedFuture(speakerService.speakers().stream()
                .map(speaker -> Suggestion.suggestion(String.valueOf(speaker.id())))
                .toList());
    }
}
