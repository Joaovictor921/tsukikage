package com.katanaslendarias.registry;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.item.KatanaItem;
import com.katanaslendarias.item.Theme;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class KLItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KatanasLendarias.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, KatanasLendarias.MODID);

    /** Katana do Sol Dourado: the golden blade of the "gate of swords". */
    public static final DeferredItem<KatanaItem> AURUM_KATANA = katana("aurum_katana", Theme.AURUM, 10, -2.2F);
    /** Lua Rubra: crimson moon iai blade. */
    public static final DeferredItem<KatanaItem> CRIMSON_KATANA = katana("crimson_katana", Theme.CRIMSON, 8, -2.0F);
    /** Raiou: storm blade. */
    public static final DeferredItem<KatanaItem> STORM_KATANA = katana("storm_katana", Theme.STORM, 7, -1.8F);
    /** Eclipse: void blade. */
    public static final DeferredItem<KatanaItem> VOID_KATANA = katana("void_katana", Theme.VOID, 9, -2.3F);
    /** Hollow Purple: blue pulls, red pushes, together they erase. */
    public static final DeferredItem<KatanaItem> PURPLE_KATANA = katana("purple_katana", Theme.PURPLE, 9, -2.1F);
    /** I am Atomic. */
    public static final DeferredItem<KatanaItem> ATOMIC_KATANA = katana("atomic_katana", Theme.ATOMIC, 10, -2.4F);
    public static final DeferredItem<KatanaItem> FROST_KATANA = katana("frost_katana", Theme.FROST, 9, -2.2F);
    public static final DeferredItem<KatanaItem> INFERNO_KATANA = katana("inferno_katana", Theme.INFERNO, 10, -2.3F);
    public static final DeferredItem<KatanaItem> SILENT_KATANA = katana("silent_katana", Theme.SILENT, 9, -2.0F);
    public static final DeferredItem<KatanaItem> GRAVITY_KATANA = katana("gravity_katana", Theme.GRAVITY, 9, -2.2F);
    public static final DeferredItem<KatanaItem> TERRA_KATANA = katana("terra_katana", Theme.TERRA, 11, -2.6F);
    public static final DeferredItem<KatanaItem> DOMINION_KATANA = katana("dominion_katana", Theme.DOMINION, 9, -2.2F);
    public static final DeferredItem<KatanaItem> WIND_KATANA = katana("wind_katana", Theme.WIND, 8, -1.9F);
    public static final DeferredItem<KatanaItem> TIDE_KATANA = katana("tide_katana", Theme.TIDE, 8, -2.1F);
    public static final DeferredItem<KatanaItem> TITAN_KATANA = katana("titan_katana", Theme.TITAN, 11, -2.7F);
    public static final DeferredItem<KatanaItem> SHADOW_KATANA = katana("shadow_katana", Theme.SHADOW, 9, -1.9F);
    public static final DeferredItem<KatanaItem> NATURE_KATANA = katana("nature_katana", Theme.NATURE, 8, -2.1F);
    public static final DeferredItem<KatanaItem> DRAGON_KATANA = katana("dragon_katana", Theme.DRAGON, 12, -2.4F);
    public static final DeferredItem<KatanaItem> CRYSTAL_KATANA = katana("crystal_katana", Theme.CRYSTAL, 8, -2.0F);
    public static final DeferredItem<KatanaItem> VENOM_KATANA = katana("venom_katana", Theme.VENOM, 9, -1.9F);
    public static final DeferredItem<KatanaItem> LUNAR_KATANA = katana("lunar_katana", Theme.LUNAR, 11, -2.2F);
    /** petals, the temple bell, the phoenix and the lord of time (1.6.0) */
    public static final DeferredItem<KatanaItem> SAKURA_KATANA = katana("sakura_katana", Theme.SAKURA, 9, -1.9F);
    public static final DeferredItem<KatanaItem> BELL_KATANA = katana("bell_katana", Theme.BELL, 10, -2.4F);
    public static final DeferredItem<KatanaItem> PHOENIX_KATANA = katana("phoenix_katana", Theme.PHOENIX, 12, -2.1F);
    public static final DeferredItem<KatanaItem> CHRONO_KATANA = katana("chrono_katana", Theme.CHRONO, 11, -2.0F);
    /** ink, the red thread of fate and the constellation (1.7.0) */
    public static final DeferredItem<KatanaItem> SUMI_KATANA = katana("sumi_katana", Theme.SUMI, 9, -2.0F);
    public static final DeferredItem<KatanaItem> ITO_KATANA = katana("ito_katana", Theme.ITO, 9, -1.9F);
    public static final DeferredItem<KatanaItem> HOSHI_KATANA = katana("hoshi_katana", Theme.HOSHI, 12, -2.1F);
    /** the wanderer's katana: easy to make, sharpened step by step, carries the technique you choose */
    public static final DeferredItem<KatanaItem> HAGANE_KATANA = ITEMS.register("hagane_katana", () -> new com.katanaslendarias.item.WandererKatanaItem(new Item.Properties()
        .attributes(com.katanaslendarias.item.WandererKatanaItem.attributes(0)).rarity(Rarity.UNCOMMON)));
    /** the blades of the bosses: only they drop them */
    public static final DeferredItem<KatanaItem> AKATSUKI_KATANA = katana("akatsuki_katana", Theme.AKATSUKI, 13, -2.1F);
    public static final DeferredItem<KatanaItem> YUKI_KATANA = katana("yuki_katana", Theme.YUKI, 12, -2.0F);
    public static final DeferredItem<KatanaItem> TENMA_KATANA = katana("tenma_katana", Theme.TENMA, 14, -2.1F);
    /** whetstones for the Wanderer's Katana: iron for levels 1-5, diamond for 6-10, netherite for 11-15 */
    public static final DeferredItem<Item> WHETSTONE = ITEMS.registerSimpleItem("whetstone", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> DIAMOND_WHETSTONE = ITEMS.registerSimpleItem("diamond_whetstone", new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> NETHERITE_WHETSTONE = ITEMS.registerSimpleItem("netherite_whetstone", new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.RARE));
    /** the ores of 2.1.0: satetsu (iron sand) becomes tamahagane, the steel of katanas; hihiirokane is the scarlet metal of legends */
    public static final DeferredItem<Item> RAW_SATETSU = ITEMS.registerSimpleItem("raw_satetsu", new Item.Properties());
    public static final DeferredItem<Item> TAMAHAGANE_INGOT = ITEMS.registerSimpleItem("tamahagane_ingot", new Item.Properties());
    public static final DeferredItem<Item> RAW_HIHIIROKANE = ITEMS.registerSimpleItem("raw_hihiirokane", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> HIHIIROKANE_INGOT = ITEMS.registerSimpleItem("hihiirokane_ingot", new Item.Properties().fireResistant().rarity(Rarity.RARE));
    /** what a fallen lord leaves behind: it calls him back, stronger */
    public static final DeferredItem<com.katanaslendarias.item.BossSealItem> BOSS_SEAL = ITEMS.register("boss_seal",
        () -> new com.katanaslendarias.item.BossSealItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));
    /** a technique the Wanderer's Katana can learn */
    public static final DeferredItem<com.katanaslendarias.item.TechniqueScrollItem> TECHNIQUE_SCROLL = ITEMS.register("technique_scroll",
        () -> new com.katanaslendarias.item.TechniqueScrollItem(new Item.Properties().stacksTo(1)));

    /** what the Demon King leaves behind: it calls him back */
    public static final DeferredItem<com.katanaslendarias.item.DemonHeartItem> DEMON_HEART = ITEMS.register("demon_heart",
        () -> new com.katanaslendarias.item.DemonHeartItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    /** crafting component of the strongest katanas */
    public static final DeferredItem<Item> LEGENDARY_CORE = ITEMS.registerSimpleItem("legendary_core", new Item.Properties().stacksTo(16).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC));

    /** breaks on the ground and calls Kagemaru, the fallen shogun */
    public static final DeferredItem<com.katanaslendarias.item.ShogunSealItem> SHOGUN_SEAL = ITEMS.register("shogun_seal",
        () -> new com.katanaslendarias.item.ShogunSealItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SHOGUN_BOSS_EGG = ITEMS.register("shogun_boss_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.SHOGUN_BOSS, 0x1c0a10, 0xc0182e, new Item.Properties()));

    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> YUKIHIME_EGG = ITEMS.register("yukihime_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.YUKIHIME, 0xe8f4ff, 0x6aa8e0, new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SHUTEN_EGG = ITEMS.register("shuten_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.SHUTEN, 0x1a0628, 0xffc848, new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> AKAONI_EGG = ITEMS.register("akaoni_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.AKAONI, 0xa82818, 0x2a1008, new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> KUZUNOHA_EGG = ITEMS.register("kuzunoha_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.KUZUNOHA, 0xf0e8e0, 0x9a3ad0, new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> ASHIGARU_EGG = ITEMS.register("ashigaru_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.ASHIGARU, 0x4a3a2a, 0x9a9aa0, new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SHINOBI_EGG = ITEMS.register("shinobi_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.SHINOBI, 0x15151c, 0x5a2a8a, new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> YUMI_EGG = ITEMS.register("yumi_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.YUMI, 0xd8dce4, 0x7a1820, new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> HANZO_EGG = ITEMS.register("hanzo_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.HANZO, 0x14081e, 0x8a3ad0, new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> RYUO_EGG = ITEMS.register("ryuo_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.RYUO, 0x0a3a5a, 0x38d0c8, new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SUZAKU_EGG = ITEMS.register("suzaku_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.SUZAKU, 0x8a2a06, 0xffc848, new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> AOONI_EGG = ITEMS.register("aooni_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.AOONI, 0x2a4a8a, 0xd8e8ff, new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> KARASU_EGG = ITEMS.register("karasu_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.KARASU, 0x14141a, 0x3ab870, new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> KASHA_EGG = ITEMS.register("kasha_spawn_egg",
        () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(KLEntities.KASHA, 0x5a1a0a, 0xff7a20, new Item.Properties()));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> SEALED_ALTAR = ITEMS.registerSimpleBlockItem("sealed_altar", com.katanaslendarias.world.SealedAltarBlock.ALTAR);

    /** Model holder for the colossal golden swords of the Golden Gate (not obtainable). */
    public static final DeferredItem<Item> COLOSSAL_BLADE = ITEMS.registerSimpleItem("colossal_blade", new Item.Properties().stacksTo(1));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.katanaslendarias"))
        .icon(() -> new ItemStack(AURUM_KATANA.get()))
        .displayItems((params, out) -> {
            // the katanas, from one star to four, the Wanderer's first
            out.accept(HAGANE_KATANA.get());
            for (int stars = 1; stars <= 4; stars++) {
                for (Theme t : Theme.values()) {
                    if (t.tier() == stars && t != Theme.HAGANE) {
                        out.accept(t.item());
                    }
                }
            }
            out.accept(KLBlocks.STONE_SHARPENER_ITEM.get());
            out.accept(KLBlocks.IRON_SHARPENER_ITEM.get());
            out.accept(KLBlocks.TAMAHAGANE_SHARPENER_ITEM.get());
            out.accept(KLBlocks.DIAMOND_SHARPENER_ITEM.get());
            out.accept(KLBlocks.HIHIIROKANE_SHARPENER_ITEM.get());
            out.accept(KLBlocks.SATETSU_ORE_ITEM.get());
            out.accept(KLBlocks.DEEPSLATE_SATETSU_ORE_ITEM.get());
            out.accept(RAW_SATETSU.get());
            out.accept(TAMAHAGANE_INGOT.get());
            out.accept(KLBlocks.TAMAHAGANE_BLOCK_ITEM.get());
            out.accept(KLBlocks.HIHIIROKANE_ORE_ITEM.get());
            out.accept(RAW_HIHIIROKANE.get());
            out.accept(HIHIIROKANE_INGOT.get());
            out.accept(KLBlocks.HIHIIROKANE_BLOCK_ITEM.get());
            out.accept(WHETSTONE.get());
            out.accept(DIAMOND_WHETSTONE.get());
            out.accept(NETHERITE_WHETSTONE.get());
            for (com.katanaslendarias.item.Technique t : com.katanaslendarias.item.Technique.values()) {
                out.accept(com.katanaslendarias.item.TechniqueScrollItem.of(TECHNIQUE_SCROLL.get(), t));
            }
            out.accept(LEGENDARY_CORE.get());
            out.accept(SHOGUN_SEAL.get());
            for (com.katanaslendarias.entity.BossKind k : com.katanaslendarias.entity.BossKind.values()) {
                if (k.boss && k != com.katanaslendarias.entity.BossKind.SHUTEN) {
                    out.accept(com.katanaslendarias.item.BossSealItem.of(BOSS_SEAL.get(), k));
                }
            }
            out.accept(DEMON_HEART.get());
            out.accept(SHOGUN_BOSS_EGG.get());
            out.accept(YUKIHIME_EGG.get());
            out.accept(SHUTEN_EGG.get());
            out.accept(AKAONI_EGG.get());
            out.accept(KUZUNOHA_EGG.get());
            out.accept(ASHIGARU_EGG.get());
            out.accept(SHINOBI_EGG.get());
            out.accept(YUMI_EGG.get());
            out.accept(HANZO_EGG.get());
            out.accept(RYUO_EGG.get());
            out.accept(SUZAKU_EGG.get());
            out.accept(AOONI_EGG.get());
            out.accept(KARASU_EGG.get());
            out.accept(KASHA_EGG.get());
        })
        .build());

    private static DeferredItem<KatanaItem> katana(String name, Theme theme, int damage, float speed) {
        return ITEMS.register(name, () -> new KatanaItem(theme, new Item.Properties()
            // more stars, more bite: +9, +14 and +20
            .attributes(SwordItem.createAttributes(KatanaItem.LEGENDARY, damage + (theme.tier() == 4 ? 28 : theme.tier() == 3 ? 20 : theme.tier() == 2 ? 14 : 9), speed))
            .rarity(Rarity.EPIC)
            .fireResistant()));
    }

    private KLItems() {
    }
}
