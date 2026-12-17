package com.katanaslendarias.entity;

import static com.katanaslendarias.net.FxPayload.*;

import com.katanaslendarias.item.Technique;
import com.katanaslendarias.item.TechniqueScrollItem;
import com.katanaslendarias.item.Theme;
import com.katanaslendarias.net.KLNetwork;
import com.katanaslendarias.registry.KLItems;
import com.katanaslendarias.registry.KLSounds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * The servants of the old temples: cursed ashigaru with spears of steel, shadow shinobi who step behind you, and ghost archers.
 * They guard the courtyards, come out of the temple's cages and answer when their lord calls.
 */
public class TempleMinion extends Monster implements RangedAttackMob {
    public enum Kind {
        ASHIGARU(34, 7, 0.26, 0x3a2a22), SHINOBI(26, 8, 0.33, 0x15151c), YUMI(24, 4, 0.27, 0x7a1820);

        public final int health;
        public final double damage, speed;
        public final int color;

        Kind(int health, double damage, double speed, int color) {
            this.health = health;
            this.damage = damage;
            this.speed = speed;
            this.color = color;
        }
    }

    public final Kind kind;
    /** summoned ones fade away after a while and drop nothing; 0 for the guards of a temple */
    private int fleeting;
    private int blink = 80;
    private boolean caged;

    public TempleMinion(EntityType<? extends Monster> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = 8;
        // goals that depend on the kind: the constructor of Mob registers the rest before the kind is known
        if (kind == Kind.YUMI) {
            this.goalSelector.addGoal(2, new RangedBowAttackGoal<>(this, 1.0, 30, 18.0F));
        } else {
            this.goalSelector.addGoal(2, new MeleeAttackGoal(this, kind == Kind.SHINOBI ? 1.3 : 1.1, true));
        }
    }

    public static AttributeSupplier.Builder attributes(Kind k) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, k.health).add(Attributes.ATTACK_DAMAGE, k.damage).add(Attributes.MOVEMENT_SPEED, k.speed)
            .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ARMOR, k == Kind.ASHIGARU ? 8 : 3);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, TempleBoss.class, TempleMinion.class).setAlertOthers(TempleMinion.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    public void fleeting(int ticks) {
        this.fleeting = ticks;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data) {
        // those born in the cages carry no scrolls: the cages never stop
        this.caged = reason == MobSpawnType.SPAWNER;
        dress();
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    private static ItemStack dyed(net.minecraft.world.item.Item item, int color) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.DYED_COLOR, new DyedItemColor(color, false));
        return s;
    }

    private void dress() {
        switch (this.kind) {
            case ASHIGARU -> {
                this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
                this.setItemSlot(EquipmentSlot.LEGS, dyed(Items.LEATHER_LEGGINGS, this.kind.color));
                this.setItemSlot(EquipmentSlot.MAINHAND, blade(KLItems.HAGANE_KATANA.get()));
            }
            case SHINOBI -> {
                this.setItemSlot(EquipmentSlot.HEAD, dyed(Items.LEATHER_HELMET, this.kind.color));
                this.setItemSlot(EquipmentSlot.CHEST, dyed(Items.LEATHER_CHESTPLATE, this.kind.color));
                this.setItemSlot(EquipmentSlot.LEGS, dyed(Items.LEATHER_LEGGINGS, this.kind.color));
                this.setItemSlot(EquipmentSlot.FEET, dyed(Items.LEATHER_BOOTS, this.kind.color));
                this.setItemSlot(EquipmentSlot.MAINHAND, blade(KLItems.SHADOW_KATANA.get()));
            }
            case YUMI -> {
                this.setItemSlot(EquipmentSlot.HEAD, dyed(Items.LEATHER_HELMET, DyeColor.WHITE.getTextureDiffuseColor()));
                this.setItemSlot(EquipmentSlot.CHEST, dyed(Items.LEATHER_CHESTPLATE, this.kind.color));
                this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            }
        }
        for (EquipmentSlot s : EquipmentSlot.values()) {
            this.setDropChance(s, 0);
        }
    }

    /** a blade for show: its own stats do not count */
    private static ItemStack blade(net.minecraft.world.item.Item item) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
        return s;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof TempleMinion || source.getEntity() instanceof TempleBoss) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.fleeting > 0 && --this.fleeting == 0) {
            KLNetwork.fx(level, MIST, this.position(), new Vec3(0, 1, 0), 1.5F, 1.0F, Theme.SHADOW, 20);
            this.discard();
            return;
        }
        LivingEntity t = this.getTarget();
        // the shinobi steps from the shadows behind whoever it hunts
        if (this.kind == Kind.SHINOBI && t != null && --this.blink <= 0 && this.distanceTo(t) > 4 && this.distanceTo(t) < 16) {
            this.blink = 100 + this.random.nextInt(60);
            Vec3 f = t.getLookAngle().multiply(1, 0, 1).normalize();
            Vec3 to = t.position().subtract(f.scale(1.8));
            if (level.noCollision(this, this.getBoundingBox().move(to.subtract(this.position())))) {
                KLNetwork.fx(level, MIST, this.position(), new Vec3(0, 1, 0), 1.2F, 1.0F, Theme.SHADOW, 16);
                this.teleportTo(to.x, to.y, to.z);
                level.playSound(null, to.x, to.y, to.z, KLSounds.BLINK.get(), SoundSource.HOSTILE, 1.0F, 0.8F);
                this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 0, false, false));
            }
        }
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        ItemStack bow = this.getItemInHand(ProjectileUtil.getWeaponHoldingHand(this, Items.BOW));
        ItemStack arrowStack = new ItemStack(Items.ARROW);
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, arrowStack, power, bow);
        double dx = target.getX() - this.getX(), dy = target.getY(0.33) - arrow.getY(), dz = target.getZ() - this.getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        arrow.shoot(dx, dy + d * 0.2, dz, 1.7F, 10 - this.level().getDifficulty().getId() * 3);
        arrow.setBaseDamage(3.0);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), net.minecraft.sounds.SoundEvents.SKELETON_SHOOT, SoundSource.HOSTILE, 1.0F,
            1.0F / (this.random.nextFloat() * 0.4F + 0.8F));
        this.level().addFreshEntity(arrow);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean hit) {
        super.dropCustomDeathLoot(level, source, hit);
        if (this.fleeting > 0) {
            return;
        }
        // now and then a servant carries a whetstone or a scroll of one or two stars
        float r = this.random.nextFloat();
        if (r < 0.06F && !this.caged) {
            this.spawnAtLocation(TechniqueScrollItem.of(KLItems.TECHNIQUE_SCROLL.get(), Technique.random(this.random.nextFloat() < 0.75F ? 1 : 2, this.random)));
        } else if (r < 0.2F) {
            this.spawnAtLocation(new ItemStack(KLItems.WHETSTONE.get()));
        }
        if (this.kind == Kind.YUMI && this.random.nextFloat() < 0.5F) {
            this.spawnAtLocation(new ItemStack(Items.ARROW, 1 + this.random.nextInt(3)));
        }
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return this.fleeting > 0;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("KLFleeting", this.fleeting);
        tag.putBoolean("KLCaged", this.caged);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.fleeting = tag.getInt("KLFleeting");
        this.caged = tag.getBoolean("KLCaged");
    }
}
