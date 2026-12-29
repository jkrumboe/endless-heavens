package dev.endlessheavens.client.screen;

import dev.endlessheavens.item.RingItem;
import dev.endlessheavens.item.RingMenu;
import dev.endlessheavens.item.RingMenu.Act;
import dev.endlessheavens.network.Network;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Inside a spatial ring: one field for everything of one kind. */
public class RingScreen extends AbstractContainerScreen<RingMenu> implements Ui.Framed {
    private static final int COLUMNS = 9, ROWS = 4, SIZE = 20, X = 18, Y = 48;
    private EditBox search;
    private InkButton gathers;
    private int from;
    private boolean most;

    public RingScreen(RingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 216;
        imageHeight = 244;
    }

    private static Component text(String key, Object... args) { return Component.translatable("ring.endlessheavens." + key, args); }
    private RingItem.Contents contents() { return RingItem.in(menu.ring()); }
    private RingItem.Rank rank() { return menu.ring().getItem() instanceof RingItem r ? r.rank() : RingItem.Rank.BRONZE; }
    private void act(Act act, int index) { Network.send(Network.Action.RING, act.ordinal(), index); }

    @Override
    protected void init() {
        super.init();
        search = new EditBox(font, leftPos + X + 2, topPos + 30, 92, 12, text("search"));
        search.setHint(text("search").copy().withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        search.setResponder(s -> from = 0);
        addRenderableWidget(search);
        addRenderableWidget(new InkButton(leftPos + X + 100, topPos + 28, 80, 16, text(most ? "sort.most" : "sort.name"), () -> {
            most = !most;
            rebuildWidgets();
        }));
        int y = topPos + Y + ROWS * SIZE + 4;
        InkButton alike = new InkButton(leftPos + X, y, 59, 17, text("alike"), () -> act(Act.ALIKE, 0)), all = new InkButton(leftPos + X + 61, y, 59, 17, text("all"), () -> act(Act.ALL, 0));
        gathers = new InkButton(leftPos + X + 122, y, 58, 17, text("gathers"), () -> act(Act.GATHER, 0));
        alike.setTooltip(net.minecraft.client.gui.components.Tooltip.create(text("alike.text")));
        all.setTooltip(net.minecraft.client.gui.components.Tooltip.create(text("all.text")));
        gathers.setTooltip(net.minecraft.client.gui.components.Tooltip.create(text("gathers.text")));
        addRenderableWidget(alike);
        addRenderableWidget(all);
        addRenderableWidget(gathers);
    }

    /** The heaps that are shown, as places in the list of the ring. */
    private List<Integer> shown() {
        List<RingItem.Heap> heaps = contents().heaps();
        String wanted = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT);
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < heaps.size(); i++) if (wanted.isEmpty() || heaps.get(i).item().getHoverName().getString().toLowerCase(Locale.ROOT).contains(wanted)) all.add(i);
        Comparator<Integer> name = Comparator.comparing(i -> heaps.get(i).item().getHoverName().getString());
        all.sort(most ? Comparator.<Integer>comparingInt(i -> -heaps.get(i).count()).thenComparing(name) : name);
        return all;
    }

    /** Which heap is under the mouse: -1 for an empty field, -2 for none at all. */
    private int over(double mx, double my) {
        if (!Ui.over(mx, my, leftPos + X, topPos + Y, COLUMNS * SIZE, ROWS * SIZE)) return -2;
        int i = from * COLUMNS + (int) ((my - topPos - Y) / SIZE) * COLUMNS + (int) ((mx - leftPos - X) / SIZE);
        List<Integer> all = shown();
        return i < all.size() ? all.get(i) : -1;
    }

    static String amount(int n) { return n < 1000 ? "" + n : n < 10000 ? String.format(Locale.ROOT, "%.1fk", Math.floor(n / 100.0) / 10) : n / 1000 + "k"; }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        Ui.panel(g, leftPos, topPos, imageWidth, imageHeight);
        Ui.plate(g, title, leftPos + imageWidth / 2, topPos + 5);
        RingItem.Contents c = contents();
        gathers.selected = c.gathers();
        List<Integer> all = shown();
        int fields = rank().kinds, rows = Math.max(ROWS, (all.size() + COLUMNS - 1) / COLUMNS), over = over(mouseX, mouseY);
        from = Mth.clamp(from, 0, rows - ROWS);
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int n = from * COLUMNS + i, x = leftPos + X + i % COLUMNS * SIZE, y = topPos + Y + i / COLUMNS * SIZE;
            boolean lit = Ui.over(mouseX, mouseY, x, y, SIZE, SIZE);
            Ui.sprite(g, n >= fields ? "choice_off" : lit ? "card_lit" : "inset", x, y, SIZE - 1, SIZE - 1);
            if (n >= all.size()) continue;
            RingItem.Heap h = c.heaps().get(all.get(n));
            g.renderItem(h.item(), x + 1, y + 1);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            Component count = Component.literal(amount(h.count()));
            Ui.small(g, count, x + SIZE - 2 - font.width(count) * 0.75F, y + 12, h.count() >= rank().most ? 0xFFFFB060 : 0xFFFFFFFF, false);
            g.pose().popPose();
        }
        if (rows > ROWS) {
            int h = ROWS * SIZE - 1, bar = Math.max(10, h * ROWS / rows), x = leftPos + X + COLUMNS * SIZE + 2, y = topPos + Y;
            g.fill(x, y, x + 4, y + h, 0xFF17131A);
            g.fill(x, y + (h - bar) * from / (rows - ROWS), x + 4, y + (h - bar) * from / (rows - ROWS) + bar, Ui.DIM_GOLD);
        }
        Ui.small(g, text("room", c.heaps().size(), fields, String.format("%,d", rank().most)), leftPos + imageWidth / 2F, topPos + imageHeight - 11, Ui.MUTED, true);
        for (var s : menu.slots) if (s.x >= 0) Ui.sprite(g, "inset", leftPos + s.x - 1, topPos + s.y - 1, 18, 18);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        int over = over(mouseX, mouseY);
        if (over < 0 || !menu.getCarried().isEmpty()) return;
        RingItem.Heap h = contents().heaps().get(over);
        List<Component> lines = new ArrayList<>(getTooltipFromItem(minecraft, h.item()));
        lines.add(1, text("heap", String.format("%,d", h.count())).copy().withStyle(net.minecraft.ChatFormatting.AQUA));
        lines.add(text("hands").copy().withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        g.renderComponentTooltip(font, lines, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int over = over(mx, my);
        if (over == -2 || button > 1) return super.mouseClicked(mx, my, button);
        if (!menu.getCarried().isEmpty()) act(button == 0 ? Act.STORE : Act.ONE, 0);
        else if (over >= 0) act(hasShiftDown() ? Act.QUICK : button == 0 ? Act.TAKE : Act.HALF, over);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) { return over(mx, my) != -2 || super.mouseReleased(mx, my, button); }

    @Override
    public boolean mouseScrolled(double mx, double my, double sideways, double up) {
        from -= (int) Math.signum(up);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (search.isFocused() && key != 256) return search.keyPressed(key, scan, modifiers) || true;
        return super.keyPressed(key, scan, modifiers);
    }
}
