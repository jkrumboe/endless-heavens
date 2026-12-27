package dev.endlessheavens.client.screen;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Foundation;
import dev.endlessheavens.cultivation.Meridian;
import dev.endlessheavens.cultivation.QiDensity;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.cultivation.Stat;
import dev.endlessheavens.item.ManualItem;
import dev.endlessheavens.network.Network;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** The player's cultivation: overview, meridians and guide. */
public class CultivationScreen extends Screen {
    private enum Tab { OVERVIEW, MERIDIANS, GUIDE }

    private static final int W = 316, H = 208;
    private static Tab tab = Tab.OVERVIEW;
    private Meridian selected;
    private int left, top;
    private int guidePage;
    private InkButton choiceA, choiceB;

    public CultivationScreen() { super(Component.translatable("screen.endlessheavens.title")); }

    /** For screenshots and links from other screens. */
    public static CultivationScreen open(int tabIndex) {
        tab = Tab.values()[tabIndex];
        return new CultivationScreen();
    }

    private static Cultivation data() { return net.minecraft.client.Minecraft.getInstance().player.getData(EndlessHeavens.CULTIVATION); }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2 + 8;
        int tabWidth = W / Tab.values().length;
        for (Tab t : Tab.values()) {
            InkButton button = new InkButton(left + t.ordinal() * tabWidth, top - 18, tabWidth - 2, 16,
                    Component.translatable("screen.endlessheavens.tab." + t.name().toLowerCase(Locale.ROOT)), () -> {
                tab = t;
                rebuildWidgets();
            });
            button.selected = t == tab;
            addRenderableWidget(button);
        }
        choiceA = choiceB = null;
        switch (tab) {
            case OVERVIEW -> addRenderableWidget(new InkButton(left + 10, top + H - 26, 140, 16,
                    Component.translatable("screen.endlessheavens.breakthrough"), () -> {
                Network.send(Network.Action.BREAKTHROUGH, 0, 0);
                if (CultivationLogic.breakthroughProblem(data()) == null) onClose();
            }));
            case MERIDIANS -> {
                choiceA = addRenderableWidget(new InkButton(left + 142, top + 92, 164, 18, Component.empty(), () -> choose(1)));
                choiceB = addRenderableWidget(new InkButton(left + 142, top + 114, 164, 18, Component.empty(), () -> choose(2)));
            }
            case GUIDE -> {
                addRenderableWidget(new InkButton(left + 10, top + H - 26, 60, 16, Component.literal("<"), () -> guidePage = Math.max(0, guidePage - 1)));
                addRenderableWidget(new InkButton(left + W - 70, top + H - 26, 60, 16, Component.literal(">"), () -> guidePage = Math.min(GUIDE_PAGES - 1, guidePage + 1)));
            }
        }
    }

    private void choose(int choice) {
        if (selected != null) Network.send(Network.Action.OPEN_MERIDIAN, selected.ordinal(), choice);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderTransparentBackground(g);
        Ui.panel(g, left, top, W, H);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        Cultivation c = data();
        if (choiceA != null) updateChoices(c);
        super.render(g, mouseX, mouseY, partial);
        switch (tab) {
            case OVERVIEW -> overview(g, c, mouseX, mouseY);
            case MERIDIANS -> meridians(g, c, mouseX, mouseY);
            case GUIDE -> guide(g);
        }
    }

    // --- Overview ---

    private void overview(GuiGraphics g, Cultivation c, int mx, int my) {
        int x = left + 10, y = top + 10;
        g.drawString(font, c.title(), x, y, 0xFFFFFF);
        y += 14;
        y = labelledBar(g, "qi", x, y, c.qi(), c.maxQi(), Ui.QI);
        y = labelledBar(g, "progress", x, y, 100 * c.progress() / c.requiredProgress(), 100, 0xFFB8862B);
        y = labelledBar(g, "body", x, y, c.body(), c.trainingCap(), Ui.BODY);
        y = labelledBar(g, "insight", x, y, c.insight(), c.trainingCap(), Ui.INSIGHT);
        y = labelledBar(g, "deviation", x, y, c.deviation(), 100, c.deviation() >= CultivationLogic.DANGEROUS_DEVIATION ? 0xFFD02828 : 0xFF7A3B3B);
        y += 4;
        String problem = CultivationLogic.breakthroughProblem(c);
        Ui.paragraph(g, Component.translatable("message.endlessheavens." + (problem == null ? "ready" : problem)), x, y, 140,
                problem == null ? Ui.GOLD : Ui.MUTED);

        x = left + 164;
        y = top + 10;
        y = row(g, "root", c.root() == SpiritRoot.NONE ? Component.translatable("screen.endlessheavens.root_unknown") : c.root().displayName(), x, y);
        int manualY = y;
        y = row(g, "manual", c.manual().displayName(), x, y);
        y = row(g, "density", Component.translatable("density.endlessheavens." + QiDensity.tier(c.density)), x, y);
        g.drawString(font, Component.translatable("screen.endlessheavens.foundation"), x, y, Ui.MUTED);
        y += 10;
        if (c.foundations().isEmpty()) {
            g.drawString(font, Component.translatable("screen.endlessheavens.none_yet"), x, y, Ui.TEXT);
            y += 12;
        }
        for (int i = 0; i < c.foundations().size(); i++) {
            Foundation f = c.foundations().get(i);
            MutableComponent line = Component.empty().append(Realm.byIndex(i + 1).displayName()).append(": ").append(f.displayName());
            g.drawString(font, line, x, y, 0xFFFFFF);
            y += 10;
        }
        y += 4;
        for (Stat stat : Stat.values()) {
            double amount = c.stat(stat);
            if (Math.abs(amount) < 0.005 || y > top + H - 16) continue;
            g.drawString(font, stat.of(amount).text(), x, y, 0xFFFFFF);
            y += 10;
        }
        if (mx >= left + 164 && my >= manualY && my < manualY + 20 && mx < left + W) {
            List<Component> lines = new ArrayList<>(List.of(c.manual().displayName()));
            ManualItem.describe(c.manual(), lines);
            g.renderComponentTooltip(font, lines, mx, my);
        }
        int hovered = (my - (top + 24)) / 21;
        String[] names = {"qi", "progress", "body", "insight", "deviation"};
        if (mx >= left + 10 && mx < left + 150 && my >= top + 24 && hovered < names.length) {
            g.renderTooltip(font, font.split(Component.translatable("screen.endlessheavens.help." + names[hovered]), 180), mx, my);
        }
    }

    private int labelledBar(GuiGraphics g, String name, int x, int y, float value, float max, int color) {
        g.drawString(font, Component.translatable("screen.endlessheavens." + name), x, y, Ui.MUTED);
        String text = name.equals("progress") ? (int) value + "%" : (int) value + " / " + (int) max;
        g.drawString(font, text, x + 140 - font.width(text), y, Ui.TEXT);
        Ui.bar(g, x, y + 10, 140, 5, value / max, color, null);
        return y + 21;
    }

    private int row(GuiGraphics g, String label, Component value, int x, int y) {
        g.drawString(font, Component.translatable("screen.endlessheavens." + label), x, y, Ui.MUTED);
        g.drawString(font, value, x, y + 10, Ui.TEXT);
        return y + 23;
    }

    // --- Meridians ---

    private int nodeX(Meridian m) { return left + 16 + m.x * 11 / 10; }
    private int nodeY(Meridian m) { return top + 16 + m.y * 11 / 10; }

    private void meridians(GuiGraphics g, Cultivation c, int mx, int my) {
        Ui.inset(g, left + 8, top + 8, 126, H - 16);
        int bx = left + 16, by = top + 16;
        body(g, bx, by);
        Meridian[][] paths = {{Meridian.CROWN, Meridian.THROAT, Meridian.HEART, Meridian.SPLEEN, Meridian.DANTIAN, Meridian.KIDNEY},
                {Meridian.THROAT, Meridian.LUNG, Meridian.LIVER, Meridian.DANTIAN}, {Meridian.THROAT, Meridian.RIGHT_ARM},
                {Meridian.THROAT, Meridian.LEFT_ARM}, {Meridian.KIDNEY, Meridian.RIGHT_LEG}, {Meridian.KIDNEY, Meridian.LEFT_LEG}};
        for (Meridian[] path : paths) {
            for (int i = 1; i < path.length; i++) {
                boolean lit = c.meridian(path[i - 1]) != 0 && c.meridian(path[i]) != 0;
                line(g, nodeX(path[i - 1]), nodeY(path[i - 1]), nodeX(path[i]), nodeY(path[i]), lit ? 0xFF4FD8E8 : 0xFF4A4452);
            }
        }
        long time = System.currentTimeMillis();
        for (Meridian m : Meridian.ALL) {
            int x = nodeX(m), y = nodeY(m), choice = c.meridian(m);
            if (m == selected) g.fill(x - 5, y - 5, x + 6, y + 6, Ui.GOLD);
            int pulse = (int) (60 + 40 * Math.sin(time / 400.0 + m.ordinal()));
            if (choice != 0) g.fill(x - 4, y - 4, x + 5, y + 5, pulse << 24 | 0x4FD8E8);
            g.fill(x - 3, y - 3, x + 4, y + 4, 0xFF0C0A10);
            g.fill(x - 2, y - 2, x + 3, y + 3, choice == 0 ? 0xFF5A5462 : choice == 1 ? 0xFF4FD8E8 : 0xFFE8B84F);
        }

        int x = left + 142, y = top + 12;
        g.drawString(font, Component.translatable("screen.endlessheavens.opened", c.openMeridians(), Meridian.ALL.length), x, y, Ui.GOLD);
        y += 14;
        if (c.realm() == Realm.BODY_TEMPERING) {
            Ui.paragraph(g, Component.translatable("screen.endlessheavens.meridians_locked"), x, y, 164, Ui.MUTED);
        } else if (selected == null) {
            Ui.paragraph(g, Component.translatable("screen.endlessheavens.select_meridian"), x, y, 164, Ui.MUTED);
        } else {
            g.drawString(font, selected.displayName(), x, y, 0xFFFFFF);
            y += 12;
            if (c.meridian(selected) == 0) {
                boolean qi = c.qi() >= c.qiCostOfNextMeridian(), insight = c.insight() >= c.insightForNextMeridian();
                g.drawString(font, Component.translatable("screen.endlessheavens.cost_qi", (int) c.qiCostOfNextMeridian()), x, y, qi ? 0xFF7FD07F : 0xFFE06060);
                g.drawString(font, Component.translatable("screen.endlessheavens.needs_insight", (int) c.insightForNextMeridian()), x, y + 11, insight ? 0xFF7FD07F : 0xFFE06060);
                Ui.paragraph(g, Component.translatable("screen.endlessheavens.choice_permanent"), x, top + 140, 164, Ui.MUTED);
            } else {
                g.drawString(font, (c.meridian(selected) == 1 ? selected.first : selected.second).text(), x, y, 0xFFFFFF);
            }
        }
        for (Meridian m : Meridian.ALL) if (over(m, mx, my)) g.renderTooltip(font, m.displayName(), mx, my);
    }

    private void updateChoices(Cultivation c) {
        boolean show = selected != null && c.realm() != Realm.BODY_TEMPERING && c.meridian(selected) == 0;
        choiceA.visible = choiceB.visible = show;
        if (!show) return;
        choiceA.setMessage(selected.first.text());
        choiceB.setMessage(selected.second.text());
        choiceA.active = choiceB.active = c.qi() >= c.qiCostOfNextMeridian() && c.insight() >= c.insightForNextMeridian();
    }

    /** A simple seated-ink silhouette built from rectangles. */
    private static void body(GuiGraphics g, int x, int y) {
        int skin = 0xFF2B2734, edge = 0xFF37323F;
        int[][] parts = {{44, 0, 22, 24}, {50, 24, 10, 8}, {34, 32, 42, 58}, {38, 90, 34, 22}, {22, 34, 11, 48}, {77, 34, 11, 48},
                {14, 74, 12, 14}, {84, 74, 12, 14}, {36, 112, 16, 66}, {58, 112, 16, 66}};
        for (int[] p : parts) g.fill(x + p[0] - 1, y + p[1] - 1, x + p[0] + p[2] + 1, y + p[1] + p[3] + 1, edge);
        for (int[] p : parts) g.fill(x + p[0], y + p[1], x + p[0] + p[2], y + p[1] + p[3], skin);
    }

    private static void line(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int i = 0; i <= steps; i++) {
            int x = x1 + (x2 - x1) * i / Math.max(1, steps), y = y1 + (y2 - y1) * i / Math.max(1, steps);
            g.fill(x, y, x + 1, y + 1, color);
        }
    }

    private boolean over(Meridian m, double mx, double my) {
        return Math.abs(mx - nodeX(m)) <= 5 && Math.abs(my - nodeY(m)) <= 5;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (tab == Tab.MERIDIANS) for (Meridian m : Meridian.ALL) if (over(m, mx, my)) { selected = m; return true; }
        return super.mouseClicked(mx, my, button);
    }

    public void select(Meridian m) { selected = m; }

    // --- Guide ---

    private static final int GUIDE_PAGES = 6;

    private void guide(GuiGraphics g) {
        g.drawCenteredString(font, Component.translatable("guide.endlessheavens." + guidePage + ".title").withStyle(ChatFormatting.BOLD), left + W / 2, top + 12, 0xC9A24B);
        int y = top + 30;
        for (String line : Component.translatable("guide.endlessheavens." + guidePage + ".text").getString().split("\n")) {
            y = Ui.paragraph(g, Component.literal(line), left + 14, y, W - 28, Ui.TEXT) + 4;
        }
        g.drawCenteredString(font, (guidePage + 1) + " / " + GUIDE_PAGES, left + W / 2, top + H - 22, 0x9A927F);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (dev.endlessheavens.client.EndlessHeavensClient.isScreenKey(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
