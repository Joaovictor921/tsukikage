package com.katanaslendarias.combat;

import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.entity.FallingBladeEntity;
import com.katanaslendarias.item.Technique;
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
import net.minecraft.world.phys.Vec3;

/** The ten techniques of the Wanderer's Katana, from one star to five. Damage grows with the edge of the katana itself. */
public final class KLTechniques {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private KLTechniques() {
    }

    private static void fx(ServerLevel l, int kind, Vec3 pos, Vec3 vec, float a, float b, Theme t, int life) {
        KLNetwork.fx(l, kind, pos, vec, a, b, t, life);
    }

    private static void sound(ServerLevel l, Vec3 at, SoundEvent s, float v, float pitch) {
        l.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, v, pitch);
    }

    private static void hurt(ServerPlayer p, LivingEntity x, double mult) {
        KLEffects.hurt(p, x, (float) (KLEffects.baseDamage(p) * mult));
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

    public static void use(ServerPlayer p, ServerLevel level, Technique tech) {
        Theme t = tech.theme;
        Vec3 c = p.position(), o = c.add(0, 1.1, 0), f = KLEffects.forward(p);
        switch (tech) {
            case IAI -> {
                // one step and one cut, faster than the eye
                KLPowers.play(p, KLAnimations.DASH);
                Vec3 to = c.add(f.scale(7));
                if (!level.noCollision(p, p.getBoundingBox().move(to.subtract(c)))) {
                    to = c.add(f.scale(3));
                }
                fx(level, STREAK, o, to.add(0, 1.1, 0), 0.25F, 0, t, 10);
                p.teleportTo(level, to.x, to.y, to.z, p.getYRot(), p.getXRot());
                p.getPersistentData().putLong(KLPowers.IFRAME, level.getGameTime() + 8);
                sound(level, c, KLSounds.DRAW.get(), 1.4F, 1.3F);
                for (LivingEntity x : lineHits(p, o, to.add(0, 1.1, 0), 2.0)) {
                    fx(level, CUT_X, mid(x), f, 1.4F, 0, t, 9);
                    hurt(p, x, 1.6);
                }
            }
            case KAZE -> {
                // a crescent of wind that runs along the ground
                KLPowers.play(p, KLAnimations.CUT2);
                sound(level, o, KLSounds.SWING.get(), 1.4F, 0.8F);
                for (int i = 0; i < 6; i++) {
                    final int k = i;
                    KLPowers.later(level, 2 + i * 2, () -> {
                        Vec3 at = o.add(f.scale(2 + k * 2.4));
                        fx(level, SLASH, at, f, 0, 2.4F + k * 0.25F, t, 7);
                        for (LivingEntity x : KLEffects.damageArea(p, at, 2.2, 0.45F)) {
                            push(x, f.x * 0.6, 0.25, f.z * 0.6);
                        }
                    });
                }
            }
            case HOMURA -> {
                // three cuts of fire, and everything they touch burns
                KLPowers.play(p, KLAnimations.CUT3);
                for (int i = 0; i < 3; i++) {
                    final int k = i;
                    KLPowers.later(level, i * 4, () -> {
                        Vec3 at = p.position().add(0, 1.1, 0).add(f.scale(2.5));
                        fx(level, SLASH, at, f, -45 + k * 45, 3.6F, t, 9);
                        sound(level, at, KLSounds.FIRE_WHOOSH.get(), 1.2F, 0.9F + k * 0.1F);
                        for (LivingEntity x : KLEffects.damageArea(p, at, 3.6, 0.7F)) {
                            x.igniteForSeconds(6);
                        }
                    });
                }
            }
            case KAGE -> {
                // from the shadow behind the nearest enemy
                LivingEntity x = KLPowers.target(p, 18);
                if (x == null) {
                    x = KLEffects.enemiesAround(p, c, 14).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
                }
                if (x == null) {
                    return;
                }
                Vec3 back = x.position().subtract(KLEffects.forward(x).scale(1.6));
                fx(level, MIST, c, UP, 2.0F, 1.5F, Theme.SHADOW, 20);
                p.teleportTo(level, back.x, back.y, back.z, x.getYRot(), 0);
                sound(level, back, KLSounds.BLINK.get(), 1.4F, 0.7F);
                KLPowers.play(p, KLAnimations.CUT1);
                final LivingEntity v = x;
                KLPowers.later(level, 3, () -> {
                    fx(level, CUT_X, mid(v), KLEffects.forward(p), 1.8F, 0, t, 10);
                    hurt(p, v, 2.4);
                    v.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
                });
            }
            case RAIKO -> {
                // the sky answers the blade: a bolt on each of six enemies
                KLPowers.play(p, KLAnimations.CLEAVE);
                List<LivingEntity> l = KLEffects.enemiesAround(p, c, 16).stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p))).limit(6).toList();
                fx(level, AURA, c, UP, 1.4F, 0, t, 20);
                sound(level, c, KLSounds.ELECTRIC.get(), 1.5F, 1.0F);
                for (int i = 0; i < l.size(); i++) {
                    LivingEntity x = l.get(i);
                    KLPowers.later(level, 6 + i * 3, () -> {
                        if (!x.isAlive()) {
                            return;
                        }
                        fx(level, LIGHTNING, x.position().add(0, 24, 0), x.position(), 1.0F, 0, t, 8);
                        sound(level, x.position(), KLSounds.THUNDER.get(), 1.6F, 1.1F);
                        hurt(p, x, 2.2);
                        x.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                    });
                }
            }
            case TSURUGI -> {
                // swords of light fall where you look
                KLPowers.play(p, KLAnimations.CUT3);
                Vec3 at = KLPowers.aim(p, 26);
                fx(level, GATE, at.add(0, 14, 0), new Vec3(0, -1, 0), 4.5F, 0, t, 46);
                sound(level, at, KLSounds.SWORD_RAIN.get(), 2.0F, 1.0F);
                for (int i = 0; i < 16; i++) {
                    KLPowers.later(level, 8 + i * 2, () -> {
                        Vec3 hit = at.add((level.random.nextDouble() - 0.5) * 7, 0, (level.random.nextDouble() - 0.5) * 7);
                        Vec3 from = at.add((level.random.nextDouble() - 0.5) * 5, 14, (level.random.nextDouble() - 0.5) * 5);
                        level.addFreshEntity(FallingBladeEntity.create(level, p, t, from, hit.subtract(from).normalize().scale(1.7), 1.2F,
                            KLEffects.baseDamage(p) * 0.7F, 1.6F));
                    });
                }
            }
            case TATSUMAKI -> {
                // you become a whirlwind of steel that pulls everything in
                KLPowers.play(p, KLAnimations.CLEAVE);
                fx(level, TORNADO, c, UP, 4.5F, 7.0F, t, 60);
                sound(level, c, KLSounds.TORNADO.get(), 1.8F, 1.2F);
                for (int i = 0; i < 10; i++) {
                    final int k = i;
                    KLPowers.later(level, i * 6, () -> {
                        Vec3 at = p.position();
                        fx(level, SLASH, at.add(0, 1.1, 0), turn(f, k * 1.3), k * 36, 4.6F, Theme.HAGANE, 6);
                        sound(level, at, KLSounds.SPIN.get(), 1.0F, 1.0F + k * 0.04F);
                        for (LivingEntity x : KLEffects.enemiesAround(p, at, 7)) {
                            Vec3 in = at.subtract(x.position()).multiply(1, 0, 1).normalize();
                            push(x, in.x * 0.35, 0.2, in.z * 0.35);
                            hurt(p, x, 0.55);
                        }
                    });
                }
                KLPowers.later(level, 62, () -> {
                    fx(level, RING, p.position().add(0, 0.3, 0), UP, 9.0F, 0, t, 14);
                    for (LivingEntity x : KLEffects.damageArea(p, p.position(), 8, 1.8F)) {
                        Vec3 out = x.position().subtract(p.position()).multiply(1, 0, 1).normalize();
                        push(x, out.x * 1.6, 0.7, out.z * 1.6);
                    }
                });
            }
            case MIKAZUKI -> {
                // one crescent as wide as a house, cutting everything in its path
                KLPowers.play(p, KLAnimations.CUT2);
                sound(level, o, KLSounds.CHARGE.get(), 1.6F, 1.2F);
                KLPowers.later(level, 6, () -> sound(level, o, KLSounds.CUT_GIANT.get(), 2.0F, 1.1F));
                for (int i = 0; i < 9; i++) {
                    final int k = i;
                    KLPowers.later(level, 6 + i * 2, () -> {
                        Vec3 at = o.add(f.scale(2 + k * 2.8));
                        fx(level, SLASH, at, f, 0, 7.0F, t, 8);
                        for (LivingEntity x : KLEffects.enemiesAround(p, at, 6.5)) {
                            if (x.getPersistentData().getLong("katanaslendarias_mk") != level.getGameTime() / 40) {
                                x.getPersistentData().putLong("katanaslendarias_mk", level.getGameTime() / 40);
                                hurt(p, x, 3.0);
                                push(x, f.x * 1.2, 0.4, f.z * 1.2);
                            }
                        }
                    });
                }
                KLTerrain.trench(level, c.add(f.scale(3)), c.add(f.scale(22)), 1.6, Theme.LUNAR);
            }
            case KYOSHIN -> {
                // a giant of shadow rises behind you and cuts the whole field in front
                KLPowers.play(p, KLAnimations.CLEAVE);
                KLNetwork.fx(level, SPECTER, c, f, p.getId(), 0, t, 42);
                sound(level, c, KLSounds.SPECTER.get(), 2.4F, 0.8F);
                KLPowers.later(level, 18, () -> {
                    Vec3 at = p.position();
                    fx(level, SLASH, at.add(f.scale(6)).add(0, 4, 0), f, 88, 9.0F, t, 10);
                    fx(level, SHAKE, at, UP, 2.5F, 0, t, 0);
                    KLTerrain.trench(level, at.add(f.scale(3)), at.add(f.scale(18)), 2.0, t);
                    sound(level, at, KLSounds.SWORD_GIANT.get(), 3.0F, 0.8F);
                    for (LivingEntity x : KLEffects.enemiesAround(p, at.add(f.scale(9)), 11)) {
                        Vec3 d = x.position().subtract(at);
                        double along = d.dot(f);
                        if (along > -1 && along < 19 && d.subtract(f.scale(along)).multiply(1, 0, 1).length() < 4.5) {
                            hurt(p, x, 5.0);
                            push(x, f.x * 1.4, 0.8, f.z * 1.4);
                        }
                    }
                });
            }
            case TENBATSU -> {
                // judgement from the sky: a burning star falls where you point
                KLPowers.play(p, KLAnimations.CUT3);
                Vec3 at = KLUltimates.below(level, KLPowers.aim(p, 32));
                Vec3 sky = at.add(f.scale(-14)).add(0, 40, 0);
                fx(level, GATE, at.add(0, 0.2, 0), UP, 6.0F, 0, t, 40);
                fx(level, SUN, sky, at, 2.4F, 1.0F, t, 30);
                sound(level, at, KLSounds.SUN_FALL.get(), 3.0F, 1.2F);
                KLPowers.later(level, 30, () -> {
                    fx(level, BLAST, at, UP, 8.0F, 1, t, 0);
                    fx(level, SHAKE, at, UP, 3.0F, 0, t, 0);
                    KLTerrain.crater(level, at, 5.0, t);
                    sound(level, at, KLSounds.BOOM_MID.get(), 3.0F, 0.9F);
                    for (LivingEntity x : KLEffects.enemiesAround(p, at, 9)) {
                        hurt(p, x, 6.0 * (1 - x.distanceToSqr(at) / 120));
                        x.igniteForSeconds(5);
                        Vec3 out = x.position().subtract(at).multiply(1, 0, 1).normalize();
                        push(x, out.x * 1.3, 0.9, out.z * 1.3);
                    }
                });
            }
        }
    }

    private static List<LivingEntity> lineHits(ServerPlayer p, Vec3 a, Vec3 b, double r) {
        Vec3 d = b.subtract(a);
        return KLEffects.enemiesAround(p, a.add(b).scale(0.5), d.length() * 0.5 + r + 1).stream().filter(x -> {
            double k = Math.max(0, Math.min(1, mid(x).subtract(a).dot(d) / Math.max(0.1, d.lengthSqr())));
            return mid(x).distanceTo(a.add(d.scale(k))) < r + x.getBbWidth() * 0.5;
        }).toList();
    }
}
