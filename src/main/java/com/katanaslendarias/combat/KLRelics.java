package com.katanaslendarias.combat;

import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.entity.FallingBladeEntity;
import com.katanaslendarias.entity.TempleBoss;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.registry.KLSounds;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The blades of the bosses (Akatsuki of Kagemaru, Yukikaze of Yukihime, Tenma of Shuten the Demon King) and the plain cut of the
 * Wanderer's Katana: powers, innate skills, passives and ultimates.
 */
final class KLRelics {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final String BLEED = "katanaslendarias_bleed", CHILL = "katanaslendarias_chill";

    private KLRelics() {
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

    private static List<LivingEntity> line(LivingEntity e, Vec3 a, Vec3 b, double r) {
        Vec3 d = b.subtract(a);
        return KLEffects.enemiesAround(e, a.add(b).scale(0.5), d.length() * 0.5 + r + 1).stream().filter(x -> {
            double k = Math.max(0, Math.min(1, mid(x).subtract(a).dot(d) / Math.max(0.1, d.lengthSqr())));
            return mid(x).distanceTo(a.add(d.scale(k))) < r + x.getBbWidth() * 0.5;
        }).toList();
    }

    /** crescents that run along the ground in one direction */
    private static void groundCrescent(ServerLevel level, LivingEntity e, Vec3 o, Vec3 d, int steps, double mult, Theme t, int delay) {
        for (int i = 0; i < steps; i++) {
            final int s = i;
            KLPowers.later(level, delay + i * 2, () -> {
                Vec3 at = o.add(d.scale(2.5 + s * 2.6));
                fx(level, SLASH, at, d, 8, 2.8F, t, 7);
                for (LivingEntity x : KLEffects.enemiesAround(e, at, 2.4)) {
                    if (x.getPersistentData().getLong("katanaslendarias_rc") != level.getGameTime() / 20) {
                        x.getPersistentData().putLong("katanaslendarias_rc", level.getGameTime() / 20);
                        hurt(e, x, mult);
                        push(x, d.x * 0.6, 0.3, d.z * 0.6);
                    }
                }
            });
        }
    }

    private static void freezeHit(ServerLevel level, LivingEntity x, int ticks) {
        if (x instanceof TempleBoss) {
            x.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
        } else {
            KLFour.freeze(level, x, ticks);
        }
        fx(level, SPARKS, mid(x), UP, 10, 0.2F, Theme.YUKI, 10);
    }

    // ------------------------------------------------------------------ powers

    static void powerA(ServerPlayer p, ServerLevel level, Theme t) {
        Vec3 c = p.position(), o = c.add(0, 1.1, 0), f = KLEffects.forward(p);
        switch (t) {
            case AKATSUKI -> {
                // Kagemaru's draw: through all of them, and the cuts arrive after the light
                KLPowers.play(p, KLAnimations.DASH);
                Vec3 to = c.add(f.scale(12));
                for (double k = 12; k > 2 && !level.noCollision(p, p.getBoundingBox().move(to.subtract(c))); k -= 1) {
                    to = c.add(f.scale(k));
                }
                Vec3 end = to;
                fx(level, STREAK, o, end.add(0, 1.1, 0), 0.45F, 0, t, 14);
                p.teleportTo(level, end.x, end.y, end.z, p.getYRot(), p.getXRot());
                p.fallDistance = 0;
                p.getPersistentData().putLong(KLPowers.IFRAME, level.getGameTime() + 10);
                sound(level, c, KLSounds.DRAW.get(), 2.0F, 0.8F);
                List<LivingEntity> hit = line(p, o, end.add(0, 1.1, 0), 2.6);
                KLPowers.later(level, 6, () -> {
                    sound(level, end, KLSounds.CUT_GIANT.get(), 1.8F, 1.2F);
                    for (LivingEntity x : hit) {
                        fx(level, CUT_X, mid(x), f, 2.0F, 0, t, 10);
                        hurt(p, x, 2.2);
                        bleed(level, p, x, 2);
                    }
                });
            }
            case YUKI -> {
                // three lances of ice that pin whatever they reach
                KLPowers.play(p, KLAnimations.CUT2);
                sound(level, o, KLSounds.ICE.get(), 1.6F, 1.3F);
                for (int i = 0; i < 3; i++) {
                    Vec3 d = turn(p.getLookAngle(), (i - 1) * 0.12);
                    Vec3 end = o.add(d.scale(22));
                    final int k = i;
                    KLPowers.later(level, 2 + i * 3, () -> {
                        fx(level, STREAK, o.add(d), end, 0.3F, 0, t, 14);
                        for (LivingEntity x : line(p, o, end, 1.4)) {
                            hurt(p, x, 1.4);
                            freezeHit(level, x, 50);
                        }
                        sound(level, o, KLSounds.SHATTER.get(), 0.8F, 1.6F + k * 0.1F);
                    });
                }
            }
            default -> {
                // the Demon King's hand: everything near is dragged to one point and crushed
                KLPowers.play(p, KLAnimations.CLEAVE);
                Vec3 at = KLPowers.aim(p, 16);
                List<LivingEntity> l = KLEffects.enemiesAround(p, at, 12);
                fx(level, BLACK_HOLE, at.add(0, 1.5, 0), UP, 2.4F, 0, t, 24);
                sound(level, at, KLSounds.BLACKHOLE.get(), 1.8F, 0.8F);
                for (LivingEntity x : l) {
                    fx(level, STREAK, mid(x), at.add(0, 1.5, 0), 0.08F, 0, t, 12);
                    Vec3 d = at.subtract(x.position());
                    push(x, d.x * 0.28, 0.35, d.z * 0.28);
                }
                KLPowers.later(level, 16, () -> {
                    fx(level, PILLAR, at, UP, 14.0F, 2.6F, t, 20);
                    fx(level, DARKFIRE, at.add(0, 0.5, 0), UP, 3.5F, 0, t, 40);
                    fx(level, SHAKE, at, UP, 1.6F, 0, t, 0);
                    KLTerrain.crater(level, at, 2.5, t);
                    sound(level, at, KLSounds.BOOM_MID.get(), 2.4F, 0.6F);
                    for (LivingEntity x : KLEffects.enemiesAround(p, at, 5)) {
                        hurt(p, x, 2.6);
                        push(x, 0, -1.2, 0);
                    }
                });
            }
        }
    }

    static void powerB(ServerPlayer p, ServerLevel level, Theme t) {
        Vec3 c = p.position(), f = KLEffects.forward(p);
        switch (t) {
            case AKATSUKI -> {
                // his swords answer the call and fall where you look
                KLPowers.play(p, KLAnimations.CUT3);
                Vec3 at = KLPowers.aim(p, 28);
                fx(level, GATE, at.add(0, 14, 0), new Vec3(0, -1, 0), 5.0F, 0, t, 56);
                sound(level, at, KLSounds.GATE.get(), 2.0F, 0.8F);
                for (int i = 0; i < 22; i++) {
                    final int k = i;
                    KLPowers.later(level, 8 + i * 2, () -> {
                        Vec3 hit = at.add((level.random.nextDouble() - 0.5) * 8, 0, (level.random.nextDouble() - 0.5) * 8);
                        Vec3 from = at.add((level.random.nextDouble() - 0.5) * 6, 14, (level.random.nextDouble() - 0.5) * 6);
                        level.addFreshEntity(FallingBladeEntity.create(level, p, t, from, hit.subtract(from).normalize().scale(1.8), 1.3F, KLEffects.baseDamage(p) * 0.8F, 1.8F));
                        if (k % 4 == 0) {
                            sound(level, from, KLSounds.SWORD_RAIN.get(), 1.6F, 1.0F);
                        }
                    });
                }
            }
            case YUKI -> {
                // three steps of a dance in the snow: each leaves a ring of frost
                KLPowers.play(p, KLAnimations.DASH);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1));
                for (int i = 0; i < 3; i++) {
                    final int k = i;
                    KLPowers.later(level, i * 6, () -> {
                        Vec3 d = turn(f, (k - 1) * 0.7);
                        Vec3 to = p.position().add(d.scale(4));
                        if (level.noCollision(p, p.getBoundingBox().move(to.subtract(p.position())))) {
                            fx(level, STREAK, p.position().add(0, 1, 0), to.add(0, 1, 0), 0.25F, 0, t, 10);
                            p.teleportTo(level, to.x, to.y, to.z, p.getYRot(), p.getXRot());
                        }
                        Vec3 at = p.position();
                        fx(level, RING, at.add(0, 0.2, 0), UP, 6.0F, 0, t, 14);
                        fx(level, MIST, at, UP, 3.0F, 1.0F, Theme.FROST, 30);
                        sound(level, at, KLSounds.ICE.get(), 1.4F, 1.0F + k * 0.15F);
                        for (LivingEntity x : KLEffects.enemiesAround(p, at, 5)) {
                            hurt(p, x, 0.9);
                            x.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                            chill(level, p, x);
                        }
                    });
                }
            }
            default -> {
                // wings of the abyss: you cross the field, and where you land black fire rises
                KLPowers.play(p, KLAnimations.DASH);
                Vec3 to = ArmorPowers.spot(p, 24);
                fx(level, DARKFIRE, c.add(0, 0.5, 0), UP, 2.0F, 0, t, 24);
                sound(level, c, KLSounds.BLINK.get(), 1.6F, 0.6F);
                if (to == null) {
                    return;
                }
                fx(level, STREAK, c.add(0, 1, 0), to.add(0, 1, 0), 0.5F, 0, t, 14);
                p.teleportTo(level, to.x, to.y, to.z, p.getYRot(), p.getXRot());
                p.fallDistance = 0;
                p.getPersistentData().putLong(KLPowers.IFRAME, level.getGameTime() + 16);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 1));
                fx(level, DARKFIRE, to.add(0, 0.5, 0), UP, 5.0F, 0, t, 60);
                fx(level, RING, to.add(0, 0.2, 0), UP, 8.0F, 0, t, 14);
                sound(level, to, KLSounds.BOOM_SMALL.get(), 2.0F, 0.5F);
                for (LivingEntity x : KLEffects.damageArea(p, to, 6, 2.0F)) {
                    x.igniteForSeconds(6);
                    push(x, 0, 0.6, 0);
                }
            }
        }
    }

    // ------------------------------------------------------------------ innate skills

    static void strike(LivingEntity e, ServerLevel level, Theme t) {
        Vec3 f = KLEffects.forward(e), p = e.position(), o = p.add(0, 1.3, 0);
        switch (t) {
            case HAGANE -> {
                // the wanderer's cut: two quick slashes and a step forward
                for (int i = 0; i < 2; i++) {
                    final int k = i;
                    KLPowers.later(level, i * 4, () -> {
                        Vec3 at = e.position().add(0, 1.1, 0).add(f.scale(2));
                        fx(level, SLASH, at, f, k == 0 ? -30 : 30, 2.6F, t, 8);
                        KLEffects.damageArea(e, at, 2.8, 0.9F);
                        sound(level, at, KLSounds.SWING.get(), 1.0F, 1.1F + k * 0.1F);
                    });
                }
            }
            case AKATSUKI -> {
                // five crescents of blood along the ground
                sound(level, p, KLSounds.CHARGE.get(), 1.5F, 0.9F);
                for (int k = 0; k < 5; k++) {
                    groundCrescent(level, e, o, turn(f, (k - 2) * 0.3), 7, 0.7, t, 4);
                }
                KLPowers.later(level, 4, () -> sound(level, e.position(), KLSounds.SWING.get(), 2.0F, 0.6F));
            }
            case YUKI -> {
                // a flower of ice opens around you
                fx(level, RING, p.add(0, 0.2, 0), UP, 7.0F, 0, t, 16);
                fx(level, DOME, p, UP, 5.0F, 0, t, 14);
                sound(level, p, KLSounds.ICE.get(), 2.0F, 0.9F);
                for (int i = 0; i < 2; i++) {
                    KLPowers.later(level, i * 6, () -> {
                        for (LivingEntity x : KLEffects.damageArea(e, e.position(), 6.5, 0.8F)) {
                            freezeHit(level, x, 30);
                        }
                    });
                }
            }
            default -> {
                // a crown of eight blades turns around you three times
                sound(level, p, KLSounds.SPIN.get(), 1.8F, 0.6F);
                for (int r = 0; r < 12; r++) {
                    final int k = r;
                    KLPowers.later(level, r * 2, () -> {
                        Vec3 c = e.position().add(0, 1.1, 0);
                        for (int b = 0; b < 8; b += 2) {
                            Vec3 d = turn(f, (b + k) * Math.PI / 4);
                            fx(level, SLASH, c.add(d.scale(3.5)), turn(d, Math.PI / 2), 0, 2.2F, t, 5);
                        }
                        for (LivingEntity x : KLEffects.enemiesAround(e, c, 7)) {
                            if (k % 4 == 0) {
                                hurt(e, x, 0.55);
                                x.igniteForSeconds(3);
                            }
                        }
                    });
                }
            }
        }
    }

    // ------------------------------------------------------------------ passives

    static void passive(LivingEntity a, LivingEntity t, ServerLevel level, Theme th, float dealt) {
        switch (th) {
            case AKATSUKI -> bleed(level, a, t, 1);
            case YUKI -> chill(level, a, t);
            case TENMA -> {
                // the king's hunger: part of every blow comes back as life; the weak are finished
                a.heal(dealt * 0.12F);
                if (!(t instanceof TempleBoss) && !(t instanceof ServerPlayer) && t.getHealth() < t.getMaxHealth() * 0.15F && t.isAlive()) {
                    fx(level, CUT_X, mid(t), KLEffects.forward(a), 1.6F, 0, th, 10);
                    KLPassives.quietly(() -> KLEffects.hurt(a, t, t.getHealth() + 10));
                }
            }
            default -> {
            }
        }
    }

    /** four wounds of the crimson blade open together */
    private static void bleed(ServerLevel level, LivingEntity a, LivingEntity t, int add) {
        int n = t.getPersistentData().getInt(BLEED) + add;
        if (n >= 4) {
            t.getPersistentData().putInt(BLEED, 0);
            fx(level, CUT_X, mid(t), UP, 1.6F, 0, Theme.AKATSUKI, 10);
            sound(level, mid(t), KLSounds.SWORD_HIT.get(), 1.2F, 0.7F);
            KLPassives.quietly(() -> KLEffects.hurt(a, t, KLEffects.baseDamage(a) * 1.2F));
        } else {
            t.getPersistentData().putInt(BLEED, n);
        }
    }

    /** the cold builds up; the fifth blow freezes */
    private static void chill(ServerLevel level, LivingEntity a, LivingEntity t) {
        int n = t.getPersistentData().getInt(CHILL) + 1;
        t.setTicksFrozen(Math.min(t.getTicksRequiredToFreeze() + 40, t.getTicksFrozen() + 40));
        if (n >= 5) {
            t.getPersistentData().putInt(CHILL, 0);
            freezeHit(level, t, 40);
            sound(level, mid(t), KLSounds.SHATTER.get(), 1.0F, 1.4F);
            KLPassives.quietly(() -> KLEffects.hurt(a, t, KLEffects.baseDamage(a) * 0.8F));
        } else {
            t.getPersistentData().putInt(CHILL, n);
        }
    }

    // ------------------------------------------------------------------ ultimates

    static void start(ServerLevel level, LivingEntity e, Vec3 c, Theme t) {
        Vec3 back = c.add(KLEffects.forward(e).scale(-18)).add(0, 26, 0);
        switch (t) {
            case AKATSUKI -> {
                // the blood moon rises behind the target
                fx(level, TINT, e.position(), UP, 0.45F, 0, t, 180);
                fx(level, SUN, back, Vec3.ZERO, 9.0F, 0, t, 170);
                fx(level, MIST, c, UP, 16.0F, 2.5F, t, 150);
                KLNetwork.fx(level, SPECTER, e.position(), KLEffects.forward(e), e.getId(), 1, t, 160);
                KLUltimates.play(level, c, KLSounds.MOON_RISE.get(), 6.0F, 1.2F);
                KLUltimates.play(level, c, KLSounds.DREAD.get(), 4.0F, 0.8F);
            }
            case YUKI -> {
                // eternal winter: white sky, a pale moon, snow that cuts
                fx(level, TINT, e.position(), UP, 0.4F, 0, Theme.FROST, 180);
                fx(level, SUN, back, Vec3.ZERO, 8.0F, 0, t, 170);
                fx(level, MIST, c, UP, 20.0F, 3.0F, Theme.FROST, 160);
                KLUltimates.play(level, c, KLSounds.BLIZZARD.get(), 6.0F, 0.9F);
                for (LivingEntity x : KLUltimates.enemies(e, c, 18)) {
                    x.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 3));
                }
            }
            default -> {
                // the end of the sky: night falls in a breath and a black sun opens over the field
                KLUltimates.fx(level, TINT, e.position(), UP, 0.6F, 0, KLUltimates.NIGHT, 200);
                fx(level, SUN, c.add(0, 34, 0), Vec3.ZERO, 12.0F, 0, t, 190);
                fx(level, BLACK_HOLE, c.add(0, 34, 0), UP, 6.0F, 0, t, 190);
                fx(level, MIST, c, UP, 22.0F, 3.5F, t, 170);
                fx(level, AURA, e.position(), UP, 2.2F, 0, t, 170);
                KLUltimates.play(level, c, KLSounds.DREAD.get(), 6.0F, 0.6F);
                KLUltimates.play(level, c, KLSounds.RISER.get(), 5.0F, 0.7F);
            }
        }
    }

    static void beat(ServerLevel level, LivingEntity e, Vec3 c, Theme t, int i) {
        switch (t) {
            case AKATSUKI -> {
                // a ring of crescents runs out from the target, each ring turned a little more
                KLUltimates.play(level, c, KLSounds.CUT_GIANT.get(), 3.0F, 0.8F + (i % 4) * 0.08F);
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4 + i * 0.3;
                    Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                    Vec3 p = c.add(0, 1.2, 0).add(d.scale(2 + (i % 3) * 3));
                    fx(level, SLASH, p, d, 8, 3.0F, t, 8);
                }
                for (LivingEntity x : KLUltimates.enemies(e, c, 14)) {
                    hurt(e, x, 0.55);
                    bleed(level, e, x, 1);
                }
                fx(level, SHAKE, c, UP, 0.5F, 0, t, 0);
            }
            case YUKI -> {
                // icicles fall all over the field
                for (int k = 0; k < 4; k++) {
                    double a = level.random.nextDouble() * Math.PI * 2, r = level.random.nextDouble() * 12;
                    Vec3 hit = KLUltimates.ground(level, c.x + Math.cos(a) * r, c.z + Math.sin(a) * r);
                    Vec3 from = hit.add(Math.sin(i) * 4, 18, Math.cos(i) * 4);
                    level.addFreshEntity(FallingBladeEntity.create(level, e, t, from, hit.subtract(from).normalize().scale(1.9), 1.6F, KLEffects.baseDamage(e) * 0.7F, 2.2F));
                }
                KLUltimates.play(level, c, KLSounds.ICE.get(), 3.0F, 0.8F + (i % 5) * 0.1F);
                for (LivingEntity x : KLUltimates.enemies(e, c, 16)) {
                    hurt(e, x, 0.35);
                    x.setTicksFrozen(Math.min(x.getTicksRequiredToFreeze() + 60, x.getTicksFrozen() + 30));
                }
            }
            default -> {
                // pillars of the abyss rise one after another around the target
                for (int k = 0; k < 2; k++) {
                    double a = i * 2.4 + k * Math.PI, r = 3 + (i * 5 + k * 7) % 11;
                    Vec3 at = KLUltimates.ground(level, c.x + Math.cos(a) * r, c.z + Math.sin(a) * r);
                    fx(level, PILLAR, at, UP, 22.0F, 2.0F, t, 22);
                    fx(level, DARKFIRE, at.add(0, 0.4, 0), UP, 2.5F, 0, t, 40);
                    KLUltimates.play(level, at, KLSounds.BOOM_SMALL.get(), 2.5F, 0.5F + k * 0.1F);
                    for (LivingEntity x : KLEffects.enemiesAround(e, at, 4)) {
                        hurt(e, x, 1.1);
                        push(x, 0, 0.9, 0);
                        x.igniteForSeconds(4);
                    }
                }
                for (LivingEntity x : KLUltimates.enemies(e, c, 18)) {
                    hurt(e, x, 0.3);
                }
                fx(level, SHAKE, c, UP, 0.6F + i * 0.05F, 0, t, 0);
            }
        }
    }

    static void finale(ServerLevel level, LivingEntity e, Vec3 c, Theme t) {
        Vec3 f = KLEffects.forward(e), s = turn(f, Math.PI / 2);
        switch (t) {
            case AKATSUKI -> {
                // one cut as long as the field, red across the moon
                fx(level, STREAK, c.add(s.scale(-24)).add(0, 10, 0), c.add(s.scale(24)).add(0, 4, 0), 0.9F, 0, t, 16);
                fx(level, CUT_X, c.add(0, 3, 0), f, 10.0F, 0, t, 18);
                KLUltimates.fx(level, FLASH, c, UP, 0.8F, 0, KLUltimates.WHITE, 0);
                fx(level, SHAKE, c, UP, 5.0F, 0, t, 0);
                KLUltimates.play(level, c, KLSounds.SWORD_GIANT.get(), 8.0F, 0.6F);
                KLNewUlts.cataclysm(level, e, c, t);
                for (LivingEntity x : KLUltimates.enemies(e, c, 22)) {
                    hurt(e, x, 6.0);
                    bleed(level, e, x, 4);
                    push(x, 0, 1.0, 0);
                }
            }
            case YUKI -> {
                // everything freezes in one breath, and then breaks
                fx(level, DOME, c, UP, 18.0F, 0, t, 24);
                KLUltimates.play(level, c, KLSounds.ICE.get(), 8.0F, 0.6F);
                List<LivingEntity> l = KLUltimates.enemies(e, c, 20);
                for (LivingEntity x : l) {
                    freezeHit(level, x, 24);
                }
                KLPowers.later(level, 20, () -> {
                    KLUltimates.fx(level, FLASH, c, UP, 0.8F, 0, KLUltimates.WHITE, 0);
                    KLUltimates.fx(level, SHATTER, c, UP, 1.0F, 0, KLUltimates.WHITE, 0);
                    KLUltimates.play(level, c, KLSounds.SHATTER.get(), 8.0F, 0.7F);
                    fx(level, SHAKE, c, UP, 4.0F, 0, t, 0);
                    KLNewUlts.cataclysm(level, e, c, t);
                    for (LivingEntity x : l) {
                        if (x.isAlive()) {
                            hurt(e, x, 6.5);
                            push(x, 0, 0.8, 0);
                        }
                    }
                });
            }
            default -> {
                // the black sun falls: a cross of the abyss and the earth opens
                fx(level, SUN, c.add(0, 34, 0), c, 10.0F, 1.0F, t, 14);
                KLPowers.later(level, 14, () -> {
                    KLUltimates.fx(level, FLASH, c, UP, 1.0F, 0, KLUltimates.WHITE, 0);
                    fx(level, CUT_X, c.add(0, 4, 0), f, 14.0F, 0, t, 20);
                    fx(level, PILLAR, c, UP, 60.0F, 8.0F, t, 30);
                    fx(level, SHAKE, c, UP, 8.0F, 0, t, 0);
                    KLUltimates.play(level, c, KLSounds.BOOM_BIG.get(), 10.0F, 0.5F);
                    KLUltimates.play(level, c, KLSounds.NOVA.get(), 8.0F, 0.6F);
                    KLNewUlts.cataclysm(level, e, c, t);
                    for (LivingEntity x : KLUltimates.enemies(e, c, 28)) {
                        hurt(e, x, 9.0);
                        x.igniteForSeconds(8);
                        Vec3 out = x.position().subtract(c).multiply(1, 0, 1).normalize().scale(2.4);
                        push(x, out.x, 1.4, out.z);
                    }
                });
            }
        }
    }
}
