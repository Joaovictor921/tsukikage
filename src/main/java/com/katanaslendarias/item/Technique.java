package com.katanaslendarias.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * The techniques a Wanderer's Katana can learn from a scroll, from one star to five. The katana keeps four: one basic (1-2 stars),
 * two intermediate (3-4 stars) and one ultimate (5 stars). New ones are only ever added at the end, so old saves keep their ids.
 */
public enum Technique {
    IAI("iai", 1, 120, Theme.HAGANE),
    KAZE("kaze", 1, 140, Theme.WIND),
    HOMURA("homura", 2, 180, Theme.INFERNO),
    KAGE("kage", 2, 160, Theme.SHADOW),
    RAIKO("raiko", 3, 240, Theme.STORM),
    TSURUGI("tsurugi", 3, 260, Theme.AURUM),
    TATSUMAKI("tatsumaki", 4, 320, Theme.WIND),
    MIKAZUKI("mikazuki", 4, 300, Theme.LUNAR),
    KYOSHIN("kyoshin", 5, 420, Theme.AKATSUKI),
    TENBATSU("tenbatsu", 5, 460, Theme.PHOENIX),
    // 2.1.0: more for every slot
    TSUBAME("tsubame", 1, 120, Theme.WIND),
    KABUTO("kabuto", 1, 150, Theme.TERRA),
    HANAFUBUKI("hanafubuki", 2, 180, Theme.SAKURA),
    HYOUSEN("hyousen", 2, 170, Theme.FROST),
    INAZUMA("inazuma", 3, 240, Theme.STORM),
    BUNSHIN("bunshin", 3, 260, Theme.SHADOW),
    HYAKUREN("hyakuren", 4, 320, Theme.CRIMSON),
    TSUKINOWA("tsukinowa", 4, 300, Theme.LUNAR),
    BANJIN("banjin", 5, 600, Theme.AURUM),
    RYUJIN("ryujin", 5, 600, Theme.DRAGON);

    /** the slots of the Wanderer's Katana */
    public static final int BASIC = 0, MID_A = 1, MID_B = 2, ULT = 3;

    public final String id;
    public final int stars;
    /** ticks before it can be used again */
    public final int cooldown;
    /** colours of its effects */
    public final Theme theme;

    Technique(String id, int stars, int cooldown, Theme theme) {
        this.id = id;
        this.stars = stars;
        this.cooldown = cooldown;
        this.theme = theme;
    }

    @Nullable
    public static Technique byId(@Nullable String id) {
        for (Technique t : values()) {
            if (t.id.equals(id)) {
                return t;
            }
        }
        return null;
    }

    /** a technique of exactly this many stars, chosen at random */
    public static Technique random(int stars, RandomSource rnd) {
        int s = Math.max(1, Math.min(5, stars));
        java.util.List<Technique> l = java.util.Arrays.stream(values()).filter(t -> t.stars == s).toList();
        return l.get(rnd.nextInt(l.size()));
    }

    /** 0 basic (1-2 stars), 1 intermediate (3-4), 2 ultimate (5) */
    public int tier() {
        return this.stars <= 2 ? 0 : this.stars <= 4 ? 1 : 2;
    }

    public static ChatFormatting color(int stars) {
        return switch (stars) {
            case 1 -> ChatFormatting.GREEN;
            case 2 -> ChatFormatting.GOLD;
            case 3 -> ChatFormatting.LIGHT_PURPLE;
            case 4 -> ChatFormatting.RED;
            default -> ChatFormatting.AQUA;
        };
    }

    /** "★★★" in the colour of its level */
    public static MutableComponent stars(int n) {
        return Component.literal("★".repeat(Math.max(1, n))).withStyle(color(n));
    }

    public MutableComponent title() {
        return Component.translatable("technique.katanaslendarias." + this.id).withStyle(color(this.stars));
    }

    public MutableComponent description() {
        return Component.translatable("technique.katanaslendarias." + this.id + ".desc").withStyle(ChatFormatting.GRAY);
    }
}
