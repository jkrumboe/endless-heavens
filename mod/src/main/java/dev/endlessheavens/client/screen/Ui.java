package dev.endlessheavens.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Shared drawing for the mod's screens: dark lacquer panels with gold edges. */
public final class Ui {
    public static final int GOLD = 0xFFC9A24B, DIM_GOLD = 0xFF6E5A2E, TEXT = 0xFFE9E1CF, MUTED = 0xFF9A927F, QI = 0xFF2F8FD8, BODY = 0xFFC0563B, INSIGHT = 0xFF9A6BD0;
    private static final int INK = 0xF0141218, INK_LIGHT = 0xF0221E28;

    private Ui() {}

    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fillGradient(x, y, x + w, y + h, INK_LIGHT, INK);
        g.renderOutline(x, y, w, h, GOLD);
        g.renderOutline(x + 2, y + 2, w - 4, h - 4, DIM_GOLD);
        for (int cx : new int[] {x, x + w - 5}) for (int cy : new int[] {y, y + h - 5}) g.fill(cx, cy, cx + 5, cy + 5, GOLD);
    }

    public static void inset(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0x70000000);
        g.renderOutline(x, y, w, h, 0xFF3A3340);
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float fraction, int color, Component label) {
        g.fill(x, y, x + w, y + h, 0xFF1A1A22);
        g.fill(x, y, x + Math.round(w * Math.clamp(fraction, 0F, 1F)), y + h, color);
        if (label != null) g.drawCenteredString(font(), label, x + w / 2, y + (h - 8) / 2, 0xFFFFFF);
    }

    /** Draws wrapped text and returns the y below it. */
    public static int paragraph(GuiGraphics g, Component text, int x, int y, int width, int color) {
        for (FormattedCharSequence line : font().split(text, width)) {
            g.drawString(font(), line, x, y, color);
            y += 10;
        }
        return y;
    }

    public static Font font() { return Minecraft.getInstance().font; }
}
