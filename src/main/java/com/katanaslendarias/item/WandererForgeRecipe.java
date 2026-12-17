package com.katanaslendarias.item;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.registry.KLData;
import com.katanaslendarias.registry.KLItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * At the crafting table, the Wanderer's Katana with one more thing:
 * <ul>
 * <li>a whetstone of the right kind: one level sharper;</li>
 * <li>a technique scroll: the katana learns it, if it knows none yet or the scroll has more stars than what it knows.</li>
 * </ul>
 */
public class WandererForgeRecipe extends CustomRecipe {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, KatanasLendarias.MODID);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<WandererForgeRecipe>> SERIALIZER = SERIALIZERS.register("wanderer_forge",
        () -> new SimpleCraftingRecipeSerializer<>(WandererForgeRecipe::new));

    public WandererForgeRecipe(CraftingBookCategory category) {
        super(category);
    }

    private record Parts(ItemStack katana, ItemStack other) {
    }

    private static Parts parts(CraftingInput in) {
        ItemStack katana = ItemStack.EMPTY, other = ItemStack.EMPTY;
        for (int i = 0; i < in.size(); i++) {
            ItemStack s = in.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            if (s.is(KLItems.HAGANE_KATANA.get()) && katana.isEmpty()) {
                katana = s;
            } else if (other.isEmpty()) {
                other = s;
            } else {
                return null;
            }
        }
        return katana.isEmpty() || other.isEmpty() ? null : new Parts(katana, other);
    }

    private static int stone(ItemStack s) {
        return s.is(KLItems.WHETSTONE.get()) ? 1 : s.is(KLItems.DIAMOND_WHETSTONE.get()) ? 2 : s.is(KLItems.NETHERITE_WHETSTONE.get()) ? 3 : 0;
    }

    @Override
    public boolean matches(CraftingInput in, Level level) {
        return !result(in).isEmpty();
    }

    private static ItemStack result(CraftingInput in) {
        Parts p = parts(in);
        if (p == null) {
            return ItemStack.EMPTY;
        }
        int stone = stone(p.other);
        if (stone > 0) {
            int lv = WandererKatanaItem.sharpness(p.katana);
            if (WandererKatanaItem.stoneFor(lv) != stone) {
                return ItemStack.EMPTY;
            }
            ItemStack out = p.katana.copyWithCount(1);
            WandererKatanaItem.sharpen(out, lv + 1);
            return out;
        }
        if (p.other.is(KLItems.TECHNIQUE_SCROLL.get())) {
            Technique learn = TechniqueScrollItem.technique(p.other), known = WandererKatanaItem.technique(p.katana);
            if (learn == null || known != null && learn.stars <= known.stars) {
                return ItemStack.EMPTY;
            }
            ItemStack out = p.katana.copyWithCount(1);
            out.set(KLData.TECHNIQUE.get(), learn.id);
            return out;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack assemble(CraftingInput in, HolderLookup.Provider registries) {
        return result(in);
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }
}
