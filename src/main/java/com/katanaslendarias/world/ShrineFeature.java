package com.katanaslendarias.world;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.registry.KLItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The sealed shrine: a stone platform on the hill, a red torii, two stone lanterns, a broken pagoda roof over an altar, and in the altar
 * a chest with Kagemaru's seal. Rare: it is placed by a biome modifier in forests, plains, cherry groves and taigas.
 */
public class ShrineFeature extends Feature<NoneFeatureConfiguration> {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, KatanasLendarias.MODID);
    public static final DeferredHolder<Feature<?>, ShrineFeature> SHRINE = FEATURES.register("sealed_shrine", () -> new ShrineFeature());
    public static final DeferredHolder<Feature<?>, SurfacePaintFeature> SURFACE_PAINT = FEATURES.register("surface_paint", SurfacePaintFeature::new);

    public ShrineFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource rnd = ctx.random();
        BlockPos o = ctx.origin();
        // the ground must be fairly flat and dry, or the shrine would float or drown
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int dx = -5; dx <= 5; dx += 5) {
            for (int dz = -7; dz <= 5; dz += 6) {
                int y = ground(level, o.offset(dx, 0, dz));
                if (y == Integer.MIN_VALUE) {
                    return false;
                }
                lo = Math.min(lo, y);
                hi = Math.max(hi, y);
            }
        }
        if (hi - lo > 4) {
            return false;
        }
        BlockPos base = new BlockPos(o.getX(), lo, o.getZ());
        if (!level.getFluidState(base).isEmpty() || !level.getFluidState(base.above()).isEmpty()) {
            return false;
        }
        Direction face = Direction.Plane.HORIZONTAL.getRandomDirection(rnd);
        int y0 = base.getY();
        // platform, with a foundation that reaches the ground, and the air above it cleared
        for (int a = -5; a <= 5; a++) {
            for (int b = -6; b <= 5; b++) {
                BlockPos p = at(base, face, a, 0, b);
                boolean edge = Math.abs(a) == 5 || b == -6 || b == 5;
                set(level, p, edge ? Blocks.POLISHED_ANDESITE.defaultBlockState() : rnd.nextFloat() < 0.18F ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                    : rnd.nextFloat() < 0.12F ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                for (int d = 1; d < 8; d++) {
                    BlockPos q = p.below(d);
                    if (!level.getBlockState(q).canBeReplaced() && level.getFluidState(q).isEmpty()) {
                        break;
                    }
                    set(level, q, Blocks.COBBLESTONE.defaultBlockState());
                }
                for (int h = 1; h <= 8; h++) {
                    set(level, p.above(h), Blocks.AIR.defaultBlockState());
                }
            }
        }
        // the torii at the front
        for (int h = 1; h <= 4; h++) {
            set(level, at(base, face, -3, h, -6), Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState());
            set(level, at(base, face, 3, h, -6), Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState());
        }
        for (int a = -4; a <= 4; a++) {
            set(level, at(base, face, a, 5, -6), Blocks.RED_CONCRETE.defaultBlockState());
            if (Math.abs(a) <= 3) {
                set(level, at(base, face, a, 4, -6), Math.abs(a) == 3 ? Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState() : a == 0 ? Blocks.DARK_OAK_PLANKS.defaultBlockState()
                    : Blocks.AIR.defaultBlockState());
            }
        }
        for (int a : new int[] {-5, 5}) {
            set(level, at(base, face, a, 5, -6), Blocks.BLACKSTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }
        set(level, at(base, face, -4, 6, -6), Blocks.BLACKSTONE_SLAB.defaultBlockState());
        set(level, at(base, face, 4, 6, -6), Blocks.BLACKSTONE_SLAB.defaultBlockState());
        for (int a = -3; a <= 3; a++) {
            set(level, at(base, face, a, 6, -6), Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        }
        // stone lanterns along the path
        for (int a : new int[] {-3, 3}) {
            for (int b : new int[] {-3, 0}) {
                set(level, at(base, face, a, 1, b), Blocks.STONE_BRICK_WALL.defaultBlockState());
                set(level, at(base, face, a, 2, b), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                set(level, at(base, face, a, 3, b), Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
            }
        }
        // the hall: four pillars, a two-tier roof, half of it fallen
        for (int a : new int[] {-3, 3}) {
            for (int b : new int[] {2, 5}) {
                for (int h = 1; h <= 3; h++) {
                    set(level, at(base, face, a, h, b), Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState());
                }
            }
        }
        boolean broken = rnd.nextBoolean();
        for (int a = -4; a <= 4; a++) {
            for (int b = 1; b <= 6; b++) {
                if (broken && a > 1 && rnd.nextFloat() < 0.6F) {
                    continue;
                }
                set(level, at(base, face, a, 4, b), Blocks.DEEPSLATE_TILES.defaultBlockState());
                if (Math.abs(a) <= 2 && b >= 2 && b <= 5) {
                    set(level, at(base, face, a, 5, b), Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
                }
            }
        }
        for (int b = 1; b <= 6; b++) {
            set(level, at(base, face, -5, 4, b), Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            if (!broken) {
                set(level, at(base, face, 5, 4, b), Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            }
        }
        if (broken) {
            for (int i = 0; i < 6; i++) {
                set(level, at(base, face, 3 + rnd.nextInt(3), 1, 1 + rnd.nextInt(5)), rnd.nextBoolean() ? Blocks.DEEPSLATE_TILES.defaultBlockState() : Blocks.COBWEB.defaultBlockState());
            }
        }
        // the altar and its chest
        set(level, at(base, face, -1, 1, 4), stairs(face, false));
        set(level, at(base, face, 1, 1, 4), stairs(face, true));
        set(level, at(base, face, 0, 1, 5), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        set(level, at(base, face, 0, 2, 5), Blocks.RED_CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 3));
        BlockPos chest = at(base, face, 0, 1, 4);
        level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, face.getOpposite()), 2);
        if (level.getBlockEntity(chest) instanceof ChestBlockEntity c) {
            c.setItem(13, new ItemStack(KLItems.SHOGUN_SEAL.get()));
            c.setItem(rnd.nextInt(9), new ItemStack(Items.GOLD_INGOT, 3 + rnd.nextInt(6)));
            c.setItem(18 + rnd.nextInt(9), new ItemStack(Items.DIAMOND, 1 + rnd.nextInt(3)));
            c.setItem(9 + rnd.nextInt(4), new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, rnd.nextFloat() < 0.35F ? 1 : 0));
            c.setItem(14 + rnd.nextInt(4), new ItemStack(Items.GOLDEN_APPLE, 2 + rnd.nextInt(3)));
            c.setItem(8, new ItemStack(Items.ECHO_SHARD, 1 + rnd.nextInt(2)));
        }
        // weeds and fallen petals take the edges
        for (int i = 0; i < 14; i++) {
            BlockPos p = at(base, face, -5 + rnd.nextInt(11), 1, -6 + rnd.nextInt(12));
            if (level.getBlockState(p).isAir()) {
                set(level, p, rnd.nextBoolean() ? Blocks.SHORT_GRASS.defaultBlockState() : Blocks.PINK_PETALS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.PinkPetalsBlock.AMOUNT, 1 + rnd.nextInt(4)));
            }
        }
        return y0 > level.getMinBuildHeight();
    }

    /** the first solid, dry block under the spot (leaves and plants do not count): works while the world is made and in a world already made */
    private static int ground(WorldGenLevel level, BlockPos p) {
        for (int y = p.getY() + 10; y > p.getY() - 16; y--) {
            BlockPos q = new BlockPos(p.getX(), y, p.getZ());
            BlockState s = level.getBlockState(q);
            if (!level.getFluidState(q).isEmpty()) {
                return Integer.MIN_VALUE;
            }
            if (s.isSolid() && !s.is(net.minecraft.tags.BlockTags.LEAVES) && !s.is(net.minecraft.tags.BlockTags.LOGS)) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static BlockState stairs(Direction face, boolean right) {
        return Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, right ? face.getCounterClockWise() : face.getClockWise());
    }

    /** a = across, h = up, b = along the axis the shrine faces (negative b is the entrance) */
    private static BlockPos at(BlockPos base, Direction face, int a, int h, int b) {
        Direction right = face.getClockWise();
        return base.offset(right.getStepX() * a - face.getStepX() * b, h, right.getStepZ() * a - face.getStepZ() * b);
    }

    private static void set(WorldGenLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 2);
    }
}
