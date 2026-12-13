package dev.thezexquex.yasmpp.modules.goals;

import de.unknowncity.astralib.common.message.lang.Language;
import de.unknowncity.astralib.common.service.Service;
import de.unknowncity.astralib.paper.api.plugin.PaperAstraPlugin;
import dev.thezexquex.yasmpp.YasmpPlugin;
import dev.thezexquex.yasmpp.message.LanguagePaths;
import dev.thezexquex.yasmpp.modules.progression.display.ProgressBossBar;
import dev.thezexquex.yasmpp.modules.progression.progress.Contribution;
import dev.thezexquex.yasmpp.modules.progression.progress.PercentThresholds;
import dev.thezexquex.yasmpp.modules.progression.progress.ProgressService;
import dev.thezexquex.yasmpp.modules.progression.reward.Reward;
import dev.thezexquex.yasmpp.modules.progression.trigger.TriggerType;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.translation.Translatable;
import org.bukkit.Keyed;
import org.bukkit.entity.Player;
import org.spongepowered.configurate.NodePath;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Counts contributions to the goal paths, unlocks their steps one after another and grants the milestone rewards.
 * <p>
 * A step only counts once the step before it is completed, so its progress starts when it is unlocked.
 * <p>
 * Changes must only be made on the main thread. Reading is safe from any thread, e.g. for placeholders.
 */
public class GoalService implements Service<PaperAstraPlugin> {
    // 100 % is announced by the milestone itself
    private static final int[] ANNOUNCED_PERCENTS = {25, 50, 75};

    private final YasmpPlugin plugin;
    private final ProgressService progressService;
    private final ProgressBossBar bossBar;
    private volatile List<LoadedPath> paths = List.of();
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
     * Loads the paths from the current configuration, restores what granted rewards unlocked (e.g. recipes)
     * and grants milestones that are reached by now, e.g. because a milestone amount was lowered.
     */
    public void reload() {
        var usedGoalIds = new HashSet<String>();
        paths = plugin.goalsConfiguration().main().paths().entrySet().stream()
                .flatMap(entry -> LoadedPath.load(entry.getKey(), entry.getValue(), usedGoalIds)
                        .map(path -> {
                            path.steps().forEach(step -> usedGoalIds.add(step.id()));
                            return path;
                        })
                        .stream())
                .toList();
        goals = paths.stream().flatMap(path -> path.steps().stream()).toList();

        goals.forEach(goal -> {
            var stage = stage(goal);
            goal.milestones().stream().limit(stage).flatMap(milestone -> milestone.rewards().stream())
                    .forEach(reward -> reward.restore(plugin));
        });
        goals.forEach(this::reachMilestones);
    }

    /**
     * Resets all progress, of goals that are no longer configured included, and takes back everything the rewards unlocked.
     */
    public void resetAll() {
        bossBar.hideAll();
        progressService.resetAll();
        goals.stream()
                .flatMap(goal -> goal.milestones().stream())
                .flatMap(milestone -> milestone.rewards().stream())
                .forEach(reward -> reward.revoke(plugin));
    }

    /**
     * Resets the progress of a goal and all steps after it in its path, since those would not be unlocked anymore.
     * Everything the rewards of these steps unlocked is taken back.
     */
    public void reset(LoadedGoal goal) {
        path(goal).steps().stream()
                .skip(goal.index())
                .forEach(this::resetSingle);
    }

    private void resetSingle(LoadedGoal goal) {
        progressService.reset(goal.progressKey());
        goal.milestones().stream()
                .flatMap(milestone -> milestone.rewards().stream())
                .forEach(reward -> reward.revoke(plugin));
    }

    /**
     * Adds progress that does not belong to a player, e.g. as an admin correction.
     *
     * @return false if the goal is locked
     */
    public boolean addProgress(LoadedGoal goal, long amount) {
        return setProgress(goal, progress(goal) + amount);
    }

    /**
     * Sets the progress. Milestones reached by now are granted, lowering the progress does not take back reached milestones.
     *
     * @return false if the goal is locked
     */
    public boolean setProgress(LoadedGoal goal, long progress) {
        if (!isUnlocked(goal)) {
            return false;
        }
        progressService.setValue(goal.progressKey(), Math.max(0, progress));
        reachMilestones(goal);
        return true;
    }

    /**
     * Completes the goal and all steps before it in its path.
     */
    public void complete(LoadedGoal goal) {
        path(goal).steps().stream()
                .limit(goal.index() + 1)
                .forEach(step -> setProgress(step, Math.max(progress(step), step.finalAmount())));
    }

    public long contribution(LoadedGoal goal, UUID playerId) {
        return progressService.contribution(goal.progressKey(), playerId);
    }

    public List<Contribution> topContributions(LoadedGoal goal, int limit) {
        return progressService.topContributions(goal.progressKey(), limit);
    }

    public List<LoadedPath> paths() {
        return paths;
    }

    public Optional<LoadedPath> path(String id) {
        return paths.stream().filter(path -> path.id().equals(id)).findFirst();
    }

    public LoadedPath path(LoadedGoal goal) {
        return path(goal.pathId()).orElseThrow();
    }

    /**
     * @return the goals of all paths
     */
    public List<LoadedGoal> goals() {
        return goals;
    }

    public Optional<LoadedGoal> goal(String id) {
        return goals.stream().filter(goal -> goal.id().equals(id)).findFirst();
    }

    public Optional<LoadedGoal> previous(LoadedGoal goal) {
        return goal.index() == 0 ? Optional.empty() : Optional.of(path(goal).steps().get(goal.index() - 1));
    }

    public Optional<LoadedGoal> next(LoadedGoal goal) {
        var steps = path(goal).steps();
        return goal.index() + 1 >= steps.size() ? Optional.empty() : Optional.of(steps.get(goal.index() + 1));
    }

    /**
     * @return whether the goal counts, which is when it is the first step or the step before it is completed
     */
    public boolean isUnlocked(LoadedGoal goal) {
        return previous(goal).map(this::isCompleted).orElse(true);
    }

    /**
     * @return the step currently worked on, or the last step if the path is completed
     */
    public LoadedGoal currentStep(LoadedPath path) {
        return path.steps().stream()
                .filter(step -> !isCompleted(step))
                .findFirst()
                .orElse(path.lastStep());
    }

    public boolean isCompleted(LoadedPath path) {
        return isCompleted(path.lastStep());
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
     * @return whether any goal counts this action, locked and completed goals included
     */
    public boolean tracks(TriggerType type, Keyed target) {
        return goals.stream().anyMatch(goal -> goal.matcher().matches(type, target));
    }

    public void contribute(Player player, TriggerType type, Keyed target) {
        contribute(player, type, target, 1);
    }

    /**
     * @param amount how often the action happened, e.g. the number of crafted items
     */
    public void contribute(Player player, TriggerType type, Keyed target, long amount) {
        if (amount <= 0) {
            return;
        }
        // Collected first, so that a step unlocked by this action does not count it as well
        var matching = goals.stream()
                .filter(goal -> goal.matcher().matches(type, target) && isUnlocked(goal) && !isCompleted(goal))
                .toList();
        matching.forEach(goal -> {
            var key = goal.progressKey();
            var milestoneAmount = goal.milestoneAt(stage(goal)).amount();
            var before = progress(goal);
            var after = progressService.add(key, player.getUniqueId(), amount);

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

    private void reachMilestones(LoadedGoal goal) {
        if (!isUnlocked(goal)) {
            return;
        }
        var stage = stage(goal);
        var progress = progress(goal);
        var wasCompleted = goal.isCompleted(stage);
        while (!goal.isCompleted(stage) && progress >= goal.milestoneAt(stage).amount()) {
            var milestone = goal.milestoneAt(stage);
            stage++;
            // Persisted before granting, so a crash can never grant the rewards twice
            progressService.setStage(goal.progressKey(), stage);

            // Broadcasts and rewards reach everyone at once, so they use the default language
            var placeholders = placeholders(goal, defaultLanguage(), progress, milestone.amount());
            plugin.messenger().broadcastMessage(NodePath.path("event", "goal", "milestone"), placeholders);
            milestone.rewards().forEach(reward -> grant(goal, reward, placeholders));
        }
        if (!wasCompleted && goal.isCompleted(stage)) {
            onCompleted(goal);
        }
    }

    private void grant(LoadedGoal goal, Reward reward, TagResolver placeholders) {
        try {
            reward.grant(plugin, placeholders);
        } catch (RuntimeException e) {
            YasmpPlugin.LOGGER.log(Level.SEVERE, "Failed to grant a reward of goal '" + goal.id() + "'", e);
        }
    }

    private void onCompleted(LoadedGoal goal) {
        var path = path(goal);
        var pathName = Placeholder.component("path", displayName(path, defaultLanguage()));
        var next = next(goal);
        if (next.isEmpty()) {
            plugin.messenger().broadcastMessage(NodePath.path("event", "goal", "path-completed"), pathName);
            return;
        }
        var nextGoal = next.get();
        plugin.messenger().broadcastMessage(NodePath.path("event", "goal", "unlocked"),
                placeholders(nextGoal, defaultLanguage(), progress(nextGoal), nextGoal.milestoneAt(stage(nextGoal)).amount()),
                pathName,
                Placeholder.unparsed("step", String.valueOf(nextGoal.index() + 1)),
                Placeholder.unparsed("steps", String.valueOf(path.steps().size())),
                Placeholder.component("task", task(nextGoal, defaultLanguage()))
        );
        // Usually nothing is reached yet, unless the next step had progress before it was locked again
        reachMilestones(nextGoal);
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

    /**
     * @return what players have to do, generated from the trigger with the formats in {@code gui.goals.task} of the language file:
     * the targets are formatted one by one, joined and inserted into the format of the trigger type.
     * Targets beyond {@code taskTargets} in goals.yml are summarized.
     */
    public Component task(LoadedGoal goal, Language language) {
        var messenger = plugin.messenger();
        var limit = Math.max(1, plugin.goalsConfiguration().main().taskTargets());
        var targets = goal.targets().stream()
                .limit(limit)
                .map(target -> messenger.component(language, NodePath.path("gui", "goals", "task", "target"),
                        Placeholder.component("target", targetName(target))))
                .toList();
        var more = goal.targets().size() - targets.size();
        var separator = messenger.component(language, NodePath.path("gui", "goals", "task", "separator"));
        var join = JoinConfiguration.builder().separator(separator);
        if (more == 0) {
            join.lastSeparator(messenger.component(language, NodePath.path("gui", "goals", "task", "last-separator")));
        }
        var names = Component.join(join.build(), targets);
        if (more > 0) {
            names = names.append(messenger.component(language, NodePath.path("gui", "goals", "task", "more"),
                    Placeholder.unparsed("amount", String.valueOf(more))));
        }
        return messenger.component(language,
                NodePath.path("gui", "goals", "task", goal.goal().trigger().type().name().toLowerCase(Locale.ROOT).replace('_', '-')),
                Placeholder.component("targets", names),
                Placeholder.unparsed("count", String.valueOf(goal.targets().size())));
    }

    private static Component targetName(Keyed target) {
        return target instanceof Translatable translatable
                ? Component.translatable(translatable)
                : Component.text(target.getKey().value());
    }

    /**
     * @return the path's name from the language file
     */
    public Component displayName(LoadedPath path, Language language) {
        return plugin.messenger().component(language, LanguagePaths.parse(path.path().displayName()));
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
