package dev.endlessheavens.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.InteractionHand;

/** A technique scroll, unrolled: the seal on the left, what it teaches on the right. */
public class ScrollScreen extends RollScreen {
    private final Technique technique;
    private final InteractionHand hand;
    private InkButton study, close;

    public ScrollScreen(Technique technique, InteractionHand hand) {
        super(technique.displayName());
        this.technique = technique;
        this.hand = hand;
    }

    private Cultivation cultivation() { return minecraft.player.getData(EndlessHeavens.CULTIVATION); }

    @Override
    protected void init() {
        super.init();
        study = addRenderableWidget(new InkButton(width / 2 - 104, top + H + 18, 100, 18, Component.translatable("screen.endlessheavens.scroll_study"), InkButton.Look.MAIN, () -> {
            Network.send(Network.Action.STUDY, hand.ordinal(), 0);
            onClose();
        }));
        close = addRenderableWidget(new InkButton(width / 2 + 4, top + H + 18, 100, 18, Component.translatable("screen.endlessheavens.scroll_close"), this::onClose));
        update(isOpen());
    }

    @Override
    protected int light() { return technique.light(); }

    @Override
    protected void update(boolean open) {
        study.visible = close.visible = open;
        study.active = problem() == null;
    }

    /** Why it cannot be learned now, or null. */
    private Component problem() {
        Cultivation c = cultivation();
        if (c.knows(technique)) return Component.translatable("message.endlessheavens.technique_known");
        return c.realm().ordinal() < technique.realm().ordinal() ? Component.translatable("message.endlessheavens.technique_realm") : null;
    }

    @Override
    protected void sheet(GuiGraphics g, int light) {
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
        y = text(g, Component.translatable("screen.endlessheavens.technique_cost", Cultivation.count(cultivation().qiCost(technique)), String.format(Locale.ROOT, "%.1f", technique.cooldown / 20F)), x, y, wide, PALE_INK) + 1;
        if (technique.damage > 0) y = text(g, Component.translatable("screen.endlessheavens.technique_damage", String.format(Locale.ROOT, "%.1f", Techniques.playerDamage(cultivation(), technique))), x, y, wide, PALE_INK) + 1;
        y = text(g, Component.translatable("tooltip.endlessheavens.requires", technique.realm().displayName().copy().withColor(PALE_INK & 0xFFFFFF)), x, y, wide, PALE_INK) + 4;
        Component problem = problem();
        if (problem != null) text(g, problem, x, y, wide, RED);
    }

}
