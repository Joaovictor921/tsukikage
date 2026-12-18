package com.katanaslendarias.armor;

import com.katanaslendarias.item.Theme;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * The samurai armours; like the katanas, more stars mean more power and a harder recipe. Since 2.2 there are heavy armours,
 * made to take blows (more armour, toughness and guard), and the four-star armour of Susanoo, with five powers.
 */
public enum ArmorSet {
    // two, three and four powers by stars, each on its own cooldown (ticks): the stronger it is in a fight, the longer it takes
    TSUBAME(1, Theme.WIND, 200, 40), KIRI(1, Theme.SILENT, 30, 500), KAME(1, Theme.NATURE, 70, 120),
    TENGU(2, Theme.CRIMSON, 280, 80, 140), ONI(2, Theme.INFERNO, 180, 360, 60), KITSUNE(2, Theme.STORM, 30, 180, 400),
    RYUJIN(3, Theme.TIDE, 440, 280, 300, 320), TSUKUYOMI(3, Theme.LUNAR, 30, 600, 120, 500), SHOGUN(3, Theme.FROST, 280, 360, 110, 260),
    OKAMI(1, Theme.SILENT, 50, 600), RAIJIN(2, Theme.STORM, 60, 260, 420), AMATERASU(3, Theme.AURUM, 400, 320, 260, 520),
    // 2.2: the heavy armours, and Susanoo
    TATE(1, Theme.TITAN, 160, 400), TETSU(2, Theme.TERRA, 300, 180, 600), KONGO(3, Theme.CRYSTAL, 500, 360, 220, 600),
    SUSANOO(4, Theme.TENMA, 400, 300, 260, 520, 700);

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public final int tier;
    public final Theme theme;
    /** cooldown in ticks of each power */
    public final int[] cooldown;

    ArmorSet(int tier, Theme theme, int... cooldown) {
        this.tier = tier;
        this.theme = theme;
        this.cooldown = cooldown;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** the first power of these sets is flight */
    public boolean flies() {
        return this == TSUBAME || this == TENGU || this == RYUJIN || this == AMATERASU || this == SUSANOO;
    }

    /** armours made to take blows: more armour, toughness and guard than others of their stars */
    public boolean heavy() {
        return this == TATE || this == TETSU || this == KONGO || this == SUSANOO;
    }

    public int powers() {
        return this.cooldown.length;
    }

    /** the set whose four pieces are all worn, or null */
    @Nullable
    public static ArmorSet worn(LivingEntity e) {
        ArmorSet set = null;
        for (EquipmentSlot s : SLOTS) {
            if (!(e.getItemBySlot(s).getItem() instanceof com.katanaslendarias.item.SamuraiArmorItem a) || set != null && a.set() != set) {
                return null;
            }
            set = a.set();
        }
        return set;
    }

    @Nullable
    public static ArmorSet byId(int i) {
        return i >= 0 && i < values().length ? values()[i] : null;
    }
}
