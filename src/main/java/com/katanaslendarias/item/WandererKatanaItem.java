package com.katanaslendarias.item;

import com.katanaslendarias.registry.KLData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
 * The Wanderer's Katana: two iron ingots and a stick. It starts at 10 damage and grows on the sharpeners, up to 25 sharpenings
 * (50 damage): five sharpeners, from stone to hihiirokane, five sharpenings each. It carries four techniques learned from
 * scrolls: one basic [B], two intermediate [N] [M] and one ultimate [V].
 */
public class WandererKatanaItem extends KatanaItem {
    public static final int MAX_SHARPNESS = 25;
    public static final float BASE_DAMAGE = 10.0F;
    private static final float SPEED = -2.2F;
    /** the sharpeners, from the first to the last: each one takes the edge five levels further */
    public static final String[] SHARPENERS = {"stone", "iron", "tamahagane", "diamond", "hihiirokane"};
    /** the keys of the four slots */
    private static final String[] KEYS = {"B", "N", "M", "V"};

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

    /** damage the edge adds at each level: +1 on stone, +2 on iron, tamahagane and diamond, +1 on hihiirokane: 40 in all */
    public static float bonus(int level) {
        float b = 0;
        for (int i = 1; i <= level; i++) {
            b += i <= 5 ? 1 : i <= 20 ? 2 : 1;
        }
        return b;
    }

    /** which sharpener takes it further from this level: 1 stone ... 5 hihiirokane; 0 when it is as sharp as it gets */
    public static int stoneFor(int level) {
        return level >= MAX_SHARPNESS ? 0 : level / 5 + 1;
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

    public static void sharpen(ItemStack stack, int level) {
        stack.set(KLData.SHARPNESS.get(), level);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes(level));
    }

    /** the technique in the basic slot */
    @Nullable
    public static Technique technique(ItemStack stack) {
        return slots(stack)[Technique.BASIC];
    }

    /** the four slots: basic, intermediate, intermediate, ultimate (null when empty) */
    public static Technique[] slots(ItemStack stack) {
        Technique[] out = new Technique[4];
        List<String> l = stack.get(KLData.TECH_SLOTS.get());
        if (l != null) {
            for (int i = 0; i < Math.min(4, l.size()); i++) {
                out[i] = Technique.byId(l.get(i));
            }
            return out;
        }
        // a katana from before the four slots: its one technique goes where it belongs
        Technique old = Technique.byId(stack.get(KLData.TECHNIQUE.get()));
        if (old != null) {
            out[old.tier() == 0 ? Technique.BASIC : old.tier() == 1 ? Technique.MID_A : Technique.ULT] = old;
        }
        return out;
    }

    static void store(ItemStack stack, Technique[] slots) {
        List<String> l = new ArrayList<>();
        for (Technique t : slots) {
            l.add(t == null ? "" : t.id);
        }
        stack.set(KLData.TECH_SLOTS.get(), l);
        if (slots[Technique.BASIC] != null) {
            stack.set(KLData.TECHNIQUE.get(), slots[Technique.BASIC].id);
        } else {
            stack.remove(KLData.TECHNIQUE.get());
        }
    }

    /**
     * The slot a scroll would go to, or -1 if it cannot be learned: a technique already known is not learned twice; a full slot
     * only takes a technique of as many stars or more (of the two intermediate slots, the one with fewer stars, the second on a tie).
     */
    public static int slotFor(ItemStack stack, Technique learn) {
        Technique[] s = slots(stack);
        for (Technique t : s) {
            if (t == learn) {
                return -1;
            }
        }
        int slot;
        if (learn.tier() == 1) {
            if (s[Technique.MID_A] == null) {
                slot = Technique.MID_A;
            } else if (s[Technique.MID_B] == null) {
                slot = Technique.MID_B;
            } else {
                slot = s[Technique.MID_A].stars < s[Technique.MID_B].stars ? Technique.MID_A : Technique.MID_B;
            }
        } else {
            slot = learn.tier() == 0 ? Technique.BASIC : Technique.ULT;
        }
        return s[slot] == null || learn.stars >= s[slot].stars ? slot : -1;
    }

    /** a copy of the katana that knows this technique too, or empty if it cannot learn it */
    public static ItemStack learn(ItemStack stack, Technique learn) {
        int slot = slotFor(stack, learn);
        if (slot < 0) {
            return ItemStack.EMPTY;
        }
        ItemStack out = stack.copyWithCount(1);
        Technique[] s = slots(out);
        s[slot] = learn;
        store(out, s);
        return out;
    }

    public static MutableComponent sharpenerName(int tier) {
        return Component.translatable("block.katanaslendarias." + SHARPENERS[Math.max(0, Math.min(4, tier - 1))] + "_sharpener");
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        for (Technique t : slots(stack)) {
            if (t != null) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(level(this.theme()));
        tooltip.add(Component.translatable("item.katanaslendarias.hagane_katana.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        int s = sharpness(stack);
        tooltip.add(Component.translatable("katanaslendarias.tooltip.sharpness", s, MAX_SHARPNESS).withStyle(ChatFormatting.WHITE)
            .append(Component.literal("  (" + (int) (BASE_DAMAGE + bonus(s)) + ")").withStyle(ChatFormatting.DARK_GRAY)));
        int stone = stoneFor(s);
        if (stone > 0) {
            tooltip.add(Component.translatable("katanaslendarias.tooltip.next_stone", sharpenerName(stone)).withStyle(ChatFormatting.DARK_GRAY));
        }
        Technique[] slots = slots(stack);
        for (int i = 0; i < 4; i++) {
            Technique t = slots[i];
            MutableComponent line = Component.literal("[" + KEYS[i] + "] ").withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.translatable("katanaslendarias.tooltip.slot_" + i).withStyle(ChatFormatting.GOLD)).append(" ");
            if (t == null) {
                line.append(Component.translatable("katanaslendarias.tooltip.slot_empty").withStyle(ChatFormatting.DARK_AQUA));
            } else {
                line.append(t.title()).append(" ").append(Technique.stars(t.stars));
            }
            tooltip.add(line);
            if (t != null) {
                tooltip.add(Component.literal("   ").append(t.description()));
            }
        }
        tooltip.add(Component.translatable("katanaslendarias.tooltip.slots_rule").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
