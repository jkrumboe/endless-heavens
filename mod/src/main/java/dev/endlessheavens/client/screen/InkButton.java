package dev.endlessheavens.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class InkButton extends Button {
    /** What it looks like. MAIN: the one button a page is about. CHOICE: a line in a list, with the text on the left. */
    public enum Look { NORMAL, MAIN, TAB, CHOICE }

    /** Drawn highlighted, for example as the current tab. */
    public boolean selected;
    public ItemStack icon = ItemStack.EMPTY;
    private final Look look;

    public InkButton(int x, int y, int w, int h, Component text, Runnable onPress) { this(x, y, w, h, text, Look.NORMAL, onPress); }

    public InkButton(int x, int y, int w, int h, Component text, Look look, Runnable onPress) {
        super(x, y, w, h, text, b -> onPress.run(), DEFAULT_NARRATION);
        this.look = look;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
        // The keyboard focus only counts while the keyboard is used, or a clicked button would stay lit.
        boolean lit = active && (isHovered() || isFocused() && net.minecraft.client.Minecraft.getInstance().getLastInputType().isKeyboard());
        String name = switch (look) {
            case TAB -> selected ? "tab_selected" : lit ? "tab_lit" : "tab";
            case CHOICE -> !active ? "choice_off" : lit || selected ? "choice_lit" : "choice";
            case MAIN -> !active ? "button_off" : lit ? "button_main_lit" : "button_main";
            case NORMAL -> !active ? "button_off" : lit || selected ? "button_lit" : "button";
        };
        Ui.sprite(g, name, getX(), getY(), width, height);
        int color = !active ? 0xFF7C7478 : selected || lit ? 0xFFFFF4D6 : look == Look.TAB ? Ui.MUTED : Ui.TEXT, y = getY() + (height - 8) / 2;
        if (look == Look.CHOICE) {
            int x = getX() + 8;
            if (!icon.isEmpty()) {
                g.renderItem(icon, getX() + 4, getY() + (height - 16) / 2);
                g.renderItemDecorations(Ui.font(), icon, getX() + 4, getY() + (height - 16) / 2);
                x = getX() + 25;
            } else {
                int d = getY() + height / 2, c = active ? lit ? 0xFFFFE2A0 : Ui.GOLD : 0xFF5A5250;
                for (int i = 0; i < 3; i++) g.fill(x - 1 + i, d - i, x + i, d + i + 1, c); // a small diamond
                for (int i = 0; i < 2; i++) g.fill(x + 2 + i, d - 1 + i, x + 3 + i, d + 2 - i, c);
                x += 9;
            }
            Ui.line(g, getMessage(), x, y, getX() + width - 5 - x, color);
        } else if (look == Look.TAB && Ui.font().width(getMessage()) > width - 6) Ui.small(g, getMessage(), getX() + width / 2F, y + 2, color, true);
        else if (Ui.font().width(getMessage()) > width - 2) Ui.line(g, getMessage(), getX() + 4, y, width - 8, color);
        else g.drawCenteredString(Ui.font(), getMessage(), getX() + width / 2, y + (look == Look.TAB ? 1 : 0), color);
    }
}
