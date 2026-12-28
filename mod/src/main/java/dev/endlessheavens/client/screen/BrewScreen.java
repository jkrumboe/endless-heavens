package dev.endlessheavens.client.screen;

import com.mojang.math.Axis;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.craft.Brewing;
import dev.endlessheavens.craft.Brewing.Phase;
import dev.endlessheavens.craft.Method;
import dev.endlessheavens.network.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** Refining a pill: the open cauldron in the middle, the heat on the left, the ingredients on the right. */
public class BrewScreen extends CraftGameScreen {
    private static final int BREW_W = 132, BREW_H = 82, GAUGE = 146, ROW = 19;
    /** How deep the bowl is, every six pixels from the left. */
    private static final int[] DEPTH = {40, 54, 63, 69, 73, 76, 78, 80, 82, 82, 82, 82, 82, 82, 82, 80, 78, 76, 72, 68, 62, 52, 38};
    public final Brewing brew;
    private int dropped = 100, skimmed = 100, heard;
    private float turn, colorMix;
    private int oldColor = 0x4FB8A8, color = 0x4FB8A8;

    public BrewScreen(Network.CraftPayload game) {
        super(game);
        brew = new Brewing(game.goods(), game.difficulty(), game.secrets(), game.method() == Method.DARING.ordinal(), game.seed());
    }

    private int brewX() { return left + 76; }
    private int brewY() { return top + 66; }

    private static int colorOf(Brewing.Ingredient i) { return i.nature <= -2 ? 0x6F8FE0 : i.nature == -1 ? 0x58B0C8 : i.nature == 0 ? 0x62C08A : i.nature == 1 ? 0xD0A050 : 0xE07848; }

    @Override
    void step() {
        Phase before = brew.phase;
        boolean fire = brew.phase != Phase.CONDENSE && (space || other);
        brew.tick(fire);
        turn += 1.2F + brew.heat * 3;
        colorMix = Math.min(1, colorMix + 0.03F);
        dropped++;
        skimmed++;
        if (brew.time % 14 == 0) sound(SoundEvents.FIRE_AMBIENT, 0.8F + brew.heat * 0.6F, 0.25F + brew.heat * 0.5F);
        if (brew.time % 22 == 0) sound(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 0.9F, 0.2F);
        if (brew.newsAge == 0 && brew.time != heard) hear();
        if (random.nextFloat() < brew.heat) spark(brewX() + random.nextInt(BREW_W), top + 178, (random.nextFloat() - 0.5F) * 0.6F, -0.6F - random.nextFloat() * brew.heat, 0, 14 + random.nextInt(12), 0xFFB050, 1);
        if (before != Phase.CONDENSE && brew.phase == Phase.CONDENSE) sound(SoundEvents.BEACON_ACTIVATE, 1.4F, 0.6F);
    }

    private void hear() {
        heard = brew.time;
        switch (brew.news) {
            case "flare" -> {
                sound(SoundEvents.BLAZE_SHOOT, 1.2F, 0.5F);
                for (int i = 0; i < 24; i++) spark(brewX() + random.nextInt(BREW_W), top + 172, (random.nextFloat() - 0.5F) * 2, -1.5F - random.nextFloat() * 2, 0.05F, 24, 0xFF7038, 2);
            }
            case "impure" -> sound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.6F, 0.8F);
            case "clean" -> sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.8F);
            case "missed" -> sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F, 0.8F);
            default -> { }
        }
    }

    @Override
    boolean isOver() { return brew.phase == Phase.DONE; }
    @Override
    int score() { return brew.score(); }
    @Override
    int extra() { return brew.noticed() | (brew.isPlentiful() ? 16 : 0) | brew.understood() << 8; }

    private void drop(int index) {
        if (!brew.add(index)) return;
        dropped = 0;
        oldColor = Ui.blend(oldColor, color, colorMix) & 0xFFFFFF;
        color = Ui.blend(color, colorOf(brew.ingredients.get(index)), 0.6F) & 0xFFFFFF;
        colorMix = 0;
        boolean good = brew.news.equals("perfect");
        sound(SoundEvents.GENERIC_SPLASH, good ? 1.4F : 0.8F, 0.35F);
        sound(good ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.LAVA_EXTINGUISH, good ? 1.5F : 1.2F, good ? 0.9F : 0.3F);
        for (int i = 0; i < 16; i++) spark(brewX() + BREW_W / 2F + (random.nextFloat() - 0.5F) * 30, brewY() + 4, (random.nextFloat() - 0.5F) * 2.4F, -1 - random.nextFloat() * 1.6F, 0.14F, 18, color, 2);
    }

    @Override
    void press(double mx, double my, boolean byMouse) {
        if (brew.phase == Phase.CONDENSE) {
            if (!brew.close()) return;
            boolean good = brew.news.equals("perfect");
            sound(good ? SoundEvents.BELL_RESONATE : SoundEvents.NOTE_BLOCK_BASS.value(), good ? 1.6F : 0.7F, 0.8F);
            float cx = brewX() + BREW_W / 2F, cy = brewY() + 40;
            for (int i = 0; i < (good ? 40 : 10); i++) {
                float a = random.nextFloat() * Mth.TWO_PI, v = 0.6F + random.nextFloat() * 1.8F;
                spark(cx, cy, Mth.cos(a) * v, Mth.sin(a) * v, 0, 22, good ? 0xFFE08A : 0x9A7060, good ? 2 : 1);
            }
            return;
        }
        if (!byMouse) return;
        for (int i = 0; i < brew.ingredients.size(); i++) if (Ui.over(mx, my, left + 252, top + 42 + i * ROW, 82, ROW - 1)) {
            drop(i);
            return;
        }
        float x = (float) (mx - brewX()) / BREW_W, y = 1 - (float) (my - brewY()) / BREW_H;
        if (!brew.skim(x, y, 0.1F)) return;
        skimmed = 0;
        sound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.3F, 1);
        for (int i = 0; i < 9; i++) spark((float) mx, (float) my, (random.nextFloat() - 0.5F) * 2, (random.nextFloat() - 0.5F) * 2, 0, 12, 0xB090C8, 2);
    }

    /** For the scripted run: a click at this place of the brew. */
    public void skimAt(float x, float y) { press(brewX() + x * BREW_W, brewY() + (1 - y) * BREW_H, true); }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (started && key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_9) {
            drop(key - GLFW.GLFW_KEY_1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    void draw(GuiGraphics g, int mx, int my, float partial) {
        gauge(g, partial);
        cauldron(g, mx, my, partial);
        ingredients(g, mx, my);
        // Purity and balance
        Ui.bar(g, left + 76, top + 16, 132, 9, brew.purity / 100, brew.purity >= 80 ? 0xFF58B87A : brew.purity >= 60 ? 0xFFC8A048 : 0xFFB84A40, null);
        Ui.small(g, text("purity", Math.round(brew.purity)), left + 142, top + 17.5F, 0xFFFFFFFF, true);
        balance(g);
        if (brew.phase == Phase.CONDENSE) condense(g, partial);
        g.pose().pushPose();
        g.pose().translate(0, 0, 240); // in front of the rim
        news(g, brew.news, brew.newsAge, left + 142, top + 80);
        g.pose().popPose();
        Component hint = brew.phase == Phase.CHOOSE ? text("hint.choose") : brew.phase == Phase.DISSOLVE ? text("hint.dissolve") : brew.phase == Phase.CONDENSE ? text("hint.condense") : Component.empty();
        Ui.small(g, hint, left + W / 2F, top + H - 17, Ui.MUTED, true);
    }

    private void gauge(GuiGraphics g, float partial) {
        int x = left + 22, y = top + 38, bottom = y + GAUGE;
        Ui.small(g, text("heat"), x + 12, y - 11, Ui.MUTED, true);
        Ui.inset(g, x, y, 24, GAUGE);
        float v = Mth.lerp(partial, brew.lastHeat, brew.heat);
        int level = bottom - 1 - Math.round((GAUGE - 2) * v);
        g.fillGradient(x + 2, level, x + 22, bottom - 1, Ui.blend(0xFFD87A2A, 0xFFFFE9A0, v), 0xFF8A2A1A);
        if (brew.phase == Phase.DISSOLVE) {
            float z = Mth.lerp(partial, brew.lastZone, brew.zone), half = brew.zoneSize / 2;
            int from = bottom - 1 - Math.round((GAUGE - 2) * Math.min(1, z + half)), to = bottom - 1 - Math.round((GAUGE - 2) * Math.max(0, z - half));
            boolean in = brew.inZone();
            g.fill(x + 1, from, x + 23, to, in ? 0x7070E0A0 : 0x50E8E0C0);
            g.renderOutline(x - 1, from, 26, to - from, in ? 0xFF9FF0B8 : 0xFFE8C878);
        }
        for (Brewing.Ingredient i : brew.ingredients) if (!i.used && knows(i)) { // where they want to be
            int ty = bottom - 1 - Math.round((GAUGE - 2) * i.heat);
            g.fill(x + 24, ty, x + 29, ty + 1, 0xFF000000 | colorOf(i));
            g.pose().pushPose();
            g.pose().translate(x + 29, ty - 4, 0);
            g.pose().scale(0.5F, 0.5F, 1);
            g.renderItem(i.stack, 0, 0);
            g.pose().popPose();
        }
        g.fill(x - 3, level, x + 27, level + 1, 0xFFFFF6D0);
        if (brew.flareIn <= 24) { // a warning before the fire leaps
            boolean blink = (brew.flareIn / 3 & 1) == 0;
            g.drawCenteredString(font, brew.flareWay > 0 ? "\u25b2" : "\u25bc", x + 12, brew.flareWay > 0 ? y + 5 : bottom - 13, blink ? 0xFFFF5030 : 0xFFFFD070);
        }
    }

    private boolean knows(Brewing.Ingredient i) { return minecraft.player.getData(EndlessHeavens.CULTIVATION).artisan.hasTasted(i.stack.getItem()); }

    /** A row of beads: too much yin on the left, too much yang on the right. */
    private void balance(GuiGraphics g) {
        int x = left + 142, y = top + 37, limit = brew.limit();
        Ui.small(g, text("yin"), x - 62, y - 3, 0xFF7FA0F0, true);
        Ui.small(g, text("yang"), x + 62, y - 3, 0xFFF09060, true);
        for (int i = -limit - 1; i <= limit + 1; i++) {
            boolean here = Math.clamp(brew.balance, -limit - 1, limit + 1) == i, bad = Math.abs(i) > limit;
            int r = here ? 5 : 3, c = bad ? here ? 0xFFFF4030 : 0xFF5A2424 : here ? 0xFFFFF0C0 : i < 0 ? 0xFF46588C : i > 0 ? 0xFF8C5838 : 0xFF7A7468;
            int cx = x + i * 13;
            g.fill(cx - r + 1, y - r, cx + r - 1, y + r, c);
            g.fill(cx - r, y - r + 1, cx + r, y + r - 1, c);
        }
    }

    private void cauldron(GuiGraphics g, int mx, int my, float partial) {
        int x = brewX(), y = brewY();
        float t = brew.time + partial;
        for (int i = 0; i < 9; i++) { // the fire below
            float flicker = 0.75F + 0.25F * Mth.sin(t * (0.5F + i * 0.07F) + i * 2);
            int h = Math.round((9 + 26 * brew.heat) * flicker), w = 20, fx = x + 2 + i * 14;
            tint(g, Ui.blend(0xFFE05A20, 0xFFFFE08A, brew.heat * 0.7F), 0.9F);
            Ui.picture(g, "flame", fx, top + 196 - h, w, h);
        }
        g.setColor(1, 1, 1, 1);
        g.enableScissor(x, y - 4, x + BREW_W, y + BREW_H);
        int c = Ui.blend(oldColor, color, colorMix) & 0xFFFFFF;
        for (int i = 0; i < BREW_W; i += 2) {
            int wave = Math.round(Mth.sin(t * 0.12F + i * 0.09F) * 1.6F + Mth.sin(t * 0.07F - i * 0.05F));
            g.fillGradient(x + i, y + 3 + wave, x + i + 2, y + Math.min(BREW_H, Math.round(Mth.lerp(i % 6 / 6F, DEPTH[i / 6], DEPTH[i / 6 + 1])) + 2), Ui.blend(c, 0xFFFFFFFF, 0.25F), Ui.blend(c, 0xFF000000, 0.62F));
            g.fill(x + i, y + 2 + wave, x + i + 2, y + 3 + wave, Ui.blend(c, 0xFFFFFFFF, 0.7F));
        }
        g.pose().pushPose();
        g.pose().translate(x + BREW_W / 2F, y + 44, 0);
        g.pose().scale(1.5F, 0.85F, 1);
        g.pose().mulPose(Axis.ZP.rotationDegrees(turn + partial));
        tint(g, Ui.blend(c, 0xFFFFFFFF, 0.6F), 0.42F);
        Ui.picture(g, "swirl", -44, -44, 88, 88);
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
        if (brew.phase == Phase.DISSOLVE) {
            float done = Math.min(1, brew.progress / brew.needed), fall = Math.min(1, (dropped + partial) / 7F), size = 2.1F - 1.3F * done;
            g.pose().pushPose();
            g.pose().translate(x + BREW_W / 2F + Mth.sin(t * 0.09F) * 6, Mth.lerp(fall * fall, y - 26, y + 40) + Mth.sin(t * 0.13F) * 3, 50);
            g.pose().scale(size, size, 1);
            g.pose().mulPose(Axis.ZP.rotationDegrees(t * 4));
            g.renderItem(brew.current.stack, -8, -8);
            g.pose().popPose();
        }
        g.disableScissor();
        g.pose().pushPose();
        g.pose().translate(0, 0, 210);
        Ui.picture(g, "cauldron_open", left + 52, top + 46, 180, 144);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(0, 0, 220);
        for (Brewing.Bubble b : brew.bubbles) {
            float bx = x + b.drift() * BREW_W, by = y + (1 - b.y) * BREW_H;
            boolean near = (mx - bx) * (mx - bx) + (my - by) * (my - by) < 100;
            int r = near ? 9 : 7;
            Ui.picture(g, "impurity", Math.round(bx) - r, Math.round(by) - r, 2 * r, 2 * r);
        }
        g.pose().popPose();
        if (brew.phase == Phase.DISSOLVE) Ui.bar(g, x + 24, y + BREW_H - 9, BREW_W - 48, 5, brew.progress / brew.needed, 0xFFFFE08A, null);
    }

    private void condense(GuiGraphics g, float partial) {
        float cx = brewX() + BREW_W / 2F, cy = brewY() + 40, size = 58;
        g.pose().pushPose();
        g.pose().translate(0, 0, 230);
        int done = brew.rings - brew.ringsLeft;
        float pill = 5 + 4 * done;
        tint(g, 0xFFE08A, 1);
        Ui.picture(g, "pearl", Math.round(cx - pill), Math.round(cy - pill), Math.round(2 * pill), Math.round(2 * pill));
        g.setColor(1, 1, 1, 1);
        ring(g, cx, cy, Brewing.TARGET * size, 0xFFF6D0, 0.9F);
        if (brew.ring > 0) {
            float r = Mth.lerp(partial, brew.lastRing, brew.ring);
            ring(g, cx, cy, r * size, Math.abs(r - Brewing.TARGET) < 0.06F ? 0x9FF0B8 : brew.difficulty >= 4 ? 0xC890FF : 0xFFC060, 1);
        }
        for (int i = 0; i < brew.rings; i++) g.fill(Math.round(cx) - brew.rings * 5 + i * 10, brewY() + BREW_H - 6, Math.round(cx) - brew.rings * 5 + i * 10 + 7, brewY() + BREW_H - 3, i < done ? 0xFFFFE08A : 0xFF3A3340);
        g.pose().popPose();
    }

    private void ingredients(GuiGraphics g, int mx, int my) {
        int x = left + 252, y = top + 42;
        Ui.small(g, text("ingredients"), x + 41, y - 11, Ui.MUTED, true);
        Component tip = null;
        for (int i = 0; i < brew.ingredients.size(); i++) {
            Brewing.Ingredient in = brew.ingredients.get(i);
            int ry = y + i * ROW;
            boolean over = Ui.over(mx, my, x, ry, 82, ROW - 1), open = brew.phase == Phase.CHOOSE && !in.used;
            Ui.sprite(g, in.used ? "card_off" : over && open ? "card_selected" : open ? "card_lit" : "card", x, ry, 82, ROW - 1);
            if (in.used) tint(g, 0xFFFFFF, 0.35F);
            g.pose().pushPose();
            g.pose().translate(x + 13, ry + 1, 0);
            g.renderItem(in.stack, 0, 0);
            g.pose().popPose();
            g.setColor(1, 1, 1, 1);
            Ui.small(g, Component.literal(String.valueOf(i + 1)), x + 7, ry + 6, in.used ? 0xFF5A5250 : Ui.GOLD, true);
            for (int n = 0; n < Math.max(1, Math.abs(in.nature)); n++) { // how far it leans
                int c = in.used ? 0xFF4A4448 : in.nature < 0 ? 0xFF7FA0F0 : in.nature > 0 ? 0xFFF09060 : 0xFFA8A090;
                g.fill(x + 33 + n * 7, ry + 6, x + 38 + n * 7, ry + 11, c);
            }
            int bx = x + 50;
            g.fill(bx, ry + 7, bx + 27, ry + 10, 0xFF15121A);
            if (knows(in) || in.understood) {
                int hx = bx + Math.round(26 * in.heat);
                g.fillGradient(bx, ry + 7, bx + 27, ry + 10, 0xFF7A3A24, 0xFF4A2420);
                g.fill(hx - 1, ry + 4, hx + 1, ry + 13, in.used ? 0xFF7A7068 : 0xFFFFE08A);
            } else Ui.small(g, Component.literal("?"), bx + 13, ry + 6, 0xFF8A8078, true);
            if (over) tip = Component.empty().append(in.stack.getHoverName()).append(" \u00b7 ").append(text("nature." + (in.nature < 0 ? "yin" : in.nature > 0 ? "yang" : "even"))).append(knows(in) || in.understood ? Component.empty() : Component.literal(" \u00b7 ").append(text("unknown_heat")));
        }
        if (tip != null && started) g.renderTooltip(font, tip, mx, my);
    }
}
