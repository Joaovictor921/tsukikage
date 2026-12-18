package com.katanaslendarias.client;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.item.KatanaItem;
import com.katanaslendarias.net.ParryPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** tells the server the moment the guard of Epic Fight goes down with a katana in hand, for the perfect parry */
@EventBusSubscriber(modid = KatanasLendarias.MODID, value = Dist.CLIENT)
public final class ParryClient {
    private static boolean was;

    private ParryClient() {
    }

    /** for the dev tests */
    public static void press() {
        PacketDistributor.sendToServer(new ParryPayload());
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null || mc.screen != null) {
            was = false;
            return;
        }
        KeyMapping guard;
        try {
            guard = yesman.epicfight.api.client.input.action.EpicFightInputAction.GUARD.keyMapping();
        } catch (Throwable t) {
            return;
        }
        boolean down = guard != null && guard.isDown();
        if (down && !was && mc.player.getMainHandItem().getItem() instanceof KatanaItem) {
            press();
        }
        was = down;
    }
}
