package dev.thezexquex.yasmpp.commands.admin;

import de.unknowncity.astralib.paper.api.command.PaperCommand;
import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.modules.goals.GoalService;
import dev.thezexquex.yasmpp.modules.goals.LoadedGoal;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.suggestion.Suggestion;
import org.spongepowered.configurate.NodePath;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

import static org.incendo.cloud.parser.standard.LongParser.longParser;
import static org.incendo.cloud.parser.standard.StringParser.stringParser;

/**
 * Admin corrections of the global goal progress.
 */
public class GoalCommand extends PaperCommand<YasmpPlugin> {
    private final GoalService goalService;

    public GoalCommand(YasmpPlugin plugin, GoalService goalService) {
        super(plugin);
        this.goalService = goalService;
    }

    @Override
    public void apply(CommandManager<CommandSender> commandManager) {
        commandManager.command(commandManager.commandBuilder("goal")
                .literal("add")
                .required("goal", stringParser(), (_, _) -> goalSuggestions())
                .required("amount", longParser(1))
                .permission("yasmpp.command.goal.add")
                .handler(context -> handleChange(context, "add", (goal, amount) -> goalService.addProgress(goal, amount)))
        );

        commandManager.command(commandManager.commandBuilder("goal")
                .literal("set")
                .required("goal", stringParser(), (_, _) -> goalSuggestions())
                .required("amount", longParser(0))
                .permission("yasmpp.command.goal.set")
                .handler(context -> handleChange(context, "set", goalService::setProgress))
        );

        commandManager.command(commandManager.commandBuilder("goal")
                .literal("complete")
                .required("goal", stringParser(), (_, _) -> goalSuggestions())
                .permission("yasmpp.command.goal.complete")
                .handler(context -> handleChange(context, "complete", (goal, _) -> goalService.complete(goal)))
        );

        commandManager.command(commandManager.commandBuilder("goal")
                .literal("reset")
                .required("goal", stringParser(), (_, _) -> goalSuggestions())
                .permission("yasmpp.command.goal.reset")
                .handler(context -> handleChange(context, "reset", (goal, _) -> goalService.reset(goal)))
        );
    }

    /**
     * @param action the message key of the action, also used for the success message
     */
    private void handleChange(CommandContext<CommandSender> context, String action, BiConsumer<LoadedGoal, Long> change) {
        var sender = context.sender();
        String goalId = context.get("goal");
        Optional<Long> amount = context.optional("amount");

        plugin.getServer().getScheduler().runTask(plugin, () -> {
            var goal = goalService.goal(goalId);
            if (goal.isEmpty()) {
                plugin.messenger().sendMessage(sender, NodePath.path("command", "goal", "not-found"),
                        Placeholder.unparsed("goal-id", goalId));
                return;
            }
            change.accept(goal.get(), amount.orElse(0L));
            plugin.messenger().sendMessage(sender, NodePath.path("command", "goal", action),
                    Placeholder.parsed("goal", goal.get().goal().displayName()),
                    Placeholder.unparsed("progress", GoalService.format(goalService.progress(goal.get()))),
                    Placeholder.unparsed("target", GoalService.format(goal.get().finalAmount()))
            );
        });
    }

    private CompletableFuture<Iterable<Suggestion>> goalSuggestions() {
        return CompletableFuture.completedFuture(goalService.goals().stream()
                .map(goal -> Suggestion.suggestion(goal.id()))
                .toList());
    }
}
