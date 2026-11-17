package dev.thezexquex.yasmpp.configuration;

import dev.thezexquex.yasmpp.modules.goals.GlobalGoal;
import dev.thezexquex.yasmpp.modules.goals.Milestone;
import dev.thezexquex.yasmpp.modules.progression.reward.BroadcastReward;
import dev.thezexquex.yasmpp.modules.progression.reward.GameSettingReward;
import dev.thezexquex.yasmpp.modules.progression.trigger.Trigger;
import dev.thezexquex.yasmpp.modules.progression.trigger.TriggerType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GoalsConfiguration {
    private static final String UNLOCK_SOUND = "minecraft:ui.toast.challenge_complete";

    // Not final, final fields are not filled from the file
    private Map<String, GlobalGoal> goals = defaultGoals();
    private List<String> guiStructure = List.of(
            "x x x x x x x x x",
            "x . . . . . . . x",
            "x . . . . . . . x",
            "x x x x x x x x x"
    );

    private static Map<String, GlobalGoal> defaultGoals() {
        var goals = new LinkedHashMap<String, GlobalGoal>();
        goals.put("mine-stone", new GlobalGoal(
                "gui.goals.name.mine-stone",
                "STONE",
                new Trigger(TriggerType.BLOCK_BREAK, List.of("#minecraft:base_stone_overworld")),
                List.of(new Milestone(100_000, "gui.goals.milestone.homes-unlocked", List.of(
                        new GameSettingReward("homes-enabled", "true"),
                        new BroadcastReward("event.goal.reward.homes-unlocked", null, null, UNLOCK_SOUND)
                )))
        ));
        goals.put("kill-zombies", new GlobalGoal(
                "gui.goals.name.kill-zombies",
                "ZOMBIE_HEAD",
                new Trigger(TriggerType.ENTITY_KILL, List.of("minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:zombie_villager")),
                List.of(new Milestone(1_000, "gui.goals.milestone.home-cooldown-reduced", List.of(
                        new GameSettingReward("home-cooldown", "5"),
                        new BroadcastReward("event.goal.reward.home-cooldown-reduced", null, null, UNLOCK_SOUND)
                )))
        ));
        return goals;
    }

    public Map<String, GlobalGoal> goals() {
        return goals;
    }

    public List<String> guiStructure() {
        return guiStructure;
    }
}
