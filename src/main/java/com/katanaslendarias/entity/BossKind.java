package com.katanaslendarias.entity;

import com.katanaslendarias.armor.ArmorSet;
import com.katanaslendarias.item.Theme;
import net.minecraft.world.BossEvent;

/**
 * Who guards the old temples. Three bosses, each with the blade they drop, and two sub-bosses that guard the courtyards.
 * Moves are listed per phase, the strongest first: a move is used when its time has come and the target is in reach.
 */
public enum BossKind {
    KAGEMARU("shogun_boss", true, 900, 15, 1.85, 0.29, ArmorSet.SHOGUN, Theme.CRIMSON, Theme.CRIMSON, BossEvent.BossBarColor.RED, new float[] {0.6F, 0.25F},
        new Move[][] {{Move.LEAP, Move.DASH, Move.CRESCENTS}, {Move.SPECTER, Move.RAIN, Move.LEAP, Move.DASH, Move.CRESCENTS},
            {Move.FINALE, Move.SPECTER, Move.RAIN, Move.LEAP, Move.DASH, Move.CRESCENTS}}),
    YUKIHIME("yukihime", true, 1000, 14, 1.7, 0.31, ArmorSet.TSUKUYOMI, Theme.FROST, Theme.YUKI, BossEvent.BossBarColor.BLUE, new float[] {0.65F, 0.3F},
        new Move[][] {{Move.NOVA, Move.DASH, Move.CRESCENTS}, {Move.BLIZZARD, Move.RAIN, Move.NOVA, Move.DASH, Move.CRESCENTS},
            {Move.FINALE, Move.BLIZZARD, Move.RAIN, Move.NOVA, Move.DASH, Move.CRESCENTS}}),
    SHUTEN("shuten", true, 1024, 16, 2.3, 0.3, ArmorSet.ONI, Theme.INFERNO, Theme.TENMA, BossEvent.BossBarColor.PURPLE, new float[] {0.7F, 0.4F, 0.15F},
        new Move[][] {{Move.ROAR, Move.LEAP, Move.DASH, Move.CRESCENTS}, {Move.SUMMON, Move.PILLARS, Move.ROAR, Move.LEAP, Move.DASH, Move.CRESCENTS},
            {Move.SPECTER, Move.PILLARS, Move.RAIN, Move.LEAP, Move.DASH, Move.CRESCENTS},
            {Move.FINALE, Move.SUMMON, Move.SPECTER, Move.PILLARS, Move.RAIN, Move.LEAP, Move.DASH, Move.CRESCENTS}}),
    AKAONI("akaoni", false, 380, 12, 1.6, 0.27, ArmorSet.TENGU, Theme.INFERNO, Theme.INFERNO, BossEvent.BossBarColor.RED, new float[] {0.5F},
        new Move[][] {{Move.ROAR, Move.LEAP, Move.CRESCENTS}, {Move.ROAR, Move.LEAP, Move.CRESCENTS, Move.DASH}}),
    KUZUNOHA("kuzunoha", false, 320, 11, 1.25, 0.33, ArmorSet.KITSUNE, Theme.PURPLE, Theme.PURPLE, BossEvent.BossBarColor.PINK, new float[] {0.5F},
        new Move[][] {{Move.FOXFIRE, Move.DASH}, {Move.CLONES, Move.FOXFIRE, Move.DASH, Move.CRESCENTS}}),
    /** the lord of the Shadow Bamboo Grove, who fights with the Void Katana */
    HANZO("hanzo", true, 950, 14, 1.6, 0.34, ArmorSet.KIRI, Theme.VOID, Theme.VOID, BossEvent.BossBarColor.PURPLE, new float[] {0.6F, 0.25F},
        new Move[][] {{Move.DASH, Move.FOXFIRE, Move.CRESCENTS}, {Move.CLONES, Move.SPECTER, Move.DASH, Move.FOXFIRE, Move.CRESCENTS},
            {Move.FINALE, Move.CLONES, Move.SPECTER, Move.BLIZZARD, Move.DASH, Move.FOXFIRE, Move.CRESCENTS}}),
    /** the lord of the Dragon Forest, with the Dragon Katana */
    RYUO("ryuo", true, 1000, 15, 1.95, 0.29, ArmorSet.RYUJIN, Theme.DRAGON, Theme.TIDE, BossEvent.BossBarColor.BLUE, new float[] {0.6F, 0.25F},
        new Move[][] {{Move.LEAP, Move.CRESCENTS, Move.DASH}, {Move.PILLARS, Move.RAIN, Move.LEAP, Move.CRESCENTS, Move.DASH},
            {Move.FINALE, Move.BLIZZARD, Move.PILLARS, Move.RAIN, Move.LEAP, Move.CRESCENTS, Move.DASH}}),
    /** the lord of the Volcanic Lands, with the Phoenix Katana */
    SUZAKU("suzaku", true, 980, 15, 1.75, 0.31, ArmorSet.AMATERASU, Theme.PHOENIX, Theme.PHOENIX, BossEvent.BossBarColor.YELLOW, new float[] {0.6F, 0.25F},
        new Move[][] {{Move.FOXFIRE, Move.NOVA, Move.DASH}, {Move.BLIZZARD, Move.LEAP, Move.FOXFIRE, Move.NOVA, Move.DASH, Move.CRESCENTS},
            {Move.FINALE, Move.BLIZZARD, Move.RAIN, Move.LEAP, Move.FOXFIRE, Move.NOVA, Move.DASH, Move.CRESCENTS}}),
    /** the guardians of the new temples */
    AOONI("aooni", false, 400, 12, 1.65, 0.26, ArmorSet.SHOGUN, Theme.FROST, Theme.FROST, BossEvent.BossBarColor.BLUE, new float[] {0.5F},
        new Move[][] {{Move.ROAR, Move.LEAP, Move.NOVA}, {Move.ROAR, Move.LEAP, Move.NOVA, Move.CRESCENTS}}),
    KARASU("karasu", false, 300, 11, 1.3, 0.35, ArmorSet.TSUBAME, Theme.WIND, Theme.WIND, BossEvent.BossBarColor.GREEN, new float[] {0.5F},
        new Move[][] {{Move.DASH, Move.CRESCENTS}, {Move.RAIN, Move.DASH, Move.CRESCENTS, Move.LEAP}}),
    KASHA("kasha", false, 340, 12, 1.35, 0.32, ArmorSet.RAIJIN, Theme.INFERNO, Theme.INFERNO, BossEvent.BossBarColor.RED, new float[] {0.5F},
        new Move[][] {{Move.FOXFIRE, Move.LEAP}, {Move.NOVA, Move.FOXFIRE, Move.LEAP, Move.DASH}});

    /** what their cold, fire or shadow does to those it touches */
    public enum Touch {
        COLD, FIRE, SHADOW, STORM
    }

    public Touch touch() {
        return switch (this) {
            case YUKIHIME, AOONI -> Touch.COLD;
            case HANZO, KUZUNOHA -> Touch.SHADOW;
            case RYUO, KARASU -> Touch.STORM;
            default -> Touch.FIRE;
        };
    }

    public enum Move {
        COMBO(60), DASH(90), CRESCENTS(110), LEAP(170), RAIN(190), SPECTER(260), FINALE(300), NOVA(150), BLIZZARD(280), FOXFIRE(120), CLONES(320), ROAR(220), SUMMON(420),
        PILLARS(230);

        public final int cooldown;

        Move(int cooldown) {
            this.cooldown = cooldown;
        }
    }

    public final String id;
    /** a temple's lord (true) or a guardian of its courtyard */
    public final boolean boss;
    public final int health;
    public final double damage, scale, speed;
    public final ArmorSet armor;
    /** the katana held for show, and the colours of the moves */
    public final Theme held, theme;
    public final BossEvent.BossBarColor bar;
    /** life fractions where the next phase begins */
    public final float[] phases;
    public final Move[][] moves;

    BossKind(String id, boolean boss, int health, double damage, double scale, double speed, ArmorSet armor, Theme held, Theme theme, BossEvent.BossBarColor bar,
        float[] phases, Move[][] moves) {
        this.id = id;
        this.boss = boss;
        this.health = health;
        this.damage = damage;
        this.scale = scale;
        this.speed = speed;
        this.armor = armor;
        this.held = held;
        this.theme = theme;
        this.bar = bar;
        this.phases = phases;
        // everyone fights up close with a chain of cuts: it comes right after the finale in every phase
        Move[][] withCombo = new Move[moves.length][];
        for (int i = 0; i < moves.length; i++) {
            java.util.List<Move> l = new java.util.ArrayList<>(java.util.List.of(moves[i]));
            l.add(l.contains(Move.FINALE) ? 1 : 0, Move.COMBO);
            withCombo[i] = l.toArray(new Move[0]);
        }
        this.moves = withCombo;
    }

    /** how much of each blow reaches them: the game caps life at 1024, so the Demon King is harder to cut instead */
    public float resist() {
        return this == SHUTEN ? 0.6F : 1.0F;
    }

    public static BossKind byId(String id) {
        for (BossKind k : values()) {
            if (k.id.equals(id) || k.name().equalsIgnoreCase(id)) {
                return k;
            }
        }
        return KAGEMARU;
    }
}
