package com.katanaslendarias.registry;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.world.SharpenerBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The blocks of 2.1.0: the five sharpeners of the Wanderer's Katana and the two ores of the mod (satetsu, the iron sand that
 * becomes tamahagane, and the rare scarlet hihiirokane, deep under the ground), with their storage blocks.
 */
public final class KLBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KatanasLendarias.MODID);

    public static final DeferredBlock<SharpenerBlock> STONE_SHARPENER = sharpener("stone_sharpener", 1, 2.0F, SoundType.STONE, MapColor.STONE);
    public static final DeferredBlock<SharpenerBlock> IRON_SHARPENER = sharpener("iron_sharpener", 2, 3.5F, SoundType.METAL, MapColor.METAL);
    public static final DeferredBlock<SharpenerBlock> TAMAHAGANE_SHARPENER = sharpener("tamahagane_sharpener", 3, 4.0F, SoundType.METAL, MapColor.COLOR_GRAY);
    public static final DeferredBlock<SharpenerBlock> DIAMOND_SHARPENER = sharpener("diamond_sharpener", 4, 4.5F, SoundType.METAL, MapColor.DIAMOND);
    public static final DeferredBlock<SharpenerBlock> HIHIIROKANE_SHARPENER = sharpener("hihiirokane_sharpener", 5, 5.0F, SoundType.NETHERITE_BLOCK, MapColor.COLOR_RED);

    public static final DeferredBlock<DropExperienceBlock> SATETSU_ORE = BLOCKS.register("satetsu_ore", () -> new DropExperienceBlock(UniformInt.of(0, 2),
        BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(3.0F, 3.0F)));
    public static final DeferredBlock<DropExperienceBlock> DEEPSLATE_SATETSU_ORE = BLOCKS.register("deepslate_satetsu_ore", () -> new DropExperienceBlock(UniformInt.of(0, 2),
        BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(4.5F, 3.0F)
            .sound(SoundType.DEEPSLATE)));
    public static final DeferredBlock<DropExperienceBlock> HIHIIROKANE_ORE = BLOCKS.register("hihiirokane_ore", () -> new DropExperienceBlock(UniformInt.of(3, 7),
        BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(5.5F, 6.0F)
            .sound(SoundType.DEEPSLATE).lightLevel(s -> 5)));
    public static final DeferredBlock<Block> TAMAHAGANE_BLOCK = BLOCKS.register("tamahagane_block", () -> new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_GRAY).requiresCorrectToolForDrops().strength(5.0F, 6.0F).sound(SoundType.METAL)));
    public static final DeferredBlock<Block> HIHIIROKANE_BLOCK = BLOCKS.register("hihiirokane_block", () -> new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_RED).requiresCorrectToolForDrops().strength(6.0F, 9.0F).sound(SoundType.NETHERITE_BLOCK).lightLevel(s -> 7)));

    public static final DeferredItem<BlockItem> STONE_SHARPENER_ITEM = KLItems.ITEMS.registerSimpleBlockItem(STONE_SHARPENER);
    public static final DeferredItem<BlockItem> IRON_SHARPENER_ITEM = KLItems.ITEMS.registerSimpleBlockItem(IRON_SHARPENER);
    public static final DeferredItem<BlockItem> TAMAHAGANE_SHARPENER_ITEM = KLItems.ITEMS.registerSimpleBlockItem(TAMAHAGANE_SHARPENER);
    public static final DeferredItem<BlockItem> DIAMOND_SHARPENER_ITEM = KLItems.ITEMS.registerSimpleBlockItem(DIAMOND_SHARPENER);
    public static final DeferredItem<BlockItem> HIHIIROKANE_SHARPENER_ITEM = KLItems.ITEMS.registerSimpleBlockItem(HIHIIROKANE_SHARPENER);
    public static final DeferredItem<BlockItem> SATETSU_ORE_ITEM = KLItems.ITEMS.registerSimpleBlockItem(SATETSU_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_SATETSU_ORE_ITEM = KLItems.ITEMS.registerSimpleBlockItem(DEEPSLATE_SATETSU_ORE);
    public static final DeferredItem<BlockItem> HIHIIROKANE_ORE_ITEM = KLItems.ITEMS.registerSimpleBlockItem(HIHIIROKANE_ORE);
    public static final DeferredItem<BlockItem> TAMAHAGANE_BLOCK_ITEM = KLItems.ITEMS.registerSimpleBlockItem(TAMAHAGANE_BLOCK);
    public static final DeferredItem<BlockItem> HIHIIROKANE_BLOCK_ITEM = KLItems.ITEMS.registerSimpleBlockItem(HIHIIROKANE_BLOCK);

    private static DeferredBlock<SharpenerBlock> sharpener(String name, int tier, float strength, SoundType sound, MapColor color) {
        return BLOCKS.register(name, () -> new SharpenerBlock(tier, BlockBehaviour.Properties.of().mapColor(color).strength(strength, 6.0F).sound(sound)
            .noOcclusion().requiresCorrectToolForDrops()));
    }

    private KLBlocks() {
    }
}
