package com.katanaslendarias.combat;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.registry.KLSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.types.AirSlashAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.DashAttackAnimation;
import yesman.epicfight.api.animation.types.MovementAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Katana animations. The keyframes are baked from Vanguard's katana stance rig (same poses, same easing)
 * onto Epic Fight's biped; see assets/katanaslendarias/animmodels/animations/biped.
 */
public final class KLAnimations {
    private static final float BASIS_SPEED = 1.9F;

    public static AnimationManager.AnimationAccessor<StaticAnimation> IDLE;
    public static AnimationManager.AnimationAccessor<MovementAnimation> WALK;
    public static AnimationManager.AnimationAccessor<MovementAnimation> RUN;
    public static AnimationManager.AnimationAccessor<StaticAnimation> GUARD;

    // samurai: resting in the scabbard, drawing, sheathing
    public static AnimationManager.AnimationAccessor<StaticAnimation> SHEATH_IDLE;
    public static AnimationManager.AnimationAccessor<MovementAnimation> SHEATH_WALK;
    public static AnimationManager.AnimationAccessor<MovementAnimation> SHEATH_RUN;
    public static AnimationManager.AnimationAccessor<StaticAnimation> SHEATHE;
    public static AnimationManager.AnimationAccessor<StaticAnimation> SHEATHE_QUICK;
    public static AnimationManager.AnimationAccessor<ComboAttackAnimation> IAI;
    // powers of the armours
    public static AnimationManager.AnimationAccessor<StaticAnimation> TSUBAME, KIRI, KAME, TENGU, ONI, KITSUNE, RYUJIN, RYUJIN_BREATH, TSUKUYOMI, TSUKUYOMI_TIME, SHOGUN, SHOGUN_GUARD;
    /** the other armour powers, by file name */
    public static final java.util.Map<String, AnimationManager.AnimationAccessor<StaticAnimation>> ARMS = new java.util.HashMap<>();
    public static AnimationManager.AnimationAccessor<StaticAnimation> FLY_HOVER, FLY_GLIDE;

    public static AnimationManager.AnimationAccessor<ComboAttackAnimation> CUT1;
    public static AnimationManager.AnimationAccessor<ComboAttackAnimation> CUT2;
    public static AnimationManager.AnimationAccessor<ComboAttackAnimation> CUT3;
    public static AnimationManager.AnimationAccessor<ComboAttackAnimation> DASH_CUT;
    public static AnimationManager.AnimationAccessor<ComboAttackAnimation> CLEAVE;
    public static AnimationManager.AnimationAccessor<DashAttackAnimation> DASH;
    public static AnimationManager.AnimationAccessor<AirSlashAnimation> AIR;

    public static AnimationManager.AnimationAccessor<AttackAnimation> GOLDEN_GATE;
    public static AnimationManager.AnimationAccessor<AttackAnimation> CRIMSON_CRESCENT;
    public static AnimationManager.AnimationAccessor<AttackAnimation> STORM_FLURRY;
    public static AnimationManager.AnimationAccessor<AttackAnimation> VOID_ECLIPSE;

    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_SUN;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_CRIMSON;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_STORM;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_VOID;
    // ultimates powered by God Wand (only used when it is installed)
    public static AnimationManager.AnimationAccessor<AttackAnimation> GW_SWORD_RAIN;
    public static AnimationManager.AnimationAccessor<AttackAnimation> GW_SUPERNOVA;
    public static AnimationManager.AnimationAccessor<AttackAnimation> GW_FUGA;
    public static AnimationManager.AnimationAccessor<AttackAnimation> GW_FUGA_FIRE;
    public static AnimationManager.AnimationAccessor<AttackAnimation> GW_PURPLE;
    public static AnimationManager.AnimationAccessor<AttackAnimation> GW_ATOMIC;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_PURPLE;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_ATOMIC;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_FROST;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_INFERNO;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_SILENT;
    public static AnimationManager.AnimationAccessor<AttackAnimation> GW_SILENT;
    public static AnimationManager.AnimationAccessor<AttackAnimation> GW_TITAN;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_WIND;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_TIDE;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_TITAN;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_SHADOW;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_NATURE;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_DRAGON;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_CRYSTAL;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_VENOM;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_LUNAR, ULT_SAKURA, ULT_BELL, ULT_PHOENIX, ULT_CHRONO, ULT_SUMI, ULT_ITO, ULT_HOSHI, ULT_AKATSUKI, ULT_YUKI, ULT_TENMA;
    public static final java.util.Map<com.katanaslendarias.item.Theme, AnimationManager.AnimationAccessor<AttackAnimation>> INNATE =
        new java.util.EnumMap<>(com.katanaslendarias.item.Theme.class);
    public static AnimationManager.AnimationAccessor<AttackAnimation> GW_SINGULARITY;
    public static AnimationManager.AnimationAccessor<AttackAnimation> GW_EARTH;
    public static AnimationManager.AnimationAccessor<AttackAnimation> GW_DOMINION;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_GRAVITY;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_TERRA;
    public static AnimationManager.AnimationAccessor<AttackAnimation> ULT_DOMINION;

    private KLAnimations() {
    }

    public static void register(AnimationManager.AnimationRegistryEvent event) {
        event.newBuilder(KatanasLendarias.MODID, KLAnimations::build);
    }

    private static AnimationEvent.InTimeEvent<AnimationEvent.E0> at(float time, Consumer<LivingEntityPatch<?>> action) {
        return AnimationEvent.InTimeEvent.create(time, (AnimationEvent.E0) (patch, animation, params) -> action.accept(patch), AnimationEvent.Side.SERVER);
    }

    private static AnimationEvent.InTimeEvent<AnimationEvent.E0> sound(float time, Holder<SoundEvent> sound, float pitch) {
        return sound(time, sound, 1.0F, pitch);
    }

    /** no two movements of a body sound exactly the same */
    private static AnimationEvent.InTimeEvent<AnimationEvent.E0> sound(float time, Holder<SoundEvent> sound, float volume, float pitch) {
        return AnimationEvent.InTimeEvent.create(time, (AnimationEvent.E0) (patch, animation, params) -> {
            var e = patch.getOriginal();
            e.level().playSound(null, e.getX(), e.getY(), e.getZ(), sound.value(), e.getSoundSource(), volume, pitch * (0.95F + e.getRandom().nextFloat() * 0.1F));
        }, AnimationEvent.Side.SERVER);
    }

    private static void build(AnimationManager.AnimationBuilder builder) {
        Joint toolR = Armatures.BIPED.get().toolR;
        Joint root = Armatures.BIPED.get().rootJoint;

        // ------------------------------------------------------------ stance (Vanguard hold / guard / run)
        IDLE = builder.nextAccessor("biped/living/katana_idle", accessor -> new StaticAnimation(true, accessor, Armatures.BIPED));
        WALK = builder.nextAccessor("biped/living/katana_walk", accessor -> new MovementAnimation(true, accessor, Armatures.BIPED));
        RUN = builder.nextAccessor("biped/living/katana_run", accessor -> new MovementAnimation(true, accessor, Armatures.BIPED));
        GUARD = builder.nextAccessor("biped/living/katana_guard", accessor -> new StaticAnimation(0.2F, true, accessor, Armatures.BIPED));

        SHEATH_IDLE = builder.nextAccessor("biped/living/katana_sheath_idle", accessor -> new StaticAnimation(0.3F, true, accessor, Armatures.BIPED));
        SHEATH_WALK = builder.nextAccessor("biped/living/katana_sheath_walk", accessor -> new MovementAnimation(true, accessor, Armatures.BIPED));
        SHEATH_RUN = builder.nextAccessor("biped/living/katana_sheath_run", accessor -> new MovementAnimation(true, accessor, Armatures.BIPED));
        // lift, flick the blood off, drop into a low stance, slide the back of the blade along the hand and push it home
        SHEATHE = builder.nextAccessor("biped/living/katana_sheathe", accessor -> new StaticAnimation(0.15F, false, accessor, Armatures.BIPED).addEvents(
            sound(0.10F, KLSounds.CLOTH, 0.8F, 1.0F), sound(0.50F, KLSounds.SPIN, 1.0F), sound(0.72F, KLSounds.SWING, 0.9F), sound(1.12F, KLSounds.CLOTH, 0.7F, 0.9F), sound(1.18F, KLSounds.STEP, 0.35F, 1.1F), sound(1.62F, KLSounds.SLIDE, 0.8F), sound(2.02F, KLSounds.SLIDE, 1.0F), sound(2.54F, KLSounds.CLICK, 1.0F)));
        SHEATHE_QUICK = builder.nextAccessor("biped/living/katana_sheathe_quick", accessor -> new StaticAnimation(0.1F, false, accessor, Armatures.BIPED).addEvents(
            sound(0.04F, KLSounds.CLOTH, 0.7F, 1.1F), sound(0.12F, KLSounds.SPIN, 1.2F), sound(0.42F, KLSounds.SLIDE, 1.5F), sound(0.73F, KLSounds.CLICK, 1.05F)));
        IAI = builder.nextAccessor("biped/combat/katana_iai", accessor ->
            new ComboAttackAnimation(0.06F, 0.22F, 0.40F, 0.50F, null, toolR, accessor, Armatures.BIPED)
                .<AttackAnimation, Float>addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, BASIS_SPEED)
                .<ValueModifier, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(1.4F))
                .<ValueModifier, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.adder(2.0F))
                .addEvents(
                    sound(0.15F, KLSounds.DRAW, 1.0F),
                    sound(0.06F, KLSounds.CLOTH, 0.9F, 1.05F), sound(0.30F, KLSounds.STEP, 0.6F, 1.0F),
                    at(0.30F, p -> KLEffects.comboSlash(p, 4.0F, 2.6F))));

        // ------------------------------------------------------------ armour powers (upper layer: the player keeps moving)
        TSUBAME = power(builder, "tsubame");
        KIRI = power(builder, "kiri");
        KAME = power(builder, "kame");
        TENGU = power(builder, "tengu");
        ONI = power(builder, "oni");
        KITSUNE = power(builder, "kitsune");
        RYUJIN = power(builder, "ryujin");
        RYUJIN_BREATH = power(builder, "ryujin_breath");
        TSUKUYOMI = power(builder, "tsukuyomi");
        TSUKUYOMI_TIME = power(builder, "tsukuyomi_time");
        SHOGUN = power(builder, "shogun");
        SHOGUN_GUARD = power(builder, "shogun_guard");
        for (String n : new String[] {"tsubame_dash", "kiri_veil", "kame_spin", "tengu_feathers", "tengu_gale", "oni_roar", "oni_fist", "kitsune_flames", "kitsune_illusion", "ryujin_storm", "ryujin_scales", "tsukuyomi_blades", "tsukuyomi_rewind", "shogun_rush", "shogun_spears",
            "okami_pounce", "okami_howl", "raijin_step", "raijin_drums", "raijin_body", "amaterasu_rise", "amaterasu_mirror", "amaterasu_flames", "amaterasu_dawn"}) {
            ARMS.put(n, power(builder, n));
        }
        FLY_HOVER = builder.nextAccessor("biped/armor/fly_hover", accessor -> new StaticAnimation(0.3F, true, accessor, Armatures.BIPED));
        FLY_GLIDE = builder.nextAccessor("biped/armor/fly_glide", accessor -> new StaticAnimation(0.3F, true, accessor, Armatures.BIPED));

        // ------------------------------------------------------------ Vanguard combo chain: cut1 > cut2 > cut3 > dash cut > cleave
        CUT1 = builder.nextAccessor("biped/combat/katana_cut1", accessor ->
            new ComboAttackAnimation(0.08F, 0.18F, 0.30F, 0.33F, null, toolR, accessor, Armatures.BIPED)
                .<AttackAnimation, Float>addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, BASIS_SPEED)
                .addEvents(sound(0.05F, KLSounds.CLOTH, 0.8F, 1.0F), sound(0.20F, KLSounds.STEP, 0.4F, 1.1F)));

        CUT2 = builder.nextAccessor("biped/combat/katana_cut2", accessor ->
            new ComboAttackAnimation(0.06F, 0.16F, 0.28F, 0.30F, null, toolR, accessor, Armatures.BIPED)
                .<AttackAnimation, Float>addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, BASIS_SPEED)
                .addEvents(sound(0.04F, KLSounds.CLOTH, 0.8F, 1.15F), sound(0.18F, KLSounds.STEP, 0.35F, 1.2F)));

        CUT3 = builder.nextAccessor("biped/combat/katana_cut3", accessor ->
            new ComboAttackAnimation(0.06F, 0.24F, 0.37F, 0.45F, null, toolR, accessor, Armatures.BIPED)
                .<AttackAnimation, Float>addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, BASIS_SPEED)
                .<ValueModifier, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(1.15F))
                .addEvents(
                    at(0.20F, KLEffects::chargeGlow),
                    sound(0.06F, KLSounds.CLOTH, 0.9F, 0.9F), sound(0.30F, KLSounds.STEP, 0.6F, 0.95F),
                    at(0.30F, p -> KLEffects.comboSlash(p, 90.0F, 2.3F))));

        DASH_CUT = builder.nextAccessor("biped/combat/katana_dashcut", accessor ->
            new ComboAttackAnimation(0.06F, 0.17F, 0.34F, 0.55F, ColliderPreset.BATTOJUTSU_DASH, root, accessor, Armatures.BIPED)
                .<AttackAnimation, Float>addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, BASIS_SPEED)
                .<ValueModifier, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.adder(2.0F))
                .addEvents(
                    sound(0.06F, KLSounds.CLOTH, 1.0F, 1.1F), sound(0.10F, KLSounds.STEP, 0.8F, 1.1F),
                    sound(0.16F, KLSounds.DRAW, 1.25F),
                    at(0.26F, KLEffects::dashFlash)));

        CLEAVE = builder.nextAccessor("biped/combat/katana_cleave", accessor ->
            new ComboAttackAnimation(0.06F, 0.52F, 0.67F, 0.80F, null, toolR, accessor, Armatures.BIPED)
                .<AttackAnimation, Float>addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, BASIS_SPEED)
                .<ValueModifier, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(1.5F))
                .<ValueModifier, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.adder(2.0F))
                .addEvents(
                    at(0.18F, KLEffects::chargeGlow),
                    sound(0.10F, KLSounds.CLOTH, 1.0F, 0.85F), sound(0.50F, KLSounds.SWING, 1.0F, 0.7F), sound(0.56F, KLSounds.STEP, 1.2F, 0.8F),
                    sound(0.60F, KLSounds.ROCKS, 1.2F),
                    at(0.60F, KLEffects::cleaveImpact)));

        DASH = builder.nextAccessor("biped/combat/katana_dash", accessor ->
            new DashAttackAnimation(0.08F, 0.12F, 0.17F, 0.36F, 0.55F, ColliderPreset.BATTOJUTSU_DASH, root, accessor, Armatures.BIPED)
                .<AttackAnimation, MoveCoordFunctions.MoveCoordSetter>addProperty(AnimationProperty.ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
                .<AttackAnimation, MoveCoordFunctions.MoveCoordSetter>addProperty(AnimationProperty.ActionAnimationProperty.COORD_SET_TICK, null)
                .<ValueModifier, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.adder(3.0F))
                .addEvents(
                    sound(0.04F, KLSounds.CLOTH, 1.0F, 1.1F), sound(0.12F, KLSounds.STEP, 1.0F, 1.0F),
                    sound(0.14F, KLSounds.DRAW, 1.3F),
                    at(0.28F, KLEffects::dashFlash)));

        AIR = builder.nextAccessor("biped/combat/katana_air", accessor ->
            new AirSlashAnimation(0.06F, 0.13F, 0.27F, 0.35F, null, toolR, accessor, Armatures.BIPED)
                .addEvents(
                    sound(0.05F, KLSounds.CLOTH, 1.0F, 1.0F),
                    at(0.19F, p -> KLEffects.comboSlash(p, 60.0F, 2.2F))));

        // ------------------------------------------------------------ Portao Dourado
        List<AnimationEvent<?, ?>> gate = new ArrayList<>();
        gate.add(sound(0.05F, KLSounds.CLOTH, 1.0F, 0.9F));
        gate.add(sound(0.30F, KLSounds.SWING, 1.0F, 0.75F));
        gate.add(sound(1.46F, KLSounds.STEP, 1.2F, 0.85F));
        gate.add(at(0.10F, KLEffects::goldenAura));
        gate.add(at(0.42F, KLEffects::goldenGateOpen));
        for (float t = 0.62F; t <= 1.42F; t += 0.08F) {
            gate.add(at(t, p -> KLEffects.goldenRain(p, 3)));
        }
        gate.add(at(1.48F, KLEffects::goldenFinale));
        GOLDEN_GATE = builder.nextAccessor("biped/skill/golden_gate", accessor ->
            new AttackAnimation(0.10F, 1.45F, 1.47F, 1.62F, 2.20F, ColliderPreset.BATTOJUTSU, root, accessor, Armatures.BIPED)
                .<AttackAnimation, AnimationProperty.PlaybackSpeedModifier>addProperty(AnimationProperty.StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE)
                .<SoundEvent, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.SWING_SOUND, KLSounds.SWING.get())
                .addEvents(gate.toArray(new AnimationEvent<?, ?>[0])));

        // ------------------------------------------------------------ Lua Rubra
        CRIMSON_CRESCENT = builder.nextAccessor("biped/skill/crimson_crescent", accessor ->
            new AttackAnimation(0.10F, accessor, Armatures.BIPED,
                new AttackAnimation.Phase(0.0F, 0.33F, 0.35F, 0.49F, 0.49F, 0.49F, root, ColliderPreset.BATTOJUTSU_DASH),
                new AttackAnimation.Phase(0.49F, 0.50F, 0.51F, 0.63F, 0.63F, 0.63F, root, ColliderPreset.BATTOJUTSU_DASH),
                new AttackAnimation.Phase(0.63F, 0.65F, 0.66F, 0.78F, 1.50F, Float.MAX_VALUE, root, ColliderPreset.BATTOJUTSU))
                .<AttackAnimation, MoveCoordFunctions.MoveCoordSetter>addProperty(AnimationProperty.ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
                .<AttackAnimation, MoveCoordFunctions.MoveCoordSetter>addProperty(AnimationProperty.ActionAnimationProperty.COORD_SET_TICK, null)
                .<AttackAnimation, AnimationProperty.PlaybackSpeedModifier>addProperty(AnimationProperty.StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE)
                .<SoundEvent, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.SWING_SOUND, KLSounds.SWING.get())
                .addEvents(
                    sound(0.04F, KLSounds.CLOTH, 1.0F, 1.0F), sound(0.34F, KLSounds.STEP, 1.0F, 1.1F), sound(0.80F, KLSounds.STEP, 0.8F, 0.9F), sound(1.16F, KLSounds.SLIDE, 1.0F, 1.25F), sound(1.36F, KLSounds.CLICK, 1.2F, 1.0F),
                    at(0.05F, KLEffects::crimsonStance),
                    at(0.42F, p -> KLEffects.crimsonDash(p, 8.0F)),
                    at(0.58F, p -> KLEffects.crimsonDash(p, -28.0F)),
                    at(0.74F, p -> KLEffects.crimsonDash(p, 80.0F)),
                    at(1.36F, KLEffects::crimsonFinale)));

        // ------------------------------------------------------------ Mil Cortes da Tempestade
        List<AnimationEvent<?, ?>> storm = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            final float tilt = (i % 2 == 0 ? 25.0F : -25.0F) + (i % 4 < 2 ? 0 : 40.0F);
            storm.add(at(0.175F + 0.1F * i, p -> KLEffects.stormCut(p, tilt)));
        }
        storm.add(at(0.98F, KLEffects::stormSpin));
        storm.add(at(1.10F, KLEffects::stormSpin));
        storm.add(at(1.22F, KLEffects::stormSpin));
        storm.add(at(1.38F, KLEffects::stormFinale));
        STORM_FLURRY = builder.nextAccessor("biped/skill/storm_flurry", accessor ->
            new AttackAnimation(0.08F, accessor, Armatures.BIPED,
                new AttackAnimation.Phase(0.0F, 0.12F, 0.12F, 0.50F, 0.50F, 0.50F, toolR, null),
                new AttackAnimation.Phase(0.50F, 0.50F, 0.50F, 0.90F, 0.90F, 0.90F, toolR, null),
                new AttackAnimation.Phase(0.90F, 0.90F, 0.90F, 1.30F, 1.30F, 1.30F, toolR, null),
                new AttackAnimation.Phase(1.30F, 1.30F, 1.30F, 1.45F, 1.80F, Float.MAX_VALUE, toolR, null))
                .<AttackAnimation, AnimationProperty.PlaybackSpeedModifier>addProperty(AnimationProperty.StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE)
                .<SoundEvent, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.SWING_SOUND, KLSounds.SWING.get())
                .addEvents(storm.toArray(new AnimationEvent<?, ?>[0])));

        // ------------------------------------------------------------ Eclipse do Vazio
        VOID_ECLIPSE = builder.nextAccessor("biped/skill/void_eclipse", accessor ->
            new AttackAnimation(0.10F, 1.18F, 1.20F, 1.34F, 2.10F, ColliderPreset.BATTOJUTSU, root, accessor, Armatures.BIPED)
                .<AttackAnimation, AnimationProperty.PlaybackSpeedModifier>addProperty(AnimationProperty.StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE)
                .<SoundEvent, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.SWING_SOUND, KLSounds.SWING.get())
                .addEvents(
                    sound(0.05F, KLSounds.CLOTH, 1.0F, 0.9F), sound(0.20F, KLSounds.STEP, 1.0F, 1.0F), sound(0.45F, KLSounds.SPIN, 1.0F, 0.9F), sound(0.80F, KLSounds.SPIN, 1.0F, 1.0F), sound(1.28F, KLSounds.STEP, 1.5F, 0.75F),
                    at(0.20F, KLEffects::voidRise),
                    at(0.45F, KLEffects::voidSpin),
                    at(0.60F, KLEffects::voidSpin),
                    at(0.75F, KLEffects::voidSpin),
                    at(0.90F, KLEffects::voidSpin),
                    at(1.26F, KLEffects::voidImpact),
                    at(1.45F, KLEffects::voidPull),
                    at(1.62F, KLEffects::voidPull),
                    at(1.79F, KLEffects::voidPull),
                    at(2.06F, KLEffects::voidCollapse)));
        // ------------------------------------------------------------ ULTIMATES
        // the scene itself runs on its own clock, see KLSun
        ULT_SUN = ult(builder, "biped/skill/ult_sun", root, 14.9F, 15.0F, 15.2F, 15.6F, true, new ArrayList<>());

        List<AnimationEvent<?, ?>> uc = new ArrayList<>();
        uc.add(at(0.05F, KLUltimates::crimsonMoon));
        for (int i = 0; i < 14; i++) {
            uc.add(at(2.1F + 0.25F * i, KLUltimates::crimsonPhantom));
        }
        uc.add(at(5.8F, KLUltimates::crimsonReturn));
        uc.add(at(8.0F, KLUltimates::crimsonFinale));
        ULT_CRIMSON = ult(builder, "biped/skill/ult_crimson", root, 2.0F, 5.5F, 8.8F, 9.1F, false, uc);

        List<AnimationEvent<?, ?>> us = new ArrayList<>();
        us.add(at(0.05F, KLUltimates::stormCharge));
        for (float t = 0.2F; t < 1.3F; t += 0.25F) {
            us.add(at(t, KLUltimates::stormCoil));
        }
        us.add(at(1.45F, KLUltimates::stormPlant));
        for (float t = 1.7F; t <= 4.41F; t += 0.3F) {
            us.add(at(t, KLUltimates::stormWeb));
        }
        for (float t = 1.8F; t <= 4.5F; t += 0.18F) {
            us.add(at(t, KLUltimates::stormSkyBolt));
        }
        us.add(at(4.7F, KLUltimates::stormGather));
        us.add(at(5.2F, KLUltimates::stormSpear));
        us.add(at(5.8F, KLUltimates::stormAfter));
        ULT_STORM = ult(builder, "biped/skill/ult_storm", root, 5.1F, 5.3F, 7.8F, 8.0F, false, us);

        List<AnimationEvent<?, ?>> uv = new ArrayList<>();
        uv.add(at(0.35F, KLUltimates::voidLeap));
        uv.add(at(1.20F, KLUltimates::voidStar));
        for (float t = 1.4F; t <= 7.21F; t += 0.25F) {
            uv.add(at(t, KLUltimates::voidPull));
        }
        uv.add(at(7.45F, KLUltimates::voidSupernova));
        ULT_VOID = ult(builder, "biped/skill/ult_void", root, 7.2F, 7.6F, 8.8F, 9.1F, true, uv);

        GW_SWORD_RAIN = ult(builder, "biped/skill/gw_sword_rain", root, 11.7F, 12.0F, 26.5F, 26.9F, false,
            List.of(at(0.05F, p -> KLUltimates.godWandCast(p, "sword_rain"))));
        GW_SUPERNOVA = ult(builder, "biped/skill/gw_supernova", root, 17.1F, 17.4F, 20.6F, 21.0F, false,
            List.of(at(0.05F, p -> KLUltimates.godWandCast(p, "supernova"))));
        // Fuga: the draw is held while the player aims; the release plays when God Wand launches the arrow
        GW_FUGA = ult(builder, "biped/skill/gw_fuga", root, 19.9F, 20.1F, 20.3F, 20.5F, false, List.of());
        GW_FUGA_FIRE = ult(builder, "biped/skill/gw_fuga_fire", root, 0.15F, 0.25F, 2.6F, 3.0F, false, List.of());
        GW_PURPLE = ult(builder, "biped/skill/gw_purple", root, 14.9F, 15.2F, 20.2F, 20.6F, false,
            List.of(at(0.05F, p -> KLUltimates.godWandCast(p, "purple"))));
        GW_ATOMIC = ult(builder, "biped/skill/gw_atomic", root, 18.9F, 19.2F, 23.6F, 24.0F, false,
            List.of(at(0.05F, p -> KLUltimates.godWandCast(p, "atomic"))));

        List<AnimationEvent<?, ?>> up = new ArrayList<>();
        up.add(at(0.5F, KLUltimates::purpleBlue));
        for (float t = 1.0F; t < 14.0F; t += 0.5F) {
            up.add(at(t, KLUltimates::purplePull));
        }
        up.add(at(7.5F, KLUltimates::purpleRed));
        up.add(at(14.0F, KLUltimates::purpleMerge));
        up.add(at(15.0F, KLUltimates::purpleFire));
        ULT_PURPLE = ult(builder, "biped/skill/ult_purple", root, 14.9F, 15.2F, 20.2F, 20.6F, false, up);

        List<AnimationEvent<?, ?>> ua2 = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            final int stage = i;
            ua2.add(at(0.4F + i * 1.9F, p -> KLUltimates.atomicCharge(p, stage)));
        }
        ua2.add(at(19.1F, KLUltimates::atomicDetonate));
        ULT_ATOMIC = ult(builder, "biped/skill/ult_atomic", root, 18.9F, 19.2F, 23.6F, 24.0F, false, ua2);

        GW_SILENT = ult(builder, "biped/skill/gw_silent", root, 23.9F, 24.2F, 25.6F, 26.0F, false,
            List.of(at(0.05F, p -> KLUltimates.godWandCast(p, "silent_gate"))));
        List<AnimationEvent<?, ?>> uf = new ArrayList<>();
        uf.add(at(0.3F, KLUltimates::frostStart));
        for (int i = 0; i < 10; i++) {
            final int k = i;
            uf.add(at(1.0F + i * 0.62F, p -> KLUltimates.frostSpike(p, k)));
        }
        uf.add(at(7.6F, KLUltimates::frostEnd));
        ULT_FROST = ult(builder, "biped/skill/ult_frost", root, 7.4F, 7.6F, 9.6F, 10.0F, false, uf);
        List<AnimationEvent<?, ?>> ui = new ArrayList<>();
        ui.add(at(0.3F, KLUltimates::infernoStart));
        for (int i = 0; i < 11; i++) {
            final int k = i;
            ui.add(at(1.2F + i * 0.5F, p -> KLUltimates.meteor(p, k)));
        }
        ui.add(at(6.9F, KLUltimates::infernoEnd));
        ULT_INFERNO = ult(builder, "biped/skill/ult_inferno", root, 7.4F, 7.6F, 9.6F, 10.0F, false, ui);
        List<AnimationEvent<?, ?>> usg = new ArrayList<>();
        usg.add(at(0.3F, KLUltimates::silentOpen));
        for (int i = 0; i < 20; i++) {
            final int k = i;
            usg.add(at(1.6F + i * 0.28F, p -> KLUltimates.silentVolley(p, k)));
        }
        usg.add(at(7.6F, KLUltimates::silentEnd));
        ULT_SILENT = ult(builder, "biped/skill/ult_silent", root, 7.4F, 7.6F, 9.6F, 10.0F, false, usg);

        GW_SINGULARITY = ult(builder, "biped/skill/gw_singularity", root, 5.4F, 5.6F, 7.6F, 8.0F, false,
            List.of(at(5.6F, p -> KLUltimates.godWandCast(p, "singularity"))));
        GW_EARTH = ult(builder, "biped/skill/gw_earth", root, 5.4F, 5.6F, 7.6F, 8.0F, false,
            List.of(at(5.6F, p -> KLUltimates.godWandCast(p, "earth_drill"))));
        GW_DOMINION = ult(builder, "biped/skill/gw_dominion", root, 5.4F, 5.6F, 7.6F, 8.0F, false,
            List.of(at(5.6F, p -> KLUltimates.godWandCast(p, "block_dominion"))));
        ULT_GRAVITY = ult(builder, "biped/skill/ult_gravity", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.GRAVITY, 10, 0.5F, 6.4F));
        ULT_TERRA = ult(builder, "biped/skill/ult_terra", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.TERRA, 10, 0.5F, 6.4F));
        ULT_DOMINION = ult(builder, "biped/skill/ult_dominion", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.DOMINION, 14, 0.38F, 6.4F));
        GW_TITAN = ult(builder, "biped/skill/gw_titan", root, 5.4F, 5.6F, 7.6F, 8.0F, false,
            List.of(at(5.6F, p -> KLUltimates.godWandCast(p, "stone_cannon"))));
        ULT_WIND = ult(builder, "biped/skill/ult_wind", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.WIND, 12, 0.45F, 6.4F));
        ULT_TIDE = ult(builder, "biped/skill/ult_tide", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.TIDE, 9, 0.6F, 6.4F));
        ULT_TITAN = ult(builder, "biped/skill/ult_titan", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.TITAN, 10, 0.5F, 6.4F));
        ULT_SHADOW = ult(builder, "biped/skill/ult_shadow", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.SHADOW, 14, 0.38F, 6.4F));
        ULT_NATURE = ult(builder, "biped/skill/ult_nature", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.NATURE, 10, 0.5F, 6.4F));
        ULT_DRAGON = ult(builder, "biped/skill/ult_dragon", root, 7.0F, 7.2F, 9.6F, 10.0F, true, sig(com.katanaslendarias.item.Theme.DRAGON, 16, 0.38F, 7.2F));
        ULT_CRYSTAL = ult(builder, "biped/skill/ult_crystal", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.CRYSTAL, 12, 0.45F, 6.4F));
        ULT_VENOM = ult(builder, "biped/skill/ult_venom", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.VENOM, 14, 0.38F, 6.4F));
        ULT_LUNAR = ult(builder, "biped/skill/ult_lunar", root, 5.2F, 5.4F, 7.3F, 7.6F, false, sig(com.katanaslendarias.item.Theme.LUNAR, 10, 0.45F, 5.4F));

        ULT_SAKURA = ult(builder, "biped/skill/ult_sakura", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.SAKURA, 13, 0.42F, 6.4F));
        ULT_BELL = ult(builder, "biped/skill/ult_bell", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.BELL, 9, 0.6F, 6.4F));
        ULT_PHOENIX = ult(builder, "biped/skill/ult_phoenix", root, 7.1F, 7.3F, 9.6F, 10.0F, false, sig(com.katanaslendarias.item.Theme.PHOENIX, 12, 0.46F, 7.3F));
        ULT_CHRONO = ult(builder, "biped/skill/ult_chrono", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.CHRONO, 12, 0.45F, 6.4F));
        ULT_SUMI = ult(builder, "biped/skill/ult_sumi", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.SUMI, 12, 0.45F, 6.4F));
        ULT_ITO = ult(builder, "biped/skill/ult_ito", root, 6.2F, 6.4F, 8.6F, 9.0F, false, sig(com.katanaslendarias.item.Theme.ITO, 10, 0.52F, 6.4F));
        ULT_HOSHI = ult(builder, "biped/skill/ult_hoshi", root, 6.8F, 7.0F, 9.6F, 10.0F, false, sig(com.katanaslendarias.item.Theme.HOSHI, 14, 0.42F, 7.0F));
        ULT_AKATSUKI = ult(builder, "biped/skill/ult_akatsuki", root, 6.4F, 6.6F, 9.0F, 9.4F, false, sig(com.katanaslendarias.item.Theme.AKATSUKI, 12, 0.46F, 6.6F));
        ULT_YUKI = ult(builder, "biped/skill/ult_yuki", root, 6.4F, 6.6F, 9.2F, 9.6F, false, sig(com.katanaslendarias.item.Theme.YUKI, 14, 0.4F, 6.6F));
        ULT_TENMA = ult(builder, "biped/skill/ult_tenma", root, 7.2F, 7.4F, 10.4F, 10.8F, false, sig(com.katanaslendarias.item.Theme.TENMA, 16, 0.4F, 7.4F));

        // one innate per newer katana: (theme, clip copy, antic, pre-delay, contact, recovery, joint, collider)
        Object[][] innate = {
            {com.katanaslendarias.item.Theme.PURPLE, 1.18F, 1.20F, 1.34F, 2.10F, root, ColliderPreset.BATTOJUTSU},
            {com.katanaslendarias.item.Theme.ATOMIC, 1.45F, 1.47F, 1.62F, 2.20F, root, ColliderPreset.BATTOJUTSU},
            {com.katanaslendarias.item.Theme.FROST, 0.50F, 0.52F, 0.67F, 0.80F, toolR, null},
            {com.katanaslendarias.item.Theme.INFERNO, 0.15F, 0.17F, 0.34F, 0.55F, root, ColliderPreset.BATTOJUTSU_DASH},
            {com.katanaslendarias.item.Theme.SILENT, 1.45F, 1.47F, 1.62F, 2.20F, root, ColliderPreset.BATTOJUTSU},
            {com.katanaslendarias.item.Theme.GRAVITY, 1.18F, 1.20F, 1.34F, 2.10F, root, ColliderPreset.BATTOJUTSU},
            {com.katanaslendarias.item.Theme.TERRA, 0.50F, 0.52F, 0.67F, 0.80F, toolR, null},
            {com.katanaslendarias.item.Theme.DOMINION, 0.22F, 0.24F, 0.37F, 0.45F, toolR, null},
            {com.katanaslendarias.item.Theme.WIND, 0.15F, 0.17F, 0.34F, 0.55F, root, ColliderPreset.BATTOJUTSU_DASH},
            {com.katanaslendarias.item.Theme.TIDE, 0.50F, 0.52F, 0.67F, 0.80F, toolR, null},
            {com.katanaslendarias.item.Theme.TITAN, 1.45F, 1.47F, 1.62F, 2.20F, root, ColliderPreset.BATTOJUTSU},
            {com.katanaslendarias.item.Theme.SHADOW, 0.15F, 0.17F, 0.34F, 0.55F, root, ColliderPreset.BATTOJUTSU_DASH},
            {com.katanaslendarias.item.Theme.NATURE, 0.14F, 0.16F, 0.28F, 0.30F, toolR, null},
            {com.katanaslendarias.item.Theme.DRAGON, 0.16F, 0.18F, 0.30F, 0.33F, toolR, null},
            {com.katanaslendarias.item.Theme.CRYSTAL, 0.50F, 0.52F, 0.67F, 0.80F, toolR, null},
            {com.katanaslendarias.item.Theme.VENOM, 0.15F, 0.17F, 0.34F, 0.55F, root, ColliderPreset.BATTOJUTSU_DASH},
            {com.katanaslendarias.item.Theme.SAKURA, 0.28F, 0.30F, 0.46F, 1.05F, root, ColliderPreset.BATTOJUTSU},
            {com.katanaslendarias.item.Theme.BELL, 0.70F, 0.72F, 0.86F, 1.30F, root, ColliderPreset.BATTOJUTSU},
            {com.katanaslendarias.item.Theme.PHOENIX, 0.48F, 0.50F, 0.62F, 1.10F, root, ColliderPreset.BATTOJUTSU_DASH},
            {com.katanaslendarias.item.Theme.CHRONO, 0.46F, 0.48F, 0.62F, 1.15F, root, ColliderPreset.BATTOJUTSU},
            {com.katanaslendarias.item.Theme.SUMI, 0.40F, 0.42F, 0.58F, 1.10F, root, ColliderPreset.BATTOJUTSU},
            {com.katanaslendarias.item.Theme.ITO, 0.48F, 0.50F, 0.64F, 1.30F, root, ColliderPreset.BATTOJUTSU_DASH},
            {com.katanaslendarias.item.Theme.HOSHI, 0.30F, 0.32F, 0.50F, 1.20F, root, ColliderPreset.BATTOJUTSU},
            {com.katanaslendarias.item.Theme.HAGANE, 0.20F, 0.22F, 0.36F, 0.70F, root, ColliderPreset.BATTOJUTSU_DASH},
            {com.katanaslendarias.item.Theme.AKATSUKI, 0.36F, 0.38F, 0.52F, 1.10F, root, ColliderPreset.BATTOJUTSU},
            {com.katanaslendarias.item.Theme.YUKI, 0.34F, 0.36F, 0.52F, 1.10F, root, ColliderPreset.BATTOJUTSU},
            {com.katanaslendarias.item.Theme.TENMA, 0.40F, 0.42F, 0.58F, 1.30F, root, ColliderPreset.BATTOJUTSU},
            {com.katanaslendarias.item.Theme.LUNAR, 1.18F, 1.20F, 1.34F, 2.10F, root, ColliderPreset.BATTOJUTSU},
        };
        for (Object[] d : innate) {
            com.katanaslendarias.item.Theme t = (com.katanaslendarias.item.Theme) d[0];
            float antic = (Float) d[1];
            float pre = (Float) d[2];
            float contact = (Float) d[3];
            float recovery = (Float) d[4];
            Joint joint = (Joint) d[5];
            yesman.epicfight.api.collider.Collider collider = (yesman.epicfight.api.collider.Collider) d[6];
            INNATE.put(t, builder.nextAccessor("biped/skill/innate_" + t.name().toLowerCase(java.util.Locale.ROOT), accessor ->
                new AttackAnimation(0.10F, antic, pre, contact, recovery, collider, joint, accessor, Armatures.BIPED)
                    .<AttackAnimation, AnimationProperty.PlaybackSpeedModifier>addProperty(AnimationProperty.StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE)
                    .<SoundEvent, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.SWING_SOUND, KLSounds.SWING.get())
                    .addEvents(sound(0.03F, KLSounds.CLOTH, 1.0F, 0.95F), sound(contact, KLSounds.STEP, 1.2F, 0.85F), at(Math.max(0.05F, antic * 0.4F), p -> KLInnate.charge(p, t)), at(contact, p -> KLInnate.strike(p, t)))));
        }
    }

    private static AnimationManager.AnimationAccessor<StaticAnimation> power(AnimationManager.AnimationBuilder builder, String name) {
        return builder.nextAccessor("biped/armor/" + name, accessor -> new StaticAnimation(0.08F, false, accessor, Armatures.BIPED)
            .addEvents(sound(0.02F, KLSounds.CLOTH, 1.0F, 0.95F), sound(0.30F, KLSounds.STEP, 0.6F, 1.0F)));
    }

    private static AnimationManager.AnimationAccessor<AttackAnimation> ult(AnimationManager.AnimationBuilder builder, String path, Joint root,
                                                                         float antic, float contact, float recovery, float length, boolean flies,
                                                                         List<AnimationEvent<?, ?>> events) {
        return builder.nextAccessor(path, accessor -> {
            AttackAnimation anim = new AttackAnimation(0.10F, antic, antic + 0.02F, contact, recovery, ColliderPreset.BATTOJUTSU, root, accessor, Armatures.BIPED)
                .<AttackAnimation, AnimationProperty.PlaybackSpeedModifier>addProperty(AnimationProperty.StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE)
                .<AttackAnimation, MoveCoordFunctions.MoveCoordSetter>addProperty(AnimationProperty.ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
                .<AttackAnimation, MoveCoordFunctions.MoveCoordSetter>addProperty(AnimationProperty.ActionAnimationProperty.COORD_SET_TICK, null)
                .<ValueModifier, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(3.0F))
                .<ValueModifier, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.adder(10.0F))
                .<SoundEvent, AttackAnimation>addProperty(AnimationProperty.AttackPhaseProperty.SWING_SOUND, KLSounds.SWING.get());
            if (flies) {
                anim.<AttackAnimation, Boolean>addProperty(AnimationProperty.ActionAnimationProperty.MOVE_VERTICAL, true);
                anim.<AttackAnimation, yesman.epicfight.api.utils.TimePairList>addProperty(AnimationProperty.ActionAnimationProperty.NO_GRAVITY_TIME,
                    yesman.epicfight.api.utils.TimePairList.create(0.0F, length));
            }
            // the body under the magic: robes, the blade cutting the air as it is raised, the foot planted before the blow
            List<AnimationEvent<?, ?>> all = new ArrayList<>(events);
            all.add(sound(0.05F, KLSounds.CLOTH, 1.2F, 0.85F));
            all.add(sound(0.45F, KLSounds.SWING, 0.9F, 0.8F));
            if (antic > 1.5F) {
                all.add(sound(antic - 0.55F, KLSounds.CLOTH, 1.2F, 0.95F));
                all.add(sound(antic - 0.10F, KLSounds.STEP, 1.6F, 0.75F));
                all.add(sound(contact + 0.5F, KLSounds.CLOTH, 0.8F, 0.8F));
            }
            return anim.addEvents(all.toArray(new AnimationEvent<?, ?>[0]));
        });
    }

    /** events of a signature ultimate: start, `beats` beats from 0.8 s every `step`, finale at `finale` */
    private static List<AnimationEvent<?, ?>> sig(com.katanaslendarias.item.Theme t, int beats, float step, float finale) {
        List<AnimationEvent<?, ?>> l = new ArrayList<>();
        l.add(at(0.3F, p -> KLNewUlts.start(p, t)));
        for (int i = 0; i < beats; i++) {
            final int k = i;
            l.add(at(0.8F + i * step, p -> KLNewUlts.beat(p, t, k)));
        }
        l.add(at(finale, p -> KLNewUlts.finale(p, t)));
        return l;
    }
}
