package dev.thezexquex.yasmpp.modules.progression.trigger;

import dev.thezexquex.yasmpp.YasmpPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Describes which actions count towards a progress, e.g. breaking stone or killing zombies.
 *
 * @param type    the action
 * @param targets keys of the matching blocks, items or entities ({@code stone}, {@code minecraft:zombie})
 *                or tags prefixed with {@code #} ({@code #minecraft:base_stone_overworld}, {@code #minecraft:logs}).
 *                Blocks may also be given by item tags.
 */
public record Trigger(TriggerType type, List<String> targets) {

    /**
     * Resolves the targets in the configured order, tags are expanded to their values sorted by key.
     * Unknown targets are logged and skipped, duplicates are kept once.
     */
    public List<Keyed> resolveTargets() {
        var resolved = new LinkedHashMap<NamespacedKey, Keyed>();
        for (var target : targets) {
            var isTag = target.startsWith("#");
            var key = NamespacedKey.fromString((isTag ? target.substring(1) : target).toLowerCase());
            if (key == null) {
                YasmpPlugin.LOGGER.warning("Invalid " + type + " target '" + target + "'");
                continue;
            }
            if (isTag) {
                var tag = type.tagRegistries().stream()
                        .map(registry -> Bukkit.getTag(registry, key, type.targetClass()))
                        .filter(Objects::nonNull)
                        .findFirst()
                        .orElse(null);
                if (tag == null) {
                    YasmpPlugin.LOGGER.warning("Unknown " + type + " tag '" + target + "'");
                    continue;
                }
                tag.getValues().stream()
                        .sorted(Comparator.comparing(value -> value.getKey().toString()))
                        .forEach(value -> resolved.putIfAbsent(value.getKey(), value));
            } else {
                var value = type.lookup(key);
                if (value == null) {
                    YasmpPlugin.LOGGER.warning("Unknown " + type + " target '" + target + "'");
                } else {
                    resolved.putIfAbsent(key, value);
                }
            }
        }
        return List.copyOf(resolved.values());
    }

    /**
     * @param resolvedTargets the targets as returned by {@link #resolveTargets()}
     */
    public TargetMatcher matcher(List<Keyed> resolvedTargets) {
        return new TargetMatcher(type, resolvedTargets.stream().map(Keyed::getKey).collect(Collectors.toUnmodifiableSet()));
    }

    public record TargetMatcher(TriggerType type, Set<NamespacedKey> keys) {
        public boolean matches(TriggerType type, Keyed target) {
            return this.type == type && keys.contains(target.getKey());
        }
    }
}
