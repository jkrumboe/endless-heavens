package dev.endlessheavens.client.screen;

import dev.endlessheavens.network.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** The beats of the heart while a golden core forms. Controlled with the space bar or the left mouse button. */
public class MinigameScreen extends Screen implements Ui.Framed {
    private static final int W = 230, H = 150, WARMUP = 30, STRIKES = 5;
    private final int difficulty;
    private int time, left, top;
    private boolean pressed, sent;

    private int strikes, lastPoints = -1, flash;
    private float points;

    public MinigameScreen(Network.MinigamePayload payload) {
        super(payload.title());
        difficulty = payload.difficulty();
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
    }

    @Override
    public void tick() {
        time++;
        if (flash > 0) flash--;
    }

    private void sound(net.minecraft.sounds.SoundEvent s, float pitch) { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, pitch)); }

    /** The marker swings faster with every strike. Runs from -1 to 1, with the target at 0. */
    private float marker(float partial) { return Mth.sin((time + partial) * (0.09F + 0.018F * strikes + 0.015F * difficulty)); }

    private void press() {
        if (pressed) return;
        pressed = true;
        if (time < WARMUP || flash > 4) return;
        float miss = Math.abs(marker(minecraft.getTimer().getGameTimeDeltaPartialTick(false)));
        lastPoints = Math.round(100 * Mth.clamp(1.12F - miss * 1.6F, 0, 1));
        points += lastPoints;
        strikes++;
        flash = 10;
        sound(SoundEvents.ANVIL_LAND, 0.8F + lastPoints / 160F);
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
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) { Ui.panel(g, left, top, W, H); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        Ui.plate(g, title, left + W / 2, top - 8);
        timing(g, partial);
        Component help = Component.translatable("screen.endlessheavens.minigame.timing");
        Ui.paragraph(g, help, left + 14, top + 104, W - 28, Ui.MUTED);
    }

    private void timing(GuiGraphics g, float partial) {
        int x = left + 15, y = top + 44, w = W - 30, middle = x + w / 2;
        Ui.inset(g, x, y, w, 26);
        int wide = w * 30 / 100, narrow = w * 8 / 100;
        g.fill(middle - wide / 2, y + 1, middle + wide / 2, y + 25, 0x60C9A24B);
        g.fill(middle - narrow / 2, y + 1, middle + narrow / 2, y + 25, 0xC05FB760);
        int m = middle + Math.round(marker(partial) * (w / 2 - 3));
        g.fill(m - 1, y - 3, m + 2, y + 29, flash > 4 ? 0xFFFFF0C0 : 0xFFE9E1CF);
        for (int i = 0; i < STRIKES; i++) g.fill(left + W / 2 - 32 + i * 14, top + 82, left + W / 2 - 24 + i * 14, top + 90, i < strikes ? Ui.GOLD : 0xFF3A3340);
        if (flash > 0 && lastPoints >= 0) g.drawCenteredString(font, lastPoints + "%", left + W / 2, top + 29, lastPoints > 80 ? 0x9FD87F : 0xE9E1CF);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
