package dev.thezexquex.yasmpp.modules.progression.reward;

import dev.thezexquex.yasmpp.YasmpPlugin;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.inventory.BlastingRecipe;
import org.bukkit.inventory.CampfireRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.SmokingRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Adds a recipe to the server for all players, e.g. smelting rotten flesh into leather.
 * The recipe is added again on every start and removed when its progress is reset.
 *
 * @param id          unique name of the recipe, becomes the key {@code yasmpp:<id>}
 * @param recipeType  where the recipe is used
 * @param result      the resulting item like in {@code /give}, with its amount
 * @param ingredients for cooking recipes the single input, for shapeless recipes all inputs.
 *                    Item keys or item tags prefixed with {@code #}, e.g. {@code #minecraft:logs}
 * @param shape       for shaped recipes the rows of the crafting grid, each character stands for an entry of {@code keys}
 *                    and a space for an empty slot, e.g. {@code ["FF", "FF"]}
 * @param keys        for shaped recipes the ingredient of each character used in {@code shape}
 * @param experience  for cooking recipes the experience granted per item, 0 if not set
 * @param cookingTime for cooking recipes the time in ticks, the vanilla time of the recipe type if not set
 */
public record RecipeReward(
        String id,
        RecipeType recipeType,
        ConfiguredItem result,
        @Nullable List<String> ingredients,
        @Nullable List<String> shape,
        @Nullable Map<String, String> keys,
        @Nullable Float experience,
        @Nullable Integer cookingTime
) implements Reward {

    public enum RecipeType {
        FURNACE(200),
        SMOKING(100),
        BLASTING(100),
        CAMPFIRE(600),
        SHAPED(0),
        SHAPELESS(0);

        private final int defaultCookingTime;

        RecipeType(int defaultCookingTime) {
            this.defaultCookingTime = defaultCookingTime;
        }
    }

    @Override
    public void grant(YasmpPlugin plugin, TagResolver placeholders) {
        restore(plugin);
    }

    /**
     * Adds the recipe, replacing it if it exists, so that changes of the configuration are applied on reload.
     */
    @Override
    public void restore(YasmpPlugin plugin) {
        Recipe recipe;
        try {
            recipe = recipe();
        } catch (IllegalArgumentException e) {
            YasmpPlugin.LOGGER.warning("Can not add recipe '" + id + "': " + e.getMessage());
            return;
        }
        Bukkit.removeRecipe(key(), false);
        Bukkit.addRecipe(recipe, true);
    }

    @Override
    public void revoke(YasmpPlugin plugin) {
        if (id != null) {
            Bukkit.removeRecipe(key(), true);
        }
    }

    @Override
    public void validate() {
        recipe();
    }

    private NamespacedKey key() {
        return new NamespacedKey("yasmpp", id);
    }

    /**
     * @throws IllegalArgumentException if the recipe is not configured correctly
     */
    private Recipe recipe() {
        if (id == null || !id.matches("[a-z0-9_./-]+")) {
            throw new IllegalArgumentException("The recipe id '" + id + "' may only contain a-z, 0-9, '_', '.', '/' and '-'");
        }
        if (recipeType == null) {
            throw new IllegalArgumentException("The recipe type of '" + id + "' is missing");
        }
        if (result == null) {
            throw new IllegalArgumentException("The result of recipe '" + id + "' is missing");
        }
        var key = key();
        var resultItem = result.toItemStack().asQuantity(Math.max(1, result.amount()));
        return switch (recipeType) {
            case FURNACE, SMOKING, BLASTING, CAMPFIRE -> cookingRecipe(key, resultItem);
            case SHAPELESS -> {
                var ingredientList = required(ingredients, "ingredients");
                if (ingredientList.size() > 9) {
                    throw new IllegalArgumentException("Recipe '" + id + "' has more than 9 ingredients");
                }
                var recipe = new ShapelessRecipe(key, resultItem);
                ingredientList.forEach(ingredient -> recipe.addIngredient(choice(ingredient)));
                yield recipe;
            }
            case SHAPED -> {
                var rows = required(shape, "shape");
                var recipe = new ShapedRecipe(key, resultItem).shape(rows.toArray(String[]::new));
                required(keys, "keys").forEach((character, ingredient) -> {
                    if (character.length() != 1) {
                        throw new IllegalArgumentException("Key '" + character + "' of recipe '" + id + "' must be a single character");
                    }
                    recipe.setIngredient(character.charAt(0), choice(ingredient));
                });
                yield recipe;
            }
        };
    }

    private Recipe cookingRecipe(NamespacedKey key, ItemStack resultItem) {
        var ingredientList = required(ingredients, "ingredients");
        if (ingredientList.size() != 1) {
            throw new IllegalArgumentException("Cooking recipe '" + id + "' needs exactly one ingredient");
        }
        var input = choice(ingredientList.getFirst());
        var exp = experience == null ? 0 : experience;
        var time = cookingTime == null ? recipeType.defaultCookingTime : cookingTime;
        return switch (recipeType) {
            case FURNACE -> new FurnaceRecipe(key, resultItem, input, exp, time);
            case SMOKING -> new SmokingRecipe(key, resultItem, input, exp, time);
            case BLASTING -> new BlastingRecipe(key, resultItem, input, exp, time);
            case CAMPFIRE -> new CampfireRecipe(key, resultItem, input, exp, time);
            default -> throw new IllegalStateException();
        };
    }

    private <T> T required(@Nullable T value, String field) {
        if (value == null || (value instanceof List<?> list && list.isEmpty()) || (value instanceof Map<?, ?> map && map.isEmpty())) {
            throw new IllegalArgumentException("Recipe '" + id + "' of type " + recipeType + " needs " + field);
        }
        return value;
    }

    private RecipeChoice choice(String ingredient) {
        if (ingredient.startsWith("#")) {
            var tagKey = NamespacedKey.fromString(ingredient.substring(1).toLowerCase());
            var tag = tagKey == null ? null : Bukkit.getTag(Tag.REGISTRY_ITEMS, tagKey, Material.class);
            if (tag == null) {
                throw new IllegalArgumentException("Unknown item tag '" + ingredient + "' in recipe '" + id + "'");
            }
            return new RecipeChoice.MaterialChoice(tag);
        }
        var material = Material.matchMaterial(ingredient);
        if (material == null || !material.isItem()) {
            throw new IllegalArgumentException("Unknown item '" + ingredient + "' in recipe '" + id + "'");
        }
        return new RecipeChoice.MaterialChoice(material);
    }
}
