package dev.endlessheavens.dev;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.client.screen.HeavenTitleScreen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

/** The title screen and what can be reached from it, without a world. gradlew runClientShots -Ponly=title */
final class TitleRun {
    private static final List<Runnable> steps = new ArrayList<>();
    private static final List<Integer> waits = new ArrayList<>();
    private static int next, wait;

    private static void step(int after, Runnable what) { steps.add(what); waits.add(after); }
    private static void shot(Minecraft mc, String name) { step(3, () -> Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), m -> { })); }
    private static void check(boolean good, String what) {
        if (good) EndlessHeavens.LOGGER.info("SHOTRUN title ok: {}", what);
        else EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: {}", what);
    }
    private static void click(Minecraft mc, String key) {
        String text = net.minecraft.client.resources.language.I18n.get(key);
        var b = mc.screen.children().stream().filter(c -> c instanceof Button x && x.getMessage().getString().equals(text)).map(c -> (Button) c).findFirst();
        if (b.isEmpty()) { check(false, "no button " + text); return; }
        mc.screen.mouseClicked(b.get().getX() + b.get().getWidth() / 2.0, b.get().getY() + 5, 0);
    }
    /** Presses one button of the title screen, looks at what opens, and goes back. */
    private static void visit(Minecraft mc, String key, String name) {
        Screen[] title = new Screen[1];
        step(30, () -> { title[0] = mc.screen; click(mc, key); });
        shot(mc, name);
        step(10, () -> { check(mc.screen != null && mc.screen != title[0], name + " opens " + (mc.screen == null ? null : mc.screen.getClass().getSimpleName())); mc.screen.onClose(); });
        step(10, () -> { check(mc.screen instanceof HeavenTitleScreen, "back from " + name); if (!(mc.screen instanceof HeavenTitleScreen)) mc.setScreen(new TitleScreen()); });
    }

    static void tick(Minecraft mc) {
        if (steps.isEmpty()) plan(mc);
        if (wait-- > 0) return;
        if (next >= steps.size()) { EndlessHeavens.LOGGER.info("SHOTRUN finished {} steps", next); mc.stop(); wait = Integer.MAX_VALUE; return; }
        wait = waits.get(next);
        try { steps.get(next++).run(); } catch (RuntimeException e) { EndlessHeavens.LOGGER.error("SHOTRUN step {} failed", next, e); }
    }

    private static void plan(Minecraft mc) {
        // A fresh folder first asks about the narrator.
        step(14, () -> { if (!(mc.screen instanceof TitleScreen)) { mc.options.onboardAccessibility = false; mc.setScreen(new TitleScreen()); } });
        if (!HeavenTitleScreen.wanted()) {
            step(10, () -> check(mc.screen.getClass() == TitleScreen.class, "turned off, so Minecraft's own title screen"));
            step(40, () -> { });
            shot(mc, "t9_off");
            return;
        }
        step(14, () -> check(mc.screen instanceof HeavenTitleScreen, "own title screen"));
        shot(mc, "t0_fading");
        step(60, () -> { });
        shot(mc, "t1_title");
        step(5, () -> {
            var c = mc.screen.children();
            for (var a : c) for (var b : c) if (a != b && a instanceof AbstractWidget x && b instanceof AbstractWidget y && x.getX() < y.getX() + y.getWidth() && y.getX() < x.getX() + x.getWidth() && x.getY() < y.getY() + y.getHeight() && y.getY() < x.getY() + x.getHeight())
                check(false, x.getMessage().getString() + " lies on " + y.getMessage().getString());
            check(c.stream().filter(x -> x instanceof Button).count() >= 7, "all buttons are there");
        });
        visit(mc, "menu.singleplayer", "t2_worlds");
        visit(mc, "fml.menu.mods", "t3_mods");
        visit(mc, "menu.options", "t4_options");
        for (int scale : new int[] {1, 2, 3, 4}) {
            step(30, () -> { mc.options.guiScale().set(scale); mc.resizeDisplay(); });
            shot(mc, "t5_scale" + scale);
        }
        step(200, () -> { mc.options.guiScale().set(0); mc.resizeDisplay(); mc.getLanguageManager().setSelected("de_de"); mc.reloadResourcePacks(); });
        step(20, () -> mc.setScreen(new TitleScreen()));
        shot(mc, "t6_german");
        for (int i = 0; i < 4; i++) { step(300, () -> { }); shot(mc, "t7_later" + i); }
    }
}
