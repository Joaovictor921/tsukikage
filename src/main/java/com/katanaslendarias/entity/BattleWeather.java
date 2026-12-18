package com.katanaslendarias.entity;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.net.FxPayload;
import com.katanaslendarias.net.KLNetwork;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The weather of a great fight: while a lord fights, lightning falls around the arena now and then (only light and sound, nothing
 * burns); the petals and the rain are drawn by the client. The blow that fells a lord slows the whole world down for two seconds.
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID)
public final class BattleWeather {
    /** the speed of the world during the final blow (ticks per second) */
    private static final float SLOW = 6.0F;
    private static float restore = -1;

    private BattleWeather() {
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 20 != 0) {
            return;
        }
        for (TempleBoss b : level.getEntities(EntityTypeTest.forClass(TempleBoss.class), x -> x.kind.boss && x.isAlive())) {
            ServerPlayer near = level.getNearestPlayer(b, 40) instanceof ServerPlayer sp ? sp : null;
            if (near == null || level.random.nextInt(8) != 0) {
                continue;
            }
            double a = level.random.nextDouble() * Math.PI * 2, r = 10 + level.random.nextDouble() * 14;
            int x = (int) (b.getX() + Math.cos(a) * r), z = (int) (b.getZ() + Math.sin(a) * r);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(x + 0.5, y, z + 0.5);
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
        }
    }

    /** the final blow of a lord: the world slows down for two seconds */
    @SubscribeEvent
    public static void finalBlow(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof TempleBoss b) || !b.kind.boss || !(b.level() instanceof ServerLevel level)) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (restore < 0) {
            restore = server.tickRateManager().tickrate();
            server.tickRateManager().setTickRate(SLOW);
        }
        Vec3 c = b.position().add(0, b.getBbHeight() * 0.6, 0);
        KLNetwork.fx(level, FxPayload.FLASH, c, new Vec3(0, 1, 0), 0.5F, 0, b.kind.theme, 0);
        KLNetwork.fx(level, FxPayload.TINT, c, new Vec3(0, 1, 0), 0.35F, 0, b.kind.theme, 14);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 3.0F, 0.5F);
        com.katanaslendarias.combat.KLPowers.later(level, 12, () -> {
            if (restore > 0) {
                server.tickRateManager().setTickRate(restore);
            }
            restore = -1;
        });
        if (!net.neoforged.fml.loading.FMLEnvironment.production) {
            KatanasLendarias.LOGGER.info("KLTEST weather slow motion for {}", b.kind.id);
        }
    }

    /** a world never stays slow: on every server start the speed is set back */
    @SubscribeEvent
    public static void stop(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
        if (restore > 0) {
            event.getServer().tickRateManager().setTickRate(restore);
        }
        restore = -1;
    }
}
