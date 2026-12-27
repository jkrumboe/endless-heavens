package dev.endlessheavens.client.screen;

import dev.endlessheavens.network.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;

/** A conversation: portrait and text on top, answers below. */
public class DialogueScreen extends Screen {
    /** The portrait shows no name tag. */
    public static boolean drawingPortrait;
    private static final int W = 300;
    private final Network.DialoguePayload page;
    private int left, top, h, textHeight, row;

    public DialogueScreen(Network.DialoguePayload page) {
        super(page.name());
        this.page = page;
    }

    private LivingEntity speaker() {
        return Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(page.speaker()) instanceof LivingEntity e ? e : null;
    }

    private int textX() { return speaker() == null ? 12 : 72; }

    @Override
    protected void init() {
        left = (width - W) / 2;
        textHeight = Math.max(speaker() == null ? 20 : 56, font.split(page.text(), W - textX() - 12).size() * 10 + 2);
        row = Math.clamp((height - 44 - textHeight) / Math.max(1, page.options().size()), 12, 19);
        h = 34 + textHeight + page.options().size() * row + 6;
        top = (height - h) / 2;
        for (int i = 0; i < page.options().size(); i++) {
            int index = i;
            InkButton b = addRenderableWidget(new InkButton(left + 10, top + 34 + textHeight + i * row, W - 20, row - 2, page.options().get(i), () -> {
                Minecraft.getInstance().setScreen(null); // the server sends the next page, if there is one
                Network.send(Network.Action.DIALOGUE, index, 0);
            }));
            b.active = (page.enabled() >> i & 1) != 0;
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        Ui.panel(g, left, top, W, h);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        LivingEntity speaker = speaker();
        if (speaker != null) {
            Ui.inset(g, left + 10, top + 10, 54, textHeight + 16);
            drawingPortrait = true;
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, left + 11, top + 11, left + 63, top + 25 + textHeight, 30, 0.1F, mouseX, mouseY, speaker);
            drawingPortrait = false;
        }
        g.drawString(font, title, left + textX(), top + 12, Ui.GOLD);
        for (int i = 0; i < page.icons().size(); i++) {
            var icon = page.icons().get(i);
            int y = top + 34 + textHeight + i * row;
            if (icon.isEmpty()) continue;
            g.renderItem(icon, left + 13, y);
            g.renderItemDecorations(font, icon, left + 13, y);
        }
        Ui.paragraph(g, page.text(), left + textX(), top + 27, W - textX() - 12, Ui.TEXT);
        int over = (mouseY - top - 34 - textHeight) / row;
        if (mouseX > left + 10 && mouseX < left + 40 && mouseY > top + 34 + textHeight && over < page.icons().size() && !page.icons().get(over).isEmpty()) {
            g.renderTooltip(font, page.icons().get(over), mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
