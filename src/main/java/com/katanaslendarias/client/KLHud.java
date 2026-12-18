package com.katanaslendarias.client;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.armor.ArmorSet;
import com.katanaslendarias.item.KatanaItem;
import com.katanaslendarias.net.PowerPayloads;
import com.katanaslendarias.net.UltPayloads;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Keys (X dash, B/N powers, V ultimate) and the ability buttons in the bottom-left corner, laid out like Vanguard's HUD:
 * round frames (dark while recharging, gold when ready), radial cooldown sweep with seconds, and the key on a keycap.
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID, value = Dist.CLIENT)
public final class KLHud {
    private static final String CAT = "key.categories.katanaslendarias";
    public static final KeyMapping DASH = new KeyMapping("key.katanaslendarias.dash", net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CAT);
    public static final KeyMapping POWER_A = new KeyMapping("key.katanaslendarias.power_a", net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CAT);
    public static final KeyMapping POWER_B = new KeyMapping("key.katanaslendarias.power_b", net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CAT);
    /** the second intermediate technique of the Wanderer's Katana */
    public static final KeyMapping POWER_C = new KeyMapping("key.katanaslendarias.power_c", net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, CAT);
    public static final KeyMapping ULTIMATE = new KeyMapping("key.katanaslendarias.ultimate", net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CAT);
    /** powers of the armour, in order */
    public static final KeyMapping[] ARMOR = {armorKey("a", GLFW.GLFW_KEY_Z), armorKey("b", GLFW.GLFW_KEY_H), armorKey("c", GLFW.GLFW_KEY_J), armorKey("d", GLFW.GLFW_KEY_I),
        armorKey("e", GLFW.GLFW_KEY_K)};
    private static final String[] THEMES = {"aurum", "crimson", "storm", "void", "purple", "atomic", "frost", "inferno", "silent", "gravity", "terra", "dominion", "wind", "tide", "titan", "shadow", "nature", "dragon", "crystal", "venom", "lunar", "sakura", "bell", "phoenix", "chrono", "sumi", "ito", "hoshi", "hagane", "akatsuki", "yuki", "tenma"};

    private static float charge;
    /** client game time at which the in-air target choice ends (0 = not choosing) */
    private static long aimEnd;
    /** the enemy under the reticle while choosing, or -1 */
    private static int candidate = -1;
    /** cooldowns: 0 dash, 1-2 powers, 3-6 armour, 7-8 the Wanderer's M (or the third power of the four-star katanas) and V, 9 the fifth armour power */
    private static final long[] END = new long[11];
    private static final int[] TOTAL = {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1};
    private static final int[] FLASH = {-100, -100, -100, -100, -100, -100, -100, -100, -100, -100, -100, -100, -100};
    private static final boolean[] WAS_READY = {true, true, true, true, true, true, true, true, true, true, true, true, true};

    private KLHud() {
    }

    private static KeyMapping armorKey(String id, int key) {
        return new KeyMapping("key.katanaslendarias.armor_" + id, net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, key, CAT);
    }

    public static void sync(float c, int aim) {
        charge = c;
        Minecraft mc = Minecraft.getInstance();
        aimEnd = aim > 0 && mc.level != null ? mc.level.getGameTime() + aim : 0;
        if (aim <= 0) {
            candidate = -1;
        }
    }

    public static boolean aiming() {
        Minecraft mc = Minecraft.getInstance();
        return aimEnd > 0 && mc.level != null && mc.level.getGameTime() < aimEnd;
    }

    /** releases the ultimate on the enemy under the reticle (or the point you are looking at) */
    public static void release() {
        PacketDistributor.sendToServer(new UltPayloads.Request(candidate >= 0 ? candidate : -2));
        aimEnd = 0;
        candidate = -1;
    }

    static void resetTimers() {
        java.util.Arrays.fill(END, 0);
    }

    public static void cooldown(int slot, int left, int total) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && slot >= 0 && slot < END.length) {
            END[slot] = mc.level.getGameTime() + left;
            TOTAL[slot] = Math.max(1, total);
        }
    }

    @EventBusSubscriber(modid = KatanasLendarias.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Keys {
        private Keys() {
        }

        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(DASH);
            event.register(POWER_A);
            event.register(POWER_B);
            event.register(POWER_C);
            event.register(ULTIMATE);
            for (KeyMapping k : ARMOR) {
                event.register(k);
            }
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) {
            return;
        }
        if (LessonHud.active()) {
            LessonHud.practice();
            return;
        }
        boolean katana = mc.player.getMainHandItem().getItem() instanceof KatanaItem;
        while (DASH.consumeClick()) {
            if (katana) {
                PacketDistributor.sendToServer(new PowerPayloads.Request(0));
            }
        }
        while (POWER_A.consumeClick()) {
            if (katana) {
                PacketDistributor.sendToServer(new PowerPayloads.Request(1));
            }
        }
        while (POWER_B.consumeClick()) {
            if (katana) {
                PacketDistributor.sendToServer(new PowerPayloads.Request(2));
            }
        }
        while (POWER_C.consumeClick()) {
            if (katana) {
                PacketDistributor.sendToServer(new PowerPayloads.Request(7));
            }
        }
        for (int i = 0; i < ARMOR.length; i++) {
            while (ARMOR[i].consumeClick()) {
                PacketDistributor.sendToServer(new PowerPayloads.Request(i < 4 ? 3 + i : 9));
            }
        }
        while (ULTIMATE.consumeClick()) {
            if (aiming()) {
                release();
            } else if (katana) {
                PacketDistributor.sendToServer(new UltPayloads.Request(-1));
            }
        }
        if (aiming()) {
            LivingEntity t = pick(mc);
            int id = t != null ? t.getId() : -1;
            if (id != candidate && id >= 0) {
                mc.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.8F);
            }
            candidate = id;
        }
    }

    /** the living thing under the crosshair, or the one closest to it within a narrow cone */
    private static LivingEntity pick(Minecraft mc) {
        if (mc.crosshairPickEntity instanceof LivingEntity le && le.isAlive()) {
            return le;
        }
        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getLookAngle();
        LivingEntity best = null;
        double bestDot = 0.95;
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(48), e -> e != mc.player && e.isAlive())) {
            double dot = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(eye).normalize().dot(look);
            if (dot > bestDot && mc.player.hasLineOfSight(e)) {
                bestDot = dot;
                best = e;
            }
        }
        return best;
    }

    /** soft aim assist: the camera leans on the enemy under the reticle while choosing */
    @SubscribeEvent
    public static void follow(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!aiming() || candidate < 0 || mc.player == null || !(mc.level.getEntity(candidate) instanceof LivingEntity t)) {
            return;
        }
        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        Vec3 d = t.getPosition(pt).add(0, t.getBbHeight() * 0.6, 0).subtract(mc.player.getEyePosition(pt));
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        float y = Mth.rotLerp(0.12F, mc.player.getYRot(), yaw);
        float x = Mth.lerp(0.12F, mc.player.getXRot(), pitch);
        mc.player.setYRot(y);
        mc.player.yRotO = y;
        mc.player.setXRot(x);
        mc.player.xRotO = x;
    }

    /** left click while choosing releases the ultimate */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void click(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!aiming() || mc.player == null || mc.screen != null || event.getButton() != GLFW.GLFW_MOUSE_BUTTON_LEFT || event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        event.setCanceled(true);
        release();
    }

    private static void reticle(GuiGraphics g, Minecraft mc) {
        if (!aiming()) {
            return;
        }
        LivingEntity t = candidate >= 0 && mc.level.getEntity(candidate) instanceof LivingEntity le ? le : null;
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        float time = mc.player.tickCount + mc.getTimer().getGameTimeDeltaPartialTick(true);
        int s = (t != null ? 11 : 16) + Math.round(2 * Mth.sin(time * 0.4F));
        int c = t != null ? 0xFFFF3A4A : 0xCCFFFFFF;
        int l = 5;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int x = cx + sx * s;
                int y = cy + sy * s;
                g.fill(Math.min(x, x - sx * l), y, Math.max(x, x - sx * l) + 1, y + 1, c);
                g.fill(x, Math.min(y, y - sy * l), x + 1, Math.max(y, y - sy * l) + 1, c);
            }
        }
        g.fill(cx, cy, cx + 1, cy + 1, c);
        int secs = (int) Math.ceil((aimEnd - mc.level.getGameTime()) / 20.0);
        if (t != null) {
            g.drawCenteredString(mc.font, t.getDisplayName(), cx, cy + s + 6, 0xFFFFFFFF);
        }
        g.drawCenteredString(mc.font, Component.translatable("hud.katanaslendarias.aim_hint", secs), cx, cy + s + 17, 0xFFFFD27A);
    }

    private static ResourceLocation tex(String name) {
        return KatanasLendarias.id("textures/gui/emblems/" + name + ".png");
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        if (mc.screen != null) {
            return;
        }
        List<Spec> k = mc.player.getMainHandItem().getItem() instanceof KatanaItem katana ? katana(mc, katana) : new java.util.ArrayList<>();
        boolean sword = !k.isEmpty();
        if (!sword && LessonHud.active()) {
            k.add(new Spec(0, "dash", 0, 1, DASH, false, null));
            k.add(new Spec(1, "storm_a", 0, 1, POWER_A, false, "key.katanaslendarias.power_a"));
            k.add(new Spec(2, "crimson_a", 0, 1, POWER_B, false, "key.katanaslendarias.power_b"));
            k.add(new Spec(3, "aurum_ult", 0, 1, ULTIMATE, true, "key.katanaslendarias.ultimate"));
            k.add(new Spec(12, "guard", 0, 1, LessonHud.guard(), false, "hud.katanaslendarias.guard"));
        }
        int escape = (int) Math.max(0, END[10] - mc.level.getGameTime());
        if (sword || escape > 0 || ArmorSet.worn(mc.player) != null || LessonHud.active()
                || mc.player.getLastHurtByMob() instanceof com.katanaslendarias.entity.TempleBoss
                || mc.player.getLastHurtByMob() instanceof com.katanaslendarias.entity.TempleMinion) {
            k.add(new Spec(13, "escape", escape, TOTAL[10], BreakawayClient.ESCAPE, false, null));
        }
        layout(g, mc, k, false);
        armor(g, mc);
        if (sword) {
            reticle(g, mc);
        }
        LessonHud.draw(g, mc);
    }

    private record Spec(int id, String icon, int left, int total, KeyMapping key, boolean ult, String label) {}

    private static String powerName(Spec sp) {
        String name = sp.icon;
        if (sp.label != null) {
            return Component.translatable(sp.label).getString();
        }
        if (name.startsWith("armor_")) {
            int idx = name.lastIndexOf('_');
            return Component.translatable("armor.katanaslendarias." + name.substring(6, idx) + ".power" + name.substring(idx + 1)).getString();
        }
        if (name.equals("dash") || name.equals("escape") || name.equals("tech_none")) {
            return LessonHud.text(name);
        }
        if (name.startsWith("tech_")) {
            return Component.translatable("technique.katanaslendarias." + name.substring(5)).getString();
        }
        if (name.endsWith("_ult")) {
            return Component.translatable("item.katanaslendarias." + name.substring(0, name.length() - 4) + "_katana.ult").getString();
        }
        if (name.endsWith("_c")) {
            return Component.translatable("item.katanaslendarias.tenma_katana.power_c").getString();
        }
        return Component.translatable("power.katanaslendarias." + name).getString();
    }

    private static void layout(GuiGraphics g, Minecraft mc, List<Spec> list, boolean armor) {
        if (list.isEmpty()) {
            return;
        }
        final int width = 163;
        int h = 14 + list.size() * 21;
        int bottom = g.guiHeight() - 7;
        float scale = Math.min(1F, (g.guiWidth() / 2F - 100) / width);
        if (scale < .72F) {
            bottom -= 50;
            scale = Math.min(.82F, (g.guiWidth() / 2F - 13) / width);
        }
        int top = LessonHud.visible() ? 67 : 7;
        if (bottom - top < h * .56F) {
            bottom = g.guiHeight() - 28;
        }
        scale = Math.max(.46F, Math.min(scale, (bottom - top) / (float) h));
        int accent = armor ? 0xFF8FDEDC : 0xFFF4C57E;
        g.pose().pushPose();
        g.pose().translate(armor ? g.guiWidth() - 6 - width * scale : 6, bottom - h * scale, 208);
        g.pose().scale(scale, scale, 1);
        String title = armor ? (ArmorSet.worn(mc.player) == null ? LessonHud.text("title")
            : Component.translatable("armor.katanaslendarias." + ArmorSet.worn(mc.player).id()).getString())
            : mc.player.getMainHandItem().getItem() instanceof KatanaItem ? mc.player.getMainHandItem().getHoverName().getString()
            : LessonHud.text(LessonHud.active() ? "title" : "defense");
        g.fillGradient(0, 0, width, 13, 0xED0B111D, 0xCD172333);
        g.fill(0, 0, 3, 13, accent);
        LessonHud.fit(g, mc, title.toUpperCase(Locale.ROOT), 8, 3, width - 14, accent, .88F);
        int y = 14;
        for (Spec sp : list) {
            boolean ready = sp.left <= 0;
            int tint = sp.ult ? 0xFFFFA567 : sp.id == 13 ? 0xFF9AE3B8 : accent;
            boolean held = sp.key.isDown() || LessonHud.highlight(mc, sp.key);
            g.fillGradient(0, y, width, y + 20, held ? 0xFA73542B : 0xD31A2637, held ? 0xEF382619 : 0xCB080E18);
            g.fill(0, y, 2, y + 20, ready ? tint : 0xFF455467);
            g.blit(tex(sp.icon), 4, y + 1, 0, 0, 18, 18, 18, 18);
            if (!ready) {
                g.fill(4, y + 1, 22, y + 19, 0x80050D15);
            }
            int labelWidth = 106;
            if (!ready) {
                String time = sp.ult && sp.total == 100 ? (100 - sp.left) + "%" : (sp.left + 19) / 20 + "s";
                int w = Math.round(mc.font.width(time) * .85F);
                LessonHud.fit(g, mc, time, 131 - w, y + 6, w + 1, tint, .85F);
                labelWidth -= w + 4;
            }
            LessonHud.fit(g, mc, powerName(sp), 25, y + 6, labelWidth, ready ? 0xFFF5F3E9 : 0xFFB5C0CE, .95F);
            g.fill(25, y + 17, 131, y + 18, 0xFF384154);
            int progress = Mth.clamp(Math.round(106F * (1 - sp.left / (float) Math.max(1, sp.total))), 0, 106);
            g.fill(25, y + 17, 25 + progress, y + 18, ready ? (tint & 0xFFFFFF) | 0x90000000 : tint);
            LessonHud.cap(g, mc, sp.key, 136, y + 3, 23, 15, tint);
            y += 21;
        }
        g.pose().popPose();
    }

    private static List<Spec> katana(Minecraft mc, KatanaItem katana) {
        List<Spec> l = new java.util.ArrayList<>();
        String th = THEMES[katana.theme().ordinal()];
        long now = mc.level.getGameTime();
        if (katana.theme() == com.katanaslendarias.item.Theme.HAGANE) {
            // the Wanderer's Katana: the dash and its four techniques (B basic, N and M intermediate, V ultimate)
            com.katanaslendarias.item.Technique[] techs = com.katanaslendarias.item.WandererKatanaItem.slots(mc.player.getMainHandItem());
            int[] cd = {0, 1, 2, 7, 8};
            int[] ids = {0, 1, 2, 8, 3};
            KeyMapping[] wk = {DASH, POWER_A, POWER_B, POWER_C, ULTIMATE};
            for (int i = 0; i < 5; i++) {
                int left = (int) Math.max(0, END[cd[i]] - now);
                int total = TOTAL[cd[i]];
                com.katanaslendarias.item.Technique tech = i == 0 ? null : techs[i - 1];
                boolean ult = i == 4;
                if (ult && tech != null && left <= 0 && !mc.player.isCreative() && charge < 100.0F) {
                    left = Math.round(100 - charge);
                    total = 100;
                }
                l.add(new Spec(ids[i], i == 0 ? "dash" : tech == null ? "tech_none" : "tech_" + tech.id, left, total, wk[i], ult, null));
            }
        } else {
            String[] icons = {"dash", th + "_a", th + "_b"};
            KeyMapping[] keys = {DASH, POWER_A, POWER_B};
            for (int i = 0; i < 3; i++) {
                l.add(new Spec(i, icons[i], (int) Math.max(0, END[i] - now), TOTAL[i], keys[i], false, null));
            }
            if (katana.theme().tier() >= 4) {
                // the four-star katanas have a third power, on M
                l.add(new Spec(10, th + "_c", (int) Math.max(0, END[7] - now), TOTAL[7], POWER_C, false, null));
            }
            boolean full = mc.player.isCreative() || charge >= 100.0F;
            l.add(new Spec(3, th + "_ult", full ? 0 : Math.round(100 - charge), 100, ULTIMATE, true, null));
        }
        // the guard of Epic Fight, so everybody knows which button defends (and parries, at the last instant)
        KeyMapping guard = null;
        try {
            guard = yesman.epicfight.api.client.input.action.EpicFightInputAction.GUARD.keyMapping();
        } catch (Throwable ignored) {
        }
        if (guard != null) {
            l.add(new Spec(12, "guard", 0, 1, guard, false, "hud.katanaslendarias.guard"));
        }
        return l;
    }

    /** powers of the full armour set, above the katana's rows, and the time left in the air */
    private static void armor(GuiGraphics g, Minecraft mc) {
        ArmorSet set = ArmorSet.worn(mc.player);
        if (set == null) {
            if (LessonHud.active()) {
                layout(g, mc, List.of(new Spec(4, "armor_kongo_0", 0, 1, ARMOR[0], false,
                    "key.katanaslendarias.armor_a")), true);
            }
            return;
        }
        long now = mc.level.getGameTime();
        List<Spec> l = new java.util.ArrayList<>();
        for (int i = 0; i < set.powers(); i++) {
            int c = i < 4 ? 3 + i : 9;
            l.add(new Spec(i < 4 ? 4 + i : 11, "armor_" + set.id() + "_" + i, (int) Math.max(0, END[c] - now), Math.max(TOTAL[c], 1), ARMOR[i], false, null));
        }
        layout(g, mc, l, true);
        float air = SamuraiClient.flightLeft(mc.player, mc.getTimer().getGameTimeDeltaPartialTick(false));
        if (air > 0) {
            int w = 82, cx = g.guiWidth() / 2 - w / 2, cy = g.guiHeight() - 62;
            float[] c = {set.theme.primary.x, set.theme.primary.y, set.theme.primary.z};
            int col = 0xFF000000 | (int) (c[0] * 255) << 16 | (int) (c[1] * 255) << 8 | (int) (c[2] * 255);
            g.fill(cx - 1, cy - 1, cx + w + 1, cy + 4, 0xA0000000);
            g.fill(cx, cy, cx + Math.round(w * air), cy + 3, air < 0.2F && now % 6 < 3 ? 0xFFFFFFFF : col);
        }
    }
}
