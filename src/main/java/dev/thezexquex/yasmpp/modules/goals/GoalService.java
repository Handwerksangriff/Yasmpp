package dev.thezexquex.yasmpp.modules.goals;

import de.unknowncity.astralib.common.message.lang.Language;
import de.unknowncity.astralib.common.service.Service;
import de.unknowncity.astralib.paper.api.plugin.PaperAstraPlugin;
import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.gamesettings.GameSetting;
import dev.thezexquex.yasmpp.message.LanguagePaths;
import dev.thezexquex.yasmpp.modules.progression.display.ProgressBossBar;
import dev.thezexquex.yasmpp.modules.progression.progress.Contribution;
import dev.thezexquex.yasmpp.modules.progression.progress.PercentThresholds;
import dev.thezexquex.yasmpp.modules.progression.progress.ProgressService;
import dev.thezexquex.yasmpp.modules.progression.reward.GameSettingReward;
import dev.thezexquex.yasmpp.modules.progression.trigger.TriggerType;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Keyed;
import org.bukkit.entity.Player;
import org.spongepowered.configurate.NodePath;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Counts contributions to the global goals and grants the milestone rewards.
 * <p>
 * Changes must only be made on the main thread. Reading is safe from any thread, e.g. for placeholders.
 */
public class GoalService implements Service<PaperAstraPlugin> {
    // 100 % is announced by the milestone itself
    private static final int[] ANNOUNCED_PERCENTS = {25, 50, 75};

    private final YasmpPlugin plugin;
    private final ProgressService progressService;
    private final ProgressBossBar bossBar;
    private volatile List<LoadedGoal> goals = List.of();

    public GoalService(YasmpPlugin plugin, ProgressService progressService) {
        this.plugin = plugin;
        this.progressService = progressService;
        this.bossBar = new ProgressBossBar(plugin, Duration.ofSeconds(5), BossBar.Color.GREEN);
    }

    @Override
    public void startup() {
        reload();
    }

    @Override
    public void shutdown() {
        bossBar.hideAll();
    }

    /**
     * Loads the goals from the current configuration and grants milestones that are reached by now,
     * e.g. because a milestone amount was lowered.
     */
    public void reload() {
        goals = plugin.goalsConfiguration().main().goals().entrySet().stream()
                .flatMap(entry -> LoadedGoal.load(entry.getKey(), entry.getValue()).stream())
                .toList();
        goals.forEach(this::reachMilestones);
    }

    /**
     * Resets the progress of all goals and restores the default of every game setting a goal rewards,
     * so that everything unlocked by goals is locked again.
     */
    public void resetAll() {
        bossBar.hideAll();
        goals.forEach(goal -> progressService.reset(goal.progressKey()));
        resetRewardedSettings(goals);
    }

    /**
     * Resets the progress of a single goal and restores the defaults of the game settings it rewards.
     */
    public void reset(LoadedGoal goal) {
        progressService.reset(goal.progressKey());
        resetRewardedSettings(List.of(goal));
    }

    /**
     * Adds progress that does not belong to a player, e.g. as an admin correction.
     */
    public void addProgress(LoadedGoal goal, long amount) {
        setProgress(goal, progress(goal) + amount);
    }

    /**
     * Sets the progress. Milestones reached by now are granted, lowering the progress does not take back reached milestones.
     */
    public void setProgress(LoadedGoal goal, long progress) {
        progressService.setValue(goal.progressKey(), Math.max(0, progress));
        reachMilestones(goal);
    }

    public void complete(LoadedGoal goal) {
        setProgress(goal, Math.max(progress(goal), goal.finalAmount()));
    }

    private void resetRewardedSettings(List<LoadedGoal> goals) {
        goals.stream()
                .flatMap(goal -> goal.milestones().stream())
                .flatMap(milestone -> milestone.rewards().stream())
                .filter(GameSettingReward.class::isInstance)
                .map(reward -> ((GameSettingReward) reward).setting())
                .distinct()
                .forEach(setting -> plugin.gameSettingRegistry().get(setting).ifPresent(GameSetting::resetToDefault));
        plugin.configuration().save();
    }

    public long contribution(LoadedGoal goal, UUID playerId) {
        return progressService.contribution(goal.progressKey(), playerId);
    }

    public List<Contribution> topContributions(LoadedGoal goal, int limit) {
        return progressService.topContributions(goal.progressKey(), limit);
    }

    public List<LoadedGoal> goals() {
        return goals;
    }

    public Optional<LoadedGoal> goal(String id) {
        return goals.stream().filter(goal -> goal.id().equals(id)).findFirst();
    }

    public long progress(LoadedGoal goal) {
        return progressService.value(goal.progressKey());
    }

    public int stage(LoadedGoal goal) {
        return progressService.stage(goal.progressKey());
    }

    public boolean isCompleted(LoadedGoal goal) {
        return goal.isCompleted(stage(goal));
    }

    /**
     * @return whether any goal counts this action, completed goals included
     */
    public boolean tracks(TriggerType type, Keyed target) {
        return goals.stream().anyMatch(goal -> goal.matcher().matches(type, target));
    }

    public void contribute(Player player, TriggerType type, Keyed target) {
        matchingOpenGoals(type, target).forEach(goal -> {
            var key = goal.progressKey();
            var milestoneAmount = goal.milestoneAt(stage(goal)).amount();
            var before = progress(goal);
            var after = progressService.add(key, player.getUniqueId(), 1);

            PercentThresholds.highestCrossed(before, after, milestoneAmount, ANNOUNCED_PERCENTS).ifPresent(percent ->
                    plugin.messenger().broadcastMessage(
                            NodePath.path("event", "goal", "progress"),
                            placeholders(goal, defaultLanguage(), after, milestoneAmount),
                            Placeholder.unparsed("percent", String.valueOf(percent))
                    ));

            reachMilestones(goal);
            showBossBar(player, goal);
        });
    }

    private Stream<LoadedGoal> matchingOpenGoals(TriggerType type, Keyed target) {
        return goals.stream().filter(goal -> goal.matcher().matches(type, target) && !isCompleted(goal));
    }

    private void reachMilestones(LoadedGoal goal) {
        var stage = stage(goal);
        var progress = progress(goal);
        while (!goal.isCompleted(stage) && progress >= goal.milestoneAt(stage).amount()) {
            var milestone = goal.milestoneAt(stage);
            stage++;
            // Persisted before granting, so a crash can never grant the rewards twice
            progressService.setStage(goal.progressKey(), stage);

            // Broadcasts and rewards reach everyone at once, so they use the default language
            var placeholders = placeholders(goal, defaultLanguage(), progress, milestone.amount());
            plugin.messenger().broadcastMessage(NodePath.path("event", "goal", "milestone"), placeholders);
            milestone.rewards().forEach(reward -> reward.grant(plugin, placeholders));
        }
    }

    private void showBossBar(Player player, LoadedGoal goal) {
        var progress = progress(goal);
        var target = goal.milestoneAt(stage(goal)).amount();
        var name = plugin.messenger().component(
                player,
                NodePath.path("event", "goal", "bossbar"),
                placeholders(goal, plugin.language(player), progress, target),
                Placeholder.unparsed("contribution", format(progressService.contribution(goal.progressKey(), player.getUniqueId())))
        );
        bossBar.show(player, goal.progressKey(), name, target == 0 ? 1f : (float) progress / target);
    }

    /**
     * @return the goal's name from the language file
     */
    public Component displayName(LoadedGoal goal, Language language) {
        return plugin.messenger().component(language, LanguagePaths.parse(goal.goal().displayName()));
    }

    public Language defaultLanguage() {
        return plugin.language(plugin.getServer().getConsoleSender());
    }

    public TagResolver placeholders(LoadedGoal goal, Language language, long progress, long target) {
        return TagResolver.resolver(
                Placeholder.component("goal", displayName(goal, language)),
                Placeholder.unparsed("progress", format(progress)),
                Placeholder.unparsed("target", format(target))
        );
    }

    public static String format(long number) {
        return String.format(Locale.GERMAN, "%,d", number);
    }

    /**
     * @return the progress towards the target in whole percent, at most 100
     */
    public static int percent(long progress, long target) {
        return target <= 0 ? 100 : (int) Math.min(100, progress * 100 / target);
    }
}
