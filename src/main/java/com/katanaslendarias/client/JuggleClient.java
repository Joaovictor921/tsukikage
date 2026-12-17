package com.katanaslendarias.client;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.item.KatanaItem;
import com.katanaslendarias.net.AirPayload;
import com.katanaslendarias.net.JugglePayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The hit reactions of whoever is caught in a combo, drawn by the mod itself: thrown back, folded over,
 * spun around, rolled, tumbling in the air or knocked flat. Also sends the attack clicks made in the air.
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID, value = Dist.CLIENT)
public final class JuggleClient {
    private record Reaction(int pose, long start, int ticks) {
    }

    private static final Map<Integer, Reaction> REACTIONS = new ConcurrentHashMap<>();
    /** caught entities: they keep a light sway between blows */
    private static final Set<Integer> CAUGHT = ConcurrentHashMap.newKeySet();
    private static final Set<LivingEntity> PUSHED = ConcurrentHashMap.newKeySet();
    private static boolean wasDown;

    private JuggleClient() {
    }

    public static void receive(JugglePayload p) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        if (p.pose() < 0) {
            CAUGHT.remove(p.entity());
            REACTIONS.remove(p.entity());
            return;
        }
        CAUGHT.add(p.entity());
        REACTIONS.put(p.entity(), new Reaction(p.pose(), Minecraft.getInstance().level.getGameTime(), Math.max(1, p.ticks())));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity e = event.getEntity();
        if (!CAUGHT.contains(e.getId()) || Minecraft.getInstance().level == null) {
            return;
        }
        Reaction r = REACTIONS.get(e.getId());
        float now = Minecraft.getInstance().level.getGameTime() + event.getPartialTick();
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        PUSHED.add(e);
        float h = e.getBbHeight() * 0.5F;
        if (r == null) {
            return;
        }
        float age = now - r.start();
        float k = Mth.clamp(age / r.ticks(), 0, 1);
        // fast out, slow back: the blow lands, the body recovers
        float hit = k < 0.25F ? k / 0.25F : 1 - (k - 0.25F) / 0.75F;
        hit = hit * hit * (3 - 2 * hit);
        float yaw = e.getYRot();
        switch (r.pose()) {
            case 0 -> tilt(ps, h, yaw, -38 * hit, 0);
            case 1 -> tilt(ps, h, yaw, 42 * hit, 0);
            case 2 -> {
                ps.translate(0, h, 0);
                ps.mulPose(Axis.YP.rotationDegrees(360 * Mth.clamp(age / 8, 0, 1)));
                ps.mulPose(Axis.XP.rotationDegrees(-15 * hit));
                ps.translate(0, -h, 0);
            }
            case 3 -> tilt(ps, h, yaw, -20 * hit, 48 * hit);
            case 4 -> {
                if (!e.onGround()) {
                    tilt(ps, h, yaw, -(age * 28) % 360, 12 * Mth.sin(age * 0.4F));
                }
            }
            case 5 -> {
                // flat on the ground, getting up at the end
                float lie = k < 0.75F ? 1 : 1 - (k - 0.75F) / 0.25F;
                ps.mulPose(Axis.YP.rotationDegrees(-yaw));
                ps.translate(0, 0.25 * lie, 0);
                ps.mulPose(Axis.XP.rotationDegrees(-88 * lie));
                ps.mulPose(Axis.YP.rotationDegrees(yaw));
            }
            default -> {
            }
        }
    }

    /** leans the body around its middle: back/forward (pitch) and sideways (roll), in the entity's own facing */
    private static void tilt(PoseStack ps, float h, float yaw, float pitch, float roll) {
        ps.translate(0, h, 0);
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        ps.mulPose(Axis.ZP.rotationDegrees(roll));
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        ps.translate(0, -h, 0);
    }

    /** Epic Fight draws its own entities inside the Pre event and cancels it: the pose is undone right there */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void afterPre(RenderLivingEvent.Pre<?, ?> event) {
        if (event.isCanceled() && PUSHED.remove(event.getEntity())) {
            event.getPoseStack().popPose();
        }
    }

    @SubscribeEvent
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        if (PUSHED.remove(event.getEntity())) {
            event.getPoseStack().popPose();
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) {
            wasDown = false;
            REACTIONS.clear();
            CAUGHT.clear();
            return;
        }
        boolean down = mc.options.keyAttack.isDown();
        if (down && !wasDown && mc.screen == null && !mc.player.onGround() && mc.player.getMainHandItem().getItem() instanceof KatanaItem) {
            PacketDistributor.sendToServer(new AirPayload());
        }
        wasDown = down;
        if (mc.level != null && mc.level.getGameTime() % 40 == 0) {
            CAUGHT.removeIf(id -> mc.level.getEntity(id) == null);
            REACTIONS.keySet().removeIf(id -> mc.level.getEntity(id) == null);
        }
    }

    /** test helper: the reaction an entity shows now, or -1 */
    public static int poseOf(int id) {
        Reaction r = REACTIONS.get(id);
        return r == null ? -1 : r.pose();
    }
}
