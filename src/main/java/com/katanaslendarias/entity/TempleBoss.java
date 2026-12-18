package com.katanaslendarias.entity;

import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.combat.Juggle;
import com.katanaslendarias.combat.KLEffects;
import com.katanaslendarias.combat.KLTerrain;
import com.katanaslendarias.entity.BossKind.Move;
import com.katanaslendarias.item.Technique;
import com.katanaslendarias.item.TechniqueScrollItem;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.registry.KLArmor;
import com.katanaslendarias.registry.KLEntities;
import com.katanaslendarias.registry.KLItems;
import com.katanaslendarias.registry.KLSounds;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The lords and guardians of the old temples. One class for all five: what changes between them (life, size, armour, moves per
 * phase, what they drop) is in their {@link BossKind}.
 */
public class TempleBoss extends Monster {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final String HIT_KEY = "katanaslendarias_kg";
    public final BossKind kind;
    private final ServerBossEvent bar;
    private int phase = 1, busy, intro;
    public int tsukiAction, tsukiTick;

    @Override
    public void handleEntityEvent(byte event) {
        if (event >= -118 && event <= -98) {
            this.tsukiAction = event + 120;
            this.tsukiTick = this.tickCount;
        } else {
            super.handleEntityEvent(event);
        }
    }
    private boolean invulnerableWhileBusy, fromSeal;
    private final Map<Move, Float> ready = new EnumMap<>(Move.class);
    private final List<Runnable> queue = new ArrayList<>();
    private final List<Integer> delays = new ArrayList<>();

    public TempleBoss(EntityType<? extends Monster> type, Level level, BossKind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = 0;
        this.setPersistenceRequired();
        this.bar = new ServerBossEvent(name(1), kind.bar, kind.boss ? BossEvent.BossBarOverlay.NOTCHED_10 : BossEvent.BossBarOverlay.PROGRESS);
        for (Move m : Move.values()) {
            // the first moves come a little after the fight begins, the strongest later
            this.ready.put(m, m.cooldown * 0.45F);
        }
    }

    public static AttributeSupplier.Builder attributes(BossKind k) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, k.health).add(Attributes.ATTACK_DAMAGE, k.damage).add(Attributes.MOVEMENT_SPEED, k.speed)
            .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, k.boss ? 1.0 : 0.8).add(Attributes.SCALE, k.scale).add(Attributes.STEP_HEIGHT, 1.6)
            .add(Attributes.ATTACK_KNOCKBACK, 1.2);
    }

    private Component name(int phase) {
        String key = "entity.katanaslendarias." + this.kind.id + (phase > 1 && this.kind.boss ? ".phase" + phase : "");
        return Component.translatable(key).withStyle(this.kind.boss ? ChatFormatting.DARK_RED : ChatFormatting.GOLD);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // Keep vanilla pursuit, but let the move scheduler own every attack and recovery.
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                // COMBO is the close-range attack in every phase.
            }
        });
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, TempleBoss.class, TempleMinion.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, false));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data) {
        dress();
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    /** the armour of their rank and their blade, for show: none of it drops, and the blade's own stats do not count */
    public void dress() {
        ArmorItem.Type[] t = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
        EquipmentSlot[] s = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) {
            this.setItemSlot(s[i], KLArmor.piece(this.kind.armor, t[i]));
            this.setDropChance(s[i], 0);
        }
        ItemStack blade = new ItemStack(this.kind.held.item());
        blade.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
        this.setItemSlot(EquipmentSlot.MAINHAND, blade);
        this.setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    // ------------------------------------------------------------------ helpers

    private ServerLevel server() {
        return (ServerLevel) this.level();
    }

    private Theme th() {
        return this.kind.theme;
    }

    private void fx(int kind, Vec3 pos, Vec3 vec, float a, float b, Theme t, int life) {
        KLNetwork.fx(server(), kind, pos, vec, a, b, t, life);
    }

    private void sound(Vec3 at, SoundEvent s, float v, float p) {
        this.level().playSound(null, at.x, at.y, at.z, BattleCue.voice(this, s), SoundSource.HOSTILE, v, p);
    }

    /** who they fight: players who can be hurt, their pets and golems */
    private List<LivingEntity> foes(Vec3 c, double r) {
        return this.level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), e -> e != this && e.isAlive() && !Juggle.evading(e) && e.position().distanceToSqr(c) <= r * r
            && (e instanceof Player p ? !p.isCreative() && !p.isSpectator() : e instanceof IronGolem || e instanceof OwnableEntity o && o.getOwnerUUID() != null));
    }

    private double strikePower() {
        return this.getAttributeValue(Attributes.ATTACK_DAMAGE) * BossPace.DAMAGE;
    }

    private void hit(LivingEntity e, double mult) {
        if (Juggle.evading(e)) {
            return;
        }
        e.invulnerableTime = 0;
        e.hurt(this.damageSources().mobAttack(this), (float) (strikePower() * mult));
    }

    /** a wide move hits each foe once per window, however many of its pieces touch them */
    private boolean once(LivingEntity e, int window) {
        long w = this.level().getGameTime() / window;
        if (e.getPersistentData().getLong(HIT_KEY) == w) {
            return false;
        }
        e.getPersistentData().putLong(HIT_KEY, w);
        return true;
    }

    private void push(LivingEntity e, Vec3 v) {
        if (Juggle.evading(e)) {
            return;
        }
        e.setDeltaMovement(v);
        e.hurtMarked = true;
        // whoever a boss throws does not die of the landing
        e.getPersistentData().putLong(THROWN, this.level().getGameTime() + 200);
    }

    private static final String THROWN = "katanaslendarias_thrown";

    @net.neoforged.fml.common.EventBusSubscriber(modid = com.katanaslendarias.KatanasLendarias.MODID)
    public static final class Landing {
        private Landing() {
        }

        @net.neoforged.bus.api.SubscribeEvent
        public static void fall(net.neoforged.neoforge.event.entity.living.LivingFallEvent event) {
            LivingEntity e = event.getEntity();
            // the landing after a throw is free, once: the protection ends when they touch the ground
            if (e.getPersistentData().getLong(THROWN) >= e.level().getGameTime()) {
                event.setDamageMultiplier(0);
                e.getPersistentData().remove(THROWN);
            }
        }
    }

    /** cold slows and freezes, fire burns, shadow blinds, storm throws off balance */
    private void afflict(LivingEntity e, int ticks) {
        if (Juggle.evading(e)) {
            return;
        }
        switch (this.kind.touch()) {
            case COLD -> chill(e, ticks);
            case FIRE -> e.igniteForSeconds(Math.max(2, ticks / 20));
            case SHADOW -> {
                e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, ticks + 40, 0));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
            }
            case STORM -> {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 2));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0));
            }
        }
    }

    private Theme mood() {
        return switch (this.kind.touch()) {
            case COLD -> Theme.FROST;
            case FIRE -> Theme.INFERNO;
            case SHADOW -> Theme.SHADOW;
            case STORM -> Theme.WIND;
        };
    }

    private SoundEvent stormSound() {
        return switch (this.kind.touch()) {
            case COLD -> KLSounds.BLIZZARD.get();
            case FIRE -> KLSounds.FIRESTORM.get();
            case SHADOW -> KLSounds.DREAD.get();
            case STORM -> KLSounds.TORNADO.get();
        };
    }

    private void chill(LivingEntity e, int ticks) {
        if (Juggle.evading(e)) {
            return;
        }
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 2));
        e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 60, e.getTicksFrozen() + ticks));
    }

    /** moves that land a little later run on their own clock: they stop with them */
    private void later(int ticks, Runnable r) {
        this.queue.add(r);
        this.delays.add(ticks);
    }

    private void take(int ticks, boolean untouchable) {
        this.busy = ticks;
        this.invulnerableWhileBusy = untouchable;
        this.getNavigation().stop();
    }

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
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // the void and /kill are not blows: nothing holds them back
            return super.hurt(source, amount);
        }
        if ((this.intro > 0 || this.busy > 0 && this.invulnerableWhileBusy) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // nothing reaches them while they rise, nor while they change
            return false;
        }
        if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING) || source.getEntity() instanceof TempleMinion
            || source.getEntity() instanceof TempleBoss) {
            return false;
        }
        // a boss loses at most 6% of its life to one blow, a guardian 10%: no single trick ends the fight
        return super.hurt(source, Math.min(amount * this.kind.resist(), this.getMaxHealth() * (this.kind.boss ? 0.06F : 0.1F) * this.kind.resist()));
    }

    /** the armour is for show: it takes a quarter of every blow, never the four fifths the game would give it */
    @Override
    protected float getDamageAfterArmorAbsorb(DamageSource source, float amount) {
        return source.is(DamageTypeTags.BYPASSES_ARMOR) ? amount : amount * 0.75F;
    }

    @Override
    protected void customServerAiStep() {
        BattleCue.intro(this, this.intro);
        super.customServerAiStep();
        this.bar.setProgress(this.getHealth() / this.getMaxHealth());
        for (int i = 0; i < this.delays.size(); i++) {
            int d = this.delays.get(i) - 1;
            this.delays.set(i, d);
            if (d <= 0) {
                Runnable r = this.queue.remove(i);
                this.delays.remove(i);
                i--;
                if (this.isAlive()) {
                    r.run();
                }
            }
        }
        if (this.intro > 0) {
            if (--this.intro == 0) {
                this.sound(this.position(), KLSounds.ONI.get(), 4.0F, this.kind == BossKind.YUKIHIME ? 1.1F : this.kind == BossKind.SHUTEN ? 0.45F : 0.6F);
            }
            this.getNavigation().stop();
            return;
        }
        float hp = this.getHealth() / this.getMaxHealth();
        if (this.busy == 0 && this.phase <= this.kind.phases.length && hp < this.kind.phases[this.phase - 1]) {
            changePhase();
            return;
        }
        // Readiness may advance during recovery, but cannot bypass the busy timer.
        float speed = 1 + (this.phase - 1) * 0.15F;
        Move[] pool = this.kind.moves[Math.min(this.phase, this.kind.moves.length) - 1];
        for (Move m : pool) {
            this.ready.put(m, this.ready.get(m) - speed);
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
        for (Move m : pool) {
            if (this.ready.get(m) <= 0 && inReach(m, d)) {
                this.ready.put(m, (float) m.cooldown);
                use(m, t);
                return;
            }
        }
    }

    private static boolean inReach(Move m, double d) {
        return switch (m) {
            case COMBO -> d < 5.5;
            case DASH -> d < 20;
            case CRESCENTS -> d < 18;
            case LEAP -> d < 16;
            case SPECTER -> d < 14;
            case NOVA, ROAR -> d < 9;
            case FOXFIRE -> d < 24;
            default -> true;
        };
    }

    private void use(Move m, LivingEntity t) {
        switch (m) {
            case COMBO -> combo(t);
            case DASH -> iaiDash(t);
            case CRESCENTS -> crescents(t, this.phase == 1 ? 3 : 5);
            case LEAP -> leap(t);
            case RAIN -> bladeRain();
            case SPECTER -> specterCut(t);
            case FINALE -> finale();
            case NOVA -> nova();
            case BLIZZARD -> blizzard();
            case FOXFIRE -> foxfire();
            case CLONES -> clones();
            case ROAR -> roar();
            case SUMMON -> summon(3);
            case PILLARS -> pillars();
        }
    }

    // ------------------------------------------------------------------ moves

    /** Recovery starts on the final cut and is independent of phase cooldown acceleration. */
    private void combo(LivingEntity t) {
        int n = BossPace.cuts(this.kind.boss, this.phase);
        BattleCue.start(this, 16 + n, this.phase);
        take(BossPace.recovery(n), false);
        if (!net.neoforged.fml.loading.FMLEnvironment.production) {
            com.katanaslendarias.KatanasLendarias.LOGGER.info("KLTEST combo {} phase {} cuts {}", this.kind, this.phase, n);
        }
        for (int i = 0; i < n; i++) {
            final int k = i;
            final boolean last = i == n - 1;
            later(BossPace.cutAt(i), () -> {
                if (!t.isAlive() || Juggle.evading(t)) {
                    return;
                }
                this.lookAt(t, 360, 360);
                Vec3 f = t.position().subtract(this.position()).multiply(1, 0, 1).normalize();
                if (this.distanceTo(t) > 2.5) {
                    this.setDeltaMovement(f.x * 0.37, this.getDeltaMovement().y, f.z * 0.37);
                    this.hurtMarked = true;
                }
                this.swing(k % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
                Vec3 at = this.position().add(0, this.getBbHeight() * 0.45, 0).add(f.scale(1.6 + this.kind.scale * 0.4));
                fx(SLASH, at, f, k % 2 == 0 ? -35 : 35, last ? 3.4F : 2.4F, th(), 7);
                this.sound(at, last ? KLSounds.CUT_GIANT.get() : KLSounds.SWING.get(), last ? 2.0F : 1.4F, 0.8F + k * 0.07F);
                for (LivingEntity e : foes(at, 2.6 + this.kind.scale * 0.4)) {
                    hit(e, last ? 1.0 : 0.5);
                    if (last) {
                        push(e, f.scale(0.82).add(0, 0.24, 0));
                        afflict(e, 16);
                        fx(CUT_X, e.position().add(0, 1, 0), f, 1.8F, 0, th(), 9);
                    }
                }
            });
        }
    }

    /** a flash step through the target, the cut arrives after the light */
    private void iaiDash(LivingEntity t) {
        BattleCue.start(this, 2, this.phase);
        take(35, false); // impact on tick 15, followed by a one-second opening
        this.lookAt(t, 360, 360);
        if (this.distanceTo(t) < 6) {
            // too close for a draw: one step back out of reach, then the cut
            Vec3 back = this.position().subtract(t.position()).multiply(1, 0, 1).normalize().scale(7);
            Vec3 to = this.position().add(back);
            if (this.level().noCollision(this, this.getBoundingBox().move(back))) {
                fx(STREAK, this.position().add(0, 2, 0), to.add(0, 2, 0), 0.3F, 0, th(), 10);
                this.teleportTo(to.x, to.y, to.z);
                this.sound(to, KLSounds.BLINK.get(), 2.0F, 0.8F);
            }
        }
        Vec3 from = this.position();
        this.sound(from, KLSounds.DRAW.get(), 3.0F, 0.7F);
        fx(AURA, from, UP, 1.6F, 0, th(), 12);
        later(10, () -> {
            Vec3 to0 = t.position(), dir = to0.subtract(from).multiply(1, 0, 1).normalize(), to = to0.add(dir.scale(4));
            if (!this.level().noCollision(this, this.getBoundingBox().move(to.subtract(this.position())))) {
                to = to0;
            }
            this.teleportTo(to.x, to.y, to.z);
            fx(STREAK, from.add(0, 2, 0), to.add(0, 2, 0), 0.5F, 0, th(), 14);
            Vec3 a = from.add(0, 1.5, 0), b = to.add(0, 1.5, 0);
            for (LivingEntity e : foes(a.add(b).scale(0.5), a.distanceTo(b) * 0.5 + 3)) {
                Vec3 mm = e.position().add(0, 1, 0);
                double k = Math.max(0, Math.min(1, mm.subtract(a).dot(b.subtract(a)) / Math.max(0.1, b.subtract(a).lengthSqr())));
                if (mm.distanceTo(a.lerp(b, k)) < 3.2) {
                    later(5, () -> {
                        fx(CUT_X, e.position().add(0, 1, 0), dir, 2.2F, 0, th(), 10);
                        hit(e, 1.2);
                        afflict(e, 60);
                        this.sound(e.position(), KLSounds.CUT_GIANT.get(), 2.0F, 1.2F);
                    });
                }
            }
            this.sound(to, KLSounds.SWING.get(), 3.0F, 0.6F);
        });
    }

    /** crescents that fly along the ground */
    private void crescents(LivingEntity t, int n) {
        BattleCue.start(this, 3, this.phase);
        take(22, false);
        this.lookAt(t, 360, 360);
        this.swing(InteractionHand.MAIN_HAND);
        this.sound(this.position(), KLSounds.CHARGE.get(), 2.0F, 0.8F);
        Vec3 o = this.position().add(0, 1.4, 0), f = t.position().subtract(this.position()).multiply(1, 0, 1).normalize();
        for (int k = 0; k < n; k++) {
            double a = (k - (n - 1) / 2.0) * 0.32;
            Vec3 d = new Vec3(f.x * Math.cos(a) - f.z * Math.sin(a), 0, f.x * Math.sin(a) + f.z * Math.cos(a));
            for (int i = 0; i < 7; i++) {
                final int s = i;
                later(8 + i * 2, () -> {
                    Vec3 c = o.add(d.scale(2.5 + s * 2.6));
                    fx(SLASH, c, d, 8, 2.8F, th(), 7);
                    for (LivingEntity e : foes(c, 2.2)) {
                        if (once(e, 20)) {
                            hit(e, 0.8);
                            push(e, d.scale(0.8).add(0, 0.3, 0));
                            afflict(e, 40);
                        }
                    }
                });
            }
        }
        later(8, () -> this.sound(this.position(), KLSounds.SWING.get(), 3.0F, 0.5F));
    }

    /** up, over the target, and down like a meteor */
    private void leap(LivingEntity t) {
        BattleCue.start(this, 4, this.phase);
        take(30, false);
        this.sound(this.position(), KLSounds.ONI.get(), 2.5F, 0.9F);
        later(6, () -> {
            Vec3 d = t.position().subtract(this.position());
            this.setDeltaMovement(d.x * 0.11, 1.25, d.z * 0.11);
            this.hurtMarked = true;
            fx(RING, this.position().add(0, 0.2, 0), UP, 5.0F, 0, th(), 12);
        });
        later(20, () -> {
            this.setDeltaMovement(0, -2.6, 0);
            this.hurtMarked = true;
        });
        later(27, () -> {
            Vec3 c = this.position();
            double r = this.kind.boss ? 7.5 : 6.0;
            fx(BLAST, c, UP, (float) r * 0.75F, 1, th(), 0);
            fx(RING, c.add(0, 0.2, 0), UP, (float) r * 1.5F, 0, th(), 16);
            fx(SHAKE, c, UP, 2.4F, 0, th(), 0);
            KLTerrain.crater(server(), c, this.kind.boss ? 3.0 : 2.0, th());
            this.sound(c, KLSounds.BOOM_MID.get(), 3.0F, 0.8F);
            for (LivingEntity e : foes(c, r)) {
                hit(e, 1.4 * (1 - e.distanceTo(this) / (r * 1.6)));
                Vec3 out = e.position().subtract(c).multiply(1, 0, 1).normalize();
                push(e, out.scale(1.3).add(0, 0.7, 0));
            }
        });
    }

    /** their blades (or icicles) fall where their enemies stand */
    private void bladeRain() {
        BattleCue.start(this, 5, this.phase);
        take(26, false);
        this.swing(InteractionHand.MAIN_HAND);
        this.sound(this.position(), KLSounds.GATE.get(), 3.0F, 0.7F);
        for (LivingEntity e : foes(this.position(), 26)) {
            Vec3 sky = e.position().add(0, 14, 0);
            fx(GATE, sky, new Vec3(0, -1, 0), 4.0F, 0, th(), 50);
            for (int i = 0; i < 9; i++) {
                final int k = i;
                later(14 + i * 4, () -> {
                    if (!e.isAlive()) {
                        return;
                    }
                    Vec3 at = e.position().add((this.random.nextDouble() - 0.5) * 3, 0, (this.random.nextDouble() - 0.5) * 3);
                    Vec3 from = sky.add((this.random.nextDouble() - 0.5) * 5, 0, (this.random.nextDouble() - 0.5) * 5);
                    this.level().addFreshEntity(FallingBladeEntity.create(this.level(), this, th(), from, at.subtract(from).normalize().scale(1.6), 1.4F,
                        (float) (strikePower() * 0.45), 1.8F));
                    if (k % 3 == 0) {
                        this.sound(from, this.kind == BossKind.YUKIHIME ? KLSounds.ICE.get() : KLSounds.SWORD_RAIN.get(), 2.0F, 1.0F);
                    }
                });
            }
        }
    }

    /** a giant of shadow rises behind them and cuts the whole field in front */
    private void specterCut(LivingEntity t) {
        BattleCue.start(this, 6, this.phase);
        take(34, false);
        this.lookAt(t, 360, 360);
        Vec3 f = t.position().subtract(this.position()).multiply(1, 0, 1).normalize();
        KLNetwork.fx(server(), SPECTER, this.position(), f, this.getId(), 0, th(), 42);
        this.sound(this.position(), KLSounds.SPECTER.get(), 3.0F, 0.75F);
        later(18, () -> {
            Vec3 c = this.position();
            fx(SLASH, c.add(f.scale(6)).add(0, 4, 0), f, 88, 9.0F, th(), 10);
            fx(BLAST, c.add(f.scale(9)), UP, 6.0F, 1, th(), 0);
            fx(SHAKE, c, UP, 3.0F, 0, th(), 0);
            KLTerrain.trench(server(), c.add(f.scale(3)), c.add(f.scale(16)), 2.0, th());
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

    /** a ring of frost bursts from where she stands */
    private void nova() {
        BattleCue.start(this, 7, this.phase);
        take(24, false);
        Vec3 c = this.position();
        fx(AURA, c, UP, 1.8F, 0, th(), 16);
        this.sound(c, KLSounds.CHARGE.get(), 2.0F, 1.3F);
        later(14, () -> {
            Vec3 p = this.position();
            fx(DOME, p, UP, 7.0F, 0, th(), 16);
            fx(RING, p.add(0, 0.2, 0), UP, 11.0F, 0, th(), 16);
            this.sound(p, this.kind.touch() == BossKind.Touch.COLD ? KLSounds.ICE.get() : KLSounds.BOOM_SMALL.get(), 3.0F, 0.8F);
            this.sound(p, this.kind.touch() == BossKind.Touch.COLD ? KLSounds.SHATTER.get() : KLSounds.FIRE_WHOOSH.get(), 2.0F, 1.1F);
            for (LivingEntity e : foes(p, 8)) {
                hit(e, 1.0);
                afflict(e, 100);
                e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 1));
            }
        });
    }

    /** the storm comes down on the whole temple: cold that cuts, and ice falling */
    private void blizzard() {
        BattleCue.start(this, 8, this.phase);
        take(30, false);
        Vec3 c = this.position();
        fx(TINT, c, UP, 0.35F, 0, mood(), 130);
        fx(MIST, c, UP, 20.0F, 2.0F, mood(), 130);
        this.sound(c, stormSound(), 4.0F, 1.0F);
        for (int i = 0; i < 12; i++) {
            later(10 + i * 10, () -> {
                for (LivingEntity e : foes(this.position(), 20)) {
                    hit(e, 0.25);
                    afflict(e, 30);
                    if (this.random.nextFloat() < 0.35F) {
                        Vec3 from = e.position().add(this.random.nextGaussian() * 2, 12, this.random.nextGaussian() * 2);
                        this.level().addFreshEntity(FallingBladeEntity.create(this.level(), this, th(), from, e.position().subtract(from).normalize().scale(1.5), 1.1F,
                            (float) (strikePower() * 0.35), 1.4F));
                    }
                }
            });
        }
    }

    /** fox fire: pale flames that find each foe and burst */
    private void foxfire() {
        BattleCue.start(this, 9, this.phase);
        take(20, false);
        this.swing(InteractionHand.MAIN_HAND);
        Vec3 o = this.position().add(0, this.getBbHeight() * 0.8, 0);
        this.sound(o, KLSounds.FIRE_WHOOSH.get(), 2.0F, 1.4F);
        List<LivingEntity> l = foes(this.position(), 24);
        int n = this.phase >= 2 ? 7 : 5;
        for (int i = 0; i < n && !l.isEmpty(); i++) {
            LivingEntity e = l.get(i % l.size());
            final int k = i;
            later(4 + i * 4, () -> {
                if (!e.isAlive()) {
                    return;
                }
                Vec3 start = o.add(Math.cos(k * 1.3) * 2, 1 + Math.sin(k) * 0.6, Math.sin(k * 1.3) * 2), hitAt = e.position().add(0, 1, 0);
                fx(COMET, start, hitAt, 0.45F, 0, th(), 9);
                later(9, () -> {
                    fx(DOME, hitAt, UP, 2.2F, 0, th(), 10);
                    this.sound(hitAt, KLSounds.BOOM_SMALL.get(), 1.6F, 1.4F);
                    for (LivingEntity x : foes(hitAt, 2.4)) {
                        hit(x, 0.7);
                        x.igniteForSeconds(3);
                    }
                });
            });
        }
    }

    /** two shadows of her step out of the mist and fight beside her */
    private void clones() {
        BattleCue.start(this, 10, this.phase);
        take(26, true);
        Vec3 c = this.position();
        fx(MIST, c, UP, 6.0F, 2.0F, th(), 40);
        this.sound(c, KLSounds.BLINK.get(), 2.0F, 0.6F);
        later(12, () -> {
            for (int i = 0; i < 2; i++) {
                double a = this.random.nextDouble() * Math.PI * 2;
                TempleMinion m = KLEntities.SHINOBI.get().create(this.level());
                if (m != null) {
                    Vec3 at = this.position().add(Math.cos(a) * 3, 0, Math.sin(a) * 3);
                    m.moveTo(at.x, at.y, at.z, this.getYRot(), 0);
                    m.finalizeSpawn(server(), this.level().getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
                    m.fleeting(400);
                    m.setTarget(this.getTarget());
                    this.level().addFreshEntity(m);
                    fx(MIST, at, UP, 2.0F, 1.0F, th(), 20);
                }
            }
        });
    }

    /** a roar that throws everyone back and takes the strength from their arms */
    private void roar() {
        BattleCue.start(this, 11, this.phase);
        take(28, false);
        Vec3 c = this.position();
        this.sound(c, KLSounds.ONI.get(), 4.0F, this.kind == BossKind.SHUTEN ? 0.5F : 0.75F);
        fx(RING, c.add(0, 1.5, 0), UP, 12.0F, 0, th(), 14);
        fx(SHAKE, c, UP, 1.8F, 0, th(), 0);
        for (LivingEntity e : foes(c, 10)) {
            hit(e, 0.5);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
            Vec3 out = e.position().subtract(c).multiply(1, 0, 1).normalize();
            push(e, out.scale(1.5).add(0, 0.5, 0));
        }
    }

    /** the gates open and the temple's servants answer */
    private void summon(int n) {
        BattleCue.start(this, 12, this.phase);
        take(30, true);
        Vec3 c = this.position();
        if (this.level().getEntitiesOfClass(TempleMinion.class, this.getBoundingBox().inflate(24)).size() >= 8) {
            return;
        }
        this.sound(c, KLSounds.BELL_BIG.get(), 4.0F, 0.6F);
        fx(GATE, c.add(0, 0.2, 0), UP, 5.0F, 0, th(), 40);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + this.random.nextDouble();
            Vec3 at = c.add(Math.cos(a) * 5, 0, Math.sin(a) * 5);
            later(16 + i * 4, () -> {
                EntityType<TempleMinion> type = this.random.nextFloat() < 0.3F ? KLEntities.YUMI.get() : this.kind == BossKind.SHUTEN && this.random.nextBoolean()
                    ? KLEntities.SHINOBI.get() : KLEntities.ASHIGARU.get();
                TempleMinion m = type.create(this.level());
                if (m != null) {
                    m.moveTo(at.x, at.y + 0.5, at.z, this.random.nextFloat() * 360, 0);
                    m.finalizeSpawn(server(), this.level().getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
                    m.fleeting(900);
                    m.setTarget(this.getTarget());
                    this.level().addFreshEntity(m);
                    fx(PILLAR, at, UP, 6.0F, 0.6F, th(), 16);
                }
            });
        }
    }

    /** a seal glows under each foe; a moment later a pillar of the abyss rises from it */
    private void pillars() {
        BattleCue.start(this, 13, this.phase);
        take(24, false);
        this.swing(InteractionHand.MAIN_HAND);
        this.sound(this.position(), KLSounds.DREAD.get(), 3.0F, 0.9F);
        for (LivingEntity e : foes(this.position(), 26)) {
            Vec3 at = e.position();
            fx(GATE, at.add(0, 0.15, 0), UP, 2.6F, 0, th(), 24);
            later(22, () -> {
                fx(PILLAR, at, UP, 18.0F, 1.6F, th(), 18);
                this.sound(at, KLSounds.BOOM_SMALL.get(), 2.0F, 0.6F);
                for (LivingEntity x : foes(at, 2.6)) {
                    hit(x, 1.6);
                    push(x, new Vec3(0, 1.1, 0));
                }
            });
        }
    }

    /**
     * The last move of each lord. Kagemaru: the blood moon. Yukihime: eternal winter, a white moon and crescents that freeze.
     * Shuten: the eclipse, a black sun and pillars of the abyss on every side.
     */
    private void finale() {
        BattleCue.start(this, 14, this.phase);
        take(80, true);
        Vec3 c = this.position();
        Theme t = th();
        this.sound(c, KLSounds.MOON_RISE.get(), 5.0F, this.kind == BossKind.SHUTEN ? 0.9F : 1.3F);
        this.sound(c, KLSounds.DREAD.get(), 4.0F, 0.8F);
        fx(TINT, c, UP, this.kind == BossKind.SHUTEN ? 0.6F : 0.45F, 0, this.kind.touch() == BossKind.Touch.COLD ? Theme.FROST : t, 90);
        fx(SUN, c.add(0, 20, 0).subtract(KLEffects.forward(this).scale(14)), Vec3.ZERO, this.kind == BossKind.SHUTEN ? 9.0F : 7.0F, 0, t, 90);
        fx(AURA, c, UP, 2.4F, 0, t, 70);
        int waves = this.kind == BossKind.SHUTEN ? 4 : 3;
        for (int w = 0; w < waves; w++) {
            final int ww = w;
            later(30 + w * 12, () -> {
                Vec3 o = this.position().add(0, 1.4, 0);
                this.swing(InteractionHand.MAIN_HAND);
                this.sound(o, KLSounds.CUT_GIANT.get(), 4.0F, 0.8F + ww * 0.1F);
                for (int k = 0; k < 12; k++) {
                    double a = k * Math.PI / 6 + ww * 0.26;
                    Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                    for (int i = 0; i < 6; i++) {
                        final int s = i;
                        later(1 + i * 2, () -> {
                            Vec3 p = o.add(d.scale(3 + s * 3.0));
                            fx(SLASH, p, d, 6, 3.0F, t, 7);
                            for (LivingEntity e : foes(p, 2.4)) {
                                if (once(e, 12)) {
                                    hit(e, 0.9);
                                    push(e, d.scale(1.0).add(0, 0.4, 0));
                                    afflict(e, 80);
                                }
                            }
                        });
                    }
                }
                if (this.kind == BossKind.SHUTEN) {
                    pillars();
                    this.busy = Math.max(this.busy, 20);
                }
            });
        }
    }

    private void changePhase() {
        BattleCue.start(this, 15, this.phase);
        this.phase++;
        take(50, true);
        Vec3 c = this.position();
        this.bar.setName(name(this.phase));
        boolean last = this.phase > this.kind.phases.length;
        if (this.kind.boss && last) {
            this.bar.setColor(this.kind == BossKind.YUKIHIME ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.PURPLE);
            this.bar.setDarkenScreen(true);
        }
        this.sound(c, KLSounds.ONI.get(), 5.0F, last ? 0.5F : 0.7F);
        this.sound(c, this.kind.boss ? KLSounds.BELL_BIG.get() : KLSounds.TAIKO.get(), 4.0F, 0.6F);
        fx(PILLAR, c, UP, this.kind.boss ? 30.0F : 16.0F, 1.0F, th(), 40);
        fx(RING, c.add(0, 0.2, 0), UP, this.kind.boss ? 16.0F : 10.0F, 0, th(), 20);
        fx(SHAKE, c, UP, this.kind.boss ? 3.0F : 1.5F, 0, th(), 0);
        fx(AURA, c, UP, 2.0F, 0, th(), 50);
        for (LivingEntity e : foes(c, 10)) {
            Vec3 out = e.position().subtract(c).multiply(1, 0, 1).normalize();
            push(e, out.scale(1.6).add(0, 0.6, 0));
        }
        this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, -1, this.phase - 2, false, false));
        if (this.phase == 2 && java.util.Arrays.asList(this.kind.moves[1]).contains(Move.SUMMON)) {
            // the gates open the moment the second phase begins
            later(30, () -> summon(4));
            this.ready.put(Move.SUMMON, (float) Move.SUMMON.cooldown);
        }
        this.heal(this.getMaxHealth() * 0.04F);
        // the moves of the new phase come soon, the finale first
        for (Move m : this.kind.moves[Math.min(this.phase, this.kind.moves.length) - 1]) {
            this.ready.put(m, Math.min(this.ready.get(m), m == Move.FINALE ? 40F : m.cooldown * 0.3F));
        }
    }

    // ------------------------------------------------------------------ death

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel)) {
            return;
        }
        Vec3 c = this.position();
        int end = this.kind.boss ? 60 : 30;
        if (this.deathTime == 1) {
            this.bar.setProgress(0);
            this.sound(c, KLSounds.SPECTER.get(), 5.0F, 0.5F);
            fx(AURA, c, UP, 2.6F, 0, th(), end);
        }
        if (this.deathTime % 8 == 0 && this.deathTime < end - 4) {
            Vec3 d = new Vec3(this.random.nextGaussian(), 0.4 + this.random.nextDouble(), this.random.nextGaussian()).normalize();
            fx(STREAK, c.add(0, 2, 0), c.add(0, 2, 0).add(d.scale(9)), 0.3F, 0, th(), 10);
            this.sound(c, KLSounds.SWORD_HIT.get(), 2.0F, 0.7F + this.deathTime * 0.01F);
        }
        if (this.deathTime >= end) {
            fx(BLAST, c, UP, this.kind.boss ? 8.0F : 5.0F, 1, th(), 0);
            fx(FLASH, c, UP, this.kind.boss ? 0.6F : 0.3F, 0, th(), 0);
            this.sound(c, this.kind.boss ? KLSounds.BOOM_BIG.get() : KLSounds.BOOM_MID.get(), 5.0F, 0.9F);
            drops();
            this.bar.removeAllPlayers();
            this.remove(RemovalReason.KILLED);
        }
    }

    /** the lords drop their own blade; everyone drops technique scrolls */
    private void drops() {
        ServerLevel l = server();
        Vec3 c = this.position();
        switch (this.kind) {
            case KAGEMARU -> {
                this.spawnAtLocation(new ItemStack(KLItems.AKATSUKI_KATANA.get()));
                this.spawnAtLocation(new ItemStack(KLItems.LEGENDARY_CORE.get(), 2));
                this.spawnAtLocation(scroll(4));
                if (this.fromSeal) {
                    this.spawnAtLocation(new ItemStack(KLItems.SHOGUN_SEAL.get()));
                }
                ExperienceOrb.award(l, c, 800);
            }
            case YUKIHIME -> {
                this.spawnAtLocation(new ItemStack(KLItems.YUKI_KATANA.get()));
                this.spawnAtLocation(new ItemStack(KLItems.LEGENDARY_CORE.get(), 2));
                this.spawnAtLocation(scroll(4));
                ExperienceOrb.award(l, c, 1000);
            }
            case HANZO, RYUO, SUZAKU -> {
                this.spawnAtLocation(new ItemStack(this.kind.held.item()));
                this.spawnAtLocation(new ItemStack(KLItems.LEGENDARY_CORE.get(), 2));
                this.spawnAtLocation(scroll(4));
                ExperienceOrb.award(l, c, 1000);
            }
            case SHUTEN -> {
                this.spawnAtLocation(new ItemStack(KLItems.TENMA_KATANA.get()));
                this.spawnAtLocation(new ItemStack(KLItems.LEGENDARY_CORE.get(), 4));
                this.spawnAtLocation(scroll(5));
                this.spawnAtLocation(new ItemStack(KLItems.NETHERITE_WHETSTONE.get(), 3));
                this.spawnAtLocation(new ItemStack(KLItems.DEMON_HEART.get()));
                ExperienceOrb.award(l, c, 2000);
            }
            default -> {
                this.spawnAtLocation(scroll(this.random.nextFloat() < 0.35F ? 3 : 2));
                this.spawnAtLocation(new ItemStack(KLItems.DIAMOND_WHETSTONE.get(), 1 + this.random.nextInt(2)));
                this.spawnAtLocation(new ItemStack(Items.GOLD_INGOT, 4 + this.random.nextInt(5)));
                ExperienceOrb.award(l, c, 200);
            }
        }
        for (ItemEntity it : this.level().getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(3))) {
            it.setUnlimitedLifetime();
            it.setGlowingTag(true);
        }
    }

    private ItemStack scroll(int stars) {
        return TechniqueScrollItem.of(KLItems.TECHNIQUE_SCROLL.get(), Technique.random(stars, this.random));
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.kind == BossKind.SHUTEN && reason.shouldDestroy() && this.level() instanceof ServerLevel l) {
            // he has fallen (or was taken from the world): his heart can call him back
            com.katanaslendarias.world.KLWorldData.of(l).shuten(com.katanaslendarias.world.KLWorldData.Shuten.FALLEN);
        }
        this.bar.removeAllPlayers();
        super.remove(reason);
    }

    // ------------------------------------------------------------------ saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("KLPhase", this.phase);
        tag.putBoolean("KLSeal", this.fromSeal);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.phase = Math.max(1, tag.getInt("KLPhase"));
        this.fromSeal = tag.getBoolean("KLSeal");
        this.intro = 0;
        this.bar.setName(name(this.phase));
    }

    /** a few seconds of rising before the fight */
    public void rise(boolean seal) {
        this.intro = 50;
        this.fromSeal = seal;
    }

    // ------------------------------------------------------------------ summoning

    /** the ritual that wakes a lord or a guardian: the circle opens, bells, pillars of light, lightning, and they stand there */
    public static void ritual(ServerLevel level, Vec3 at, BossKind kind, boolean seal) {
        Theme t = kind.theme;
        Vec3 up = new Vec3(0, 1, 0);
        int tolls = kind.boss ? 3 : 1;
        int wait = kind.boss ? 92 : 36;
        KLNetwork.fx(level, GATE, at.add(0, 0.1, 0), up, kind.boss ? 5.5F : 3.5F, 0, t, wait + 18);
        KLNetwork.fx(level, MIST, at, up, kind.boss ? 12.0F : 6.0F, 2.5F, kind == BossKind.YUKIHIME ? Theme.FROST : t, wait + 48);
        if (kind.boss) {
            KLNetwork.fx(level, TINT, at, up, 0.3F, 0, kind == BossKind.YUKIHIME ? Theme.FROST : t, wait + 18);
        }
        for (int i = 0; i < tolls; i++) {
            final int k = i;
            com.katanaslendarias.combat.KLPowers.later(level, i * 30, () -> {
                level.playSound(null, at.x, at.y, at.z, kind.boss ? KLSounds.BELL_BIG.get() : KLSounds.TAIKO.get(), SoundSource.HOSTILE, 6.0F, 0.55F + k * 0.05F);
                KLNetwork.fx(level, RING, at.add(0, 0.3, 0), up, 10.0F + k * 2, 0, t, 18);
                for (int q = 0; q < 4; q++) {
                    double a = q * Math.PI / 2 + k * 0.4;
                    KLNetwork.fx(level, PILLAR, at.add(Math.cos(a) * 5, 0, Math.sin(a) * 5), up, 16.0F + k * 6, 0.5F, t, 30);
                }
            });
        }
        com.katanaslendarias.combat.KLPowers.later(level, wait, () -> {
            if (kind.boss) {
                for (int i = 0; i < 3; i++) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                    if (bolt != null) {
                        bolt.moveTo(at.x + (i - 1) * 3, at.y, at.z + (i % 2) * 2);
                        bolt.setVisualOnly(true);
                        level.addFreshEntity(bolt);
                    }
                }
            }
            if (kind == BossKind.SHUTEN) {
            com.katanaslendarias.world.KLWorldData data = com.katanaslendarias.world.KLWorldData.of(level);
            if (data.shuten() == com.katanaslendarias.world.KLWorldData.Shuten.AWAKE) {
                return;
            }
            data.shuten(com.katanaslendarias.world.KLWorldData.Shuten.AWAKE);
        }
        TempleBoss boss = KLEntities.boss(kind).create(level);
            if (boss == null) {
                return;
            }
            boss.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
            boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()), MobSpawnType.EVENT, null);
            boss.rise(seal);
            level.addFreshEntity(boss);
            KLNetwork.fx(level, BLAST, at, up, kind.boss ? 7.0F : 4.0F, 1, t, 0);
            KLNetwork.fx(level, SHAKE, at, up, kind.boss ? 3.0F : 1.5F, 0, t, 0);
            KLNetwork.fx(level, AURA, at, up, 2.4F, 0, t, 50);
            level.playSound(null, at.x, at.y, at.z, kind.boss ? KLSounds.BOOM_BIG.get() : KLSounds.BOOM_MID.get(), SoundSource.HOSTILE, 5.0F, 0.8F);
        });
    }
}
