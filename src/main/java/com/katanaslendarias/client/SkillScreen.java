package com.katanaslendarias.client;

import com.katanaslendarias.net.SkillPayloads;
import com.katanaslendarias.skill.SamuraiSkills;
import com.katanaslendarias.skill.SamuraiSkills.Node;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** the samurai's skill tree: four paths side by side, five steps each, learned from the top down */
public class SkillScreen extends Screen {
    private static final String[] PATHS = {"sword", "guard", "speed", "spirit"};
    private static final int[] COLORS = {0xFFE04A3A, 0xFF4A90E0, 0xFF5AD07A, 0xFFB07AFF};
    private final List<Button> buttons = new ArrayList<>();

    public SkillScreen() {
        super(Component.translatable("screen.katanaslendarias.skills"));
    }

    @Override
    protected void init() {
        this.buttons.clear();
        int colW = Math.min(110, (this.width - 40) / 4);
        int left = this.width / 2 - colW * 2;
        int top = Math.max(56, this.height / 2 - 92);
        for (Node n : Node.values()) {
            int x = left + n.path * colW + 4, y = top + n.step() * 34;
            Button b = Button.builder(Component.empty(), btn -> PacketDistributor.sendToServer(new SkillPayloads.Learn(n.ordinal())))
                .bounds(x, y, colW - 8, 22).build();
            this.buttons.add(this.addRenderableWidget(b));
        }
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> this.onClose()).bounds(this.width / 2 - 50, this.height - 28, 100, 20).build());
        refresh();
    }

    void refresh() {
        CompoundTag d = SkillClient.data;
        for (Node n : Node.values()) {
            Button b = this.buttons.get(n.ordinal());
            boolean known = d.getBoolean(n.id());
            boolean can = SamuraiSkills.canLearn(d, n);
            Component name = Component.translatable("skill.katanaslendarias." + n.id());
            b.setMessage(known ? name.copy().withStyle(ChatFormatting.GREEN) : can ? name.copy().withStyle(ChatFormatting.GOLD)
                : name.copy().withStyle(ChatFormatting.DARK_GRAY));
            b.active = can;
            b.setTooltip(Tooltip.create(Component.translatable("skill.katanaslendarias." + n.id() + ".desc").append("\n")
                .append(Component.translatable(known ? "screen.katanaslendarias.skills.known" : "screen.katanaslendarias.skills.cost", n.cost())
                    .withStyle(known ? ChatFormatting.GREEN : ChatFormatting.YELLOW))));
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        CompoundTag d = SkillClient.data;
        int lv = SamuraiSkills.level(d);
        g.drawCenteredString(this.font, this.title.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), this.width / 2, 10, 0xFFFFFFFF);
        Component info = Component.translatable("screen.katanaslendarias.skills.info", lv, d.getInt("xp"),
            lv >= SamuraiSkills.MAX_LEVEL ? "-" : String.valueOf(SamuraiSkills.need(lv)), SamuraiSkills.points(d));
        g.drawCenteredString(this.font, info, this.width / 2, 24, 0xFFE8E0D0);
        int colW = Math.min(110, (this.width - 40) / 4);
        int left = this.width / 2 - colW * 2;
        int top = Math.max(56, this.height / 2 - 92);
        // the xp bar
        int bw = 200, bx = this.width / 2 - bw / 2;
        float frac = lv >= SamuraiSkills.MAX_LEVEL ? 1 : Math.min(1, d.getInt("xp") / (float) SamuraiSkills.need(lv));
        g.fill(bx - 1, 35, bx + bw + 1, 40, 0xFF000000);
        g.fill(bx, 36, bx + Math.round(bw * frac), 39, 0xFFF3BD4C);
        for (int i = 0; i < 4; i++) {
            int x = left + i * colW;
            g.drawCenteredString(this.font, Component.translatable("screen.katanaslendarias.skills." + PATHS[i]), x + colW / 2, top - 14, COLORS[i]);
            g.fill(x + colW / 2 - 1, top + 22, x + colW / 2 + 1, top + 4 * 34, (COLORS[i] & 0x00FFFFFF) | 0x60000000);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fillGradient(0, 0, this.width, this.height, 0xE0120814, 0xE02A0A12);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
