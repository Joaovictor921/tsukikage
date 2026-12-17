package com.katanaslendarias.item;

import com.katanaslendarias.registry.KLData;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

/** A scroll with one technique written on it. Combined with a Wanderer's Katana at the crafting table, the katana learns it. */
public class TechniqueScrollItem extends Item {
    public TechniqueScrollItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Item item, Technique t) {
        ItemStack s = new ItemStack(item);
        s.set(KLData.TECHNIQUE.get(), t.id);
        s.set(net.minecraft.core.component.DataComponents.RARITY, t.stars >= 5 ? Rarity.EPIC : t.stars >= 3 ? Rarity.RARE : t.stars == 2 ? Rarity.UNCOMMON : Rarity.COMMON);
        return s;
    }

    @Nullable
    public static Technique technique(ItemStack stack) {
        return Technique.byId(stack.get(KLData.TECHNIQUE.get()));
    }

    @Override
    public Component getName(ItemStack stack) {
        Technique t = technique(stack);
        if (t == null) {
            return super.getName(stack);
        }
        return Component.translatable("item.katanaslendarias.technique_scroll.of", t.title());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        Technique t = technique(stack);
        return t != null && t.stars >= 4;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Technique t = technique(stack);
        if (t == null) {
            tooltip.add(Component.translatable("item.katanaslendarias.technique_scroll.blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable("katanaslendarias.tooltip.level").withStyle(ChatFormatting.GRAY).append(Technique.stars(t.stars)));
        tooltip.add(t.description());
        tooltip.add(Component.translatable("katanaslendarias.tooltip.scroll_slot_" + t.tier()).withStyle(ChatFormatting.GOLD));
        tooltip.add(t.tier() == 2 ? Component.translatable("katanaslendarias.tooltip.needs_charge").withStyle(ChatFormatting.DARK_GRAY)
            : Component.translatable("katanaslendarias.tooltip.cooldown", t.cooldown / 20).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("item.katanaslendarias.technique_scroll.use").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }
}
