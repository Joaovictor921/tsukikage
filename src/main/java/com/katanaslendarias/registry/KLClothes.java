package com.katanaslendarias.registry;

import com.katanaslendarias.KatanasLendarias;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Clothes without armour, to wear outside a fight: a headband (hachimaki), a kimono, a hakama and straw sandals (zori), in four
 * colours: indigo (aizome), crimson (beni), black (sumi) and white (shiro).
 */
public final class KLClothes {
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, KatanasLendarias.MODID);
    public static final String[] COLORS = {"aizome", "beni", "sumi", "shiro"};
    private static final ArmorItem.Type[] TYPES = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
    private static final String[] PIECES = {"hachimaki", "kimono", "hakama", "zori"};
    public static final Map<String, DeferredItem<ArmorItem>> ITEMS = new LinkedHashMap<>();

    static {
        for (String color : COLORS) {
            DeferredHolder<ArmorMaterial, ArmorMaterial> material = MATERIALS.register("kimono_" + color, () -> {
                Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
                for (ArmorItem.Type t : ArmorItem.Type.values()) {
                    defense.put(t, 0);
                }
                return new ArmorMaterial(defense, 12, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.WHITE_WOOL),
                    List.of(new ArmorMaterial.Layer(KatanasLendarias.id("kimono_" + color))), 0.0F, 0.0F);
            });
            for (int i = 0; i < 4; i++) {
                ArmorItem.Type type = TYPES[i];
                String id = color + "_" + PIECES[i];
                ITEMS.put(id, KLItems.ITEMS.register(id, () -> new ArmorItem(material, type, new Item.Properties().durability(type.getDurability(8)))));
            }
        }
    }

    private KLClothes() {
    }

    public static void init() {
    }

    public static List<ItemStack> all() {
        return ITEMS.values().stream().map(d -> new ItemStack(d.get())).toList();
    }
}
