package dev.thezexquex.yasmpp.modules.goals;

import de.unknowncity.astralib.paper.api.item.ItemBuilder;
import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.message.LanguagePaths;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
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
 * Overview of all goal paths, one item per path with a short summary of its steps.
 * Clicking a path opens its steps in a row, each with what players have to do: completed and current steps with their progress,
 * milestones and top contributors, locked steps with what they need and unlock.
 */
public class GoalsGui {
    private static final int TOP_CONTRIBUTORS = 3;
    private static final int PROGRESS_BAR_LENGTH = 20;

    private final Player player;
    private final YasmpPlugin plugin;
    private final GoalService goalService;
    private final Item borderItem;
    private final ItemStack backgroundItem;

    private GoalsGui(Player player, YasmpPlugin plugin, GoalService goalService) {
        this.player = player;
        this.plugin = plugin;
        this.goalService = goalService;
        this.borderItem = Item.simple(ItemBuilder.of(Material.BLACK_STAINED_GLASS_PANE).name(Component.empty()).item());
        this.backgroundItem = ItemBuilder.of(Material.GRAY_STAINED_GLASS_PANE).name(Component.empty()).item();
    }

    public static void open(Player player, YasmpPlugin plugin, GoalService goalService) {
        new GoalsGui(player, plugin, goalService).showOverview();
    }

    private void showOverview() {
        var content = goalService.paths().stream()
                .map(path -> Item.builder()
                        .setItemProvider(pathItem(path))
                        .addClickHandler(_ -> showPath(path))
                        .build())
                .toList();
        show(plugin.goalsConfiguration().main().guiStructure(), content, Item.simple(backgroundItem),
                plugin.messenger().component(player, NodePath.path("gui", "goals", "title")));
    }

    private void showPath(LoadedPath path) {
        var content = path.steps().stream()
                .map(step -> Item.simple(stepItem(step)))
                .toList();
        var backButton = Item.builder()
                .setItemProvider(ItemBuilder.of(Material.ARROW)
                        .name(plugin.messenger().component(player, NodePath.path("gui", "goals", "back")))
                        .item())
                .addClickHandler(_ -> showOverview())
                .build();
        show(plugin.goalsConfiguration().main().pathGuiStructure(), content, backButton,
                plugin.messenger().component(player, NodePath.path("gui", "goals", "path-title"),
                        Placeholder.component("path", goalService.displayName(path, plugin.language(player)))));
    }

    /**
     * @param backButton the item of 'b' in the structure
     */
    private void show(List<String> rows, List<Item> content, Item backButton, Component title) {
        var structure = new Structure(rows.toArray(String[]::new))
                .addIngredient('x', borderItem)
                .addIngredient('.', Markers.CONTENT_LIST_SLOT_HORIZONTAL)
                .addIngredient('<', pageButton(-1, "previous"))
                .addIngredient('>', pageButton(1, "next"))
                .addIngredient('b', backButton);

        var gui = PagedGui.ofItems(structure, content);
        gui.setBackground(new ItemWrapper(backgroundItem));

        Window.builder()
                .setUpperGui(gui)
                .setTitle(title)
                .build(player)
                .open();
    }

    private Item pageButton(int direction, String name) {
        return BoundItem.pagedBuilder()
                .setItemProvider(new ItemWrapper(ItemBuilder.of(Material.ARROW)
                        .name(plugin.messenger().component(player, NodePath.path("gui", "page", name)))
                        .item()))
                .addClickHandler((_, gui, _) -> {
                    var page = gui.getPage() + direction;
                    if (page >= 0 && page < gui.getPageCount()) {
                        gui.setPage(page);
                    }
                })
                .build();
    }

    private ItemStack pathItem(LoadedPath path) {
        var messenger = plugin.messenger();
        var language = plugin.language(player);
        var current = goalService.currentStep(path);
        var completed = goalService.isCompleted(path);
        var stepCount = Placeholder.unparsed("steps", String.valueOf(path.steps().size()));

        var lore = new ArrayList<>(messenger.componentList(player,
                NodePath.path("gui", "goals", "path", completed ? "lore-completed" : "lore"),
                Placeholder.unparsed("step", String.valueOf(current.index() + 1)),
                stepCount
        ));
        for (var step : path.steps()) {
            var state = goalService.isCompleted(step) ? "step-completed" : goalService.isUnlocked(step) ? "step-current" : "step-locked";
            var progress = goalService.progress(step);
            var target = step.milestoneAt(goalService.stage(step)).amount();
            lore.add(messenger.component(player, NodePath.path("gui", "goals", "path", state),
                    Placeholder.component("goal", goalService.displayName(step, language)),
                    Placeholder.unparsed("step", String.valueOf(step.index() + 1)),
                    Placeholder.unparsed("progress", GoalService.format(progress)),
                    Placeholder.unparsed("target", GoalService.format(target)),
                    Placeholder.unparsed("percent", String.valueOf(GoalService.percent(progress, target)))
            ));
        }
        lore.addAll(messenger.componentList(player, NodePath.path("gui", "goals", "path", "lore-footer")));

        return ItemBuilder.of(path.icon())
                .name(messenger.component(player, NodePath.path("gui", "goals", "path", "name"),
                        Placeholder.component("path", goalService.displayName(path, language))))
                .lore(lore)
                .item();
    }

    private ItemStack stepItem(LoadedGoal goal) {
        var messenger = plugin.messenger();
        var language = plugin.language(player);
        var unlocked = goalService.isUnlocked(goal);
        var stage = goalService.stage(goal);
        var goalName = Placeholder.component("goal", goalService.displayName(goal, language));
        var stepNumber = Placeholder.unparsed("step", String.valueOf(goal.index() + 1));
        var task = Placeholder.component("task", goalService.task(goal, language));

        var lore = new ArrayList<Component>();
        if (unlocked) {
            var progress = goalService.progress(goal);
            var target = goal.milestoneAt(stage).amount();
            var percent = GoalService.percent(progress, target);
            lore.addAll(messenger.componentList(player, NodePath.path("gui", "goals", "item", "lore"),
                    goalName,
                    stepNumber,
                    task,
                    Placeholder.unparsed("progress", GoalService.format(progress)),
                    Placeholder.unparsed("target", GoalService.format(target)),
                    Placeholder.unparsed("percent", String.valueOf(percent)),
                    Placeholder.component("bar", progressBar(percent)),
                    Placeholder.unparsed("contribution", GoalService.format(goalService.contribution(goal, player.getUniqueId())))
            ));
        } else {
            var previous = goalService.previous(goal).orElseThrow();
            lore.addAll(messenger.componentList(player, NodePath.path("gui", "goals", "item", "lore-locked"),
                    goalName,
                    stepNumber,
                    task,
                    Placeholder.component("previous", goalService.displayName(previous, language))
            ));
        }

        lore.add(messenger.component(player, NodePath.path("gui", "goals", "item", "milestones-header")));
        lore.addAll(milestoneLines(goal, stage));

        if (unlocked) {
            lore.addAll(topContributorLines(goal));
        }
        if (goal.isCompleted(stage)) {
            lore.add(Component.empty());
            lore.add(messenger.component(player, NodePath.path("gui", "goals", "item", "completed")));
        }

        return ItemBuilder.of(unlocked ? goal.icon() : Material.GRAY_DYE)
                .name(messenger.component(player, NodePath.path("gui", "goals", "item", unlocked ? "name" : "name-locked"), goalName, stepNumber))
                .lore(lore)
                .item();
    }

    private List<Component> milestoneLines(LoadedGoal goal, int stage) {
        var messenger = plugin.messenger();
        var lines = new ArrayList<Component>();
        var milestones = goal.milestones();
        for (var i = 0; i < milestones.size(); i++) {
            var milestone = milestones.get(i);
            var state = i < stage ? "milestone-reached" : "milestone-open";
            lines.add(messenger.component(player, NodePath.path("gui", "goals", "item", state),
                    Placeholder.unparsed("amount", GoalService.format(milestone.amount())),
                    Placeholder.component("description", milestone.description() == null
                            ? Component.empty()
                            : messenger.component(player, LanguagePaths.parse(milestone.description())))
            ));
        }
        return lines;
    }

    private List<Component> topContributorLines(LoadedGoal goal) {
        var messenger = plugin.messenger();
        var top = goalService.topContributions(goal, TOP_CONTRIBUTORS);
        if (top.isEmpty()) {
            return List.of();
        }
        var lines = new ArrayList<Component>();
        lines.add(Component.empty());
        lines.add(messenger.component(player, NodePath.path("gui", "goals", "item", "top-header")));
        for (var i = 0; i < top.size(); i++) {
            var contribution = top.get(i);
            var name = plugin.getServer().getOfflinePlayer(contribution.playerId()).getName();
            lines.add(messenger.component(player, NodePath.path("gui", "goals", "item", "top-entry"),
                    Placeholder.unparsed("rank", String.valueOf(i + 1)),
                    Placeholder.unparsed("player", name == null ? "?" : name),
                    Placeholder.unparsed("amount", GoalService.format(contribution.amount()))
            ));
        }
        return lines;
    }

    private static Component progressBar(int percent) {
        var filled = percent * PROGRESS_BAR_LENGTH / 100;
        return Component.text("|".repeat(filled), NamedTextColor.GREEN)
                .append(Component.text("|".repeat(PROGRESS_BAR_LENGTH - filled), NamedTextColor.DARK_GRAY));
    }
}
