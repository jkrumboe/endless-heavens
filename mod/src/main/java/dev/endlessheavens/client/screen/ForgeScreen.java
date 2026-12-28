package dev.endlessheavens.client.screen;

import com.mojang.math.Axis;
import dev.endlessheavens.craft.Smithing;
import dev.endlessheavens.craft.Smithing.Phase;
import dev.endlessheavens.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/** Forging a blade: the glowing metal on the anvil, the hammer that wanders above it, and the fire behind. */
public class ForgeScreen extends CraftGameScreen {
    private static final int BLADE = 232, GAUGE = 146;
    public final Smithing work;
    private int heard = -1, shake, inFire;
    private float slide, lastSlide;

    public ForgeScreen(Network.CraftPayload game) {
        super(game);
        work = new Smithing(game.shape().stream().mapToInt(i -> i).toArray(), game.difficulty(), game.secrets(), game.seed());
    }

    private int bladeX() { return left + 76; }
    private int bladeY() { return top + 128; }

    /** From dark iron over red and gold to white. */
    static int glow(float heat) {
        int[] c = {0xFF4A4E58, 0xFF5A4648, 0xFF9A3020, 0xFFE0541C, 0xFFFF9A30, 0xFFFFD870, 0xFFFFFFF0};
        float at = Mth.clamp(heat, 0, 0.999F) * (c.length - 1);
        return Ui.blend(c[(int) at], c[(int) at + 1], at - (int) at);
    }

    @Override
    void step() {
        int blows = work.blows;
        Phase before = work.phase;
        work.tick(other, space || mouse);
        if (shake > 0) shake--;
        lastSlide = slide;
        slide += ((other ? 1 : 0) - slide) * 0.3F;
        inFire = other ? inFire + 1 : 0;
        if (work.time % 16 == 0) sound(SoundEvents.FIRE_AMBIENT, other ? 1.2F : 0.8F, other ? 0.9F : 0.3F);
        if (other) for (int i = 0; i < 2; i++) spark(bladeX() + random.nextInt(BLADE), top + 176, (random.nextFloat() - 0.5F), -1.2F - random.nextFloat() * 1.6F, 0, 24, 0xFF9A40, 1 + random.nextInt(2));
        if (work.blows != blows) struck();
        if (before == Phase.FORGE && work.phase == Phase.QUENCH) sound(SoundEvents.ANVIL_PLACE, 1.6F, 0.4F);
        if (work.newsAge == 0 && heard != work.time) {
            heard = work.time;
            if (work.news.equals("sings")) sound(SoundEvents.BELL_RESONATE, 1.8F, 0.8F);
            if (work.news.equals("rune")) sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 1);
            if (work.news.equals("thunder")) sound(SoundEvents.TRIDENT_THUNDER.value(), 1.6F, 0.4F);
        }
        if (work.phase == Phase.DONE && before != Phase.DONE) {
            sound(SoundEvents.LAVA_EXTINGUISH, 0.9F, 1);
            for (int i = 0; i < 70; i++) spark(bladeX() + random.nextInt(BLADE), bladeY() + 18, (random.nextFloat() - 0.5F) * 0.8F, -0.6F - random.nextFloat() * 1.6F, -0.01F, 30 + random.nextInt(20), 0xDDE8EE, 2 + random.nextInt(3));
        }
    }

    private void struck() {
        boolean good = switch (work.news) { case "perfect", "good", "sings", "rune", "thunder", "quench" -> true; default -> false; };
        sound(SoundEvents.ANVIL_LAND, good ? 1.2F + 0.05F * Math.min(8, work.combo) : 0.7F, good ? 0.55F : 0.45F);
        shake = 4;
        float x = bladeX() + (work.lastPosition + work.position) / 2 / work.left.length * BLADE;
        for (int i = 0; i < (good ? 26 : 8); i++) {
            float a = -Mth.PI * random.nextFloat(), v = 1 + random.nextFloat() * 3.4F;
            spark(x, bladeY() + 4, Mth.cos(a) * v, Mth.sin(a) * v * 0.8F, 0.16F, 12 + random.nextInt(14), glow(Math.min(1, work.heat + 0.25F)), 1 + random.nextInt(2));
        }
    }

    @Override
    void press(double mx, double my, boolean byMouse) { }
    @Override
    boolean isOver() { return work.phase == Phase.DONE; }
    @Override
    int score() { return work.score(); }
    @Override
    int extra() { return work.noticed(); }

    @Override
    void draw(GuiGraphics g, int mx, int my, float partial) {
        gauge(g, partial);
        Ui.bar(g, left + 76, top + 16, 150, 9, work.integrity / 100, work.integrity >= 80 ? 0xFF7FA8C8 : work.integrity >= 60 ? 0xFFC8A048 : 0xFFB84A40, null);
        Ui.small(g, text("integrity", Math.round(work.integrity)), left + 151, top + 17.5F, 0xFFFFFFFF, true);
        boolean tired = work.heats > work.allowedHeats();
        Ui.small(g, text("fires", work.heats, work.allowedHeats()), left + 238, top + 13, tired ? Ui.BAD : Ui.MUTED, false);
        Ui.small(g, text("precision", Math.round((work.blows == 0 ? 1 : work.accuracy) * 100)), left + 238, top + 22, Ui.MUTED, false);

        int x = bladeX(), jolt = shake > 0 ? random.nextInt(3) - 1 : 0;
        float in = Mth.lerp(partial, lastSlide, slide), t = work.time + partial;
        g.enableScissor(left + 62, top + 32, left + W - 6, top + H - 22);
        g.fillGradient(left + 62, top + 32, left + W - 6, top + H - 22, 0xFF17121A, Ui.blend(0xFF241418, 0xFF6A2410, 0.35F + 0.65F * in));
        for (int i = 0; i < 13; i++) { // the fire behind, higher while it is fed
            float flicker = 0.7F + 0.3F * Mth.sin(t * (0.4F + i % 4 * 0.09F) + i * 1.7F);
            int h = Math.round((18 + 74 * in) * flicker);
            tint(g, 0xE0581C, 0.35F + 0.4F * in);
            Ui.picture(g, "flame", left + 56 + i * 21, top + H - 24 - h, 34, h);
        }
        g.setColor(1, 1, 1, 1);
        if (work.phase == Phase.FORGE) Ui.picture(g, "anvil", left + 92 + jolt, top + 134, 200, 72);
        else Ui.picture(g, "trough", left + 78, top + 146, 228, 56);
        blade(g, x + jolt, bladeY() + Math.round(-10 * in) + (work.phase == Phase.DONE ? 22 : work.phase == Phase.QUENCH ? -14 : 0), t);
        if (work.phase == Phase.FORGE && in < 0.5F) hammer(g, partial);
        g.disableScissor();
        if (work.combo >= 2) {
            g.pose().pushPose();
            float big = 1 + 0.12F * Math.min(8, work.combo);
            g.pose().translate(left + W - 34, top + 44, 0);
            g.pose().scale(big, big, 1);
            g.drawCenteredString(font, "\u00d7" + work.combo, 0, 0, Ui.blend(0xFFFFD070, 0xFFFF6030, Math.min(1, work.combo / 10F)));
            g.pose().popPose();
        }
        news(g, work.news, work.newsAge, left + 192, top + 44);
        Ui.small(g, text(work.phase == Phase.QUENCH ? "hint.quench" : work.heat < work.coldest ? "hint.fire" : "hint.strike"), left + W / 2F, top + H - 17, Ui.MUTED, true);
    }

    private void gauge(GuiGraphics g, float partial) {
        int x = left + 22, y = top + 38, bottom = y + GAUGE;
        Ui.small(g, text("heat"), x + 12, y - 11, Ui.MUTED, true);
        Ui.inset(g, x, y, 24, GAUGE);
        for (int i = 0; i < GAUGE - 2; i++) g.fill(x + 2, bottom - 2 - i, x + 22, bottom - 1 - i, Ui.blend(glow((float) i / GAUGE), 0xFF000000, 0.45F));
        boolean quench = work.phase != Phase.FORGE;
        float from = quench ? work.water - work.waterSize : work.coldest, to = quench ? work.water + work.waterSize : work.hottest;
        int a = bottom - 1 - Math.round((GAUGE - 2) * to), b = bottom - 1 - Math.round((GAUGE - 2) * from);
        g.fill(x + 2, a, x + 22, b, quench ? 0x9050A0E0 : 0x50A0F0A0);
        g.renderOutline(x - 1, a, 26, b - a, quench ? 0xFF80C8FF : work.isIdeal() ? 0xFF9FF0B8 : 0xFFE8C878);
        int level = bottom - 1 - Math.round((GAUGE - 2) * Math.min(1, Mth.lerp(partial, work.lastHeat, work.heat)));
        g.fill(x - 4, level - 1, x + 28, level + 1, 0xFFFFF6D0);
        g.fill(x - 6, level - 2, x - 3, level + 2, 0xFFFFF6D0);
    }

    /** Every part is as thick as the work that is left on it. */
    private void blade(GuiGraphics g, int x, int y, float t) {
        int n = work.left.length, wide = BLADE / n, c = glow(work.heat), light = Ui.blend(c, 0xFFFFFFFF, 0.35F), dark = Ui.blend(c, 0xFF000000, 0.45F);
        if (work.heat > 0.4F) for (int i = 4; i > 0; i--) g.fill(x - 3 * i, y - 10 - 3 * i, x + BLADE + 3 * i, y + 8 + 3 * i, Ui.fade(c, 0.05F * work.heat));
        g.fill(x - 26, y - 3, x, y + 3, 0xFF4A3424); // the tongs hold it here
        g.fill(x - 26, y - 3, x, y - 2, 0xFF7A5A3C);
        for (int i = 0; i < n; i++) {
            int x1 = x + i * wide, x2 = x1 + wide, h = 5 + Math.min(6, work.left[i]) * 3, last = i == n - 1 ? 1 : 0;
            g.fillGradient(x1, y - h, x2, y + 5, light, c);
            g.fill(x1, y + 4, x2, y + 6, dark);
            g.fill(x1, y - h, x2, y - h + 1, Ui.blend(light, 0xFFFFFFFF, 0.5F));
            if (last == 1) for (int k = 0; k < 8; k++) g.fill(x2 + k, y - Math.max(1, h - k), x2 + k + 1, y + 5 - k / 2, c); // the point
            g.fill(x2 - 1, y - h, x2, y + 5, Ui.fade(dark, 0.5F));
            boolean busy = work.phase == Phase.FORGE;
            if (busy && work.left[i] == 0) g.fill(x1 + wide / 2 - 6, y + 9, x1 + wide / 2 + 6, y + 10, 0xFF9FD87F);
            for (int k = 0; busy && k < work.left[i]; k++) { // one mark for every blow
                int px = x1 + wide / 2 - work.left[i] * 3 + k * 6;
                g.fill(px + 1, y + 9, px + 4, y + 12, 0xFFFFE0A0);
            }
            if (busy) { // the place to hit
                int half = Math.round(work.sweet * wide), m = x1 + wide / 2;
                g.fill(m - half, y - h - 3, m + half, y - h - 2, work.left[i] > 0 ? 0xC0FFE08A : 0x50FF6050);
            }
            if (work.rune == i) {
                float pulse = 0.6F + 0.4F * Mth.sin(t * 0.4F);
                ring(g, x1 + wide / 2F, y - h / 2F, 13 + 3 * pulse, 0x8FE8FF, pulse);
                g.drawCenteredString(font, "\u2726", x1 + wide / 2, y - h / 2 - 5, 0xFFBFF4FF);
            }
        }
    }

    private void hammer(GuiGraphics g, float partial) {
        float at = Mth.lerp(partial, work.lastPosition, work.position) / work.left.length * BLADE + bladeX(), lift = work.struck < 4 ? 0 : 12 + Math.min(Smithing.HEAVY, work.charge) * 1.9F;
        int part = Mth.clamp((int) work.position, 0, work.left.length - 1), h = 5 + Math.min(6, work.left[part]) * 3;
        float y = bladeY() - h - lift;
        g.pose().pushPose();
        g.pose().translate(at, y, 100);
        g.pose().mulPose(Axis.ZP.rotationDegrees(work.struck < 4 ? 0 : 8 + work.charge * 1.5F));
        if (work.charge >= Smithing.HEAVY) tint(g, (work.time / 2 & 1) == 0 ? 0xFFE0A0 : 0xFFFFFF, 1);
        Ui.picture(g, "hammer", -13, -44, 50, 46);
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
        int line = Math.round(at);
        g.fill(line, bladeY() - h - 6, line + 1, bladeY() + 7, 0xB0FFFFFF);
        if (work.charge > 0) {
            g.fill(line - 12, bladeY() + 16, line + 13, bladeY() + 19, 0xFF15121A);
            g.fill(line - 12, bladeY() + 16, line - 12 + Math.min(25, 25 * work.charge / Smithing.HEAVY), bladeY() + 19, work.charge >= Smithing.HEAVY ? 0xFFFFB040 : 0xFFB0A080);
        }
    }
}
