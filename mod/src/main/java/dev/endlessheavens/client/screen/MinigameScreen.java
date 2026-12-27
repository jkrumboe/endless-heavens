package dev.endlessheavens.client.screen;

import dev.endlessheavens.craft.Minigame;
import dev.endlessheavens.network.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** Controlled with the space bar or the left mouse button. */
public class MinigameScreen extends Screen {
    private static final int W = 230, H = 150, WARMUP = 30, FLAME_TICKS = 220, STRIKES = 5;
    private final Minigame.Kind kind;
    private final int difficulty;
    private int time, left, top;
    private boolean pressed, sent;

    // Flame: everything from 0 to 1
    private float heat = 0.3F, lastHeat = 0.3F, speed, zone = 0.4F, lastZone = 0.4F, zoneGoal = 0.5F;
    private int inside, counted;
    // Timing
    private int strikes, lastPoints = -1, flash;
    private float points;

    public MinigameScreen(Network.MinigamePayload payload) {
        super(payload.title());
        kind = Minigame.Kind.values()[payload.kind()];
        difficulty = payload.difficulty();
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
    }

    private float zoneSize() { return 0.36F - 0.03F * difficulty; }

    @Override
    public void tick() {
        time++;
        if (flash > 0) flash--;
        if (time < WARMUP || kind == Minigame.Kind.TIMING) return;
        lastHeat = heat;
        lastZone = zone;
        speed = Mth.clamp(speed + (pressed ? 0.004F : -0.004F), -0.035F, 0.035F);
        heat += speed;
        if (heat <= 0 || heat >= 1) {
            heat = Mth.clamp(heat, 0, 1);
            speed = 0;
        }
        if (Math.abs(zone - zoneGoal) < 0.02F) zoneGoal = 0.15F + minecraft.level.random.nextFloat() * 0.7F;
        zone += Mth.clamp(zoneGoal - zone, -0.005F - 0.0012F * difficulty, 0.005F + 0.0012F * difficulty);
        counted++;
        if (Math.abs(heat - zone) <= zoneSize() / 2) inside++;
        if (counted % 12 == 0) sound(SoundEvents.FIRE_AMBIENT, 0.8F + heat);
        if (counted >= FLAME_TICKS) finish();
    }

    private void sound(net.minecraft.sounds.SoundEvent s, float pitch) { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, pitch)); }

    /** The marker swings faster with every strike. Runs from -1 to 1, with the target at 0. */
    private float marker(float partial) { return Mth.sin((time + partial) * (0.09F + 0.018F * strikes + 0.015F * difficulty)); }

    private void press() {
        if (pressed) return;
        pressed = true;
        if (kind != Minigame.Kind.TIMING || time < WARMUP || flash > 4) return;
        float miss = Math.abs(marker(minecraft.getTimer().getGameTimeDeltaPartialTick(false)));
        lastPoints = Math.round(100 * Mth.clamp(1.12F - miss * 1.6F, 0, 1));
        points += lastPoints;
        strikes++;
        flash = 10;
        sound(SoundEvents.ANVIL_LAND, 0.8F + lastPoints / 160F);
        if (strikes == STRIKES) finish();
    }

    private int score() { return kind == Minigame.Kind.TIMING ? Math.round(points / STRIKES) : Math.round(100F * inside / FLAME_TICKS * 1.05F); }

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
        g.drawCenteredString(font, title, left + W / 2, top + 12, Ui.GOLD);
        if (kind == Minigame.Kind.FLAME) flame(g, partial);
        else timing(g, partial);
        Component help = Component.translatable("screen.endlessheavens.minigame." + kind.name().toLowerCase(java.util.Locale.ROOT));
        Ui.paragraph(g, help, left + (kind == Minigame.Kind.FLAME ? 74 : 14), top + (kind == Minigame.Kind.FLAME ? 32 : 104), kind == Minigame.Kind.FLAME ? W - 88 : W - 28, Ui.MUTED);
    }

    private void flame(GuiGraphics g, float partial) {
        int x = left + 24, y = top + 28, h = 106;
        Ui.inset(g, x, y, 34, h);
        float z = Mth.lerp(partial, lastZone, zone), v = Mth.lerp(partial, lastHeat, heat);
        int from = y + h - Math.round(h * Math.min(1, z + zoneSize() / 2)), to = y + h - Math.round(h * Math.max(0, z - zoneSize() / 2));
        boolean good = Math.abs(heat - zone) <= zoneSize() / 2;
        g.fill(x + 1, from, x + 33, to, good ? 0xB05FB760 : 0x805FB760);
        int level = y + h - Math.round(h * v);
        g.fillGradient(x + 11, level, x + 23, y + h - 1, 0xFFFFC04A, 0xFFB03A1E);
        g.fill(x + 6, level - 1, x + 28, level + 1, 0xFFFFF0C0);
        int tx = left + 74;
        Ui.bar(g, tx, top + 92, W - 88, 7, (float) counted / FLAME_TICKS, 0xFF6E5A2E, null);
        g.drawString(font, Component.translatable("screen.endlessheavens.time"), tx, top + 81, Ui.MUTED);
        g.drawString(font, Component.translatable("screen.endlessheavens.purity", counted == 0 ? 0 : Math.min(100, 100 * inside / counted)), tx, top + 110, good ? 0xFF9FD87F : Ui.TEXT);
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
