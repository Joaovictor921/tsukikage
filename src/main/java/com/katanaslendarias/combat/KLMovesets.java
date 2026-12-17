package com.katanaslendarias.combat;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.item.Theme;
import java.util.function.Supplier;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.deferred.MovesetRegister;
import yesman.epicfight.registry.deferred.holders.DeferredMoveset;
import yesman.epicfight.skill.Skill;

/**
 * One moveset per katana: the same custom combo chain
 * (Vanguard: cut1, cut2, cut3, dash cut, cleave; dash attack and air cut) with a different innate skill.
 */
public final class KLMovesets {
    public static final MovesetRegister MOVESETS = MovesetRegister.create(KatanasLendarias.MODID);

    /** the same katanas while they rest in the scabbard */
    public static final java.util.Map<Theme, DeferredMoveset> SHEATHED = new java.util.EnumMap<>(Theme.class);
    /** crouch + click: the quick string of each katana, keyed by its main moveset */
    public static final java.util.Map<DeferredMoveset, DeferredMoveset> LOW = new java.util.IdentityHashMap<>();
    /** back + click: the heavy string */
    public static final java.util.Map<DeferredMoveset, DeferredMoveset> HEAVY = new java.util.IdentityHashMap<>();

    public static final DeferredMoveset AURUM = set("aurum_katana", () -> KLSkills.GOLDEN_GATE.get(), 0, 1, 2, 3, 4);
    public static final DeferredMoveset CRIMSON = set("crimson_katana", () -> KLSkills.CRIMSON_CRESCENT.get(), 3, 0, 3, 1, 4);
    public static final DeferredMoveset STORM = set("storm_katana", () -> KLSkills.STORM_FLURRY.get(), 0, 1, 0, 1, 2);
    public static final DeferredMoveset VOID = set("void_katana", () -> KLSkills.VOID_ECLIPSE.get(), 4, 2, 4);
    public static final DeferredMoveset PURPLE = set("purple_katana", unique(Theme.PURPLE), 1, 0, 4, 2);
    public static final DeferredMoveset ATOMIC = set("atomic_katana", unique(Theme.ATOMIC), 4, 4, 2);
    public static final DeferredMoveset FROST = set("frost_katana", unique(Theme.FROST), 0, 2, 1, 4);
    public static final DeferredMoveset INFERNO = set("inferno_katana", unique(Theme.INFERNO), 3, 1, 3, 2);
    public static final DeferredMoveset SILENT = set("silent_katana", unique(Theme.SILENT), 0, 1, 2, 0, 1, 2);
    public static final DeferredMoveset GRAVITY = set("gravity_katana", unique(Theme.GRAVITY), 2, 4, 3);
    public static final DeferredMoveset TERRA = set("terra_katana", unique(Theme.TERRA), 4, 3, 4);
    public static final DeferredMoveset DOMINION = set("dominion_katana", unique(Theme.DOMINION), 1, 2, 1, 4);
    public static final DeferredMoveset WIND = set("wind_katana", unique(Theme.WIND), 3, 3, 0, 1);
    public static final DeferredMoveset TIDE = set("tide_katana", unique(Theme.TIDE), 0, 4, 1, 2);
    public static final DeferredMoveset TITAN = set("titan_katana", unique(Theme.TITAN), 4, 2, 4, 2);
    public static final DeferredMoveset SHADOW = set("shadow_katana", unique(Theme.SHADOW), 3, 1, 0, 3);
    public static final DeferredMoveset NATURE = set("nature_katana", unique(Theme.NATURE), 2, 0, 2, 1);
    public static final DeferredMoveset DRAGON = set("dragon_katana", unique(Theme.DRAGON), 4, 3, 2, 4, 1);
    public static final DeferredMoveset CRYSTAL = set("crystal_katana", unique(Theme.CRYSTAL), 1, 1, 2, 4);
    public static final DeferredMoveset VENOM = set("venom_katana", unique(Theme.VENOM), 3, 0, 1, 3, 2);
    public static final DeferredMoveset LUNAR = set("lunar_katana", unique(Theme.LUNAR), 2, 1, 4, 0);

    public static final DeferredMoveset SAKURA = set("sakura_katana", unique(Theme.SAKURA), 0, 1, 3, 1, 2);
    public static final DeferredMoveset BELL = set("bell_katana", unique(Theme.BELL), 4, 2, 4);
    public static final DeferredMoveset PHOENIX = set("phoenix_katana", unique(Theme.PHOENIX), 3, 1, 2, 4, 3);
    public static final DeferredMoveset CHRONO = set("chrono_katana", unique(Theme.CHRONO), 1, 0, 2, 4, 1);
    public static final DeferredMoveset SUMI = set("sumi_katana", unique(Theme.SUMI), 2, 0, 1, 4);
    public static final DeferredMoveset ITO = set("ito_katana", unique(Theme.ITO), 0, 3, 1, 3);
    public static final DeferredMoveset HOSHI = set("hoshi_katana", unique(Theme.HOSHI), 1, 2, 0, 3, 4);
    public static final DeferredMoveset HAGANE = set("hagane_katana", unique(Theme.HAGANE), 0, 1, 2);
    public static final DeferredMoveset AKATSUKI = set("akatsuki_katana", unique(Theme.AKATSUKI), 3, 0, 1, 4, 2);
    public static final DeferredMoveset YUKI = set("yuki_katana", unique(Theme.YUKI), 1, 0, 2, 1, 3);
    public static final DeferredMoveset TENMA = set("tenma_katana", unique(Theme.TENMA), 4, 1, 3, 0, 4, 2);

    private static Supplier<? extends Skill> unique(Theme t) {
        return () -> KLSkills.UNIQUE.get(t).get();
    }

    /** every katana has its own combo order (0 cut1, 1 cut2, 2 cut3, 3 dash cut, 4 cleave) and its own innate skill */
    private static DeferredMoveset set(String name, Supplier<? extends Skill> innate, int... combo) {
        SHEATHED.put(Theme.valueOf(name.replace("_katana", "").toUpperCase(java.util.Locale.ROOT)), MOVESETS.registerMoveset(name + "_sheathed", () -> sheathed(innate)));
        DeferredMoveset main = MOVESETS.registerMoveset(name, () -> base(name, innate, combo));
        LOW.put(main, MOVESETS.registerMoveset(name + "_low", () -> stance(name, innate, quick(name, combo))));
        HEAVY.put(main, MOVESETS.registerMoveset(name + "_heavy", () -> stance(name, innate, heavy(name))));
        return main;
    }

    /** fighting styles: each katana mixes its own cuts with a family of Epic Fight strikes, like a fighting-game string */
    private enum Style {
        /** fast draws and returns */
        IAIDO,
        /** quick one-handed slashes and stabs */
        TEMPEST,
        /** heavy two-handed blows */
        MOUNTAIN,
        /** flowing long-sword turns */
        DANCE,
        /** wide sweeps and spinning cuts */
        FURY
    }

    private static Style style(String name) {
        return switch (name) {
            case "storm_katana", "silent_katana", "shadow_katana", "venom_katana", "wind_katana", "ito_katana", "hagane_katana" -> Style.TEMPEST;
            case "terra_katana", "titan_katana", "atomic_katana", "bell_katana", "gravity_katana", "tenma_katana" -> Style.MOUNTAIN;
            case "sakura_katana", "tide_katana", "nature_katana", "lunar_katana", "sumi_katana", "yuki_katana", "frost_katana" -> Style.DANCE;
            case "crimson_katana", "inferno_katana", "dragon_katana", "phoenix_katana", "akatsuki_katana", "void_katana" -> Style.FURY;
            default -> Style.IAIDO;
        };
    }

    @SuppressWarnings("unchecked")
    private static AnimationManager.AnimationAccessor<? extends AttackAnimation>[] strikes(Style s) {
        return switch (s) {
            case IAIDO -> new AnimationManager.AnimationAccessor[] {Animations.UCHIGATANA_AUTO1, Animations.UCHIGATANA_AUTO2, Animations.TACHI_AUTO1, Animations.UCHIGATANA_AUTO3, Animations.TACHI_AUTO3};
            case TEMPEST -> new AnimationManager.AnimationAccessor[] {Animations.SWORD_AUTO1, Animations.DAGGER_AUTO1, Animations.SWORD_AUTO2, Animations.DAGGER_AUTO3, Animations.SWORD_AUTO3};
            case MOUNTAIN -> new AnimationManager.AnimationAccessor[] {Animations.LONGSWORD_AUTO1, Animations.GREATSWORD_AUTO1, Animations.LONGSWORD_AUTO2, Animations.LONGSWORD_AUTO3, Animations.GREATSWORD_AUTO2};
            case DANCE -> new AnimationManager.AnimationAccessor[] {Animations.TACHI_AUTO1, Animations.LONGSWORD_LIECHTENAUER_AUTO1, Animations.TACHI_AUTO2, Animations.LONGSWORD_LIECHTENAUER_AUTO2, Animations.LONGSWORD_LIECHTENAUER_AUTO3};
            case FURY -> new AnimationManager.AnimationAccessor[] {Animations.AXE_AUTO1, Animations.TACHI_AUTO2, Animations.AXE_AUTO2, Animations.SPEAR_TWOHAND_AUTO1, Animations.TACHI_AUTO3};
        };
    }

    private static AnimationManager.AnimationAccessor<? extends AttackAnimation> dash(Style s) {
        return switch (s) {
            case IAIDO -> Animations.UCHIGATANA_DASH;
            case TEMPEST -> Animations.SWORD_DASH;
            case MOUNTAIN -> Animations.GREATSWORD_DASH;
            case DANCE -> Animations.TACHI_DASH;
            case FURY -> KLAnimations.DASH;
        };
    }

    /** the air cut of a katana's style, for the follow-up after a launcher */
    static AnimationManager.AnimationAccessor<? extends AttackAnimation> airOf(Theme t) {
        return air(style(t.name().toLowerCase(java.util.Locale.ROOT) + "_katana"));
    }

    private static AnimationManager.AnimationAccessor<? extends AttackAnimation> air(Style s) {
        return switch (s) {
            case IAIDO -> Animations.UCHIGATANA_AIR_SLASH;
            case TEMPEST -> Animations.SWORD_AIR_SLASH;
            case MOUNTAIN -> Animations.GREATSWORD_AIR_SLASH;
            case DANCE -> Animations.LONGSWORD_AIR_SLASH;
            case FURY -> KLAnimations.AIR;
        };
    }

    /**
     * The full string: the katana's own opening (3 cuts), three strikes of its style, the rest of its own cuts,
     * the last two strikes of its style and the cleave as finisher. Pause and the string starts again.
     */
    @SuppressWarnings("unchecked")
    static java.util.List<AnimationManager.AnimationAccessor<? extends AttackAnimation>> chain(String name, int[] combo) {
        AnimationManager.AnimationAccessor<? extends AttackAnimation>[] pool = new AnimationManager.AnimationAccessor[] {
            KLAnimations.CUT1, KLAnimations.CUT2, KLAnimations.CUT3, KLAnimations.DASH_CUT, KLAnimations.CLEAVE};
        AnimationManager.AnimationAccessor<? extends AttackAnimation>[] own = strikes(style(name));
        java.util.List<AnimationManager.AnimationAccessor<? extends AttackAnimation>> chain = new java.util.ArrayList<>();
        java.util.function.Consumer<AnimationManager.AnimationAccessor<? extends AttackAnimation>> add = a -> {
            if (chain.isEmpty() || chain.get(chain.size() - 1) != a) {
                chain.add(a);
            }
        };
        int n = Math.min(3, combo.length);
        for (int i = 0; i < n; i++) {
            if (combo[i] != 4) {
                add.accept(pool[combo[i]]);
            }
        }
        if (chain.isEmpty()) {
            add.accept(pool[0]);
        }
        for (int i = 0; i < 3; i++) {
            add.accept(own[i]);
        }
        for (int i = n; i < combo.length; i++) {
            if (combo[i] != 4) {
                add.accept(pool[combo[i]]);
            }
        }
        add.accept(pool[(combo[0] + 1) % 4]);
        add.accept(own[3]);
        add.accept(own[4]);
        add.accept(KLAnimations.CLEAVE);
        return chain;
    }

    /** crouch + click: seven quick strikes, the katana's light cuts between stabs and short slashes of the next style */
    @SuppressWarnings("unchecked")
    static java.util.List<AnimationManager.AnimationAccessor<? extends AttackAnimation>> quick(String name, int[] combo) {
        Style s = style(name);
        AnimationManager.AnimationAccessor<? extends AttackAnimation>[] fast = s == Style.TEMPEST
            ? new AnimationManager.AnimationAccessor[] {Animations.UCHIGATANA_AUTO1, Animations.TACHI_AUTO1, Animations.UCHIGATANA_AUTO2}
            : new AnimationManager.AnimationAccessor[] {Animations.DAGGER_AUTO1, Animations.DAGGER_AUTO2, Animations.DAGGER_AUTO3};
        AnimationManager.AnimationAccessor<? extends AttackAnimation> light = combo[0] == 1 ? KLAnimations.CUT2 : KLAnimations.CUT1;
        AnimationManager.AnimationAccessor<? extends AttackAnimation> other = light == KLAnimations.CUT1 ? KLAnimations.CUT2 : KLAnimations.CUT1;
        java.util.List<AnimationManager.AnimationAccessor<? extends AttackAnimation>> l = new java.util.ArrayList<>();
        l.add(fast[0]);
        l.add(light);
        l.add(fast[1]);
        l.add(other);
        l.add(fast[2]);
        l.add(s == Style.TEMPEST ? Animations.SWORD_AUTO1 : Animations.SWORD_AUTO2);
        l.add(KLAnimations.DASH_CUT);
        return l;
    }

    /** back + click: four heavy blows that end in the cleave */
    @SuppressWarnings("unchecked")
    static java.util.List<AnimationManager.AnimationAccessor<? extends AttackAnimation>> heavy(String name) {
        java.util.List<AnimationManager.AnimationAccessor<? extends AttackAnimation>> l = new java.util.ArrayList<>();
        if (style(name) == Style.MOUNTAIN) {
            l.add(Animations.AXE_AUTO1);
            l.add(Animations.SPEAR_TWOHAND_AUTO2);
            l.add(Animations.AXE_AUTO2);
        } else {
            l.add(Animations.GREATSWORD_AUTO1);
            l.add(Animations.LONGSWORD_AUTO3);
            l.add(Animations.GREATSWORD_AUTO2);
        }
        l.add(KLAnimations.CLEAVE);
        return l;
    }

    @SuppressWarnings("unchecked")
    private static Moveset.Builder stance(String name, Supplier<? extends Skill> innate, java.util.List<AnimationManager.AnimationAccessor<? extends AttackAnimation>> chain) {
        Style s = style(name);
        chain = new java.util.ArrayList<>(chain);
        chain.add(dash(s));
        chain.add(air(s));
        return moves(chain, innate);
    }

    @SuppressWarnings("unchecked")
    private static Moveset.Builder base(String name, Supplier<? extends Skill> innate, int[] combo) {
        java.util.List<AnimationManager.AnimationAccessor<? extends AttackAnimation>> chain = chain(name, combo);
        Style s = style(name);
        chain.add(dash(s));
        chain.add(air(s));
        return moves(chain, innate);
    }

    @SuppressWarnings("unchecked")
    private static Moveset.Builder moves(java.util.List<AnimationManager.AnimationAccessor<? extends AttackAnimation>> chain, Supplier<? extends Skill> innate) {
        return Moveset.builder()
            .addComboAttacks(chain.toArray(new AnimationManager.AnimationAccessor[0]))
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .addLivingMotionsRecursive(KLAnimations.IDLE, LivingMotions.IDLE, LivingMotions.KNEEL, LivingMotions.SWIM, LivingMotions.FALL, LivingMotions.FLOAT)
            .addLivingMotionsRecursive(KLAnimations.WALK, LivingMotions.CHASE, LivingMotions.WALK, LivingMotions.SNEAK)
            .addLivingMotionModifier(LivingMotions.RUN, KLAnimations.RUN)
            .addLivingMotionModifier(LivingMotions.BLOCK, KLAnimations.GUARD)
            .addInnateSkill((stack, playerPatch) -> innate.get());
    }

    /** first cut straight out of the scabbard; after it the blade is drawn and the normal combo goes on */
    @SuppressWarnings("unchecked")
    private static Moveset.Builder sheathed(Supplier<? extends Skill> innate) {
        return Moveset.builder()
            .addComboAttacks(KLAnimations.IAI, KLAnimations.IAI, KLAnimations.AIR)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .addLivingMotionsRecursive(KLAnimations.SHEATH_IDLE, LivingMotions.IDLE, LivingMotions.KNEEL, LivingMotions.SWIM, LivingMotions.FALL, LivingMotions.FLOAT)
            .addLivingMotionsRecursive(KLAnimations.SHEATH_WALK, LivingMotions.CHASE, LivingMotions.WALK, LivingMotions.SNEAK)
            .addLivingMotionModifier(LivingMotions.RUN, KLAnimations.SHEATH_RUN)
            .addLivingMotionModifier(LivingMotions.BLOCK, KLAnimations.GUARD)
            .addInnateSkill((stack, playerPatch) -> innate.get());
    }

    private KLMovesets() {
    }
}
