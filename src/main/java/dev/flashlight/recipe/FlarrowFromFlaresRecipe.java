package dev.flashlight.recipe;

import dev.flashlight.ModItems;
import dev.flashlight.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;

/**
 * One arrow + eight flares -> eight flarrows. A custom recipe because the flares may be of any colours: if all eight
 * share a colour the flarrows keep it, otherwise they come out undyed (and can be recoloured with a dye).
 */
public class FlarrowFromFlaresRecipe extends CustomRecipe {
    public FlarrowFromFlaresRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        int arrows = 0, flares = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) continue;
            if (s.is(Items.ARROW)) arrows++;
            else if (s.is(ModItems.FLARE.get())) flares++;
            else return false;
        }
        return arrows == 1 && flares == 8;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Integer color = null;
        boolean mixed = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (!s.is(ModItems.FLARE.get())) continue;
            DyedItemColor dyed = s.get(DataComponents.DYED_COLOR);
            int c = dyed == null ? -1 : dyed.rgb();
            if (color == null) color = c;
            else if (color != c) mixed = true;
        }
        ItemStack out = new ItemStack(ModItems.FLARROW.get(), 8);
        if (!mixed && color != null && color >= 0) {
            out.set(DataComponents.DYED_COLOR, new DyedItemColor(color, false));
        }
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 9;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.FLARROW_FROM_FLARES.get();
    }
}
