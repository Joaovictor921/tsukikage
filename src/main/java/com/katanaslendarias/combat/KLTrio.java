package com.katanaslendarias.combat;

import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.item.Theme;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.registry.KLSounds;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** The katanas of ink, of the red thread of fate and of the constellation: powers, innate skills, passives, ultimates. */
final class KLTrio {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final String INKED = "katanaslendarias_ink";

    private KLTrio() {
    }

    private static void fx(ServerLevel l, int kind, Vec3 pos, Vec3 vec, float a, float b, Theme t, int life) {
        KLNetwork.fx(l, kind, pos, vec, a, b, t, life);
    }

    private static void sound(ServerLevel l, Vec3 at, SoundEvent s, float v, float pitch) {
        l.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, v, pitch);
    }

    private static void hurt(LivingEntity e, LivingEntity x, double mult) {
        KLEffects.hurt(e, x, (float) (KLEffects.baseDamage(e) * mult));
    }

    private static void push(LivingEntity x, double vx, double vy, double vz) {
        x.setDeltaMovement(vx, vy, vz);
        x.hurtMarked = true;
    }

    private static Vec3 mid(LivingEntity x) {
        return x.position().add(0, x.getBbHeight() * 0.5, 0);
    }

    private static Vec3 turn(Vec3 f, double a) {
        return new Vec3(f.x * Math.cos(a) - f.z * Math.sin(a), f.y, f.x * Math.sin(a) + f.z * Math.cos(a));
    }

    private static void blind(LivingEntity x, int ticks) {
        x.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, 0));
        x.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 2));
        if (x instanceof Mob m) {
            m.setTarget(null);
        }
    }

    /** everybody within reach of a straight line */
    private static List<LivingEntity> line(LivingEntity e, Vec3 a, Vec3 b, double r) {
        Vec3 d = b.subtract(a);
        return KLEffects.enemiesAround(e, a.add(b).scale(0.5), d.length() * 0.5 + r + 1).stream().filter(x -> {
            double k = Math.max(0, Math.min(1, mid(x).subtract(a).dot(d) / Math.max(0.1, d.lengthSqr())));
            return mid(x).distanceTo(a.add(d.scale(k))) < r + x.getBbWidth() * 0.5;
        }).toList();
    }

    // ------------------------------------------------------------------ powers

    static void powerA(ServerPlayer p, ServerLevel level, Theme t) {
        Vec3 o = p.position().add(0, 1.1, 0), f = KLEffects.forward(p);
        switch (t) {
            case SUMI -> {
                // one brush stroke across the land
                KLPowers.play(p, KLAnimations.CUT2);
                Vec3 to = KLPowers.aim(p, 18), from = o.add(f);
                sound(level, o, KLSounds.BRUSH.get(), 1.6F, 1.0F);
                KLPowers.later(level, 5, () -> {
                    fx(level, INK, from, to, 1.5F, 1, t, 40);
                    for (LivingEntity x : line(p, from, to, 2.2)) {
                        hurt(p, x, 1.5);
                        blind(x, 40);
                        fx(level, INK, mid(x), UP, 1.3F, 2, t, 24);
                    }
                });
            }
            case ITO -> {
                // the thread goes around everyone near the aim and brings them home
                KLPowers.play(p, KLAnimations.CUT1);
                Vec3 at = KLPowers.aim(p, 24);
                sound(level, o, KLSounds.THREAD.get(), 1.5F, 1.1F);
                for (LivingEntity x : KLEffects.enemiesAround(p, at, 4.5)) {
                    fx(level, STREAK, o, mid(x), 0.07F, 0, t, 16);
                    fx(level, THREADS, mid(x), o, 0.9F, 0, t, 16);
                    KLPowers.later(level, 6, () -> {
                        Vec3 d = p.position().add(f.scale(2)).subtract(x.position());
                        push(x, d.x * 0.22, 0.35 + Math.max(0, d.y * 0.1), d.z * 0.22);
                        hurt(p, x, 0.7);
                    });
                    KLPowers.later(level, 18, () -> {
                        if (x.isAlive()) {
                            fx(level, CUT_X, mid(x), f, 1.5F, 0, t, 9);
                            hurt(p, x, 1.0);
                            sound(level, mid(x), KLSounds.SNAP.get(), 1.0F, 1.1F);
                        }
                    });
                }
            }
            default -> {
                // nine comets
                KLPowers.play(p, KLAnimations.CUT3);
                Vec3 at = KLPowers.aim(p, 30);
                sound(level, o, KLSounds.CRYSTAL.get(), 1.0F, 1.4F);
                for (int i = 0; i < 9; i++) {
                    double a = i * 2.4, r = Math.sqrt(i) * 1.35;
                    Vec3 hit = KLUltimates.below(level, at.add(Math.cos(a) * r, 1, Math.sin(a) * r));
                    comet(level, p, hit, 4 + i * 3, 0.55F, 0.5, 2.6, t);
                }
            }
        }
    }

    /** a star falls on a point: wait, size, damage, radius */
    private static void comet(ServerLevel level, LivingEntity e, Vec3 hit, int wait, float size, double mult, double r, Theme t) {
        Vec3 sky = hit.add(Math.sin(hit.x) * 9, 26, Math.cos(hit.z) * 9);
        KLPowers.later(level, wait, () -> fx(level, COMET, sky, hit, size, 0, t, 9));
        KLPowers.later(level, wait + 9, () -> {
            fx(level, DOME, hit, UP, (float) r, 0, t, 14);
            KLTerrain.crater(level, hit, r * 0.5, t);
            sound(level, hit, KLSounds.STAR_HIT.get(), 1.4F, 0.9F + level.random.nextFloat() * 0.35F);
            for (LivingEntity x : KLEffects.enemiesAround(e, hit, r)) {
                hurt(e, x, mult);
                push(x, 0, 0.3, 0);
            }
        });
    }

    static void powerB(ServerPlayer p, ServerLevel level, Theme t) {
        Vec3 c = p.position();
        switch (t) {
            case SUMI -> {
                // a blot of ink: nobody sees anything in it, and you are somewhere else
                KLPowers.play(p, KLAnimations.CUT3);
                fx(level, INK, c.add(0, 0.8, 0), UP, 7.0F, 2, t, 70);
                fx(level, MIST, c, UP, 5.0F, 2.0F, Theme.SHADOW, 60);
                sound(level, c, KLSounds.INK_SPLASH.get(), 2.0F, 0.9F);
                for (LivingEntity x : KLEffects.damageArea(p, c, 7.5, 1.0F)) {
                    blind(x, 120);
                }
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 2));
                Veil.hide(p, 80);
            }
            case ITO -> {
                // a web: they hang still, then every thread is pulled tight
                KLPowers.play(p, KLAnimations.CLEAVE);
                List<LivingEntity> held = KLEffects.enemiesAround(p, c, 9);
                fx(level, THREADS, c.add(0, 1, 0), Vec3.ZERO, 8.0F, 7.0F, t, 52);
                sound(level, c, KLSounds.THREAD.get(), 2.0F, 0.8F);
                for (LivingEntity x : held) {
                    KLFour.freeze(level, x, 46);
                    fx(level, THREADS, mid(x), Vec3.ZERO, 0.9F, 8.0F, t, 48);
                }
                KLPowers.later(level, 46, () -> {
                    sound(level, p.position(), KLSounds.SNAP.get(), 2.0F, 0.8F);
                    for (LivingEntity x : held) {
                        if (x.isAlive()) {
                            fx(level, CUT_X, mid(x), UP, 2.0F, 0, t, 10);
                            hurt(p, x, 1.9);
                        }
                    }
                });
            }
            default -> {
                // step from star to star
                KLPowers.play(p, KLAnimations.DASH);
                Vec3 to = ArmorPowers.spot(p, 26);
                fx(level, DOME, c, UP, 3.0F, 0, t, 14);
                sound(level, c, KLSounds.BLINK.get(), 1.4F, 1.3F);
                if (to == null) {
                    return;
                }
                fx(level, STREAK, c.add(0, 1, 0), to.add(0, 1, 0), 0.4F, 0, t, 12);
                p.teleportTo(level, to.x, to.y, to.z, p.getYRot(), p.getXRot());
                p.fallDistance = 0;
                p.getPersistentData().putLong(KLPowers.IFRAME, level.getGameTime() + 16);
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 1));
                fx(level, DOME, to, UP, 4.5F, 0, t, 16);
                fx(level, RING, to.add(0, 0.2, 0), UP, 7.0F, 0, t, 14);
                KLEffects.damageArea(p, c, 4, 0.8F);
                for (LivingEntity x : KLEffects.damageArea(p, to, 5, 1.3F)) {
                    push(x, 0, 0.5, 0);
                }
            }
        }
    }

    // ------------------------------------------------------------------ innate skills

    static void strike(LivingEntity e, ServerLevel level, Theme t) {
        Vec3 f = KLEffects.forward(e), p = e.position();
        switch (t) {
            case SUMI -> {
                // the circle of one breath
                fx(level, INK, p.add(0, 1.0, 0), UP, 4.6F, 0, t, 46);
                sound(level, p, KLSounds.BRUSH.get(), 2.0F, 0.85F);
                for (int i = 0; i < 4; i++) {
                    KLPowers.later(level, i * 3, () -> KLEffects.damageArea(e, p, 5.4, 0.55F).forEach(x -> blind(x, 40)));
                }
            }
            case ITO -> {
                // five fates on one thread: what hurts one hurts all
                List<LivingEntity> l = KLEffects.enemiesAround(e, p.add(f.scale(5)), 10).stream().sorted(Comparator.comparingDouble(x -> x.distanceToSqr(e))).limit(6).toList();
                Vec3 at = p.add(0, 1.2, 0);
                for (LivingEntity x : l) {
                    fx(level, STREAK, at, mid(x), 0.08F, 0, t, 26);
                    fx(level, THREADS, mid(x), Vec3.ZERO, 0.9F, 0, t, 24);
                    at = mid(x);
                    KLFour.freeze(level, x, 22);
                }
                sound(level, p, KLSounds.THREAD.get(), 1.5F, 1.2F);
                KLPowers.later(level, 22, () -> {
                    sound(level, e.position(), KLSounds.SNAP.get(), 1.8F, 1.0F);
                    for (LivingEntity x : l) {
                        if (x.isAlive()) {
                            fx(level, HIT, mid(x), f, 1.4F, 0, t, 9);
                            hurt(e, x, 1.5 + 0.2 * l.size());
                        }
                    }
                });
            }
            default -> {
                for (int i = 0; i < 3; i++) {
                    final int k = i;
                    KLPowers.later(level, i * 4, () -> {
                        fx(level, SLASH, e.position().add(0, 1, 0).add(f.scale(1.5)), f, -40 + k * 40, 3.4F, t, 10);
                        KLEffects.damageArea(e, e.position().add(f.scale(2.5)).add(0, 1, 0), 4, 0.6F);
                        sound(level, e.position(), KLSounds.SWING.get(), 1.0F, 1.0F + k * 0.1F);
                    });
                }
                comet(level, e, KLUltimates.below(level, p.add(f.scale(5)).add(0, 1, 0)), 8, 1.3F, 2.0, 5.5, t);
            }
        }
    }

    // ------------------------------------------------------------------ passives

    static void passive(LivingEntity a, LivingEntity t, ServerLevel level, Theme th, float dealt) {
        switch (th) {
            case SUMI -> {
                int n = t.getPersistentData().getInt(INKED) + 1;
                t.getPersistentData().putInt(INKED, n % 3);
                if (n >= 3) {
                    fx(level, INK, mid(t), UP, 1.8F, 2, th, 26);
                    sound(level, mid(t), KLSounds.INK_SPLASH.get(), 0.9F, 1.3F);
                    KLEffects.hurt(a, t, dealt * 0.8F);
                    t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
                }
            }
            case ITO -> KLEffects.enemiesAround(a, t.position(), 7).stream().filter(x -> x != t).min(Comparator.comparingDouble(x -> x.distanceToSqr(t))).ifPresent(x -> {
                fx(level, STREAK, mid(t), mid(x), 0.05F, 0, th, 8);
                KLEffects.hurt(a, x, dealt * 0.4F);
            });
            default -> {
                if (a.getRandom().nextFloat() < (level.isNight() ? 0.35F : 0.18F)) {
                    Vec3 c = mid(t);
                    fx(level, COMET, c.add(5, 16, 3), c, 0.4F, 0, th, 7);
                    KLPowers.later(level, 7, () -> {
                        if (t.isAlive()) {
                            KLPassives.quietly(() -> KLEffects.hurt(a, t, dealt * 0.6F));
                        }
                    });
                }
            }
        }
    }

    // ------------------------------------------------------------------ ultimates

    private static final int FINALE = 122, STAR_FINALE = 134;

    static void start(ServerLevel level, LivingEntity e, Vec3 c, Theme t) {
        switch (t) {
            case SUMI -> {
                fx(level, INK, c.add(0, 0.25, 0), UP, 13.0F, 0, t, FINALE + 20);
                fx(level, MIST, c, UP, 17.0F, 3.0F, Theme.FROST, FINALE);
                KLUltimates.play(level, c, KLSounds.BRUSH.get(), 6.0F, 0.6F);
            }
            case ITO -> {
                fx(level, THREADS, c.add(0, 5, 0), Vec3.ZERO, 15.0F, 34.0F, t, FINALE + 8);
                fx(level, MIST, c, UP, 15.0F, 2.5F, Theme.SILENT, FINALE);
                KLUltimates.play(level, c, KLSounds.THREAD.get(), 6.0F, 0.6F);
                for (LivingEntity x : KLUltimates.enemies(e, c, 18)) {
                    // lifted by their own fate
                    Vec3 from = x.position();
                    double h = 3.5 + level.random.nextDouble() * 3.5;
                    for (int i = 0; i < 24; i++) {
                        final int k = i;
                        KLPowers.later(level, i, () -> {
                            if (x.isAlive() && x.position().distanceToSqr(from) < 120) {
                                push(x, 0, 0, 0);
                                if (!(x instanceof ServerPlayer)) {
                                    x.setPos(from.x, from.y + h * (k + 1) / 24.0, from.z);
                                }
                            }
                        });
                    }
                    KLPowers.later(level, 24, () -> KLFour.freeze(level, x, FINALE - 26));
                    fx(level, THREADS, from.add(0, h + x.getBbHeight() * 0.5, 0), Vec3.ZERO, Math.max(0.9F, x.getBbWidth()), 24.0F, t, FINALE);
                }
            }
            default -> {
                Vec3 d = new Vec3(c.x - e.getX(), 0, c.z - e.getZ());
                d = d.lengthSqr() < 1 ? KLEffects.forward(e) : d.normalize();
                fx(level, STARS, c.add(d.scale(34)).add(0, 48, 0), d, 42.0F, STAR_FINALE, t, STAR_FINALE + 30);
                fx(level, MIST, c, UP, 18.0F, 2.5F, t, STAR_FINALE);
                final Vec3 dir = d;
                KLPowers.later(level, STAR_FINALE - 26, () -> lastStar(level, c, dir));
                KLUltimates.play(level, c, KLSounds.CRYSTAL.get(), 5.0F, 0.6F);
                KLUltimates.play(level, c, KLSounds.TIME.get(), 4.0F, 0.7F);
            }
        }
    }

    static void beat(ServerLevel level, LivingEntity e, Vec3 c, Theme t, int i) {
        switch (t) {
            case SUMI -> {
                // strokes as long as a house, from every side, each in its own direction
                double a = i * 2.17, tilt = Math.sin(i * 1.9) * 7;
                Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a)), mid = c.add(0, 4.5 + Math.sin(i * 2.6) * 2.2, 0).add(turn(d, 1.57).scale(Math.sin(i * 1.3) * 3));
                Vec3 from = mid.subtract(d.scale(13)).add(0, tilt, 0), to = mid.add(d.scale(13)).add(0, -tilt, 0);
                fx(level, INK, from, to, 2.4F, 1, t, 62);
                KLUltimates.play(level, mid, KLSounds.BRUSH.get(), 5.0F, 0.75F + (i % 4) * 0.12F);
                for (LivingEntity x : KLUltimates.enemies(e, c, 15)) {
                    hurt(e, x, 0.6);
                    blind(x, 30);
                    push(x, d.x * 0.25, 0.1, d.z * 0.25);
                    if (i % 3 == 0) {
                        fx(level, INK, mid(x), UP, 1.5F, 2, t, 24);
                    }
                }
            }
            case ITO -> {
                KLUltimates.play(level, c.add(0, 6, 0), KLSounds.THREAD.get(), 4.0F, 0.7F + i * 0.06F);
                fx(level, RING, c.add(0, 0.4 + i * 0.6, 0), UP, 14.0F - i, 0, t, 14);
                for (LivingEntity x : KLUltimates.enemies(e, c, 20)) {
                    hurt(e, x, 0.5 + i * 0.05);
                    fx(level, HIT, mid(x), UP, 1.0F, 0, t, 7);
                }
                fx(level, SHAKE, c, UP, 0.4F + i * 0.1F, 0, t, 0);
            }
            default -> {
                int n = i < 5 ? 1 : 2;
                for (int k = 0; k < n; k++) {
                    double a = i * 2.4 + k * 2.9, r = 1.5 + (i * 4 + k * 7) % 12;
                    Vec3 hit = KLUltimates.ground(level, c.x + Math.cos(a) * r, c.z + Math.sin(a) * r);
                    comet(level, e, hit, k * 4, 1.3F, 0.95, 5.0, t);
                }
            }
        }
    }

    static void finale(ServerLevel level, LivingEntity e, Vec3 c, Theme t) {
        switch (t) {
            case SUMI -> {
                KLUltimates.fx(level, FLASH, c, UP, 0.8F, 0, KLUltimates.WHITE, 0);
                fx(level, INK, c.add(0, 2, 0), UP, 14.0F, 2, t, 54);
                KLUltimates.play(level, c, KLSounds.INK_SPLASH.get(), 8.0F, 0.6F);
                KLNewUlts.cataclysm(level, e, c, t);
                for (LivingEntity x : KLUltimates.enemies(e, c, 16)) {
                    hurt(e, x, 5.2);
                    blind(x, 120);
                    push(x, 0, 0.9, 0);
                }
            }
            case ITO -> {
                // one cut through all of them
                Vec3 f = KLEffects.forward(e), s = turn(f, 1.57);
                fx(level, STREAK, c.add(s.scale(-26)).add(0, 12, 0), c.add(s.scale(26)).add(0, 9, 0), 0.9F, 0, t, 16);
                fx(level, SLASH, c.add(0, 8, 0), f, 8, 12.0F, t, 14);
                KLUltimates.play(level, c.add(0, 8, 0), KLSounds.SNAP.get(), 8.0F, 0.6F);
                for (LivingEntity x : KLUltimates.enemies(e, c, 22)) {
                    fx(level, CUT_X, mid(x), f, 2.6F, 0, t, 12);
                    hurt(e, x, 3.5);
                    push(x, 0, -2.6, 0);
                }
                KLPowers.later(level, 4, () -> {
                    fx(level, SHAKE, c, UP, 3.5F, 0, t, 0);
                    KLNewUlts.cataclysm(level, e, c, t);
                    for (LivingEntity x : KLUltimates.enemies(e, c, 15)) {
                        hurt(e, x, 2.6);
                    }
                });
            }
            default -> {
                KLUltimates.fx(level, FLASH, c, UP, 0.9F, 0, KLUltimates.WHITE, 0);
                fx(level, SHAKE, c, UP, 7.0F, 0, t, 0);
                KLNewUlts.cataclysm(level, e, c, t);
                for (LivingEntity x : KLUltimates.enemies(e, c, 26)) {
                    hurt(e, x, 7.5);
                    Vec3 out = x.position().subtract(c).multiply(1, 0, 1).normalize().scale(2.2);
                    push(x, out.x, 1.2, out.z);
                }
            }
        }
    }

    /** the star that ends the constellation is already on its way before the finale */
    static void lastStar(ServerLevel level, Vec3 c, Vec3 d) {
        fx(level, COMET, c.add(d.scale(34)).add(0, 62, 0), c, 6.5F, 1, Theme.HOSHI, 26);
        KLUltimates.play(level, c.add(0, 20, 0), KLSounds.SUN_FALL.get(), 7.0F, 1.25F);
    }
}
