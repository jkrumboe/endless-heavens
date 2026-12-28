package dev.endlessheavens.client.screen;

import dev.endlessheavens.client.SealPainter;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Meridian;
import dev.endlessheavens.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.lwjgl.glfw.GLFW;

/** Opening a channel: Qi is led through it with steady pressure, then three knocks open the gate at its end. The less prepared somebody is, the narrower the way. */
public class MeridianScreen extends Screen implements Ui.Framed {
    private enum Step { LORE, FLOW, GATE, END }
    private static final int W = 330, H = 206, PATH_X = 16, PATH_Y = 30, PATH_W = 244, PATH_H = 132, GAUGE = 282;
    private static final int KNOCKS = 3, KNOCK = 34;
    private final Meridian meridian;
    private final int risk;
    /** Points of the channel, in parts of the picture. */
    private final float[][] path = new float[97][];
    private final float wave;
    private Step step = Step.LORE;
    private int left, top, time, inside, flowing, knocks, knockTime, flash;
    private float pressure, along, along0, tear, knockPoints, lastKnock = -1;
    private boolean held, sent;

    public MeridianScreen(Network.MeridianPayload payload) {
        super(Meridian.ALL[payload.meridian()].gateName());
        meridian = Meridian.ALL[payload.meridian()];
        risk = payload.risk();
        RandomSource random = RandomSource.create(meridian.ordinal() * 977L + 5);
        wave = random.nextFloat() * 6;
        float a = 0.6F + random.nextFloat() * 0.5F, b = 1.6F + random.nextFloat(), phase = random.nextFloat() * 6;
        for (int i = 0; i < path.length; i++) {
            float t = (float) i / (path.length - 1), fade = Math.min(1, Math.min(t, 1 - t) * 6);
            path[i] = new float[] {0.05F + 0.83F * t + 0.05F * fade * Mth.sin(t * 13 + phase), 0.5F + fade * (0.27F * Mth.sin(t * Mth.TWO_PI * a + phase) + 0.13F * Mth.sin(t * Mth.TWO_PI * b + wave))};
        }
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2 + 4;
        if (step != Step.LORE) return;
        addRenderableWidget(new InkButton(left + W / 2 - 122, top + H - 28, 118, 18, Component.translatable("screen.endlessheavens.ritual.begin"), InkButton.Look.MAIN, () -> {
            step = Step.FLOW;
            clearWidgets();
        }));
        addRenderableWidget(new InkButton(left + W / 2 + 4, top + H - 28, 118, 18, Component.translatable("screen.endlessheavens.ritual.wait"), this::onClose));
    }

    private void sound(SoundEvent s, float pitch) { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, pitch)); }

    /** Half of what the channel bears above and below the best pressure. */
    private float room() { return 0.225F - 0.155F * risk / 100; }
    /** The best pressure. It wanders, and rises where the channel is blocked. */
    private float best() {
        float knot = 0;
        for (float k : KNOTS) knot = Math.max(knot, 1 - Math.abs(along - k) * 14);
        return 0.42F + 0.14F * Mth.sin(time * 0.045F + wave) + 0.07F * Mth.sin(time * 0.11F) + 0.2F * Math.max(0, knot);
    }
    private static final float[] KNOTS = {0.3F, 0.58F, 0.86F};

    @Override
    public void tick() {
        time++;
        if (flash > 0) flash--;
        if (step == Step.FLOW) flow();
        else if (step == Step.GATE && ++knockTime > KNOCK + 8) knock();
    }

    private void flow() {
        flowing++;
        pressure = Mth.clamp(pressure + (held ? 0.03F : -0.026F), 0, 1);
        along0 = along;
        float off = pressure - best(), room = room();
        if (Math.abs(off) <= room) {
            inside++;
            along += 0.0052F;
            tear = Math.max(0, tear - 0.0015F);
        } else if (off > 0) { // too much: the channel tears
            along += 0.004F;
            tear += 0.012F + 0.05F * (off - room);
            if (time % 6 == 0) sound(SoundEvents.GLASS_HIT, 0.6F + tear);
        } else if (flowing > 25) along = Math.max(0, along - 0.002F); // too little: it flows back
        if (time % 22 == 0) sound(SoundEvents.WARDEN_HEARTBEAT, 0.8F + 0.5F * pressure);
        if (tear >= 1) finish(0);
        else if (along >= 1) {
            step = Step.GATE;
            sound(SoundEvents.BELL_RESONATE, 0.8F);
        }
    }

    /** How far the ring still is from the gate, 0 is the moment to knock. */
    private float ring(float partial) { return 1 - (knockTime + partial) * (1 + 0.004F * risk + 0.12F * knocks) / KNOCK; }

    private void knock() {
        float miss = Math.abs(ring(0));
        lastKnock = Mth.clamp(1.12F - miss * (4 + 0.03F * risk), 0, 1);
        knockPoints += lastKnock;
        knockTime = 0;
        flash = 10;
        sound(SoundEvents.ANVIL_LAND, 0.6F + 0.5F * lastKnock);
        if (++knocks == KNOCKS) finish(score());
    }

    private int score() {
        float steady = Math.min(1, inside / Math.max(1F, flowing) * 1.2F);
        return Math.round(100 * Mth.clamp(0.55F * steady + 0.45F * knockPoints / KNOCKS - 0.25F * tear, 0, 1));
    }

    private void finish(int score) {
        if (sent) return;
        sent = true;
        step = Step.END;
        Network.send(Network.Action.MINIGAME, score, 0);
        minecraft.setScreen(null);
    }

    /** Before the start nothing has happened yet. Later it counts as losing control. */
    @Override
    public void onClose() { finish(step == Step.LORE ? -1 : 0); }

    private void press() {
        if (held) return;
        held = true;
        if (step == Step.GATE && knockTime > 6) knock();
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key != GLFW.GLFW_KEY_SPACE || step == Step.LORE) return super.keyPressed(key, scan, modifiers);
        press();
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE) held = false;
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (step == Step.LORE) return super.mouseClicked(x, y, button);
        press();
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        held = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderTransparentBackground(g);
        Ui.panel(g, left, top, W, H);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        Ui.plate(g, title, left + W / 2, top - 9);
        if (step == Step.LORE) lore(g, partial);
        else game(g, partial);
    }

    private void lore(GuiGraphics g, float partial) {
        float t = time + partial;
        SealPainter.draw(g, "disc", left + 54, top + 66, 42, 0, 0xFF100A1C);
        SealPainter.draw(g, "veil", left + 54, top + 66, 41, t, 0xC0307890);
        for (int k = 1; k < 5; k++) SealPainter.draw(g, "ring_" + k, left + 54, top + 66, 48, (k % 2 == 0 ? 1 : -1) * t * (0.3F + 0.1F * k), 0xFF8CE8F4);
        SealPainter.draw(g, "core", left + 54, top + 66, 48, 0, 0xFFFFF2D0);
        Ui.paragraph(g, meridian.lore(), left + 106, top + 20, W - 122, Ui.TEXT);
        int y = top + 122;
        Ui.small(g, Component.translatable("screen.endlessheavens.risk"), left + 16, y - 7, Ui.MUTED, false);
        Ui.bar(g, left + 16, y + 1, 78, 7, risk / 100F, riskColor(risk), null);
        Ui.line(g, CultivationLogic.riskName(risk), left + 16, y + 11, 86, riskColor(risk));
        Ui.paragraph(g, Component.translatable("screen.endlessheavens.ritual.how"), left + 106, y - 8, W - 122, Ui.MUTED);
    }

    public static int riskColor(int risk) { return new int[] {0xFF7FD07F, 0xFFD8D070, 0xFFE89A48, 0xFFE0483C}[CultivationLogic.riskLevel(risk)]; }

    private void game(GuiGraphics g, float partial) {
        int x = left + PATH_X, y = top + PATH_Y;
        Ui.inset(g, x, y, PATH_W, PATH_H);
        float head = Mth.clamp(Mth.lerp(partial, along0, along), 0, 1) * (path.length - 1), t = time + partial;
        for (int i = 0; i < path.length; i++) { // the channel, first dark, then full of light
            float px = x + path[i][0] * PATH_W, py = y + path[i][1] * PATH_H;
            SealPainter.draw(g, "disc", px, py, 5.5F, 0, 0xFF241C34);
        }
        for (int i = 0; i <= head && i < path.length; i++) {
            float px = x + path[i][0] * PATH_W, py = y + path[i][1] * PATH_H;
            SealPainter.draw(g, "disc", px, py, 3.4F + 0.6F * Mth.sin(t * 0.3F - i * 0.5F), 0, tear > 0.6F ? 0xFFE86A5A : 0xFF54D4EC);
        }
        for (float k : KNOTS) {
            int i = Math.round(k * (path.length - 1));
            SealPainter.draw(g, "ring_4", x + path[i][0] * PATH_W, y + path[i][1] * PATH_H, 24, t * 2, i <= head ? 0xFFFFD684 : 0xFF8A6CB8);
        }
        float[] last = path[path.length - 1];
        float gx = x + last[0] * PATH_W + 8, gy = y + last[1] * PATH_H;
        boolean gate = step == Step.GATE;
        if (gate) { // the picture comes closer
            gx = x + PATH_W / 2F;
            gy = y + PATH_H / 2F;
            g.fill(x + 1, y + 1, x + PATH_W - 1, y + PATH_H - 1, 0xC00A0614);
        }
        float big = gate ? 52 : 20;
        SealPainter.draw(g, "disc", gx, gy, big * 0.84F, 0, 0xFF100A1C);
        for (int k = 1; k < 5; k++) SealPainter.draw(g, "ring_" + k, gx, gy, big, (k % 2 == 0 ? 1 : -1) * t * 0.8F, knocks > 3 - k || flash > 5 && lastKnock > 0.6F ? SealPainter.GOLD : 0xFF9C7CE0);
        SealPainter.draw(g, "core", gx, gy, big, 0, 0xFFF6E8D0);
        if (gate) {
            float far = ring(partial);
            SealPainter.draw(g, "ring_0", gx, gy, Math.max(4, 46 + 52 * far), 0, Math.abs(far) < 0.12F ? 0xFFBFFFC8 : 0xE0FFFFFF);
            if (flash > 0) g.drawCenteredString(font, Component.translatable("screen.endlessheavens.ritual.knock." + (lastKnock > 0.8F ? 2 : lastKnock > 0.4F ? 1 : 0)), (int) gx, y + 4, lastKnock > 0.8F ? 0xFFD684 : 0xE9E1CF);
        } else {
            int i = Math.round(head);
            SealPainter.draw(g, "disc", x + path[i][0] * PATH_W, y + path[i][1] * PATH_H, 7 + 1.5F * Mth.sin(t * 0.5F), 0, 0xA0FFFFFF);
        }
        gauge(g, y);
        Component help = Component.translatable("screen.endlessheavens.ritual." + (gate ? "help_gate" : "help_flow"));
        Ui.paragraph(g, help, x, y + PATH_H + 6, W - 32, Ui.MUTED);
        Ui.small(g, Component.translatable("screen.endlessheavens.ritual.tear"), x, y - 13, Ui.MUTED, false);
        Ui.bar(g, x + 70, y - 14, PATH_W - 70, 7, tear, 0xFFD03A30, null);
    }

    /** How hard is pushed, and what the channel bears. */
    private void gauge(GuiGraphics g, int y) {
        int x = left + GAUGE, w = 26, h = PATH_H;
        Ui.inset(g, x, y, w, h);
        float best = best(), room = room();
        int lo = y + h - 2 - Math.round((h - 4) * Mth.clamp(best - room, 0, 1)), hi = y + h - 2 - Math.round((h - 4) * Mth.clamp(best + room, 0, 1)), now = y + h - 2 - Math.round((h - 4) * pressure);
        g.fillGradient(x + 2, y + 2, x + w - 2, hi, 0x90C83A2E, 0x50C83A2E);
        g.fill(x + 2, hi, x + w - 2, lo, 0xA05FB760);
        g.fill(x + 2, (hi + lo) / 2, x + w - 2, (hi + lo) / 2 + 1, 0xFFB8F0B0);
        g.fill(x - 3, now - 1, x + w + 3, now + 2, 0xFFF6E8C8);
        Ui.small(g, Component.translatable("screen.endlessheavens.ritual.pressure"), x + w / 2F, y - 9, Ui.MUTED, true);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
