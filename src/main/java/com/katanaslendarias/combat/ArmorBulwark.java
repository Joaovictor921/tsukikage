package com.katanaslendarias.combat;

import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.armor.ArmorSet;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.registry.KLSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

/**
 * Powers of the heavy armours (2.2): the shield of Tate, the iron of Tetsu, the diamond of Kongo, and the four-star armour of
 * Susanoo, the storm god, with five powers.
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID)
final class ArmorBulwark {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** until when the wearer stands firm, and how much of each blow still reaches them */
    private static final String STANCE = "katanaslendarias_stance", STANCE_TAKE = "katanaslendarias_stance_take";

    private ArmorBulwark() {
    }

    static boolean use(ServerPlayer p, ServerLevel level, ArmorSet s, int i) {
        boolean done = switch (s) {
            case TATE -> i == 0 ? bash(p, level, s) : stance(p, level, s, 120, 0.4F);
            case TETSU -> i == 0 ? wall(p, level, s) : i == 1 ? charge(p, level, s) : ironSkin(p, level, s);
            case KONGO -> i == 0 ? diamondBody(p, level, s) : i == 1 ? prism(p, level, s) : i == 2 ? slam(p, level, s) : fortress(p, level, s);
            case SUSANOO -> i == 1 ? giant(p, level, s) : i == 2 ? kusanagi(p, level, s) : i == 3 ? aegis(p, level, s) : storm(p, level, s);
            default -> false;
        };
        if (done && !net.neoforged.fml.loading.FMLEnvironment.production) {
            KatanasLendarias.LOGGER.info("KLTEST armor {} power {}", s.id(), i);
        }
        return done;
    }

    // ------------------------------------------------------------------ helpers

    private static void fx(ServerLevel l, int kind, Vec3 pos, Vec3 vec, float a, float b, Theme t, int life) {
        KLNetwork.fx(l, kind, pos, vec, a, b, t, life);
    }

    private static Vec3 mid(LivingEntity e) {
        return e.position().add(0, e.getBbHeight() * 0.5, 0);
    }

    private static void hit(ServerPlayer p, LivingEntity e, ArmorSet s, float mult) {
        KLEffects.hurt(p, e, ArmorPowers.power(p, s, mult));
    }

    private static List<LivingEntity> ahead(ServerPlayer p, double reach, double half) {
        Vec3 o = p.position(), f = ArmorPowers.flat(p);
        return KLEffects.enemiesAround(p, o.add(f.scale(reach * 0.5)), reach * 0.6 + half).stream().filter(e -> {
            Vec3 d = e.position().subtract(o);
            double along = d.dot(f);
            return along > -0.5 && along < reach && d.subtract(f.scale(along)).multiply(1, 0, 1).length() < half + e.getBbWidth() * 0.5;
        }).toList();
    }

    private static boolean stance(ServerPlayer p, ServerLevel level, ArmorSet s, int ticks, float take) {
        ArmorPowers.play(p, KLAnimations.SHOGUN_GUARD);
        p.getPersistentData().putLong(STANCE, level.getGameTime() + ticks);
        p.getPersistentData().putFloat(STANCE_TAKE, take);
        fx(level, SHELL, p.position(), UP, p.getId(), 1.6F, s.theme, ticks);
        fx(level, RING, p.position().add(0, 0.1, 0), UP, 4.0F, 0, s.theme, 12);
        ArmorPowers.sound(level, p.position(), KLSounds.SHELL.get(), 1.2F, 0.8F);
        ArmorPowers.sound(level, p.position(), SoundEvents.ANVIL_LAND, 0.6F, 0.6F);
        return true;
    }

    /** standing firm: most of every blow stops, and nothing pushes the wearer back */
    @SubscribeEvent
    public static void firm(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player p) || p.getPersistentData().getLong(STANCE) <= p.level().getGameTime()
            || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        event.setAmount(event.getAmount() * p.getPersistentData().getFloat(STANCE_TAKE));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SHIELD_BLOCK, net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    @SubscribeEvent
    public static void unmoved(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof Player p && p.getPersistentData().getLong(STANCE) > p.level().getGameTime()) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ Tate, the shield

    /** a blow of the shield: everything in front is thrown back and slowed */
    private static boolean bash(ServerPlayer p, ServerLevel level, ArmorSet s) {
        ArmorPowers.play(p, KLAnimations.ONI);
        Vec3 f = ArmorPowers.flat(p);
        KLPowers.later(level, 5, () -> {
            Vec3 at = p.position().add(f.scale(1.8)).add(0, 1, 0);
            fx(level, BLAST, at, f, 1.2F, 1, s.theme, 0);
            fx(level, SPARKS, at, f, 16, 0.6F, s.theme, 10);
            ArmorPowers.sound(level, at, SoundEvents.SHIELD_BLOCK, 1.4F, 0.6F);
            ArmorPowers.sound(level, at, SoundEvents.ANVIL_LAND, 0.7F, 1.2F);
            for (LivingEntity e : ahead(p, 4.5, 2.2)) {
                hit(p, e, s, 1.2F);
                ArmorPowers.launch(e, f.x * 1.4, 0.45, f.z * 1.4);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2));
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ Tetsu, the iron

    /** a wall of stone rises in front, five wide and three high, and falls back after eight seconds */
    private static boolean wall(ServerPlayer p, ServerLevel level, ArmorSet s) {
        ArmorPowers.play(p, KLAnimations.ARMS.getOrDefault("okami_howl", KLAnimations.ONI));
        Vec3 f = ArmorPowers.flat(p), r = new Vec3(-f.z, 0, f.x);
        Vec3 base = KLUltimates.below(level, p.position().add(f.scale(3)));
        List<BlockPos> placed = new ArrayList<>();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        for (int a = -2; a <= 2; a++) {
            for (int h = 0; h < 3; h++) {
                BlockPos bp = BlockPos.containing(base.add(r.scale(a)).add(0, h, 0));
                if (level.getBlockState(bp).isAir() && level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(bp)).isEmpty()) {
                    final int delay = h * 2;
                    KLPowers.later(level, delay, () -> {
                        if (level.getBlockState(bp).isAir()) {
                            level.setBlock(bp, stone, 3);
                        }
                    });
                    placed.add(bp);
                }
            }
        }
        fx(level, UPHEAVAL, base, UP, 3.0F, 1.0F, s.theme, 20);
        ArmorPowers.sound(level, base, SoundEvents.STONE_PLACE, 1.6F, 0.6F);
        ArmorPowers.sound(level, base, KLSounds.QUAKE.get(), 1.0F, 1.2F);
        KLPowers.later(level, 160, () -> {
            for (BlockPos bp : placed) {
                if (level.getBlockState(bp) == stone) {
                    level.destroyBlock(bp, false);
                }
            }
        });
        return !placed.isEmpty();
    }

    /** a charge in iron: eight blocks forward, through everything in the way */
    private static boolean charge(ServerPlayer p, ServerLevel level, ArmorSet s) {
        ArmorPowers.play(p, KLAnimations.ARMS.getOrDefault("raijin_step", KLAnimations.ONI));
        Vec3 f = ArmorPowers.flat(p);
        Vec3 from = p.position();
        Vec3 to = from;
        for (double d = 0.5; d <= 8; d += 0.5) {
            Vec3 c = from.add(f.scale(d));
            if (!level.noCollision(p, p.getBoundingBox().move(c.subtract(from)))) {
                break;
            }
            to = c;
        }
        Set<LivingEntity> hitOnce = new HashSet<>();
        Vec3 dest = to;
        for (double d = 0; d <= from.distanceTo(dest); d += 1.0) {
            for (LivingEntity e : KLEffects.enemiesAround(p, from.add(f.scale(d)), 2.0)) {
                if (hitOnce.add(e)) {
                    hit(p, e, s, 1.4F);
                    ArmorPowers.launch(e, f.x * 0.6 + (e.getX() - p.getX()) * 0.1, 0.6, f.z * 0.6 + (e.getZ() - p.getZ()) * 0.1);
                }
            }
        }
        fx(level, STREAK, from.add(0, 1, 0), dest.add(0, 1, 0), 0.5F, 0, s.theme, 10);
        fx(level, MIST, from, UP, 2.0F, 1.0F, s.theme, 20);
        p.teleportTo(level, dest.x, dest.y, dest.z, p.getYRot(), p.getXRot());
        p.getPersistentData().putLong(KLPowers.IFRAME, level.getGameTime() + 8);
        ArmorPowers.sound(level, dest, KLSounds.QUAKE.get(), 1.2F, 1.0F);
        ArmorPowers.sound(level, dest, SoundEvents.ANVIL_LAND, 0.8F, 0.8F);
        return true;
    }

    /** the skin turns to iron: sixteen points of absorption for twenty seconds */
    private static boolean ironSkin(ServerPlayer p, ServerLevel level, ArmorSet s) {
        ArmorPowers.play(p, KLAnimations.SHOGUN_GUARD);
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 3));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
        fx(level, SHELL, p.position(), UP, p.getId(), 1.4F, s.theme, 40);
        fx(level, AURA, p.position(), UP, 1.4F, 0, s.theme, 40);
        ArmorPowers.sound(level, p.position(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1.6F, 0.7F);
        ArmorPowers.sound(level, p.position(), SoundEvents.ANVIL_USE, 0.8F, 0.6F);
        return true;
    }

    // ------------------------------------------------------------------ Kongo, the diamond

    /** a body of diamond: three seconds in which nothing hurts */
    private static boolean diamondBody(ServerPlayer p, ServerLevel level, ArmorSet s) {
        ArmorPowers.play(p, KLAnimations.SHOGUN_GUARD);
        p.getPersistentData().putLong(KLPowers.IFRAME, level.getGameTime() + 60);
        fx(level, SHELL, p.position(), UP, p.getId(), 1.8F, s.theme, 60);
        fx(level, FLASH, p.position(), UP, 0.25F, 0, s.theme, 0);
        fx(level, SPARKS, p.position().add(0, 1, 0), UP, 30, 0.5F, s.theme, 20);
        ArmorPowers.sound(level, p.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 0.6F);
        ArmorPowers.sound(level, p.position(), KLSounds.SHELL.get(), 1.4F, 1.2F);
        return true;
    }

    /** a prism of crystal: six seconds that stop most of every blow and send half of it back */
    private static boolean prism(ServerPlayer p, ServerLevel level, ArmorSet s) {
        ArmorPowers.play(p, KLAnimations.ARMS.getOrDefault("amaterasu_mirror", KLAnimations.SHOGUN_GUARD));
        ArmorPowers.protect(p, level, s, 120);
        fx(level, MIRROR, p.position(), ArmorPowers.flat(p), p.getId(), 2.0F, s.theme, 120);
        ArmorPowers.sound(level, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.8F);
        return true;
    }

    /** a fist of adamant on the ground: a ring of crystal spikes throws everything around up */
    private static boolean slam(ServerPlayer p, ServerLevel level, ArmorSet s) {
        ArmorPowers.play(p, KLAnimations.ONI);
        KLPowers.later(level, 8, () -> {
            Vec3 c = KLUltimates.below(level, p.position());
            fx(level, RING, c.add(0, 0.2, 0), UP, 8.0F, 0, s.theme, 14);
            fx(level, SHAKE, c, UP, 2.0F, 0, s.theme, 0);
            fx(level, BLAST, c, UP, 3.0F, 1, s.theme, 0);
            for (int k = 0; k < 10; k++) {
                double a = k * Math.PI / 5;
                fx(level, PILLAR, c.add(Math.cos(a) * 4, 0, Math.sin(a) * 4), UP, 3.0F, 0.6F, s.theme, 16);
            }
            ArmorPowers.sound(level, c, KLSounds.QUAKE.get(), 1.8F, 0.8F);
            ArmorPowers.sound(level, c, SoundEvents.AMETHYST_BLOCK_BREAK, 2.0F, 0.6F);
            for (LivingEntity e : KLEffects.enemiesAround(p, c, 6.5)) {
                hit(p, e, s, 2.2F);
                Juggle.launch(e, p, 0.7);
            }
        });
        return true;
    }

    /** a fortress: absorption and regeneration for the wearer and every player around */
    private static boolean fortress(ServerPlayer p, ServerLevel level, ArmorSet s) {
        ArmorPowers.play(p, KLAnimations.ARMS.getOrDefault("amaterasu_dawn", KLAnimations.SHOGUN_GUARD));
        fx(level, DOME, p.position(), UP, 10.0F, 0, s.theme, 40);
        ArmorPowers.sound(level, p.position(), SoundEvents.BEACON_ACTIVATE, 2.0F, 1.2F);
        for (Player o : level.getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(10))) {
            o.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 4));
            o.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            o.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 0));
            fx(level, AURA, o.position(), UP, 1.2F, 0, s.theme, 30);
        }
        return true;
    }

    // ------------------------------------------------------------------ Susanoo, the storm god

    /** the giant: a spectral samurai rises behind and cuts the whole field in front */
    private static boolean giant(ServerPlayer p, ServerLevel level, ArmorSet s) {
        ArmorPowers.play(p, KLAnimations.SHOGUN);
        Vec3 f = ArmorPowers.flat(p);
        fx(level, SPECTER, p.position(), f, p.getId(), 0, s.theme, 44);
        ArmorPowers.sound(level, p.position(), KLSounds.SPECTER.get(), 2.4F, 0.7F);
        KLPowers.later(level, 18, () -> {
            Vec3 at = p.position();
            fx(level, SLASH, at.add(f.scale(7)).add(0, 4, 0), f, 85, 10.0F, s.theme, 10);
            fx(level, SHAKE, at, UP, 2.5F, 0, s.theme, 0);
            KLTerrain.trench(level, at.add(f.scale(3)), at.add(f.scale(18)), 2.0, s.theme);
            ArmorPowers.sound(level, at, KLSounds.SWORD_GIANT.get(), 3.0F, 0.8F);
            for (LivingEntity e : ahead(p, 19, 4.5)) {
                hit(p, e, s, 3.5F);
                ArmorPowers.launch(e, f.x * 1.4, 0.8, f.z * 1.4);
            }
        });
        return true;
    }

    /** Kusanagi, the sword that cut the grass of fire: one cut that runs twenty-four blocks */
    private static boolean kusanagi(ServerPlayer p, ServerLevel level, ArmorSet s) {
        ArmorPowers.play(p, KLAnimations.CLEAVE);
        Vec3 f = ArmorPowers.flat(p);
        ArmorPowers.sound(level, p.position(), KLSounds.CHARGE.get(), 1.8F, 1.1F);
        for (int k = 0; k < 10; k++) {
            final int n = k;
            KLPowers.later(level, 6 + k, () -> {
                Vec3 at = p.position().add(0, 1.1, 0).add(f.scale(2 + n * 2.4));
                fx(level, SLASH, at, f, 0, 5.0F, s.theme, 8);
                if (n == 0) {
                    ArmorPowers.sound(level, at, KLSounds.CUT_GIANT.get(), 2.4F, 0.9F);
                }
            });
        }
        KLPowers.later(level, 8, () -> {
            for (LivingEntity e : ahead(p, 24, 3.0)) {
                hit(p, e, s, 4.0F);
                fx(level, CUT_X, mid(e), f, 2.0F, 0, s.theme, 12);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
            }
        });
        return true;
    }

    /** the aegis of heaven: seven seconds that stop most of every blow and give half back, and the wearer cannot be moved */
    private static boolean aegis(ServerPlayer p, ServerLevel level, ArmorSet s) {
        ArmorPowers.play(p, KLAnimations.SHOGUN_GUARD);
        ArmorPowers.protect(p, level, s, 140);
        p.getPersistentData().putLong(STANCE, level.getGameTime() + 140);
        p.getPersistentData().putFloat(STANCE_TAKE, 1.0F);
        fx(level, SPECTER, p.position(), ArmorPowers.flat(p), p.getId(), 1, s.theme, 140);
        fx(level, RING, p.position().add(0, 0.1, 0), UP, 7.0F, 0, s.theme, 16);
        ArmorPowers.sound(level, p.position(), KLSounds.SHELL.get(), 1.6F, 0.6F);
        ArmorPowers.sound(level, p.position(), KLSounds.THUNDER.get(), 1.2F, 1.3F);
        return true;
    }

    /** the fury of the storm god: five seconds of lightning on every enemy around, and a wave at the end */
    private static boolean storm(ServerPlayer p, ServerLevel level, ArmorSet s) {
        ArmorPowers.play(p, KLAnimations.ARMS.getOrDefault("raijin_drums", KLAnimations.SHOGUN));
        Vec3 c = p.position();
        fx(level, MIST, c.add(0, 18, 0), UP, 20.0F, 3.0F, Theme.STORM, 110);
        fx(level, TINT, c, UP, 0.3F, 0, s.theme, 100);
        ArmorPowers.sound(level, c, KLSounds.THUNDER.get(), 3.0F, 0.6F);
        for (int k = 0; k < 10; k++) {
            final int n = k;
            KLPowers.later(level, 8 + k * 10, () -> {
                Vec3 at = p.position();
                List<LivingEntity> foes = KLEffects.enemiesAround(p, at, 18).stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p))).limit(6).toList();
                for (LivingEntity e : foes) {
                    fx(level, LIGHTNING, e.position().add(0, 24, 0), e.position(), 1.0F, 0, Theme.STORM, 8);
                    hit(p, e, s, 1.5F);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
                }
                ArmorPowers.sound(level, at, KLSounds.THUNDER.get(), 2.0F, 0.9F + n * 0.04F);
            });
        }
        KLPowers.later(level, 112, () -> {
            Vec3 at = p.position(), f = ArmorPowers.flat(p);
            fx(level, WAVE, at.subtract(f.scale(4)), at.add(f.scale(16)), 8.0F, 4.0F, Theme.TIDE, 26);
            fx(level, BLAST, at, UP, 6.0F, 1, s.theme, 0);
            fx(level, SHAKE, at, UP, 3.0F, 0, s.theme, 0);
            ArmorPowers.sound(level, at, KLSounds.BOOM_MID.get(), 3.0F, 0.8F);
            for (LivingEntity e : KLEffects.enemiesAround(p, at, 12)) {
                hit(p, e, s, 3.0F);
                Juggle.launch(e, p, 0.8);
            }
        });
        return true;
    }
}
