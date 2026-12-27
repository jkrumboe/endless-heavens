package dev.endlessheavens.client.screen;

import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.network.Network.ShopEntry;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A shop: goods on the left, the chosen one with price and amount on the right, the purse on top. */
public class ShopScreen extends Screen implements Ui.Framed {
    private static final int W = 316, H = 214, CELL = 34, COLUMNS = 5, ROWS = 4, GRID_X = 10, GRID_Y = 60, SIDE = 194;
    private Network.ShopPayload shop;
    private int left, top, scroll, amount = 1;
    private int chosen;
    private boolean selling, left_;
    private InkButton less, more, most, deal;

    public ShopScreen(Network.ShopPayload shop) {
        super(shop.head().name());
        this.shop = shop;
    }

    /** After a purchase: the same shop with new numbers. The choice stays where it was. */
    public void update(Network.ShopPayload next) {
        boolean same = next.head().name().equals(shop.head().name());
        shop = next;
        if (!same) {
            selling = false;
            chosen = scroll = 0;
        }
        amount = 1;
        chosen = Math.max(0, Math.min(chosen, entries().size() - 1));
        rebuildWidgets();
    }

    private List<ShopEntry> entries() { return selling ? shop.wanted() : shop.goods(); }
    private ShopEntry entry() { return chosen >= 0 && chosen < entries().size() ? entries().get(chosen) : null; }
    private boolean stones() { return shop.head().currency() == 0; }
    private boolean trades() { return (shop.flags() & 1) != 0; }

    /** How often the chosen thing can be bought or sold right now. */
    private int limit() {
        ShopEntry e = entry();
        if (e == null) return 0;
        return Math.min(64, selling || e.price() == 0 ? e.most() : Math.min(e.most(), shop.head().balance() / e.price()));
    }

    private LivingEntity seller() { return Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(shop.head().seller()) instanceof LivingEntity e ? e : null; }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = Math.max(2, (height - H) / 2);
        if (trades()) for (int i = 0; i < 2; i++) {
            boolean sell = i == 1;
            InkButton tab = new InkButton(left + GRID_X + i * 62, top + GRID_Y - 18, 60, 18, Component.translatable("screen.endlessheavens.shop." + (sell ? "sell" : "buy")), InkButton.Look.TAB, () -> {
                selling = sell;
                chosen = scroll = 0;
                amount = 1;
                rebuildWidgets();
            });
            tab.selected = sell == selling;
            addRenderableWidget(tab);
        }
        int x = left + SIDE + 6, y = top + H - 52;
        less = addRenderableWidget(new InkButton(x, y, 16, 16, Component.literal("-"), () -> amount(amount - step())));
        more = addRenderableWidget(new InkButton(x + 42, y, 16, 16, Component.literal("+"), () -> amount(amount + step())));
        most = addRenderableWidget(new InkButton(x + 61, y, 39, 16, Component.translatable("screen.endlessheavens.shop.max"), () -> amount(limit())));
        deal = addRenderableWidget(new InkButton(x, top + H - 32, 100, 20, Component.translatable("screen.endlessheavens.shop." + (selling ? "sell" : "buy")), InkButton.Look.MAIN, this::deal));
        addRenderableWidget(new InkButton(left + GRID_X + 126, top + GRID_Y - 18, 54, 16, Component.translatable("screen.endlessheavens.shop." + ((shop.flags() & 2) != 0 ? "back" : "leave")), this::onClose));
        amount(amount);
    }

    private static int step() { return hasShiftDown() ? 10 : 1; }

    private void amount(int n) {
        amount = Math.max(1, Math.min(n, Math.max(1, limit())));
        ShopEntry e = entry();
        less.visible = more.visible = most.visible = e != null && e.most() > 1;
        less.active = amount > 1;
        more.active = most.active = amount < limit();
        deal.visible = e != null;
        deal.active = limit() > 0;
    }

    private void deal() {
        if (limit() > 0) Network.send(selling ? Network.Action.SELL : Network.Action.BUY, chosen, amount);
    }

    private int cellAt(double mx, double my) {
        int x = (int) Math.floor((mx - left - GRID_X) / (CELL + 2)), y = (int) Math.floor((my - top - GRID_Y - 3) / (CELL + 2));
        int i = (y + scroll) * COLUMNS + x;
        return x >= 0 && x < COLUMNS && y >= 0 && y < ROWS && i < entries().size() ? i : -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int cell = cellAt(mx, my);
        if (cell < 0) return super.mouseClicked(mx, my, button);
        chosen = cell;
        amount = 1;
        amount(hasShiftDown() ? limit() : 1);
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.3F));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (mx > left + SIDE && entry() != null) amount(amount + (int) Math.signum(dy) * step());
        else scroll = Math.clamp(scroll - (int) Math.signum(dy), 0, Math.max(0, (entries().size() + COLUMNS - 1) / COLUMNS - ROWS));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderTransparentBackground(g);
        Ui.panel(g, left, top, W, H);
        Ui.inset(g, left + GRID_X - 2, top + GRID_Y, COLUMNS * (CELL + 2) + 2, ROWS * (CELL + 2) + 4 - 0);
        Ui.inset(g, left + SIDE, top + 42, W - SIDE - 8, H - 50);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        Network.ShopHead head = shop.head();
        LivingEntity seller = seller();
        int text = left + 14;
        if (seller != null) {
            Ui.inset(g, left + 9, top + 8, 30, 32);
            DialogueScreen.drawingPortrait = true;
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, left + 10, top + 9, left + 38, top + 39, 28, 0.55F, mx, my, seller);
            DialogueScreen.drawingPortrait = false;
            text = left + 44;
        }
        // The purse
        String balance = String.valueOf(head.balance());
        int purse = Math.max(48, font.width(balance) + 28), px = left + W - 10 - purse;
        Ui.sprite(g, "purse", px, top + 9, purse, 18);
        currency(g, px + 5, top + 10);
        g.drawString(font, balance, px + purse - 8 - font.width(balance), top + 14, 0xFFFFE9B0);
        Ui.small(g, Component.translatable("screen.endlessheavens.shop.balance." + head.currency()), px + purse / 2F, top + 30, Ui.MUTED, true);

        Ui.line(g, head.name(), text, top + 11, px - text - 6, Ui.GOLD);
        int gy = top + 23;
        for (var line : font.split(head.greeting(), (int) ((px - text - 6) / 0.75F))) {
            if (gy > top + 35) break;
            g.pose().pushPose();
            g.pose().translate(text, gy, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.drawString(font, line, 0, 0, Ui.MUTED);
            g.pose().popPose();
            gy += 8;
        }

        List<ShopEntry> all = entries();
        if (all.isEmpty()) Ui.paragraph(g, Component.translatable("screen.endlessheavens.shop.nothing_" + (selling ? "wanted" : "goods")), left + GRID_X + 8, top + GRID_Y + 12, COLUMNS * CELL - 10, Ui.MUTED);
        int over = cellAt(mx, my);
        for (int i = Math.max(0, all.size() - scroll * COLUMNS); i < ROWS * COLUMNS; i++) { // empty places on the shelf
            int x = left + GRID_X + i % COLUMNS * (CELL + 2), y = top + GRID_Y + 3 + i / COLUMNS * (CELL + 2);
            g.fill(x, y, x + CELL, y + CELL, 0x30000000);
            g.renderOutline(x, y, CELL, CELL, 0x306E5A2E);
        }
        for (int i = scroll * COLUMNS; i < Math.min(all.size(), (scroll + ROWS) * COLUMNS); i++) cell(g, all.get(i), i, left + GRID_X + i % COLUMNS * (CELL + 2), top + GRID_Y + 3 + (i / COLUMNS - scroll) * (CELL + 2), i == over);
        int rows = (all.size() + COLUMNS - 1) / COLUMNS;
        if (rows > ROWS) {
            int track = ROWS * (CELL + 2) - 4, y = top + GRID_Y + 4;
            g.fill(left + SIDE - 4, y, left + SIDE - 2, y + track, 0x60000000);
            g.fill(left + SIDE - 4, y + track * scroll / rows, left + SIDE - 2, y + track * (scroll + ROWS) / rows, Ui.GOLD);
        }
        details(g, entry());
        if (over >= 0) g.renderTooltip(font, all.get(over).item(), mx, my);
    }

    private void currency(GuiGraphics g, int x, int y) {
        if (stones()) g.renderItem(new ItemStack(ModItems.SPIRIT_STONE.get()), x, y);
        else Ui.picture(g, "contribution", x, y, 16, 16);
    }

    private boolean canPay(ShopEntry e, int n) { return selling || shop.head().balance() >= e.price() * n; }

    private void cell(GuiGraphics g, ShopEntry e, int i, int x, int y, boolean over) {
        boolean open = e.most() > 0;
        Ui.sprite(g, i == chosen ? "card_selected" : over ? "card_lit" : open ? "card" : "card_off", x, y, CELL, CELL);
        g.renderItem(e.item(), x + 9, y + 4);
        g.renderItemDecorations(font, e.item(), x + 9, y + 4);
        if (!open) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x + 1, y + 1, x + CELL - 1, y + 22, 0xA0141018);
            g.pose().popPose();
        }
        Component price = Component.literal(String.valueOf(e.price()));
        float w = font.width(price) * 0.75F + 9, px = x + (CELL - w) / 2;
        g.pose().pushPose();
        g.pose().translate(px - 1, y + 23, 0);
        g.pose().scale(0.5F, 0.5F, 1);
        currency(g, 0, 0);
        g.pose().popPose();
        Ui.small(g, price, px + 9, y + 24.5F, !open ? 0xFF7C7478 : canPay(e, 1) ? 0xFFFFE9B0 : Ui.BAD, false);
    }

    private void details(GuiGraphics g, ShopEntry e) {
        int x = left + SIDE + 6, y = top + 48, w = W - SIDE - 20;
        if (e == null) {
            Ui.paragraph(g, Component.translatable("screen.endlessheavens.shop.choose"), x, y, w, Ui.MUTED);
            return;
        }
        Ui.sprite(g, "card", x, y, 28, 28);
        g.pose().pushPose();
        g.pose().translate(x + 2, y + 2, 0);
        g.pose().scale(1.5F, 1.5F, 1);
        g.renderItem(e.item(), 0, 0);
        g.pose().popPose();
        int ny = y + 1;
        var name = Component.empty().append(e.item().getHoverName());
        if (e.item().getCount() > 1) name.append(" \u00d7" + e.item().getCount());
        for (var line : font.split(name, w - 32)) {
            if (ny > y + 22) break;
            g.drawString(font, line, x + 32, ny, 0xFFFFFFFF);
            ny += 10;
        }
        y += 32;
        int bottom = top + H - 78 + (e.most() > 1 ? 0 : 18);
        List<Component> lines = e.item().getTooltipLines(Item.TooltipContext.of(minecraft.level), minecraft.player, TooltipFlag.NORMAL);
        g.enableScissor(x, y, x + w, bottom);
        for (int i = 1; i < lines.size() && y < bottom; i++) for (var line : font.split(lines.get(i), (int) (w / 0.75F))) {
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.drawString(font, line, 0, 0, Ui.MUTED);
            g.pose().popPose();
            y += 8;
        }
        g.disableScissor();
        int py = top + H - 73;
        if (!e.note().getString().isEmpty()) {
            Ui.paragraph(g, e.note(), x, py + 8, w, Ui.BAD);
            return;
        }
        if (e.most() <= 1) py += 20;
        Component label = Component.translatable("screen.endlessheavens.shop." + (e.most() > 1 ? "total" : "each"));
        String total = String.valueOf(e.price() * amount);
        g.fill(x, py - 3, x + w, py - 2, 0x506E5A2E);
        g.drawString(font, label, x, py + 5, Ui.MUTED);
        g.drawString(font, total, x + w - 18 - font.width(total), py + 5, canPay(e, amount) ? 0xFFFFE9B0 : Ui.BAD);
        currency(g, x + w - 16, py);
        if (e.most() > 1) g.drawCenteredString(font, String.valueOf(amount), x + 29, top + H - 48, 0xFFFFFFFF);
        if (!canPay(e, 1) && e.most() > 0) Ui.small(g, Component.translatable("screen.endlessheavens.shop.poor"), x + w / 2F, top + H - 26 + 0, Ui.BAD, true);
    }

    @Override
    public void onClose() {
        if (!left_) Network.send(Network.Action.LEAVE_SHOP, (shop.flags() & 2) != 0 ? 1 : 0, 0);
        left_ = true;
        minecraft.setScreen(null);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    /** For screenshots. */
    public void show(boolean sell, int entry) {
        selling = sell;
        chosen = entry;
        rebuildWidgets();
    }
}
