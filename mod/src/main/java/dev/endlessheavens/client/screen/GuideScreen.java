package dev.endlessheavens.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.item.Guide;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** The guide: chapters with pictures, a page for everything there is, and a search over all of them. */
public class GuideScreen extends Screen implements Ui.Framed {
    /** What helps most in each realm. */
    private static final int[][] NOW = {{1, 67}, {63, 26}, {3, 70}, {33, 64}, {37, 34}, {59, 36}, {60, 53}, {61, 62}};
    private static final int PICTURE_W = 400, PICTURE_H = 150, LIST = 134, ROW = 15;
    private static int lastPage = -1;

    private final ResourceLocation[] pictures = new ResourceLocation[Guide.PAGES];
    /** -1: the table of contents. */
    private int page = lastPage;
    private int left, top, w, h, listScroll, scroll, most;
    private String words = "";
    private EditBox search;

    public GuideScreen() {
        super(Component.translatable("screen.endlessheavens.tab.guide"));
        for (int i = 0; i < Guide.PAGES; i++) pictures[i] = EndlessHeavens.id("textures/gui/guide/" + i + ".png");
    }

    /** For links from elsewhere and for pictures. */
    public void guidePage(int page) {
        this.page = lastPage = page;
        scroll = 0;
        words = "";
        if (minecraft != null) rebuildWidgets();
    }

    private static Component text(String key, Object... args) { return Component.translatable("guide.endlessheavens." + key, args); }
    private static int chapterOf(int page) {
        for (int i = 0; i < Guide.CHAPTERS.length; i++) for (int p : Guide.CHAPTERS[i]) if (p == page) return i;
        return 0;
    }

    /** What the list on the left shows: a chapter, or everything that was found. */
    private List<Integer> listed() {
        List<Integer> all = new ArrayList<>();
        String wanted = words.toLowerCase(Locale.ROOT).trim();
        if (wanted.isEmpty()) {
            for (int p : Guide.CHAPTERS[chapterOf(page)]) all.add(p);
            return all;
        }
        for (int part = 0; part < 2; part++) for (int[] c : Guide.CHAPTERS) for (int p : c) // titles first
            if (!all.contains(p) && text(p + (part == 0 ? ".title" : ".text")).getString().toLowerCase(Locale.ROOT).contains(wanted)) all.add(p);
        return all;
    }
    private boolean contents() { return page < 0 && words.isBlank(); }

    @Override
    protected void init() {
        w = Math.min(width - 16, 440);
        h = Math.min(height - 26, 262);
        left = (width - w) / 2;
        top = (height - h) / 2 + 6;
        search = addRenderableWidget(new EditBox(font, left + w - 118, top + 13, 104, 14, text("search")));
        search.setHint(text("search"));
        search.setValue(words);
        search.setResponder(s -> {
            if (s.equals(words)) return;
            boolean was = contents();
            words = s;
            listScroll = scroll = 0;
            List<Integer> found = listed();
            if (!s.isBlank() && !found.isEmpty()) page = found.getFirst();
            if (was != contents()) {
                rebuildWidgets();
                setFocused(search);
                search.setFocused(true);
                search.moveCursorToEnd(false);
            }
        });
        if (contents()) return;
        addRenderableWidget(new InkButton(left + 10, top + 12, LIST - 4, 15, text("contents"), () -> guidePage(-1)));
        addRenderableWidget(new InkButton(left + LIST + 16, top + h - 23, 50, 14, Component.literal("\u25c0"), () -> turn(-1)));
        addRenderableWidget(new InkButton(left + w - 62, top + h - 23, 50, 14, Component.literal("\u25b6"), () -> turn(1)));
    }

    /** The next page in the order of the chapters. */
    private void turn(int by) {
        List<Integer> all = new ArrayList<>();
        for (int[] c : Guide.CHAPTERS) for (int p : c) all.add(p);
        guidePage(all.get(Math.floorMod(all.indexOf(page) + by, all.size())));
    }

    private void picture(GuiGraphics g, int page, int x, int y, int wide, int high) {
        RenderSystem.enableBlend();
        g.fill(x - 1, y - 1, x + wide + 1, y + high + 1, Ui.DIM_GOLD);
        int cut = Math.min(PICTURE_W, PICTURE_H * wide / high), down = Math.min(PICTURE_H, PICTURE_W * high / wide);
        g.blit(pictures[page], x, y, wide, high, (PICTURE_W - cut) / 2F, (PICTURE_H - down) / 2F, cut, down, PICTURE_W, PICTURE_H);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.renderBackground(g, mouseX, mouseY, partial);
        Ui.panel(g, left, top, w, h);
        Ui.plate(g, contents() ? title : text("chapter." + chapterOf(page)), width / 2, top - 9);
        if (contents()) chapters(g, mouseX, mouseY);
        else page(g, mouseX, mouseY);
    }

    // --- Contents ---

    private int cardW() { return (w - 20 - 3 * 6) / 4; }
    private int cardH() { return (h - 62 - 2 * 6) / 3; }
    private int cardX(int i) { return left + 10 + i % 4 * (cardW() + 6); }
    private int cardY(int i) { return top + 32 + i / 4 * (cardH() + 6); }
    private int[] now() { return NOW[Math.min(NOW.length - 1, dev.endlessheavens.cultivation.Realm.of(minecraft.player).ordinal())]; }
    private int nowX(int i) { return left + 10 + font.width(text("now")) + 8 + i * ((w - 28 - font.width(text("now"))) / 2); }

    private void chapters(GuiGraphics g, int mouseX, int mouseY) {
        Ui.line(g, text("hello"), left + 12, top + 16, w - 140, Ui.MUTED);
        for (int i = 0; i < Guide.CHAPTERS.length; i++) {
            int x = cardX(i), y = cardY(i), high = cardH() - 14;
            boolean over = Ui.over(mouseX, mouseY, x, y, cardW(), cardH());
            Ui.sprite(g, over ? "card_lit" : "card", x, y, cardW(), cardH());
            picture(g, Guide.CHAPTERS[i][0], x + 4, y + 4, cardW() - 8, high - 4);
            Component name = text("chapter." + i);
            if (font.width(name) <= cardW() - 6) g.drawCenteredString(font, name, x + cardW() / 2, y + high + 3, over ? 0xFFFFF4D6 : Ui.GOLD);
            else Ui.small(g, name, x + cardW() / 2F, y + high + 4, over ? 0xFFFFF4D6 : Ui.GOLD, true);
        }
        int y = top + h - 20, wide = (w - 28 - font.width(text("now"))) / 2 - 6;
        g.drawString(font, text("now"), left + 12, y, Ui.MUTED);
        for (int i = 0; i < 2; i++) Ui.line(g, Component.literal("\u2756 ").append(text(now()[i] + ".title")), nowX(i), y, wide, Ui.over(mouseX, mouseY, nowX(i), y - 3, wide, 14) ? 0xFFFFF4D6 : Ui.QI);
    }

    // --- A page ---

    private int listRows() { return (h - 44) / ROW; }

    private void page(GuiGraphics g, int mouseX, int mouseY) {
        List<Integer> all = listed();
        listScroll = Mth.clamp(listScroll, 0, Math.max(0, all.size() - listRows()));
        for (int i = 0; i < listRows() && i + listScroll < all.size(); i++) {
            int p = all.get(i + listScroll), y = top + 32 + i * ROW;
            boolean over = Ui.over(mouseX, mouseY, left + 10, y, LIST - 4, ROW - 1);
            Ui.sprite(g, p == page || over ? "choice_lit" : "choice", left + 10, y, LIST - 4, ROW - 1);
            Ui.line(g, text(p + ".title"), left + 15, y + 3, LIST - 14, p == page ? 0xFFFFF4D6 : Ui.TEXT);
        }
        int x = left + LIST + 16, wide = w - LIST - 28;
        if (all.isEmpty()) {
            Ui.paragraph(g, text("nothing"), x, top + 40, wide, Ui.MUTED);
            return;
        }
        int high = Math.min(wide * PICTURE_H / PICTURE_W, h / 3), y = top + 32;
        picture(g, page, x, y, wide, high);
        g.fillGradient(x, y + high - 26, x + wide, y + high, 0x00100A10, 0xE0100A10);
        g.drawString(font, text(page + ".title"), x + 6, y + high - 12, 0xFFF6E3B4);
        y += high + 6;
        int bottom = top + h - 27;
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (String part : text(page + ".text").getString().split("\n")) {
            if (part.isBlank()) continue;
            if (!lines.isEmpty()) lines.add(null);
            lines.addAll(font.split(Component.literal(part), wide - 8));
        }
        int full = 0;
        for (var l : lines) full += l == null ? 4 : 10;
        most = Math.max(0, full - (bottom - y));
        scroll = Mth.clamp(scroll, 0, most);
        g.enableScissor(x, y, x + wide, bottom);
        int at = y - scroll;
        for (var l : lines) {
            if (l != null) g.drawString(font, l, x + 1, at, Ui.TEXT);
            at += l == null ? 4 : 10;
        }
        g.disableScissor();
        if (most > 0) {
            int room = bottom - y, bar = Math.max(12, room * room / full), bx = x + wide - 3;
            g.fill(bx, y, bx + 3, bottom, 0xFF17131A);
            g.fill(bx, y + (room - bar) * scroll / most, bx + 3, y + (room - bar) * scroll / most + bar, Ui.DIM_GOLD);
        }
        int[] c = Guide.CHAPTERS[chapterOf(page)];
        for (int i = 0; i < c.length; i++) if (c[i] == page) g.drawCenteredString(font, i + 1 + " / " + c.length, x + wide / 2, top + h - 20, 0xFF9A927F);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        int to = -1;
        if (contents()) {
            for (int i = 0; i < Guide.CHAPTERS.length; i++) if (Ui.over(mx, my, cardX(i), cardY(i), cardW(), cardH())) to = Guide.CHAPTERS[i][0];
            for (int i = 0; i < 2; i++) if (Ui.over(mx, my, nowX(i), top + h - 23, (w - 28 - font.width(text("now"))) / 2 - 6, 14)) to = now()[i];
        } else {
            List<Integer> all = listed();
            int row = my < top + 32 ? -1 : (int) (my - top - 32) / ROW;
            if (mx >= left + 10 && mx < left + LIST + 6 && row >= 0 && row < listRows() && row + listScroll < all.size()) to = all.get(row + listScroll);
        }
        if (to < 0) return false;
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1));
        boolean was = contents();
        page = lastPage = to;
        scroll = 0;
        if (was) rebuildWidgets();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sideways, double up) {
        if (contents()) return false;
        if (mx < left + LIST + 10) listScroll -= (int) Math.signum(up);
        else scroll = Mth.clamp(scroll - (int) (up * 14), 0, most);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!search.isFocused()) {
            if (dev.endlessheavens.client.EndlessHeavensClient.isScreenKey(key, scan)) {
                onClose();
                return true;
            }
            if (!contents() && (key == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT || key == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT)) {
                turn(key == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT ? -1 : 1);
                return true;
            }
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
