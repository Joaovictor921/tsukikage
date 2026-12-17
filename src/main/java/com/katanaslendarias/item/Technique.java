package com.katanaslendarias.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * The techniques a Wanderer's Katana can learn from a scroll: two for each number of stars, from one to five. The katana keeps one,
 * and only a technique of more stars can take its place.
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
    TENBATSU("tenbatsu", 5, 460, Theme.PHOENIX);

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
        Technique[] v = values();
        int first = (s - 1) * 2;
        return v[first + rnd.nextInt(2)];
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
