package dev.thezexquex.yasmpp.configuration;

import dev.thezexquex.yasmpp.modules.goals.GlobalGoal;
import dev.thezexquex.yasmpp.modules.goals.GoalPath;
import dev.thezexquex.yasmpp.modules.goals.Milestone;
import dev.thezexquex.yasmpp.modules.progression.reward.BroadcastReward;
import dev.thezexquex.yasmpp.modules.progression.reward.ConfiguredItem;
import dev.thezexquex.yasmpp.modules.progression.reward.GameSettingReward;
import dev.thezexquex.yasmpp.modules.progression.reward.ItemReward;
import dev.thezexquex.yasmpp.modules.progression.reward.RecipeReward;
import dev.thezexquex.yasmpp.modules.progression.trigger.Trigger;
import dev.thezexquex.yasmpp.modules.progression.trigger.TriggerType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GoalsConfiguration {
    private static final String UNLOCK_SOUND = "minecraft:ui.toast.challenge_complete";

    // Not final, final fields are not filled from the file
    private Map<String, GoalPath> paths = defaultPaths();
    // Overview of all paths: '.' one path each, '<' and '>' switch pages
    private List<String> guiStructure = List.of(
            "x x x x x x x x x",
            "x . . . . . . . x",
            "x . . . . . . . x",
            "x x < x x x > x x"
    );
    // Steps of a path: '.' one step each, 'b' back to the overview, '<' and '>' switch pages
    private List<String> pathGuiStructure = List.of(
            "x x x x x x x x x",
            "x . . . . . . . x",
            "x x < x b x > x x"
    );

    // Targets named in the task of a goal shown in /goals, the rest is summarized with gui.goals.task.more
    private int taskTargets = 4;

    private static Map<String, GoalPath> defaultPaths() {
        var paths = new LinkedHashMap<String, GoalPath>();
        paths.put("mine-stone", new GoalPath("gui.goals.paths.mine-stone", "STONE", List.of(
                new GlobalGoal("mine-stone", "gui.goals.name.mine-stone", null,
                        new Trigger(TriggerType.BLOCK_BREAK, List.of("#minecraft:base_stone_overworld")),
                        List.of(new Milestone(100_000, "gui.goals.milestone.homes-unlocked", List.of(
                                new GameSettingReward("homes-enabled", "true"),
                                new BroadcastReward("event.goal.reward.homes-unlocked", null, null, UNLOCK_SOUND)
                        )))
                )
        )));
        paths.put("kill-zombies", new GoalPath("gui.goals.paths.kill-zombies", "ZOMBIE_HEAD", List.of(
                new GlobalGoal("kill-zombies", "gui.goals.name.kill-zombies", null,
                        new Trigger(TriggerType.ENTITY_KILL, List.of("minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:zombie_villager")),
                        List.of(new Milestone(1_000, "gui.goals.milestone.home-cooldown-reduced", List.of(
                                new GameSettingReward("home-cooldown", "5"),
                                new BroadcastReward("event.goal.reward.home-cooldown-reduced", null, null, UNLOCK_SOUND)
                        )))
                )
        )));
        paths.put("monster-hunter", new GoalPath("gui.goals.paths.monster-hunter", "IRON_SWORD", List.of(
                new GlobalGoal("hostile-mobs", "gui.goals.name.hostile-mobs", "SKELETON_SKULL",
                        new Trigger(TriggerType.ENTITY_KILL, List.of(
                                "minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:zombie_villager",
                                "minecraft:skeleton", "minecraft:stray",
                                "minecraft:spider", "minecraft:cave_spider"
                        )),
                        List.of(new Milestone(150, "gui.goals.milestone.night-vision-potions", List.of(
                                new ItemReward(List.of(new ConfiguredItem("minecraft:potion[potion_contents={potion:\"minecraft:night_vision\"}]", 2))),
                                new BroadcastReward("event.goal.reward.night-vision-potions", null, null, UNLOCK_SOUND)
                        )))
                ),
                new GlobalGoal("enderman", "gui.goals.name.enderman", "ENDER_PEARL",
                        new Trigger(TriggerType.ENTITY_KILL, List.of("minecraft:enderman")),
                        List.of(new Milestone(50, "gui.goals.milestone.next-step", List.of()))
                ),
                new GlobalGoal("zombie-horde", "gui.goals.name.zombie-horde", "ROTTEN_FLESH",
                        new Trigger(TriggerType.ENTITY_KILL, List.of("minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:zombie_villager")),
                        List.of(new Milestone(500, "gui.goals.milestone.leather-recipe", List.of(
                                new RecipeReward("rotten-flesh-leather", RecipeReward.RecipeType.FURNACE,
                                        new ConfiguredItem("minecraft:leather", 1),
                                        List.of("minecraft:rotten_flesh"), null, null, 0.1f, null),
                                new BroadcastReward("event.goal.reward.leather-recipe", null, null, UNLOCK_SOUND)
                        )))
                )
        )));
        return paths;
    }

    public Map<String, GoalPath> paths() {
        return paths;
    }

    public List<String> guiStructure() {
        return guiStructure;
    }

    public List<String> pathGuiStructure() {
        return pathGuiStructure;
    }

    public int taskTargets() {
        return taskTargets;
    }
}
