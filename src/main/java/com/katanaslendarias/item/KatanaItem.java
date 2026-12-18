package com.katanaslendarias.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

public class KatanaItem extends SwordItem {
    public static final Tier LEGENDARY = new Tier() {
        @Override public int getUses() { return 4200; }
        @Override public float getSpeed() { return 10.0F; }
        @Override public float getAttackDamageBonus() { return 6.0F; }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_NETHERITE_TOOL; }
        @Override public int getEnchantmentValue() { return 22; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.NETHERITE_INGOT); }
    };

    private final Theme theme;

    public KatanaItem(Theme theme, Properties properties) {
        this(theme, properties, LEGENDARY);
    }

    protected KatanaItem(Theme theme, Properties properties, Tier tier) {
        super(tier, properties);
        this.theme = theme;
    }

    /** "Nível ★★★" in the colour of the katana's level; the bosses' blades say where they came from */
    public static Component level(Theme t) {
        return Component.translatable("katanaslendarias.tooltip.level").withStyle(ChatFormatting.GRAY).append(Technique.stars(t.tier()))
            .append(t.relic() ? Component.translatable("katanaslendarias.tooltip.relic").withStyle(ChatFormatting.DARK_RED) : Component.empty());
    }

    public Theme theme() {
        return this.theme;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String key = stack.getDescriptionId();
        tooltip.add(level(this.theme));
        tooltip.add(Component.translatable(key + ".lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("katanaslendarias.tooltip.skill").withStyle(ChatFormatting.GOLD)
            .append(Component.translatable(key + ".skill").withStyle(ChatFormatting.YELLOW)));
        if (this.theme.tier() >= 4) {
            tooltip.add(Component.translatable("katanaslendarias.tooltip.power_c").withStyle(ChatFormatting.DARK_PURPLE)
                .append(Component.translatable(key + ".power_c").withStyle(ChatFormatting.LIGHT_PURPLE)).append(Component.literal(" [M]").withStyle(ChatFormatting.DARK_GRAY)));
            tooltip.add(Component.literal("  ").append(Component.translatable(key + ".power_c.desc")).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("katanaslendarias.tooltip.ult").withStyle(ChatFormatting.RED)
            .append(Component.translatable(key + ".ult").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
            .append(Component.literal(" [V]").withStyle(ChatFormatting.DARK_GRAY)));
    }
}
