package dev.thezexquex.yasmpp.modules.progression.reward;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * An item as written in configurations.
 *
 * @param item   the item like in {@code /give}, with optional components,
 *               e.g. {@code minecraft:potion[potion_contents={potion:"minecraft:night_vision"}]}
 * @param amount how many, may exceed the stack size. 1 if not set.
 */
public record ConfiguredItem(String item, int amount) {

    /**
     * @throws IllegalArgumentException if the item can not be parsed
     */
    public ItemStack toItemStack() {
        if (item == null || item.isBlank()) {
            throw new IllegalArgumentException("An item is missing");
        }
        try {
            return Bukkit.getItemFactory().createItemStack(item);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid item '" + item + "'", e);
        }
    }

    /**
     * @return the item split into stacks no larger than its stack size
     * @throws IllegalArgumentException if the item can not be parsed
     */
    public List<ItemStack> toItemStacks() {
        var stack = toItemStack();
        var maxStackSize = stack.getMaxStackSize();
        var stacks = new ArrayList<ItemStack>();
        for (var remaining = Math.max(1, amount); remaining > 0; remaining -= maxStackSize) {
            stacks.add(stack.asQuantity(Math.min(remaining, maxStackSize)));
        }
        return stacks;
    }
}
