package com.katanaslendarias.item;

import com.katanaslendarias.registry.KLData;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * The Wanderer's Katana: two iron ingots and a stick. It starts at 10 damage and grows with every whetstone, up to 15 sharpenings
 * (40 damage, as much as a three-star katana). It has no ultimate of its own; instead it learns one technique from a scroll.
 */
public class WandererKatanaItem extends KatanaItem {
    public static final int MAX_SHARPNESS = 15;
    public static final float BASE_DAMAGE = 10.0F;
    private static final float SPEED = -2.2F;

    public static final Tier STEEL = new Tier() {
        @Override public int getUses() { return 1400; }
        @Override public float getSpeed() { return 7.0F; }
        @Override public float getAttackDamageBonus() { return 0.0F; }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_IRON_TOOL; }
        @Override public int getEnchantmentValue() { return 14; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.IRON_INGOT); }
    };

    public WandererKatanaItem(Item.Properties properties) {
        super(Theme.HAGANE, properties, STEEL);
    }

    /** damage the edge adds at each level: +1 for the first five, +2 for the next five, +3 for the last five */
    public static float bonus(int level) {
        float b = 0;
        for (int i = 1; i <= level; i++) {
            b += i <= 5 ? 1 : i <= 10 ? 2 : 3;
        }
        return b;
    }

    /** which whetstone sharpens it from this level: 1 iron, 2 diamond, 3 netherite; 0 when it is as sharp as it gets */
    public static int stoneFor(int level) {
        return level >= MAX_SHARPNESS ? 0 : level < 5 ? 1 : level < 10 ? 2 : 3;
    }

    public static ItemAttributeModifiers attributes(int level) {
        // the player's own hand counts 1
        return ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, BASE_DAMAGE - 1 + bonus(level), AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, SPEED, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
            .build();
    }

    public static int sharpness(ItemStack stack) {
        return stack.getOrDefault(KLData.SHARPNESS.get(), 0);
    }

    @Nullable
    public static Technique technique(ItemStack stack) {
        return Technique.byId(stack.get(KLData.TECHNIQUE.get()));
    }

    public static void sharpen(ItemStack stack, int level) {
        stack.set(KLData.SHARPNESS.get(), level);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes(level));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return technique(stack) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(level(this.theme()));
        tooltip.add(Component.translatable("item.katanaslendarias.hagane_katana.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        int s = sharpness(stack);
        tooltip.add(Component.translatable("katanaslendarias.tooltip.sharpness", s, MAX_SHARPNESS).withStyle(ChatFormatting.WHITE));
        int stone = stoneFor(s);
        if (stone > 0) {
            tooltip.add(Component.translatable("katanaslendarias.tooltip.next_stone",
                Component.translatable(stone == 1 ? "item.katanaslendarias.whetstone" : stone == 2 ? "item.katanaslendarias.diamond_whetstone"
                    : "item.katanaslendarias.netherite_whetstone")).withStyle(ChatFormatting.DARK_GRAY));
        }
        Technique t = technique(stack);
        if (t == null) {
            tooltip.add(Component.translatable("katanaslendarias.tooltip.no_technique").withStyle(ChatFormatting.DARK_AQUA));
        } else {
            tooltip.add(Component.translatable("katanaslendarias.tooltip.technique").withStyle(ChatFormatting.GOLD).append(t.title()).append(" ").append(Technique.stars(t.stars))
                .append(Component.literal(" [Z]").withStyle(ChatFormatting.DARK_GRAY)));
            tooltip.add(t.description());
            if (t.stars < 5) {
                tooltip.add(Component.translatable("katanaslendarias.tooltip.swap_rule", t.stars + 1).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            }
        }
    }
}
