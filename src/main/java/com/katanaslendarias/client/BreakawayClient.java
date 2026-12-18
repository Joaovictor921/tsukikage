package com.katanaslendarias.client;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.combat.Juggle;
import com.katanaslendarias.net.PowerPayloads;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = KatanasLendarias.MODID, value = Dist.CLIENT)
public final class BreakawayClient {
    static final KeyMapping ESCAPE = new KeyMapping("key.katanaslendarias.breakaway",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.katanaslendarias");

    private BreakawayClient() {}

    @EventBusSubscriber(modid = KatanasLendarias.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Keys {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(ESCAPE);
            event.register(LessonHud.TOGGLE);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getConnection() == null) {
            LessonHud.receive(0);
            KLHud.resetTimers();
            return;
        }
        while (LessonHud.TOGGLE.consumeClick()) {
            if (mc.screen == null) {
                LessonHud.send(11);
            }
        }
        boolean pressed = false;
        while (ESCAPE.consumeClick()) {
            pressed = true;
        }
        if (pressed && mc.screen == null && mc.player != null && mc.getConnection() != null && mc.player.isAlive()) {
            if (LessonHud.active()) {
                LessonHud.send(18);
            } else {
                PacketDistributor.sendToServer(new PowerPayloads.Request(Juggle.BREAKAWAY_SLOT));
            }
        }
    }
}
