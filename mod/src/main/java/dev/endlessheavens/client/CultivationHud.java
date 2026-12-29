package dev.endlessheavens.client;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.client.screen.Ui;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.QiDensity;
import dev.endlessheavens.sect.Standing;
import dev.endlessheavens.technique.Technique;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Realm name, Qi bar and progress bar in the top left corner. */
public final class CultivationHud {
    private static final int X = 6;
    private static final int Y = 6;
    private static final int WIDTH = 110;
    /** More tasks than this only show in the list. */
    private static final int MOST = 4;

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
        bar(g, mc, Y + 12, "qi", c.qi() / c.maxQi(), Ui.QI, Component.translatable("hud.endlessheavens.qi", Cultivation.count(c.qi()), Cultivation.count(c.maxQi())));
        bar(g, mc, Y + 24, "progress", c.progress() / c.requiredProgress(), Ui.PROGRESS, c.isProgressFull()
                ? Component.translatable("hud.endlessheavens.bottleneck")
                : Component.translatable("hud.endlessheavens.progress", (int) (100 * c.progress() / c.requiredProgress())));
        Ui.picture(g, "icon_density", X, Y + 35, 9, 9);
        Ui.small(g, Component.translatable("hud.endlessheavens.density", Component.translatable("density.endlessheavens." + QiDensity.tier(c.density))).append(c.presence == dev.endlessheavens.cultivation.Presence.Mode.PLAIN ? Component.empty() : Component.literal(" \u00b7 ").append(Component.translatable("hud.endlessheavens.presence." + c.presence.ordinal()).withColor(c.presence.ordinal() == 1 ? 0xFFC060 : 0x9AA8D0))), X + 12, Y + 37, Ui.MUTED, false);
        if (danger) { // a red line that fills up as control slips away
            Ui.picture(g, "icon_deviation", X, Y + 45, 9, 9);
            Ui.bar(g, X + 12, Y + 47, WIDTH - 12, 5, c.deviation() / 100, 0xFFD02828, null);
        }
        errands(g, mc, c, Y + (danger ? 65 : 56));
    }

    private static final String[] ARROWS = {"\u2191", "\u2197", "\u2192", "\u2198", "\u2193", "\u2199", "\u2190", "\u2196"};

    /** What somebody has asked of the player: how far it is, how much time is left, and where to go. The list of all of them is in the cultivation screen. */
    private static void errands(GuiGraphics g, Minecraft mc, Cultivation c, int y) {
        if (c.city.gate != null) {
            way(g, mc, c.city.gate, Component.translatable("festival.endlessheavens.gate", c.city.gatesLeft), y);
            return; // nothing else matters now
        }
        Standing s = c.standing;
        if (s.waypoint != null && s.waypoint.isIn(mc.level)) {
            way(g, mc, s.waypoint.pos(), s.waypoint.title(), y);
            y += 11;
        }
        if (s.tracked != null && s.mission == null) {
            way(g, mc, s.tracked, dev.endlessheavens.world.Settlement.named(s.trackedName), y);
            y += 11;
        }
        if (!Config.TASK_LIST.get()) return;
        int shown = 0;
        java.util.List<Errand> all = Errand.all(c, mc.level.getGameTime());
        for (Errand e : all) {
            if (y > g.guiHeight() - 60 || shown >= MOST) break;
            shown++;
            Component line = e.isDone() ? e.hint() : e.target() != null ? Component.literal(arrow(mc, e.target()) + " ").append(e.place()).append(" " + distance(mc, e.target()) + " m") : null;
            if (e.isLate() || line == null && e.minutes() >= 0) line = Component.translatable("task.endlessheavens.left", e.minutes()).append(line == null ? Component.empty() : Component.literal(" \u00b7 ").append(line));
            int wide = Math.max(WIDTH, (int) (0.75F * Math.max(mc.font.width(e.title()) + 8 + (e.amount() > 1 ? mc.font.width(e.have() + "/" + e.amount()) : 0), line == null ? 0 : mc.font.width(line))) + 6), high = line == null ? 14 : 22;
            g.fill(X - 2, y - 2, X - 2 + wide, y - 2 + high, 0xA0100C14);
            g.fill(X - 2, y - 2, X - 1, y - 2 + high, e.isDone() ? Ui.GOOD : e.isLate() ? Ui.BAD : Ui.GOLD);
            Ui.small(g, e.title(), X + 1, y, e.isDone() ? Ui.GOOD : Ui.TEXT, false);
            if (e.amount() > 1) {
                Component n = Component.literal(Math.min(e.have(), e.amount()) + "/" + e.amount());
                Ui.small(g, n, X - 4 + wide - 0.75F * mc.font.width(n), y, Ui.MUTED, false);
            }
            g.fill(X + 1, y + 8, X - 4 + wide, y + 10, 0xFF2A2430);
            g.fill(X + 1, y + 8, X + 1 + Math.round((wide - 5) * e.share()), y + 10, e.isDone() ? Ui.GOOD : Ui.PROGRESS);
            if (line != null) Ui.small(g, line, X + 1, y + 12.5F, e.isDone() ? Ui.GOOD : e.isLate() ? Ui.BAD : Ui.GOLD, false);
            y += high + 2;
        }
        if (all.size() > shown) Ui.small(g, Component.translatable("errand.endlessheavens.more", all.size() - shown), X + 1, y, Ui.MUTED, false);
    }

    /** A line that stays readable in front of name tags. */
    private static void note(GuiGraphics g, Minecraft mc, Component text, int y, int color) {
        g.fill(X, y - 2, X + mc.font.width(text) + 4, y + 9, 0x90100C14);
        g.drawString(mc.font, text, X + 2, y, color);
    }

    private static void way(GuiGraphics g, Minecraft mc, BlockPos to, Component name, int y) {
        note(g, mc, Component.literal(arrow(mc, to) + " ").append(name).append(" " + distance(mc, to) + " m"), y, 0xC9A24B);
    }
    public static String arrow(Minecraft mc, BlockPos to) {
        double turn = Math.toDegrees(Math.atan2(mc.player.getX() - to.getX(), to.getZ() - mc.player.getZ())) - mc.player.getYRot();
        return ARROWS[Math.floorMod(Math.round((float) turn / 45), 8)];
    }
    public static int distance(Minecraft mc, BlockPos to) { return (int) Math.hypot(to.getX() - mc.player.getX(), to.getZ() - mc.player.getZ()); }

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
            Ui.icon(g, t, c.form(t), x + 1, y + 1);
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
