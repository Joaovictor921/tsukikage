package com.katanaslendarias.client;

import com.katanaslendarias.net.PowerPayloads;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class LessonHud {
    static final KeyMapping TOGGLE = new KeyMapping("key.katanaslendarias.training",
        net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F6, "key.categories.katanaslendarias");
    private static int step;
    private static long start;
    private static boolean guardWasDown;

    private LessonHud() {}

    static String text(String name, Object... args) {
        return Component.translatable("training.katanaslendarias." + name, args).getString();
    }

    static String key(KeyMapping bind) {
        if (bind == null || bind.isUnbound()) {
            return "—";
        }
        if (bind.getKey().getType() == InputConstants.Type.MOUSE) {
            int n = bind.getKey().getValue();
            return Component.translatable("hud.katanaslendarias.mouse_" + (n < 3 ? n : 9), n + 1).getString();
        }
        return bind.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT);
    }

    static KeyMapping guard() {
        KeyMapping k = yesman.epicfight.api.client.input.action.EpicFightInputAction.GUARD.keyMapping();
        return k == null ? Minecraft.getInstance().options.keyUse : k;
    }

    public static void receive(int stage) {
        step = stage;
        Minecraft mc = Minecraft.getInstance();
        start = mc.level != null ? mc.level.getGameTime() : 0;
        guardWasDown = false;
        if (stage >= 2 && mc.player != null) {
            mc.player.playSound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, .48F, stage == 9 ? 1.54F : 1.14F);
        }
    }

    static boolean visible() { return step != 0; }

    static boolean highlight(Minecraft mc, KeyMapping k) {
        return active() && action(mc) == k;
    }

    static boolean active() { return step >= 1 && step <= 8; }

    static void send(int code) {
        PacketDistributor.sendToServer(new PowerPayloads.Request(code));
    }

    static void practice() {
        check(KLHud.DASH, 3);
        check(KLHud.POWER_A, 4);
        check(KLHud.POWER_B, 5);
        check(KLHud.POWER_C, -1);
        for (int i = 0; i < KLHud.ARMOR.length; i++) {
            check(KLHud.ARMOR[i], i == 0 ? 6 : -1);
        }
        check(KLHud.ULTIMATE, 7);
        boolean held = guard().isDown();
        if (step == 2 && held && !guardWasDown) {
            send(12);
        }
        guardWasDown = held;
    }

    private static void check(KeyMapping k, int stage) {
        while (k.consumeClick()) {
            if (step == stage) {
                send(10 + stage);
            }
        }
    }

    private static KeyMapping action(Minecraft mc) {
        return switch (step) {
            case 1 -> mc.options.keyAttack;
            case 2 -> guard();
            case 3 -> KLHud.DASH;
            case 4 -> KLHud.POWER_A;
            case 5 -> KLHud.POWER_B;
            case 6 -> KLHud.ARMOR[0];
            case 7 -> KLHud.ULTIMATE;
            case 8 -> BreakawayClient.ESCAPE;
            case 9 -> SkillClient.OPEN;
            default -> null;
        };
    }

    static void fit(GuiGraphics g, Minecraft mc, String label, int x, int y, int max, int color, float preferred) {
        float scale = Math.min(preferred, (float) max / Math.max(1, mc.font.width(label)));
        g.pose().pushPose();
        g.pose().translate(x, y + (preferred - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(mc.font, label, 0, 0, color, false);
        g.pose().popPose();
    }

    static void cap(GuiGraphics g, Minecraft mc, KeyMapping binding, int x, int y, int width, int height, int color) {
        String label = key(binding);
        boolean held = binding != null && binding.isDown();
        g.fill(x, y + 1, x + width, y + height, 0xFF625849);
        g.fill(x, y, x + width, y + height - 2, held ? color : 0xFFF6EAD1);
        g.fill(x + 1, y, x + width - 1, y + 1, 0xFFFFF8E8);
        float scale = Math.min(height > 16 ? 1.26F : 1F, (width - 3F) / Math.max(1, mc.font.width(label)));
        g.pose().pushPose();
        g.pose().translate(x + (width - mc.font.width(label) * scale) * .5, y + (height - 2 - 8 * scale) * .5, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(mc.font, label, 0, 0, 0xFF151C28, false);
        g.pose().popPose();
    }

    static void draw(GuiGraphics g, Minecraft mc) {
        if (step == 0 || mc.screen != null) {
            return;
        }
        int hue = step == 9 ? 0xFF84E5CB : 0xFFFFCB76;
        int width = Math.min(306, g.guiWidth() - 18);
        float u = Math.min(1, Math.max(0, (mc.level.getGameTime() - start) / 6F));
        int y = 9 - Math.round(6 * (1 - u) * (1 - u));
        int x = (g.guiWidth() - width) / 2;
        g.pose().pushPose();
        g.pose().translate(x, y, 230);
        g.fill(0, 1, width, 53, 0x8803080F);
        g.fillGradient(1, 0, width - 1, 51, 0xF3212937, 0xE30A101B);
        g.fill(1, 0, 3, 51, hue);
        int left = step > 0 ? 52 : 12;
        if (step > 0) {
            cap(g, mc, action(mc), 11, 19, 34, 22, hue);
        }
        String count = active() ? "   " + step + " / 8" : "";
        fit(g, mc, text("title") + count, 11, 5, width - 130, hue, .83F);
        String toggle = text(step == 9 ? "close" : "skip", key(TOGGLE));
        fit(g, mc, toggle, width - 11 - Math.min(107, Math.round(mc.font.width(toggle) * .8F)), 5, 107, 0xFFD1DAE6, .8F);
        String title = text("heading" + step);
        String hint = text("body" + step, key(TOGGLE));
        if (step > 0 && action(mc).isUnbound()) {
            hint = text("bind");
        }
        fit(g, mc, title, left, 18, width - left - 10, 0xFFFFF4DC, 1.09F);
        fit(g, mc, hint, left, 32, width - left - 10, 0xFFCEE0ED, .91F);
        for (int i = 0; i < 8; i++) {
            g.fill(10 + i * (width - 18) / 8, 46, 8 + (i + 1) * (width - 18) / 8, 48,
                i + 1 < step ? 0xFF81D5C0 : i + 1 == step ? hue : 0xFF414A58);
        }
        g.pose().popPose();
    }
}
