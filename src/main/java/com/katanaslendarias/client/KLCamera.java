package com.katanaslendarias.client;

import com.katanaslendarias.KatanasLendarias;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;
import yesman.epicfight.client.input.EpicFightKeyMappings;

/**
 * The view of the samurai: always from behind (in first person the animations of the body do not show as they should), and the
 * enemy is marked with the middle mouse button. The button is set once; whoever changes it afterwards in the controls keeps their
 * own choice.
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID, value = Dist.CLIENT)
public final class KLCamera {
    private static boolean keysChecked;

    private KLCamera() {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!keysChecked && mc.options != null) {
            keysChecked = true;
            middleMouseMarks(mc);
        }
        if (mc.player != null && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    /** the first time the mod runs: marking the enemy goes to the middle button, and picking a block leaves it */
    private static void middleMouseMarks(Minecraft mc) {
        Path done = FMLPaths.CONFIGDIR.get().resolve("katanaslendarias-middle-mouse.done");
        if (Files.exists(done)) {
            return;
        }
        InputConstants.Key middle = InputConstants.Type.MOUSE.getOrCreate(GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
        KeyMapping lock = EpicFightKeyMappings.LOCK_ON;
        lock.setKey(middle);
        if (mc.options.keyPickItem.getKey().equals(middle)) {
            mc.options.keyPickItem.setKey(InputConstants.UNKNOWN);
        }
        KeyMapping.resetMapping();
        mc.options.save();
        try {
            Files.writeString(done, "the middle mouse button marks the enemy (set once by Tsukikage)\n");
        } catch (java.io.IOException e) {
            KatanasLendarias.LOGGER.warn("could not remember the key setup", e);
        }
    }
}
