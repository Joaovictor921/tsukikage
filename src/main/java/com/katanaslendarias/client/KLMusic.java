package com.katanaslendarias.client;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.BossKind;
import com.katanaslendarias.entity.TempleBoss;
import com.katanaslendarias.entity.TempleMinion;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Music of the old temples. Near a lord or a guardian a battle track plays, among the servants of a temple a track of the dungeon,
 * and Shuten, the Demon King, has music no one else has. Tracks are sound events named music.lord_ID_N (each lord), music.guardian_N,
 * music.boss_N, music.dungeon_N and music.demon_king_N: the ones that exist in the loaded resources are used, the same track is not played twice in a row, and the
 * game's own music is held back while one plays. It follows the music volume of the game.
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID, value = Dist.CLIENT)
public final class KLMusic {
    private static final Map<String, List<ResourceLocation>> TRACKS = new HashMap<>();
    private static final Map<String, ResourceLocation> LAST = new HashMap<>();
    private static Track playing;
    private static String current;
    private static int scanned = -1;

    private KLMusic() {
    }

    /** the tracks of a pool found in the loaded resources; looked up again after a resource reload */
    private static List<ResourceLocation> tracks(String p) {
        Minecraft mc = Minecraft.getInstance();
        if (scanned != mc.getResourceManager().hashCode()) {
            TRACKS.clear();
            scanned = mc.getResourceManager().hashCode();
        }
        return TRACKS.computeIfAbsent(p, k -> {
            List<ResourceLocation> l = new ArrayList<>();
            for (int i = 1; i <= 40; i++) {
                ResourceLocation id = KatanasLendarias.id("music." + k + "_" + i);
                var ev = mc.getSoundManager().getSoundEvent(id);
                if (ev != null && ev.getSound(net.minecraft.util.RandomSource.create()) != net.minecraft.client.sounds.SoundManager.EMPTY_SOUND
                    && ev.getSound(net.minecraft.util.RandomSource.create()) != net.minecraft.client.sounds.SoundManager.INTENTIONALLY_EMPTY_SOUND) {
                    l.add(id);
                }
            }
            return l;
        });
    }

    /** what should be heard here: the strongest presence nearby wins; each lord has tracks of their own, then the shared ones */
    private static String wanted(Minecraft mc) {
        AABB near = mc.player.getBoundingBox().inflate(48, 24, 48);
        List<String> want = new ArrayList<>();
        for (TempleBoss b : mc.level.getEntitiesOfClass(TempleBoss.class, near, TempleBoss::isAlive)) {
            if (b.kind == BossKind.SHUTEN) {
                want = List.of("demon_king", "boss");
                break;
            }
            if (want.isEmpty() || b.kind.boss) {
                want = List.of(b.kind.boss ? "lord_" + b.kind.id : "guardian_" + b.kind.id, b.kind.boss ? "boss" : "guardian", "boss");
            }
        }
        if (want.isEmpty() && !mc.level.getEntitiesOfClass(TempleMinion.class, mc.player.getBoundingBox().inflate(24, 12, 24), TempleMinion::isAlive).isEmpty()) {
            want = List.of("dungeon");
        }
        for (String w : want) {
            if (!tracks(w).isEmpty()) {
                return w;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            stop();
            return;
        }
        if (mc.player.tickCount % 10 != 0) {
            return;
        }
        String want = wanted(mc);
        if (!java.util.Objects.equals(want, current)) {
            // a new place: the old track fades and the new one begins
            if (playing != null) {
                playing.fadeOut();
            }
            playing = null;
            current = want;
        }
        if (current == null) {
            return;
        }
        mc.getMusicManager().stopPlaying();
        if (playing == null || playing.isStopped() || !mc.getSoundManager().isActive(playing)) {
            ResourceLocation id = next(current);
            if (id == null) {
                current = null;
                return;
            }
            playing = new Track(id);
            mc.getSoundManager().play(playing);
            if (!net.neoforged.fml.loading.FMLEnvironment.production) {
                KatanasLendarias.LOGGER.info("KLTEST music plays {}", id);
            }
        }
    }

    /** a track of the pool, never the one just heard when there is another */
    private static ResourceLocation next(String p) {
        List<ResourceLocation> l = tracks(p);
        ResourceLocation last = LAST.get(p);
        List<ResourceLocation> choice = l.size() > 1 ? l.stream().filter(x -> !x.equals(last)).toList() : l;
        if (choice.isEmpty()) {
            return null;
        }
        ResourceLocation pick = choice.get(Minecraft.getInstance().level.random.nextInt(choice.size()));
        LAST.put(p, pick);
        return pick;
    }

    private static void stop() {
        if (playing != null) {
            Minecraft.getInstance().getSoundManager().stop(playing);
        }
        playing = null;
        current = null;
    }

    /** one track, with a fade in and a fade out */
    private static final class Track extends AbstractTickableSoundInstance {
        private int age;
        private int fading = -1;

        Track(ResourceLocation id) {
            super(SoundEvent.createVariableRangeEvent(id), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.looping = false;
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.relative = true;
            this.volume = 0.01F;
        }

        void fadeOut() {
            if (this.fading < 0) {
                this.fading = 40;
            }
        }

        @Override
        public void tick() {
            this.age++;
            if (this.fading >= 0) {
                this.volume = Math.max(0.0F, this.fading / 40.0F);
                if (--this.fading <= 0) {
                    this.stop();
                }
                return;
            }
            this.volume = Math.min(1.0F, this.age / 60.0F);
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
