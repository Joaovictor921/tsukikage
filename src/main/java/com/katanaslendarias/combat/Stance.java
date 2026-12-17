package com.katanaslendarias.combat;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Which string the left click opens, like a fighting game: crouching opens the quick string, stepping back the heavy one.
 * Crouching is known on both sides; stepping back comes from the client in a small payload.
 */
public final class Stance {
    private static final Map<UUID, Boolean> BACK = new ConcurrentHashMap<>();
    /** the local player's own input, set by the client every tick */
    public static volatile boolean clientBack;

    private Stance() {
    }

    public static boolean low(LivingEntity e) {
        return e instanceof Player && e.isShiftKeyDown() && e.onGround();
    }

    public static boolean back(LivingEntity e) {
        if (!(e instanceof Player p) || e.isShiftKeyDown()) {
            return false;
        }
        if (e.level().isClientSide) {
            return p.isLocalPlayer() && clientBack;
        }
        return BACK.getOrDefault(e.getUUID(), false);
    }

    public static void set(Player p, boolean back) {
        if (back) {
            BACK.put(p.getUUID(), true);
        } else {
            BACK.remove(p.getUUID());
        }
    }
}
