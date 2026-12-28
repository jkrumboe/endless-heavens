package dev.endlessheavens.client.screen;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.endlessheavens.client.SealPainter;
import dev.endlessheavens.network.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** The beats of the heart while a golden core forms. Controlled with the space bar or the left mouse button. */
public class MinigameScreen extends Screen implements Ui.Framed {
    private static final int W = 230, H = 224, CX = W / 2, CY = 96, WARMUP = 30, STRIKES = 5;
    /** Where the ring has to be, and how far it swings to both sides. */
    private static final float GOAL = 44, SWING = 32;
    private final int difficulty;
    private int time, left, top;
    private boolean pressed, sent;

    private int strikes, lastPoints = -1, flash;
    private float points, swing;
    private final int[] beats = new int[STRIKES];

    public MinigameScreen(Network.MinigamePayload payload) {
        super(payload.title());
        difficulty = payload.difficulty();
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2 + 4;
    }

    @Override
    public void tick() {
        time++;
        swing += speed();
        if (flash > 0) flash--;
        if (time % 24 == 1) sound(SoundEvents.WARDEN_HEARTBEAT, 0.8F + 0.08F * strikes);
    }

    private void sound(net.minecraft.sounds.SoundEvent s, float pitch) { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, pitch)); }

    /** The marker swings faster with every strike. Runs from -1 to 1, with the target at 0. */
    private float marker(float partial) { return Mth.sin(swing + partial * speed()); }
    private float speed() { return 0.09F + 0.018F * strikes + 0.015F * difficulty; }

    private void press() {
        if (pressed) return;
        pressed = true;
        if (time < WARMUP || flash > 4) return;
        float miss = Math.abs(marker(minecraft.getTimer().getGameTimeDeltaPartialTick(false)));
        lastPoints = Math.round(100 * Mth.clamp(1.12F - miss * 1.6F, 0, 1));
        points += lastPoints;
        beats[strikes] = lastPoints;
        strikes++;
        flash = 10;
        sound(lastPoints > 80 ? SoundEvents.BELL_RESONATE : SoundEvents.ANVIL_LAND, 0.8F + lastPoints / 160F);
        if (strikes == STRIKES) finish();
    }

    private int score() { return Math.round(points / STRIKES); }

    private void finish() {
        if (sent) return;
        sent = true;
        Network.send(Network.Action.MINIGAME, Math.min(100, score()), 0);
        minecraft.setScreen(null);
    }

    /** Leaving early counts with what was reached so far. */
    @Override
    public void onClose() { finish(); }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key != GLFW.GLFW_KEY_SPACE) return super.keyPressed(key, scan, modifiers);
        press();
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE) pressed = false;
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        press();
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        pressed = false;
        return true;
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
        core(g, partial);
        Ui.paragraph(g, Component.translatable("screen.endlessheavens.minigame.timing"), left + 14, top + H - 34, W - 28, Ui.MUTED);
    }

    /** A core that grows with every good beat, and the ring of Qi that breathes around it. */
    private void core(GuiGraphics g, float partial) {
        float x = left + CX, y = top + CY, t = time + partial, m = marker(partial), good = points / (100F * STRIKES), hit = Math.max(0, flash - partial) / 10F;
        SealPainter.draw(g, "disc", x, y, 84, 0, 0xFF0C0716);
        SealPainter.draw(g, "veil", x, y, 82, t * 0.6F, SealPainter.mix(0x90307890, 0xD0FFC860, good));
        for (int i = 0; i < 5; i++) SealPainter.draw(g, "ring_" + i, x, y, 80, (i % 2 == 0 ? 1 : -1) * t * (0.25F + 0.12F * i), i < strikes ? SealPainter.mix(0xFF6A5A90, SealPainter.GOLD, beats[i] / 100F) : 0x70705C98);
        // Where the ring belongs: gold is good, green is perfect
        band(g, x, y, GOAL - 0.3F * SWING, GOAL + 0.3F * SWING, 0x50E0B050);
        band(g, x, y, GOAL - 0.09F * SWING, GOAL + 0.09F * SWING, 0xB05FB760);
        float size = 13 + 9 * good + Mth.sin(t * 0.26F) + 5 * hit;
        SealPainter.draw(g, "disc", x, y, size * 1.5F, 0, SealPainter.mix(0x5054D4EC, 0x90FFC860, good));
        SealPainter.draw(g, "disc", x, y, size, 0, SealPainter.mix(0xFF54D4EC, 0xFFFFD684, good));
        SealPainter.draw(g, "disc", x, y, size * 0.5F, 0, 0xFFFFFBEA);
        if (hit > 0) band(g, x, y, GOAL + 40 * (1 - hit), GOAL + 40 * (1 - hit) + 3 * hit, SealPainter.color(lastPoints > 80 ? 0xFFE8A0 : 0xC0B0E0, 0.8F * hit));
        float now = GOAL + SWING * m;
        int color = time < WARMUP ? 0x70E9E1CF : Math.abs(m) < 0.09F ? 0xFFC8FFC8 : Math.abs(m) < 0.3F ? 0xFFFFE8A8 : 0xFFE9E1CF;
        band(g, x, y, now - 3, now + 3, color & 0xFFFFFF | (color >>> 26) << 24);
        band(g, x, y, now - 1, now + 1, color);
        for (int i = 0; i < STRIKES; i++) {
            float bx = x + (i - 2) * 18, by = top + H - 45;
            SealPainter.draw(g, "disc", bx, by, 6, 0, 0xFF2A2038);
            if (i < strikes) SealPainter.draw(g, "disc", bx, by, 3 + 2.5F * beats[i] / 100F, 0, beats[i] > 80 ? 0xFF9FD87F : beats[i] > 40 ? 0xFFE8B84F : 0xFFC85A48);
            else if (i == strikes) SealPainter.draw(g, "disc", bx, by, 2.5F + Mth.sin(t * 0.3F), 0, 0xC0E9E1CF);
        }
        if (flash > 0 && lastPoints >= 0) g.drawCenteredString(font, Component.translatable("screen.endlessheavens.ritual.knock." + (lastPoints > 80 ? 2 : lastPoints > 40 ? 1 : 0)), left + W - 38, top + H - 49, lastPoints > 80 ? 0xFFD684 : 0xE9E1CF);
    }

    /** A flat ring from one radius to another. */
    private static void band(GuiGraphics g, float x, float y, float in, float out, int color) {
        VertexConsumer v = g.bufferSource().getBuffer(RenderType.gui());
        var at = g.pose().last().pose();
        for (int i = 0; i < 72; i++) {
            float a = Mth.TWO_PI * i / 72, b = Mth.TWO_PI * (i + 1) / 72;
            v.addVertex(at, x + in * Mth.cos(a), y + in * Mth.sin(a), 0).setColor(color);
            v.addVertex(at, x + in * Mth.cos(b), y + in * Mth.sin(b), 0).setColor(color);
            v.addVertex(at, x + out * Mth.cos(b), y + out * Mth.sin(b), 0).setColor(color);
            v.addVertex(at, x + out * Mth.cos(a), y + out * Mth.sin(a), 0).setColor(color);
        }
        g.flush();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
