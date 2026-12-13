package com.katanaslendarias.combat;

import static com.katanaslendarias.combat.ArmorPowers.*;
import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.armor.ArmorSet;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.registry.KLSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Powers of the armours of the wolf, of the thunder god and of the sun goddess. */
@EventBusSubscriber(modid = KatanasLendarias.MODID)
final class ArmorTrio {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final String PACK = "katanaslendarias_pack", BODY = "katanaslendarias_electric", IFRAME = "katanaslendarias_iframe", SAFEFALL = "katanaslendarias_nofall";

    private ArmorTrio() {
    }

    private static void later(int t, ServerLevel l, Runnable r) {
        KLPowers.later(l, t, r);
    }

    private static LivingEntity target(ServerPlayer p, double reach) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        return KLEffects.enemiesAround(p, eye.add(look.scale(reach * 0.5)), reach * 0.6).stream()
            .filter(e -> e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(eye).normalize().dot(look) > 0.88 && p.hasLineOfSight(e))
            .min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
    }

    private static Vec3 middle(LivingEntity e) {
        return e.position().add(0, e.getBbHeight() * 0.55, 0);
    }

    private static void strike(ServerPlayer p, LivingEntity e, ArmorSet s, float mult) {
        KLEffects.hurt(p, e, power(p, s, mult));
    }

    static boolean use(ServerPlayer p, ServerLevel level, ArmorSet s, int i) {
        return switch (s) {
            case OKAMI -> i == 0 ? pounce(p, level) : pack(p, level);
            case RAIJIN -> i == 0 ? thunderStep(p, level) : i == 1 ? drums(p, level) : electricBody(p, level);
            default -> i == 1 ? mirror(p, level) : i == 2 ? blackFlames(p, level) : sunrise(p, level);
        };
    }

    // ================================================================== wolf

    /** a leap with the teeth first; the bite feeds you */
    private static boolean pounce(ServerPlayer p, ServerLevel level) {
        play(p, KLAnimations.ARMS.get("okami_pounce"));
        LivingEntity t = target(p, 14);
        later(4, level, () -> {
            Vec3 d = t != null ? t.position().subtract(p.position()) : p.getLookAngle().scale(9);
            double flat = Math.sqrt(d.x * d.x + d.z * d.z), k = Math.min(1.9, 0.35 + flat * 0.145) / Math.max(0.1, flat);
            launch(p, d.x * k, 0.42 + Math.max(0, Math.min(0.6, d.y * 0.09)), d.z * k);
            p.getPersistentData().putLong(IFRAME, level.getGameTime() + 9);
            p.getPersistentData().putBoolean(SAFEFALL, true);
            sound(level, p.position(), SoundEvents.WOLF_GROWL, 1.6F, 0.6F);
            sound(level, p.position(), KLSounds.STEP.get(), 1.2F, 0.9F);
        });
        boolean[] bitten = {false};
        for (int i = 0; i < 7; i++) {
            later(7 + i * 2, level, () -> {
                if (bitten[0] || !p.isAlive()) {
                    return;
                }
                Vec3 f = flat(p), c = p.position().add(0, 0.9, 0).add(f.scale(1.2));
                for (LivingEntity e : KLEffects.enemiesAround(p, c, 2.7)) {
                    bitten[0] = true;
                    strike(p, e, ArmorSet.OKAMI, 1.7F);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 3));
                    fx(level, CUT_X, middle(e), f, 1.2F, 0, Theme.SILENT, 9);
                    fx(level, HIT, middle(e), f, 1.2F, 0, Theme.CRIMSON, 8);
                    launch(e, f.x * 0.5, 0.25, f.z * 0.5);
                }
                if (bitten[0]) {
                    p.heal(3);
                    launch(p, 0, 0.1, 0);
                    sound(level, c, SoundEvents.FOX_BITE, 1.6F, 0.6F);
                    sound(level, c, KLSounds.HIT.get(), 1.2F, 0.8F);
                }
            });
        }
        return true;
    }

    /** a howl, and three war wolves hunt with you for fifteen seconds */
    private static boolean pack(ServerPlayer p, ServerLevel level) {
        play(p, KLAnimations.ARMS.get("okami_howl"));
        sound(level, p.position(), KLSounds.HOWL.get(), 2.4F, 1.0F);
        LivingEntity t = target(p, 26);
        later(12, level, () -> {
            Vec3 c = p.position(), f = flat(p), s = new Vec3(-f.z, 0, f.x);
            fx(level, RING, c.add(0, 0.1, 0), UP, 9.0F, 0, Theme.SILENT, 18);
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 0));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
            LivingEntity prey = t != null && t.isAlive() ? t : KLEffects.enemiesAround(p, c, 20).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
            List<Wolf> pack = new ArrayList<>();
            for (int i = -1; i <= 1; i++) {
                Wolf w = EntityType.WOLF.create(level);
                if (w == null) {
                    continue;
                }
                Vec3 at = KLUltimates.ground(level, c.x + s.x * i * 2.2 - f.x * 1.2, c.z + s.z * i * 2.2 - f.z * 1.2);
                w.moveTo(at.x, Math.abs(at.y - c.y) > 5 ? c.y : at.y, at.z, p.getYRot(), 0);
                w.getPersistentData().putBoolean(PACK, true);
                // not tamed by hand: no advancement for it
                w.setTame(true, false);
                w.setOwnerUUID(p.getUUID());
                w.setOrderedToSit(false);
                w.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60);
                w.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(power(p, ArmorSet.OKAMI, 0.45F));
                w.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.42);
                w.setHealth(60);
                w.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 320, 0, false, false));
                level.addFreshEntity(w);
                level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.5, at.z, 14, 0.4, 0.4, 0.4, 0.02);
                pack.add(w);
            }
            // they always know the next enemy
            for (int i = 0; i < 15; i++) {
                final int k = i;
                later(i * 20, level, () -> {
                    for (Wolf w : pack) {
                        if (!w.isAlive() || w.getTarget() != null && w.getTarget().isAlive()) {
                            continue;
                        }
                        LivingEntity next = k == 0 ? prey : KLEffects.enemiesAround(p, w.position(), 18).stream().filter(e -> !(e instanceof Wolf o && pack.contains(o)))
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(w))).orElse(null);
                        w.setTarget(next);
                    }
                });
            }
            later(300, level, () -> pack.forEach(w -> {
                if (w.isAlive()) {
                    level.sendParticles(ParticleTypes.CLOUD, w.getX(), w.getY() + 0.5, w.getZ(), 18, 0.4, 0.4, 0.4, 0.02);
                    w.discard();
                }
            }));
        });
        return true;
    }

    /** the pack belongs to the howl: it is not saved with the world and leaves nothing behind */
    @SubscribeEvent
    public static void stray(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity() instanceof Wolf w && w.getPersistentData().getBoolean(PACK)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(PACK)) {
            event.setCanceled(true);
        }
    }

    // ================================================================== thunder god

    /** you are the bolt */
    private static boolean thunderStep(ServerPlayer p, ServerLevel level) {
        if (spot(p, 16) == null) {
            sound(level, p.position(), SoundEvents.NOTE_BLOCK_BASS.value(), 0.5F, 0.7F);
            return false;
        }
        play(p, KLAnimations.ARMS.get("raijin_step"));
        later(3, level, () -> {
            Vec3 to = spot(p, 16);
            if (to == null || !p.isAlive()) {
                return;
            }
            Vec3 from = p.position(), a = from.add(0, 1, 0), b = to.add(0, 1, 0);
            p.teleportTo(level, to.x, to.y, to.z, p.getYRot(), p.getXRot());
            p.fallDistance = 0;
            p.getPersistentData().putBoolean(SAFEFALL, true);
            p.getPersistentData().putLong(IFRAME, level.getGameTime() + 8);
            for (int i = 0; i < 3; i++) {
                fx(level, LIGHTNING, a, b, 0, 0, Theme.STORM, 8 + i * 2);
            }
            fx(level, RING, to.add(0, 0.1, 0), UP, 4.5F, 0, Theme.STORM, 12);
            sound(level, to, KLSounds.THUNDER.get(), 1.6F, 1.35F);
            Vec3 d = b.subtract(a);
            for (LivingEntity e : KLEffects.enemiesAround(p, a.add(b).scale(0.5), d.length() * 0.5 + 3)) {
                double k = Math.max(0, Math.min(1, middle(e).subtract(a).dot(d) / Math.max(0.1, d.lengthSqr())));
                if (middle(e).distanceTo(a.add(d.scale(k))) < 2.6) {
                    strike(p, e, ArmorSet.RAIJIN, 1.2F);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 5));
                    fx(level, SPARKS, middle(e), UP, 16, 0.6F, Theme.STORM, 12);
                }
            }
        });
        return true;
    }

    /** eight beats of the great drums; every beat is a shockwave and a bolt */
    private static boolean drums(ServerPlayer p, ServerLevel level) {
        play(p, KLAnimations.ARMS.get("raijin_drums"));
        fx(level, MIST, p.position(), UP, 15.0F, 18.0F, Theme.STORM, 110);
        int[] beat = {6, 16, 26, 31, 36, 46, 56, 66};
        for (int i = 0; i < beat.length; i++) {
            final int k = i;
            later(beat[i], level, () -> {
                if (!p.isAlive()) {
                    return;
                }
                boolean last = k == 7;
                Vec3 c = p.position();
                sound(level, c, KLSounds.TAIKO.get(), last ? 3.0F : 2.2F, last ? 0.75F : k % 2 == 0 ? 0.95F : 1.1F);
                fx(level, RING, c.add(0, 0.15, 0), UP, last ? 14.0F : 6.0F + k * 0.6F, 0, Theme.STORM, 13);
                fx(level, SHAKE, c, UP, last ? 2.6F : 0.9F, 0, Theme.STORM, 0);
                for (LivingEntity e : KLEffects.enemiesAround(p, c, last ? 13 : 6.5 + k * 0.5)) {
                    strike(p, e, ArmorSet.RAIJIN, last ? 1.5F : 0.35F);
                    Vec3 out = e.position().subtract(c).multiply(1, 0, 1).normalize();
                    launch(e, out.x * (last ? 1.2 : 0.35), last ? 0.6 : 0.22, out.z * (last ? 1.2 : 0.35));
                }
                List<LivingEntity> far = KLEffects.enemiesAround(p, c, 18);
                for (int n = 0; n < (last ? 4 : 1) && !far.isEmpty(); n++) {
                    LivingEntity e = far.remove(level.random.nextInt(far.size()));
                    fx(level, LIGHTNING, e.position().add(0, 24, 0), e.position(), 0, 0, Theme.STORM, 9);
                    fx(level, DOME, e.position(), UP, 2.6F, 0, Theme.STORM, 12);
                    strike(p, e, ArmorSet.RAIJIN, 0.8F);
                }
            });
        }
        return true;
    }

    /** whoever touches you gets the shock, whoever you touch passes it on */
    private static boolean electricBody(ServerPlayer p, ServerLevel level) {
        play(p, KLAnimations.ARMS.get("raijin_body"));
        later(8, level, () -> {
            p.getPersistentData().putLong(BODY, level.getGameTime() + 200);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 2));
            p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200, 1));
            fx(level, LIGHTNING, p.position().add(0, 24, 0), p.position(), 0, 0, Theme.STORM, 10);
            fx(level, DOME, p.position(), UP, 3.5F, 0, Theme.STORM, 14);
            sound(level, p.position(), KLSounds.THUNDER.get(), 2.0F, 1.0F);
        });
        for (int i = 1; i <= 40; i++) {
            later(8 + i * 5, level, () -> {
                if (p.isAlive() && electric(p)) {
                    double a = level.random.nextDouble() * Math.PI * 2, y = level.random.nextDouble() * 1.6;
                    Vec3 c = p.position();
                    fx(level, LIGHTNING, c.add(Math.cos(a) * 0.7, y + 0.2, Math.sin(a) * 0.7), c.add(-Math.cos(a) * 0.9, 1.9 - y, -Math.sin(a) * 0.9), 0, 0, Theme.STORM, 4);
                }
            });
        }
        return true;
    }

    private static boolean electric(ServerPlayer p) {
        return p.getPersistentData().getLong(BODY) > p.level().getGameTime();
    }

    private static boolean busy;

    @SubscribeEvent
    public static void shock(LivingDamageEvent.Post event) {
        if (busy || event.getNewDamage() <= 0) {
            return;
        }
        busy = true;
        try {
            if (event.getEntity() instanceof ServerPlayer p && electric(p) && event.getSource().getEntity() instanceof LivingEntity a && a != p && a.distanceTo(p) < 24) {
                fx(p.serverLevel(), LIGHTNING, p.position().add(0, 1.2, 0), middle(a), 0, 0, Theme.STORM, 6);
                strike(p, a, ArmorSet.RAIJIN, 0.7F);
                a.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4));
            } else if (event.getSource().getEntity() instanceof ServerPlayer p && event.getEntity() != p && electric(p)) {
                LivingEntity from = event.getEntity();
                int n = 0;
                for (LivingEntity e : KLEffects.enemiesAround(p, from.position(), 7)) {
                    if (e != from && n++ < 3) {
                        fx(p.serverLevel(), LIGHTNING, middle(from), middle(e), 0, 0, Theme.STORM, 6);
                        KLEffects.hurt(p, e, event.getNewDamage() * 0.4F);
                    }
                }
            }
        } finally {
            busy = false;
        }
    }

    @SubscribeEvent
    public static void grounded(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_LIGHTNING) && event.getEntity() instanceof ServerPlayer p && ArmorSet.worn(p) == ArmorSet.RAIJIN) {
            event.setCanceled(true);
        }
    }

    // ================================================================== sun goddess

    /** the mirror of Yata: five seconds in which arrows go home and blows are returned */
    private static boolean mirror(ServerPlayer p, ServerLevel level) {
        play(p, KLAnimations.ARMS.get("amaterasu_mirror"));
        later(5, level, () -> {
            protect(p, level, ArmorSet.AMATERASU, 100);
            fx(level, MIRROR, p.position(), Vec3.ZERO, p.getId(), 1.0F, Theme.AURUM, 100);
            fx(level, RING, p.position().add(0, 0.1, 0), UP, 4.0F, 0, Theme.AURUM, 14);
            sound(level, p.position(), KLSounds.BELL_SMALL.get(), 1.6F, 1.3F);
            sound(level, p.position(), KLSounds.SHELL.get(), 1.0F, 1.5F);
        });
        for (int i = 0; i < 100; i++) {
            later(5 + i, level, () -> {
                Vec3 c = p.position().add(0, 1, 0);
                for (Projectile q : level.getEntitiesOfClass(Projectile.class, new AABB(c, c).inflate(3.4), q -> q.getOwner() != p && q.getDeltaMovement().lengthSqr() > 0.01)) {
                    Vec3 v = q.getDeltaMovement();
                    Vec3 home = q.getOwner() != null ? q.getOwner().getEyePosition().subtract(q.position()).normalize() : v.normalize().scale(-1);
                    q.setOwner(p);
                    q.setDeltaMovement(home.scale(Math.max(1.2, v.length() * 1.3)));
                    q.hurtMarked = true;
                    fx(level, HIT, q.position(), home, 1.0F, 0, Theme.AURUM, 8);
                    sound(level, q.position(), KLSounds.BELL_SMALL.get(), 1.0F, 1.8F);
                }
            });
        }
        return true;
    }

    /** black flames that nothing puts out; they jump to whoever stands too close */
    private static boolean blackFlames(ServerPlayer p, ServerLevel level) {
        LivingEntity t = target(p, 30);
        if (t == null) {
            sound(level, p.position(), SoundEvents.NOTE_BLOCK_BASS.value(), 0.5F, 0.7F);
            return false;
        }
        play(p, KLAnimations.ARMS.get("amaterasu_flames"));
        later(7, level, () -> {
            if (t.isAlive()) {
                kindle(p, level, t, 8, 3);
            }
        });
        return true;
    }

    private static void kindle(ServerPlayer p, ServerLevel level, LivingEntity t, int halfSeconds, int spread) {
        fx(level, DARKFIRE, t.position(), Vec3.ZERO, t.getId(), Math.max(0.9F, t.getBbWidth() * 1.2F), Theme.SHADOW, halfSeconds * 20 + 10);
        sound(level, t.position(), KLSounds.FIRE_WHOOSH.get(), 1.6F, 0.6F);
        for (int i = 0; i < halfSeconds * 2; i++) {
            final int k = i;
            later(4 + i * 10, level, () -> {
                if (!t.isAlive()) {
                    return;
                }
                strike(p, t, ArmorSet.AMATERASU, 0.32F);
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 1));
                if (k == 4 && spread > 0) {
                    int n = 0;
                    for (LivingEntity e : KLEffects.enemiesAround(p, t.position(), 4.5)) {
                        if (e != t && n++ < spread) {
                            kindle(p, level, e, 5, 0);
                        }
                    }
                }
            });
        }
    }

    /** a small sun is born above you: it heals your side and burns the other */
    private static boolean sunrise(ServerPlayer p, ServerLevel level) {
        play(p, KLAnimations.ARMS.get("amaterasu_dawn"));
        Vec3 o = p.position();
        fx(level, SOL, o.add(0, 7.5, 0), o.add(0, 7.4, 0), 2.6F, 0.96F, Theme.AURUM, 40);
        sound(level, o, KLSounds.SUN_RISE.get(), 2.0F, 1.3F);
        for (int i = 0; i < 4; i++) {
            later(i * 10, level, () -> {
                fx(level, RING, p.position().add(0, 0.15, 0), UP, 8.0F, 0, Theme.AURUM, 14);
                p.heal(2);
            });
        }
        later(40, level, () -> {
            Vec3 c = o.add(0, 7, 0);
            fx(level, FLASH, c, UP, 0.35F, 0, Theme.AURUM, 0);
            fx(level, BLAST, o, UP, 8.0F, 1, Theme.AURUM, 0);
            fx(level, RING, o.add(0, 0.3, 0), UP, 16.0F, 0, Theme.AURUM, 20);
            fx(level, SHAKE, o, UP, 2.2F, 0, Theme.AURUM, 0);
            sound(level, o, KLSounds.FIRE_WHOOSH.get(), 3.0F, 0.75F);
            sound(level, o, KLSounds.BOOM_MID.get(), 2.0F, 1.1F);
            for (Player q : level.getEntitiesOfClass(Player.class, new AABB(o, o).inflate(14), q -> q == p || p.isAlliedTo(q))) {
                q.heal(8);
                q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
                q.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 1));
                q.removeEffect(MobEffects.WITHER);
                q.removeEffect(MobEffects.POISON);
                q.removeEffect(MobEffects.BLINDNESS);
                q.removeEffect(MobEffects.DARKNESS);
            }
            for (LivingEntity e : KLEffects.enemiesAround(p, o, 14)) {
                strike(p, e, ArmorSet.AMATERASU, e.getType().is(EntityTypeTags.UNDEAD) ? 5.0F : 2.6F);
                e.igniteForSeconds(8);
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                Vec3 out = e.position().subtract(o).multiply(1, 0, 1).normalize();
                launch(e, out.x * 1.1, 0.5, out.z * 1.1);
            }
        });
        return true;
    }
}
