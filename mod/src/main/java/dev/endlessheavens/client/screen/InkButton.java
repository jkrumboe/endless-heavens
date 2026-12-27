package dev.endlessheavens.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class InkButton extends Button {
    /** Drawn highlighted, for example as the current tab. */
    public boolean selected;

    public InkButton(int x, int y, int w, int h, Component text, Runnable onPress) {
        super(x, y, w, h, text, b -> onPress.run(), DEFAULT_NARRATION);
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
        boolean lit = active && (selected || isHoveredOrFocused());
        g.fill(getX(), getY(), getX() + width, getY() + height, !active ? 0xC0201C24 : lit ? 0xF05A4620 : 0xF02C2632);
        g.renderOutline(getX(), getY(), width, height, lit ? Ui.GOLD : Ui.DIM_GOLD);
        g.drawCenteredString(Ui.font(), getMessage(), getX() + width / 2, getY() + (height - 8) / 2, active ? 0xE9E1CF : 0x6A6470);
    }
}
