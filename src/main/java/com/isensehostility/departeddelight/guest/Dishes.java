package com.isensehostility.departeddelight.guest;

import com.isensehostility.departeddelight.DepartedDelight;
import com.isensehostility.departeddelight.registry.ModTags;
import com.isensehostility.departeddelight.util.Compat;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Knows which items count as a dish, and what they are made of.
 * A dish is anything in the food type tags, plus every food cooked in a Farmer's Delight cooking pot,
 * so dishes from other addons join in without any extra setup.
 */
public final class Dishes {
    private static final String COOKING_RECIPE = "farmersdelight:cooking";

    /** What the recipes say, read once after every data pack reload. */
    private record Cookbook(Map<Item, FoodType> cooked, Map<Item, List<Item>> ingredients) {
    }

    private static Cookbook cookbook;
    private static WeakReference<RecipeManager> cookbookSource = new WeakReference<>(null);

    private Dishes() {
    }

    /** The food type of an item, or null if it is not a dish. Clients only see the tagged dishes. */
    public static FoodType typeOf(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (FoodType type : FoodType.values()) {
            if (stack.is(type.tag())) {
                return type;
            }
        }
        return level instanceof ServerLevel server ? cookbook(server).cooked().get(stack.getItem()) : null;
    }

    /** Every dish of this type that a guest may have as a favorite, in a stable order. */
    public static List<Item> favorites(ServerLevel level, FoodType type) {
        Set<Item> dishes = new LinkedHashSet<>(inTag(type.tag()));
        cookbook(level).cooked().forEach((item, cookedType) -> {
            if (cookedType == type) {
                dishes.add(item);
            }
        });
        return sortedFavorites(dishes);
    }

    /** Every item in the tag that a guest may have as a favorite, in a stable order. */
    public static List<Item> favorites(TagKey<Item> tag) {
        return sortedFavorites(inTag(tag));
    }

    /** The ingredients of a dish, from its most telling recipe. Empty if it has no recipe. */
    public static List<Item> ingredients(ServerLevel level, Item dish) {
        Map<Item, List<Item>> recipes = cookbook(level).ingredients();
        List<Item> ingredients = recipes.getOrDefault(dish, List.of());
        // A plate from a feast has no recipe of its own, but the feast does.
        Item feast = ingredients.isEmpty() ? Compat.item(Compat.id(dish) + "_block") : null;
        return feast == null ? ingredients : recipes.getOrDefault(feast, List.of());
    }

    private static List<Item> inTag(TagKey<Item> tag) {
        List<Item> items = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(tag).forEach(holder -> items.add(holder.value()));
        return items;
    }

    private static List<Item> sortedFavorites(Iterable<Item> dishes) {
        List<Item> items = new ArrayList<>();
        for (Item item : dishes) {
            if (!new ItemStack(item).is(ModTags.NEVER_FAVORITE)) {
                items.add(item);
            }
        }
        items.sort(Comparator.comparing(Compat::id));
        return items;
    }

    private static Cookbook cookbook(ServerLevel level) {
        RecipeManager recipes = level.getServer().getRecipeManager();
        if (cookbook == null || cookbookSource.get() != recipes) {
            cookbook = readRecipes(level);
            cookbookSource = new WeakReference<>(recipes);
        }
        return cookbook;
    }

    private static Cookbook readRecipes(ServerLevel level) {
        Map<Item, FoodType> cooked = new LinkedHashMap<>();
        Map<Item, List<Item>> ingredients = new HashMap<>();
        Set<Item> fromCookingPot = new HashSet<>();
        for (Recipe<?> recipe : Compat.recipes(level)) {
            try {
                ItemStack result = Compat.result(recipe, level);
                if (result == null || result.isEmpty()) {
                    continue;
                }
                Item dish = result.getItem();
                boolean isCooking = Compat.typeId(recipe).equals(COOKING_RECIPE);
                if (isCooking && Compat.isFood(result) && !isTagged(result)) {
                    cooked.put(dish, result.getUseAnimation() == UseAnim.DRINK ? FoodType.DRINKS : FoodType.MEALS);
                }
                List<Item> found = tellingIngredients(recipe);
                // The cooking pot says more about a dish than any other recipe. Otherwise the longest recipe wins.
                boolean better = isCooking ? fromCookingPot.add(dish) : !fromCookingPot.contains(dish)
                        && found.size() > ingredients.getOrDefault(dish, List.of()).size();
                if (better && !found.isEmpty()) {
                    ingredients.put(dish, found);
                }
            } catch (RuntimeException e) {
                DepartedDelight.LOGGER.debug("Skipping a recipe that cannot be read", e);
            }
        }
        return new Cookbook(cooked, ingredients);
    }

    private static List<Item> tellingIngredients(Recipe<?> recipe) {
        Set<Item> found = new LinkedHashSet<>();
        for (Item ingredient : Compat.ingredients(recipe)) {
            if (!new ItemStack(ingredient).is(ModTags.BORING_CLUES)) {
                found.add(ingredient);
            }
        }
        return List.copyOf(found);
    }

    private static boolean isTagged(ItemStack stack) {
        for (FoodType type : FoodType.values()) {
            if (stack.is(type.tag())) {
                return true;
            }
        }
        return false;
    }
}
