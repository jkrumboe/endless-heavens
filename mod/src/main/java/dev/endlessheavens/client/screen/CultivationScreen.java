package dev.endlessheavens.client.screen;

import dev.endlessheavens.clan.Clan;
import dev.endlessheavens.clan.ClanLife;
import dev.endlessheavens.clan.ClanLogic;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.city.CityLife;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.city.Festival;
import dev.endlessheavens.city.Job;
import dev.endlessheavens.cultivation.Constitution;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Foundation;
import dev.endlessheavens.cultivation.Meridian;
import dev.endlessheavens.cultivation.QiDensity;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.RootTest;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.cultivation.Stat;
import dev.endlessheavens.item.ManualItem;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.client.EndlessHeavensClient;
import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.sect.Sect;
import dev.endlessheavens.story.Saga;
import dev.endlessheavens.story.Task;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.SpiritWorld;
import dev.endlessheavens.sect.Standing;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** The player's cultivation: overview, meridians and guide. */
public class CultivationScreen extends Screen implements Ui.Framed {
    private enum Tab { OVERVIEW, MERIDIANS, TECHNIQUES, SECT, STORY, CITY, GUIDE, TASKS;
        /** From left to right. New ones are added at the end above, because others open them by number. */
        static final List<Tab> ROW = List.of(OVERVIEW, MERIDIANS, TECHNIQUES, TASKS, SECT, STORY, CITY, GUIDE);
    }

    private static final int W = 316, H = 208;
    private static Tab tab = Tab.OVERVIEW;
    private Meridian selected;
    private Technique technique = Technique.QI_PALM;
    private int left, top;
    private InkButton choiceA, choiceB, breakthrough;
    /** The danger was pointed out once already. */
    private boolean sure;
    /** Filled while a page is drawn, shown on top of everything. */
    private List<Component> lines;
    private List<net.minecraft.util.FormattedCharSequence> tooltip;

    public CultivationScreen() { super(Component.translatable("screen.endlessheavens.title")); }

    public static GuideScreen openGuide() { return new GuideScreen(); }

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
        java.util.function.Function<Tab, Component> name = t -> Component.translatable("screen.endlessheavens.tab." + t.name().toLowerCase(Locale.ROOT));
        int letters = Tab.ROW.stream().mapToInt(t -> font.width(name.apply(t))).sum(), room = (W - 8 - letters) / Tab.ROW.size(), x = left + 4; // long words get wide tabs
        for (Tab t : Tab.ROW) {
            int wide = font.width(name.apply(t)) + room;
            InkButton button = new InkButton(x, top - 16, wide - 1, 18, name.apply(t), InkButton.Look.TAB, () -> {
                if (t == Tab.GUIDE) { // a book of its own
                    minecraft.setScreen(openGuide());
                    return;
                }
                tab = t;
                rebuildWidgets();
            });
            button.selected = t == tab;
            x += wide;
            addRenderableWidget(button);
        }
        choiceA = choiceB = breakthrough = null;
        sure = false;
        switch (tab) {
            case OVERVIEW -> breakthrough = addRenderableWidget(new InkButton(left + 10, top + H - 28, 140, 18,
                    Component.translatable(!data().realm().isLast() ? "screen.endlessheavens.breakthrough" : dev.endlessheavens.open.InnerWorld.is(minecraft.level) ? "screen.endlessheavens.world_leave" : "screen.endlessheavens.world_enter"), InkButton.Look.MAIN, () -> {
                if (data().realm().isLast()) { // the last realm breaks through to somewhere else
                    Network.send(Network.Action.BREAKTHROUGH, 1, 0);
                    onClose();
                    return;
                }
                boolean barred = CultivationLogic.breakthroughBarrier(data()) != null, risky = CultivationLogic.riskLevel(CultivationLogic.breakthroughRisk(data())) > 0;
                if (!barred && risky && !sure) {
                    sure = true;
                    breakthrough.setMessage(Component.translatable("screen.endlessheavens.breakthrough_sure"));
                    return;
                }
                Network.send(Network.Action.BREAKTHROUGH, 1, 0);
                if (!barred) onClose();
            }));
            case MERIDIANS -> {
                choiceA = addRenderableWidget(new InkButton(left + 142, top + 92, 164, 18, Component.empty(), () -> choose(1)));
                choiceB = addRenderableWidget(new InkButton(left + 142, top + 114, 164, 18, Component.empty(), () -> choose(2)));
            }
            case TECHNIQUES -> {
                for (int i = 0; i < Technique.SLOTS; i++) {
                    int slot = i;
                    InkButton b = new InkButton(left + 150 + i * 31, top + H - 28, 29, 16, Component.literal(EndlessHeavensClient.shortKey(i)),
                            () -> Network.send(Network.Action.ASSIGN, slot, technique.ordinal()));
                    b.active = data().knows(technique) && technique.isMovement() == (i == Technique.MOVEMENT_SLOT);
                    addRenderableWidget(b);
                }
            }
            case SECT, STORY, TASKS -> { }
            case CITY -> {
                addRenderableWidget(new InkButton(left + W - 112, top + 7, 100, 13, Component.translatable("screen.endlessheavens.city.page." + (1 - cityPage)), InkButton.Look.CHOICE, () -> {
                    cityPage = 1 - cityPage;
                    rebuildWidgets();
                }));
                if (cityPage == 0) for (int i = 0; i < data().city.jobs.size(); i++) {
                    int n = i;
                    addRenderableWidget(new InkButton(left + W - 74, top + 24 + i * 25, 62, 13, Component.translatable("screen.endlessheavens.city.abandon"), InkButton.Look.CHOICE, () -> {
                        Network.send(Network.Action.ABANDON, n, 0);
                        onClose();
                    }));
                }
            }
            case GUIDE -> {}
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
            case TECHNIQUES -> techniques(g, c);
            case SECT -> sect(g, c);
            case STORY -> story(g, c.saga);
            case CITY -> { if (cityPage == 0) city(g, c.city); else clans(g, c.clans); }
            case GUIDE -> {}
            case TASKS -> tasks(g, c);
        }
        if (lines != null) g.renderTooltip(font, lines.stream().flatMap(l -> font.split(l, 200).stream()).toList(), mouseX, mouseY);
        else if (tooltip != null) g.renderTooltip(font, tooltip, mouseX, mouseY);
        lines = null;
        tooltip = null;
    }

    // --- Overview ---

    private static final String[] BARS = {"qi", "progress", "body", "insight", "deviation"};
    private static final int RIGHT = 164, RIGHT_W = W - RIGHT - 12;

    private void overview(GuiGraphics g, Cultivation c, int mx, int my) {
        int x = left + 11, y = top + 12;
        g.drawString(font, c.title(), x, y, 0xFFFFFF);
        if (c.birth() != null) {
            Ui.small(g, Component.translatable("screen.endlessheavens.origin", c.birth().displayName()), x, y + 9, Ui.MUTED, false);
            y += 7;
        }
        y += 15;
        float[][] values = {{c.qi(), c.maxQi()}, {100 * c.progress() / c.requiredProgress(), 100}, {c.body(), c.trainingCap()}, {c.insight(), c.trainingCap()}, {c.deviation(), 100}};
        int[] colors = {Ui.QI, Ui.PROGRESS, Ui.BODY, Ui.INSIGHT, c.deviation() >= CultivationLogic.DANGEROUS_DEVIATION ? 0xFFD02828 : 0xFF8A4343};
        for (int i = 0; i < BARS.length; i++) labelledBar(g, BARS[i], x, y + i * 21, values[i][0], values[i][1], colors[i]);
        String barrier = CultivationLogic.breakthroughBarrier(c);
        int risk = CultivationLogic.breakthroughRisk(c), below = y + 107;
        if (barrier != null) Ui.smallParagraph(g, Component.translatable(barrier.equals("world_limit") ? "screen.endlessheavens.world_limit" : "message.endlessheavens." + barrier), x, below, 140, barrier.equals("world_limit") ? Ui.GOLD : Ui.MUTED);
        else {
            Ui.small(g, Component.translatable("screen.endlessheavens.risk_of", CultivationLogic.riskName(risk), risk), x, below, MeridianScreen.riskColor(risk), false);
            Ui.bar(g, x, below + 8, 140, 4, risk / 100F, MeridianScreen.riskColor(risk), null);
            float[] parts = CultivationLogic.breakthroughRisks(c);
            List<Component> lacks = new ArrayList<>();
            for (int i = 0; i < parts.length; i++) if (parts[i] >= 1) lacks.add(Component.translatable("screen.endlessheavens.risk." + CultivationLogic.RISKS[i], Math.round(parts[i])));
            Component all = Component.translatable("message.endlessheavens.ready");
            for (int i = 0; i < lacks.size(); i++) all = i == 0 ? lacks.get(0) : Component.empty().append(all).append(", ").append(lacks.get(i));
            Ui.smallParagraph(g, all, x, below + 15, 140, lacks.isEmpty() ? Ui.GOLD : Ui.MUTED);
            if (Ui.over(mx, my, x, below, 140, 30)) {
                lines = new ArrayList<>(List.of(Component.translatable("screen.endlessheavens.risk_help")));
                lines.addAll(lacks);
            }
        }
        for (int i = 0; i < BARS.length; i++) if (Ui.over(mx, my, x, y + i * 21, 140, 20)) tooltip = font.split(Component.translatable("screen.endlessheavens.help." + BARS[i]), 180);

        // What someone was born with: root and body, side by side
        x = left + RIGHT;
        y = top + 12;
        boolean root = c.root() != SpiritRoot.NONE, tested = root && c.isTested();
        birth(g, x, y, "root", root ? c.rootName() : Component.translatable("screen.endlessheavens.root_unknown"), root ? c.root().color : 0x5A5462, root ? runeOf(c.root()) : null);
        for (int i = 0; root && i < c.minorRoots().size(); i++) { // a small jewel for each other element
            int jx = x + 27 - (i + 1) * 6, jy = y + 21;
            g.fill(jx, jy, jx + 5, jy + 5, 0xFF0C0A10);
            g.fill(jx + 1, jy + 1, jx + 4, jy + 4, 0xFF000000 | c.minorRoots().get(i).color);
        }
        if (root && Ui.over(mx, my, x, y, RIGHT_W, 27)) lines = rootLines(c);
        y += 30;
        birth(g, x, y, "body_kind", tested ? c.constitution().displayName() : Component.translatable("screen.endlessheavens.body_unknown"), tested ? c.constitution().color : 0x5A5462, tested ? "seal_0" : null);
        if (tested) for (int i = 0; i < Constitution.STEPS; i++) g.fill(x + 6 + i * 5, y + 21, x + 10 + i * 5, y + 23, i <= Constitution.step(c.body()) ? 0xFF000000 | c.constitution().color : 0xFF3A3340);
        if (Ui.over(mx, my, x, y, RIGHT_W, 27)) lines = tested ? bodyLines(c) : List.of(Component.translatable("screen.endlessheavens.body_untested"));
        y += 31;
        if (Ui.over(mx, my, x, y, RIGHT_W, 20)) {
            lines = new ArrayList<>(List.of(c.manual().displayName()));
            ManualItem.describe(c.manual(), lines);
        }
        y = pair(g, "manual", c.manual().displayName(), x, y);
        if (Ui.over(mx, my, x, y, RIGHT_W, 20)) tooltip = font.split(Component.translatable("screen.endlessheavens.help.density", Cultivation.count(c.realm().flow() * c.density * (1 + c.stat(Stat.QI_REGEN))), Cultivation.count(c.breath(c.density) * (1 + c.stat(Stat.QI_REGEN)))), 180);
        y = pair(g, "density", Component.translatable("density.endlessheavens." + QiDensity.tier(c.density)), x, y);
        if (c.core != null) y = Ui.paragraph(g, Component.translatable("screen.endlessheavens.core", c.core.displayName()), x, y, RIGHT_W, Ui.TEXT) + 1;
        Ui.heading(g, Component.translatable("screen.endlessheavens.foundation"), x, y + 2, RIGHT_W);
        y += 13;
        if (c.foundations().isEmpty()) {
            g.drawString(font, Component.translatable("screen.endlessheavens.none_yet"), x, y, Ui.MUTED);
            y += 11;
        }
        for (int i = Math.max(0, c.foundations().size() - 3); i < c.foundations().size(); i++, y += 10) {
            Foundation f = c.foundations().get(i);
            Ui.line(g, Component.empty().append(Realm.byIndex(i + 1).displayName()).append(": ").append(f.displayName()), x, y, RIGHT_W, 0xFFFFFFFF);
        }
        List<Component> bonuses = new ArrayList<>();
        for (Stat stat : Stat.values()) {
            double amount = c.stat(stat);
            if (Math.abs(amount) >= 0.005) bonuses.add(stat.of(amount).text());
        }
        if (bonuses.isEmpty()) return;
        Ui.heading(g, Component.translatable("screen.endlessheavens.bonuses"), x, y + 2, RIGHT_W);
        y += 13;
        int from = y, room = Math.max(1, (top + H - 9 - y) / 9), shown = bonuses.size() <= room ? bonuses.size() : room - 1;
        for (int i = 0; i < shown; i++, y += 9) Ui.small(g, bonuses.get(i), x, y, 0xFFFFFFFF, false);
        if (shown < bonuses.size()) {
            Ui.small(g, Component.translatable("screen.endlessheavens.more", bonuses.size() - shown), x, y, Ui.MUTED, false);
            if (Ui.over(mx, my, x, from, RIGHT_W, top + H - from)) lines = bonuses;
        }
    }

    private static String runeOf(SpiritRoot root) { return "rune_" + root.ordinal() % 10; }

    /** A round picture in the colour of what it stands for, with a name next to it. */
    private void birth(GuiGraphics g, int x, int y, String label, Component value, int color, String rune) {
        Ui.sprite(g, "card", x, y, RIGHT_W, 27);
        g.fillGradient(x + 1, y + 1, x + 27, y + 26, Ui.fade(0xFF000000 | color, 0.45F), Ui.fade(0xFF000000 | color, 0.12F));
        if (rune != null) {
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.setColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
            g.blit(EndlessHeavens.id("textures/particle/" + rune + ".png"), x + 5, y + 3, 0, 0, 18, 18, 18, 18);
            g.setColor(1, 1, 1, 1);
        } else g.drawCenteredString(font, "?", x + 14, y + 9, Ui.MUTED);
        Ui.small(g, Component.translatable("screen.endlessheavens." + label), x + 31, y + 4, Ui.MUTED, false);
        Ui.line(g, value, x + 31, y + 13, RIGHT_W - 35, Ui.TEXT);
    }

    private static List<Component> bodyLines(Cultivation c) {
        Constitution b = c.constitution();
        int step = Constitution.step(c.body()), next = Constitution.next(c.body());
        List<Component> lines = new ArrayList<>(List.of(b.displayName(), Component.empty().append(b.rarityName()).append(", ").append(Constitution.stepName(step)).withColor(Ui.MUTED), b.description()));
        for (Stat.Bonus bonus : b.bonuses) lines.add(bonus.stat().of(bonus.amount() * Constitution.share(c.body())).text());
        if (next > 0) lines.add(Component.translatable("screen.endlessheavens.body_next", next).withColor(Ui.MUTED));
        return lines;
    }

    private int pair(GuiGraphics g, String label, Component value, int x, int y) {
        Component name = Component.translatable("screen.endlessheavens." + label);
        Ui.small(g, name, x, y + 1, Ui.MUTED, false);
        Ui.line(g, value, x, y + 8, RIGHT_W, Ui.TEXT);
        return y + 20;
    }

    private void labelledBar(GuiGraphics g, String name, int x, int y, float value, float max, int color) {
        Ui.picture(g, "icon_" + name, x, y - 1, 10, 10);
        g.drawString(font, Component.translatable("screen.endlessheavens." + name), x + 13, y, Ui.MUTED);
        String text = name.equals("progress") ? (int) value + "%" : Cultivation.count(value) + " / " + Cultivation.count(max);
        g.drawString(font, text, x + 140 - font.width(text), y, Ui.TEXT);
        Ui.bar(g, x, y + 10, 140, 6, value / max, color, null);
    }

    private static List<Component> rootLines(Cultivation c) {
        List<Component> lines = new ArrayList<>(List.of(c.rootName()));
        if (!c.minorRoots().isEmpty()) lines.add(Component.translatable("screen.endlessheavens.root_minor", RootTest.names(c.minorRoots())));
        lines.add(Component.translatable("screen.endlessheavens.root_purity." + c.minorRoots().size()).withColor(Ui.MUTED));
        if (Math.abs(c.purity()) > 0.001) lines.add(Stat.CULTIVATION.of(c.purity()).text());
        if (c.isTested()) {
            lines.add(Component.translatable("screen.endlessheavens.root_grade", c.grade().displayName()).withColor(Ui.MUTED));
            for (Stat.Bonus b : c.grade().bonuses) lines.add(b.text());
        } else lines.add(Component.translatable("screen.endlessheavens.root_untested").withColor(Ui.GOLD));
        for (Technique t : Technique.values()) if (t.isFused() && c.hasElement(t.first) && c.hasElement(t.second))
            lines.add(Component.translatable("screen.endlessheavens.root_fusion", t.first.displayName(), t.second.displayName(), t.displayName()).withColor(Ui.MUTED));
        return lines;
    }

    private int row(GuiGraphics g, String label, Component value, int x, int y) {
        g.drawString(font, Component.translatable("screen.endlessheavens." + label), x, y, Ui.MUTED);
        g.drawString(font, value, x, y + 10, Ui.TEXT);
        return y + 23;
    }

    // --- Meridians ---

    private int nodeX(Meridian m) { return left + 16 + m.x * 11 / 10; }
    private int nodeY(Meridian m) { return top + 11 + m.y * 11 / 10; }

    private void meridians(GuiGraphics g, Cultivation c, int mx, int my) {
        Ui.inset(g, left + 8, top + 8, 126, H - 16);
        int bx = left + 16, by = top + 11;
        Ui.picture(g, "body", bx - 4, by - 1, 118, 190);
        Meridian[][] paths = {{Meridian.CROWN, Meridian.THROAT, Meridian.HEART, Meridian.SPLEEN, Meridian.DANTIAN, Meridian.KIDNEY},
                {Meridian.THROAT, Meridian.LUNG, Meridian.LIVER, Meridian.DANTIAN}, {Meridian.THROAT, Meridian.RIGHT_ARM},
                {Meridian.THROAT, Meridian.LEFT_ARM}, {Meridian.KIDNEY, Meridian.RIGHT_LEG}, {Meridian.KIDNEY, Meridian.LEFT_LEG}};
        for (Meridian[] path : paths) {
            for (int i = 1; i < path.length; i++) {
                boolean lit = c.meridian(path[i - 1]) != 0 && c.meridian(path[i]) != 0;
                int color = lit ? 0xFF7FE9F5 : 0x80A0B0C8, x1 = nodeX(path[i - 1]), y1 = nodeY(path[i - 1]), x2 = nodeX(path[i]), y2 = nodeY(path[i]);
                boolean limb = path.length == 2; // over the shoulder or the hip, then straight down
                int bend = y1 + 9;
                if (limb) line(g, x1, y1, x2, bend, color);
                line(g, limb ? x2 : x1, limb ? bend : y1, x2, y2, color);
            }
        }
        long time = System.currentTimeMillis();
        for (Meridian m : Meridian.ALL) {
            int x = nodeX(m), y = nodeY(m), choice = c.meridian(m), color = choice == 0 ? 0x8A93A8 : choice == 1 ? 0x4FD8E8 : 0xF0C060;
            float pulse = choice == 0 ? 0.35F : (float) (0.75 + 0.25 * Math.sin(time / 400.0 + m.ordinal()));
            if (m == selected) orb(g, "seal_0", x, y, 11, 0xFFE2A0, 1);
            orb(g, "mote_0", x, y, over(m, mx, my) ? 10 : 8, color, pulse);
            g.fill(x - 1, y - 2, x + 2, y + 3, choice == 0 ? 0xFF9AA2B4 : 0xFFFFFFFF);
            g.fill(x - 2, y - 1, x + 3, y + 2, choice == 0 ? 0xFF9AA2B4 : 0xFFFFFFFF);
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
                int risk = CultivationLogic.meridianRisk(c);
                g.drawString(font, Component.translatable("screen.endlessheavens.cost_qi", (int) c.qiCostOfNextMeridian()), x, y, qi ? 0xFF7FD07F : 0xFFE06060);
                g.drawString(font, Component.translatable("screen.endlessheavens.needs_insight", (int) c.insightForNextMeridian()), x, y + 11, insight ? 0xFF7FD07F : 0xFFE06060);
                Ui.small(g, Component.translatable("screen.endlessheavens.risk_of", CultivationLogic.riskName(risk), risk), x, y + 25, MeridianScreen.riskColor(risk), false);
                Ui.bar(g, x, y + 33, 164, 4, risk / 100F, MeridianScreen.riskColor(risk), null);
                if (Ui.over(mx, my, x, y + 23, 164, 16)) lines = List.of(Component.translatable("screen.endlessheavens.risk_meridian"));
                y = Ui.smallParagraph(g, Component.translatable("screen.endlessheavens.choice_permanent"), x, top + 137, 164, Ui.GOLD) + 4;
                Ui.smallParagraph(g, selected.lore(), x, y, 164, Ui.MUTED);
            } else {
                g.drawString(font, (c.meridian(selected) == 1 ? selected.first : selected.second).text(), x, y, 0xFFFFFF);
                y = Ui.paragraph(g, selected.after(), x, y + 16, 164, 0xFF9CE8F0) + 8;
                Ui.heading(g, selected.gateName(), x, y, 164);
                Ui.smallParagraph(g, selected.lore(), x, y + 13, 164, Ui.MUTED);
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
        choiceA.active = choiceB.active = c.qi() >= c.qiCostOfNextMeridian();
    }

    /** A glowing picture around a point. */
    private static void orb(GuiGraphics g, String what, int x, int y, int half, int color, float alpha) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        g.setColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, alpha);
        g.blit(EndlessHeavens.id("textures/particle/" + what + ".png"), x - half, y - half, 0, 0, 2 * half + 1, 2 * half + 1, 2 * half + 1, 2 * half + 1);
        g.setColor(1, 1, 1, 1);
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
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
        int row = (int) (my - top - 10) / ROW + scroll;
        if (tab == Tab.TECHNIQUES && mx > left + 8 && mx < left + 142 && my > top + 10 && my < top + H - 10 && row < sorted(data()).size()) {
            technique = sorted(data()).get(row);
            rebuildWidgets();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    public void select(Meridian m) { selected = m; }

    // --- Techniques ---

    /** Only what one can do. What there is besides, one has to find out. */
    private static java.util.List<Technique> sorted(Cultivation c) {
        return java.util.Arrays.stream(Technique.values()).filter(c::knows).sorted(java.util.Comparator.comparing(Technique::realm).thenComparing(Technique::isFused)).toList();
    }

    private void techniques(GuiGraphics g, Cultivation c) {
        Ui.inset(g, left + 8, top + 8, 134, H - 16);
        var all = sorted(c);
        if (all.isEmpty()) {
            Ui.paragraph(g, Component.translatable("screen.endlessheavens.no_techniques"), left + 16, top + 16, 118, Ui.MUTED);
            Ui.paragraph(g, Component.translatable("screen.endlessheavens.where_techniques"), left + 150, top + 16, 156, Ui.MUTED);
            return;
        }
        if (!all.contains(technique)) technique = all.getFirst();
        scroll = Math.clamp(scroll, 0, Math.max(0, all.size() - ROWS));
        for (int i = scroll; i < Math.min(all.size(), scroll + ROWS); i++) {
            Technique t = all.get(i);
            int x = left + 11, y = top + 11 + (i - scroll) * ROW;
            Ui.sprite(g, t == technique ? "card_selected" : "card", x - 1, y - 2, 126, ROW - 1);
            int form = c.form(t);
            Ui.icon(g, t, form, x + 1, y);
            Ui.line(g, t.displayName(), x + 20, y + 1, 102, form >= 3 ? Ui.FORMS[3] : Ui.TEXT);
            for (int k = 0; k < Technique.MAX_MASTERY; k++) { // how well one knows it
                boolean full = k < Technique.masteryLevel(c.mastery(t));
                g.fill(x + 21 + 12 * k, y + 13, x + 31 + 12 * k, y + 15, full ? Ui.FORMS[k + 1] : 0xFF3A3440);
                if (!full && k == Technique.masteryLevel(c.mastery(t))) g.fill(x + 21 + 12 * k, y + 13, x + 21 + 12 * k + (int) (10 * Technique.masteryProgress(c.mastery(t))), y + 15, 0xFF8A7850);
            }
        }
        int total = all.size(), track = H - 20;
        if (total > ROWS) g.fill(left + 139, top + 10 + track * scroll / total, left + 141, top + 10 + track * (scroll + ROWS) / total, Ui.DIM_GOLD);
        int x = left + 150, y = top + 12, light = technique.light(c.root());
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor((light >> 16 & 255) / 255F, (light >> 8 & 255) / 255F, (light & 255) / 255F, 0.2F); // its seal, faint behind the text
        g.blit(technique.seal(), x + 4, top + (H - 148) / 2, 0, 0, 148, 148, 148, 148);
        g.setColor(1, 1, 1, 1);
        g.drawString(font, technique.displayName(), x, y, Ui.GOLD);
        y = Ui.paragraph(g, technique.description(), x, y + 13, 156, Ui.TEXT) + 4;
        g.drawString(font, Component.translatable("screen.endlessheavens.technique_cost", Cultivation.count(c.qiCost(technique)),
                String.format(Locale.ROOT, "%.1f", technique.cooldown / 20F)), x, y, Ui.MUTED);
        y += 11;
        if (technique.damage > 0) {
            g.drawString(font, Component.translatable("screen.endlessheavens.technique_damage", String.format(Locale.ROOT, "%.1f", Techniques.playerDamage(c, technique))), x, y, Ui.MUTED);
            y += 11;
            g.drawString(font, Component.translatable("screen.endlessheavens.technique_factors", factor(c.skillFactor(technique)), factor(c.realmFactor(technique))), x, y, 0xFF9CC8E0);
            y += 11;
        }
        int level = Technique.masteryLevel(c.mastery(technique));
        g.drawString(font, Component.translatable("mastery.endlessheavens." + level), x, y + 4, 0xFFE8B84F);
        Ui.bar(g, x, y + 15, 156, 5, Technique.masteryProgress(c.mastery(technique)), 0xFFB8862B, null);
        Ui.small(g, level >= Technique.MAX_MASTERY ? Component.translatable("screen.endlessheavens.mastery_full") : Component.translatable("screen.endlessheavens.mastery_next", Technique.usesLeft(c.mastery(technique)), Component.translatable("mastery.endlessheavens." + (level + 1))), x, y + 23, Ui.MUTED, false);
        intent(g, c, x, y + 33);
        g.drawString(font, Component.translatable("screen.endlessheavens.assign"), x, top + H - 40, Ui.MUTED);
        for (int i = 0; i < Technique.SLOTS; i++) if (c.slot(i) == technique) g.renderOutline(left + 149 + i * 31, top + H - 29, 31, 18, 0xFF7FD07F);
    }

    /** What stands behind all techniques, once there is something. */
    private void intent(GuiGraphics g, Cultivation c, int x, int y) {
        var h = c.heart;
        int step = dev.endlessheavens.heart.Intent.step(h.depth);
        if (h.intent == null || top + H - 44 - y < 16) return;
        g.blit(h.intent.icon(), x, y, 0, 0, 16, 16, 16, 16);
        Ui.line(g, h.intent.displayName(), x + 20, y, 136, Ui.TEXT);
        Ui.small(g, dev.endlessheavens.heart.Intent.stepName(step), x + 20, y + 10, Ui.MUTED, false);
        Ui.bar(g, x + 90, y + 11, 66, 3, dev.endlessheavens.heart.Intent.progress(h.depth), h.intent.color | 0xFF000000, null);
        if (top + H - 44 - y >= 44) Ui.smallParagraph(g, h.intent.effect(), x, y + 20, 156, Ui.MUTED);
    }

    private static String factor(double f) { return String.format(Locale.ROOT, "%.2f", f); }

    private static final int ROW = 21, ROWS = 9;
    private int scroll;

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (tab == Tab.STORY) {
            unread = Math.max(0, unread - (int) Math.signum(dy) * 20);
            return true;
        }
        if (tab == Tab.TASKS) {
            firstTask = Math.max(0, firstTask - (int) Math.signum(dy));
            return true;
        }
        if (tab != Tab.TECHNIQUES) return super.mouseScrolled(mx, my, dx, dy);
        scroll = Math.clamp(scroll - (int) Math.signum(dy), 0, Math.max(0, sorted(data()).size() - ROWS));
        return true;
    }

    public void select(Technique t) { technique = t; }

    // --- Tasks ---

    private static final int TASK = 37, TASKS_SHOWN = 5;
    private int firstTask;

    /** Everything somebody waits for, with how far it is, how long there is time and where to go. */
    private void tasks(GuiGraphics g, Cultivation c) {
        var all = dev.endlessheavens.client.Errand.all(c, minecraft.level.getGameTime());
        int x = left + 10, y = top + 10, wide = W - 20;
        if (all.isEmpty()) {
            Ui.paragraph(g, Component.translatable("errand.endlessheavens.none"), x + 4, y + 4, wide - 8, Ui.MUTED);
            return;
        }
        firstTask = Math.clamp(firstTask, 0, Math.max(0, all.size() - TASKS_SHOWN));
        for (int i = firstTask; i < Math.min(all.size(), firstTask + TASKS_SHOWN); i++, y += TASK) {
            var e = all.get(i);
            int color = e.isDone() ? Ui.GOOD : e.isLate() ? Ui.BAD : Ui.GOLD, tx = x + 27, w = wide - 38;
            Ui.sprite(g, "card", x, y, wide - 5, TASK - 3);
            g.renderItem(e.icon(), x + 6, y + 9);
            Component note = e.target() != null ? Component.literal(dev.endlessheavens.client.CultivationHud.arrow(minecraft, e.target()) + " " + dev.endlessheavens.client.CultivationHud.distance(minecraft, e.target()) + " m") : Component.empty();
            if (e.minutes() >= 0) note = Component.translatable("task.endlessheavens.left", e.minutes()).append(e.target() == null ? Component.empty() : Component.literal(" \u00b7 ").append(note));
            float side = 0.75F * font.width(note);
            Ui.small(g, note, tx + w - side, y + 5, color, false);
            Ui.line(g, e.title(), tx, y + 4, (int) (w - side - 6), e.isDone() ? Ui.GOOD : Ui.TEXT);
            Component below = Component.empty().append(e.from()).append(" \u00b7 ").append(e.hint());
            Ui.small(g, font.width(below) * 0.75F <= w ? below : e.hint(), tx, y + 15, e.isDone() ? Ui.GOOD : Ui.MUTED, false);
            Ui.bar(g, tx, y + 24, w - 40, 6, e.share(), e.isDone() ? 0xFF5FB760 : Ui.PROGRESS, null);
            Ui.small(g, e.isDone() ? Component.translatable("errand.endlessheavens.finished") : Component.literal(Math.min(e.have(), e.amount()) + " / " + e.amount()), tx + w - 36, y + 24.5F, color, false);
        }
        if (all.size() > TASKS_SHOWN) {
            int room = TASKS_SHOWN * TASK - 3;
            g.fill(x + wide - 3, top + 10 + room * firstTask / all.size(), x + wide - 1, top + 10 + room * (firstTask + TASKS_SHOWN) / all.size(), Ui.DIM_GOLD);
        }
    }

    // --- Sect ---

    private void sect(GuiGraphics g, Cultivation c) {
        Standing s = c.standing;
        int x = left + 12, y = top + 12;
        if (s.own != null) {
            var own = s.own;
            y = Ui.paragraph(g, Component.literal(own.getString("name")).withColor(OwnSect.COLORS[Math.floorMod(own.getInt("color"), OwnSect.COLORS.length)]), x, y, 150, 0xFFFFFF) + 4;
            y = row(g, "sect_level", Component.literal(own.getInt("level") + " / " + OwnSect.MAX_LEVEL), x, y);
            y = row(g, "sect_people", Component.translatable("screen.endlessheavens.sect_people.count", own.getInt("members"), own.getInt("pupils"), own.getInt("capacity")), x, y);
            y = row(g, "sect_stones", Component.literal(String.valueOf(own.getInt("stones"))), x, y);
            int fame = own.getInt("fame"), needed = own.getInt("next");
            g.drawString(font, Component.translatable("screen.endlessheavens.sect_fame", needed == 0 ? String.valueOf(fame) : fame + " / " + needed), x, y, Ui.MUTED);
            Ui.bar(g, x, y + 11, 140, 5, needed == 0 ? 1 : (float) fame / needed, 0xFFB8862B, null);
        } else if (s.sect == null) {
            y = Ui.paragraph(g, Component.translatable("screen.endlessheavens.no_sect"), x, y, 150, Ui.MUTED);
        } else {
            y = Ui.paragraph(g, s.sect.displayName(), x, y, 150, 0xFFFFFF) + 4;
            y = row(g, "rank", s.rank.displayName(), x, y);
            y = row(g, "contribution", Component.literal(String.valueOf(s.contribution)), x, y);
            if (!s.rank.isLast()) {
                g.drawString(font, Component.translatable("screen.endlessheavens.next_rank", s.rank.next().displayName()), x, y, Ui.MUTED);
                Ui.bar(g, x, y + 11, 140, 5, (float) s.earned / s.rank.next().contribution, 0xFFB8862B, null);
                g.drawString(font, s.earned + " / " + s.rank.next().contribution, x, y + 19, Ui.TEXT);
                g.drawString(font, s.rank.next().realm(s.sect).displayName(), x, y + 30, c.realm().ordinal() >= s.rank.next().realm(s.sect).ordinal() ? 0xFF7FD07F : 0xFFE06060);
            }
        }
        x = left + 172;
        y = top + 12;
        g.drawString(font, Component.translatable("screen.endlessheavens.reputation"), x, y, Ui.GOLD);
        y += 14;
        for (Sect other : Sect.values()) {
            if (other.isAbove() && !c.hasDiscovered(SpiritWorld.ARRIVED) && !c.isBornAbove()) continue; // the world is bigger than you think
            int value = s.reputation(other);
            Ui.line(g, other.displayName(), x, y, 134, 0xFFFFFFFF);
            y += 10;
            g.fill(x, y, x + 132, y + 5, 0xFF1A1A22);
            int middle = x + 66, end = middle + 66 * value / 100;
            g.fill(Math.min(middle, end), y, Math.max(middle, end), y + 5, value < 0 ? 0xFFC03A3A : 0xFF5FB760);
            g.fill(middle, y - 1, middle + 1, y + 6, 0xFF9A927F);
            y += 9;
        }
        x = left + 12;
        y = top + 138;
        g.drawString(font, Component.translatable("screen.endlessheavens.mission"), x, y, Ui.GOLD);
        Ui.paragraph(g, s.mission == null ? Component.translatable("screen.endlessheavens.no_mission") : s.mission.describe(true), x, y + 12, 132, s.mission == null ? Ui.MUTED : Ui.TEXT);
    }

    // --- Story ---

    /** How far the chronicle is scrolled, in pixels. */
    private int unread;

    private void story(GuiGraphics g, Saga s) {
        int x = left + 12, y = top + 12, wide = 122;
        long now = minecraft.level.getGameTime();
        Ui.heading(g, Component.translatable("screen.endlessheavens.story.now"), x, y, wide);
        y += 13;
        if (!s.goal.isEmpty()) y = Ui.paragraph(g, Component.translatable("saga.endlessheavens." + s.goal), x, y, wide, Ui.TEXT) + 3;
        for (Task t : s.tasks) {
            y = Ui.paragraph(g, Component.literal("\u2022 ").append(t.describe()), x, y, wide, t.isDone() ? Ui.GOOD : Ui.GOLD);
            if (t.deadline > 0) {
                Ui.small(g, Component.translatable("task.endlessheavens.left", t.minutes(now)), x + 8, y, t.minutes(now) < 6 ? Ui.BAD : Ui.MUTED, false);
                y += 8;
            }
            y += 2;
        }
        var h = minecraft.player.getData(EndlessHeavens.CULTIVATION).heart;
        var lesson = h.lesson();
        if (h.hasMaster()) {
            y = Ui.smallParagraph(g, Component.translatable("screen.endlessheavens.story.master", dev.endlessheavens.city.Ranking.name(h.master)), x, y + 2, wide, Ui.GOLD);
            Component now2 = h.amends > 0 ? Component.translatable("screen.endlessheavens.story.amends", h.amends) : lesson == null ? Component.translatable("screen.endlessheavens.story.taught")
                    : h.progress < 0 ? Component.translatable("screen.endlessheavens.story.next_lesson") : h.progress >= lesson.amount ? Component.translatable("screen.endlessheavens.story.lesson_done")
                    : Component.translatable("lesson.endlessheavens." + lesson.id() + ".goal", lesson.amount, h.studied == null ? "" : h.studied.displayName()).append(" (" + h.progress + "/" + lesson.amount + ")");
            y = Ui.smallParagraph(g, now2, x + 8, y, wide - 8, h.amends > 0 ? Ui.BAD : Ui.TEXT) + 2;
        }
        var awake = dev.endlessheavens.heart.Memory.awake(minecraft.player.getData(EndlessHeavens.CULTIVATION));
        if (!awake.isEmpty()) y = Ui.smallParagraph(g, Component.translatable("screen.endlessheavens.story.memories", net.minecraft.network.chat.ComponentUtils.formatList(awake, dev.endlessheavens.heart.Memory::displayName)), x, y + 2, wide, Ui.MUTED);
        y = Math.max(y + 4, top + H - 78);
        Ui.heading(g, Component.translatable("screen.endlessheavens.story.renown"), x, y, wide);
        scale(g, x, y + 12, wide, s.renown);
        y += 23;
        Ui.heading(g, Component.translatable("screen.endlessheavens.story.grudge"), x, y, wide);
        y += 12;
        for (Saga.Power p : Saga.Power.values()) {
            Ui.small(g, p.displayName(), x, y + 1, Ui.MUTED, false);
            scale(g, x + 60, y, wide - 60, -s.grudge(p));
            y += 10;
        }
        x = left + 142;
        wide = W - 142 - 10;
        Ui.inset(g, x, top + 9, wide, H - 18);
        if (s.log.isEmpty()) {
            Ui.paragraph(g, Component.translatable("screen.endlessheavens.story.empty"), x + 7, top + 16, wide - 14, Ui.MUTED);
            return;
        }
        g.enableScissor(x, top + 11, x + wide, top + H - 11);
        int from = top + 15 - unread;
        y = from;
        for (int i = s.log.size() - 1; i >= 0; i--) { // the newest first
            Saga.Line line = s.log.get(i);
            Component place = line.place().isEmpty() ? Component.translatable("saga.endlessheavens.somewhere") : Settlement.named(line.place());
            Ui.small(g, Component.translatable("screen.endlessheavens.story.day", line.day()).append(line.place().isEmpty() ? Component.empty() : Component.literal(" \u00b7 ").append(place)), x + 7, y, Ui.GOLD, false);
            y = Ui.paragraph(g, line.clan() != null ? dev.endlessheavens.story.StoryLogic.affair(line.key(), minecraft.player.getDisplayName(), place, line.clan()) : Component.translatable(line.key(), minecraft.player.getDisplayName(), place), x + 7, y + 8, wide - 16, Ui.TEXT) + 5;
        }
        g.disableScissor();
        int all = y - from, room = H - 26;
        unread = Math.clamp(unread, 0, Math.max(0, all - room));
        if (all > room) g.fill(x + wide - 5, top + 13 + (H - 26) * unread / all, x + wide - 3, top + 13 + (H - 26) * Math.min(all, unread + room) / all, Ui.DIM_GOLD);
    }

    /** From -100 on the left to 100 on the right. */
    private static void scale(GuiGraphics g, int x, int y, int wide, int value) {
        g.fill(x, y, x + wide, y + 5, 0xFF1A1A22);
        int middle = x + wide / 2, end = middle + wide / 2 * value / 100;
        g.fill(Math.min(middle, end), y, Math.max(middle, end), y + 5, value < 0 ? 0xFFC03A3A : 0xFF5FB760);
        g.fill(middle, y - 1, middle + 1, y + 6, 0xFF9A927F);
    }

    // --- City ---

    private static int cityPage;
    /** The families are open. For pictures. */
    public static CultivationScreen openClans() {
        cityPage = 1;
        return open(Tab.CITY.ordinal());
    }

    /** What the great families and their heirs think of the player. */
    private void clans(GuiGraphics g, ClanLife life) {
        int x = left + 12, y = top + 11, wide = W - 24;
        Ui.heading(g, Component.translatable("screen.endlessheavens.city.page.1"), x, y, wide - 108);
        y += 15;
        var known = java.util.Arrays.stream(Clan.values()).filter(life.bonds::containsKey).filter(k -> !life.bonds.get(k).isNew()).toList();
        if (known.isEmpty()) Ui.paragraph(g, Component.translatable("screen.endlessheavens.clans.none"), x, y, wide, Ui.MUTED);
        for (Clan k : known) {
            ClanLife.Bond b = life.bonds.get(k);
            int tier = b.tier(), from = tier <= 0 ? 0 : ClanLife.STEPS[tier - 1], to = ClanLogic.next(b.face), color = TIER_COLORS[tier + 1];
            pose(g, x, y, () -> g.blit(EndlessHeavens.id("textures/item/" + k.id() + "_emblem.png"), 0, 0, 0, 0, 128, 128, 128, 128));
            Ui.line(g, k.displayName(), x + 28, y, 92, Ui.TEXT);
            Ui.small(g, ClanLogic.tierName(tier), x + 28, y + 11, color, false);
            Ui.bar(g, x + 122, y + 2, wide - 122, 4, b.face < 0 ? 1 : Math.clamp((float) (b.face - from) / Math.max(1, to - from), 0, 1), color, null);
            Ui.small(g, tier == 4 ? Component.translatable("screen.endlessheavens.clans.most", b.face) : Component.translatable("screen.endlessheavens.clans.face", b.face, to), x + 122, y + 9, Ui.MUTED, false);
            Component heir = Component.translatable("screen.endlessheavens.clans.heir", k.heir(), Component.translatable("clan.endlessheavens.mood." + b.mood.name().toLowerCase(java.util.Locale.ROOT)));
            if (b.wins + b.losses > 0) heir = Component.empty().append(heir).append(". ").append(Component.translatable("screen.endlessheavens.clans.score", b.wins, b.losses));
            Ui.small(g, heir, x + 122, y + 17, b.mood == ClanLife.Mood.ENEMY || b.mood == ClanLife.Mood.RIVAL ? Ui.BAD : b.mood == ClanLife.Mood.FRIEND ? Ui.GOOD : Ui.MUTED, false);
            y += 29;
        }
    }
    private static void pose(GuiGraphics g, int x, int y, Runnable draw) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(24 / 128F, 24 / 128F, 1);
        draw.run();
        g.pose().popPose();
    }

    private static final int[] TIER_COLORS = {Ui.BAD, Ui.MUTED, Ui.TEXT, Ui.GOOD, Ui.GOLD, 0xFFF4C4FF};

    /** Work in hand, what towns think of the player, and houses. */
    private void city(GuiGraphics g, CityLife c) {
        int x = left + 12, y = top + 11, wide = W - 24;
        Ui.heading(g, Component.translatable("screen.endlessheavens.city.work", c.jobs.size(), dev.endlessheavens.city.Jobs.MOST), x, y, wide - 108);
        y += 13;
        if (c.jobs.isEmpty()) Ui.paragraph(g, Component.translatable("screen.endlessheavens.city.no_work"), x, y, wide, Ui.MUTED);
        for (Job j : c.jobs) {
            g.renderItem(new net.minecraft.world.item.ItemStack(j.icon()), x, y);
            Ui.line(g, j.describe(), x + 21, y, wide - 88, j.isDone() ? Ui.GOOD : Ui.TEXT);
            int left = j.minutes(minecraft.level.getGameTime());
            Component more = Component.translatable("screen.endlessheavens.city.for", j.town.displayName(), j.reward, j.repute);
            Ui.small(g, left < 0 ? more : Component.empty().append(more).append(", ").append(Component.translatable("task.endlessheavens.left", left)), x + 21, y + 11, left >= 0 && left < 2 ? Ui.BAD : Ui.MUTED, false);
            y += 25;
        }
        y = top + 103;
        int half = 176;
        Ui.heading(g, Component.translatable("screen.endlessheavens.city.towns"), x, y, half);
        Ui.heading(g, Component.translatable("screen.endlessheavens.city.houses"), x + half + 10, y, wide - half - 10);
        y += 13;
        var towns = c.towns.values().stream().sorted(java.util.Comparator.comparingInt(t -> -t.repute)).limit(5).toList();
        if (towns.isEmpty()) Ui.paragraph(g, Component.translatable("screen.endlessheavens.city.no_towns"), x, y, half, Ui.MUTED);
        long day = minecraft.level.getDayTime() / 24000;
        int ty = y;
        for (CityLife.Town t : towns) {
            int tier = t.tier(), from = tier <= 0 ? 0 : CityLife.STEPS[tier - 1], to = tier >= CityLife.STEPS.length ? CityLife.HIGHEST : CityLife.STEPS[Math.max(0, tier)];
            Ui.line(g, t.spot.displayName(), x, ty, half - 74, Ui.TEXT);
            Ui.small(g, CityLogic.tierName(tier), x + half - 70, ty + 1, TIER_COLORS[tier + 1], false);
            Ui.bar(g, x, ty + 10, half - 74, 3, Math.clamp((float) (t.repute - from) / (to - from), 0, 1), TIER_COLORS[tier + 1], null);
            if (Festival.on(t.spot, day) != null) Ui.small(g, Festival.on(t.spot, day).displayName(), x + half - 70, ty + 8, Ui.GOLD, false);
            ty += 16;
        }
        x += half + 10;
        wide -= half + 10;
        if (c.houses.isEmpty()) Ui.smallParagraph(g, Component.translatable("screen.endlessheavens.city.no_houses"), x, y, wide, Ui.MUTED);
        for (int i = 0; i < Math.min(4, c.houses.size()); i++) {
            CityLife.House h = c.houses.get(i);
            Ui.line(g, Component.translatable("house.endlessheavens." + h.tier()), x, y, wide, Ui.TEXT);
            Ui.small(g, h.town().isEmpty() ? Component.literal(h.pos().toShortString()) : dev.endlessheavens.world.Settlement.named(h.town()), x, y + 10, Ui.MUTED, false);
            y += 21;
        }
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
