package dev.thezexquex.yasmpp.modules.progression.trigger;

import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Tag;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/**
 * What a player has to do to make progress. Each type defines which registry its targets are looked up in.
 */
public enum TriggerType {
    BLOCK_BREAK(Tag.REGISTRY_BLOCKS, Material.class, Registry.MATERIAL::get),
    ENTITY_KILL(Tag.REGISTRY_ENTITY_TYPES, EntityType.class, Registry.ENTITY_TYPE::get);

    private final String tagRegistry;
    private final Class<? extends Keyed> targetClass;
    private final Function<NamespacedKey, @Nullable Keyed> lookup;

    TriggerType(String tagRegistry, Class<? extends Keyed> targetClass, Function<NamespacedKey, @Nullable Keyed> lookup) {
        this.tagRegistry = tagRegistry;
        this.targetClass = targetClass;
        this.lookup = lookup;
    }

    public String tagRegistry() {
        return tagRegistry;
    }

    public Class<? extends Keyed> targetClass() {
        return targetClass;
    }

    public @Nullable Keyed lookup(NamespacedKey key) {
        return lookup.apply(key);
    }
}
