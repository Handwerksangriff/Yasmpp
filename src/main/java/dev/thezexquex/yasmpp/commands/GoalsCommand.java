package dev.thezexquex.yasmpp.commands;

import de.unknowncity.astralib.paper.api.command.PaperCommand;
import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.modules.goals.GoalService;
import dev.thezexquex.yasmpp.modules.goals.GoalsGui;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.context.CommandContext;

public class GoalsCommand extends PaperCommand<YasmpPlugin> {
    private final GoalService goalService;

    public GoalsCommand(YasmpPlugin plugin, GoalService goalService) {
        super(plugin);
        this.goalService = goalService;
    }

    @Override
    public void apply(CommandManager<CommandSender> commandManager) {
        commandManager.command(commandManager.commandBuilder("goals")
                .permission("yasmpp.command.goals")
                .senderType(Player.class)
                .handler(this::handleGoals)
        );
    }

    private void handleGoals(CommandContext<Player> context) {
        GoalsGui.open(context.sender(), plugin, goalService);
    }
}
