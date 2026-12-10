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
import java.util.function.BiPredicate;

import static org.incendo.cloud.parser.standard.LongParser.longParser;
import static org.incendo.cloud.parser.standard.StringParser.stringParser;

/**
 * Admin corrections of the global goal progress. Goals are addressed by their id, which is unique across all paths.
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
                .handler(context -> handleChange(context, "add", goalService::addProgress))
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
                .handler(context -> handleChange(context, "complete", (goal, _) -> {
                    goalService.complete(goal);
                    return true;
                }))
        );

        commandManager.command(commandManager.commandBuilder("goal")
                .literal("reset")
                .required("goal", stringParser(), (_, _) -> goalSuggestions())
                .permission("yasmpp.command.goal.reset")
                .handler(context -> handleChange(context, "reset", (goal, _) -> {
                    goalService.reset(goal);
                    return true;
                }))
        );
    }

    /**
     * @param action the message key of the action, also used for the success message
     * @param change returns false if the goal is locked
     */
    private void handleChange(CommandContext<CommandSender> context, String action, BiPredicate<LoadedGoal, Long> change) {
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
            var placeholders = goalService.placeholders(goal.get(), plugin.language(sender), goalService.progress(goal.get()), goal.get().finalAmount());
            if (!change.test(goal.get(), amount.orElse(0L))) {
                plugin.messenger().sendMessage(sender, NodePath.path("command", "goal", "locked"), placeholders);
                return;
            }
            plugin.messenger().sendMessage(sender, NodePath.path("command", "goal", action),
                    goalService.placeholders(goal.get(), plugin.language(sender), goalService.progress(goal.get()), goal.get().finalAmount())
            );
        });
    }

    private CompletableFuture<Iterable<Suggestion>> goalSuggestions() {
        return CompletableFuture.completedFuture(goalService.goals().stream()
                .map(goal -> Suggestion.suggestion(goal.id()))
                .toList());
    }
}
