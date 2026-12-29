package dev.endlessheavens.client.screen;

import dev.endlessheavens.network.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;

/** A conversation: the speaker on the left, what they say next to them, the answers below. */
public class DialogueScreen extends Screen implements Ui.Framed {
    /** The portrait shows no name tag. */
    public static boolean drawingPortrait;
    private static final int W = 316, PORTRAIT = 62;
    private final Network.DialoguePayload page;
    private int left, top, h, textHeight, row, columns, answers;

    public DialogueScreen(Network.DialoguePayload page) {
        super(page.name());
        this.page = page;
    }

    private LivingEntity speaker() {
        return Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(page.speaker()) instanceof LivingEntity e ? e : null;
    }

    private int textX() { return speaker() == null ? 16 : PORTRAIT + 22; }

    @Override
    protected void init() {
        left = (width - W) / 2;
        int n = page.options().size();
        textHeight = Math.max(speaker() == null ? 14 : PORTRAIT + 2, font.split(page.text(), W - textX() - 16).size() * 10 + (speaker() == null ? 4 : 20));
        // long lists stand next to each other and only the last answer gets the whole width, but not if that hides words for which there is room
        boolean cut = page.options().stream().limit(Math.max(0, n - 1)).anyMatch(o -> font.width(o) > (W - 26) / 2 - 20);
        columns = n > 7 && !(cut && (height - 46 - textHeight) / n >= 14) ? 2 : 1;
        int rows = columns == 1 ? n : (n - 1 + 1) / 2 + 1;
        row = Math.clamp((height - 46 - textHeight) / Math.max(1, rows), 13, 21);
        answers = 26 + textHeight;
        h = answers + rows * row + 11;
        top = Math.max(10, (height - h) / 2 + 4);
        for (int i = 0; i < n; i++) {
            int index = i;
            boolean wide = columns == 1 || i == n - 1;
            int x = wide ? 0 : i % 2 * (W - 22) / 2, y = columns == 1 ? i : i == n - 1 ? rows - 1 : i / 2;
            InkButton b = addRenderableWidget(new InkButton(left + 11 + x, top + answers + y * row, wide ? W - 22 : (W - 26) / 2, row - 2, page.options().get(i), InkButton.Look.CHOICE, () -> {
                Minecraft.getInstance().setScreen(null); // the server sends the next page, if there is one
                Network.send(Network.Action.DIALOGUE, index, 0);
            }));
            b.active = (page.enabled() >> i & 1) != 0;
            if (i < page.icons().size()) b.icon = page.icons().get(i);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fillGradient(0, 0, width, height, 0x50080610, 0xB0080610);
        Ui.panel(g, left, top, W, h);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        LivingEntity speaker = speaker();
        if (speaker != null) {
            Ui.sprite(g, "card", left + 11, top + 16, PORTRAIT, textHeight + 4);
            drawingPortrait = true;
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, left + 13, top + 18, left + 9 + PORTRAIT, top + 18 + textHeight, 34, 0.2F, mouseX, mouseY, speaker);
            drawingPortrait = false;
        }
        Ui.plate(g, title, left + W / 2, top - 8);
        Ui.paragraph(g, page.text(), left + textX(), top + 20, W - textX() - 16, Ui.TEXT);
        for (var child : children()) if (child instanceof InkButton b && !b.icon.isEmpty() && Ui.over(mouseX, mouseY, b.getX(), b.getY(), 22, b.getHeight())) g.renderTooltip(font, b.icon, mouseX, mouseY);
            else if (child instanceof InkButton b && font.width(b.getMessage()) > b.getWidth() - (b.icon.isEmpty() ? 20 : 38) && Ui.over(mouseX, mouseY, b.getX(), b.getY(), b.getWidth(), b.getHeight())) g.renderTooltip(font, font.split(b.getMessage(), 220), mouseX, mouseY);
    }

    /** Walking away is an answer too, and the server has to know it. */
    @Override
    public void onClose() {
        Network.send(Network.Action.DIALOGUE, 99, 0);
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
