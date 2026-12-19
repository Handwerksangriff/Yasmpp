package dev.thezexquex.yasmpp.modules.progression.trigger;

import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Tag;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Function;

/**
 * What a player has to do to make progress. Each type defines which registry its targets are looked up in
 * and which tag registries its tags are searched in, in order.
 */
public enum TriggerType {
    /**
     * Breaking a block, blocks placed by players do not count.
     */
    BLOCK_BREAK(List.of(Tag.REGISTRY_BLOCKS, Tag.REGISTRY_ITEMS), Material.class, Registry.MATERIAL::get),
    /**
     * Harvesting a plant by breaking it, see {@link dev.thezexquex.yasmpp.modules.goals.Harvest} for what counts.
     */
    HARVEST(List.of(Tag.REGISTRY_BLOCKS, Tag.REGISTRY_ITEMS), Material.class, Registry.MATERIAL::get),
    /**
     * Killing an entity.
     */
    ENTITY_KILL(List.of(Tag.REGISTRY_ENTITY_TYPES), EntityType.class, Registry.ENTITY_TYPE::get),
    /**
     * Crafting an item in the crafting grid of the inventory or a crafting table, counted per resulting item.
     */
    CRAFT_ITEM(List.of(Tag.REGISTRY_ITEMS), Material.class, Registry.MATERIAL::get),
    /**
     * Taking an item out of a furnace, smoker or blast furnace, counted per item.
     */
    SMELT_ITEM(List.of(Tag.REGISTRY_ITEMS), Material.class, Registry.MATERIAL::get);

    private final List<String> tagRegistries;
    private final Class<? extends Keyed> targetClass;
    private final Function<NamespacedKey, @Nullable Keyed> lookup;

    TriggerType(List<String> tagRegistries, Class<? extends Keyed> targetClass, Function<NamespacedKey, @Nullable Keyed> lookup) {
        this.tagRegistries = tagRegistries;
        this.targetClass = targetClass;
        this.lookup = lookup;
    }

    /**
     * @return the registries a tag is searched in, the first one containing the tag is used
     */
    public List<String> tagRegistries() {
        return tagRegistries;
    }

    public Class<? extends Keyed> targetClass() {
        return targetClass;
    }

    public @Nullable Keyed lookup(NamespacedKey key) {
        return lookup.apply(key);
    }
}
