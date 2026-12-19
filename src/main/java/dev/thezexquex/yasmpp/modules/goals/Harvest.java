package dev.thezexquex.yasmpp.modules.goals;

import org.bukkit.Material;
import org.bukkit.block.data.Ageable;

import java.util.Set;

/**
 * Decides which broken blocks count as harvested for {@link dev.thezexquex.yasmpp.modules.progression.trigger.TriggerType#HARVEST}:
 * <ul>
 *     <li>Stalks (sugar cane, cactus, bamboo) count with every block of the stalk above the broken one, since they break along.
 *     Blocks placed by players do not count, so a planted base block does not count, but what grew on it does.</li>
 *     <li>Other blocks with an age, e.g. wheat, carrots, potatoes, beetroots, cocoa or nether wart, count only when fully grown.
 *     Planting them is fine.</li>
 *     <li>All other blocks, e.g. pumpkins and melons, count unless they were placed by players.</li>
 * </ul>
 */
public final class Harvest {
    private static final Set<Material> STALKS = Set.of(Material.SUGAR_CANE, Material.CACTUS, Material.BAMBOO);

    private Harvest() {
    }

    public static boolean isStalk(Material material) {
        return STALKS.contains(material);
    }

    /**
     * @return whether harvesting the block only counts if it was not placed by a player
     */
    public static boolean checksPlacement(Material material) {
        return isStalk(material) || !(material.isBlock() && material.createBlockData() instanceof Ageable);
    }
}
