package dev.endlessheavens.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.InteractionHand;

/** A technique scroll, unrolled: the seal on the left, what it teaches on the right. */
public class ScrollScreen extends Screen implements Ui.Framed {
    private static final int W = 280, H = 176, ROLLER = 18, UNROLL = 12, INK = 0xFF2E2430, PALE_INK = 0xFF75624E, RED = 0xFFA8281E;
    private final Technique technique;
    private final InteractionHand hand;
    private int left, top, ticks;
    private InkButton study, close;

    public ScrollScreen(Technique technique, InteractionHand hand) {
        super(technique.displayName());
        this.technique = technique;
        this.hand = hand;
    }

    private Cultivation cultivation() { return minecraft.player.getData(EndlessHeavens.CULTIVATION); }

    @Override
    protected void init() {
        if (ticks == 0) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.7F));
        left = (width - W) / 2;
        top = Math.max(16, (height - H - 26) / 2);
        study = addRenderableWidget(new InkButton(width / 2 - 104, top + H + 18, 100, 18, Component.translatable("screen.endlessheavens.scroll_study"), InkButton.Look.MAIN, () -> {
            Network.send(Network.Action.STUDY, hand.ordinal(), 0);
            onClose();
        }));
        close = addRenderableWidget(new InkButton(width / 2 + 4, top + H + 18, 100, 18, Component.translatable("screen.endlessheavens.scroll_close"), this::onClose));
        update();
    }

    private void update() {
        study.visible = close.visible = ticks >= UNROLL;
        study.active = problem() == null;
    }

    /** Why it cannot be learned now, or null. */
    private Component problem() {
        Cultivation c = cultivation();
        if (c.knows(technique)) return Component.translatable("message.endlessheavens.technique_known");
        return c.realm().ordinal() < technique.realm().ordinal() ? Component.translatable("message.endlessheavens.technique_realm") : null;
    }

    @Override
    public void tick() {
        ticks++;
        update();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        float t = Math.min(1, (ticks + partial) / UNROLL), open = 1 - (1 - t) * (1 - t) * (1 - t);
        int half = Math.round(W / 2F * open), middle = width / 2, light = technique.light(), silk = Ui.blend(light, 0xFF302028, 0.45F);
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

    private void sheet(GuiGraphics g, int light) {
        int size = 116, x = left + 14, y = top + (H - size) / 2;
        tint(g, Ui.blend(light, 0xFF281C24, 0.72F), 1);
        RenderSystem.enableBlend();
        g.blit(technique.seal(), x, y, 0, 0, size, size, size, size);
        g.setColor(1, 1, 1, 1);
        x += size + 12;
        y = top + 28;
        int wide = left + W - 18 - x;
        for (FormattedCharSequence line : font.split(technique.displayName().copy().withStyle(s -> s.withBold(true)), wide)) {
            g.drawString(font, line, x, y, INK, false);
            y += 10;
        }
        g.fill(x, y + 1, x + wide, y + 2, 0x80A07E54);
        y = text(g, technique.description(), x, y + 7, wide, INK) + 5;
        y = text(g, Component.translatable("screen.endlessheavens.technique_cost", (int) technique.cost, String.format(Locale.ROOT, "%.1f", technique.cooldown / 20F)), x, y, wide, PALE_INK) + 1;
        if (technique.damage > 0) y = text(g, Component.translatable("screen.endlessheavens.technique_damage", String.format(Locale.ROOT, "%.1f", Techniques.playerDamage(cultivation(), technique))), x, y, wide, PALE_INK) + 1;
        y = text(g, Component.translatable("tooltip.endlessheavens.requires", technique.realm().displayName().copy().withColor(PALE_INK & 0xFFFFFF)), x, y, wide, PALE_INK) + 4;
        Component problem = problem();
        if (problem != null) text(g, problem, x, y, wide, RED);
    }

    private int text(GuiGraphics g, FormattedText text, int x, int y, int wide, int color) {
        for (FormattedCharSequence line : font.split(text, wide)) {
            g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    private static void tint(GuiGraphics g, int color, float alpha) { g.setColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, alpha); }

    @Override
    public boolean isPauseScreen() { return false; }
}
