package com.katanaslendarias.combat;

import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.item.KatanaItem;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.net.PowerPayloads;
import com.katanaslendarias.registry.KLSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The third power of the four-star katanas (key M). Tenma: the Black Moon of the Demon King, a moon of darkness that pulls every
 * enemy around into it for three seconds, then bursts in black flames.
 */
public final class TenmaArts {
    public static final int KEY = 7;
    private static final String CD = "katanaslendarias_cd_tenma";
    private static final int COOLDOWN = 400;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private TenmaArts() {
    }

    /** a katana with a third power: the four-star ones */
    public static boolean holding(ServerPlayer p) {
        return p.getMainHandItem().getItem() instanceof KatanaItem k && k.theme().tier() >= 4;
    }

    public static void use(ServerPlayer p) {
        if (!(p.getMainHandItem().getItem() instanceof KatanaItem k) || p.getPersistentData().getLong("katanaslendarias_ult_until") > p.level().getGameTime()) {
            return;
        }
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        if (p.getPersistentData().getLong(CD) > now) {
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.7F);
            return;
        }
        blackMoon(p, level, k.theme());
        p.getPersistentData().putLong(CD, now + COOLDOWN);
        PacketDistributor.sendToPlayer(p, new PowerPayloads.Cooldown(KEY, COOLDOWN, COOLDOWN));
        if (!net.neoforged.fml.loading.FMLEnvironment.production) {
            KatanasLendarias.LOGGER.info("KLTEST tenma black moon");
        }
    }

    static void blackMoon(ServerPlayer p, ServerLevel level, Theme t) {
        KLPowers.play(p, KLAnimations.CLEAVE);
        Vec3 c = KLPowers.aim(p, 22);
        Vec3 core = KLUltimates.below(level, c).add(0, 2.5, 0);
        KLNetwork.fx(level, BLACK_HOLE, core, UP, 3.5F, 0, t, 64);
        KLNetwork.fx(level, TINT, core, UP, 0.25F, 0, t, 64);
        level.playSound(null, core.x, core.y, core.z, KLSounds.DREAD.get(), SoundSource.PLAYERS, 2.4F, 0.6F);
        for (int k = 0; k < 12; k++) {
            final int n = k;
            KLPowers.later(level, 4 + k * 5, () -> {
                for (LivingEntity e : KLEffects.enemiesAround(p, core, 11)) {
                    Vec3 in = core.subtract(e.position().add(0, e.getBbHeight() * 0.5, 0));
                    double d = Math.max(1, in.length());
                    Vec3 v = in.normalize().scale(Math.min(0.9, 2.2 / d + 0.15));
                    Juggle.push(e, new Vec3(v.x, v.y * 0.6 + 0.05, v.z));
                    if (n % 3 == 0) {
                        KLEffects.hurt(p, e, KLEffects.baseDamage(p) * 0.3F);
                    }
                    e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
                }
            });
        }
        KLPowers.later(level, 66, () -> {
            KLNetwork.fx(level, BLAST, core, UP, 6.0F, 1, t, 0);
            KLNetwork.fx(level, SHAKE, core, UP, 2.5F, 0, t, 0);
            KLNetwork.fx(level, FLASH, core, UP, 0.3F, 0, t, 0);
            level.playSound(null, core.x, core.y, core.z, KLSounds.BOOM_MID.get(), SoundSource.PLAYERS, 3.0F, 0.7F);
            for (LivingEntity e : KLEffects.enemiesAround(p, core, 8)) {
                KLNetwork.fx(level, DARKFIRE, e.position(), UP, e.getId(), 1.2F, t, 80);
                KLEffects.hurt(p, e, KLEffects.baseDamage(p) * 3.2F);
                e.igniteForSeconds(5);
                Vec3 out = e.position().subtract(core).multiply(1, 0, 1).normalize();
                Juggle.push(e, new Vec3(out.x * 1.2, 0.7, out.z * 1.2));
            }
        });
    }
}
