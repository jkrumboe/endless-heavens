package dev.endlessheavens.client;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.QiDensity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Realm name, Qi bar and progress bar in the top left corner. */
final class CultivationHud {
    private static final int X = 6;
    private static final int Y = 6;
    private static final int WIDTH = 110;

    private CultivationHud() {}

    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator() || mc.getDebugOverlay().showDebugScreen()) return;
        Cultivation c = mc.player.getData(EndlessHeavens.CULTIVATION);

        g.fill(X - 3, Y - 3, X + WIDTH + 3, Y + (c.deviation() >= 20 ? 50 : 46), 0x90000000);
        g.drawString(mc.font, c.title(), X, Y, 0xFFFFFF);
        bar(g, mc, Y + 11, c.qi() / c.maxQi(), 0xFF2F8FD8,
                Component.translatable("hud.endlessheavens.qi", (int) c.qi(), (int) c.maxQi()));
        bar(g, mc, Y + 24, c.progress() / c.requiredProgress(), 0xFFB8862B, c.isProgressFull()
                ? Component.translatable("hud.endlessheavens.bottleneck")
                : Component.translatable("hud.endlessheavens.progress", (int) (100 * c.progress() / c.requiredProgress())));
        g.drawString(mc.font, Component.translatable("hud.endlessheavens.density",
                Component.translatable("density.endlessheavens." + QiDensity.tier(c.density))), X, Y + 36, 0xB8B0A0);
        if (c.deviation() >= 20) { // a red line that fills up as control slips away
            g.fill(X, Y + 46, X + Math.round(WIDTH * c.deviation() / 100), Y + 48, 0xFFD02828);
        }
    }

    private static void bar(GuiGraphics g, Minecraft mc, int y, float fraction, int color, Component label) {
        g.fill(X, y, X + WIDTH, y + 10, 0xFF1A1A22);
        g.fill(X, y, X + Math.round(WIDTH * Math.clamp(fraction, 0F, 1F)), y + 10, color);
        g.drawCenteredString(mc.font, label, X + WIDTH / 2, y + 1, 0xFFFFFF);
    }
}
