package com.katanaslendarias.client;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.entity.TempleBoss;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** while a lord fights nearby, rain with cherry petals falls around the player, growing and fading with the fight */
@EventBusSubscriber(modid = KatanasLendarias.MODID, value = Dist.CLIENT)
public final class BattleWeatherClient {
    private static float strength;

    private BattleWeatherClient() {
    }

    public static float strength() {
        return strength;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.isPaused()) {
            return;
        }
        boolean fight = !mc.level.getEntitiesOfClass(TempleBoss.class, new AABB(mc.player.blockPosition()).inflate(48), b -> b.kind.boss && b.isAlive()).isEmpty();
        strength = Math.max(0, Math.min(1, strength + (fight ? 0.02F : -0.03F)));
        if (strength <= 0) {
            return;
        }
        RandomSource r = mc.level.random;
        Vec3 c = mc.gameRenderer.getMainCamera().getPosition();
        int rain = (int) (14 * strength), petals = (int) (5 * strength) + (r.nextFloat() < strength ? 1 : 0);
        for (int i = 0; i < rain; i++) {
            double x = c.x + (r.nextDouble() - 0.5) * 24, z = c.z + (r.nextDouble() - 0.5) * 24, y = c.y + 6 + r.nextDouble() * 6;
            mc.level.addParticle(ParticleTypes.FALLING_WATER, x, y, z, 0, -0.6, 0);
        }
        for (int i = 0; i < petals; i++) {
            double x = c.x + (r.nextDouble() - 0.5) * 20, z = c.z + (r.nextDouble() - 0.5) * 20, y = c.y + 3 + r.nextDouble() * 6;
            mc.level.addParticle(ParticleTypes.CHERRY_LEAVES, x, y, z, 0, 0, 0);
        }
        if (mc.player.tickCount % 30 == 0) {
            mc.level.playLocalSound(c.x, c.y, c.z, SoundEvents.WEATHER_RAIN, net.minecraft.sounds.SoundSource.WEATHER, 0.25F * strength, 0.9F, false);
        }
    }
}
