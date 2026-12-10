package dev.thezexquex.yasmpp.modules.progression.trigger;

import dev.thezexquex.yasmpp.YasmpPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
     * Resolves the targets once, so that matching a single action is a set lookup.
     * Unknown targets are logged and skipped.
     */
    public TargetMatcher matcher() {
        var keys = new HashSet<NamespacedKey>();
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
                tag.getValues().forEach(value -> keys.add(value.getKey()));
            } else if (type.lookup(key) == null) {
                YasmpPlugin.LOGGER.warning("Unknown " + type + " target '" + target + "'");
            } else {
                keys.add(key);
            }
        }
        return new TargetMatcher(type, Set.copyOf(keys));
    }

    public record TargetMatcher(TriggerType type, Set<NamespacedKey> keys) {
        public boolean matches(TriggerType type, Keyed target) {
            return this.type == type && keys.contains(target.getKey());
        }
    }
}
