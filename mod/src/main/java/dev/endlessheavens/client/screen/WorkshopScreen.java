package dev.endlessheavens.client.screen;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.craft.Artisan;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Method;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.Recipe;
import dev.endlessheavens.craft.Secret;
import dev.endlessheavens.craft.Workshop;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.network.Network;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** What the cauldron and the forge offer: things to make, secrets to find, and people who want something. */
public class WorkshopScreen extends Screen implements Ui.Framed {
    private static final int W = 336, H = 228, CELL = 34, COLUMNS = 4, ROWS = 4, SIDE = 166;
    private enum Tab { WORK, SECRETS, ORDERS }
    /** Remembered while the game runs, so that the page looks the same after the work. */
    private static final int[] CHOSEN = new int[Craft.values().length];
    private static Method method = Method.PROPER;
    private static boolean oldHerbs;
    private static Tab tab = Tab.WORK;

    private final Craft craft;
    private final boolean inTown;
    private int left, top, scroll;

    public WorkshopScreen(Network.WorkshopPayload payload) {
        super(Craft.values()[payload.craft()].displayName());
        craft = Craft.values()[payload.craft()];
        inTown = payload.inTown();
        if (!(net.minecraft.client.Minecraft.getInstance().screen instanceof WorkshopScreen) && tab == Tab.SECRETS) tab = Tab.WORK;
    }

    private static Component text(String key, Object... args) { return Component.translatable("screen.endlessheavens.craft." + key, args); }
    private Artisan artisan() { return minecraft.player.getData(EndlessHeavens.CULTIVATION).artisan; }
    private List<Recipe> recipes() { return Recipe.all(craft, minecraft.player); }
    private Recipe chosen() {
        List<Recipe> all = recipes();
        return all.get(Math.clamp(CHOSEN[craft.ordinal()], 0, all.size() - 1));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = Math.max(2, (height - H) / 2);
        for (Tab t : Tab.values()) {
            InkButton b = new InkButton(left + 10 + t.ordinal() * 76, top + 34, 74, 18, text("tab." + t.name().toLowerCase(java.util.Locale.ROOT)), InkButton.Look.TAB, () -> {
                tab = t;
                rebuildWidgets();
            });
            b.selected = t == tab;
            addRenderableWidget(b);
        }
        if (tab == Tab.WORK) {
            int row = recipes().indexOf(chosen()) / COLUMNS;
            scroll = Math.clamp(scroll, Math.max(0, row - ROWS + 1), row);
            work();
        }
        if (tab == Tab.ORDERS) {
            List<Artisan.Order> orders = artisan().skill(craft).orders;
            for (int i = 0; i < orders.size(); i++) {
                Artisan.Order o = orders.get(i);
                int n = i;
                InkButton b = new InkButton(left + W - 82, top + 66 + i * 46, 66, 18, text(o.done() ? "delivered" : "deliver"), InkButton.Look.MAIN, () -> Network.send(Network.Action.DELIVER, n, 0));
                b.active = !o.done() && Workshop.ready(minecraft.player, craft, o) >= o.count();
                addRenderableWidget(b);
            }
        }
    }

    private static int choice(Method m) { return m.ordinal() + (oldHerbs ? Workshop.OLD_HERBS : 0); }

    private void work() {
        Recipe r = chosen();
        Artisan a = artisan();
        String problem = r.problem(minecraft.player);
        boolean paid = r.cost(minecraft.player).has(minecraft.player);
        int x = left + SIDE + 6, y = top + H - 58;
        if (method == Method.DARING && a.skill(craft).rank < 1) method = Method.PROPER;
        for (Method m : new Method[] {Method.GENTLE, Method.PROPER, Method.DARING}) {
            InkButton b = new InkButton(x + m.ordinal() * 51, y, 49, 16, text("method." + m.id()), () -> {
                method = m;
                rebuildWidgets();
            });
            b.selected = m == method;
            b.active = m != Method.DARING || a.skill(craft).rank >= 1;
            b.setTooltip(Tooltip.create(text("method." + m.id() + ".text")));
            addRenderableWidget(b);
        }
        if (r.cost(minecraft.player).items().stream().anyMatch(dev.endlessheavens.block.HerbBlock::isHerb)) {
            InkButton old = new InkButton(x + 86, top + 121, 64, 16, text("old_herbs"), () -> {
                oldHerbs = !oldHerbs;
                rebuildWidgets();
            });
            old.selected = oldHerbs;
            old.setTooltip(Tooltip.create(text("old_herbs.text")));
            addRenderableWidget(old);
        }
        InkButton begin = new InkButton(x, top + H - 32, 98, 20, text("begin." + craft.id()), InkButton.Look.MAIN, () -> Network.send(Network.Action.CRAFT, r.id(), choice(method)));
        begin.active = problem == null && paid;
        addRenderableWidget(begin);
        boolean hire = r.id() == Recipe.UPGRADE;
        InkButton other = new InkButton(x + 101, top + H - 32, 49, 20, text(hire ? "hire" : "routine"), () -> Network.send(Network.Action.CRAFT, r.id(), choice(hire ? Method.HIRED : Method.ROUTINE)));
        int stones = hire ? r.cost(minecraft.player).items().stream().filter(s -> s.is(ModItems.SPIRIT_STONE.get())).mapToInt(ItemStack::getCount).sum() + r.wage(minecraft.player) : 0;
        other.active = paid && (hire ? inTown && (problem == null || problem.equals("rank")) && (minecraft.player.isCreative() || dev.endlessheavens.item.Purse.count(minecraft.player) >= stones)
                : problem == null && Workshop.canDoBlindly(minecraft.player, r));
        other.setTooltip(Tooltip.create(hire ? text("hire.text", r.wage(minecraft.player)) : text("routine.text")));
        addRenderableWidget(other);
    }

    private int cellAt(double mx, double my) {
        int x = (int) Math.floor((mx - left - 11) / (CELL + 2)), y = (int) Math.floor((my - top - 55) / (CELL + 2)), i = (y + scroll) * COLUMNS + x;
        return tab == Tab.WORK && x >= 0 && x < COLUMNS && y >= 0 && y < ROWS && i < recipes().size() ? i : -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int cell = cellAt(mx, my);
        if (cell < 0) return super.mouseClicked(mx, my, button);
        CHOSEN[craft.ordinal()] = cell;
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.3F));
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (tab != Tab.WORK || mx > left + SIDE) return super.mouseScrolled(mx, my, dx, dy);
        scroll -= (int) Math.signum(dy);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scan) && key != GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderTransparentBackground(g);
        Ui.panel(g, left, top, W, H);
        g.fillGradient(left + 4, top + 4, left + W - 4, top + 34, craft.color & 0xFFFFFF | 0x30000000, craft.color & 0xFFFFFF);
        if (tab == Tab.WORK) {
            Ui.inset(g, left + 9, top + 52, COLUMNS * (CELL + 2) + 3, H - 61);
            Ui.inset(g, left + SIDE, top + 52, W - SIDE - 9, H - 61);
        } else Ui.inset(g, left + 9, top + 52, W - 18, H - 61);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        Artisan.Skill s = artisan().skill(craft);
        ItemStack sign = new ItemStack(craft.station());
        g.renderItem(sign, left + 12, top + 11);
        g.drawString(font, craft.rankName(s.rank), left + 33, top + 10, 0xFF000000 | craft.color);
        int badge = minecraft.player.getData(dev.endlessheavens.EndlessHeavens.CULTIVATION).heart.badge(craft);
        int x = left + W - 152, need = Craft.needed(s.rank);
        Ui.bar(g, x, top + 11, 140, 8, need == 0 ? 1 : s.xp / need, 0xFF000000 | craft.color, null);
        Component next = need == 0 ? text("last_rank") : s.needsMasterpiece() ? text("need_masterpiece", craft.rankName(s.rank)) : text("next", Math.round(s.xp), need, craft.rankName(s.rank + 1));
        Component below = badge > 0 ? text("badge", craft.rankName(badge)) : title;
        if (font.width(below) + font.width(next) < (W - 52) / 0.75F) Ui.small(g, below, left + 33, top + 21, badge > 0 ? Ui.GOLD : Ui.MUTED, false);
        Ui.small(g, next, left + W - 12 - font.width(next) * 0.75F, top + 22, s.needsMasterpiece() && s.xp >= need ? Ui.GOLD : Ui.MUTED, false);
        switch (tab) {
            case WORK -> work(g, mx, my);
            case SECRETS -> secrets(g);
            case ORDERS -> orders(g, s);
        }
    }

    private void work(GuiGraphics g, int mx, int my) {
        List<Recipe> all = recipes();
        int over = cellAt(mx, my), rank = artisan().skill(craft).rank;
        Recipe r = chosen();
        int rows = (all.size() + COLUMNS - 1) / COLUMNS;
        scroll = Math.clamp(scroll, 0, Math.max(0, rows - ROWS));
        if (rows > ROWS) { // a thin bar shows that there is more
            int bx = left + 11 + COLUMNS * (CELL + 2) - 1, h = ROWS * (CELL + 2) - 2;
            g.fill(bx, top + 55, bx + 2, top + 55 + h, 0x60000000);
            g.fill(bx, top + 55 + h * scroll / rows, bx + 2, top + 55 + h * (scroll + ROWS) / rows, 0xFF000000 | craft.color);
        }
        for (int i = scroll * COLUMNS; i < Math.min(all.size(), (scroll + ROWS) * COLUMNS); i++) {
            Recipe q = all.get(i);
            int x = left + 11 + i % COLUMNS * (CELL + 2), y = top + 55 + (i / COLUMNS - scroll) * (CELL + 2), tier = q.tier(minecraft.player);
            boolean able = tier <= rank + 2;
            Ui.sprite(g, q.equals(r) ? "card_selected" : i == over ? "card_lit" : able ? "card" : "card_off", x, y, CELL, CELL);
            g.renderItem(q.icon(minecraft.player), x + 9, y + 5);
            if (q.worksOnHeld()) Ui.small(g, Component.literal(q.id() == Recipe.UPGRADE ? "\u2191" : "+"), x + 27, y + 4, Ui.GOLD, true);
            if (!able) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(x + 1, y + 1, x + CELL - 1, y + 24, 0xB0141018);
                g.pose().popPose();
            }
            for (int d = 0; d <= tier; d++) diamond(g, x + CELL / 2 - tier * 2 + d * 4, y + 28, tier <= rank ? 0xFF000000 | craft.color : able ? 0xFFE0A040 : 0xFF7C5050);
        }

        int x = left + SIDE + 6, y = top + 56, w = W - SIDE - 21, tier = r.tier(minecraft.player);
        Ui.sprite(g, "card", x, y, 28, 28);
        g.pose().pushPose();
        g.pose().translate(x + 2, y + 2, 0);
        g.pose().scale(1.5F, 1.5F, 1);
        g.renderItem(r.icon(minecraft.player), 0, 0);
        g.pose().popPose();
        Ui.line(g, r.title(minecraft.player), x + 33, y + 3, w - 33, 0xFFFFFFFF);
        Ui.small(g, text("made_for", craft.rankName(tier)), x + 33, y + 15, tier <= rank ? Ui.GOOD : tier <= rank + 2 ? 0xFFE0A040 : Ui.BAD, false);
        y += 31;
        int lines = 0;
        for (var line : font.split(r.description(minecraft.player), (int) (w / 0.75F))) {
            if (lines++ == 4) break;
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.drawString(font, line, 0, 0, Ui.MUTED);
            g.pose().popPose();
            y += 8;
        }
        y = top + 120;
        ItemStack tip = ItemStack.EMPTY;
        List<ItemStack> cost = r.cost(minecraft.player).items();
        for (int i = 0; i < cost.size(); i++) {
            ItemStack s = cost.get(i);
            int cx = x + i * 19, have = minecraft.player.getInventory().countItem(s.getItem());
            boolean enough = have >= s.getCount() || minecraft.player.isCreative();
            g.fill(cx, y, cx + 18, y + 18, enough ? 0x4040603A : 0x50702828);
            g.renderItem(s, cx + 1, y + 1);
            Ui.small(g, Component.literal(have >= s.getCount() ? String.valueOf(s.getCount()) : have + "/" + s.getCount()), cx + 9, y + 20, enough ? Ui.GOOD : Ui.BAD, true);
            if (Ui.over(mx, my, cx, y, 18, 18)) tip = s;
        }
        y += 29;
        int practice = artisan().practice(r.key());
        Ui.small(g, text("practice"), x, y, Ui.MUTED, false);
        int px = x + Math.round(font.width(text("practice")) * 0.75F) + 8;
        for (int i = 0; i < 5; i++) diamond(g, px + i * 7, y + 3, i < practice ? Ui.GOLD : 0xFF4A4046);
        Component thrift = text("thrift", artisan().thrift(craft, r.key()));
        Ui.small(g, thrift, x + w - font.width(thrift) * 0.75F, y, Ui.MUTED, false);
        String problem = r.problem(minecraft.player);
        float d = r.difficulty(minecraft.player, method);
        int step = d < 0.8F ? 0 : d < 2.2F ? 1 : d < 3.8F ? 2 : d < 5.4F ? 3 : 4;
        int color = new int[] {0xFF9FD87F, 0xFFC8D87F, 0xFFE8C05F, 0xFFE8905F, 0xFFE8505F}[step];
        if (problem != null) Ui.line(g, text("problem." + problem), x, y + 9, w, Ui.BAD);
        else Ui.line(g, text("difficulty", text("difficulty." + step).copy().withColor(color)), x, y + 9, w, Ui.TEXT);
        if (over >= 0) g.renderTooltip(font, all.get(over).title(minecraft.player), mx, my);
        else if (!tip.isEmpty()) g.renderTooltip(font, tip, mx, my);
    }

    private static void diamond(GuiGraphics g, int x, int y, int color) {
        g.fill(x, y - 2, x + 1, y + 3, color);
        g.fill(x - 1, y - 1, x + 2, y + 2, color);
        g.fill(x - 2, y, x + 3, y + 1, color);
    }

    private void secrets(GuiGraphics g) {
        List<Secret> all = Secret.of(craft);
        for (int i = 0; i < all.size(); i++) {
            Secret s = all.get(i);
            boolean known = artisan().knows(s);
            int x = left + 13 + i % 2 * 156, y = top + 56 + i / 2 * 38;
            Ui.sprite(g, known ? "card_lit" : "card", x, y, 154, 36);
            Ui.line(g, known ? s.displayName() : Component.literal("? ? ?"), x + 6, y + 4, 142, known ? Ui.GOLD : 0xFF8A8078);
            int ty = y + 15;
            for (var line : font.split(known ? s.effect() : s.riddle(), (int) (143 / 0.75F))) {
                if (ty > y + 28) break;
                g.pose().pushPose();
                g.pose().translate(x + 6, ty, 0);
                g.pose().scale(0.75F, 0.75F, 1);
                g.drawString(font, line, 0, 0, known ? Ui.TEXT : Ui.MUTED);
                g.pose().popPose();
                ty += 8;
            }
        }
    }

    private void orders(GuiGraphics g, Artisan.Skill skill) {
        for (int i = 0; i < skill.orders.size(); i++) {
            Artisan.Order o = skill.orders.get(i);
            Recipe r = new Recipe(craft, o.recipe());
            int x = left + 13, y = top + 57 + i * 46;
            Ui.sprite(g, o.done() ? "card_off" : "card", x, y, W - 26, 42);
            g.renderItem(r.icon(minecraft.player), x + 8, y + 13);
            Ui.line(g, Component.literal(o.count() + " \u00d7 ").append(r.title(minecraft.player)), x + 32, y + 5, 170, o.done() ? 0xFF7C7478 : 0xFFFFFFFF);
            Ui.small(g, text("at_least", Quality.values()[o.quality()].displayName()), x + 32, y + 16, Ui.MUTED, false);
            var said = font.split(text("customer." + craft.id() + "." + o.customer()), (int) (170 / 0.75F));
            for (int l = 0; l < Math.min(2, said.size()); l++) {
                g.pose().pushPose();
                g.pose().translate(x + 32, y + 25 + l * 7, 0);
                g.pose().scale(0.75F, 0.75F, 1);
                g.drawString(font, said.get(l), 0, 0, 0xFF8A8078);
                g.pose().popPose();
            }
            int ready = Workshop.ready(minecraft.player, craft, o);
            g.renderItem(new ItemStack(ModItems.SPIRIT_STONE.get()), x + 208, y + 5);
            g.drawString(font, String.valueOf(o.stones()), x + 224, y + 10, 0xFFFFE9B0);
            if (!o.done()) Ui.small(g, text("ready", Math.min(ready, o.count()), o.count()), x + 210, y + 26, ready >= o.count() ? Ui.GOOD : Ui.MUTED, false);
        }
        Ui.small(g, text("orders.text"), left + W / 2F, top + H - 19, Ui.MUTED, true);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    /** For screenshots. */
    public void show(int page, int recipe) {
        tab = Tab.values()[page];
        CHOSEN[craft.ordinal()] = recipe;
        rebuildWidgets();
    }
}
