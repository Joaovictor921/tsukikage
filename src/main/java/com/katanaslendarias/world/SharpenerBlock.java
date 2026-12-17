package com.katanaslendarias.world;

import com.katanaslendarias.item.WandererKatanaItem;
import com.katanaslendarias.registry.KLItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A sharpener for the Wanderer's Katana: right-click it with the katana in hand and a piece of its material in the bag, and the
 * edge goes one level up. Each sharpener takes the edge five levels further than the one before, from 10 damage up to 50:
 * stone (flint), iron (iron ingot), tamahagane (tamahagane ingot), diamond (diamond) and hihiirokane (hihiirokane ingot).
 */
public class SharpenerBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<SharpenerBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.INT.fieldOf("tier").forGetter(b -> b.tier),
        propertiesCodec()).apply(i, SharpenerBlock::new));
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 14, 15);

    /** 1 stone ... 5 hihiirokane */
    public final int tier;

    public SharpenerBlock(int tier, Properties p) {
        super(p);
        this.tier = tier;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    /** what each sharpening costs */
    public static Item material(int tier) {
        return switch (tier) {
            case 1 -> Items.FLINT;
            case 2 -> Items.IRON_INGOT;
            case 3 -> KLItems.TAMAHAGANE_INGOT.get();
            case 4 -> Items.DIAMOND;
            default -> KLItems.HIHIIROKANE_INGOT.get();
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof WandererKatanaItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level instanceof ServerLevel sl)) {
            return ItemInteractionResult.SUCCESS;
        }
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            return ItemInteractionResult.CONSUME;
        }
        int lv = WandererKatanaItem.sharpness(stack);
        int need = WandererKatanaItem.stoneFor(lv);
        if (need == 0) {
            player.displayClientMessage(Component.translatable("katanaslendarias.msg.sharp_max").withStyle(ChatFormatting.GOLD), true);
            return ItemInteractionResult.CONSUME;
        }
        if (need != this.tier) {
            player.displayClientMessage(Component.translatable(need > this.tier ? "katanaslendarias.msg.sharp_too_weak" : "katanaslendarias.msg.sharp_too_soon",
                WandererKatanaItem.sharpenerName(need)).withStyle(ChatFormatting.GRAY), true);
            sl.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F, 0.6F);
            return ItemInteractionResult.CONSUME;
        }
        Item cost = material(this.tier);
        if (!player.getAbilities().instabuild) {
            int slot = -1;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                if (player.getInventory().getItem(i).is(cost)) {
                    slot = i;
                    break;
                }
            }
            if (slot < 0) {
                player.displayClientMessage(Component.translatable("katanaslendarias.msg.sharp_needs", cost.getDescription()).withStyle(ChatFormatting.GRAY), true);
                return ItemInteractionResult.CONSUME;
            }
            player.getInventory().getItem(slot).shrink(1);
        }
        WandererKatanaItem.sharpen(stack, lv + 1);
        player.getCooldowns().addCooldown(stack.getItem(), 12);
        sl.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 0.9F + this.tier * 0.08F);
        sl.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.25F, 1.8F);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 14, 0.25, 0.15, 0.25, 0.15);
        sl.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.3);
        player.swing(hand, true);
        player.displayClientMessage(Component.translatable("katanaslendarias.msg.sharpened", lv + 1, WandererKatanaItem.MAX_SHARPNESS,
            (int) (WandererKatanaItem.BASE_DAMAGE + WandererKatanaItem.bonus(lv + 1))).withStyle(ChatFormatting.WHITE), true);
        return ItemInteractionResult.CONSUME;
    }
}
