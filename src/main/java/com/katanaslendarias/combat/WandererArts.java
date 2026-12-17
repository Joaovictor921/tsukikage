package com.katanaslendarias.combat;

import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.FallingBladeEntity;
import com.katanaslendarias.item.Technique;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.item.WandererKatanaItem;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.net.PowerPayloads;
import com.katanaslendarias.registry.KLSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import yesman.epicfight.gameasset.Animations;

/**
 * The four slots of the Wanderer's Katana and the techniques added in 2.1.0. Keys: B basic, N and M intermediate, V ultimate.
 * The ultimate also needs the full ultimate charge, like the ultimates of the other katanas.
 */
public final class WandererArts {
    /** the request slots (from the keys) and the cooldown slots they use */
    public static final int KEY_B = 1, KEY_N = 2, KEY_M = 7, KEY_V = 8;
    private static final String CD = "katanaslendarias_cd_";
    private static final int ULT_COOLDOWN = 200;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private WandererArts() {
    }

    /** the slot of the katana a key uses, or -1 */
    static int slotOf(int key) {
        return switch (key) {
            case KEY_B -> Technique.BASIC;
            case KEY_N -> Technique.MID_A;
            case KEY_M -> Technique.MID_B;
            case KEY_V -> Technique.ULT;
            default -> -1;
        };
    }

    public static boolean holding(ServerPlayer p) {
        return p.getMainHandItem().getItem() instanceof WandererKatanaItem;
    }

    /** a power key with the Wanderer's Katana in hand */
    public static void use(ServerPlayer p, int key) {
        int slot = slotOf(key);
        if (slot < 0 || !holding(p) || p.getPersistentData().getLong("katanaslendarias_ult_until") > p.level().getGameTime()) {
            return;
        }
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        Technique tech = WandererKatanaItem.slots(p.getMainHandItem())[slot];
        if (tech == null) {
            p.displayClientMessage(Component.translatable("katanaslendarias.msg.empty_slot", Component.translatable("katanaslendarias.tooltip.slot_" + slot))
                .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (p.getPersistentData().getLong(CD + key) > now) {
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.7F);
            return;
        }
        int cooldown = tech.cooldown;
        if (slot == Technique.ULT) {
            if (!p.isCreative() && KLUltimates.charge(p) < KLUltimates.MAX) {
                p.displayClientMessage(Component.translatable("katanaslendarias.msg.ult_not_ready", Math.round(KLUltimates.charge(p)))
                    .withStyle(ChatFormatting.GRAY), true);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
                return;
            }
            KLUltimates.setCharge(p, 0);
            cooldown = ULT_COOLDOWN;
        }
        run(p, level, tech);
        p.getPersistentData().putLong(CD + key, now + cooldown);
        PacketDistributor.sendToPlayer(p, new PowerPayloads.Cooldown(key, cooldown, cooldown));
        if (!net.neoforged.fml.loading.FMLEnvironment.production) {
            KatanasLendarias.LOGGER.info("KLTEST wanderer key={} slot={} tech={}", key, slot, tech.id);
        }
    }

    /** for the dev tests: a technique, as if from its key, without cooldown or charge */
    public static void debugRun(ServerPlayer p, Technique tech) {
        run(p, p.serverLevel(), tech);
    }

    static void run(ServerPlayer p, ServerLevel level, Technique tech) {
        switch (tech) {
            case TSUBAME -> tsubame(p, level, tech.theme);
            case KABUTO -> kabuto(p, level, tech.theme);
            case HANAFUBUKI -> hanafubuki(p, level, tech.theme);
            case HYOUSEN -> hyousen(p, level, tech.theme);
            case INAZUMA -> inazuma(p, level, tech.theme);
            case BUNSHIN -> bunshin(p, level, tech.theme);
            case HYAKUREN -> hyakuren(p, level, tech.theme);
            case TSUKINOWA -> tsukinowa(p, level, tech.theme);
            case BANJIN -> banjin(p, level, tech.theme);
            case RYUJIN -> ryujin(p, level, tech.theme);
            default -> KLTechniques.use(p, level, tech);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void fx(ServerLevel l, int kind, Vec3 pos, Vec3 vec, float a, float b, Theme t, int life) {
        KLNetwork.fx(l, kind, pos, vec, a, b, t, life);
    }

    private static void sound(ServerLevel l, Vec3 at, SoundEvent s, float v, float pitch) {
        l.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, v, pitch);
    }

    private static void hurt(ServerPlayer p, LivingEntity x, double mult) {
        KLEffects.hurt(p, x, (float) (KLEffects.baseDamage(p) * mult));
    }

    private static Vec3 mid(LivingEntity x) {
        return x.position().add(0, x.getBbHeight() * 0.5, 0);
    }

    private static void push(LivingEntity x, double vx, double vy, double vz) {
        x.setDeltaMovement(vx, vy, vz);
        x.hurtMarked = true;
    }

    private static Vec3 turn(Vec3 f, double a) {
        return new Vec3(f.x * Math.cos(a) - f.z * Math.sin(a), f.y, f.x * Math.sin(a) + f.z * Math.cos(a));
    }

    /** enemies in a cone in front: within reach, and no more than this many degrees off the look */
    private static List<LivingEntity> cone(ServerPlayer p, Vec3 from, Vec3 f, double reach, double deg) {
        double cos = Math.cos(Math.toRadians(deg));
        return KLEffects.enemiesAround(p, from.add(f.scale(reach * 0.5)), reach * 0.6 + 2).stream().filter(x -> {
            Vec3 d = mid(x).subtract(from);
            return d.length() < reach + x.getBbWidth() && d.multiply(1, 0, 1).normalize().dot(f.multiply(1, 0, 1).normalize()) > cos;
        }).toList();
    }

    // ------------------------------------------------------------------ basic

    /** Swallow Cut: three quick steps, each with a cut that sweeps the front */
    static void tsubame(ServerPlayer p, ServerLevel level, Theme t) {
        Vec3 f = KLEffects.forward(p);
        for (int i = 0; i < 3; i++) {
            final int k = i;
            KLPowers.later(level, i * 5, () -> {
                if (!p.isAlive()) {
                    return;
                }
                KLPowers.play(p, k == 0 ? KLAnimations.CUT1 : k == 1 ? KLAnimations.CUT2 : KLAnimations.CUT3);
                Vec3 step = f.scale(1.6);
                if (level.noCollision(p, p.getBoundingBox().move(step))) {
                    p.teleportTo(level, p.getX() + step.x, p.getY(), p.getZ() + step.z, p.getYRot(), p.getXRot());
                }
                Vec3 at = p.position().add(0, 1.1, 0).add(f.scale(2.2));
                fx(level, SLASH, at, f, k == 1 ? 40 : -40, 3.0F, t, 7);
                sound(level, at, KLSounds.SWING.get(), 1.2F, 1.2F + k * 0.15F);
                for (LivingEntity x : cone(p, p.position().add(0, 1, 0), f, 4.2, 70)) {
                    fx(level, HIT, mid(x), f, 1.0F, 0, t, 8);
                    hurt(p, x, k == 2 ? 1.2 : 0.8);
                    push(x, f.x * 0.4, 0.2, f.z * 0.4);
                }
            });
        }
    }

    /** Helm Splitter: a leap and a blow from above that shakes the ground */
    static void kabuto(ServerPlayer p, ServerLevel level, Theme t) {
        Vec3 f = KLEffects.forward(p);
        KLPowers.play(p, Animations.GREATSWORD_AUTO2);
        p.setDeltaMovement(f.x * 0.7, 0.75, f.z * 0.7);
        p.hurtMarked = true;
        p.getPersistentData().putBoolean("katanaslendarias_nofall", true);
        sound(level, p.position(), KLSounds.SWING.get(), 1.2F, 0.7F);
        KLPowers.later(level, 9, () -> {
            if (!p.isAlive()) {
                return;
            }
            p.setDeltaMovement(p.getDeltaMovement().multiply(0.3, 0, 0.3).add(0, -1.4, 0));
            p.hurtMarked = true;
        });
        KLPowers.later(level, 14, () -> {
            Vec3 at = KLUltimates.below(level, p.position().add(f.scale(1.2)));
            fx(level, RING, at.add(0, 0.2, 0), UP, 6.0F, 0, t, 14);
            fx(level, SHAKE, at, UP, 1.4F, 0, t, 0);
            fx(level, SPARKS, at.add(0, 0.5, 0), UP, 24, 0.6F, t, 12);
            sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.4F);
            for (LivingEntity x : KLEffects.enemiesAround(p, at, 4.5)) {
                hurt(p, x, 1.8);
                x.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2));
                Juggle.launch(x, p, 0.5);
            }
        });
    }

    /** Petal Storm: a cone of cutting petals that keeps cutting for two seconds */
    static void hanafubuki(ServerPlayer p, ServerLevel level, Theme t) {
        Vec3 f = KLEffects.forward(p);
        Vec3 o = p.position().add(0, 1.1, 0);
        KLPowers.play(p, KLAnimations.CUT2);
        fx(level, BLOSSOM, o.add(f.scale(1)), o.add(f.scale(9)), 2.4F, 2, t, 40);
        sound(level, o, SoundEvents.CHERRY_LEAVES_BREAK, 1.6F, 0.8F);
        sound(level, o, KLSounds.SWING.get(), 1.0F, 1.4F);
        for (int i = 0; i < 8; i++) {
            KLPowers.later(level, 2 + i * 5, () -> {
                for (LivingEntity x : cone(p, o, f, 9, 35)) {
                    hurt(p, x, 0.35);
                    x.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                    fx(level, SPARKS, mid(x), f, 6, 0.3F, t, 8);
                }
            });
        }
    }

    /** Ice Edge: a straight line of frost that freezes those it crosses */
    static void hyousen(ServerPlayer p, ServerLevel level, Theme t) {
        Vec3 f = KLEffects.forward(p).multiply(1, 0, 1).normalize();
        Vec3 c = p.position();
        KLPowers.play(p, KLAnimations.DASH_CUT);
        sound(level, c, SoundEvents.GLASS_BREAK, 1.2F, 0.6F);
        for (int i = 0; i < 7; i++) {
            final int k = i;
            KLPowers.later(level, 2 + i * 2, () -> {
                Vec3 at = KLUltimates.below(level, c.add(f.scale(2 + k * 1.8)));
                fx(level, PILLAR, at, UP, 2.4F, 0.6F, t, 16);
                fx(level, SPARKS, at.add(0, 0.6, 0), UP, 10, 0.4F, t, 10);
                sound(level, at, SoundEvents.AMETHYST_BLOCK_BREAK, 0.9F, 1.4F);
                for (LivingEntity x : KLEffects.enemiesAround(p, at, 1.9)) {
                    hurt(p, x, 0.9);
                    x.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 4));
                    x.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 70, 0));
                    x.setTicksFrozen(Math.max(x.getTicksFrozen(), 200));
                }
            });
        }
    }

    // ------------------------------------------------------------------ intermediate

    /** Chain Lightning: a bolt on the enemy you aim at that jumps from one enemy to the next, seven times */
    static void inazuma(ServerPlayer p, ServerLevel level, Theme t) {
        KLPowers.play(p, KLAnimations.CUT3);
        LivingEntity first = KLPowers.target(p, 20);
        if (first == null) {
            first = KLEffects.enemiesAround(p, p.position(), 12).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
        }
        sound(level, p.position(), KLSounds.ELECTRIC.get(), 1.5F, 1.2F);
        if (first == null) {
            fx(level, AURA, p.position(), UP, 1.2F, 0, t, 16);
            return;
        }
        List<LivingEntity> chain = new ArrayList<>();
        Set<LivingEntity> seen = new HashSet<>();
        LivingEntity cur = first;
        while (cur != null && chain.size() < 7) {
            chain.add(cur);
            seen.add(cur);
            final LivingEntity from = cur;
            cur = KLEffects.enemiesAround(p, from.position(), 8).stream().filter(e -> !seen.contains(e))
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
        }
        Vec3 prev = p.position().add(0, 1.2, 0);
        for (int i = 0; i < chain.size(); i++) {
            LivingEntity x = chain.get(i);
            final Vec3 a = prev;
            final int k = i;
            KLPowers.later(level, 3 + i * 3, () -> {
                if (!x.isAlive()) {
                    return;
                }
                fx(level, STREAK, a, mid(x), 0.18F, 0, t, 8);
                if (k == 0) {
                    fx(level, LIGHTNING, x.position().add(0, 22, 0), x.position(), 1.0F, 0, t, 8);
                    sound(level, x.position(), KLSounds.THUNDER.get(), 1.6F, 1.2F);
                }
                fx(level, HIT, mid(x), UP, 1.2F, 0, t, 8);
                sound(level, x.position(), KLSounds.ELECTRIC.get(), 1.0F, 1.4F + k * 0.05F);
                hurt(p, x, 1.8 - k * 0.12);
                x.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
            });
            prev = mid(x);
        }
    }

    /** Shadow Clones: four shadows leave the samurai and cut through every enemy around, then you appear behind the last one */
    static void bunshin(ServerPlayer p, ServerLevel level, Theme t) {
        Vec3 c = p.position();
        KLPowers.play(p, KLAnimations.IAI);
        fx(level, MIST, c, UP, 3.0F, 1.5F, t, 30);
        sound(level, c, KLSounds.BLINK.get(), 1.4F, 0.6F);
        List<LivingEntity> foes = KLEffects.enemiesAround(p, c, 12).stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p))).limit(8).toList();
        Vec3 f = KLEffects.forward(p);
        for (int i = 0; i < 4; i++) {
            Vec3 dir = turn(f, i * Math.PI / 2 + Math.PI / 4);
            fx(level, GHOST, c.add(0, 1, 0), dir, p.getId(), -1, t, 14);
            fx(level, STREAK, c.add(0, 1, 0), c.add(dir.scale(9)).add(0, 1, 0), 0.2F, 0, t, 8);
        }
        for (int i = 0; i < foes.size(); i++) {
            LivingEntity x = foes.get(i);
            KLPowers.later(level, 4 + i * 2, () -> {
                if (!x.isAlive()) {
                    return;
                }
                fx(level, CUT_X, mid(x), KLEffects.forward(x), 1.5F, 0, t, 10);
                sound(level, x.position(), KLSounds.SWING.get(), 1.0F, 1.5F);
                hurt(p, x, 1.6);
                x.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
            });
        }
        if (!foes.isEmpty()) {
            LivingEntity last = foes.get(foes.size() - 1);
            KLPowers.later(level, 6 + foes.size() * 2, () -> {
                if (!p.isAlive() || !last.isAlive()) {
                    return;
                }
                Vec3 back = last.position().subtract(KLEffects.forward(last).scale(1.6));
                if (level.noCollision(p, p.getBoundingBox().move(back.subtract(p.position())))) {
                    fx(level, GHOST, p.position().add(0, 1, 0), KLEffects.forward(p), p.getId(), -1, t, 10);
                    p.teleportTo(level, back.x, back.y, back.z, last.getYRot(), 0);
                    p.getPersistentData().putLong(KLPowers.IFRAME, level.getGameTime() + 10);
                }
            });
        }
    }

    /** Hundred Cuts: the enemy in front is caught in a storm of sixteen cuts it cannot escape */
    static void hyakuren(ServerPlayer p, ServerLevel level, Theme t) {
        LivingEntity x = KLPowers.target(p, 7);
        if (x == null) {
            x = cone(p, p.position().add(0, 1, 0), KLEffects.forward(p), 5, 60).stream().findFirst().orElse(null);
        }
        KLPowers.play(p, KLAnimations.DASH_CUT);
        sound(level, p.position(), KLSounds.DRAW.get(), 1.4F, 1.4F);
        if (x == null) {
            fx(level, SLASH, p.position().add(0, 1.1, 0).add(KLEffects.forward(p).scale(2)), KLEffects.forward(p), 0, 3.0F, t, 8);
            return;
        }
        final LivingEntity v = x;
        Juggle.catchIt(v, p, 44);
        for (int i = 0; i < 16; i++) {
            final int k = i;
            KLPowers.later(level, 2 + i * 2, () -> {
                if (!v.isAlive() || !p.isAlive()) {
                    return;
                }
                if (k % 4 == 0) {
                    KLPowers.play(p, k % 8 == 0 ? KLAnimations.CUT1 : KLAnimations.CUT2);
                }
                double ang = k * 2.4;
                Vec3 dir = new Vec3(Math.cos(ang), 0, Math.sin(ang));
                fx(level, SLASH, mid(v), dir, (k * 47) % 180 - 90, 1.6F, t, 5);
                fx(level, SPARKS, mid(v), dir, 4, 0.5F, t, 6);
                sound(level, v.position(), KLSounds.SWING.get(), 0.7F, 1.3F + (k % 5) * 0.1F);
                hurt(p, v, k == 15 ? 2.0 : 0.32);
            });
        }
        KLPowers.later(level, 36, () -> {
            if (v.isAlive()) {
                fx(level, CUT_X, mid(v), KLEffects.forward(p), 2.4F, 0, t, 14);
                sound(level, v.position(), KLSounds.CUT_GIANT.get(), 1.4F, 1.2F);
                Vec3 f = KLEffects.forward(p);
                Juggle.push(v, new Vec3(f.x * 1.2, 0.5, f.z * 1.2));
            }
        });
    }

    /** Moon Rings: three rings of moonlight spread out from the samurai, one after the other */
    static void tsukinowa(ServerPlayer p, ServerLevel level, Theme t) {
        Vec3 c = p.position();
        KLPowers.play(p, KLAnimations.CLEAVE);
        fx(level, MOON, c.add(0, 7, 0), Vec3.ZERO, 1.4F, 0, t, 40);
        sound(level, c, KLSounds.CHARGE.get(), 1.4F, 1.3F);
        Set<LivingEntity> hitAll = new HashSet<>();
        for (int i = 0; i < 3; i++) {
            final int k = i;
            KLPowers.later(level, 8 + i * 8, () -> {
                Vec3 at = p.position();
                fx(level, RING, at.add(0, 0.4, 0), UP, 6.0F + k * 3, 0, t, 14);
                fx(level, SLASH, at.add(0, 1.0, 0), KLEffects.forward(p), 0, 4.0F + k * 2, t, 9);
                sound(level, at, KLSounds.SWING.get(), 1.4F, 0.8F + k * 0.15F);
                for (LivingEntity x : KLEffects.enemiesAround(p, at, 6.5 + k * 3)) {
                    hurt(p, x, hitAll.add(x) ? 1.5 : 0.8);
                    Vec3 out = x.position().subtract(at).multiply(1, 0, 1).normalize();
                    push(x, out.x * 0.8, 0.35, out.z * 0.8);
                    x.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
                }
            });
        }
    }

    // ------------------------------------------------------------------ ultimate

    /** Ten Thousand Blades: a wall of sword gates opens in the sky and the blades fall over everything around you */
    static void banjin(ServerPlayer p, ServerLevel level, Theme t) {
        Vec3 c = p.position();
        Vec3 f = KLEffects.forward(p);
        KLPowers.play(p, KLAnimations.CLEAVE);
        p.getPersistentData().putLong(KLPowers.IFRAME, level.getGameTime() + 30);
        fx(level, PORTAL_WALL, c.add(f.scale(6)).add(0, 16, 0), f, 16.0F, 0, t, 90);
        fx(level, FLASH, c, UP, 0.35F, 0, t, 0);
        sound(level, c, KLSounds.SWORD_RAIN.get(), 3.0F, 0.9F);
        sound(level, c, KLSounds.CHARGE.get(), 2.0F, 0.7F);
        for (int i = 0; i < 48; i++) {
            KLPowers.later(level, 12 + i, () -> {
                Vec3 at = c.add(f.scale(7)).add((level.random.nextDouble() - 0.5) * 22, 0, (level.random.nextDouble() - 0.5) * 22);
                List<LivingEntity> near = KLEffects.enemiesAround(p, c.add(f.scale(7)), 13);
                if (!near.isEmpty() && level.random.nextFloat() < 0.6F) {
                    at = near.get(level.random.nextInt(near.size())).position();
                }
                Vec3 from = at.add((level.random.nextDouble() - 0.5) * 6, 18, (level.random.nextDouble() - 0.5) * 6);
                level.addFreshEntity(FallingBladeEntity.create(level, p, t, from, at.subtract(from).normalize().scale(1.9), 1.4F,
                    KLEffects.baseDamage(p) * 0.9F, 2.0F));
            });
        }
        KLPowers.later(level, 64, () -> {
            Vec3 at = c.add(f.scale(7));
            fx(level, BLAST, at, UP, 7.0F, 1, t, 0);
            fx(level, SHAKE, at, UP, 2.5F, 0, t, 0);
            sound(level, at, KLSounds.BOOM_MID.get(), 3.0F, 1.0F);
            for (LivingEntity x : KLEffects.enemiesAround(p, at, 12)) {
                hurt(p, x, 3.5);
            }
        });
    }

    /** Wrath of the Dragon: three serpents of water and lightning rise around you and crash on every enemy in sight */
    static void ryujin(ServerPlayer p, ServerLevel level, Theme t) {
        Vec3 c = p.position();
        KLPowers.play(p, KLAnimations.CLEAVE);
        p.getPersistentData().putLong(KLPowers.IFRAME, level.getGameTime() + 40);
        fx(level, HYDRA, c, UP, 0, 0, t, 80);
        fx(level, MIST, c.add(0, 16, 0), UP, 18.0F, 3.0F, t, 90);
        fx(level, TINT, c, UP, 0.25F, 0, t, 70);
        sound(level, c, KLSounds.SPECTER.get(), 2.6F, 0.6F);
        for (int w = 0; w < 4; w++) {
            final int k = w;
            KLPowers.later(level, 18 + w * 12, () -> {
                Vec3 at = p.position();
                for (LivingEntity x : KLEffects.enemiesAround(p, at, 16)) {
                    fx(level, LIGHTNING, x.position().add(0, 24, 0), x.position(), 1.0F, 0, t, 8);
                    hurt(p, x, k == 3 ? 3.0 : 1.4);
                    if (k == 3) {
                        Juggle.launch(x, p, 0.8);
                    }
                }
                Vec3 dir = turn(KLEffects.forward(p), k * Math.PI / 2);
                fx(level, WAVE, at.subtract(dir.scale(4)), at.add(dir.scale(14)), 6.0F, 3.0F, Theme.TIDE, 24);
                sound(level, at, KLSounds.THUNDER.get(), 2.4F, 0.8F + k * 0.1F);
                fx(level, SHAKE, at, UP, 1.6F, 0, t, 0);
            });
        }
    }
}
