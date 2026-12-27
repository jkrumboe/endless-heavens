package dev.endlessheavens.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

/** A paper scroll that unrolls from the middle. */
public abstract class RollScreen extends Screen implements Ui.Framed {
    protected static final int W = 280, H = 176, INK = 0xFF2E2430, PALE_INK = 0xFF75624E, RED = 0xFFA8281E;
    private static final int ROLLER = 18, UNROLL = 12;
    protected int left, top;
    private int ticks;

    protected RollScreen(Component title) { super(title); }

    /** The colour of the silk. */
    protected abstract int light();
    /** What is written on the paper. */
    protected abstract void sheet(GuiGraphics g, int light);
    /** Buttons appear when the scroll lies open. */
    protected abstract void update(boolean open);

    @Override
    protected void init() {
        if (ticks == 0) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.7F));
        left = (width - W) / 2;
        top = Math.max(16, (height - H - 26) / 2);
    }

    protected boolean isOpen() { return ticks >= UNROLL; }

    @Override
    public void tick() {
        ticks++;
        update(isOpen());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        float t = Math.min(1, (ticks + partial) / UNROLL), open = 1 - (1 - t) * (1 - t) * (1 - t);
        int half = Math.round(W / 2F * open), middle = width / 2, light = light(), silk = Ui.blend(light, 0xFF302028, 0.45F);
        g.enableScissor(middle - half, 0, middle + half, height);
        tint(g, silk, 1);
        Ui.picture(g, "scroll_silk", left, top, W, 13);
        Ui.picture(g, "scroll_silk", left, top + H - 13, W, 13);
        g.setColor(1, 1, 1, 1);
        Ui.picture(g, "scroll_sheet", left, top, W, H);
        sheet(g, light);
        for (int i = 0; i < 14; i++) { // the paper curls into the rollers
            int shade = Ui.fade(0xFF2A1810, 0.4F * (1 - i / 14F));
            g.fill(middle - half + i, top, middle - half + i + 1, top + H, shade);
            g.fill(middle + half - i - 1, top, middle + half - i, top + H, shade);
        }
        g.disableScissor();
        tint(g, Ui.blend(silk, 0xFFFFFFFF, 0.25F), 1);
        Ui.picture(g, "scroll_roller", middle - half - ROLLER / 2, top - 14, ROLLER, H + 28);
        Ui.picture(g, "scroll_roller", middle + half - ROLLER / 2, top - 14, ROLLER, H + 28);
        g.setColor(1, 1, 1, 1);
    }

    protected int text(GuiGraphics g, FormattedText text, int x, int y, int wide, int color) {
        for (FormattedCharSequence line : font.split(text, wide)) {
            g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    protected static void tint(GuiGraphics g, int color, float alpha) { g.setColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, alpha); }

    @Override
    public boolean isPauseScreen() { return false; }
}
