package com.katanaslendarias.client.fx;

import com.katanaslendarias.KatanasLendarias;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * Real recordings under the mod's own sounds. The events "real/..." of sounds.json only name files that Minecraft and Epic Fight
 * already bring (steel, leather, thunder, beasts, fire), so nothing of theirs is copied; a sound of the mod starts its layers with it.
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID, value = Dist.CLIENT)
public final class SoundLayers {
    /** event, volume relative to the parent, pitch, delay in ticks, length in ticks (0 = whole file) */
    private record Layer(String id, float volume, float pitch, int delay, int life) {
    }

    private static final Map<String, Layer[]> LAYERS = new HashMap<>();
    private static final Map<String, Long> LAST = new HashMap<>();

    static {
        // steel and body
        put("katana_draw", "sheath 0.8 1.15", "saddle 0.25 1.3 0 8", "whoosh 0.4 1.3 5");
        put("katana_slide", "saddle 0.3 1.1 0 14");
        put("katana_click", "latch 0.5 1.7");
        put("katana_swing", "whoosh 0.9 1.15", "sweep 0.45 1.25 1");
        put("katana_spin", "whoosh 0.6 1.3", "whoosh 0.6 1.45 5");
        put("katana_hit", "strong 0.6 0.85", "clash 0.18 1.4");
        put("step_hard", "gravel 0.7 0.8", "slam_light 0.35 1.3 0 12");
        put("cut_giant", "whoosh_hard 1 0.6", "whoosh_sharp 0.8 0.65", "slam_heavy 0.5 0.8 7");
        put("sword_hit", "trident 0.9 0.85", "stone 0.6 0.7");
        put("sword_giant", "anvil 0.45 0.5", "mace 1 0.7", "slam_heavy 0.8 0.65");
        put("sword_rain", "throw 0.6 0.8 2", "throw 0.6 1.0 9", "throw 0.6 0.7 17", "throw 0.5 0.9 26");
        // air and wings
        put("fly_start", "wings 0.8 0.9", "wind_burst 0.6 0.8");
        put("wing_flap", "wings 0.9 1.1");
        put("blink", "wind_burst 0.7 1.4 5", "whoosh_sharp 0.4 1.5");
        put("tornado", "air 1 0.8 0 120", "thunder 0.4 0.6 30");
        put("blizzard", "air 1 1.05 0 110");
        put("riser", "air 0.7 0.7 0 60", "dig 0.5 0.7 0 60");
        // beasts
        put("oni_roar", "ravager 1 0.62", "hoglin 0.7 0.55 3");
        put("dragon_roar", "growl 1 0.72", "ravager 0.6 0.52 4", "warden_roar 0.5 0.6 2");
        put("hydra", "hiss 1 0.55", "hiss 0.9 0.5 14", "growl 0.4 0.95 5");
        put("phoenix_cry", "growl 0.45 1.6", "fireball 0.5 0.7 4");
        put("specter", "heart 0.9 0.6", "warden_roar 0.35 0.5 8", "air 0.5 0.6 0 55");
        put("dread", "heart 0.9 0.65 2", "heart 0.9 0.65 34", "heart 0.9 0.65 66");
        // blasts, ground, weather
        put("boom_big", "explode 1 0.5", "slam_heavy 0.8 0.6", "thunder 0.6 0.6 5");
        put("boom_mid", "explode 0.9 0.68", "slam_light 0.7 0.7");
        put("boom_small", "explode 0.6 1.05");
        put("nova", "explode 1 0.5", "explode 0.8 0.6 6", "thunder 0.9 0.5 4", "slam_heavy 0.8 0.5");
        put("moon_hit", "explode 1 0.5", "mace 0.9 0.5", "thunder 0.9 0.5 5", "dig 0.7 0.5 12 110");
        put("moon_rise", "dig 0.8 0.55 0 60");
        put("moon_fall", "air 1 0.5 0 82", "thunder 0.5 0.5 30");
        put("thunder", "thunder 1 1", "trident_thunder 0.4 0.8");
        put("rocks", "stone 0.8 0.6", "basalt 0.8 0.6 3", "stone 0.5 0.75 8");
        put("quake", "dig 0.9 0.7 0 110", "thunder 0.4 0.5 10");
        put("gravity_up", "dig 0.9 0.6 0 62", "basalt 0.8 0.5 12", "stone 0.7 0.5 26");
        put("meteor", "fireball 0.8 0.55", "air 0.6 1.2 0 34");
        put("wave", "splash 0.8 0.6 6", "splash 1 0.5 40", "splash 1 0.55 78", "air 0.4 0.5 0 100");
        put("ice", "glass 0.7 0.8", "amethyst 0.6 0.8 2");
        put("shatter", "glass 1 0.65", "glass 0.8 0.9 3", "amethyst 0.7 0.7 5");
        put("electric", "trident_thunder 0.35 1.3 8", "trident_thunder 0.3 1.5 52");
        // fire
        put("breath", "fireball 0.8 0.55", "fire 0.8 0.7");
        put("fire_whoosh", "fireball 1 0.65", "fire 0.7 0.8 3");
        put("firestorm", "fire 0.9 0.7", "fire 0.9 0.7 40", "fire 0.9 0.65 82", "air 0.5 0.6 0 110");
        put("sun_rise", "fireball 0.8 0.5", "fire 0.8 0.6");
        put("sun_roar", "fire 0.9 0.6", "fire 0.9 0.6 50", "fire 1 0.55 100", "fire 1 0.55 145", "air 0.7 0.5 0 180");
        put("sun_fall", "air 1 0.6 0 38", "fireball 0.9 0.5");
        // the rest
        put("shell", "shield 0.9 0.6", "anvil 0.2 0.6");
        put("time_stop", "explode 0.5 0.5 26", "heart 0.8 0.6 40");
        put("blackhole", "air 0.7 0.5 0 96", "dig 0.4 0.5 0 90");
        put("gate", "basalt 0.6 0.5", "slam_heavy 0.35 0.6 16");
        put("forest", "creak 1 0.9 0 88", "wood 0.4 0.55 18", "leaves 0.9 0.7 6", "leaves 0.9 0.6 30", "leaves 0.9 0.8 52");
        put("crystal", "amethyst 0.9 0.7 4", "glass 0.4 1.3 22", "amethyst 0.8 0.6 40");
        put("venom", "slime 0.7 0.6 6", "lava 0.8 0.7 18", "slime 0.6 0.5 44", "lava 0.8 0.6 64");
        put("petals", "leaves 1 1.1 4", "leaves 0.9 0.9 20", "leaves 1 1.0 38", "leaves 0.9 1.2 60", "air 0.45 1.2 0 92");
        put("petal_burst", "leaves 1 0.9", "leaves 1 1.2 3", "wind_burst 0.6 1.1");
        put("bell_big", "bell 0.7 0.5", "strong 0.5 0.5", "mace 0.35 0.6 0 30");
        put("bell_mid", "bell 0.6 0.6", "strong 0.4 0.6");
        put("clock_tick", "latch 0.35 0.8");
        put("brush", "whoosh 0.5 0.7");
        put("ink_splash", "splash 0.5 1.1", "slime 0.5 0.7 2");
        put("thread", "creak 0.25 1.6 0 34");
        put("thread_snap", "whoosh_sharp 0.7 1.5", "clash 0.3 1.6");
        put("star_hit", "glass 0.5 1.1 1", "explode 0.7 0.8", "amethyst 0.6 1.2 3");
        put("wolf_howl", "howl 1 0.8", "howl 0.5 0.7 12");
        put("taiko", "slam_light 0.6 0.7", "strong 0.5 0.5");
    }

    private SoundLayers() {
    }

    private static void put(String sound, String... layers) {
        Layer[] l = new Layer[layers.length];
        for (int i = 0; i < l.length; i++) {
            String[] q = layers[i].split(" ");
            l[i] = new Layer(q[0], Float.parseFloat(q[1]), Float.parseFloat(q[2]), q.length > 3 ? Integer.parseInt(q[3]) : 0, q.length > 4 ? Integer.parseInt(q[4]) : 0);
        }
        LAYERS.put(sound, l);
    }

    /** every layer name, for the development test */
    public static java.util.Set<String> names() {
        java.util.Set<String> s = new java.util.TreeSet<>();
        LAYERS.values().forEach(l -> java.util.Arrays.stream(l).forEach(x -> s.add(x.id)));
        return s;
    }

    @SubscribeEvent
    public static void onPlay(PlaySoundEvent event) {
        SoundInstance s = event.getSound();
        if (s == null || !s.getLocation().getNamespace().equals(KatanasLendarias.MODID)) {
            return;
        }
        Layer[] layers = LAYERS.get(s.getLocation().getPath());
        if (layers != null) {
            // volume and pitch are only known once the sound engine has chosen the file
            Minecraft.getInstance().tell(() -> start(s, layers));
        }
    }

    private static void start(SoundInstance s, Layer[] layers) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || s.getSound() == null) {
            return;
        }
        float file = Math.max(0.05F, s.getSound().getVolume().sample(mc.level.random));
        float volume = s.getVolume() / file, pitch = s.getPitch();
        long now = mc.level.getGameTime();
        for (Layer l : layers) {
            // many blades at once: the same recording does not start twice in a tick
            String key = l.id + l.delay;
            Long last = LAST.get(key);
            if (last != null && last == now) {
                continue;
            }
            LAST.put(key, now);
            Instance i = new Instance(s, l, volume * l.volume, Mth.clamp(pitch * l.pitch, 0.5F, 2));
            if (l.delay > 0) {
                mc.getSoundManager().playDelayed(i, l.delay);
            } else {
                mc.getSoundManager().play(i);
            }
        }
    }

    private static final class Instance extends AbstractTickableSoundInstance {
        private final float full;
        private final int life;
        private int age;

        Instance(SoundInstance parent, Layer l, float volume, float pitch) {
            super(SoundEvent.createVariableRangeEvent(KatanasLendarias.id("real/" + l.id)), parent.getSource(), RandomSource.create());
            this.x = parent.getX();
            this.y = parent.getY();
            this.z = parent.getZ();
            this.relative = parent.isRelative();
            this.attenuation = parent.getAttenuation();
            this.full = volume;
            this.volume = volume;
            this.pitch = pitch;
            this.life = l.life;
        }

        @Override
        public void tick() {
            if (this.life > 0) {
                this.age++;
                this.volume = this.full * Mth.clamp((this.life - this.age) / 14F, 0, 1);
                if (this.age >= this.life) {
                    this.stop();
                }
            }
        }
    }
}
