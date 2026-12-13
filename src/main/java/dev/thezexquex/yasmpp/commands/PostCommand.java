package dev.thezexquex.yasmpp.commands;

import de.unknowncity.astralib.paper.api.command.PaperCommand;
import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.modules.mail.MailService;
import dev.thezexquex.yasmpp.modules.mail.MailboxGui;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.bukkit.data.SinglePlayerSelector;
import org.incendo.cloud.context.CommandContext;

import static org.incendo.cloud.bukkit.parser.selector.SinglePlayerSelectorParser.singlePlayerSelectorParser;

/**
 * Opens the mailbox, either your own or, e.g. for an NPC run by the console, the one of another player.
 */
public class PostCommand extends PaperCommand<YasmpPlugin> {
    private final MailService mailService;

    public PostCommand(YasmpPlugin plugin, MailService mailService) {
        super(plugin);
        this.mailService = mailService;
    }

    @Override
    public void apply(CommandManager<CommandSender> commandManager) {
        commandManager.command(commandManager.commandBuilder("post")
                .permission("yasmpp.command.post")
                .senderType(Player.class)
                .handler(this::handleOwn)
        );
        commandManager.command(commandManager.commandBuilder("post")
                .required("player", singlePlayerSelectorParser())
                .permission("yasmpp.command.post.others")
                .handler(this::handleOther)
        );
    }

    private void handleOwn(CommandContext<Player> context) {
        MailboxGui.open(plugin, mailService, context.sender());
    }

    private void handleOther(CommandContext<CommandSender> context) {
        SinglePlayerSelector selector = context.get("player");
        MailboxGui.open(plugin, mailService, selector.single());
    }
}
