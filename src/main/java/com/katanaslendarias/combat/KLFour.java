package com.katanaslendarias.combat;

import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.item.KatanaItem;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.registry.KLSounds;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Everything the katanas of the blossom, the temple bell, the phoenix and the lord of time do: powers, innate skills, passives, ultimates. */
@EventBusSubscriber(modid = KatanasLendarias.MODID)
public final class KLFour {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final String REBORN = "katanaslendarias_reborn", TOLLS = "katanaslendarias_tolls";
    private static final int REBORN_TICKS = 3600;

    private KLFour() {
    }

    // ------------------------------------------------------------------ helpers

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

    private static void away(LivingEntity x, Vec3 c, double out, double up) {
        Vec3 d = x.position().subtract(c).multiply(1, 0, 1);
        d = d.lengthSqr() < 1.0E-4 ? Vec3.ZERO : d.normalize().scale(out);
        push(x, d.x, up, d.z);
    }

    private static void slow(LivingEntity x, int ticks, int level) {
        x.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level, false, true));
    }

    /** stands perfectly still for a while, in the air too */
    static void freeze(ServerLevel level, LivingEntity x, int ticks) {
        Vec3 at = x.position();
        for (int i = 0; i < ticks; i++) {
            KLPowers.later(level, i, () -> {
                if (!x.isAlive() || x.position().distanceToSqr(at) > 9) {
                    return;
                }
                push(x, 0, 0, 0);
                x.fallDistance = 0;
                if (!(x instanceof Player)) {
                    x.setPos(at.x, at.y, at.z);
                }
                if (x instanceof Mob m) {
                    m.getNavigation().stop();
                }
            });
        }
        slow(x, ticks, 9);
        x.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 4, false, false));
    }

    // ------------------------------------------------------------------ powers (B and N)

    static void powerA(ServerPlayer p, ServerLevel level, Theme t) {
        switch (t) {
            case SAKURA -> {
                // a river of petals runs to the aim and keeps cutting on the way
                KLPowers.play(p, KLAnimations.CUT2);
                Vec3 from = p.position().add(0, 1.2, 0).add(KLEffects.forward(p)), to = KLPowers.aim(p, 22), d = to.subtract(from);
                fx(level, BLOSSOM, from, to, 1.5F, 2, t, 34);
                sound(level, from, KLSounds.PETAL_BURST.get(), 1.4F, 1.1F);
                for (int i = 0; i < 6; i++) {
                    final int k = i;
                    KLPowers.later(level, 3 + i * 4, () -> {
                        Vec3 at = from.add(d.scale((k + 1) / 6.0));
                        fx(level, SLASH, at, d, k % 2 == 0 ? 35 : -35, 1.9F, t, 7);
                        for (LivingEntity x : KLEffects.damageArea(p, at, 3.0, 0.45F)) {
                            fx(level, HIT, x.position().add(0, x.getBbHeight() * 0.55, 0), d, 0.8F, 0, t, 7);
                        }
                        sound(level, at, KLSounds.SWING.get(), 0.7F, 1.35F);
                    });
                }
            }
            case BELL -> {
                // walls of sound rolling forward
                KLPowers.play(p, KLAnimations.CLEAVE);
                Vec3 f = KLEffects.forward(p), o = p.position().add(0, 1.2, 0);
                KLPowers.later(level, 9, () -> sound(level, o, KLSounds.BELL.get(), 2.2F, 0.95F));
                for (int i = 0; i < 9; i++) {
                    final int k = i;
                    KLPowers.later(level, 10 + i * 2, () -> {
                        Vec3 at = o.add(f.scale(2 + k * 2.2));
                        fx(level, RING, at, f, 2.0F + k * 0.45F, 0, t, 9);
                        for (LivingEntity x : KLEffects.enemiesAround(p, at, 2.6 + k * 0.2)) {
                            hurt(p, x, 0.42);
                            push(x, f.x * 0.9, 0.25, f.z * 0.9);
                            slow(x, 40, 2);
                        }
                    });
                }
            }
            case PHOENIX -> {
                // seven burning feathers, thrown like knives
                KLPowers.play(p, KLAnimations.CUT3);
                Vec3 o = p.position().add(0, 1.4, 0), aim = KLPowers.aim(p, 26), d = aim.subtract(o);
                sound(level, o, KLSounds.FIRE_WHOOSH.get(), 1.4F, 1.2F);
                for (int i = 0; i < 7; i++) {
                    double a = (i - 3) * 0.09;
                    Vec3 dir = new Vec3(d.x * Math.cos(a) - d.z * Math.sin(a), d.y, d.x * Math.sin(a) + d.z * Math.cos(a));
                    Vec3 to = o.add(dir);
                    int wait = 5 + Math.abs(i - 3), travel = Math.max(3, (int) (d.length() / 2.4));
                    KLPowers.later(level, wait, () -> fx(level, FIREBIRD, o, to, 0.9F, 2, t, travel));
                    KLPowers.later(level, wait + travel, () -> {
                        fx(level, DOME, to, UP, 2.4F, 0, t, 12);
                        KLTerrain.crater(level, to, 1.2, t);
                        for (LivingEntity x : KLEffects.damageArea(p, to, 2.4, 0.5F)) {
                            x.igniteForSeconds(6);
                        }
                    });
                }
            }
            default -> {
                // everything at the aim stops; when time goes on, it takes all the cuts at once
                KLPowers.play(p, KLAnimations.CUT1);
                Vec3 c = KLPowers.aim(p, 24);
                List<LivingEntity> held = KLEffects.enemiesAround(p, c, 6.5);
                fx(level, CLOCK, KLUltimates.below(level, c).add(0, 0.15, 0), UP, 6.0F, 0, t, 64);
                sound(level, c, KLSounds.TIME.get(), 1.2F, 1.25F);
                held.forEach(x -> freeze(level, x, 60));
                for (int i = 0; i < 3; i++) {
                    KLPowers.later(level, 12 + i * 16, () -> sound(level, c, KLSounds.TICK.get(), 2.0F, 1.0F));
                }
                KLPowers.later(level, 62, () -> {
                    for (LivingEntity x : held) {
                        if (x.isAlive()) {
                            fx(level, CUT_X, x.position().add(0, x.getBbHeight() * 0.5, 0), UP, 2.0F, 0, t, 10);
                            hurt(p, x, 2.0);
                        }
                    }
                    sound(level, c, KLSounds.CUT_GIANT.get(), 1.6F, 1.2F);
                });
            }
        }
    }

    static void powerB(ServerPlayer p, ServerLevel level, Theme t) {
        Vec3 c = p.position();
        switch (t) {
            case SAKURA -> {
                KLPowers.play(p, KLAnimations.CUT3);
                fx(level, BLOSSOM, c.add(0, 1, 0), Vec3.ZERO, 7.0F, -1, t, 70);
                fx(level, BLOSSOM, c, Vec3.ZERO, 3.2F, 3.0F, t, 120);
                sound(level, c, KLSounds.PETAL_BURST.get(), 1.8F, 0.9F);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 2));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 0));
                for (LivingEntity x : KLEffects.damageArea(p, c, 7, 0.8F)) {
                    x.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                    if (x instanceof Mob m) {
                        m.setTarget(null);
                    }
                    away(x, c, 1.0, 0.35);
                }
            }
            case BELL -> {
                KLPowers.play(p, KLAnimations.CLEAVE);
                KLPowers.later(level, 11, () -> {
                    Vec3 at = p.position();
                    toll(level, p, at, 10, 1.1, 1.0F);
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 2));
                    p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 2));
                    for (LivingEntity x : KLEffects.enemiesAround(p, at, 10)) {
                        freeze(level, x, 30);
                        x.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 1));
                    }
                });
            }
            case PHOENIX -> {
                KLPowers.play(p, KLAnimations.AIR);
                fx(level, FIREBIRD, c.add(0, 0.5, 0), c.add(0, 12, 0), 1.5F, 1, t, 18);
                fx(level, DOME, c, UP, 6.0F, 0, t, 18);
                sound(level, c, KLSounds.FIRE_WHOOSH.get(), 2.0F, 0.8F);
                sound(level, c, KLSounds.PHOENIX.get(), 0.9F, 1.25F);
                push(p, p.getDeltaMovement().x, 1.15, p.getDeltaMovement().z);
                p.heal(p.getMaxHealth() * 0.25F);
                p.clearFire();
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0));
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
                for (LivingEntity x : KLEffects.damageArea(p, c, 6.5, 1.3F)) {
                    x.igniteForSeconds(8);
                    away(x, c, 1.4, 0.7);
                }
            }
            default -> rewind(p, level);
        }
    }

    /** one stroke of the bell: rings on the ground, damage and a push */
    private static void toll(ServerLevel level, LivingEntity e, Vec3 c, double r, double mult, float pitch) {
        for (int i = 0; i < 3; i++) {
            final int k = i;
            KLPowers.later(level, i * 3, () -> fx(level, RING, c.add(0, 0.3 + k * 0.5, 0), UP, (float) Math.min(16.5, r * (1 - k * 0.18)), 0, Theme.BELL, 16));
        }
        fx(level, SHAKE, c, UP, 1.4F, 0, Theme.BELL, 0);
        sound(level, c, KLSounds.BELL.get(), 3.0F, pitch);
        for (LivingEntity x : KLEffects.enemiesAround(e, c, r)) {
            hurt(e, x, mult);
            away(x, c, 0.5, 0.25);
            slow(x, 50, 3);
        }
    }

    // ------------------------------------------------------------------ the last four seconds of whoever carries the katana of time

    private record Moment(ResourceKey<Level> dim, Vec3 pos, float yaw, float pitch, float hp) {
    }

    private static final Map<Player, Deque<Moment>> PAST = new WeakHashMap<>();

    @SubscribeEvent
    public static void remember(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 4 != 0) {
            return;
        }
        if (!p.isAlive() || !(p.getMainHandItem().getItem() instanceof KatanaItem k) || k.theme() != Theme.CHRONO) {
            PAST.remove(p);
            return;
        }
        Deque<Moment> q = PAST.computeIfAbsent(p, x -> new ArrayDeque<>());
        q.addLast(new Moment(p.level().dimension(), p.position(), p.getYRot(), p.getXRot(), p.getHealth()));
        while (q.size() > 20) {
            q.removeFirst();
        }
    }

    private static void rewind(ServerPlayer p, ServerLevel level) {
        KLPowers.play(p, KLAnimations.CUT2);
        Deque<Moment> q = PAST.get(p);
        sound(level, p.position(), KLSounds.REWIND.get(), 1.6F, 1.5F);
        fx(level, CLOCK, p.position().add(0, 0.12, 0), UP, 3.0F, 0, Theme.CHRONO, 30);
        if (q == null || q.isEmpty() || q.peekFirst().dim != level.dimension()) {
            p.heal(6);
            return;
        }
        List<Moment> path = new ArrayList<>(q);
        KLPowers.later(level, 10, () -> {
            if (!p.isAlive() || path.get(0).dim != p.level().dimension()) {
                return;
            }
            float best = Math.max(p.getHealth(), path.get(0).hp);
            for (int i = path.size() - 1; i > 0; i--) {
                best = Math.max(best, path.get(i).hp);
                Vec3 a = path.get(i).pos, b = path.get(i - 1).pos;
                if (a.distanceToSqr(b) > 0.02) {
                    fx(level, STREAK, a.add(0, 1, 0), b.add(0, 1, 0), 0.12F, 0, Theme.CHRONO, 16);
                }
            }
            Vec3 old = p.position();
            fx(level, DOME, old, UP, 4.0F, 0, Theme.CHRONO, 14);
            for (LivingEntity x : KLEffects.damageArea(p, old, 5, 1.2F)) {
                freeze(level, x, 40);
            }
            Moment m = path.get(0);
            p.teleportTo(level, m.pos.x, m.pos.y, m.pos.z, m.yaw, m.pitch);
            p.setHealth(Math.min(p.getMaxHealth(), best));
            p.fallDistance = 0;
            p.clearFire();
            p.removeEffect(MobEffects.POISON);
            p.removeEffect(MobEffects.WITHER);
            PAST.remove(p);
            fx(level, CLOCK, m.pos.add(0, 0.12, 0), UP, 3.0F, 0, Theme.CHRONO, 26);
            sound(level, m.pos, KLSounds.BLINK.get(), 1.2F, 0.8F);
        });
    }

    // ------------------------------------------------------------------ innate skills

    static void strike(LivingEntity e, ServerLevel level, Theme t) {
        Vec3 f = KLEffects.forward(e), p = e.position(), front = p.add(f.scale(3)).add(0, 1, 0);
        switch (t) {
            case SAKURA -> {
                fx(level, BLOSSOM, p, Vec3.ZERO, 4.0F, 3.2F, t, 46);
                sound(level, p, KLSounds.PETAL_BURST.get(), 1.4F, 1.15F);
                for (int i = 0; i < 5; i++) {
                    final int k = i;
                    KLPowers.later(level, i * 3, () -> {
                        double a = k * Math.PI * 2 / 5;
                        Vec3 d = new Vec3(f.x * Math.cos(a) - f.z * Math.sin(a), 0, f.x * Math.sin(a) + f.z * Math.cos(a));
                        fx(level, SLASH, e.position().add(0, 1.1, 0), d, k % 2 == 0 ? 18 : -18, 3.4F, t, 9);
                        KLEffects.damageArea(e, e.position().add(0, 1, 0), 4.6, 0.5F);
                        sound(level, e.position(), KLSounds.SWING.get(), 0.9F, 1.1F + k * 0.06F);
                    });
                }
            }
            case BELL -> {
                toll(level, e, p.add(f.scale(2)), 8, 1.9, 0.8F);
                sound(level, p, KLSounds.BELL_BIG.get(), 0.9F, 1.35F);
                KLTerrain.crater(level, p.add(f.scale(3)), 2.6, t);
                for (LivingEntity x : KLEffects.enemiesAround(e, p, 8)) {
                    freeze(level, x, 24);
                }
            }
            case PHOENIX -> {
                Vec3 to = p.add(f.scale(20)).add(0, 2, 0);
                fx(level, FIREBIRD, p.add(0, 1.4, 0), to, 2.3F, 1, t, 18);
                sound(level, p, KLSounds.PHOENIX.get(), 1.3F, 1.1F);
                sound(level, p, KLSounds.FIRE_WHOOSH.get(), 1.8F, 0.9F);
                for (int i = 1; i <= 7; i++) {
                    final int k = i;
                    KLPowers.later(level, i * 2, () -> {
                        Vec3 at = p.add(f.scale(k * 2.6)).add(0, 1, 0);
                        for (LivingEntity x : KLEffects.damageArea(e, at, 3.2, 0.75F)) {
                            x.igniteForSeconds(8);
                            push(x, f.x * 0.8, 0.45, f.z * 0.8);
                        }
                    });
                }
                KLTerrain.trench(level, p.add(f.scale(3)), p.add(f.scale(18)), 1.2, t);
            }
            default -> {
                // the same cut, again and again: seconds echo
                for (int i = 0; i < 4; i++) {
                    final int k = i;
                    KLPowers.later(level, i * 11, () -> {
                        fx(level, SLASH, front, f, -30 + k * 25, 3.2F + k * 0.3F, t, 10);
                        fx(level, RING, front, f, 2.5F + k * 0.5F, 0, t, 10);
                        sound(level, front, KLSounds.TICK.get(), 1.8F, 1.0F);
                        sound(level, front, KLSounds.SWING.get(), 1.0F, 0.9F);
                        for (LivingEntity x : KLEffects.damageArea(e, front, 4.2, 0.75F)) {
                            slow(x, 30, 4);
                        }
                    });
                }
            }
        }
    }

    // ------------------------------------------------------------------ passives

    static void passive(LivingEntity a, LivingEntity t, ServerLevel level, Theme th, float dealt) {
        Vec3 c = t.position().add(0, t.getBbHeight() * 0.5, 0);
        switch (th) {
            case SAKURA -> {
                if (a.getRandom().nextFloat() < 0.3F) {
                    fx(level, BLOSSOM, c, Vec3.ZERO, 2.0F, -1, th, 34);
                    KLEffects.hurt(a, t, dealt * 0.4F);
                }
            }
            case BELL -> {
                int n = a.getPersistentData().getInt(TOLLS) + 1;
                a.getPersistentData().putInt(TOLLS, n % 4);
                if (n >= 4) {
                    fx(level, RING, t.position().add(0, 0.4, 0), UP, 5.0F, 0, th, 12);
                    sound(level, c, KLSounds.BELL_SMALL.get(), 1.2F, 0.9F);
                    for (LivingEntity x : KLEffects.enemiesAround(a, t.position(), 5)) {
                        KLEffects.hurt(a, x, dealt * 0.5F);
                        slow(x, 40, 3);
                    }
                }
            }
            case PHOENIX -> {
                t.igniteForSeconds(5);
                a.heal(dealt * 0.06F);
            }
            default -> {
                slow(t, 40, 2);
                if (a.getRandom().nextFloat() < 0.35F) {
                    // the echo of the blow
                    KLPowers.later(level, 16, () -> {
                        if (t.isAlive()) {
                            fx(level, CUT_X, t.position().add(0, t.getBbHeight() * 0.5, 0), UP, 1.0F, 0, th, 8);
                            KLPassives.quietly(() -> KLEffects.hurt(a, t, dealt * 0.5F));
                        }
                    });
                }
            }
        }
    }

    /** the phoenix does not die: once every three minutes */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            || !(p.getMainHandItem().getItem() instanceof KatanaItem k) || k.theme() != Theme.PHOENIX) {
            return;
        }
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime(), ready = p.getPersistentData().getLong(REBORN);
        if (ready > now && ready - now <= REBORN_TICKS) {
            return;
        }
        event.setCanceled(true);
        p.getPersistentData().putLong(REBORN, now + REBORN_TICKS);
        p.getPersistentData().putLong(KLPowers.IFRAME, now + 50);
        p.setHealth(p.getMaxHealth() * 0.6F);
        p.removeAllEffects();
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2));
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
        p.displayClientMessage(Component.translatable("hud.katanaslendarias.reborn").withStyle(ChatFormatting.GOLD), true);
        Vec3 c = p.position();
        fx(level, FIREBIRD, c, c.add(0, 16, 0), 2.6F, 1, Theme.PHOENIX, 26);
        fx(level, DOME, c, UP, 8.0F, 0, Theme.PHOENIX, 20);
        fx(level, SHAKE, c, UP, 2.0F, 0, Theme.PHOENIX, 0);
        sound(level, c, KLSounds.PHOENIX.get(), 2.0F, 1.0F);
        sound(level, c, KLSounds.FIRE_WHOOSH.get(), 2.5F, 0.7F);
        for (LivingEntity x : KLEffects.damageArea(p, c, 8, 2.0F)) {
            x.igniteForSeconds(10);
            away(x, c, 1.8, 0.8);
        }
    }

    // ------------------------------------------------------------------ ultimates: start, beats, finale (driven by KLNewUlts)

    /** ticks from the start event to the finale of each scene; the effects are drawn on the same clock */
    private static final int FINALE = 122, FIRE_FINALE = 140;

    static void start(ServerLevel level, LivingEntity e, Vec3 c, Theme t) {
        switch (t) {
            case SAKURA -> {
                fx(level, TREE, c, Vec3.ZERO, 22.0F, 0, t, FINALE + 26);
                fx(level, BLOSSOM, c, Vec3.ZERO, 17.0F, 15.0F, t, FINALE + 8);
                fx(level, MIST, c, UP, 14.0F, 2.5F, t, FINALE);
                KLUltimates.play(level, c, KLSounds.FOREST.get(), 4.0F, 1.1F);
            }
            case BELL -> {
                fx(level, BRONZE, c.add(0, 17, 0), c, 5.2F, 0, t, FINALE + 46);
                fx(level, MIST, c, UP, 17.0F, 3.5F, t, FINALE);
                KLUltimates.play(level, c.add(0, 10, 0), KLSounds.GATE.get(), 4.0F, 0.6F);
                KLUltimates.play(level, c, KLSounds.QUAKE.get(), 2.5F, 0.7F);
            }
            case PHOENIX -> {
                Vec3 from = e.position().add(0, 1, 0);
                fx(level, FIREBIRD, from, c, 5.6F, 0, t, FIRE_FINALE);
                fx(level, AURA, from, UP, 1.6F, 0, t, 120);
                fx(level, MIST, c, UP, 20.0F, 4.0F, t, FIRE_FINALE);
                KLUltimates.play(level, from, KLSounds.PHOENIX.get(), 7.0F, 0.85F);
                KLUltimates.play(level, from, KLSounds.FIRE_WHOOSH.get(), 5.0F, 0.7F);
            }
            default -> {
                Vec3 to = new Vec3(e.getX() - c.x, 0, e.getZ() - c.z);
                to = to.lengthSqr() < 1 ? KLEffects.forward(e).scale(-1) : to.normalize();
                // the great clock stands behind the target, a second one lies under it
                fx(level, CLOCK, c.add(to.scale(-11)).add(0, 12, 0), to.add(0, -0.18, 0), 12.0F, 12, t, FINALE + 8);
                fx(level, CLOCK, c.add(0, 0.2, 0), UP, 15.0F, 12, t, FINALE + 4);
                fx(level, MIST, c, UP, 18.0F, 2.5F, t, FINALE);
                KLUltimates.play(level, c, KLSounds.TIME.get(), 6.0F, 0.85F);
                for (LivingEntity x : KLUltimates.enemies(e, c, 22)) {
                    freeze(level, x, FINALE);
                }
            }
        }
    }

    static void beat(ServerLevel level, LivingEntity e, Vec3 c, Theme t, int i) {
        switch (t) {
            case SAKURA -> {
                // the storm closes in and cuts from every side
                double a = i * 2.4, r = 9 - i * 0.6;
                Vec3 at = c.add(Math.cos(a) * r * 0.4, 1.2 + (i % 3) * 0.8, Math.sin(a) * r * 0.4), d = new Vec3(-Math.sin(a), 0, Math.cos(a));
                fx(level, SLASH, at, d, i % 2 == 0 ? 30 : -40, 5.5F, t, 10);
                fx(level, SLASH, at, d.scale(-1), i % 2 == 0 ? -20 : 25, 4.2F, t, 10);
                for (LivingEntity x : KLUltimates.enemies(e, c, 15)) {
                    Vec3 in = c.subtract(x.position());
                    push(x, in.x * 0.06 - in.z * 0.05, 0.12, in.z * 0.06 + in.x * 0.05);
                    hurt(e, x, 0.55);
                    slow(x, 30, 2);
                }
                KLUltimates.play(level, at, KLSounds.SWING.get(), 3.0F, 0.85F + (i % 4) * 0.12F);
            }
            case BELL -> {
                KLUltimates.play(level, c.add(0, 14, 0), KLSounds.BELL_BIG.get(), 8.0F, 0.92F + (i % 2) * 0.04F);
                for (int k = 0; k < 3; k++) {
                    final int kk = k;
                    KLPowers.later(level, k * 3, () -> fx(level, RING, c.add(0, 15 - kk * 7.2, 0), UP, 11.0F + kk * 2.5F, 0, t, 16));
                }
                fx(level, SHAKE, c, UP, 1.2F + i * 0.15F, 0, t, 0);
                for (LivingEntity x : KLUltimates.enemies(e, c, 18)) {
                    hurt(e, x, 0.6 + i * 0.05);
                    push(x, 0, -0.3, 0);
                    slow(x, 40, 6);
                    x.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 2));
                }
                if (i % 3 == 2) {
                    KLTerrain.rip(level, c, 12, 4);
                }
            }
            case PHOENIX -> {
                // burning feathers fall from the circling bird
                for (int k = 0; k < 2; k++) {
                    double a = i * 1.9 + k * 2.6, r = 2 + (i * 5 + k * 7) % 11;
                    Vec3 hit = KLUltimates.ground(level, c.x + Math.cos(a) * r, c.z + Math.sin(a) * r), sky = hit.add(Math.cos(a) * 7, 17, Math.sin(a) * 7);
                    KLPowers.later(level, k * 4, () -> fx(level, FIREBIRD, sky, hit, 2.2F, 2, t, 9));
                    KLPowers.later(level, k * 4 + 9, () -> {
                        fx(level, DOME, hit, UP, 5.0F, 0, t, 16);
                        KLTerrain.crater(level, hit, 2.2, t);
                        for (LivingEntity x : KLUltimates.enemies(e, hit, 5)) {
                            hurt(e, x, 0.8);
                            x.igniteForSeconds(10);
                        }
                        KLUltimates.play(level, hit, KLSounds.FIRE_WHOOSH.get(), 2.2F, 0.9F + level.random.nextFloat() * 0.3F);
                    });
                }
                if (i == 5 || i == 10) {
                    KLUltimates.play(level, c.add(0, 18, 0), KLSounds.PHOENIX.get(), 8.0F, i == 5 ? 1.0F : 0.8F);
                }
            }
            default -> {
                // twelve strokes; the cuts are only seen, their pain waits for the last one
                KLUltimates.play(level, c.add(0, 8, 0), KLSounds.TICK.get(), 8.0F, 0.9F);
                if (i % 3 == 0) {
                    KLUltimates.play(level, c.add(0, 8, 0), KLSounds.BELL.get(), 4.0F, 0.7F);
                }
                if (i == 8) {
                    KLUltimates.play(level, c.add(0, 8, 0), KLSounds.REWIND.get(), 6.0F, 1.1F);
                }
                for (LivingEntity x : KLUltimates.enemies(e, c, 22)) {
                    fx(level, CUT_X, x.position().add(0, x.getBbHeight() * 0.5, 0), UP, 1.8F, 0, t, 26);
                }
                double a = i * Math.PI / 6;
                fx(level, STREAK, c.add(Math.cos(a) * 14, 1, Math.sin(a) * 14), c.add(-Math.cos(a) * 14, 1.6, -Math.sin(a) * 14), 0.35F, 0, t, 14);
            }
        }
    }

    static void finale(ServerLevel level, LivingEntity e, Vec3 c, Theme t) {
        KLUltimates.fx(level, FLASH, c, UP, 0.7F, 0, KLUltimates.WHITE, 0);
        fx(level, SHAKE, c, UP, t.tier() == 3 ? 6.0F : 3.5F, 0, t, 0);
        KLNewUlts.cataclysm(level, e, c, t);
        switch (t) {
            case SAKURA -> {
                fx(level, BLOSSOM, c.add(0, 2, 0), Vec3.ZERO, 20.0F, -2, t, 150);
                for (int k = 0; k < 6; k++) {
                    double a = k * Math.PI / 3;
                    fx(level, SLASH, c.add(0, 2, 0), new Vec3(Math.cos(a), 0, Math.sin(a)), k * 30, 9.0F, t, 14);
                }
                for (LivingEntity x : KLUltimates.enemies(e, c, 15)) {
                    hurt(e, x, 5.0);
                    away(x, c, 1.4, 0.8);
                }
                e.heal(8);
            }
            case BELL -> {
                KLUltimates.play(level, c, KLSounds.BELL_BIG.get(), 10.0F, 0.72F);
                for (int w = 0; w < 4; w++) {
                    final int ww = w;
                    KLPowers.later(level, 4 + w * 9, () -> {
                        fx(level, RING, c.add(0, 0.6, 0), UP, 16.5F, 0, t, 18);
                        for (LivingEntity x : KLUltimates.enemies(e, c, 12 + ww * 4)) {
                            hurt(e, x, 0.8);
                            away(x, c, 0.9, 0.4);
                        }
                    });
                }
                for (LivingEntity x : KLUltimates.enemies(e, c, 14)) {
                    hurt(e, x, 5.2);
                }
            }
            case PHOENIX -> {
                for (LivingEntity x : KLUltimates.enemies(e, c, 24)) {
                    hurt(e, x, 7.0);
                    x.igniteForSeconds(20);
                    away(x, c, 2.2, 1.2);
                }
                // and it rises again out of the ashes, with its master
                KLPowers.later(level, 34, () -> {
                    fx(level, FIREBIRD, c.add(0, 4, 0), c.add(0, 46, 0), 5.0F, 1, t, 44);
                    KLUltimates.play(level, c.add(0, 10, 0), KLSounds.PHOENIX.get(), 8.0F, 0.95F);
                    if (e.isAlive()) {
                        e.heal(e.getMaxHealth());
                    }
                    e.getPersistentData().remove(REBORN);
                });
            }
            default -> {
                // all twelve cuts at once
                for (LivingEntity x : KLUltimates.enemies(e, c, 26)) {
                    for (int k = 0; k < 4; k++) {
                        final int kk = k;
                        KLPowers.later(level, k * 2, () -> {
                            if (x.isAlive()) {
                                fx(level, CUT_X, x.position().add(0, x.getBbHeight() * 0.5, 0), UP, 3.0F + kk, 0, t, 14);
                                hurt(e, x, 2.4);
                            }
                        });
                    }
                }
                fx(level, SHATTER, c, UP, 1.0F, 0, t, 40);
            }
        }
    }
}
