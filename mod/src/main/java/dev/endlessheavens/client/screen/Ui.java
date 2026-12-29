package dev.endlessheavens.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.endlessheavens.EndlessHeavens;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/** Shared drawing for the mod's screens: dark lacquer panels with gold edges. The pictures come from tools/gui.py. */
public final class Ui {
    public static final int GOLD = 0xFFE2BE72, DIM_GOLD = 0xFF6E5A2E, TEXT = 0xFFF0E9D8, MUTED = 0xFFA89F8A, GOOD = 0xFF9FD87F, BAD = 0xFFE8705F,
            QI = 0xFF3FA6E0, PROGRESS = 0xFFD2A03A, BODY = 0xFFC8603F, INSIGHT = 0xFFA274DA;
    private static final Map<String, ResourceLocation> SPRITES = new HashMap<>();

    /** Screens that bring their own frame. The HUD steps aside for them. */
    public interface Framed {}

    private Ui() {}

    /** A stretched picture from textures/gui/sprites. */
    public static void sprite(GuiGraphics g, String name, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        g.blitSprite(SPRITES.computeIfAbsent(name, EndlessHeavens::id), x, y, w, h);
    }

    /** A square picture from textures/gui, in its real size on the screen. */
    public static void picture(GuiGraphics g, String name, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        g.blit(SPRITES.computeIfAbsent("textures/gui/" + name + ".png", EndlessHeavens::id), x, y, 0, 0, w, h, w, h);
    }

    /** The picture of a technique, 16 pixels wide. */
    public static void icon(GuiGraphics g, dev.endlessheavens.technique.Technique t, int x, int y) {
        RenderSystem.enableBlend();
        g.blit(t.icon(), x, y, 0, 0, 16, 16, 16, 16);
    }

    /** What a technique has become through practice: plain, bronze, silver, gold. */
    public static final int[] FORMS = {0xFF6A6470, 0xFFC08048, 0xFFD6E2F0, 0xFFFFD25A};
    /** Its picture in the frame it has earned. */
    public static void icon(GuiGraphics g, dev.endlessheavens.technique.Technique t, int form, int x, int y) {
        icon(g, t, x, y);
        if (form <= 0) return;
        int c = FORMS[form];
        g.renderOutline(x - 1, y - 1, 18, 18, form == 1 ? c & 0xFFFFFF | 0xC0000000 : c);
        if (form >= 2) for (int i = 0; i < 4; i++) { // studs in the corners
            int cx = i % 2 == 0 ? x - 1 : x + 15, cy = i < 2 ? y - 1 : y + 15;
            g.fill(cx, cy, cx + 2, cy + 2, 0xFFFFFFFF & c);
        }
        if (form < 3) return;
        long time = System.currentTimeMillis() / 40 % 90; // light runs over the gold
        if (time < 32) g.fill(x + (int) Math.max(0, time - 16), y, x + (int) Math.min(16, time - 13), y + 16, 0x38FFFFFF);
    }

    public static void panel(GuiGraphics g, int x, int y, int w, int h) { sprite(g, "panel", x, y, w, h); }
    public static void inset(GuiGraphics g, int x, int y, int w, int h) { sprite(g, "inset", x, y, w, h); }

    /** A ribbon with a title on it, in the middle of x. */
    public static void plate(GuiGraphics g, Component title, int x, int y) {
        int w = Math.max(90, font().width(title) + 34);
        sprite(g, "plate", x - w / 2, y, w, 18);
        g.drawCenteredString(font(), title, x, y + 5, 0xFFF6E3B4);
    }

    /** A small heading with a line that fades out behind it. */
    public static void heading(GuiGraphics g, Component text, int x, int y, int w) {
        g.drawString(font(), text, x, y, GOLD);
        int from = x + font().width(text) + 5;
        for (int i = from; i < x + w; i += 2) g.fill(i, y + 4, i + 2, y + 5, fade(DIM_GOLD, 1 - (float) (i - from) / Math.max(1, x + w - from)));
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float fraction, int color, Component label) {
        sprite(g, "bar", x, y, w, h);
        int full = Math.round((w - 2) * Math.clamp(fraction, 0F, 1F));
        if (full > 0) {
            g.fillGradient(x + 1, y + 1, x + 1 + full, y + h - 1, blend(color, 0xFFFFFFFF, 0.28F), blend(color, 0xFF000000, 0.25F));
            g.fill(x + full, y + 1, x + 1 + full, y + h - 1, blend(color, 0xFFFFFFFF, 0.6F));
        }
        if (label != null) g.drawCenteredString(font(), label, x + w / 2, y + (h - 8) / 2, 0xFFFFFF);
    }

    /** Draws wrapped text and returns the y below it. */
    public static int paragraph(GuiGraphics g, FormattedText text, int x, int y, int width, int color) {
        for (FormattedCharSequence line : font().split(text, width)) {
            g.drawString(font(), line, x, y, color);
            y += 10;
        }
        return y;
    }

    /** Several lines in small letters. */
    public static int smallParagraph(GuiGraphics g, FormattedText text, int x, int y, int width, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75F, 0.75F, 1);
        int down = 0;
        for (FormattedCharSequence line : font().split(text, (int) (width / 0.75F))) {
            g.drawString(font(), line, 0, down, color);
            down += 10;
        }
        g.pose().popPose();
        return y + Math.round(down * 0.75F);
    }

    /** One line. If it is too long, it is written smaller, and if that does not help, cut off with dots. */
    public static void line(GuiGraphics g, Component text, int x, int y, int width, int color) {
        if (font().width(text) <= width) g.drawString(font(), text, x, y, color);
        else if (font().width(text) * 0.75F <= width) small(g, text, x, y + 1, color, false);
        else g.drawString(font(), net.minecraft.locale.Language.getInstance().getVisualOrder(FormattedText.composite(font().substrByWidth(text, width - 6), FormattedText.of("\u2026"))), x, y, color);
    }

    /** Smaller text for labels and notes. */
    public static void small(GuiGraphics g, Component text, float x, float y, int color, boolean centered) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75F, 0.75F, 1);
        g.drawString(font(), text, centered ? -font().width(text) / 2 : 0, 0, color);
        g.pose().popPose();
    }

    public static boolean over(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    /** The same colour, partly see-through. */
    public static int fade(int color, float alpha) { return Math.max(5, Math.round((color >>> 24) * Math.clamp(alpha, 0F, 1F))) << 24 | color & 0xFFFFFF; }

    public static int blend(int a, int b, float t) {
        int r = 0;
        for (int shift = 0; shift < 24; shift += 8) r |= Math.round((a >> shift & 255) + ((b >> shift & 255) - (a >> shift & 255)) * t) << shift;
        return 0xFF000000 | r;
    }

    public static Font font() { return Minecraft.getInstance().font; }
}
