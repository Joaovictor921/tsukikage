package com.katanaslendarias.entity;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.item.BossSealItem;
import com.katanaslendarias.registry.KLEntities;
import com.katanaslendarias.registry.KLItems;
import com.katanaslendarias.world.KLWorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The end game: every time a lord falls the world remembers it, he leaves his seal behind, and whenever he rises again he is
 * one level stronger. Each level: his blows hit 30% harder, he takes 40% less of every blow, he moves a little faster, and he
 * leaves more behind when he falls.
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID)
public final class BossTiers {
    public static final String TIER = "katanaslendarias_tier";
    private static final net.minecraft.resources.ResourceLocation SPEED = KatanasLendarias.id("boss_tier_speed");

    private BossTiers() {
    }

    public static int tier(net.minecraft.world.entity.Entity e) {
        return e instanceof TempleBoss ? e.getPersistentData().getInt(TIER) : 0;
    }

    /** damage he deals, times this */
    public static float strength(int tier) {
        return 1.0F + 0.3F * tier;
    }

    /** damage he takes, divided by this */
    public static float toughness(int tier) {
        return 1.0F + 0.6F * tier;
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof TempleBoss b) || !b.kind.boss) {
            return;
        }
        CompoundTag pd = b.getPersistentData();
        if (pd.contains(TIER)) {
            return;
        }
        int t = KLWorldData.of(level).defeats(b.kind.id);
        pd.putInt(TIER, t);
        if (t <= 0) {
            return;
        }
        AttributeInstance speed = b.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(SPEED) == null) {
            speed.addPermanentModifier(new AttributeModifier(SPEED, 0.05 * Math.min(t, 6), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        Component msg = Component.translatable("katanaslendarias.msg.boss_stronger", KLEntities.boss(b.kind).getDescription(), t + 1,
            String.format("%.1f", strength(t)), String.format("%.1f", toughness(t))).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
        for (Player p : level.players()) {
            if (p.distanceToSqr(b) < 160 * 160) {
                p.displayClientMessage(msg, false);
            }
        }
        if (!net.neoforged.fml.loading.FMLEnvironment.production) {
            KatanasLendarias.LOGGER.info("KLTEST tier {} rises at level {}", b.kind.id, t);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void damage(LivingIncomingDamageEvent event) {
        int dealt = tier(event.getSource().getEntity());
        if (dealt > 0) {
            event.setAmount(event.getAmount() * strength(dealt));
        }
        int taken = tier(event.getEntity());
        if (taken > 0) {
            event.setAmount(event.getAmount() / toughness(taken));
        }
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof TempleBoss b) || !b.kind.boss || !(b.level() instanceof ServerLevel level)) {
            return;
        }
        int t = tier(b);
        int n = KLWorldData.of(level).defeated(b.kind.id);
        if (b.kind != BossKind.SHUTEN) {
            keep(b.spawnAtLocation(BossSealItem.of(KLItems.BOSS_SEAL.get(), b.kind)));
        }
        if (t > 0) {
            keep(b.spawnAtLocation(new ItemStack(KLItems.LEGENDARY_CORE.get(), Math.min(6, t))));
            keep(b.spawnAtLocation(new ItemStack(KLItems.HIHIIROKANE_INGOT.get(), Math.min(8, 1 + t))));
            ExperienceOrb.award(level, b.position(), 500 * t);
        }
        Component msg = Component.translatable("katanaslendarias.msg.boss_fallen", KLEntities.boss(b.kind).getDescription(), n)
            .withStyle(ChatFormatting.GOLD);
        for (Player p : level.players()) {
            if (p.distanceToSqr(b) < 160 * 160) {
                p.displayClientMessage(msg, false);
            }
        }
        if (!net.neoforged.fml.loading.FMLEnvironment.production) {
            KatanasLendarias.LOGGER.info("KLTEST tier {} fell at level {} (falls {})", b.kind.id, t, n);
        }
    }

    private static void keep(ItemEntity it) {
        if (it != null) {
            it.setUnlimitedLifetime();
            it.setGlowingTag(true);
        }
    }
}
