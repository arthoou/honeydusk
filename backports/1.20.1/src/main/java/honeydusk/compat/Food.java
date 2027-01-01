package honeydusk.compat;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

// what 1.21 keeps as the FOOD component of a stack: 1.20.1 asks the item, and counts saturation as a share of the nutrition
public final class Food {
    private Food() {}

    public static FoodProperties of(ItemStack stack) { return stack.isEdible() ? stack.getItem().getFoodProperties() : null; }

    public static int nutrition(FoodProperties food) { return food.getNutrition(); }

    public static float saturation(FoodProperties food) { return food.getNutrition() * food.getSaturationModifier() * 2.0f; }
}
