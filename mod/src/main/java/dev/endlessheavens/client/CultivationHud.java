package dev.endlessheavens.client;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.city.CityLife;
import dev.endlessheavens.city.Job;
import dev.endlessheavens.client.screen.Ui;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.QiDensity;
import dev.endlessheavens.sect.Standing;
import dev.endlessheavens.technique.Technique;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import dev.endlessheavens.story.Saga;
import dev.endlessheavens.story.Task;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Realm name, Qi bar and progress bar in the top left corner. */
final class CultivationHud {
    private static final int X = 6;
    private static final int Y = 6;
    private static final int WIDTH = 110;

    private CultivationHud() {}

    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator() || CeremonyHud.isActive() || mc.screen instanceof Ui.Framed || mc.getDebugOverlay().showDebugScreen()) return;
        Cultivation c = mc.player.getData(EndlessHeavens.CULTIVATION);

        techniques(g, mc, c);
        said(g, mc);
        boolean danger = c.deviation() >= 20;
        Ui.sprite(g, "hud", X - 4, Y - 4, WIDTH + 8, danger ? 62 : 53);
        g.drawString(mc.font, c.title(), X + 1, Y + 1, 0xFFFFFF);
        bar(g, mc, Y + 12, "qi", c.qi() / c.maxQi(), Ui.QI, Component.translatable("hud.endlessheavens.qi", (int) c.qi(), (int) c.maxQi()));
        bar(g, mc, Y + 24, "progress", c.progress() / c.requiredProgress(), Ui.PROGRESS, c.isProgressFull()
                ? Component.translatable("hud.endlessheavens.bottleneck")
                : Component.translatable("hud.endlessheavens.progress", (int) (100 * c.progress() / c.requiredProgress())));
        Ui.picture(g, "icon_density", X, Y + 35, 9, 9);
        Ui.small(g, Component.translatable("hud.endlessheavens.density", Component.translatable("density.endlessheavens." + QiDensity.tier(c.density))), X + 12, Y + 37, Ui.MUTED, false);
        if (danger) { // a red line that fills up as control slips away
            Ui.picture(g, "icon_deviation", X, Y + 45, 9, 9);
            Ui.bar(g, X + 12, Y + 47, WIDTH - 12, 5, c.deviation() / 100, 0xFFD02828, null);
        }
        city(g, mc, c.city, story(g, mc, c.saga, journey(g, mc, c.standing, danger ? 9 : 0)));
    }

    private static final String[] ARROWS = {"\u2191", "\u2197", "\u2192", "\u2198", "\u2193", "\u2199", "\u2190", "\u2196"};

    /** The current mission and the way to the place the player is looking for. */
    private static int journey(GuiGraphics g, Minecraft mc, Standing s, int more) {
        int y = Y + 56 + more;
        if (s.mission != null) {
            note(g, mc, s.mission.describe(true), y, s.mission.isDone() ? 0x9FD87F : 0xD8D0C0);
            y += 11;
        }
        if (s.tracked == null) return y;
        way(g, mc, s.tracked, dev.endlessheavens.world.Settlement.named(s.trackedName), y);
        return y + 11;
    }

    /** What the player has promised, how much time is left, and where to go. */
    private static int story(GuiGraphics g, Minecraft mc, Saga s, int y) {
        for (int i = 0; i < Math.min(3, s.tasks.size()); i++) {
            Task t = s.tasks.get(i);
            int left = t.minutes(mc.level.getGameTime());
            Component text = left < 0 ? t.describe() : Component.empty().append(t.describe()).append(" (").append(Component.translatable("task.endlessheavens.left", left)).append(")");
            note(g, mc, text, y, t.isDone() ? 0x9FD87F : left >= 0 && left < 6 ? 0xE8705F : 0xD8D0C0);
            y += 11;
            if (t.target() == null) continue;
            way(g, mc, t.target(), t.place == null ? t.spot.displayName() : Component.translatable("task.endlessheavens.place"), y);
            y += 11;
        }
        return y;
    }

    /** Work for the people of a city, and the next gate of a race. */
    private static void city(GuiGraphics g, Minecraft mc, CityLife c, int y) {
        if (c.gate != null) {
            way(g, mc, c.gate, Component.translatable("festival.endlessheavens.gate", c.gatesLeft), y);
            return; // nothing else matters now
        }
        for (Job j : c.jobs) {
            int left = j.minutes(mc.level.getGameTime());
            note(g, mc, left < 0 ? j.describe() : Component.empty().append(j.describe()).append(" (").append(Component.translatable("task.endlessheavens.left", left)).append(")"), y, j.isDone() ? 0x9FD87F : left >= 0 && left < 2 ? 0xE8705F : 0xD8D0C0);
            y += 11;
            if (j.target() == null) continue;
            way(g, mc, j.target(), Component.translatable("job.endlessheavens.place." + (j.isDone() || j.type == Job.Type.CHILD && j.found ? "home" : j.type.name().toLowerCase(java.util.Locale.ROOT))), y);
            y += 11;
        }
    }

    /** A line that stays readable in front of name tags. */
    private static void note(GuiGraphics g, Minecraft mc, Component text, int y, int color) {
        g.fill(X, y - 2, X + mc.font.width(text) + 4, y + 9, 0x90100C14);
        g.drawString(mc.font, text, X + 2, y, color);
    }

    private static void way(GuiGraphics g, Minecraft mc, BlockPos to, Component name, int y) {
        double dx = to.getX() - mc.player.getX(), dz = to.getZ() - mc.player.getZ();
        double turn = Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot();
        String arrow = ARROWS[Math.floorMod(Math.round((float) turn / 45), 8)];
        note(g, mc, Component.literal(arrow + " ").append(name).append(" " + (int) Math.sqrt(dx * dx + dz * dz) + " m"), y, 0xC9A24B);
    }

    private static Component said;
    private static long saidAt, saidFor;

    /** Long hints do not fit into the game's single line. They are written in several, and stay long enough to be read. */
    static boolean say(Component text) {
        Minecraft mc = Minecraft.getInstance();
        said = null;
        if (mc.font.width(text) < Math.min(230, mc.getWindow().getGuiScaledWidth() / 2)) return false;
        said = text;
        saidAt = net.minecraft.Util.getMillis();
        saidFor = 2500 + 55L * text.getString().length();
        return true;
    }

    private static void said(GuiGraphics g, Minecraft mc) {
        if (said == null) return;
        long age = net.minecraft.Util.getMillis() - saidAt;
        if (age > saidFor) {
            said = null;
            return;
        }
        int alpha = (int) (255 * Math.min(1, (saidFor - age) / 500F));
        if (alpha < 8) return;
        var lines = mc.font.split(said, Math.min(270, g.guiWidth() - 60));
        int wide = 0;
        for (var l : lines) wide = Math.max(wide, mc.font.width(l));
        int x = g.guiWidth() / 2, y = g.guiHeight() - 66 - 11 * lines.size();
        g.fill(x - wide / 2 - 7, y - 5, x + wide / 2 + 7, y + 11 * lines.size() + 3, alpha * 3 / 4 << 24 | 0x0E0A14);
        g.fill(x - wide / 2 - 7, y - 5, x + wide / 2 + 7, y - 4, alpha << 24 | 0xC9A24B);
        g.fill(x - wide / 2 - 7, y + 11 * lines.size() + 2, x + wide / 2 + 7, y + 11 * lines.size() + 3, alpha << 24 | 0xC9A24B);
        for (var l : lines) {
            g.drawString(mc.font, l, x - mc.font.width(l) / 2, y, alpha << 24 | 0xF4ECD8);
            y += 11;
        }
    }

    /** Technique slots to the right of the hotbar, with their keys and remaining waiting time. */
    private static void techniques(GuiGraphics g, Minecraft mc, Cultivation c) {
        int x = g.guiWidth() - 5 * 20 - 4, y = g.guiHeight() - 24;
        for (int i = 0; i < Technique.SLOTS; i++, x += 20) {
            Ui.sprite(g, i == Technique.MOVEMENT_SLOT ? "card_off" : "card", x, y, 18, 18);
            Technique t = c.slot(i);
            if (t == null) continue;
            Ui.icon(g, t, x + 1, y + 1);
            int left = c.cooldown(t);
            if (left > 0) {
                g.fill(x + 1, y + 1 + 16 - Math.min(16, 16 * left / t.cooldown), x + 17, y + 17, 0xB0101018);
                if (left >= 20) g.drawCenteredString(mc.font, String.valueOf(left / 20 + 1), x + 9, y + 5, 0xFFFFFF);
            } else if (c.qi() < c.qiCost(t)) {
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

    private static void bar(GuiGraphics g, Minecraft mc, int y, String icon, float fraction, int color, Component label) {
        Ui.picture(g, "icon_" + icon, X, y, 10, 10);
        Ui.bar(g, X + 12, y, WIDTH - 12, 10, fraction, color, null);
        Ui.small(g, label, X + 12 + (WIDTH - 12) / 2F, y + 2.5F, 0xFFFFFFFF, true);
    }
}
