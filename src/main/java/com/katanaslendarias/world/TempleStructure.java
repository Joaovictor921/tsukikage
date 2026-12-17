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
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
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
 * The old temples, as real structures: much bigger than a chunk, built piece by piece as the chunks around them are made, and
 * found with /locate. Each one has an outer wall with a great torii, a front courtyard with watchtowers and cages of servants,
 * an inner wall with a gatehouse, a middle courtyard with ponds and two-storey halls on the sides, and at the back a pagoda of
 * three floors: servants on the first, more on the second, and the lord on the third.
 */
public class TempleStructure extends Structure {
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, KatanasLendarias.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, KatanasLendarias.MODID);

    public static final MapCodec<TempleStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
        Codec.STRING.fieldOf("variant").forGetter(s -> s.variant.name().toLowerCase(java.util.Locale.ROOT))).apply(i, TempleStructure::new));
    public static final DeferredHolder<StructureType<?>, StructureType<TempleStructure>> TYPE = TYPES.register("temple", () -> () -> CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("temple",
        () -> (StructurePieceType.ContextlessType) Piece::new);

    /** half the width and half the length of the temple */
    static final int W = 30, L = 46, TOP = 34, DOWN = 12;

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

    public TempleStructure(StructureSettings settings, String variant) {
        super(settings);
        this.variant = Variant.of(variant);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int cx = cp.getMiddleBlockX(), cz = cp.getMiddleBlockZ();
        int[] hs = new int[9];
        int k = 0, wet = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int x = cx + dx * W, z = cz + dz * W;
                int top = ctx.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
                int floor = ctx.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
                wet += top - floor > 2 ? 1 : 0;
                hs[k++] = top;
            }
        }
        java.util.Arrays.sort(hs);
        // the Demon King's temple is the only one of its kind: it is built wherever its ring puts it; the others want dry, fairly even land
        if (this.variant != Variant.DEMON && (wet > 1 || hs[7] - hs[1] > 18)) {
            return Optional.empty();
        }
        BlockPos base = new BlockPos(cx, hs[4], cz);
        Direction face = Direction.Plane.HORIZONTAL.getRandomDirection(ctx.random());
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(base, b -> b.addPiece(new Piece(this.variant, base, face, seed))));
    }

    // ================================================================== the piece

    public static class Piece extends StructurePiece {
        final Variant v;
        final BlockPos base;
        final Direction face;
        final long seed;

        Piece(Variant v, BlockPos base, Direction face, long seed) {
            super(PIECE.get(), 0, box(base, face));
            this.v = v;
            this.base = base;
            this.face = face;
            this.seed = seed;
        }

        public Piece(CompoundTag tag) {
            super(PIECE.get(), tag);
            this.v = Variant.of(tag.getString("Variant"));
            this.base = BlockPos.of(tag.getLong("Base"));
            this.face = Direction.from2DDataValue(tag.getInt("Face"));
            this.seed = tag.getLong("Seed");
        }

        private static BoundingBox box(BlockPos base, Direction face) {
            BlockPos a = at(base, face, -W - 3, -DOWN, -L - 3), b = at(base, face, W + 3, TOP, L + 3);
            return BoundingBox.fromCorners(a, b);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            tag.putString("Variant", this.v.name());
            tag.putLong("Base", this.base.asLong());
            tag.putInt("Face", this.face.get2DDataValue());
            tag.putLong("Seed", this.seed);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource random, BoundingBox chunk, ChunkPos cp, BlockPos pivot) {
            // every chunk builds the same temple from the same seed, and keeps only the blocks that fall inside it
            new Builder(level, chunk, this.base, this.face, this.v, RandomSource.create(this.seed)).build();
        }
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

        Builder(WorldGenLevel level, BoundingBox chunk, BlockPos base, Direction face, Variant v, RandomSource rnd) {
            this.level = level;
            this.chunk = chunk;
            this.base = base;
            this.face = face;
            this.v = v;
            this.rnd = rnd;
        }

        BlockPos at(int a, int h, int b) {
            return TempleStructure.at(this.base, this.face, a, h, b);
        }

        boolean inside(BlockPos p) {
            return this.chunk.isInside(p);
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

        /** stairs that face toward local direction (da, db) */
        BlockState stairs(Block block, int da, int db, boolean upside) {
            Direction right = this.face.getClockWise();
            Direction d = da > 0 ? right : da < 0 ? right.getOpposite() : db > 0 ? this.face.getOpposite() : this.face;
            BlockState s = block.defaultBlockState().setValue(StairBlock.FACING, d);
            return upside ? s.setValue(StairBlock.HALF, Half.TOP) : s;
        }

        void build() {
            platform();
            outerWall();
            frontCourt();
            innerWall();
            middleCourt();
            for (int s : new int[] {-1, 1}) {
                tower(s * 25, -41);
                tower(s * 25, 41);
                sideHall(s);
            }
            pagoda();
            keepers();
        }

        // ------------------------------------------------------------------ ground

        void platform() {
            for (int a = -W; a <= W; a++) {
                for (int b = -L; b <= L; b++) {
                    BlockPos p = at(a, 0, b);
                    if (p.getX() < this.chunk.minX() || p.getX() > this.chunk.maxX() || p.getZ() < this.chunk.minZ() || p.getZ() > this.chunk.maxZ()) {
                        continue;
                    }
                    boolean building = b >= 11 && Math.abs(a) <= 17;
                    BlockState top = building ? floor() : Math.abs(a) <= 2 ? this.v.path.defaultBlockState() : this.v.ground.defaultBlockState();
                    set(a, 0, b, top);
                    for (int d = 1; d <= DOWN; d++) {
                        BlockPos q = p.below(d);
                        BlockState s = this.level.getBlockState(q);
                        if (!s.canBeReplaced() && this.level.getFluidState(q).isEmpty() && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS)) {
                            break;
                        }
                        this.level.setBlock(q, (this.v == Variant.DEMON ? Blocks.BLACKSTONE : Blocks.COBBLESTONE).defaultBlockState(), 2);
                    }
                    for (int h = 1; h <= TOP; h++) {
                        BlockPos q = p.above(h);
                        if (!this.level.getBlockState(q).isAir()) {
                            this.level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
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
                    boolean gate = b == -L && Math.abs(a) <= 3;
                    if (gate) {
                        continue;
                    }
                    boolean post = Math.abs(b) == L ? Math.abs(a) % 5 == 0 : Math.abs(b) % 5 == 0;
                    for (int h = 1; h <= 6; h++) {
                        set(a, h, b, post ? this.v.pillar : h == 1 ? this.v.floor : h == 6 ? this.v.planks : this.v.wall);
                    }
                    set(a, 7, b, this.v.roof);
                    set(a, 8, b, this.v.roofSlab);
                }
            }
            // the great torii in front of the gate
            for (int h = 1; h <= 11; h++) {
                set(-5, h, -L - 2, this.v.pillar);
                set(5, h, -L - 2, this.v.pillar);
            }
            for (int a = -7; a <= 7; a++) {
                set(a, 12, -L - 2, this.v.accent);
                set(a, 13, -L - 2, this.v.roofSlab);
                if (Math.abs(a) <= 5) {
                    set(a, 9, -L - 2, this.v.planks);
                }
            }
            set(0, 10, -L - 2, this.v.planks);
            set(0, 11, -L - 2, this.v.planks);
            // a roof over the gate in the wall
            for (int a = -5; a <= 5; a++) {
                for (int b = -L - 1; b <= -L + 1; b++) {
                    set(a, 8, b, this.v.roof);
                    set(a, 9, b, Math.abs(a) == 5 ? this.v.roofSlab.defaultBlockState() : this.v.roof.defaultBlockState());
                }
            }
            for (int s : new int[] {-4, 4}) {
                for (int h = 1; h <= 7; h++) {
                    set(s, h, -L, this.v.pillar);
                }
                hang(s - Integer.signum(s), 6, -L);
            }
        }

        void innerWall() {
            int b = -14;
            for (int a = -W + 1; a < W; a++) {
                boolean gate = Math.abs(a) <= 3;
                for (int h = 1; h <= 6; h++) {
                    if (!gate || h > 5) {
                        set(a, h, b, Math.abs(a) % 6 == 0 ? this.v.pillar : h == 1 ? this.v.floor : this.v.wall);
                    }
                }
                set(a, 7, b, this.v.roofSlab);
            }
            // the gatehouse: two floors over the gate, a roof on top
            for (int a = -6; a <= 6; a++) {
                for (int bb = b - 3; bb <= b + 3; bb++) {
                    boolean edge = Math.abs(a) == 6 || Math.abs(bb - b) == 3;
                    set(a, 6, bb, this.v.planks);
                    for (int h = 7; h <= 10; h++) {
                        set(a, h, bb, edge ? (Math.abs(a) == 6 && Math.abs(bb - b) == 3 ? this.v.pillar.defaultBlockState()
                            : h == 9 && (a + bb) % 2 == 0 ? Blocks.AIR.defaultBlockState() : this.v.wall.defaultBlockState()) : Blocks.AIR.defaultBlockState());
                    }
                }
            }
            roof(-6, 6, b - 3, b + 3, 11, 3);
            for (int s : new int[] {-4, 4}) {
                for (int h = 1; h <= 5; h++) {
                    set(s, h, b - 3, this.v.pillar);
                    set(s, h, b + 3, this.v.pillar);
                }
            }
            hang(0, 5, b);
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
                        set(a, y + k, b, edge ? this.v.roofSlab.defaultBlockState()
                            : this.v.roof.defaultBlockState());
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
            for (int b = -42; b <= -17; b += 5) {
                for (int s : new int[] {-6, 6}) {
                    lantern(s, b);
                }
            }
            altarDais(0, -28, this.v.guardians.get(0));
            if (this.v.guardians.size() >= 4) {
                altarDais(-13, -32, this.v.guardians.get(2));
                altarDais(13, -32, this.v.guardians.get(3));
            }
            for (int s : new int[] {-1, 1}) {
                cage(s * 20, -36, s < 0 ? 0 : 1);
                chest(s * 26, 1, -20, 1);
            }
            decorate(-28, 28, -45, -16, 60);
        }

        void middleCourt() {
            for (int s : new int[] {-1, 1}) {
                // a pond on each side of the path, with a stone rim
                for (int a = 6; a <= 14; a++) {
                    for (int b = -8; b <= 4; b++) {
                        boolean rim = a == 6 || a == 14 || b == -8 || b == 4;
                        set(s * a, 0, b, rim ? this.v.path : this.v.pond);
                        if (!rim) {
                            set(s * a, -1, b, this.v.pond == Blocks.LAVA ? Blocks.MAGMA_BLOCK : Blocks.CLAY);
                        }
                    }
                }
                lantern(s * 4, -10);
                lantern(s * 4, 8);
            }
            if (this.v.guardians.size() > 1) {
                altarDais(0, -2, this.v.guardians.get(1));
            } else {
                lantern(0, -2);
            }
            decorate(-16, 16, -12, 9, 30);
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
            for (int da = -2; da <= 2; da++) {
                for (int db = -2; db <= 2; db++) {
                    set(a + da, 1, b + db, Math.abs(da) == 2 || Math.abs(db) == 2 ? stairs(this.v.roofStairs, -Integer.signum(da) * (Math.abs(da) == 2 ? 1 : 0),
                        -Integer.signum(db) * (Math.abs(db) == 2 && Math.abs(da) < 2 ? 1 : 0), false) : this.v.path.defaultBlockState());
                }
            }
            BlockPos p = at(a, 2, b);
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

        void cage(int a, int b, int which) {
            EntityType<?>[] caged = switch (this.v) {
                case SAKURA, VOLCANO -> new EntityType<?>[] {KLEntities.ASHIGARU.get(), KLEntities.YUMI.get()};
                case SNOW, DRAGON -> new EntityType<?>[] {KLEntities.SHINOBI.get(), KLEntities.YUMI.get()};
                case BAMBOO -> new EntityType<?>[] {KLEntities.SHINOBI.get(), KLEntities.SHINOBI.get()};
                case DEMON -> new EntityType<?>[] {KLEntities.SHINOBI.get(), KLEntities.ASHIGARU.get()};
            };
            spawner(a, 1, b, caged[which]);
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
                    case VOLCANO -> this.rnd.nextBoolean() ? Blocks.FIRE.defaultBlockState() : Blocks.DEAD_BUSH.defaultBlockState();
                    case DEMON -> this.rnd.nextBoolean() ? Blocks.SOUL_FIRE.defaultBlockState() : Blocks.CRIMSON_ROOTS.defaultBlockState();
                };
                BlockPos p = at(a, 1, b);
                if (inside(p) && this.level.getBlockState(p).isAir() && s.canSurvive(this.level, p)) {
                    this.level.setBlock(p, s, 2);
                }
            }
        }

        // ------------------------------------------------------------------ buildings

        /** walls of one floor: pillars every three blocks, windows, a door in front if asked */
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

        /** a straight staircase climbing along b, and the hole above it */
        void staircase(int a, int b0, int y0, int rise) {
            for (int i = 0; i < rise; i++) {
                for (int da = 0; da <= 1; da++) {
                    set(a + da, y0 + 1 + i, b0 + i, stairs(this.v.woodStairs, 0, -1, false));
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
                chest(a + 1, 11, b + 1, 1);
            }
        }

        void sideHall(int s) {
            int a0 = s < 0 ? -28 : 17, a1 = s < 0 ? -17 : 28, b0 = -9, b1 = 8;
            walls(a0, a1, b0, b1, 0, 6, false);
            // its door faces the path
            int da = s < 0 ? a1 : a0;
            for (int y = 1; y <= 4; y++) {
                for (int b = -1; b <= 1; b++) {
                    set(da, y, b, Blocks.AIR);
                }
            }
            storey(a0, a1, b0, b1, 6, 1);
            walls(a0 + 1, a1 - 1, b0 + 1, b1 - 1, 6, 5, false);
            staircase(s < 0 ? a0 + 2 : a1 - 3, b0 + 2, 0, 6);
            roof(a0 + 1, a1 - 1, b0 + 1, b1 - 1, 12, 3);
            chest(s < 0 ? a0 + 2 : a1 - 2, 1, b1 - 2, 1);
            chest(s < 0 ? a0 + 3 : a1 - 3, 7, b1 - 2, 2);
            spawner((a0 + a1) / 2, 1, 0, s < 0 ? KLEntities.YUMI.get() : KLEntities.ASHIGARU.get());
            hang((a0 + a1) / 2, 5, -4);
            hang((a0 + a1) / 2, 11, 4);
        }

        /** the pagoda: three floors, each smaller than the one below, the lord on the top floor */
        void pagoda() {
            int[][] fl = {{-16, 16, 12, 44}, {-13, 13, 15, 41}, {-10, 10, 18, 38}};
            int fh = 7;
            for (int f = 0; f < 3; f++) {
                int[] q = fl[f];
                int y0 = f * fh;
                walls(q[0], q[1], q[2], q[3], y0, fh, f == 0);
                // the ceiling of this floor is the floor of the next, roof tiles around it
                if (f < 2) {
                    int[] n = fl[f + 1];
                    for (int a = q[0] - 2; a <= q[1] + 2; a++) {
                        for (int b = q[2] - 2; b <= q[3] + 2; b++) {
                            boolean upper = a >= n[0] && a <= n[1] && b >= n[2] && b <= n[3];
                            boolean inner = a > q[0] && a < q[1] && b > q[2] && b < q[3];
                            boolean eave = a == q[0] - 2 || a == q[1] + 2 || b == q[2] - 2 || b == q[3] + 2;
                            set(a, y0 + fh, b, upper || inner && f == 0 && !(a >= n[0] - 1 && a <= n[1] + 1 && b >= n[2] - 1 && b <= n[3] + 1) ? this.v.planks.defaultBlockState()
                                : eave ? this.v.roofSlab.defaultBlockState() : this.v.roof.defaultBlockState());
                        }
                    }
                }
                // pillars inside, lanterns hanging from the ceiling
                for (int a = q[0] + 4; a <= q[1] - 4; a += 6) {
                    for (int b = q[2] + 4; b <= q[3] - 4; b += 6) {
                        if (Math.abs(a) <= 2) {
                            continue;
                        }
                        for (int h = 1; h < fh; h++) {
                            set(a, y0 + h, b, this.v.pillar);
                        }
                        hang(a + 1, y0 + fh - 1, b);
                    }
                }
            }
            // stairs: first floor to second on the right, second to third on the left
            staircase(10, 26, 0, fh);
            staircase(-9, 22, fh, fh);
            roof(fl[2][0], fl[2][1], fl[2][2], fl[2][3], 3 * fh, 5);
            for (int h = 3 * fh + 7; h <= 3 * fh + 9; h++) {
                set(0, h, (fl[2][2] + fl[2][3]) / 2, h == 3 * fh + 9 ? this.v.accent : this.v.pillar);
            }
            // first floor: chests by the walls; second floor: a chest and a cage of servants
            chest(-14, 1, 40, 2);
            chest(14, 1, 40, 2);
            chest(-11, fh + 1, 38, 2);
            if (this.v.guardians.size() >= 5) {
                // the last guardian waits on the second floor, in front of the stairs to the lord
                BlockPos g = at(0, fh + 1, 24);
                if (inside(g)) {
                    guardian(g, this.v.guardians.get(4));
                }
            }
            spawner(0, fh + 1, 34, this.v == Variant.SNOW ? KLEntities.SHINOBI.get() : KLEntities.ASHIGARU.get());
            // third floor: the lord's dais, the altar on it, two chests of the best kind
            int y = 2 * fh;
            for (int a = -3; a <= 3; a++) {
                for (int b = 31; b <= 36; b++) {
                    set(a, y + 1, b, Math.abs(a) == 3 || b == 31 ? stairs(this.v.roofStairs, a == 3 ? -1 : a == -3 ? 1 : 0, b == 31 && Math.abs(a) < 3 ? -1 : 0, false)
                        : this.v.floor.defaultBlockState());
                }
            }
            BlockPos altar = at(0, y + 2, 34);
            if (inside(altar)) {
                SealedAltarBlock.place(this.level, altar, this.v.lord);
            }
            chest(-7, y + 1, 35, this.v == Variant.DEMON ? 3 : 2);
            chest(7, y + 1, 35, this.v == Variant.DEMON ? 3 : 2);
            for (int s : new int[] {-1, 1}) {
                for (int h = 1; h <= 4; h++) {
                    set(s * 5, y + h, 36, h == 4 ? this.v.accent : this.v.pillar);
                }
            }
        }

        // ------------------------------------------------------------------ living things and treasure

        void keepers() {
            int n = this.v == Variant.DEMON ? 34 : 14;
            for (int i = 0; i < n; i++) {
                // half in the courtyards, the rest on the first two floors of the pagoda
                int a, h, b;
                if (i % 2 == 0) {
                    a = -24 + this.rnd.nextInt(49);
                    b = -44 + this.rnd.nextInt(52);
                    h = 1;
                } else {
                    boolean second = i % 4 == 3;
                    a = (second ? -10 : -13) + this.rnd.nextInt(second ? 21 : 27);
                    b = (second ? 18 : 15) + this.rnd.nextInt(second ? 20 : 26);
                    h = second ? 8 : 1;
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
                TempleMinion m = type.create(this.level.getLevel());
                if (m == null) {
                    continue;
                }
                m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, this.rnd.nextFloat() * 360, 0);
                m.finalizeSpawn(this.level, this.level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null);
                m.setPersistenceRequired();
                this.level.addFreshEntityWithPassengers(m);
            }
        }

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
            int scrolls = 1 + r.nextInt(rank == 1 ? 1 : 2);
            for (int i = 0; i < scrolls; i++) {
                float x = r.nextFloat();
                int stars = rank == 3 ? (x < 0.4F ? 4 : 3) : rank == 2 ? (x < 0.25F ? 3 : 2) : (x < 0.3F ? 2 : 1);
                c.setItem(r.nextInt(27), TechniqueScrollItem.of(KLItems.TECHNIQUE_SCROLL.get(), Technique.random(stars, r)));
            }
            put(c, r, new ItemStack(KLItems.WHETSTONE.get(), 1 + r.nextInt(3)));
            if (rank >= 2) {
                put(c, r, new ItemStack(KLItems.DIAMOND_WHETSTONE.get(), 1 + r.nextInt(2)));
                put(c, r, new ItemStack(Items.DIAMOND, 1 + r.nextInt(3)));
            }
            if (rank >= 3) {
                put(c, r, new ItemStack(KLItems.NETHERITE_WHETSTONE.get()));
                put(c, r, new ItemStack(KLItems.LEGENDARY_CORE.get()));
                put(c, r, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE));
            }
            put(c, r, new ItemStack(Items.GOLD_INGOT, 2 + r.nextInt(6)));
            put(c, r, new ItemStack(Items.GOLDEN_APPLE, 1 + r.nextInt(rank + 1)));
            put(c, r, new ItemStack(Items.COOKED_BEEF, 4 + r.nextInt(8)));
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
    }
}
