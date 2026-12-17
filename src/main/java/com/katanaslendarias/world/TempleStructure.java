package com.katanaslendarias.world;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.BossKind;
import com.katanaslendarias.entity.TempleMinion;
import com.katanaslendarias.item.Technique;
import com.katanaslendarias.item.TechniqueScrollItem;
import com.katanaslendarias.registry.KLEntities;
import com.katanaslendarias.registry.KLItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The temples, as real structures, built piece by piece as the chunks around them are made, and found with /locate.
 * <p>
 * The great temple (one per land, at its heart): an outer wall with a great torii and a wide stairway down (or up) to the ground,
 * a front courtyard with towers, cages and a guardian, an inner wall with a gatehouse, a middle courtyard with ponds and halls, and
 * at the back a pagoda of four floors: servants on the first two, the elite and the good chests on the third, and on the fourth
 * an open hall as tall as a house where the lord waits, with the best chests of all.
 * <p>
 * The small temples (several per land): a low wall, a small torii, a guardian of the land in the courtyard and a little shrine with
 * plain chests.
 */
public class TempleStructure extends Structure {
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, KatanasLendarias.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, KatanasLendarias.MODID);

    public static final MapCodec<TempleStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
        Codec.STRING.fieldOf("variant").forGetter(s -> s.variant.name().toLowerCase(java.util.Locale.ROOT)),
        Codec.BOOL.optionalFieldOf("mini", false).forGetter(s -> s.mini)).apply(i, TempleStructure::new));
    public static final DeferredHolder<StructureType<?>, StructureType<TempleStructure>> TYPE = TYPES.register("temple", () -> () -> CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("temple",
        () -> (StructurePieceType.ContextlessType) Piece::new);

    /** the great temple: half its width and half its length, its height, and how deep its base may go */
    static final int W = 46, L = 76, TOP = 66, FILL = 48;
    /** the small temple */
    static final int MW = 15, ML = 22, MTOP = 26;
    /** the longest stairway to the ground */
    static final int STAIRS = 44, MSTAIRS = 30;
    /** the floors of the pagoda: height of each, the boss hall last */
    static final int FH = 9, BOSS_H = 18;

    public enum Variant {
        SAKURA(BossKind.KAGEMARU, List.of(BossKind.AKAONI), Blocks.SMOOTH_STONE, Blocks.WHITE_TERRACOTTA, Blocks.STRIPPED_CHERRY_LOG, Blocks.DEEPSLATE_TILES,
            Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.POLISHED_DIORITE, Blocks.GRAVEL, Blocks.CHERRY_PLANKS, Blocks.CHERRY_STAIRS,
            Blocks.PINK_CONCRETE, Blocks.LANTERN, Blocks.WATER),
        SNOW(BossKind.YUKIHIME, List.of(BossKind.AOONI), Blocks.POLISHED_DIORITE, Blocks.WHITE_CONCRETE, Blocks.STRIPPED_SPRUCE_LOG, Blocks.DEEPSLATE_TILES,
            Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.PACKED_ICE, Blocks.SNOW_BLOCK, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS,
            Blocks.LIGHT_BLUE_CONCRETE, Blocks.SOUL_LANTERN, Blocks.ICE),
        BAMBOO(BossKind.HANZO, List.of(BossKind.KUZUNOHA), Blocks.BAMBOO_MOSAIC, Blocks.BAMBOO_PLANKS, Blocks.BAMBOO_BLOCK, Blocks.DEEPSLATE_TILES,
            Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.MOSSY_COBBLESTONE, Blocks.PACKED_MUD, Blocks.BAMBOO_PLANKS, Blocks.BAMBOO_STAIRS,
            Blocks.PURPLE_CONCRETE, Blocks.SOUL_LANTERN, Blocks.WATER),
        DRAGON(BossKind.RYUO, List.of(BossKind.KARASU), Blocks.PRISMARINE_BRICKS, Blocks.WHITE_CONCRETE, Blocks.STRIPPED_WARPED_STEM, Blocks.DARK_PRISMARINE,
            Blocks.DARK_PRISMARINE_SLAB, Blocks.DARK_PRISMARINE_STAIRS, Blocks.PRISMARINE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.WARPED_PLANKS, Blocks.WARPED_STAIRS,
            Blocks.GOLD_BLOCK, Blocks.LANTERN, Blocks.WATER),
        VOLCANO(BossKind.SUZAKU, List.of(BossKind.KASHA), Blocks.POLISHED_BLACKSTONE, Blocks.RED_NETHER_BRICKS, Blocks.STRIPPED_ACACIA_LOG, Blocks.NETHER_BRICKS,
            Blocks.NETHER_BRICK_SLAB, Blocks.NETHER_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.BLACKSTONE, Blocks.ACACIA_PLANKS, Blocks.ACACIA_STAIRS,
            Blocks.ORANGE_CONCRETE, Blocks.LANTERN, Blocks.LAVA),
        DEMON(BossKind.SHUTEN, List.of(BossKind.AKAONI, BossKind.AOONI, BossKind.KUZUNOHA, BossKind.KARASU, BossKind.KASHA), Blocks.POLISHED_BLACKSTONE_BRICKS,
            Blocks.BLACKSTONE, Blocks.STRIPPED_CRIMSON_STEM, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS,
            Blocks.POLISHED_BLACKSTONE, Blocks.BASALT, Blocks.CRIMSON_PLANKS, Blocks.CRIMSON_STAIRS, Blocks.GOLD_BLOCK, Blocks.SOUL_LANTERN, Blocks.LAVA);

        final BossKind lord;
        final List<BossKind> guardians;
        final Block floor, wall, pillar, roof, roofSlab, roofStairs, path, ground, planks, woodStairs, accent, lantern, pond;

        Variant(BossKind lord, List<BossKind> guardians, Block floor, Block wall, Block pillar, Block roof, Block roofSlab, Block roofStairs, Block path, Block ground,
            Block planks, Block woodStairs, Block accent, Block lantern, Block pond) {
            this.lord = lord;
            this.guardians = guardians;
            this.floor = floor;
            this.wall = wall;
            this.pillar = pillar;
            this.roof = roof;
            this.roofSlab = roofSlab;
            this.roofStairs = roofStairs;
            this.path = path;
            this.ground = ground;
            this.planks = planks;
            this.woodStairs = woodStairs;
            this.accent = accent;
            this.lantern = lantern;
            this.pond = pond;
        }

        static Variant of(String s) {
            for (Variant v : values()) {
                if (v.name().equalsIgnoreCase(s)) {
                    return v;
                }
            }
            return SAKURA;
        }
    }

    final Variant variant;
    final boolean mini;

    public TempleStructure(StructureSettings settings, String variant, boolean mini) {
        super(settings);
        this.variant = Variant.of(variant);
        this.mini = mini;
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    private static int height(GenerationContext ctx, BlockPos p, Heightmap.Types type) {
        return ctx.chunkGenerator().getBaseHeight(p.getX(), p.getZ(), type, ctx.heightAccessor(), ctx.randomState());
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int cx = cp.getMiddleBlockX(), cz = cp.getMiddleBlockZ();
        if (this.mini) {
            // the small temples keep away from the great one at the heart of the land
            int[] c = KLLands.centerAt(ctx.seed(), cx, cz);
            if ((long) (c[0] - cx) * (c[0] - cx) + (long) (c[1] - cz) * (c[1] - cz) < 260L * 260L) {
                return Optional.empty();
            }
        }
        Direction face = Direction.Plane.HORIZONTAL.getRandomDirection(ctx.random());
        int hw = this.mini ? MW : W, hl = this.mini ? ML : L;
        BlockPos mid = new BlockPos(cx, 0, cz);
        int[] hs = new int[9];
        int k = 0, wet = 0;
        for (int da = -1; da <= 1; da++) {
            for (int db = -1; db <= 1; db++) {
                BlockPos q = at(mid, face, da * hw * 7 / 10, 0, db * hl * 7 / 10);
                int top = height(ctx, q, Heightmap.Types.WORLD_SURFACE_WG);
                wet += top - height(ctx, q, Heightmap.Types.OCEAN_FLOOR_WG) > 2 ? 1 : 0;
                hs[k++] = top;
            }
        }
        java.util.Arrays.sort(hs);
        if (this.mini && (wet > 1 || hs[7] - hs[1] > 14)) {
            // a small temple wants dry, fairly even land; the great ones are built wherever the heart of their land is
            return Optional.empty();
        }
        BlockPos base = new BlockPos(cx, hs[4], cz);
        // the stairway from the gate to the ground: down (-) or up (+), and how many steps
        int front = (this.mini ? ML + 4 : L + 6), max = this.mini ? MSTAIRS : STAIRS;
        int stairs = 0;
        int first = height(ctx, at(base, face, 0, 0, -front - 1), Heightmap.Types.WORLD_SURFACE_WG) - base.getY() - 1;
        int dir = first < -1 ? -1 : first > 1 ? 1 : 0;
        if (dir != 0) {
            int d = 1;
            for (; d <= max; d++) {
                int g = height(ctx, at(base, face, 0, 0, -front - d), Heightmap.Types.WORLD_SURFACE_WG) - base.getY() - 1;
                if (dir < 0 ? g >= -d : g <= d) {
                    break;
                }
            }
            stairs = dir * Math.min(d, max);
        }
        long seed = ctx.random().nextLong();
        int st = stairs;
        boolean mini = this.mini;
        return Optional.of(new GenerationStub(base, b -> b.addPiece(new Piece(this.variant, base, face, seed, mini, st))));
    }

    // ================================================================== the piece

    public static class Piece extends StructurePiece {
        final Variant v;
        final BlockPos base;
        final Direction face;
        final long seed;
        final boolean mini;
        final int stairs;

        Piece(Variant v, BlockPos base, Direction face, long seed, boolean mini, int stairs) {
            super(PIECE.get(), 0, box(base, face, mini, stairs));
            this.v = v;
            this.base = base;
            this.face = face;
            this.seed = seed;
            this.mini = mini;
            this.stairs = stairs;
        }

        public Piece(CompoundTag tag) {
            super(PIECE.get(), tag);
            this.v = Variant.of(tag.getString("Variant"));
            this.base = BlockPos.of(tag.getLong("Base"));
            this.face = Direction.from2DDataValue(tag.getInt("Face"));
            this.seed = tag.getLong("Seed");
            // temples saved before 2.1.0 keep the old size
            this.mini = tag.getBoolean("Mini");
            this.stairs = tag.getInt("Stairs");
        }

        private static BoundingBox box(BlockPos base, Direction face, boolean mini, int stairs) {
            int hw = (mini ? MW : W) + 6, front = (mini ? ML + 4 : L + 6) + Math.abs(stairs) + 2, back = (mini ? ML : L) + 3;
            BlockPos a = at(base, face, -hw, -FILL, -front), b = at(base, face, hw, Math.max(mini ? MTOP : TOP, stairs + 8), back);
            return BoundingBox.fromCorners(a, b);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            tag.putString("Variant", this.v.name());
            tag.putLong("Base", this.base.asLong());
            tag.putInt("Face", this.face.get2DDataValue());
            tag.putLong("Seed", this.seed);
            tag.putBoolean("Mini", this.mini);
            tag.putInt("Stairs", this.stairs);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource random, BoundingBox chunk, ChunkPos cp, BlockPos pivot) {
            // every chunk builds the same temple from the same seed, and keeps only the blocks that fall inside it
            Builder b = new Builder(level, chunk, this.base, this.face, this.v, RandomSource.create(this.seed), this.stairs);
            if (this.mini) {
                b.buildMini();
            } else {
                b.build();
            }
        }
    }

    /** for the dev tests: a point of a temple, in its own coordinates (a across, h up, b from the gate to the back) */
    public static BlockPos local(net.minecraft.world.level.levelgen.structure.StructureStart start, int a, int h, int b) {
        for (StructurePiece p : start.getPieces()) {
            if (p instanceof Piece t) {
                return at(t.base, t.face, a, h, b);
            }
        }
        return null;
    }

    public static Direction facing(net.minecraft.world.level.levelgen.structure.StructureStart start) {
        for (StructurePiece p : start.getPieces()) {
            if (p instanceof Piece t) {
                return t.face;
            }
        }
        return Direction.NORTH;
    }

    static BlockPos at(BlockPos base, Direction face, int a, int h, int b) {
        Direction right = face.getClockWise();
        return base.offset(right.getStepX() * a - face.getStepX() * b, h, right.getStepZ() * a - face.getStepZ() * b);
    }

    // ================================================================== the builder

    static final class Builder {
        final WorldGenLevel level;
        final BoundingBox chunk;
        final BlockPos base;
        final Direction face;
        final Variant v;
        final RandomSource rnd;
        final int stairs;

        Builder(WorldGenLevel level, BoundingBox chunk, BlockPos base, Direction face, Variant v, RandomSource rnd, int stairs) {
            this.level = level;
            this.chunk = chunk;
            this.base = base;
            this.face = face;
            this.v = v;
            this.rnd = rnd;
            this.stairs = stairs;
        }

        BlockPos at(int a, int h, int b) {
            return TempleStructure.at(this.base, this.face, a, h, b);
        }

        boolean inside(BlockPos p) {
            return this.chunk.isInside(p);
        }

        boolean column(BlockPos p) {
            return p.getX() >= this.chunk.minX() && p.getX() <= this.chunk.maxX() && p.getZ() >= this.chunk.minZ() && p.getZ() <= this.chunk.maxZ();
        }

        void set(int a, int h, int b, BlockState s) {
            BlockPos p = at(a, h, b);
            if (inside(p)) {
                this.level.setBlock(p, s, 2);
            }
        }

        void set(int a, int h, int b, Block s) {
            set(a, h, b, s.defaultBlockState());
        }

        /** stairs that climb toward local direction (da, db) */
        BlockState stairs(Block block, int da, int db, boolean upside) {
            Direction right = this.face.getClockWise();
            Direction d = da > 0 ? right : da < 0 ? right.getOpposite() : db > 0 ? this.face.getOpposite() : this.face;
            BlockState s = block.defaultBlockState().setValue(StairBlock.FACING, d);
            return upside ? s.setValue(StairBlock.HALF, Half.TOP) : s;
        }

        Block foundation() {
            return this.v == Variant.DEMON || this.v == Variant.VOLCANO ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.STONE_BRICKS;
        }

        /** fills down from just below (a, h, b) until it meets the ground */
        void fillDown(BlockPos top) {
            for (int d = 1; d <= FILL; d++) {
                BlockPos q = top.below(d);
                BlockState s = this.level.getBlockState(q);
                if (!s.canBeReplaced() && this.level.getFluidState(q).isEmpty() && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS)) {
                    break;
                }
                this.level.setBlock(q, (d > 2 && this.rnd.nextFloat() < 0.15F ? Blocks.MOSSY_STONE_BRICKS : foundation()).defaultBlockState(), 2);
            }
        }

        void clearUp(BlockPos p, int up) {
            for (int h = 1; h <= up; h++) {
                BlockPos q = p.above(h);
                if (!this.level.getBlockState(q).isAir()) {
                    this.level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }

        void build() {
            platform(W, L, L + 6, 9, TOP);
            approach(L + 6, 4, STAIRS);
            outerWall();
            frontCourt();
            innerWall();
            middleCourt();
            for (int s : new int[] {-1, 1}) {
                tower(s * 38, -66);
                tower(s * 38, 66);
                sideHall(s);
            }
            pagoda();
            keepers();
        }

        // ------------------------------------------------------------------ ground

        /** the flat ground of the temple, and in front of the gate a narrow apron up to the stairway */
        void platform(int hw, int hl, int front, int apron, int top) {
            for (int a = -hw; a <= hw; a++) {
                for (int b = -front; b <= hl; b++) {
                    if (b < -hl && Math.abs(a) > apron) {
                        continue;
                    }
                    BlockPos p = at(a, 0, b);
                    if (!column(p)) {
                        continue;
                    }
                    boolean building = b >= 11 && Math.abs(a) <= 31 && hw == W;
                    BlockState s = building ? floor() : Math.abs(a) <= 2 || b < -hl ? this.v.path.defaultBlockState() : this.v.ground.defaultBlockState();
                    this.level.setBlock(p, s, 2);
                    fillDown(p);
                    clearUp(p, top);
                }
            }
        }

        /** the stairway from the gate down (or up) to the ground, nine blocks wide between two railings */
        void approach(int front, int half, int max) {
            int n = Math.abs(this.stairs), dir = Integer.signum(this.stairs);
            for (int d = 1; d <= n; d++) {
                int h = dir * d, b = -front - d;
                for (int a = -half - 1; a <= half + 1; a++) {
                    BlockPos p = at(a, h, b);
                    if (!column(p)) {
                        continue;
                    }
                    boolean rail = Math.abs(a) == half + 1;
                    this.level.setBlock(p, rail ? foundation().defaultBlockState() : stairs(this.v.roofStairs == Blocks.DARK_PRISMARINE_STAIRS
                        ? Blocks.STONE_BRICK_STAIRS : this.v.roofStairs, 0, dir < 0 ? 1 : -1, false), 2);
                    fillDown(p);
                    clearUp(p, 6);
                    if (rail) {
                        BlockPos q = p.above();
                        if (inside(q)) {
                            this.level.setBlock(q, (this.v == Variant.DEMON || this.v == Variant.VOLCANO ? Blocks.POLISHED_BLACKSTONE_BRICK_WALL
                                : Blocks.STONE_BRICK_WALL).defaultBlockState(), 2);
                        }
                        if (d % 8 == 4 && inside(q.above())) {
                            this.level.setBlock(q.above(), this.v.lantern.defaultBlockState().setValue(LanternBlock.HANGING, false), 2);
                        }
                    }
                }
            }
        }

        BlockState floor() {
            if (this.v == Variant.SAKURA) {
                float r = this.rnd.nextFloat();
                return (r < 0.15F ? Blocks.MOSSY_STONE_BRICKS : r < 0.25F ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState();
            }
            return this.v == Variant.DEMON && this.rnd.nextFloat() < 0.15F ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : this.v.floor.defaultBlockState();
        }

        // ------------------------------------------------------------------ walls and gates

        void outerWall() {
            for (int a = -W; a <= W; a++) {
                for (int b = -L; b <= L; b++) {
                    if (Math.abs(a) != W && Math.abs(b) != L) {
                        continue;
                    }
                    if (b == -L && Math.abs(a) <= 4) {
                        continue;
                    }
                    boolean post = Math.abs(b) == L ? Math.abs(a) % 6 == 0 : Math.abs(b) % 6 == 0;
                    for (int h = 1; h <= 7; h++) {
                        set(a, h, b, post ? this.v.pillar : h == 1 ? this.v.floor : h == 7 ? this.v.planks : this.v.wall);
                    }
                    set(a, 8, b, this.v.roof);
                    set(a, 9, b, this.v.roofSlab);
                }
            }
            torii(-L - 3, 6, 13);
            // a roof over the gate in the wall
            for (int a = -6; a <= 6; a++) {
                for (int b = -L - 1; b <= -L + 1; b++) {
                    set(a, 9, b, this.v.roof);
                    set(a, 10, b, Math.abs(a) == 6 ? this.v.roofSlab.defaultBlockState() : this.v.roof.defaultBlockState());
                }
            }
            for (int s : new int[] {-5, 5}) {
                for (int h = 1; h <= 8; h++) {
                    set(s, h, -L, this.v.pillar);
                }
                hang(s - Integer.signum(s), 7, -L);
            }
        }

        /** a torii: two posts, a lower beam and the great upper beam in the temple's colour */
        void torii(int b, int half, int height) {
            for (int h = 1; h <= height; h++) {
                set(-half, h, b, this.v.pillar);
                set(half, h, b, this.v.pillar);
            }
            for (int a = -half - 2; a <= half + 2; a++) {
                set(a, height + 1, b, this.v.accent);
                set(a, height + 2, b, this.v.roofSlab);
                if (Math.abs(a) <= half) {
                    set(a, height - 2, b, this.v.planks);
                }
            }
            set(0, height - 1, b, this.v.planks);
            set(0, height, b, this.v.planks);
        }

        void innerWall() {
            int b = -38;
            for (int a = -W + 1; a < W; a++) {
                boolean gate = Math.abs(a) <= 4;
                for (int h = 1; h <= 7; h++) {
                    if (!gate || h > 6) {
                        set(a, h, b, Math.abs(a) % 6 == 0 ? this.v.pillar : h == 1 ? this.v.floor : this.v.wall);
                    }
                }
                set(a, 8, b, this.v.roofSlab);
            }
            // the gatehouse: two floors over the gate, a roof on top
            for (int a = -8; a <= 8; a++) {
                for (int bb = b - 4; bb <= b + 4; bb++) {
                    boolean edge = Math.abs(a) == 8 || Math.abs(bb - b) == 4;
                    set(a, 7, bb, this.v.planks);
                    for (int h = 8; h <= 12; h++) {
                        set(a, h, bb, edge ? (Math.abs(a) == 8 && Math.abs(bb - b) == 4 ? this.v.pillar.defaultBlockState()
                            : h == 10 && (a + bb) % 2 == 0 ? Blocks.AIR.defaultBlockState() : this.v.wall.defaultBlockState()) : Blocks.AIR.defaultBlockState());
                    }
                }
            }
            roof(-8, 8, b - 4, b + 4, 13, 4);
            for (int s : new int[] {-5, 5}) {
                for (int h = 1; h <= 6; h++) {
                    set(s, h, b - 4, this.v.pillar);
                    set(s, h, b + 4, this.v.pillar);
                }
            }
            hang(0, 6, b);
        }

        /** a roof over a rectangle: eaves one block out, then layers that narrow to a ridge in the temple's colour */
        void roof(int a0, int a1, int b0, int b1, int y, int layers) {
            for (int k = 0; k <= layers; k++) {
                int ia0 = a0 - 1 + k, ia1 = a1 + 1 - k, ib0 = b0 - 1 + k, ib1 = b1 + 1 - k;
                if (ia0 > ia1 || ib0 > ib1) {
                    break;
                }
                for (int a = ia0; a <= ia1; a++) {
                    for (int b = ib0; b <= ib1; b++) {
                        boolean edge = a == ia0 || a == ia1 || b == ib0 || b == ib1;
                        set(a, y + k, b, edge ? this.v.roofSlab.defaultBlockState() : this.v.roof.defaultBlockState());
                    }
                }
            }
            int top = y + layers;
            for (int a = a0 + layers; a <= a1 - layers; a++) {
                for (int b = b0 + layers; b <= b1 - layers; b++) {
                    set(a, top + 1, b, (a == (a0 + a1) / 2 || b == (b0 + b1) / 2) ? this.v.accent : this.v.roof);
                }
            }
        }

        // ------------------------------------------------------------------ courtyards

        void frontCourt() {
            for (int b = -72; b <= -42; b += 6) {
                for (int s : new int[] {-7, 7}) {
                    lantern(s, b);
                }
            }
            altarDais(0, -58, this.v.guardians.get(0));
            if (this.v.guardians.size() >= 4) {
                altarDais(-18, -52, this.v.guardians.get(2));
                altarDais(18, -52, this.v.guardians.get(3));
            }
            for (int s : new int[] {-1, 1}) {
                cage(s * 24, -64, s < 0 ? 0 : 1);
                cage(s * 26, -48, s < 0 ? 1 : 0);
                chest(s * 32, 1, -44, 0);
            }
            decorate(-40, 40, -74, -40, 110);
        }

        void middleCourt() {
            for (int s : new int[] {-1, 1}) {
                // a pond on each side of the path, with a stone rim
                for (int a = 7; a <= 20; a++) {
                    for (int b = -32; b <= -6; b++) {
                        boolean rim = a == 7 || a == 20 || b == -32 || b == -6;
                        set(s * a, 0, b, rim ? this.v.path : this.v.pond);
                        if (!rim) {
                            set(s * a, -1, b, this.v.pond == Blocks.LAVA ? Blocks.MAGMA_BLOCK : Blocks.CLAY);
                        }
                    }
                }
                lantern(s * 4, -34);
                lantern(s * 4, -18);
                lantern(s * 4, 6);
            }
            if (this.v.guardians.size() > 1) {
                altarDais(0, -20, this.v.guardians.get(1));
            } else {
                lantern(0, -20);
            }
            decorate(-24, 24, -36, 9, 50);
        }

        void lantern(int a, int b) {
            set(a, 1, b, Blocks.STONE_BRICK_WALL);
            set(a, 2, b, Blocks.CHISELED_STONE_BRICKS);
            set(a, 3, b, this.v.lantern.defaultBlockState().setValue(LanternBlock.HANGING, false));
        }

        void hang(int a, int h, int b) {
            set(a, h, b, this.v.lantern.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }

        void altarDais(int a, int b, BossKind kind) {
            altarDais(a, 0, b, kind);
        }

        void altarDais(int a, int y, int b, BossKind kind) {
            for (int da = -2; da <= 2; da++) {
                for (int db = -2; db <= 2; db++) {
                    set(a + da, y + 1, b + db, Math.abs(da) == 2 || Math.abs(db) == 2 ? stairs(this.v.roofStairs, -Integer.signum(da) * (Math.abs(da) == 2 ? 1 : 0),
                        -Integer.signum(db) * (Math.abs(db) == 2 && Math.abs(da) < 2 ? 1 : 0), false) : this.v.path.defaultBlockState());
                }
            }
            BlockPos p = at(a, y + 2, b);
            if (inside(p)) {
                if (kind.boss) {
                    SealedAltarBlock.place(this.level, p, kind);
                } else {
                    // a guardian needs no altar: it already stands on its dais when the temple is found
                    guardian(p, kind);
                }
            }
        }

        /** a guardian standing where it keeps watch; it stays there until someone comes */
        void guardian(BlockPos p, BossKind kind) {
            com.katanaslendarias.entity.TempleBoss g = KLEntities.boss(kind).create(this.level.getLevel());
            if (g == null) {
                return;
            }
            g.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, this.face.getOpposite().toYRot(), 0);
            g.finalizeSpawn(this.level, this.level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null);
            g.setPersistenceRequired();
            this.level.addFreshEntityWithPassengers(g);
        }

        EntityType<?>[] caged() {
            return switch (this.v) {
                case SAKURA, VOLCANO -> new EntityType<?>[] {KLEntities.ASHIGARU.get(), KLEntities.YUMI.get()};
                case SNOW, DRAGON -> new EntityType<?>[] {KLEntities.SHINOBI.get(), KLEntities.YUMI.get()};
                case BAMBOO -> new EntityType<?>[] {KLEntities.SHINOBI.get(), KLEntities.SHINOBI.get()};
                case DEMON -> new EntityType<?>[] {KLEntities.SHINOBI.get(), KLEntities.ASHIGARU.get()};
            };
        }

        void cage(int a, int b, int which) {
            spawner(a, 1, b, caged()[which]);
            for (int da = -1; da <= 1; da++) {
                for (int db = -1; db <= 1; db++) {
                    if (da != 0 || db != 0) {
                        set(a + da, 1, b + db, Blocks.IRON_BARS);
                        set(a + da, 2, b + db, Blocks.IRON_BARS);
                    }
                    set(a + da, 3, b + db, this.v.roofSlab);
                }
            }
        }

        void spawner(int a, int h, int b, EntityType<?> type) {
            BlockPos p = at(a, h, b);
            if (!inside(p)) {
                return;
            }
            this.level.setBlock(p, Blocks.SPAWNER.defaultBlockState(), 2);
            if (this.level.getBlockEntity(p) instanceof SpawnerBlockEntity s) {
                s.setEntityId(type, this.rnd);
            }
        }

        void decorate(int a0, int a1, int b0, int b1, int n) {
            for (int i = 0; i < n; i++) {
                int a = a0 + this.rnd.nextInt(a1 - a0 + 1), b = b0 + this.rnd.nextInt(b1 - b0 + 1);
                BlockState s = switch (this.v) {
                    case SAKURA -> this.rnd.nextBoolean() ? Blocks.SHORT_GRASS.defaultBlockState() : Blocks.PINK_PETALS.defaultBlockState();
                    case SNOW -> Blocks.SNOW.defaultBlockState();
                    case BAMBOO -> Blocks.MOSS_CARPET.defaultBlockState();
                    case DRAGON -> this.rnd.nextBoolean() ? Blocks.MOSS_CARPET.defaultBlockState() : Blocks.AZALEA.defaultBlockState();
                    // no open fire: the halls are made of wood
                    case VOLCANO -> Blocks.DEAD_BUSH.defaultBlockState();
                    case DEMON -> this.rnd.nextBoolean() ? Blocks.SOUL_FIRE.defaultBlockState() : Blocks.CRIMSON_ROOTS.defaultBlockState();
                };
                BlockPos p = at(a, 1, b);
                if (inside(p) && this.level.getBlockState(p).isAir() && s.canSurvive(this.level, p)) {
                    this.level.setBlock(p, s, 2);
                }
            }
        }

        // ------------------------------------------------------------------ buildings

        /** walls of one floor: pillars every three blocks, windows, a door in front if asked; tall halls get wide open windows */
        void walls(int a0, int a1, int b0, int b1, int y0, int h, boolean door) {
            for (int a = a0; a <= a1; a++) {
                for (int b = b0; b <= b1; b++) {
                    boolean edge = a == a0 || a == a1 || b == b0 || b == b1;
                    if (!edge) {
                        continue;
                    }
                    boolean pillar = (a - a0) % 3 == 0 && (b == b0 || b == b1) || (b - b0) % 3 == 0 && (a == a0 || a == a1);
                    boolean opening = door && b == b0 && Math.abs(a - (a0 + a1) / 2) <= 1;
                    for (int y = 1; y <= h; y++) {
                        BlockState s;
                        if (pillar) {
                            s = this.v.pillar.defaultBlockState();
                        } else if (opening && y <= Math.min(4, h - 1)) {
                            s = Blocks.AIR.defaultBlockState();
                        } else if (h > 12 && y >= 5 && y <= h - 4) {
                            // the boss hall: great windows between the pillars
                            s = y == 5 || y == h - 4 ? this.v.planks.defaultBlockState() : Blocks.AIR.defaultBlockState();
                        } else if (y == 3 && (a + b) % 2 == 0) {
                            s = (this.v == Variant.DEMON ? Blocks.IRON_BARS : Blocks.SPRUCE_TRAPDOOR).defaultBlockState();
                        } else {
                            s = (y == 1 || y == h ? this.v.planks : this.v.wall).defaultBlockState();
                        }
                        set(a, y0 + y, b, s);
                    }
                }
            }
        }

        /** a floor of planks inside, roof tiles around it out to the walls below, and eaves one block further out */
        void storey(int a0, int a1, int b0, int b1, int y, int in) {
            for (int a = a0 - 2; a <= a1 + 2; a++) {
                for (int b = b0 - 2; b <= b1 + 2; b++) {
                    boolean inner = a >= a0 + in && a <= a1 - in && b >= b0 + in && b <= b1 - in;
                    boolean eave = a == a0 - 2 || a == a1 + 2 || b == b0 - 2 || b == b1 + 2;
                    set(a, y, b, inner ? this.v.planks.defaultBlockState() : eave ? this.v.roofSlab.defaultBlockState() : this.v.roof.defaultBlockState());
                }
            }
        }

        /** a straight staircase climbing along b (toward the back), and the hole above it */
        void staircase(int a, int b0, int y0, int rise) {
            for (int i = 0; i < rise; i++) {
                for (int da = 0; da <= 1; da++) {
                    set(a + da, y0 + 1 + i, b0 + i, stairs(this.v.woodStairs, 0, 1, false));
                    set(a + da, y0 + i, b0 + i + 1, this.v.planks);
                    for (int clear = 1; clear <= 3; clear++) {
                        set(a + da, y0 + 1 + i + clear, b0 + i, Blocks.AIR);
                    }
                }
            }
        }

        void tower(int a, int b) {
            int r = 3;
            for (int f = 0; f < 3; f++) {
                int y0 = f * 5;
                walls(a - r, a + r, b - r, b + r, y0, 5, f == 0);
                storey(a - r, a + r, b - r, b + r, y0 + 5, 1);
            }
            for (int h = 1; h < 15; h++) {
                set(a, h, b, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, this.face.getOpposite()));
            }
            roof(a - r, a + r, b - r, b + r, 16, 3);
            if (this.rnd.nextBoolean()) {
                chest(a + 1, 11, b + 1, 0);
            }
        }

        void sideHall(int s) {
            int a0 = s < 0 ? -42 : 26, a1 = s < 0 ? -26 : 42, b0 = -32, b1 = -4;
            walls(a0, a1, b0, b1, 0, 6, false);
            // its door faces the path
            int da = s < 0 ? a1 : a0;
            for (int y = 1; y <= 4; y++) {
                for (int b = -19; b <= -17; b++) {
                    set(da, y, b, Blocks.AIR);
                }
            }
            storey(a0, a1, b0, b1, 6, 1);
            walls(a0 + 1, a1 - 1, b0 + 1, b1 - 1, 6, 5, false);
            staircase(s < 0 ? a0 + 2 : a1 - 3, b0 + 2, 0, 6);
            roof(a0 + 1, a1 - 1, b0 + 1, b1 - 1, 12, 3);
            chest(s < 0 ? a0 + 2 : a1 - 2, 1, b1 - 2, 0);
            chest(s < 0 ? a0 + 3 : a1 - 3, 7, b1 - 2, 0);
            spawner((a0 + a1) / 2, 1, -18, s < 0 ? KLEntities.YUMI.get() : KLEntities.ASHIGARU.get());
            hang((a0 + a1) / 2, 5, -24);
            hang((a0 + a1) / 2, 11, -12);
        }

        /**
         * The pagoda: three floors, each a little smaller, and on top the lord's hall, as wide as the third floor and twice as tall,
         * with nothing in the way: the fight needs room.
         */
        void pagoda() {
            int[][] fl = {{-30, 30, 12, 72}, {-27, 27, 15, 69}, {-24, 24, 18, 66}, {-24, 24, 18, 66}};
            int[] y = {0, FH, 2 * FH, 3 * FH};
            int[] h = {FH, FH, FH, BOSS_H};
            for (int f = 0; f < 4; f++) {
                int[] q = fl[f];
                walls(q[0], q[1], q[2], q[3], y[f], h[f], f == 0);
                if (f < 3) {
                    // the ceiling of this floor is the floor of the next, roof tiles around it
                    int[] n = fl[f + 1];
                    for (int a = q[0] - 2; a <= q[1] + 2; a++) {
                        for (int b = q[2] - 2; b <= q[3] + 2; b++) {
                            boolean upper = a >= n[0] && a <= n[1] && b >= n[2] && b <= n[3];
                            boolean inner = a > q[0] && a < q[1] && b > q[2] && b < q[3];
                            boolean eave = a == q[0] - 2 || a == q[1] + 2 || b == q[2] - 2 || b == q[3] + 2;
                            set(a, y[f] + h[f], b, upper || inner ? this.v.planks.defaultBlockState()
                                : eave ? this.v.roofSlab.defaultBlockState() : this.v.roof.defaultBlockState());
                        }
                    }
                    // pillars inside, lanterns hanging from the ceiling
                    for (int a = q[0] + 5; a <= q[1] - 5; a += 7) {
                        for (int b = q[2] + 5; b <= q[3] - 5; b += 7) {
                            if (Math.abs(a) <= 3 || Math.abs(a - 20) <= 2 || Math.abs(a + 20) <= 2 || Math.abs(a - 17) <= 2) {
                                continue;
                            }
                            for (int k = 1; k < h[f]; k++) {
                                set(a, y[f] + k, b, this.v.pillar);
                            }
                            hang(a + 1, y[f] + h[f] - 1, b);
                        }
                    }
                }
            }
            // stairs: first floor to second on the right, second to third on the left, third to the lord's hall on the right
            staircase(20, 30, 0, FH);
            staircase(-21, 30, FH, FH);
            staircase(17, 24, 2 * FH, FH);
            int top = 3 * FH + BOSS_H;
            roof(fl[3][0], fl[3][1], fl[3][2], fl[3][3], top, 6);
            for (int k = top + 8; k <= top + 12; k++) {
                set(0, k, (fl[3][2] + fl[3][3]) / 2, k == top + 12 ? this.v.accent : this.v.pillar);
            }
            // first and second floors: plain chests and servants
            chest(-27, 1, 68, 0);
            chest(27, 1, 68, 0);
            chest(-24, FH + 1, 65, 0);
            spawner(0, 1, 50, KLEntities.ASHIGARU.get());
            spawner(0, FH + 1, 50, this.v == Variant.SNOW ? KLEntities.SHINOBI.get() : KLEntities.YUMI.get());
            // third floor (the one before the lord): the good chests, and a guardian before the last stairs
            int y2 = 2 * FH;
            chest(-21, y2 + 1, 63, 2);
            chest(21, y2 + 1, 63, 2);
            chest(0, y2 + 1, 64, 2);
            BossKind elite = this.v.guardians.get(this.v.guardians.size() - 1);
            BlockPos g = at(8, y2 + 1, 28);
            if (inside(g)) {
                guardian(g, elite);
            }
            spawner(-10, y2 + 1, 50, this.v == Variant.SNOW ? KLEntities.SHINOBI.get() : KLEntities.ASHIGARU.get());
            // the lord's hall: the dais and its altar in the middle, the best chests at the back, lanterns along the walls
            int y3 = 3 * FH;
            for (int a = -4; a <= 4; a++) {
                for (int b = 44; b <= 52; b++) {
                    set(a, y3 + 1, b, Math.abs(a) == 4 || b == 44 || b == 52 ? stairs(this.v.roofStairs, a == 4 ? -1 : a == -4 ? 1 : 0,
                        b == 44 && Math.abs(a) < 4 ? -1 : b == 52 && Math.abs(a) < 4 ? 1 : 0, false) : this.v.floor.defaultBlockState());
                }
            }
            BlockPos altar = at(0, y3 + 2, 48);
            if (inside(altar)) {
                SealedAltarBlock.place(this.level, altar, this.v.lord);
            }
            int best = this.v == Variant.DEMON ? 4 : 3;
            chest(-18, y3 + 1, 63, best);
            chest(18, y3 + 1, 63, best);
            chest(0, y3 + 1, 64, best);
            for (int b = 22; b <= 62; b += 8) {
                hang(-22, y3 + BOSS_H - 1, b);
                hang(22, y3 + BOSS_H - 1, b);
            }
            for (int s : new int[] {-1, 1}) {
                for (int k = 1; k <= 5; k++) {
                    set(s * 7, y3 + k, 54, k == 5 ? this.v.accent : this.v.pillar);
                }
            }
        }

        // ------------------------------------------------------------------ living things and treasure

        void keepers() {
            int n = this.v == Variant.DEMON ? 46 : 26;
            for (int i = 0; i < n; i++) {
                // a third in the courtyards, the rest on the first three floors of the pagoda
                int a, h, b;
                int where = i % 6;
                if (where < 2) {
                    a = -36 + this.rnd.nextInt(73);
                    b = -72 + this.rnd.nextInt(80);
                    h = 1;
                } else {
                    int f = where == 2 || where == 3 ? 0 : where == 4 ? 1 : 2;
                    int half = f == 0 ? 27 : f == 1 ? 24 : 21;
                    a = -half + this.rnd.nextInt(2 * half + 1);
                    b = 16 + f * 3 + this.rnd.nextInt(52 - f * 6);
                    h = f * FH + 1;
                }
                BlockPos p = at(a, h, b);
                if (!inside(p) || !this.level.getBlockState(p).isAir() || !this.level.getBlockState(p.above()).isAir()) {
                    continue;
                }
                EntityType<TempleMinion> type = switch (i % 3) {
                    case 0 -> this.v == Variant.SNOW ? KLEntities.SHINOBI.get() : KLEntities.ASHIGARU.get();
                    case 1 -> KLEntities.YUMI.get();
                    default -> this.v == Variant.SAKURA || this.v == Variant.VOLCANO ? KLEntities.ASHIGARU.get() : KLEntities.SHINOBI.get();
                };
                minion(p, type);
            }
        }

        void minion(BlockPos p, EntityType<TempleMinion> type) {
            TempleMinion m = type.create(this.level.getLevel());
            if (m == null) {
                return;
            }
            m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, this.rnd.nextFloat() * 360, 0);
            m.finalizeSpawn(this.level, this.level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null);
            m.setPersistenceRequired();
            this.level.addFreshEntityWithPassengers(m);
        }

        /**
         * A chest. Rank 0: plain (food, iron, flint, satetsu, sometimes a one-star scroll) everywhere but the top of the temples;
         * 1: a small temple's shrine; 2: the floor before the lord (scrolls of two to four stars, diamonds, tamahagane); 3: the lord's
         * hall (three to five stars, legendary cores, hihiirokane); 4: the Demon King's hall.
         */
        void chest(int a, int h, int b, int rank) {
            BlockPos p = at(a, h, b);
            if (!inside(p)) {
                return;
            }
            this.level.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, this.face.getOpposite()), 2);
            if (!(this.level.getBlockEntity(p) instanceof ChestBlockEntity c)) {
                return;
            }
            RandomSource r = RandomSource.create(p.asLong() ^ 0x5EEDL);
            switch (rank) {
                case 0, 1 -> {
                    if (r.nextFloat() < (rank == 0 ? 0.35F : 0.7F)) {
                        put(c, r, scroll(rank == 1 && r.nextFloat() < 0.35F ? 2 : 1, r));
                    }
                    put(c, r, new ItemStack(Items.FLINT, 2 + r.nextInt(4)));
                    put(c, r, new ItemStack(Items.IRON_INGOT, 1 + r.nextInt(4)));
                    put(c, r, new ItemStack(KLItems.RAW_SATETSU.get(), 1 + r.nextInt(4)));
                    if (rank == 1) {
                        put(c, r, new ItemStack(KLItems.TAMAHAGANE_INGOT.get(), 1 + r.nextInt(2)));
                        put(c, r, new ItemStack(KLItems.WHETSTONE.get(), 1 + r.nextInt(2)));
                    }
                    put(c, r, new ItemStack(Items.BREAD, 2 + r.nextInt(5)));
                    put(c, r, new ItemStack(Items.COOKED_BEEF, 1 + r.nextInt(4)));
                    if (r.nextFloat() < 0.2F) {
                        put(c, r, new ItemStack(Items.GOLDEN_APPLE));
                    }
                }
                case 2 -> {
                    for (int i = 0, n = 2 + r.nextInt(2); i < n; i++) {
                        float x = r.nextFloat();
                        put(c, r, scroll(x < 0.2F ? 4 : x < 0.6F ? 3 : 2, r));
                    }
                    put(c, r, new ItemStack(Items.DIAMOND, 2 + r.nextInt(3)));
                    put(c, r, new ItemStack(KLItems.TAMAHAGANE_INGOT.get(), 3 + r.nextInt(4)));
                    put(c, r, new ItemStack(KLItems.DIAMOND_WHETSTONE.get(), 1 + r.nextInt(2)));
                    if (r.nextFloat() < 0.35F) {
                        put(c, r, new ItemStack(KLItems.RAW_HIHIIROKANE.get(), 1 + r.nextInt(2)));
                    }
                    put(c, r, new ItemStack(Items.GOLDEN_APPLE, 2 + r.nextInt(2)));
                    put(c, r, new ItemStack(Items.GOLD_INGOT, 4 + r.nextInt(6)));
                }
                default -> {
                    for (int i = 0, n = 2 + r.nextInt(2); i < n; i++) {
                        float x = r.nextFloat();
                        put(c, r, scroll(rank >= 4 && i == 0 || x < 0.3F ? 5 : x < 0.7F ? 4 : 3, r));
                    }
                    put(c, r, new ItemStack(KLItems.LEGENDARY_CORE.get(), rank >= 4 ? 2 : 1));
                    put(c, r, new ItemStack(KLItems.HIHIIROKANE_INGOT.get(), 2 + r.nextInt(3) + (rank >= 4 ? 3 : 0)));
                    put(c, r, new ItemStack(KLItems.NETHERITE_WHETSTONE.get(), 1 + r.nextInt(2)));
                    put(c, r, new ItemStack(Items.DIAMOND, 3 + r.nextInt(5)));
                    put(c, r, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, rank >= 4 ? 2 : 1));
                    put(c, r, new ItemStack(Items.GOLDEN_APPLE, 3 + r.nextInt(3)));
                    if (rank >= 4) {
                        put(c, r, new ItemStack(Items.NETHERITE_INGOT, 1 + r.nextInt(2)));
                    }
                }
            }
        }

        static ItemStack scroll(int stars, RandomSource r) {
            return TechniqueScrollItem.of(KLItems.TECHNIQUE_SCROLL.get(), Technique.random(stars, r));
        }

        static void put(ChestBlockEntity c, RandomSource r, ItemStack s) {
            for (int tries = 0; tries < 10; tries++) {
                int slot = r.nextInt(27);
                if (c.getItem(slot).isEmpty()) {
                    c.setItem(slot, s);
                    return;
                }
            }
        }

        // ================================================================== the small temple

        void buildMini() {
            platform(MW, ML, ML + 4, 5, MTOP);
            approach(ML + 4, 3, MSTAIRS);
            // a low wall with a gate
            for (int a = -MW; a <= MW; a++) {
                for (int b = -ML; b <= ML; b++) {
                    if (Math.abs(a) != MW && Math.abs(b) != ML || b == -ML && Math.abs(a) <= 2) {
                        continue;
                    }
                    boolean post = Math.abs(b) == ML ? Math.abs(a) % 5 == 0 : Math.abs(b) % 5 == 0;
                    for (int h = 1; h <= 4; h++) {
                        set(a, h, b, post ? this.v.pillar : h == 4 ? this.v.planks : this.v.wall);
                    }
                    set(a, 5, b, this.v.roofSlab);
                }
            }
            torii(-ML - 3, 3, 7);
            for (int s : new int[] {-5, 5}) {
                lantern(s, -17);
                lantern(s, -3);
            }
            // the guardian of the land waits in the courtyard
            BossKind kind = this.v.guardians.get(this.v.guardians.size() == 1 ? 0 : this.rnd.nextInt(this.v.guardians.size()));
            altarDais(0, -9, kind);
            // the shrine: two floors, a plain chest on each
            int a0 = -9, a1 = 9, b0 = 4, b1 = 19;
            walls(a0, a1, b0, b1, 0, 6, true);
            storey(a0, a1, b0, b1, 6, 1);
            walls(a0 + 1, a1 - 1, b0 + 1, b1 - 1, 6, 5, false);
            staircase(a1 - 3, b0 + 3, 0, 6);
            roof(a0 + 1, a1 - 1, b0 + 1, b1 - 1, 12, 4);
            chest(a0 + 2, 1, b1 - 2, 0);
            chest(0, 7, b1 - 2, 1);
            hang(0, 5, 11);
            hang(0, 11, 12);
            spawner(-5, 1, 10, caged()[0]);
            decorate(-13, 13, -20, 2, 24);
            for (int i = 0; i < 5; i++) {
                BlockPos p = at(-11 + this.rnd.nextInt(23), 1, -19 + this.rnd.nextInt(20));
                if (inside(p) && this.level.getBlockState(p).isAir() && this.level.getBlockState(p.above()).isAir()) {
                    minion(p, i % 2 == 0 ? KLEntities.YUMI.get() : this.v == Variant.SNOW ? KLEntities.SHINOBI.get() : KLEntities.ASHIGARU.get());
                }
            }
        }
    }
}
