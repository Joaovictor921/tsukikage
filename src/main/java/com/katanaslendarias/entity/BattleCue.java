package com.katanaslendarias.entity;

import com.katanaslendarias.item.Theme;
import com.katanaslendarias.registry.KLSounds;
import java.util.Locale;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The animation packet encodes the actual number of cuts, independent of phase. */
public final class BattleCue {
    private BattleCue() {}

    public static void start(TempleBoss boss, int action, int phase) {
        int cue = action == 1 ? 16 + BossPace.cuts(boss.kind.boss, phase) : action;
        boss.level().broadcastEntityEvent(boss, (byte) (cue - 120));
    }

    public static void intro(TempleBoss boss, int ticks) {
        if (ticks == 49) {
            start(boss, 16, 1);
        }
    }

    public static SoundEvent voice(TempleBoss boss, SoundEvent sound) {
        if (sound == KLSounds.ONI.get()) {
            return KLSounds.blades.get("cry_" + boss.kind.name().toLowerCase(Locale.ROOT)).get();
        }
        return sound == KLSounds.SWING.get() ? swing(boss.kind.held).get() : sound;
    }

    public static DeferredHolder<SoundEvent, SoundEvent> swing(Theme theme) {
        return KLSounds.blades.getOrDefault("swing_" + theme.name().toLowerCase(Locale.ROOT), KLSounds.SWING);
    }
}
