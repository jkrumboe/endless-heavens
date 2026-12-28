package dev.endlessheavens.client.screen;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.client.SealPainter;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.seal.SealRings;
import dev.endlessheavens.seal.Unsealing;
import dev.endlessheavens.seal.Unsealing.News;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** The rings of a seal. All of them have to be turned until their channels form one line. */
public class UnsealScreen extends Screen implements Ui.Framed {
    private static final int W = 340, H = 214, CX = 107, CY = 111, R = 90, SIDE = 214;
    private static final int LINKED = 0xFF9CF0E0, AGAINST = 0xFFFF9C8C;
    private Network.UnsealPayload seal;
    private float[] shown, before;
    private int chosen, left, top, shake, ending = -1, time;

    public UnsealScreen(Network.UnsealPayload seal) {
        super(seal.name());
        this.seal = seal;
        shown = new float[seal.at().size()];
        for (int i = 0; i < shown.length; i++) shown[i] = seal.at().get(i) * 360F / SealRings.STEPS;
        before = shown.clone();
        chosen = shown.length - 1;
    }

    public void update(Network.UnsealPayload news) {
        seal = news;
        switch (News.values()[news.news()]) {
            case BACKLASH -> shake = 14;
            case BROKEN -> {
                ending = 34;
                clearWidgets();
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BEACON_ACTIVATE, 1.5F));
            }
            default -> { }
        }
    }

    private int rings() { return shown.length; }
    /** The picture of a ring: the innermost is the last one. */
    private static int layer(int ring) { return 4 - ring; }
    /** The seal fills its place, no matter how many rings it has. */
    private float whole() { return R / SealPainter.EDGES[layer(rings() - 1)]; }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2 + 4;
        if (ending >= 0) return;
        addRenderableWidget(new InkButton(left + SIDE, top + H - 72, W - SIDE - 12, 18, Component.translatable("screen.endlessheavens.unseal.look", (int) Unsealing.LOOK_COST), InkButton.Look.MAIN, () -> send(Unsealing.LOOK, 0)));
        addRenderableWidget(new InkButton(left + SIDE, top + H - 50, W - SIDE - 12, 18, Component.translatable("screen.endlessheavens.unseal.force"), () -> send(Unsealing.FORCE, 0)));
        addRenderableWidget(new InkButton(left + SIDE, top + H - 28, W - SIDE - 12, 18, Component.translatable("screen.endlessheavens.unseal.leave"), this::onClose));
    }

    private void send(int what, int by) { Network.send(Network.Action.UNSEAL, what, by); }

    private void turn(int ring, int by) {
        if (ring < 0 || ending >= 0) return;
        chosen = ring;
        send(ring, by);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_STONECUTTER_TAKE_RESULT, 0.6F + 0.1F * ring));
    }

    @Override
    public void tick() {
        time++;
        if (shake > 0) shake--;
        for (int i = 0; i < rings(); i++) {
            before[i] = shown[i];
            shown[i] += ending >= 0 ? (i % 2 == 0 ? 1 : -1) * (36 - ending) * 0.5F : Mth.wrapDegrees(seal.at().get(i) * 360F / SealRings.STEPS - shown[i]) * 0.4F;
        }
        if (ending >= 0 && ending-- == 0) minecraft.setScreen(null);
    }

    private int ringAt(double mx, double my) {
        double d = Math.hypot(mx - left - CX, my - top - CY) / whole();
        for (int i = 0; i < rings(); i++) if (d >= SealPainter.EDGES[layer(i) + 1] && d < SealPainter.EDGES[layer(i)]) return i;
        return -1;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int ring = ringAt(x, y);
        if (ring < 0) return super.mouseClicked(x, y, button);
        turn(ring, button == 1 ? -1 : 1);
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        int ring = ringAt(x, y);
        turn(ring < 0 ? chosen : ring, sy > 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        switch (key) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> chosen = Math.min(rings() - 1, chosen + 1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> chosen = Math.max(0, chosen - 1);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> turn(chosen, 1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> turn(chosen, -1);
            default -> { return super.keyPressed(key, scan, modifiers); }
        }
        return true;
    }

    @Override
    public void onClose() {
        if (ending < 0) send(Unsealing.LEAVE, 0);
        super.onClose();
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
        int over = ringAt(mouseX, mouseY);
        if (over >= 0 && ending < 0) chosen = over;
        int link = seal.links().get(chosen), linked = link < 0 ? -1 : link / 2;
        float x = left + CX, y = top + CY, whole = whole(), t = time + partial, out = ending < 0 ? 0 : 1 - (ending - partial) / 34F;
        if (shake > 0) {
            x += Mth.sin(t * 5) * shake * 0.35F;
            y += Mth.cos(t * 7) * shake * 0.25F;
        }
        SealPainter.draw(g, "disc", x, y, R + 5, 0, 0xFF0C0716);
        SealPainter.draw(g, "veil", x, y, R + 4, t * 0.6F, shake > 0 ? 0xC0FF4058 : SealPainter.mix(0xB0602CB0, 0xE0FFD070, out));
        // The place all channels have to point to
        SealPainter.draw(g, "disc", x, y - R - 6, 5 + Mth.sin(t * 0.15F), 0, 0x80FFD684);
        SealPainter.draw(g, "disc", x, y - R - 6, 2.5F, 0, 0xFFFFF2CC);
        for (int i = rings() - 1; i >= 0; i--) {
            boolean up = seal.at().get(i) == 0 || ending >= 0;
            int color = up ? SealPainter.GOLD : 0xFFA070E0;
            if (ending < 0 && i == linked) color = SealPainter.mix(color, link % 2 == 1 ? LINKED : AGAINST, 0.75F);
            if (ending < 0 && i == chosen) color = SealPainter.mix(color, 0xFFFFFFFF, 0.55F + 0.15F * Mth.sin(t * 0.25F));
            if (seal.hint() >= 0 && seal.hint() / 2 == i && ending < 0) color = SealPainter.mix(color, 0xFF7FFF9A, 0.5F + 0.4F * Mth.sin(t * 0.35F));
            float angle = Mth.lerp(partial, before[i], shown[i]);
            if (i == chosen && ending < 0) SealPainter.draw(g, "ring_" + layer(i), x, y, whole * 1.008F, angle, 0x60FFFFFF);
            SealPainter.draw(g, "ring_" + layer(i), x, y, whole * (1 + out * 0.5F * (i + 1) / rings()), angle, SealPainter.mix(color, color & 0xFFFFFF, out * out));
        }
        SealPainter.draw(g, "core", x, y, whole * (1 + out), 0, SealPainter.mix(0xFFF4E4C4, 0x00FFFFFF, out));
        side(g, link, linked);
    }

    private void side(GuiGraphics g, int link, int linked) {
        Cultivation c = minecraft.player.getData(EndlessHeavens.CULTIVATION);
        int x = left + SIDE, w = W - SIDE - 12, y = top + 14;
        Ui.small(g, Component.translatable("screen.endlessheavens.unseal.strain"), x, y, Ui.MUTED, false);
        float strain = (float) seal.strain() / seal.bears();
        Ui.bar(g, x, y + 8, w, 8, strain, strain > 0.7F ? 0xFFD02828 : 0xFFB06CFF, null);
        y += 21;
        Ui.small(g, Component.translatable("screen.endlessheavens.unseal.qi", (int) Math.ceil(Unsealing.turnCost(c, seal.tier()))), x, y, Ui.MUTED, false);
        Ui.bar(g, x, y + 8, w, 8, c.qi() / c.maxQi(), Ui.QI, null);
        y += 24;
        News news = News.values()[seal.news()];
        Component text = seal.hint() >= 0 ? Component.translatable("screen.endlessheavens.unseal.hint." + seal.hint() % 2, seal.hint() / 2 + 1) : Component.translatable("screen.endlessheavens.unseal.news." + news.name().toLowerCase(java.util.Locale.ROOT));
        y = Ui.paragraph(g, text, x, y, w, seal.hint() >= 0 ? Ui.GOOD : news == News.WORKING ? Ui.TEXT : news == News.BROKEN ? Ui.GOLD : Ui.BAD) + 4;
        if (ending >= 0) return;
        Component moves = linked < 0 ? Component.translatable("screen.endlessheavens.unseal.alone", chosen + 1) : Component.translatable("screen.endlessheavens.unseal.linked." + link % 2, chosen + 1, linked + 1);
        Ui.paragraph(g, moves, x, y, w, linked < 0 ? Ui.MUTED : link % 2 == 1 ? LINKED : AGAINST);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
