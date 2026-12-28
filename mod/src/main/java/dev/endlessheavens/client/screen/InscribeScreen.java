package dev.endlessheavens.client.screen;

import com.mojang.math.Axis;
import dev.endlessheavens.client.SealPainter;
import dev.endlessheavens.craft.Inscribing;
import dev.endlessheavens.craft.Inscribing.Phase;
import dev.endlessheavens.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/** Drawing a figure: the stone plate, the brush, the light that shows the way, and the waves that run through it. */
public class InscribeScreen extends CraftGameScreen {
    private static final int R = 84, INK = 0xFFE8D8FF;
    public final Inscribing work;
    /** Where the hand is, from -1 to 1. Bots move it themselves. */
    public float handX, handY;
    public boolean guided;
    private int glowUp;

    public InscribeScreen(Network.CraftPayload game) {
        super(game);
        work = new Inscribing(game.shape().stream().mapToInt(i -> i).toArray(), game.difficulty(), game.secrets(), game.seed());
    }

    private float middleX() { return left + 114; }
    private float middleY() { return top + 113; }
    private float px(int node) { return middleX() + Inscribing.nodeX(node) * R; }
    private float py(int node) { return middleY() + Inscribing.nodeY(node) * R; }

    private void follow(double mx, double my) {
        if (guided) return;
        handX = (float) (mx - middleX()) / R;
        handY = (float) (my - middleY()) / R;
    }

    @Override
    public void mouseMoved(double mx, double my) { follow(mx, my); }
    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        follow(mx, my);
        return true;
    }

    @Override
    void step() {
        int at = work.at;
        Phase before = work.phase;
        work.tick(space || mouse, handX, handY, other);
        if (glowUp > 0) glowUp--;
        if (work.inking) {
            if (work.time % 5 == 0) sound(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.6F + 0.2F * random.nextFloat(), 0.12F);
            spark(middleX() + work.x * R, middleY() + work.y * R, (random.nextFloat() - 0.5F) * 0.8F, (random.nextFloat() - 0.5F) * 0.8F, 0, 9 + random.nextInt(8), work.pace() == 0 ? 0xC8A8FF : 0xFF8060, 1);
        }
        if (work.at > at && work.at > 0) {
            glowUp = 8;
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F + 0.07F * work.at, 0.9F);
            int node = work.path[work.at];
            for (int i = 0; i < 12; i++) {
                float a = Mth.TWO_PI * i / 12;
                spark(px(node), py(node), Mth.cos(a) * 1.4F, Mth.sin(a) * 1.4F, 0, 12, 0xFFE0A0, 1);
            }
        }
        if (work.newsAge == 0) switch (work.news) {
            case "warning" -> sound(SoundEvents.NOTE_BLOCK_BELL.value(), 0.7F, 0.8F);
            case "wave" -> sound(SoundEvents.BEACON_POWER_SELECT, 0.6F, 0.8F);
            case "burnt", "wrong", "strayed", "spilled" -> {
                sound(SoundEvents.FIRE_EXTINGUISH, 1.4F, 0.5F);
                for (int i = 0; i < 16; i++) spark(middleX() + work.x * R, middleY() + work.y * R, (random.nextFloat() - 0.5F) * 3, (random.nextFloat() - 0.5F) * 3, 0.05F, 16, 0x302040, 2);
            }
            case "look", "look_costly" -> sound(SoundEvents.BOOK_PAGE_TURN, 1, 0.8F);
            default -> { }
        }
        if (work.phase == Phase.DONE && before != Phase.DONE && work.score() > 0) sound(SoundEvents.BEACON_ACTIVATE, 1.4F, 0.8F);
    }

    @Override
    void press(double mx, double my, boolean byMouse) { if (byMouse) follow(mx, my); }
    @Override
    boolean isOver() { return work.phase == Phase.DONE; }
    @Override
    int newsWidth() { return 124; }
    @Override
    int score() { return work.score(); }
    @Override
    int extra() { return work.noticed(); }

    /** A straight stroke of any direction. */
    private static void line(GuiGraphics g, float x0, float y0, float x1, float y1, float width, int color) {
        if (color >>> 24 < 4) return;
        float dx = x1 - x0, dy = y1 - y0, length = Mth.sqrt(dx * dx + dy * dy);
        if (length < 0.05F) return;
        g.pose().pushPose();
        g.pose().translate(x0, y0, 0);
        g.pose().mulPose(Axis.ZP.rotation((float) Mth.atan2(dy, dx)));
        g.pose().scale(length / 16, width / 16, 1);
        g.fill(0, -8, 16, 8, color);
        g.pose().popPose();
    }

    private void light(GuiGraphics g, int a, int b, float from, float to, float alpha) {
        float x0 = Mth.lerp(from, px(a), px(b)), y0 = Mth.lerp(from, py(a), py(b)), x1 = Mth.lerp(to, px(a), px(b)), y1 = Mth.lerp(to, py(a), py(b));
        line(g, x0, y0, x1, y1, 6, SealPainter.color(craft.color, alpha * 0.25F));
        line(g, x0, y0, x1, y1, 2, SealPainter.color(0xE8E0FF, alpha));
    }

    @Override
    void draw(GuiGraphics g, int mx, int my, float partial) {
        follow(mx, my);
        float t = work.time + partial, cx = middleX(), cy = middleY();
        // The plate
        SealPainter.draw(g, "disc", cx, cy, R * 1.24F, 0, 0xFF0A0812);
        SealPainter.draw(g, "disc", cx, cy, R * 1.17F, 0, 0xFF1C1830);
        SealPainter.draw(g, "ring_0", cx, cy, R * 1.2F, t * 0.1F, SealPainter.color(craft.color, 0.35F));
        if (work.isWave() && work.phase == Phase.DRAW) {
            SealPainter.draw(g, "veil", cx, cy, R * 1.16F, t * 6, 0xE0FF6A58);
            SealPainter.draw(g, "ring_1", cx, cy, R * (0.4F + 0.8F * (-work.wave % 12 + partial) / 12), 0, 0xC0FFB090);
        } else if (work.isWarning()) SealPainter.draw(g, "ring_0", cx, cy, R * (1.2F + 0.02F * work.wave), -t * 2, SealPainter.color(0xFF8A60, 0.6F + 0.4F * Mth.sin(t)));

        int[] path = work.path;
        boolean study = work.phase == Phase.STUDY;
        float shown = study ? 1 : work.looking ? 0.8F : Math.max(work.faint, 0);
        for (int i = Math.max(0, study ? 0 : work.at); i < path.length - 1; i++) light(g, path[i], path[i + 1], 0, 1, shown * (study ? 0.35F : 0.7F));
        if (study || work.looking) { // a light runs along it, so that the order can be seen
            int n = path.length - 1, first = study ? 0 : Math.max(0, work.at);
            float at = first + (t * 0.055F) % (n - first + 0.8F);
            for (int i = first; i < n && i < at; i++) light(g, path[i], path[i + 1], 0, Math.min(1, at - i), 1);
        }
        for (int node = 0; node <= 16; node++) {
            float x = px(node), y = py(node);
            SealPainter.draw(g, "disc", x, y, 4.5F, 0, 0xFF463C66);
            SealPainter.draw(g, "disc", x, y, 2.5F, 0, 0xFFB0A4D8);
        }
        // What has been drawn
        float[] last = null;
        for (float[] p : work.ink) {
            if (p != null && last != null) {
                line(g, cx + last[0] * R, cy + last[1] * R, cx + p[0] * R, cy + p[1] * R, 7 * p[2], SealPainter.color(craft.color, 0.22F + 0.05F * glowUp));
                line(g, cx + last[0] * R, cy + last[1] * R, cx + p[0] * R, cy + p[1] * R, 3 * p[2], INK);
            }
            last = p;
        }
        if (work.phase == Phase.DRAW) {
            int here = path[Math.max(0, work.at)];
            float pulse = 0.5F + 0.5F * Mth.sin(t * 0.25F);
            ring(g, px(here), py(here), 8 + 2 * pulse, 0xFFE0A0, 0.6F + 0.4F * pulse);
            if (work.inking && last != null) line(g, cx + last[0] * R, cy + last[1] * R, cx + handX * R, cy + handY * R, 2.5F, INK);
        }
        if (started && work.phase != Phase.DONE) {
            float bx = cx + Mth.clamp(handX, -1.1F, 1.1F) * R, by = cy + Mth.clamp(handY, -1.1F, 1.1F) * R;
            line(g, bx, by, bx + 3, by - 5, 3, 0xFF14101C);
            line(g, bx + 3, by - 5, bx + 6, by - 10, 5, 0xFF3A2C28);
            line(g, bx + 6, by - 10, bx + 18, by - 32, 3, 0xFFB8864A);
            line(g, bx + 6, by - 10, bx + 8, by - 13.5F, 4, 0xFFE8C878);
        }
        side(g, partial, study);
        news(g, work.news, work.newsAge, left + 277, top + 116);
    }

    private void side(GuiGraphics g, float partial, boolean study) {
        int x = left + 224, w = 106, y = top + 26;
        Ui.small(g, text("integrity.arrays", Math.round(work.integrity)), x, y, Ui.MUTED, false);
        Ui.bar(g, x, y + 9, w, 8, work.integrity / 100, work.integrity >= 80 ? 0xFF8F80D8 : work.integrity >= 60 ? 0xFFC8A048 : 0xFFB84A40, null);
        y += 26;
        Ui.small(g, text("lines", work.linesDrawn(), work.linesDrawn() + work.linesLeft()), x, y, Ui.TEXT, false);
        Ui.small(g, text("looks", Math.max(0, work.allowedLooks - work.looks)), x, y + 11, work.looks < work.allowedLooks ? Ui.TEXT : Ui.BAD, false);
        y += 28;
        Ui.small(g, text("pace"), x, y, Ui.MUTED, false);
        // Slow on the left, fast on the right, and the band in which the line stays even
        Ui.inset(g, x, y + 9, w, 10);
        float most = work.fastest * 1.9F;
        int from = Math.round((w - 4) * work.slowest / most), to = Math.round((w - 4) * work.fastest / most);
        g.fill(x + 2 + from, y + 11, x + 2 + to, y + 17, 0xFF3E6A48);
        int at = Math.round((w - 6) * Mth.clamp(work.flow / most, 0, 1));
        g.fill(x + 2 + at, y + 9, x + 4 + at, y + 19, !work.inking ? 0xFF8A8078 : work.pace() == 0 ? 0xFFBFF0A0 : 0xFFFF8060);
        if (study) {
            Ui.small(g, text("study"), x, y + 28, Ui.GOLD, false);
            Ui.bar(g, x, y + 37, w, 5, 1 - (work.time + partial) / work.study, 0xFFE8C05F, null);
        }
        int ty = top + 140;
        String hint = study ? "hint.study" : work.isWave() ? "hint.wave" : work.isWarning() ? "hint.warning" : work.at < 0 ? "hint.first" : work.inking ? "hint.draw" : "hint.go_on";
        for (var l : font.split(text(hint), (int) (w / 0.75F))) {
            g.pose().pushPose();
            g.pose().translate(x, ty, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.drawString(font, l, 0, 0, work.isWave() || work.isWarning() ? 0xFFFFA080 : Ui.MUTED);
            g.pose().popPose();
            ty += 8;
        }
    }
}
