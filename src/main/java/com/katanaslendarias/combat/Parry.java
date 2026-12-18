package com.katanaslendarias.combat;

import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.item.KatanaItem;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.registry.KLSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The perfect parry: press the guard of Epic Fight a moment before a blow lands (within six ticks) with a katana in hand and the
 * blow is turned aside. The attacker is left open for two seconds and the samurai answers at once with an iai cut. Pressing the
 * guard too early or too late costs a second before the next parry can come.
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID)
public final class Parry {
    /** when the guard was pressed, and until when a missed press keeps the next one from counting */
    private static final String AT = "katanaslendarias_parry_at", LOCK = "katanaslendarias_parry_lock";
    static final int WINDOW = 6, MISS_LOCK = 20, OPEN = 40;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private Parry() {
    }

    /** the guard key went down (sent by the client) */
    public static void press(ServerPlayer p) {
        CompoundTag pd = p.getPersistentData();
        long now = p.level().getGameTime();
        if (pd.getLong(LOCK) > now || !(p.getMainHandItem().getItem() instanceof KatanaItem)) {
            return;
        }
        pd.putLong(AT, now);
        pd.putLong(LOCK, now + MISS_LOCK);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void blow(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(p.getMainHandItem().getItem() instanceof KatanaItem k)
            || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !(event.getSource().getEntity() instanceof LivingEntity a) || a == p) {
            return;
        }
        CompoundTag pd = p.getPersistentData();
        long now = p.level().getGameTime();
        if (now - pd.getLong(AT) > com.katanaslendarias.skill.SamuraiSkills.parryWindow(p) || pd.getLong(AT) == 0) {
            return;
        }
        // only what comes from in front can be parried
        Vec3 to = a.position().subtract(p.position()).multiply(1, 0, 1).normalize();
        if (to.dot(KLEffects.forward(p).multiply(1, 0, 1).normalize()) < 0.2) {
            return;
        }
        event.setCanceled(true);
        pd.putLong(AT, 0);
        pd.putLong(LOCK, now + 8);
        counter(p, a, k.theme());
    }

    static void counter(ServerPlayer p, LivingEntity a, Theme t) {
        ServerLevel level = p.serverLevel();
        Vec3 c = p.position().add(0, 1.2, 0).add(KLEffects.forward(p).scale(0.8));
        KLNetwork.fx(level, SPARKS, c, KLEffects.forward(p), 40, 0.8F, t, 14);
        KLNetwork.fx(level, FLASH, c, UP, 0.35F, 0, t, 0);
        KLNetwork.fx(level, SHAKE, c, UP, 1.0F, 0, t, 0);
        KLNetwork.fx(level, RING, c, KLEffects.forward(p), 2.5F, 0, t, 8);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.9F, 1.8F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.4F, 0.6F);
        level.playSound(null, c.x, c.y, c.z, KLSounds.SWORD_HIT.get(), SoundSource.PLAYERS, 1.4F, 1.3F);
        p.displayClientMessage(Component.translatable("katanaslendarias.msg.parry").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        p.getPersistentData().putLong(KLPowers.IFRAME, level.getGameTime() + 12);
        // the attacker is left open: it cannot act for two seconds
        Juggle.catchIt(a, p, OPEN);
        KLPowers.play(p, KLAnimations.IAI);
        KLPowers.later(level, 4, () -> {
            if (!p.isAlive() || !a.isAlive()) {
                return;
            }
            Vec3 m = a.position().add(0, a.getBbHeight() * 0.55, 0);
            KLNetwork.fx(level, CUT_X, m, KLEffects.forward(p), 2.2F, 0, t, 14);
            KLNetwork.fx(level, STREAK, p.position().add(0, 1.1, 0), m, 0.25F, 0, t, 8);
            level.playSound(null, m.x, m.y, m.z, KLSounds.CUT_GIANT.get(), SoundSource.PLAYERS, 1.4F, 1.4F);
            KLEffects.hurt(p, a, KLEffects.baseDamage(p) * 2.5F);
        });
        if (!net.neoforged.fml.loading.FMLEnvironment.production) {
            KatanasLendarias.LOGGER.info("KLTEST parry by {} against {}", p.getName().getString(), a.getType().getDescriptionId());
        }
    }
}
