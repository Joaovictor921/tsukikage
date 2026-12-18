package com.katanaslendarias.client;

import com.katanaslendarias.KatanasLendarias;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/** the client's copy of the skill tree, and the key (U) that opens it */
@EventBusSubscriber(modid = KatanasLendarias.MODID, value = Dist.CLIENT)
public final class SkillClient {
    public static final KeyMapping OPEN = new KeyMapping("key.katanaslendarias.skills", net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_U, "key.categories.katanaslendarias");
    static CompoundTag data = new CompoundTag();

    private SkillClient() {
    }

    public static void receive(CompoundTag d) {
        data = d;
        if (Minecraft.getInstance().screen instanceof SkillScreen s) {
            s.refresh();
        }
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new SkillScreen());
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (OPEN.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                open();
            }
        }
    }

    @EventBusSubscriber(modid = KatanasLendarias.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Keys {
        private Keys() {
        }

        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(OPEN);
        }
    }
}
