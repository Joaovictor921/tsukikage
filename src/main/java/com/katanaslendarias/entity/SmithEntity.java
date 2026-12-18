package com.katanaslendarias.entity;

import com.katanaslendarias.item.Technique;
import com.katanaslendarias.item.TechniqueScrollItem;
import com.katanaslendarias.item.WandererKatanaItem;
import com.katanaslendarias.registry.KLBlocks;
import com.katanaslendarias.registry.KLItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The smith of the Japanese villages. He trades what a forge makes (tamahagane, whetstones, sharpeners, a katana and the odd
 * scroll) and, given emeralds, sharpens the Wanderer's Katana himself, up to twenty sharpenings: the last five only the
 * hihiirokane sharpener can give.
 */
public class SmithEntity extends AbstractVillager {
    public static final int MAX_EDGE = 20;

    public SmithEntity(EntityType<? extends SmithEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.5);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.3));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            this.level().addFreshEntity(new net.minecraft.world.entity.ExperienceOrb(this.level(), this.getX(), this.getY() + 0.5, this.getZ(), 3 + this.random.nextInt(4)));
        }
    }

    private static MerchantOffer offer(ItemCost cost, ItemStack result, int uses) {
        return new MerchantOffer(cost, result, uses, 4, 0.05F);
    }

    private static MerchantOffer offer(ItemCost cost, ItemCost cost2, ItemStack result, int uses) {
        return new MerchantOffer(cost, java.util.Optional.of(cost2), result, uses, 4, 0.05F);
    }

    @Override
    protected void updateTrades() {
        MerchantOffers o = this.getOffers();
        o.add(offer(new ItemCost(KLItems.RAW_SATETSU.get(), 6), new ItemStack(Items.EMERALD), 16));
        o.add(offer(new ItemCost(Items.COAL, 12), new ItemStack(Items.EMERALD), 16));
        o.add(offer(new ItemCost(Items.EMERALD, 5), new ItemStack(KLItems.TAMAHAGANE_INGOT.get(), 2), 12));
        o.add(offer(new ItemCost(Items.EMERALD, 4), new ItemStack(KLItems.WHETSTONE.get(), 2), 12));
        o.add(offer(new ItemCost(Items.EMERALD, 8), new ItemCost(Items.IRON_INGOT, 2), new ItemStack(KLItems.HAGANE_KATANA.get()), 4));
        o.add(offer(new ItemCost(Items.EMERALD, 8), new ItemStack(KLBlocks.STONE_SHARPENER_ITEM.get()), 4));
        o.add(offer(new ItemCost(Items.EMERALD, 18), new ItemCost(KLItems.TAMAHAGANE_INGOT.get(), 2), new ItemStack(KLBlocks.IRON_SHARPENER_ITEM.get()), 3));
        o.add(offer(new ItemCost(Items.EMERALD, 24), new ItemCost(Items.DIAMOND, 2), new ItemStack(KLItems.DIAMOND_WHETSTONE.get()), 3));
        o.add(offer(new ItemCost(Items.EMERALD, 20), TechniqueScrollItem.of(KLItems.TECHNIQUE_SCROLL.get(), Technique.random(this.random.nextFloat() < 0.6F ? 1 : 2, this.random)), 2));
        o.add(offer(new ItemCost(Items.EMERALD, 40), TechniqueScrollItem.of(KLItems.TECHNIQUE_SCROLL.get(), Technique.random(3, this.random)), 1));
    }

    /** emeralds he asks to take the edge from this level to the next */
    public static int price(int level) {
        return 3 + level / 2;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof WandererKatanaItem && this.isAlive() && !this.isTrading()) {
            if (this.level().isClientSide) {
                return InteractionResult.SUCCESS;
            }
            sharpen(player, held);
            return InteractionResult.CONSUME;
        }
        if (this.isAlive() && !this.isTrading() && !this.isBaby()) {
            if (!this.level().isClientSide && !this.getOffers().isEmpty()) {
                this.setTradingPlayer(player);
                this.openTradingScreen(player, this.getDisplayName(), 1);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    /** the smith sharpens the Wanderer's Katana for emeralds */
    public boolean sharpen(Player player, ItemStack katana) {
        int lv = WandererKatanaItem.sharpness(katana);
        if (lv >= MAX_EDGE) {
            player.displayClientMessage(Component.translatable("katanaslendarias.msg.smith_max").withStyle(ChatFormatting.GOLD), true);
            return false;
        }
        int price = price(lv);
        if (!player.getAbilities().instabuild) {
            int have = 0;
            for (ItemStack s : player.getInventory().items) {
                have += s.is(Items.EMERALD) ? s.getCount() : 0;
            }
            if (have < price) {
                player.displayClientMessage(Component.translatable("katanaslendarias.msg.smith_price", price).withStyle(ChatFormatting.GRAY), true);
                return false;
            }
            int left = price;
            for (ItemStack s : player.getInventory().items) {
                if (left > 0 && s.is(Items.EMERALD)) {
                    int take = Math.min(left, s.getCount());
                    s.shrink(take);
                    left -= take;
                }
            }
        }
        WandererKatanaItem.sharpen(katana, lv + 1);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GRINDSTONE_USE, SoundSource.NEUTRAL, 1.0F, 0.9F);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 0.4F, 1.5F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.2, this.getZ(), 12, 0.3, 0.2, 0.3, 0.2);
        }
        this.swing(InteractionHand.MAIN_HAND);
        player.displayClientMessage(Component.translatable("katanaslendarias.msg.smith_done", lv + 1, (int) (WandererKatanaItem.BASE_DAMAGE + WandererKatanaItem.bonus(lv + 1)), price)
            .withStyle(ChatFormatting.WHITE), true);
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return this.isTrading() ? SoundEvents.VILLAGER_TRADE : SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }
}
