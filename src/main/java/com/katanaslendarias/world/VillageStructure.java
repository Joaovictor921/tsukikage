package com.katanaslendarias.world;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.SmithEntity;
import com.katanaslendarias.registry.KLBlocks;
import com.katanaslendarias.registry.KLEntities;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * A Japanese village in the lands of the temples: a square with a cherry tree and stone lanterns, dirt roads, houses (minka) of
 * dark wood and white panels under tiled roofs, a small shrine with a torii, and the forge of the smith, who trades and sharpens.
 * Every building stands on its own level ground; villagers living here wear kimono.
 */
public class VillageStructure extends Structure {
    public static final MapCodec<VillageStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i)).apply(i, VillageStructure::new));
    public static final DeferredHolder<StructureType<?>, StructureType<VillageStructure>> TYPE = TempleStructure.TYPES.register("village", () -> () -> CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = TempleStructure.PIECES.register("village",
        () -> (StructurePieceType.ContextlessType) Piece::new);
    static final int R = 38;

    /** loads the class, so its type is registered */
    public static void init() {
    }

    public VillageStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int cx = cp.getMiddleBlockX(), cz = cp.getMiddleBlockZ();
        int[] c = KLLands.centerAt(ctx.seed(), cx, cz);
        if ((long) (c[0] - cx) * (c[0] - cx) + (long) (c[1] - cz) * (c[1] - cz) < 320L * 320L) {
            // never in the way of the great temple
            return Optional.empty();
        }
        int[] hs = new int[9];
        int k = 0, wet = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int x = cx + dx * 22, z = cz + dz * 22;
                int top = ctx.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
                wet += top - ctx.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState()) > 1 ? 1 : 0;
                hs[k++] = top;
            }
        }
        java.util.Arrays.sort(hs);
        if (wet > 1 || hs[8] - hs[0] > 14) {
            return Optional.empty();
        }
        BlockPos base = new BlockPos(cx, hs[4], cz);
        Direction face = Direction.Plane.HORIZONTAL.getRandomDirection(ctx.random());
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(base, b -> b.addPiece(new Piece(base, face, seed))));
    }

    public static class Piece extends StructurePiece {
        final BlockPos base;
        final Direction face;
        final long seed;

        Piece(BlockPos base, Direction face, long seed) {
            super(PIECE.get(), 0, BoundingBox.fromCorners(base.offset(-R - 4, -24, -R - 4), base.offset(R + 4, 32, R + 4)));
            this.base = base;
            this.face = face;
            this.seed = seed;
        }

        public Piece(CompoundTag tag) {
            super(PIECE.get(), tag);
            this.base = BlockPos.of(tag.getLong("Base"));
            this.face = Direction.from2DDataValue(tag.getInt("Face"));
            this.seed = tag.getLong("Seed");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            tag.putLong("Base", this.base.asLong());
            tag.putInt("Face", this.face.get2DDataValue());
            tag.putLong("Seed", this.seed);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource random, BoundingBox chunk, ChunkPos cp, BlockPos pivot) {
            new Builder(level, chunk, gen, level.getLevel().getChunkSource().randomState(), this.base, this.face, RandomSource.create(this.seed)).build();
        }
    }

    static final class Builder {
        final WorldGenLevel level;
        final BoundingBox chunk;
        final ChunkGenerator gen;
        final RandomState rs;
        final BlockPos base;
        final Direction face;
        final RandomSource rnd;

        Builder(WorldGenLevel level, BoundingBox chunk, ChunkGenerator gen, RandomState rs, BlockPos base, Direction face, RandomSource rnd) {
            this.level = level;
            this.chunk = chunk;
            this.gen = gen;
            this.rs = rs;
            this.base = base;
            this.face = face;
            this.rnd = rnd;
        }

        /** the world position of village point (a, b) at absolute height y */
        BlockPos pos(int a, int y, int b) {
            BlockPos p = TempleStructure.at(this.base, this.face, a, 0, b);
            return new BlockPos(p.getX(), y, p.getZ());
        }

        /** the surface (the top solid block) of the land as the generator made it, the same in every chunk */
        int ground(int a, int b) {
            BlockPos p = pos(a, 0, b);
            return this.gen.getBaseHeight(p.getX(), p.getZ(), Heightmap.Types.WORLD_SURFACE_WG, this.level, this.rs) - 1;
        }

        void set(BlockPos p, BlockState s) {
            if (this.chunk.isInside(p)) {
                this.level.setBlock(p, s, 2);
            }
        }

        /** a world direction for the village direction (da, db) */
        Direction dir(int da, int db) {
            Direction right = this.face.getClockWise();
            return da > 0 ? right : da < 0 ? right.getOpposite() : db > 0 ? this.face.getOpposite() : this.face;
        }

        void build() {
            square();
            roads();
            // the buildings around the square, each one facing it
            house(-16, -14, 1, 0);
            house(16, -14, -1, 0);
            house(-16, 14, 1, 0);
            house(16, 14, -1, 0);
            house(-27, 0, 1, 0);
            forge(27, 0, -1, 0);
            shrine(0, -27, 0, 1);
            house(0, 27, 0, -1);
            villagers();
        }

        // ------------------------------------------------------------------ ground

        void pad(BlockPos p, BlockState top, int clear) {
            if (!this.chunk.isInside(p)) {
                return;
            }
            this.level.setBlock(p, top, 2);
            for (int d = 1; d <= 16; d++) {
                BlockPos q = p.below(d);
                BlockState s = this.level.getBlockState(q);
                if (!s.canBeReplaced() && this.level.getFluidState(q).isEmpty() && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS)) {
                    break;
                }
                this.level.setBlock(q, (d == 1 ? Blocks.DIRT : Blocks.COBBLESTONE).defaultBlockState(), 2);
            }
            for (int h = 1; h <= clear; h++) {
                BlockPos q = p.above(h);
                if (!this.level.getBlockState(q).isAir()) {
                    this.level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }

        void square() {
            int y = this.base.getY() - 1;
            for (int a = -6; a <= 6; a++) {
                for (int b = -6; b <= 6; b++) {
                    BlockState s = (Math.abs(a) == 6 || Math.abs(b) == 6) ? Blocks.STONE_BRICKS.defaultBlockState()
                        : this.rnd.nextFloat() < 0.3F ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
                    pad(pos(a, y, b), s, 10);
                }
            }
            // the cherry tree in the middle
            for (int h = 1; h <= 5; h++) {
                set(pos(0, y + h, 0), Blocks.CHERRY_LOG.defaultBlockState());
            }
            BlockState leaves = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            for (int a = -3; a <= 3; a++) {
                for (int b = -3; b <= 3; b++) {
                    for (int h = 4; h <= 8; h++) {
                        double d = a * a + b * b + (h - 6) * (h - 6) * 1.6;
                        if (d <= 11 && !(a == 0 && b == 0 && h <= 5)) {
                            set(pos(a, y + h, b), leaves);
                        }
                    }
                }
            }
            set(pos(0, y, 0), Blocks.GRASS_BLOCK.defaultBlockState());
            for (int sa : new int[] {-5, 5}) {
                for (int sb : new int[] {-5, 5}) {
                    lantern(pos(sa, y + 1, sb));
                }
            }
        }

        void lantern(BlockPos p) {
            set(p, Blocks.STONE_BRICK_WALL.defaultBlockState());
            set(p.above(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            set(p.above(2), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        }

        /** dirt roads from the square to the buildings, following the land */
        void roads() {
            for (int d = 7; d <= 24; d++) {
                for (int w = -1; w <= 1; w++) {
                    road(d, w);
                    road(-d, w);
                    road(w, d);
                    road(w, -d);
                }
            }
            // the lanes to the four houses on the corners
            for (int d = -12; d <= 12; d++) {
                road(d, -14);
                road(d, 14);
            }
        }

        void road(int a, int b) {
            int y = ground(a, b);
            BlockPos p = pos(a, y, b);
            if (!this.chunk.isInside(p) || !this.level.getFluidState(p).isEmpty() || !this.level.getFluidState(p.above()).isEmpty()) {
                return;
            }
            BlockState s = this.level.getBlockState(p);
            if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.SAND) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.PODZOL) || s.is(Blocks.COARSE_DIRT)
                || s.is(Blocks.MYCELIUM) || s.is(Blocks.STONE) || s.is(Blocks.GRAVEL) || s.is(Blocks.RED_SAND)) {
                this.level.setBlock(p, Blocks.DIRT_PATH.defaultBlockState(), 2);
                for (int h = 1; h <= 3; h++) {
                    BlockState above = this.level.getBlockState(p.above(h));
                    if (!above.isAir() && (above.canBeReplaced() || above.is(BlockTags.LEAVES))) {
                        this.level.setBlock(p.above(h), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }

        // ------------------------------------------------------------------ buildings (u across, v from the front wall to the back)

        /** a building at (ca, cb) whose front faces the village direction (fa, fb) */
        record Frame(int ca, int cb, int fa, int fb, int depth, int y) {
        }

        BlockPos at(Frame f, int u, int h, int v) {
            // right of the front: (fb, -fa) turned from the facing (fa, fb)
            int ra = -f.fb, rb = f.fa;
            int off = f.depth / 2 - v;
            return pos(f.ca + ra * u + f.fa * off, f.y + h, f.cb + rb * u + f.fb * off);
        }

        Direction front(Frame f) {
            return dir(f.fa, f.fb);
        }

        Frame frame(int ca, int cb, int fa, int fb, int depth) {
            return new Frame(ca, cb, fa, fb, depth, ground(ca, cb));
        }

        void floor(Frame f, int hw, BlockState s, int clear) {
            for (int u = -hw - 1; u <= hw + 1; u++) {
                for (int v = -1; v <= f.depth; v++) {
                    boolean inner = Math.abs(u) <= hw && v >= 0 && v < f.depth;
                    pad(at(f, u, 0, v), inner ? s : Blocks.COBBLESTONE.defaultBlockState(), clear);
                }
            }
        }

        /** a tiled roof that narrows to a ridge */
        void roof(Frame f, int hw, int y0) {
            for (int k = 0; k <= hw + 1; k++) {
                int u0 = -hw - 1 + k, u1 = hw + 1 - k;
                if (u0 > u1) {
                    break;
                }
                for (int u = u0; u <= u1; u++) {
                    for (int v = -1; v <= f.depth; v++) {
                        boolean edge = u == u0 || u == u1;
                        set(at(f, u, y0 + k, v), edge ? Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState());
                    }
                }
            }
            for (int v = -1; v <= f.depth; v++) {
                set(at(f, 0, y0 + hw + 2, v), Blocks.DARK_OAK_SLAB.defaultBlockState());
            }
        }

        void walls(Frame f, int hw, int height, boolean openFront) {
            for (int u = -hw; u <= hw; u++) {
                for (int v = 0; v < f.depth; v++) {
                    boolean edge = Math.abs(u) == hw || v == 0 || v == f.depth - 1;
                    if (!edge) {
                        for (int h = 1; h <= height + 1; h++) {
                            set(at(f, u, h, v), Blocks.AIR.defaultBlockState());
                        }
                        continue;
                    }
                    boolean corner = Math.abs(u) == hw && (v == 0 || v == f.depth - 1);
                    for (int h = 1; h <= height; h++) {
                        BlockState s;
                        if (corner) {
                            s = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
                        } else if (openFront && v == 0) {
                            s = h == height ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState();
                        } else if (h == height) {
                            s = Blocks.DARK_OAK_PLANKS.defaultBlockState();
                        } else if (h == 2 && ((Math.abs(u) == hw && v % 3 == 1) || ((v == 0 || v == f.depth - 1) && Math.abs(u) == 2))) {
                            s = Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState();
                        } else {
                            s = (h == 1 ? Blocks.DARK_OAK_PLANKS : Blocks.WHITE_TERRACOTTA).defaultBlockState();
                        }
                        set(at(f, u, h, v), s);
                    }
                }
            }
        }

        void door(Frame f) {
            Direction d = front(f);
            set(at(f, 0, 1, 0), Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, d).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            set(at(f, 0, 2, 0), Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, d).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            set(at(f, 0, 0, -1), Blocks.SPRUCE_SLAB.defaultBlockState());
        }

        void bed(Frame f, int u, int v) {
            // the head toward the back wall
            Direction toBack = front(f).getOpposite();
            BlockPos foot = at(f, u, 1, v), head = at(f, u, 1, v + 1);
            set(foot, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, toBack).setValue(BedBlock.PART, BedPart.FOOT));
            set(head, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, toBack).setValue(BedBlock.PART, BedPart.HEAD));
        }

        void house(int ca, int cb, int fa, int fb) {
            Frame f = frame(ca, cb, fa, fb, 7);
            int hw = 4;
            floor(f, hw, Blocks.SPRUCE_PLANKS.defaultBlockState(), 10);
            walls(f, hw, 4, false);
            roof(f, hw, 5);
            door(f);
            bed(f, -2, 4);
            set(at(f, 2, 1, 5), Blocks.BARREL.defaultBlockState());
            set(at(f, 3, 1, 5), Blocks.CRAFTING_TABLE.defaultBlockState());
            set(at(f, 3, 1, 1), Blocks.POTTED_CHERRY_SAPLING.defaultBlockState());
            set(at(f, 0, 4, 3), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            // a job for whoever lives here
            Block[] jobs = {Blocks.COMPOSTER, Blocks.LECTERN, Blocks.CARTOGRAPHY_TABLE, Blocks.LOOM, Blocks.BREWING_STAND, Blocks.FLETCHING_TABLE};
            set(at(f, -3, 1, 1), jobs[this.rnd.nextInt(jobs.length)].defaultBlockState());
        }

        /** the forge: open in front, stone at the back, anvil, furnaces, grindstone, the two first sharpeners, and the smith */
        void forge(int ca, int cb, int fa, int fb) {
            Frame f = frame(ca, cb, fa, fb, 9);
            int hw = 4;
            floor(f, hw, Blocks.STONE_BRICKS.defaultBlockState(), 10);
            walls(f, hw, 4, true);
            for (int u = -hw; u <= hw; u++) {
                for (int h = 1; h <= 3; h++) {
                    set(at(f, u, h, f.depth - 1), (Math.abs(u) == hw ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.STONE_BRICKS).defaultBlockState());
                }
            }
            roof(f, hw, 5);
            Direction toFront = front(f);
            set(at(f, -3, 1, 7), Blocks.BLAST_FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, toFront));
            set(at(f, -2, 1, 7), Blocks.FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, toFront));
            set(at(f, -1, 1, 7), Blocks.MAGMA_BLOCK.defaultBlockState());
            set(at(f, -1, 2, 7), Blocks.IRON_BARS.defaultBlockState());
            set(at(f, 1, 1, 4), Blocks.ANVIL.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, toFront.getClockWise()));
            set(at(f, 3, 1, 7), Blocks.GRINDSTONE.defaultBlockState());
            set(at(f, 3, 1, 5), KLBlocks.STONE_SHARPENER.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, toFront));
            set(at(f, 3, 1, 3), KLBlocks.IRON_SHARPENER.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, toFront));
            set(at(f, 2, 1, 7), Blocks.BARREL.defaultBlockState());
            set(at(f, 0, 1, 7), Blocks.SMITHING_TABLE.defaultBlockState());
            set(at(f, 0, 4, 4), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            BlockPos s = at(f, 0, 1, 3);
            if (this.chunk.isInside(s)) {
                SmithEntity smith = KLEntities.SMITH.get().create(this.level.getLevel());
                if (smith != null) {
                    smith.moveTo(s.getX() + 0.5, s.getY(), s.getZ() + 0.5, toFront.toYRot(), 0);
                    smith.setPersistenceRequired();
                    this.level.addFreshEntityWithPassengers(smith);
                }
            }
        }

        /** a small shrine: a torii in front, a little hall with a bell and lanterns */
        void shrine(int ca, int cb, int fa, int fb) {
            Frame f = frame(ca, cb, fa, fb, 6);
            int hw = 3;
            floor(f, hw, Blocks.POLISHED_ANDESITE.defaultBlockState(), 10);
            for (int u = -hw - 1; u <= hw + 1; u++) {
                for (int v = -5; v <= -2; v++) {
                    pad(at(f, u, 0, v), Math.abs(u) <= 1 ? Blocks.GRAVEL.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState(), 8);
                }
            }
            walls(f, hw, 4, true);
            roof(f, hw, 5);
            // the torii
            for (int h = 1; h <= 5; h++) {
                set(at(f, -2, h, -4), Blocks.STRIPPED_CRIMSON_STEM.defaultBlockState());
                set(at(f, 2, h, -4), Blocks.STRIPPED_CRIMSON_STEM.defaultBlockState());
            }
            for (int u = -3; u <= 3; u++) {
                set(at(f, u, 6, -4), Blocks.RED_CONCRETE.defaultBlockState());
                set(at(f, u, 7, -4), Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
                if (Math.abs(u) <= 2) {
                    set(at(f, u, 4, -4), Blocks.CRIMSON_PLANKS.defaultBlockState());
                }
            }
            set(at(f, 0, 1, 4), Blocks.BELL.defaultBlockState());
            set(at(f, -2, 1, 4), Blocks.CANDLE.defaultBlockState());
            set(at(f, 2, 1, 4), Blocks.CANDLE.defaultBlockState());
            set(at(f, 0, 4, 2), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            lantern(at(f, -3, 0, -2).above(0));
            lantern(at(f, 3, 0, -2).above(0));
        }

        void villagers() {
            int y = this.base.getY();
            for (int i = 0; i < 6; i++) {
                int a = -4 + this.rnd.nextInt(9), b = -4 + this.rnd.nextInt(9);
                BlockPos p = pos(a, y, b);
                if (!this.chunk.isInside(p) || (a == 0 && b == 0)) {
                    continue;
                }
                Villager v = EntityType.VILLAGER.create(this.level.getLevel());
                if (v == null) {
                    continue;
                }
                v.moveTo(p.getX() + 0.5, p.getY() + 0.1, p.getZ() + 0.5, this.rnd.nextFloat() * 360, 0);
                v.finalizeSpawn(this.level, this.level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null);
                v.setVillagerData(v.getVillagerData().setType(KLEntities.JAPANESE.get()));
                v.setPersistenceRequired();
                this.level.addFreshEntityWithPassengers(v);
            }
            if (!net.neoforged.fml.loading.FMLEnvironment.production && this.chunk.isInside(pos(0, y, 0))) {
                KatanasLendarias.LOGGER.info("KLTEST village built at {}", pos(0, y, 0));
            }
        }
    }
}
