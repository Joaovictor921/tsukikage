package com.katanaslendarias.registry;

import com.katanaslendarias.KatanasLendarias;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every sound was synthesised for this mod; on the client recordings of the game itself are played under them, see client.fx.SoundLayers. */
public final class KLSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, KatanasLendarias.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> DRAW = reg("katana_draw", 0), SLIDE = reg("katana_slide", 0), CLICK = reg("katana_click", 0),
        SWING = reg("katana_swing", 0), SPIN = reg("katana_spin", 0), BLINK = reg("blink", 0), FLY = reg("fly_start", 0), FLAP = reg("wing_flap", 0), SHELL = reg("shell", 0),
        ONI = reg("oni_roar", 64), DRAGON = reg("dragon_roar", 96), HYDRA = reg("hydra", 96), SPECTER = reg("specter", 48), TIME = reg("time_stop", 48), BREATH = reg("breath", 32),
        MOON = reg("moon_fall", 256), BOOM_BIG = reg("boom_big", 256), BOOM_MID = reg("boom_mid", 128), BOOM_SMALL = reg("boom_small", 48), WAVE = reg("wave", 128),
        TORNADO = reg("tornado", 128), BLACKHOLE = reg("blackhole", 96), GRAVITY = reg("gravity_up", 128), ICE = reg("ice", 48), SHATTER = reg("shatter", 64),
        THUNDER = reg("thunder", 128), ROCKS = reg("rocks", 48), GATE = reg("gate", 48), CHARGE = reg("charge", 32), METEOR = reg("meteor", 96), BLOOM = reg("bloom", 32),
        SWORD_HIT = reg("sword_hit", 48), SWORD_GIANT = reg("sword_giant", 128), SWORD_RAIN = reg("sword_rain", 96), CUT_GIANT = reg("cut_giant", 96),
        SUN_RISE = reg("sun_rise", 128), SUN_ROAR = reg("sun_roar", 160), SUN_FALL = reg("sun_fall", 192), NOVA = reg("nova", 256), MOON_RISE = reg("moon_rise", 256), MOON_HIT = reg("moon_hit", 256),
        QUAKE = reg("quake", 128), FIRESTORM = reg("firestorm", 128), BLIZZARD = reg("blizzard", 128), ELECTRIC = reg("electric", 128), DREAD = reg("dread", 128), FOREST = reg("forest", 128),
        CRYSTAL = reg("crystal", 128), VENOM = reg("venom", 128), RISER = reg("riser", 160),
        HIT = reg("katana_hit", 0), CLOTH = reg("cloth", 0), STEP = reg("step_hard", 0), FIRE_WHOOSH = reg("fire_whoosh", 96), PETALS = reg("petals", 96), PETAL_BURST = reg("petal_burst", 96),
        BELL_BIG = reg("bell_big", 256), BELL = reg("bell_mid", 96), BELL_SMALL = reg("bell_small", 32), BELL_HUM = reg("bell_hum", 128), PHOENIX = reg("phoenix_cry", 192),
        TICK = reg("clock_tick", 96), GEARS = reg("gears", 96), REWIND = reg("rewind", 96),
        BRUSH = reg("brush", 96), INK_SPLASH = reg("ink_splash", 96), THREAD = reg("thread", 96), SNAP = reg("thread_snap", 96), STAR_HIT = reg("star_hit", 96), HOWL = reg("wolf_howl", 96), TAIKO = reg("taiko", 64);

    public static final java.util.Map<String, DeferredHolder<SoundEvent, SoundEvent>> blades = new java.util.HashMap<>();
    static {
        for (String name : new String[]{"aurum", "crimson", "storm", "void", "purple", "frost", "inferno", "silent", "gravity", "terra", "dominion", "wind", "tide", "titan", "shadow", "nature", "dragon", "crystal", "venom", "lunar", "atomic", "sakura", "bell", "phoenix", "chrono", "sumi", "ito", "hoshi", "hagane", "akatsuki", "yuki", "tenma"}) {
            blades.put("swing_" + name, reg("swing_" + name, 0F));
            blades.put("hit_" + name, reg("hit_" + name, 0F));
        }
        for (String name : new String[]{"kagemaru", "yukihime", "shuten", "akaoni", "kuzunoha", "hanzo", "ryuo", "suzaku", "aooni", "karasu", "kasha"}) {
            blades.put("cry_" + name, reg("cry_" + name, 64F));
        }
    }

    private KLSounds() {
    }

    /** the ambient music of the Sakura Plains (the biome plays it by itself) */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_SAKURA = reg("music.biome_sakura_plains", 0), MUSIC_SNOW = reg("music.biome_eternal_snow", 0),
        MUSIC_BAMBOO = reg("music.biome_shadow_bamboo", 0), MUSIC_DRAGON = reg("music.biome_dragon_forest", 0), MUSIC_VOLCANO = reg("music.biome_volcanic_lands", 0),
        MUSIC_DEMON = reg("music.biome_demon_land", 0);

    private static DeferredHolder<SoundEvent, SoundEvent> reg(String name, float range) {
        return SOUNDS.register(name, () -> range > 0 ? SoundEvent.createFixedRangeEvent(KatanasLendarias.id(name), range) : SoundEvent.createVariableRangeEvent(KatanasLendarias.id(name)));
    }
}
