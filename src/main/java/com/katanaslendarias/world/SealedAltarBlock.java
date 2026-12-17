package com.katanaslendarias.world;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.BossKind;
import com.katanaslendarias.entity.TempleBoss;
import com.katanaslendarias.registry.KLSounds;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/**
 * The sealed altar of an old temple. It cannot be broken; when a player comes near, the seal breaks, the altar goes dark and its
 * lord or guardian rises in front of it.
 */
public class SealedAltarBlock extends BaseEntityBlock {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KatanasLendarias.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KatanasLendarias.MODID);
    public static final DeferredBlock<SealedAltarBlock> ALTAR = BLOCKS.register("sealed_altar", () -> new SealedAltarBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).noLootTable().lightLevel(s -> 9).sound(SoundType.DEEPSLATE_TILES)));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Entity>> ALTAR_ENTITY = BLOCK_ENTITIES.register("sealed_altar",
        () -> BlockEntityType.Builder.of(Entity::new, ALTAR.get()).build(null));
    public static final MapCodec<SealedAltarBlock> CODEC = simpleCodec(SealedAltarBlock::new);

    public SealedAltarBlock(BlockBehaviour.Properties p) {
        super(p);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ALTAR_ENTITY.get(), Entity::tick);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rnd) {
        if (rnd.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.2 + rnd.nextDouble() * 0.6, pos.getY() + 1.05, pos.getZ() + 0.2 + rnd.nextDouble() * 0.6, 0,
                0.02, 0);
        }
        if (rnd.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.6, pos.getZ() + 0.5, rnd.nextGaussian() * 0.6, -0.4, rnd.nextGaussian() * 0.6);
        }
    }

    /** places an altar that wakes this lord or guardian */
    public static void place(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BossKind kind) {
        level.setBlock(pos, ALTAR.get().defaultBlockState(), 2);
        if (level.getBlockEntity(pos) instanceof Entity e) {
            e.kind = kind;
        }
    }

    public static class Entity extends BlockEntity {
        BossKind kind = BossKind.KAGEMARU;

        public Entity(BlockPos pos, BlockState state) {
            super(ALTAR_ENTITY.get(), pos, state);
        }

        public static void tick(Level level, BlockPos pos, BlockState state, Entity e) {
            if (level.getGameTime() % 10 != 0 || !(level instanceof ServerLevel sl)) {
                return;
            }
            double r = e.kind.boss ? 11 : 8;
            AABB box = new AABB(pos).inflate(r, 6, r);
            if (e.kind == BossKind.SHUTEN && KLWorldData.of(sl).shuten() == KLWorldData.Shuten.AWAKE) {
                // the Demon King already walks the world: his altar waits
                return;
            }
            for (Player p : sl.getEntitiesOfClass(Player.class, box, p -> !p.isSpectator() && !p.isCreative() && p.isAlive())) {
                // the seal breaks: the altar goes dark and its keeper rises
                sl.setBlock(pos, Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState(), 3);
                Vec3 at = Vec3.atBottomCenterOf(pos.above());
                sl.playSound(null, pos, KLSounds.SHATTER.get(), SoundSource.HOSTILE, 3.0F, 0.6F);
                TempleBoss.ritual(sl, at, e.kind, false);
                return;
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putString("Kind", this.kind.id);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            this.kind = BossKind.byId(tag.getString("Kind"));
        }
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }
}
