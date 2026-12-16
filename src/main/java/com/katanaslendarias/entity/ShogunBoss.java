package com.katanaslendarias.entity;

import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.armor.ArmorSet;
import com.katanaslendarias.combat.KLEffects;
import com.katanaslendarias.combat.KLTerrain;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.registry.KLArmor;
import com.katanaslendarias.registry.KLItems;
import com.katanaslendarias.registry.KLSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Kagemaru, the fallen shogun: a giant samurai in three phases. He cuts in dashes and crescents, leaps and crashes down;
 * at half strength the sky rains his blades and his specter fights beside him; at the end the blood moon rises.
 */
public class ShogunBoss extends Monster {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.katanaslendarias.shogun_boss").withStyle(ChatFormatting.DARK_RED), BossEvent.BossBarColor.RED,
        BossEvent.BossBarOverlay.NOTCHED_10);
    private int phase = 1, busy, dash = 60, wave = 100, slam = 160, rain = 120, specter = 220, moon = 200, intro = 50;
    private final List<Runnable> queue = new ArrayList<>();

    public ShogunBoss(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 900).add(Attributes.ARMOR, 0).add(Attributes.ARMOR_TOUGHNESS, 0).add(Attributes.ATTACK_DAMAGE, 15)
            .add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.SCALE, 1.85).add(Attributes.STEP_HEIGHT, 1.6)
            .add(Attributes.ATTACK_KNOCKBACK, 1.2);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, false));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data) {
        dress();
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    /** the armour of a shogun and a crimson blade; none of it can be taken from him */
    public void dress() {
        ArmorItem.Type[] t = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
        EquipmentSlot[] s = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) {
            this.setItemSlot(s[i], KLArmor.piece(ArmorSet.SHOGUN, t[i]));
            this.setDropChance(s[i], 0);
        }
        // the blade is his own: its stats would stack on his, so it carries none
        ItemStack blade = new ItemStack(KLItems.CRIMSON_KATANA.get());
        blade.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
        this.setItemSlot(EquipmentSlot.MAINHAND, blade);
        this.setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    // ------------------------------------------------------------------ helpers

    private ServerLevel server() {
        return (ServerLevel) this.level();
    }

    private void fx(int kind, Vec3 pos, Vec3 vec, float a, float b, Theme t, int life) {
        KLNetwork.fx(server(), kind, pos, vec, a, b, t, life);
    }

    private void sound(Vec3 at, SoundEvent s, float v, float p) {
        this.level().playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, v, p);
    }

    /** who he fights: players who can be hurt, their pets and golems */
    private List<LivingEntity> foes(Vec3 c, double r) {
        return this.level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), e -> e != this && e.isAlive() && e.position().distanceToSqr(c) <= r * r
            && (e instanceof Player p ? !p.isCreative() && !p.isSpectator() : e instanceof IronGolem || e instanceof OwnableEntity o && o.getOwnerUUID() != null));
    }

    private void hit(LivingEntity e, double mult) {
        e.invulnerableTime = 0;
        e.hurt(this.damageSources().mobAttack(this), (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * mult));
    }

    private void push(LivingEntity e, Vec3 v) {
        e.setDeltaMovement(v);
        e.hurtMarked = true;
    }

    private Vec3 forward() {
        return KLEffects.forward(this);
    }

    /** moves that land a little later run on his own clock: they stop with him */
    private void later(int ticks, Runnable r) {
        this.queue.add(r);
        this.delays.add(ticks);
    }

    private final List<Integer> delays = new ArrayList<>();

    // ------------------------------------------------------------------ life

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        this.bar.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        this.bar.removePlayer(p);
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float d, float m, DamageSource s) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.intro > 0 || this.busy > 0 && this.phase != 1 && this.busyKind == 1) {
            // he does not feel anything while he rises, nor while he changes
            if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return false;
            }
        }
        if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING)) {
            return false;
        }
        // at most 6% of his life from one blow, so no single trick ends the fight
        return super.hurt(source, Math.min(amount, this.getMaxHealth() * 0.06F));
    }

    /** his armour is for show: it takes a quarter of every blow, never the four fifths the game would give it */
    @Override
    protected float getDamageAfterArmorAbsorb(DamageSource source, float amount) {
        return source.is(DamageTypeTags.BYPASSES_ARMOR) ? amount : amount * 0.75F;
    }

    private int busyKind;

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bar.setProgress(this.getHealth() / this.getMaxHealth());
        for (int i = 0; i < this.delays.size(); i++) {
            int d = this.delays.get(i) - 1;
            this.delays.set(i, d);
            if (d <= 0) {
                Runnable r = this.queue.get(i);
                this.queue.remove(i);
                this.delays.remove(i);
                i--;
                if (this.isAlive()) {
                    r.run();
                }
            }
        }
        if (this.intro > 0) {
            if (--this.intro == 0) {
                this.sound(this.position(), KLSounds.ONI.get(), 4.0F, 0.6F);
            }
            this.getNavigation().stop();
            return;
        }
        float hp = this.getHealth() / this.getMaxHealth();
        if (this.phase == 1 && hp < 0.6F || this.phase == 2 && hp < 0.25F) {
            changePhase();
            return;
        }
        if (this.busy > 0) {
            this.busy--;
            return;
        }
        LivingEntity t = this.getTarget();
        if (t == null || !t.isAlive()) {
            return;
        }
        double d = this.distanceTo(t);
        float speed = this.phase == 3 ? 1.6F : this.phase == 2 ? 1.25F : 1;
        this.dash -= speed;
        this.wave -= speed;
        this.slam -= speed;
        this.rain -= this.phase >= 2 ? speed : 0;
        this.specter -= this.phase >= 2 ? speed : 0;
        this.moon -= this.phase == 3 ? 1 : 0;
        if (this.phase == 3 && this.moon <= 0) {
            bloodMoon();
        } else if (this.phase >= 2 && this.specter <= 0 && d < 14) {
            specterCut(t);
        } else if (this.phase >= 2 && this.rain <= 0) {
            bladeRain(t);
        } else if (this.slam <= 0 && d < 16) {
            leap(t);
        } else if (this.dash <= 0 && d < 20) {
            iaiDash(t);
        } else if (this.wave <= 0 && d < 18) {
            crescents(t, this.phase == 1 ? 3 : 5);
        }
    }

    private void take(int ticks, int kind) {
        this.busy = ticks;
        this.busyKind = kind;
        this.getNavigation().stop();
    }

    // ------------------------------------------------------------------ moves

    /** a flash step through the target, the cut arrives after the light */
    private void iaiDash(LivingEntity t) {
        this.dash = 90;
        take(18, 0);
        this.lookAt(t, 360, 360);
        if (this.distanceTo(t) < 6) {
            // too close for a draw: one step back out of reach, then the cut
            Vec3 back = this.position().subtract(t.position()).multiply(1, 0, 1).normalize().scale(7);
            Vec3 to = this.position().add(back);
            if (this.level().noCollision(this, this.getBoundingBox().move(back))) {
                fx(STREAK, this.position().add(0, 2, 0), to.add(0, 2, 0), 0.3F, 0, Theme.CRIMSON, 10);
                this.teleportTo(to.x, to.y, to.z);
                this.sound(to, KLSounds.BLINK.get(), 2.0F, 0.8F);
            }
        }
        Vec3 from = this.position();
        this.sound(from, KLSounds.DRAW.get(), 3.0F, 0.7F);
        fx(AURA, from, UP, 1.6F, 0, Theme.CRIMSON, 12);
        later(10, () -> {
            Vec3 to0 = t.position(), dir = to0.subtract(from).multiply(1, 0, 1).normalize(), to = to0.add(dir.scale(4));
            if (!this.level().noCollision(this, this.getBoundingBox().move(to.subtract(this.position())))) {
                to = to0;
            }
            this.teleportTo(to.x, to.y, to.z);
            fx(STREAK, from.add(0, 2, 0), to.add(0, 2, 0), 0.5F, 0, Theme.CRIMSON, 14);
            Vec3 a = from.add(0, 1.5, 0), b = to.add(0, 1.5, 0);
            for (LivingEntity e : foes(a.add(b).scale(0.5), a.distanceTo(b) * 0.5 + 3)) {
                Vec3 m = e.position().add(0, 1, 0);
                double k = Math.max(0, Math.min(1, m.subtract(a).dot(b.subtract(a)) / Math.max(0.1, b.subtract(a).lengthSqr())));
                if (m.distanceTo(a.lerp(b, k)) < 3.2) {
                    final LivingEntity v = e;
                    later(5, () -> {
                        fx(CUT_X, v.position().add(0, 1, 0), dir, 2.2F, 0, Theme.CRIMSON, 10);
                        hit(v, 1.2);
                        this.sound(v.position(), KLSounds.CUT_GIANT.get(), 2.0F, 1.2F);
                    });
                }
            }
            this.sound(to, KLSounds.SWING.get(), 3.0F, 0.6F);
        });
    }

    /** crescents of blood that fly along the ground */
    private void crescents(LivingEntity t, int n) {
        this.wave = 110;
        take(22, 0);
        this.lookAt(t, 360, 360);
        this.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        this.sound(this.position(), KLSounds.CHARGE.get(), 2.0F, 0.8F);
        Vec3 o = this.position().add(0, 1.4, 0), f = t.position().subtract(this.position()).multiply(1, 0, 1).normalize();
        for (int k = 0; k < n; k++) {
            double a = (k - (n - 1) / 2.0) * 0.32;
            Vec3 d = new Vec3(f.x * Math.cos(a) - f.z * Math.sin(a), 0, f.x * Math.sin(a) + f.z * Math.cos(a));
            for (int i = 0; i < 7; i++) {
                final int s = i;
                later(8 + i * 2, () -> {
                    Vec3 c = o.add(d.scale(2.5 + s * 2.6));
                    fx(SLASH, c, d, 8, 2.8F, Theme.CRIMSON, 7);
                    for (LivingEntity e : foes(c, 2.2)) {
                        if (e.getPersistentData().getLong("katanaslendarias_kg") != this.level().getGameTime() / 20) {
                            e.getPersistentData().putLong("katanaslendarias_kg", this.level().getGameTime() / 20);
                            hit(e, 0.8);
                            push(e, d.scale(0.8).add(0, 0.3, 0));
                        }
                    }
                });
            }
        }
        later(8, () -> this.sound(this.position(), KLSounds.SWING.get(), 3.0F, 0.5F));
    }

    /** up, over the target, and down like a meteor */
    private void leap(LivingEntity t) {
        this.slam = 170;
        take(30, 0);
        this.sound(this.position(), KLSounds.ONI.get(), 2.5F, 0.9F);
        later(6, () -> {
            Vec3 d = t.position().subtract(this.position());
            this.setDeltaMovement(d.x * 0.11, 1.25, d.z * 0.11);
            this.hurtMarked = true;
            fx(RING, this.position().add(0, 0.2, 0), UP, 5.0F, 0, Theme.CRIMSON, 12);
        });
        later(20, () -> {
            this.setDeltaMovement(0, -2.6, 0);
            this.hurtMarked = true;
        });
        later(27, () -> {
            Vec3 c = this.position();
            fx(BLAST, c, UP, 5.5F, 1, Theme.CRIMSON, 0);
            fx(RING, c.add(0, 0.2, 0), UP, 11.0F, 0, Theme.CRIMSON, 16);
            fx(SHAKE, c, UP, 2.4F, 0, Theme.CRIMSON, 0);
            KLTerrain.crater(server(), c, 3.0, Theme.CRIMSON);
            this.sound(c, KLSounds.BOOM_MID.get(), 3.0F, 0.8F);
            for (LivingEntity e : foes(c, 7.5)) {
                hit(e, 1.4 * (1 - e.distanceTo(this) / 12));
                Vec3 out = e.position().subtract(c).multiply(1, 0, 1).normalize();
                push(e, out.scale(1.3).add(0, 0.7, 0));
            }
        });
    }

    /** his own swords fall where his enemies stand */
    private void bladeRain(LivingEntity t) {
        this.rain = 190;
        take(26, 0);
        this.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        this.sound(this.position(), KLSounds.GATE.get(), 3.0F, 0.7F);
        List<LivingEntity> l = foes(this.position(), 26);
        for (LivingEntity e : l) {
            Vec3 sky = e.position().add(0, 14, 0);
            fx(GATE, sky, new Vec3(0, -1, 0), 4.0F, 0, Theme.CRIMSON, 50);
            for (int i = 0; i < 9; i++) {
                final int k = i;
                later(14 + i * 4, () -> {
                    if (!e.isAlive()) {
                        return;
                    }
                    Vec3 at = e.position().add((this.random.nextDouble() - 0.5) * 3, 0, (this.random.nextDouble() - 0.5) * 3);
                    Vec3 from = sky.add((this.random.nextDouble() - 0.5) * 5, 0, (this.random.nextDouble() - 0.5) * 5);
                    this.level().addFreshEntity(FallingBladeEntity.create(this.level(), this, Theme.CRIMSON, from, at.subtract(from).normalize().scale(1.6), 1.4F,
                        (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.45), 1.8F));
                    if (k % 3 == 0) {
                        this.sound(from, KLSounds.SWORD_RAIN.get(), 2.0F, 1.0F);
                    }
                });
            }
        }
    }

    /** a giant of shadow rises behind him and cuts the whole field in front */
    private void specterCut(LivingEntity t) {
        this.specter = 260;
        take(34, 0);
        this.lookAt(t, 360, 360);
        Vec3 f = t.position().subtract(this.position()).multiply(1, 0, 1).normalize();
        KLNetwork.fx(server(), SPECTER, this.position(), f, this.getId(), 0, Theme.CRIMSON, 42);
        this.sound(this.position(), KLSounds.SPECTER.get(), 3.0F, 0.75F);
        later(18, () -> {
            Vec3 c = this.position();
            fx(SLASH, c.add(f.scale(6)).add(0, 4, 0), f, 88, 9.0F, Theme.CRIMSON, 10);
            fx(BLAST, c.add(f.scale(9)), UP, 6.0F, 1, Theme.CRIMSON, 0);
            fx(SHAKE, c, UP, 3.0F, 0, Theme.CRIMSON, 0);
            KLTerrain.trench(server(), c.add(f.scale(3)), c.add(f.scale(16)), 2.0, Theme.CRIMSON);
            this.sound(c, KLSounds.SWORD_GIANT.get(), 4.0F, 0.7F);
            for (LivingEntity e : foes(c.add(f.scale(9)), 11)) {
                Vec3 d = e.position().subtract(c);
                double along = d.dot(f);
                if (along > -1 && along < 18 && d.subtract(f.scale(along)).multiply(1, 0, 1).length() < 4.5) {
                    hit(e, 2.0);
                    push(e, f.scale(1.5).add(0, 0.8, 0));
                }
            }
        });
    }

    /** the blood moon: it rises behind him and every crescent runs in every direction */
    private void bloodMoon() {
        this.moon = 300;
        take(70, 1);
        Vec3 c = this.position();
        this.sound(c, KLSounds.MOON_RISE.get(), 5.0F, 1.3F);
        this.sound(c, KLSounds.DREAD.get(), 4.0F, 0.8F);
        fx(TINT, c, UP, 0.45F, 0, Theme.CRIMSON, 80);
        fx(SUN, c.add(0, 20, 0).subtract(forward().scale(14)), Vec3.ZERO, 7.0F, 0, Theme.CRIMSON, 80);
        fx(AURA, c, UP, 2.4F, 0, Theme.CRIMSON, 60);
        for (int w = 0; w < 3; w++) {
            final int ww = w;
            later(30 + w * 12, () -> {
                Vec3 o = this.position().add(0, 1.4, 0);
                this.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                this.sound(o, KLSounds.CUT_GIANT.get(), 4.0F, 0.8F + ww * 0.1F);
                for (int k = 0; k < 12; k++) {
                    double a = k * Math.PI / 6 + ww * 0.26;
                    Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                    for (int i = 0; i < 6; i++) {
                        final int s = i;
                        later(1 + i * 2, () -> {
                            Vec3 p = o.add(d.scale(3 + s * 3.0));
                            fx(SLASH, p, d, 6, 3.0F, Theme.CRIMSON, 7);
                            for (LivingEntity e : foes(p, 2.4)) {
                                if (e.getPersistentData().getLong("katanaslendarias_kg") != this.level().getGameTime() / 6) {
                                    e.getPersistentData().putLong("katanaslendarias_kg", this.level().getGameTime() / 6);
                                    hit(e, 0.9);
                                    push(e, d.scale(1.0).add(0, 0.4, 0));
                                }
                            }
                        });
                    }
                }
            });
        }
    }

    private void changePhase() {
        this.phase++;
        take(50, 1);
        Vec3 c = this.position();
        this.bar.setName(Component.translatable("entity.katanaslendarias.shogun_boss.phase" + this.phase).withStyle(ChatFormatting.DARK_RED));
        this.bar.setColor(this.phase == 3 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED);
        this.bar.setDarkenScreen(this.phase == 3);
        this.sound(c, KLSounds.ONI.get(), 5.0F, this.phase == 3 ? 0.5F : 0.7F);
        this.sound(c, KLSounds.BELL_BIG.get(), 4.0F, 0.6F);
        fx(PILLAR, c, UP, 30.0F, 1.0F, Theme.CRIMSON, 40);
        fx(RING, c.add(0, 0.2, 0), UP, 16.0F, 0, Theme.CRIMSON, 20);
        fx(SHAKE, c, UP, 3.0F, 0, Theme.CRIMSON, 0);
        fx(AURA, c, UP, 2.0F, 0, Theme.CRIMSON, 50);
        for (LivingEntity e : foes(c, 10)) {
            Vec3 out = e.position().subtract(c).multiply(1, 0, 1).normalize();
            push(e, out.scale(1.6).add(0, 0.6, 0));
        }
        this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, -1, this.phase - 2, false, false));
        this.heal(this.getMaxHealth() * 0.04F);
        this.dash = 20;
        this.rain = 40;
        this.specter = 90;
        this.moon = 40;
    }

    // ------------------------------------------------------------------ death

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel)) {
            return;
        }
        Vec3 c = this.position();
        if (this.deathTime == 1) {
            this.bar.setProgress(0);
            this.sound(c, KLSounds.SPECTER.get(), 5.0F, 0.5F);
            fx(AURA, c, UP, 2.6F, 0, Theme.CRIMSON, 60);
        }
        if (this.deathTime % 8 == 0 && this.deathTime < 56) {
            Vec3 d = new Vec3(this.random.nextGaussian(), 0.4 + this.random.nextDouble(), this.random.nextGaussian()).normalize();
            fx(STREAK, c.add(0, 2, 0), c.add(0, 2, 0).add(d.scale(9)), 0.3F, 0, Theme.CRIMSON, 10);
            this.sound(c, KLSounds.SWORD_HIT.get(), 2.0F, 0.7F + this.deathTime * 0.01F);
        }
        if (this.deathTime >= 60) {
            fx(BLAST, c, UP, 8.0F, 1, Theme.CRIMSON, 0);
            fx(FLASH, c, UP, 0.6F, 0, Theme.CRIMSON, 0);
            this.sound(c, KLSounds.BOOM_BIG.get(), 5.0F, 0.9F);
            this.spawnAtLocation(new ItemStack(KLItems.LEGENDARY_CORE.get(), 2));
            this.spawnAtLocation(new ItemStack(KLItems.SHOGUN_SEAL.get()));
            ExperienceOrb.award(server(), c, 800);
            for (ItemEntity it : this.level().getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(3))) {
                it.setUnlimitedLifetime();
                it.setGlowingTag(true);
            }
            this.bar.removeAllPlayers();
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        this.bar.removeAllPlayers();
        super.remove(reason);
    }

    // ------------------------------------------------------------------ saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("KLPhase", this.phase);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.phase = Math.max(1, tag.getInt("KLPhase"));
        this.intro = 0;
        if (this.hasCustomName()) {
            this.bar.setName(this.getDisplayName());
        }
    }

    /** a few seconds of rising out of the seal before the fight */
    public void rise() {
        this.intro = 50;
    }
}
