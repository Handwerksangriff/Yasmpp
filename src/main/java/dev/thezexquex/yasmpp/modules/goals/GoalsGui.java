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
import xyz.xenondevs.invui.item.Item;
import xyz.xenondevs.invui.item.ItemWrapper;
import xyz.xenondevs.invui.window.Window;

import java.util.ArrayList;

/**
 * Overview of all goals with their progress, milestones and top contributors.
 */
public class GoalsGui {
    private static final int TOP_CONTRIBUTORS = 3;
    private static final int PROGRESS_BAR_LENGTH = 20;

    public static void open(Player player, YasmpPlugin plugin, GoalService goalService) {
        var borderItem = ItemBuilder.of(Material.BLACK_STAINED_GLASS_PANE).name(Component.empty()).item();
        var backgroundItem = ItemBuilder.of(Material.GRAY_STAINED_GLASS_PANE).name(Component.empty()).item();

        var goalItems = goalService.goals().stream()
                .map(goal -> Item.simple(goalItem(player, plugin, goalService, goal)))
                .toList();

        var structure = new Structure(plugin.goalsConfiguration().main().guiStructure().toArray(String[]::new))
                .addIngredient('x', Item.simple(borderItem))
                .addIngredient('.', Markers.CONTENT_LIST_SLOT_HORIZONTAL);

        var gui = PagedGui.ofItems(structure, goalItems);
        gui.setBackground(new ItemWrapper(backgroundItem));

        Window.builder()
                .setUpperGui(gui)
                .setTitle(plugin.messenger().component(player, NodePath.path("gui", "goals", "title")))
                .build(player)
                .open();
    }

    private static ItemStack goalItem(Player player, YasmpPlugin plugin, GoalService goalService, LoadedGoal goal) {
        var messenger = plugin.messenger();
        var progress = goalService.progress(goal);
        var stage = goalService.stage(goal);
        var target = goal.milestoneAt(stage).amount();
        var percent = GoalService.percent(progress, target);

        var goalName = Placeholder.component("goal", goalService.displayName(goal, plugin.language(player)));

        var lore = new ArrayList<>(messenger.componentList(player, NodePath.path("gui", "goals", "item", "lore"),
                goalName,
                Placeholder.unparsed("progress", GoalService.format(progress)),
                Placeholder.unparsed("target", GoalService.format(target)),
                Placeholder.unparsed("percent", String.valueOf(percent)),
                Placeholder.component("bar", progressBar(percent)),
                Placeholder.unparsed("contribution", GoalService.format(goalService.contribution(goal, player.getUniqueId())))
        ));

        var milestones = goal.milestones();
        for (var i = 0; i < milestones.size(); i++) {
            var milestone = milestones.get(i);
            var state = i < stage ? "milestone-reached" : "milestone-open";
            lore.add(messenger.component(player, NodePath.path("gui", "goals", "item", state),
                    Placeholder.unparsed("amount", GoalService.format(milestone.amount())),
                    Placeholder.component("description", milestone.description() == null
                            ? Component.empty()
                            : messenger.component(player, LanguagePaths.parse(milestone.description())))
            ));
        }

        var top = goalService.topContributions(goal, TOP_CONTRIBUTORS);
        if (!top.isEmpty()) {
            lore.add(Component.empty());
            lore.add(messenger.component(player, NodePath.path("gui", "goals", "item", "top-header")));
            for (var i = 0; i < top.size(); i++) {
                var contribution = top.get(i);
                var name = plugin.getServer().getOfflinePlayer(contribution.playerId()).getName();
                lore.add(messenger.component(player, NodePath.path("gui", "goals", "item", "top-entry"),
                        Placeholder.unparsed("rank", String.valueOf(i + 1)),
                        Placeholder.unparsed("player", name == null ? "?" : name),
                        Placeholder.unparsed("amount", GoalService.format(contribution.amount()))
                ));
            }
        }

        if (goal.isCompleted(stage)) {
            lore.add(Component.empty());
            lore.add(messenger.component(player, NodePath.path("gui", "goals", "item", "completed")));
        }

        var icon = Material.matchMaterial(goal.goal().icon());
        return ItemBuilder.of(icon == null ? Material.PAPER : icon)
                .name(messenger.component(player, NodePath.path("gui", "goals", "item", "name"), goalName))
                .lore(lore)
                .item();
    }

    private static Component progressBar(int percent) {
        var filled = percent * PROGRESS_BAR_LENGTH / 100;
        return Component.text("|".repeat(filled), NamedTextColor.GREEN)
                .append(Component.text("|".repeat(PROGRESS_BAR_LENGTH - filled), NamedTextColor.DARK_GRAY));
    }
}
