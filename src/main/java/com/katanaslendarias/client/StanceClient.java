package com.katanaslendarias.client;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.combat.Stance;
import com.katanaslendarias.net.StancePayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** tells the server when the player steps back, so the left click can open the heavy string */
@EventBusSubscriber(modid = KatanasLendarias.MODID, value = Dist.CLIENT)
public final class StanceClient {
    private static boolean sent;
    private static int refresh;

    private StanceClient() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) {
            sent = false;
            return;
        }
        boolean back = mc.player.input.down && !mc.player.input.up;
        Stance.clientBack = back;
        if (back != sent || (back && ++refresh % 40 == 0)) {
            sent = back;
            PacketDistributor.sendToServer(new StancePayload(back));
        }
    }
}
