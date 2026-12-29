package dev.endlessheavens.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.mixin.SpriteIconAccessor;
import dev.endlessheavens.mixin.TitleScreenAccessor;
import java.util.Random;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The first thing anybody sees: evening over the Open City. It is Minecraft's own title screen with another face,
 * so every button is still there, also those that other mods add. Can be turned off in the settings.
 */
public class HeavenTitleScreen extends TitleScreen {
    public static final int SAYINGS = 12;
    private static final ResourceLocation LOGO = EndlessHeavens.id("textures/gui/title/logo.png"), SEAL = EndlessHeavens.id("textures/particle/seal_0.png");
    private static final int LOGO_W = 1024, LOGO_H = 226, PETALS = 34;
    private static final long FADE = 2000;
    private static PanoramaRenderer panorama;
    private static boolean seen;

    private final Logo logo;
    private final boolean fades;
    private final int saying = new Random().nextInt(SAYINGS);
    private long start;

    public static boolean wanted() { return Config.titleScreen(); }

    /** The view behind every menu outside a world. */
    public static void background(GuiGraphics g, int w, int h, float alpha, float partial) {
        if (panorama == null) panorama = new PanoramaRenderer(new CubeMap(EndlessHeavens.id("textures/gui/title/panorama")));
        panorama.render(g, w, h, alpha, partial);
    }

    public static HeavenTitleScreen open() {
        boolean first = !seen;
        seen = true;
        return new HeavenTitleScreen(first, new Logo());
    }

    private HeavenTitleScreen(boolean fades, Logo logo) {
        super(fades, logo);
        this.fades = fades;
        this.logo = logo;
        logo.screen = this;
    }

    @Override
    protected void init() {
        ((TitleScreenAccessor) this).endlessheavens$setSplash(new Saying(Component.translatable("title.endlessheavens.saying." + saying)));
        super.init();
    }

    private float time() { return (Util.getMillis() - start) / 1000F; }
    private float fade(float from, float to) { return fades ? Mth.clamp((time() * 1000 / FADE - from) / (to - from), 0, 1) : 1; }

    @Override
    protected void renderPanorama(GuiGraphics g, float partial) {
        float a = fade(0, 0.5F);
        background(g, width, height, a, partial);
        g.fillGradient(0, 0, width, height / 2, Ui.fade(0xB0120A24, a), Ui.fade(0x06120A24, a));
        g.fillGradient(0, height / 2, width, height, Ui.fade(0x06120A24, a), Ui.fade(0x90120A24, a));
        petals(g, a);
    }

    /** Petals from the trees of the city, always falling, each on its own way. */
    private void petals(GuiGraphics g, float alpha) {
        double much = Config.PARTICLES.get();
        float t = Util.getMillis() % 100_000_000L / 1000F;
        RenderSystem.enableBlend();
        for (int i = 0; i < PETALS * much; i++) {
            float a = (i * 0.618034F) % 1, b = (i * 0.754878F) % 1, near = 0.45F + 0.55F * ((i * 0.569840F) % 1);
            float x = (a * 1.3F + t * 0.012F * (0.6F + near) + 0.03F * Mth.sin(t * 0.7F + i)) % 1.3F * width - 0.15F * width;
            float y = (b * 1.2F + t * 0.028F * near) % 1.2F * height - 0.1F * height;
            float size = 3 + 6 * near, flat = 0.35F + 0.65F * Math.abs(Mth.sin(t * (0.5F + a) + i));
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(i * 47 + t * (12 + 26 * b)));
            g.pose().scale(size / 64F, size / 64F * flat, 1);
            g.setColor(1, 0.74F + 0.1F * a, 0.86F, alpha * (0.35F + 0.5F * near));
            g.blit(EndlessHeavens.id("textures/particle/petal_" + i % 3 + ".png"), -32, -32, 0, 0, 64, 64, 64, 64);
            g.pose().popPose();
        }
        g.setColor(1, 1, 1, 1);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        if (start == 0) start = Util.getMillis();
        // Other mods add their buttons after this screen has made its own, so this looks every time.
        renderables.replaceAll(r -> r instanceof Button b && (b.getClass() == Button.class || b instanceof SpriteIconButton || b instanceof net.neoforged.neoforge.client.gui.widget.ModsButton) ? new Dressed(b, this) : r);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    protected void removeWidget(net.minecraft.client.gui.components.events.GuiEventListener widget) {
        renderables.removeIf(r -> r instanceof Dressed d && d.button == widget);
        super.removeWidget(widget);
    }

    /** A button of Minecraft in the lacquer and gold of this mod. The button itself still does everything but show itself. */
    private record Dressed(Button button, HeavenTitleScreen screen) implements Renderable {
        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
            float alpha = screen.fade(0.5F, 1);
            button.setAlpha(0.02F); // hidden, but it notices the mouse and shows its hint
            button.render(g, mouseX, mouseY, partial);
            button.setAlpha(alpha);
            if (!button.visible) return;
            boolean lit = button.active && (button.isHovered() || button.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard());
            boolean main = button.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents c && c.getKey().equals("menu.singleplayer");
            int x = button.getX(), y = button.getY(), w = button.getWidth(), h = button.getHeight();
            RenderSystem.enableBlend();
            g.setColor(1, 1, 1, alpha);
            Ui.sprite(g, !button.active ? "button_off" : main ? lit ? "button_main_lit" : "button_main" : lit ? "button_lit" : "button", x, y, w, h);
            if (button instanceof SpriteIconButton) {
                SpriteIconAccessor i = (SpriteIconAccessor) button;
                boolean only = button instanceof SpriteIconButton.CenteredIcon;
                g.blitSprite(i.endlessheavens$sprite(), only ? x + (w - i.endlessheavens$width()) / 2 : x + w - i.endlessheavens$width() - 2, y + (h - i.endlessheavens$height()) / 2, i.endlessheavens$width(), i.endlessheavens$height());
                g.setColor(1, 1, 1, 1);
                if (only) return;
            }
            g.setColor(1, 1, 1, 1);
            AbstractWidget.renderScrollingString(g, Minecraft.getInstance().font, button.getMessage(), x + 4, y, x + w - 4, y + h, Ui.fade(!button.active ? 0xFF7C7478 : lit ? 0xFFFFF4D6 : Ui.TEXT, alpha));
        }
    }

    /** The lettering, with a seal that turns slowly behind it. */
    private static final class Logo extends LogoRenderer {
        private HeavenTitleScreen screen;

        Logo() { super(false); }

        /** As large as the room above the buttons allows. */
        private int height() { return (int) Math.min(Math.min(screen.height / 4F + 32 - 24, 110), (screen.width - 24) * (float) LOGO_H / LOGO_W); }
        private int top() { return Math.max(5, (screen.height / 4 + 32 - 14 - height()) / 2); }

        @Override
        public void renderLogo(GuiGraphics g, int w, float alpha, int y) {
            int h = height(), lw = h * LOGO_W / LOGO_H, top = top();
            float t = screen.time(), big = h * 2.1F;
            RenderSystem.enableBlend();
            g.pose().pushPose();
            g.pose().translate(w / 2F, top + h * 0.5F, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(t * 2.5F % 360));
            g.pose().scale(big / 256F, big / 256F, 1);
            g.setColor(1, 0.8F, 0.45F, alpha * (0.15F + 0.04F * Mth.sin(t * 0.8F)));
            g.blit(SEAL, -128, -128, 0, 0, 256, 256, 256, 256);
            g.pose().popPose();
            RenderSystem.setShaderTexture(0, LOGO);
            Minecraft.getInstance().getTextureManager().getTexture(LOGO).setFilter(true, false);
            g.setColor(1, 1, 1, alpha);
            g.blit(LOGO, (w - lw) / 2, top, lw, h, 0, 0, LOGO_W, LOGO_H, LOGO_W, LOGO_H);
            g.setColor(1, 1, 1, 1);
        }
    }

    /** In place of Minecraft's yellow line: something an old master would say. */
    private final class Saying extends SplashRenderer {
        private final Component text;

        Saying(Component text) {
            super(text.getString());
            this.text = text;
        }

        @Override
        public void render(GuiGraphics g, int w, Font font, int color) {
            Ui.small(g, text, w / 2F, logo.top() + logo.height() + 3, (Math.max(8, color >>> 24)) << 24 | 0xF2DDA8, true);
        }
    }
}
