package dev.endlessheavens.client.screen;

import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Method;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.Recipe;
import dev.endlessheavens.network.Network;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.lwjgl.glfw.GLFW;

/** What both games share: the explanation before, the seal after, sparks, and asking twice before giving up. */
abstract class CraftGameScreen extends Screen implements Ui.Framed {
    static final int W = 344, H = 222;
    private static final int SEAL = 44;
    final Network.CraftPayload game;
    final Craft craft;
    final RandomSource random = RandomSource.create();
    final List<Spark> sparks = new ArrayList<>();
    int left, top;
    boolean started, space, mouse, other;
    private int ended, asked;
    private boolean sent;

    static final class Spark {
        float x, y, lastX, lastY, vx, vy, pull;
        int age, life, color, size;
    }

    CraftGameScreen(Network.CraftPayload game) {
        super(Component.empty());
        this.game = game;
        craft = Craft.values()[game.craft()];
    }

    abstract void step();
    abstract boolean isOver();
    abstract int score();
    abstract int extra();
    abstract void draw(GuiGraphics g, int mx, int my, float partial);
    /** The space bar or the left button goes down. */
    abstract void press(double mx, double my, boolean byMouse);

    static Component text(String key, Object... args) { return Component.translatable("screen.endlessheavens.craft." + key, args); }
    void sound(SoundEvent s, float pitch, float volume) { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, volume)); }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = Math.max(8, (height - H) / 2 + 4);
    }

    @Override
    public void tick() {
        if (asked > 0) asked--;
        sparks.removeIf(s -> {
            s.lastX = s.x;
            s.lastY = s.y;
            s.x += s.vx;
            s.y += s.vy;
            s.vy += s.pull;
            return ++s.age > s.life;
        });
        if (!started) return;
        if (!isOver()) step();
        else if (++ended == 4) sound(quality() == null ? SoundEvents.GENERIC_EXTINGUISH_FIRE : SoundEvents.PLAYER_LEVELUP, quality() == null ? 0.7F : 0.8F + 0.2F * quality().ordinal(), 0.7F);
        else if (ended > SEAL) finish(score(), extra());
    }

    Quality quality() {
        Method m = Method.values()[game.method()];
        return Quality.of(Math.min(score() + (m == Method.DARING ? 4 : 0), m.best));
    }

    private void finish(int score, int extra) {
        if (sent) return;
        sent = true;
        Network.send(Network.Action.MINIGAME, score, extra);
        minecraft.setScreen(null);
    }

    void spark(float x, float y, float vx, float vy, float pull, int life, int color, int size) {
        Spark s = new Spark();
        s.x = s.lastX = x;
        s.y = s.lastY = y;
        s.vx = vx;
        s.vy = vy;
        s.pull = pull;
        s.life = life;
        s.color = color;
        s.size = size;
        sparks.add(s);
    }

    /** Whoever walks away in the middle loses the materials, so it is asked twice. */
    @Override
    public void onClose() {
        if (asked > 0) finish(0, 0);
        else asked = 60;
    }

    @Override
    public void removed() {
        if (!sent && minecraft.player != null && minecraft.getConnection() != null) {
            sent = true;
            Network.send(Network.Action.MINIGAME, 0, 0);
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            if (!space) down(0, 0, false);
            space = true;
            return true;
        }
        if (key == GLFW.GLFW_KEY_F || key == GLFW.GLFW_KEY_LEFT_SHIFT) {
            other = true;
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE) space = false;
        if (key == GLFW.GLFW_KEY_F || key == GLFW.GLFW_KEY_LEFT_SHIFT) other = false;
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 1) other = true;
        else {
            down(x, y, true);
            mouse = true;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 1) other = false;
        else mouse = false;
        return true;
    }

    private void down(double x, double y, boolean byMouse) {
        if (!started) {
            started = true;
            sound(SoundEvents.FLINTANDSTEEL_USE, 1, 0.8F);
        } else if (!isOver()) press(x, y, byMouse);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderTransparentBackground(g);
        Ui.panel(g, left, top, W, H);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        draw(g, mx, my, partial);
        for (Spark s : sparks) {
            int x = Math.round(Mth.lerp(partial, s.lastX, s.x)), y = Math.round(Mth.lerp(partial, s.lastY, s.y));
            g.fill(x, y, x + s.size, y + s.size, Ui.fade(0xFF000000 | s.color, 1 - (float) s.age / s.life));
        }
        Recipe r = Recipe.of(craft, game.recipe(), minecraft.player);
        Ui.plate(g, r == null ? craft.displayName() : r.title(minecraft.player), left + W / 2, top - 8);
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        if (!started) intro(g);
        if (ended > 0) seal(g, partial);
        if (asked > 0) {
            g.fill(left + 40, top + 92, left + W - 40, top + 116, 0xF0201014);
            g.renderOutline(left + 40, top + 92, W - 80, 24, Ui.BAD);
            g.drawCenteredString(font, text("give_up"), left + W / 2, top + 100, Ui.BAD);
        }
        g.pose().popPose();
    }

    private void intro(GuiGraphics g) {
        int x = left + 34, y = top + 28, w = W - 68;
        g.fill(left + 4, top + 4, left + W - 4, top + H - 4, 0xB0100C14);
        Ui.panel(g, x, y, w, 170);
        g.drawCenteredString(font, craft.displayName(), left + W / 2, y + 12, 0xFF000000 | craft.color);
        int ty = y + 28;
        for (int i = 0; i < 4; i++) {
            g.fill(x + 13, ty + 3, x + 16, ty + 6, Ui.GOLD);
            for (var line : font.split(text("help." + craft.id() + "." + i), (int) ((w - 34) / 0.85F))) {
                g.pose().pushPose();
                g.pose().translate(x + 21, ty, 0);
                g.pose().scale(0.85F, 0.85F, 1);
                g.drawString(font, line, 0, 0, Ui.TEXT);
                g.pose().popPose();
                ty += 9;
            }
            ty += 4;
        }
        g.drawCenteredString(font, text("start"), left + W / 2, y + 154, (System.currentTimeMillis() / 500 & 1) == 0 ? Ui.GOLD : 0xFFFFF0C0);
    }

    /** The result is stamped onto the page. */
    private void seal(GuiGraphics g, float partial) {
        float t = Math.min(1, (ended + partial) / 7F), size = Mth.lerp(t * t, 4F, 1.8F);
        Quality q = quality();
        Component name = q == null ? text("failed") : q.displayName();
        int color = q == null ? 0xFFE8505F : 0xFF000000 | q.color;
        g.fill(left + 4, top + 82, left + W - 4, top + 134, Ui.fade(0xE0100C14, t));
        g.fill(left + 4, top + 82, left + W - 4, top + 83, Ui.fade(color, t));
        g.fill(left + 4, top + 133, left + W - 4, top + 134, Ui.fade(color, t));
        g.pose().pushPose();
        g.pose().translate(left + W / 2F, top + 92, 0);
        g.pose().scale(size, size, 1);
        g.drawCenteredString(font, name, 0, 0, Ui.fade(color, t));
        g.pose().popPose();
        if (t >= 1) g.drawCenteredString(font, text("result." + craft.id(), score()), left + W / 2, top + 118, Ui.TEXT);
    }

    /** What just happened, in one line that fades. */
    void news(GuiGraphics g, String news, int age, int x, int y) {
        if (news.isEmpty() || age > 34) return;
        boolean good = switch (news) {
            case "perfect", "good", "clean", "condense", "sings", "rune", "thunder", "quench", "skimmed", "look", "passed", "begin" -> true;
            default -> false;
        };
        Component line = text("news." + craft.id() + "." + news);
        int row = 0;
        for (var part : font.split(line, newsWidth())) g.drawCenteredString(font, part, x, y - Math.min(4, age / 2) + 10 * row++, Ui.fade(good ? 0xFFBFF0A0 : 0xFFFF9A80, (34 - age) / 12F));
    }

    /** How much room there is for the news. */
    int newsWidth() { return 400; }

    static void tint(GuiGraphics g, int color, float alpha) { g.setColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, alpha); }

    /** A ring around a point, as large as it has to be. */
    static void ring(GuiGraphics g, float x, float y, float r, int color, float alpha) {
        tint(g, color, alpha);
        Ui.picture(g, "ring", Math.round(x - r), Math.round(y - r), Math.round(r * 2), Math.round(r * 2));
        g.setColor(1, 1, 1, 1);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
