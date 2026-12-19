package dev.thezexquex.yasmpp.commands.admin;

import de.unknowncity.astralib.paper.api.command.PaperCommand;
import dev.thezexquex.yasmpp.Permissions;
import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.modules.speaker.PauseRange;
import dev.thezexquex.yasmpp.modules.speaker.PlaybackService;
import dev.thezexquex.yasmpp.modules.speaker.Playlist;
import dev.thezexquex.yasmpp.modules.speaker.SpeakerService;
import dev.thezexquex.yasmpp.modules.speaker.Track;
import dev.thezexquex.yasmpp.util.DurationFormat;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.suggestion.Suggestion;
import org.spongepowered.configurate.NodePath;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

import static org.incendo.cloud.parser.standard.BooleanParser.booleanParser;
import static org.incendo.cloud.parser.standard.DoubleParser.doubleParser;
import static org.incendo.cloud.parser.standard.FloatParser.floatParser;
import static org.incendo.cloud.parser.standard.IntegerParser.integerParser;
import static org.incendo.cloud.parser.standard.StringParser.greedyStringParser;
import static org.incendo.cloud.parser.standard.StringParser.stringParser;

/**
 * Managing the playlists in speakers.yml ingame. Every change is saved to the file right away.
 */
public class PlaylistCommand extends PaperCommand<YasmpPlugin> {
    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_-]+");

    private final SpeakerService speakerService;
    private final PlaybackService playbackService;

    public PlaylistCommand(YasmpPlugin plugin, SpeakerService speakerService, PlaybackService playbackService) {
        super(plugin);
        this.speakerService = speakerService;
        this.playbackService = playbackService;
    }

    static CompletableFuture<Iterable<Suggestion>> playlistSuggestions(YasmpPlugin plugin) {
        return CompletableFuture.completedFuture(plugin.speakersConfiguration().main().playlists().keySet().stream()
                .map(Suggestion::suggestion)
                .toList());
    }

    @Override
    public void apply(CommandManager<CommandSender> commandManager) {
        var base = commandManager.commandBuilder("playlist").permission(Permissions.PLAYLIST_MANAGE);
        commandManager.command(base.literal("create")
                .required("id", stringParser())
                .optional("name", greedyStringParser())
                .handler(this::handleCreate));

        commandManager.command(base.literal("delete")
                .required("playlist", stringParser(), (_, _) -> playlistSuggestions(plugin))
                .handler(this::handleDelete));

        commandManager.command(base.literal("list")
                .handler(this::handleList));

        commandManager.command(base.literal("info")
                .required("playlist", stringParser(), (_, _) -> playlistSuggestions(plugin))
                .handler(this::handleInfo));

        commandManager.command(base.literal("start")
                .required("playlist", stringParser(), (_, _) -> playlistSuggestions(plugin))
                .handler(context -> handleEnabled(context, true)));

        commandManager.command(base.literal("stop")
                .required("playlist", stringParser(), (_, _) -> playlistSuggestions(plugin))
                .handler(context -> handleEnabled(context, false)));

        commandManager.command(base.literal("skip")
                .required("playlist", stringParser(), (_, _) -> playlistSuggestions(plugin))
                .senderType(Player.class)
                .handler(this::handleSkip));

        commandManager.command(base.literal("addtrack")
                .required("playlist", stringParser(), (_, _) -> playlistSuggestions(plugin))
                .required("sound", stringParser())
                .required("length", stringParser())
                .optional("name", greedyStringParser())
                .handler(this::handleAddTrack));

        commandManager.command(base.literal("removetrack")
                .required("playlist", stringParser(), (_, _) -> playlistSuggestions(plugin))
                .required("index", integerParser(1))
                .handler(this::handleRemoveTrack));

        commandManager.command(base.literal("movetrack")
                .required("playlist", stringParser(), (_, _) -> playlistSuggestions(plugin))
                .required("index", integerParser(1))
                .required("to", integerParser(1))
                .handler(this::handleMoveTrack));

        var set = base.literal("set").required("playlist", stringParser(), (_, _) -> playlistSuggestions(plugin));

        commandManager.command(set.literal("name")
                .required("value", greedyStringParser())
                .handler(context -> handleSet(context, "name", playlist -> playlist.withDisplayName(context.get("value")))));

        commandManager.command(set.literal("shuffle")
                .required("value", booleanParser())
                .handler(context -> handleSet(context, "shuffle", playlist -> playlist.withShuffle(context.get("value")))));

        commandManager.command(set.literal("volume")
                .required("value", floatParser(0.01f))
                .handler(context -> handleSet(context, "volume", playlist -> playlist.withVolume(context.get("value")))));

        commandManager.command(set.literal("radius")
                .required("value", doubleParser(1))
                .handler(context -> handleSet(context, "radius", playlist -> playlist.withActivationRadius(context.get("value")))));

        commandManager.command(set.literal("linger")
                .required("value", stringParser())
                .handler(context -> parseDuration(context, "value").ifPresent(linger ->
                        handleSet(context, "linger", playlist -> playlist.withLinger(linger)))));

        commandManager.command(set.literal("pause")
                .required("min", stringParser())
                .required("max", stringParser())
                .handler(context -> parseDuration(context, "min").ifPresent(min ->
                        parseDuration(context, "max").ifPresent(max ->
                                handleSet(context, "pause", playlist -> playlist.withPause(new PauseRange(min, max)))))));
    }

    private void handleCreate(@NonNull CommandContext<CommandSender> context) {
        var sender = context.sender();
        String id = context.get("id");
        if (!ID_PATTERN.matcher(id).matches()) {
            plugin.messenger().sendMessage(sender, path("invalid-id"));
            return;
        }
        var playlists = plugin.speakersConfiguration().main().playlists();
        if (playlists.containsKey(id)) {
            plugin.messenger().sendMessage(sender, path("exists"), Placeholder.unparsed("playlist-id", id));
            return;
        }
        var playlist = Playlist.create(context.<String>optional("name").orElse(id));
        playlists.put(id, playlist);
        save();
        plugin.messenger().sendMessage(sender, path("created"), resolver(sender, id, playlist));
    }

    private void handleDelete(@NonNull CommandContext<CommandSender> context) {
        var sender = context.sender();
        find(context).ifPresent(playlist -> {
            String id = context.get("playlist");
            plugin.speakersConfiguration().main().playlists().remove(id);
            save();
            plugin.messenger().sendMessage(sender, path("deleted"), resolver(sender, id, playlist));
        });
    }

    private void handleList(@NonNull CommandContext<CommandSender> context) {
        var sender = context.sender();
        var playlists = plugin.speakersConfiguration().main().playlists();
        if (playlists.isEmpty()) {
            plugin.messenger().sendMessage(sender, path("list-empty"));
            return;
        }
        plugin.messenger().sendMessage(sender, path("list-header"), Placeholder.unparsed("count", String.valueOf(playlists.size())));
        playlists.forEach((id, playlist) -> plugin.messenger().sendMessage(sender, path("list-entry"), resolver(sender, id, playlist)));
    }

    private void handleInfo(@NonNull CommandContext<CommandSender> context) {
        var sender = context.sender();
        find(context).ifPresent(playlist -> {
            String id = context.get("playlist");
            plugin.messenger().sendMessage(sender, path("info"), resolver(sender, id, playlist));
            if (playlist.tracks().isEmpty()) {
                plugin.messenger().sendMessage(sender, path("no-tracks"));
                return;
            }
            var tracks = playlist.tracks();
            for (var i = 0; i < tracks.size(); i++) {
                var track = tracks.get(i);
                plugin.messenger().sendMessage(sender, path(track.valid() ? "track-entry" : "track-entry-invalid"),
                        resolver(sender, id, playlist), trackResolver(i, track));
            }
        });
    }

    private void handleEnabled(@NonNull CommandContext<CommandSender> context, boolean enabled) {
        handleSet(context, enabled ? "started" : "stopped", playlist -> playlist.withEnabled(enabled));
    }

    private void handleSkip(@NonNull CommandContext<Player> context) {
        var player = context.sender();
        String id = context.get("playlist");
        if (!playbackService.skip(player, id)) {
            plugin.messenger().sendMessage(player, NodePath.path("command", "speaker", "not-listening"));
            return;
        }
        plugin.messenger().sendMessage(player, NodePath.path("command", "speaker", "skipped"));
    }

    private void handleAddTrack(@NonNull CommandContext<CommandSender> context) {
        var sender = context.sender();
        String sound = context.get("sound");
        if (!Key.parseable(sound)) {
            plugin.messenger().sendMessage(sender, path("invalid-sound"), Placeholder.unparsed("sound", sound));
            return;
        }
        parseDuration(context, "length").ifPresent(length -> {
            var track = new Track(Key.key(sound).asString(), length, context.<String>optional("name").orElse(null));
            if (track.parsedLength().isEmpty()) {
                plugin.messenger().sendMessage(sender, path("invalid-duration"), Placeholder.unparsed("duration", length));
                return;
            }
            handleSet(context, "track-added", playlist -> playlist.withTrackAdded(track),
                    trackResolver(-1, track));
        });
    }

    private void handleRemoveTrack(@NonNull CommandContext<CommandSender> context) {
        find(context).ifPresent(playlist -> {
            int index = context.<Integer>get("index") - 1;
            if (!checkIndex(context.sender(), playlist, index)) {
                return;
            }
            var tracks = new ArrayList<>(playlist.tracks());
            var removed = tracks.remove(index);
            handleSet(context, "track-removed", current -> current.withTracks(tracks), trackResolver(index, removed));
        });
    }

    private void handleMoveTrack(@NonNull CommandContext<CommandSender> context) {
        find(context).ifPresent(playlist -> {
            int index = context.<Integer>get("index") - 1;
            int to = context.<Integer>get("to") - 1;
            if (!checkIndex(context.sender(), playlist, index) || !checkIndex(context.sender(), playlist, to)) {
                return;
            }
            var tracks = new ArrayList<>(playlist.tracks());
            var moved = tracks.remove(index);
            tracks.add(to, moved);
            handleSet(context, "track-moved", current -> current.withTracks(tracks), trackResolver(to, moved));
        });
    }

    /**
     * Changes the playlist, saves it and applies the change to the running playbacks.
     *
     * @param message key of the success message in command.playlist
     */
    private void handleSet(CommandContext<? extends CommandSender> context, String message, UnaryOperator<Playlist> change,
                           TagResolver... extra) {
        var sender = context.sender();
        find(context).ifPresent(playlist -> {
            String id = context.get("playlist");
            var changed = change.apply(playlist);
            plugin.speakersConfiguration().main().playlists().put(id, changed);
            save();
            plugin.messenger().sendMessage(sender, path(message), TagResolver.resolver(resolver(sender, id, changed), TagResolver.resolver(extra)));
            var maxDistance = plugin.speakersConfiguration().main().soundEntityDistance();
            if (changed.hearingRange() >= maxDistance) {
                plugin.messenger().sendMessage(sender, path("volume-warning"),
                        Placeholder.unparsed("range", String.format(Locale.ROOT, "%.0f", changed.hearingRange())),
                        Placeholder.unparsed("max", String.format(Locale.ROOT, "%.0f", maxDistance)));
            }
        });
    }

    private Optional<Playlist> find(CommandContext<? extends CommandSender> context) {
        String id = context.get("playlist");
        var playlist = Optional.ofNullable(plugin.speakersConfiguration().main().playlists().get(id));
        if (playlist.isEmpty()) {
            plugin.messenger().sendMessage(context.sender(), path("not-found"), Placeholder.unparsed("playlist-id", id));
        }
        return playlist;
    }

    /**
     * @return the duration as written by the sender, empty after telling the sender if it is invalid
     */
    private Optional<String> parseDuration(CommandContext<? extends CommandSender> context, String argument) {
        String value = context.get(argument);
        var duration = DurationFormat.parse(value);
        if (duration.isEmpty()) {
            plugin.messenger().sendMessage(context.sender(), path("invalid-duration"), Placeholder.unparsed("duration", value));
            return Optional.empty();
        }
        return Optional.of(DurationFormat.format(duration.get()));
    }

    private boolean checkIndex(CommandSender sender, Playlist playlist, int index) {
        if (index >= 0 && index < playlist.tracks().size()) {
            return true;
        }
        plugin.messenger().sendMessage(sender, path("invalid-index"),
                Placeholder.unparsed("count", String.valueOf(playlist.tracks().size())));
        return false;
    }

    private void save() {
        plugin.speakersConfiguration().save();
        playbackService.reload();
    }

    private TagResolver resolver(CommandSender sender, String id, Playlist playlist) {
        var language = plugin.language(sender);
        return TagResolver.resolver(
                // Parsed, so that it is resolved in click events as well, ids are plain text
                Placeholder.parsed("playlist-id", id),
                Placeholder.component("playlist", playlist.displayComponent(id)),
                Placeholder.unparsed("tracks", String.valueOf(playlist.tracks().size())),
                Placeholder.unparsed("speakers", String.valueOf(speakerService.countUsing(id))),
                Placeholder.component("state", plugin.messenger().component(language,
                        path(playlist.enabled() ? "state-enabled" : "state-disabled"))),
                Placeholder.component("shuffle", plugin.messenger().component(language,
                        path(playlist.shuffle() ? "shuffle-on" : "shuffle-off"))),
                Placeholder.unparsed("volume", String.valueOf(playlist.volume())),
                Placeholder.unparsed("range", String.format(Locale.ROOT, "%.0f", playlist.hearingRange())),
                Placeholder.unparsed("radius", String.format(Locale.ROOT, "%.1f", playlist.activationRadius())),
                Placeholder.unparsed("linger", playlist.linger()),
                Placeholder.unparsed("pause-min", playlist.pause().min()),
                Placeholder.unparsed("pause-max", playlist.pause().max())
        );
    }

    /**
     * @param index position in the playlist counted from 0, -1 for the end
     */
    private static TagResolver trackResolver(int index, Track track) {
        return TagResolver.resolver(
                Placeholder.unparsed("index", index < 0 ? "" : String.valueOf(index + 1)),
                Placeholder.component("track", track.displayComponent()),
                Placeholder.unparsed("sound", String.valueOf(track.sound())),
                Placeholder.unparsed("length", String.valueOf(track.length()))
        );
    }

    private static NodePath path(String key) {
        return NodePath.path("command", "playlist", key);
    }
}
