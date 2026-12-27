package dev.endlessheavens.client;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.QiDensity;
import dev.endlessheavens.sect.Standing;
import dev.endlessheavens.technique.Technique;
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

        techniques(g, mc, c);
        g.fill(X - 3, Y - 3, X + WIDTH + 3, Y + (c.deviation() >= 20 ? 50 : 46), 0x90000000);
        g.drawString(mc.font, c.title(), X, Y, 0xFFFFFF);
        bar(g, mc, Y + 11, c.qi() / c.maxQi(), 0xFF2F8FD8,
                Component.translatable("hud.endlessheavens.qi", (int) c.qi(), (int) c.maxQi()));
        bar(g, mc, Y + 24, c.progress() / c.requiredProgress(), 0xFFB8862B, c.isProgressFull()
                ? Component.translatable("hud.endlessheavens.bottleneck")
                : Component.translatable("hud.endlessheavens.progress", (int) (100 * c.progress() / c.requiredProgress())));
        g.drawString(mc.font, Component.translatable("hud.endlessheavens.density",
                Component.translatable("density.endlessheavens." + QiDensity.tier(c.density))), X, Y + 36, 0xB8B0A0);
        journey(g, mc, c.standing);
        if (c.deviation() >= 20) { // a red line that fills up as control slips away
            g.fill(X, Y + 46, X + Math.round(WIDTH * c.deviation() / 100), Y + 48, 0xFFD02828);
        }
    }

    private static final String[] ARROWS = {"\u2191", "\u2197", "\u2192", "\u2198", "\u2193", "\u2199", "\u2190", "\u2196"};

    /** The current mission and the way to the place the player is looking for. */
    private static void journey(GuiGraphics g, Minecraft mc, Standing s) {
        int y = Y + 56;
        if (s.mission != null) {
            g.drawString(mc.font, s.mission.describe(true), X, y, s.mission.isDone() ? 0x9FD87F : 0xD8D0C0);
            y += 11;
        }
        if (s.tracked == null) return;
        double dx = s.tracked.getX() - mc.player.getX(), dz = s.tracked.getZ() - mc.player.getZ();
        double turn = Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot();
        String arrow = ARROWS[Math.floorMod(Math.round((float) turn / 45), 8)];
        g.drawString(mc.font, Component.literal(arrow + " ").append(Component.translatable(s.trackedName)).append(" " + (int) Math.sqrt(dx * dx + dz * dz) + " m"), X, y, 0xC9A24B);
    }

    /** Technique slots to the right of the hotbar, with their keys and remaining waiting time. */
    private static void techniques(GuiGraphics g, Minecraft mc, Cultivation c) {
        int x = g.guiWidth() - 5 * 20 - 4, y = g.guiHeight() - 24;
        for (int i = 0; i < Technique.SLOTS; i++, x += 20) {
            g.fill(x, y, x + 18, y + 18, 0x90000000);
            g.renderOutline(x, y, 18, 18, i == Technique.MOVEMENT_SLOT ? 0xFF4F7F8F : 0xFF6E5A2E);
            Technique t = c.slot(i);
            if (t == null) continue;
            g.blit(t.icon(), x + 1, y + 1, 0, 0, 16, 16, 16, 16);
            int left = c.cooldown(t);
            if (left > 0) {
                g.fill(x + 1, y + 1 + 16 - Math.min(16, 16 * left / t.cooldown), x + 17, y + 17, 0xB0101018);
                if (left >= 20) g.drawCenteredString(mc.font, String.valueOf(left / 20 + 1), x + 9, y + 5, 0xFFFFFF);
            } else if (c.qi() < t.cost) {
                g.fill(x + 1, y + 1, x + 17, y + 17, 0x80500010);
            }
            String key = EndlessHeavensClient.shortKey(i);
            g.pose().pushPose();
            g.pose().translate(x + 9, y - 6, 0);
            g.pose().scale(0.6F, 0.6F, 1);
            g.drawCenteredString(mc.font, key, 0, 0, 0xD8D0C0);
            g.pose().popPose();
        }
        if (EndlessHeavensClient.isGuarding()) g.drawCenteredString(mc.font, Component.translatable("hud.endlessheavens.guard"), g.guiWidth() / 2, g.guiHeight() / 2 + 12, 0xC9A24B);
    }

    private static void bar(GuiGraphics g, Minecraft mc, int y, float fraction, int color, Component label) {
        g.fill(X, y, X + WIDTH, y + 10, 0xFF1A1A22);
        g.fill(X, y, X + Math.round(WIDTH * Math.clamp(fraction, 0F, 1F)), y + 10, color);
        g.drawCenteredString(mc.font, label, X + WIDTH / 2, y + 1, 0xFFFFFF);
    }
}
