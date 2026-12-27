package dev.endlessheavens.client.screen;

import dev.endlessheavens.cultivation.Birth;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.network.Network;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** The first choice of a new character: a world on top, the lives in it on the left, and the chosen one on the right. */
public class BirthScreen extends Screen implements Ui.Framed {
    private static final int W = 344, H = 214, LIST = 122, RIGHT = LIST + 22;
    private Birth chosen;
    private int left, top;

    public BirthScreen() { this(Birth.BEGGAR); }

    public BirthScreen(Birth chosen) {
        super(Component.translatable("screen.endlessheavens.birth"));
        this.chosen = chosen;
    }

    private void choose(Birth b) {
        chosen = b;
        rebuildWidgets();
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = Math.max(12, (height - H) / 2 + 4);
        for (int i = 0; i < 2; i++) {
            boolean above = i == 1;
            InkButton tab = addRenderableWidget(new InkButton(left + 11 + i * (LIST / 2 + 1), top + 14, LIST / 2, 18, Component.translatable("birth.endlessheavens.world." + i), InkButton.Look.TAB, () -> {
                if (chosen.above != above) choose(Birth.values()[(chosen.ordinal() + Birth.values().length / 2) % Birth.values().length]);
            }));
            tab.selected = chosen.above == above;
        }
        int y = top + 38;
        for (Birth.Wealth wealth : Birth.Wealth.values()) {
            y += 11;
            for (Birth b : Birth.values()) if (b.above == chosen.above && b.wealth == wealth) {
                InkButton button = addRenderableWidget(new InkButton(left + 11, y, LIST, 17, b.displayName(), InkButton.Look.CHOICE, () -> choose(b)));
                button.selected = b == chosen;
                y += 18;
            }
            y += 3;
        }
        int x = left + RIGHT, wide = W - RIGHT - 11;
        addRenderableWidget(new InkButton(x, top + H - 29, wide / 2 - 2, 18, Component.translatable("screen.endlessheavens.birth.fate"), () -> begin(-1)));
        addRenderableWidget(new InkButton(x + wide / 2 + 2, top + H - 29, wide / 2 - 2, 18, Component.translatable("screen.endlessheavens.birth.begin"), InkButton.Look.MAIN, () -> begin(chosen.ordinal())));
    }

    private void begin(int choice) {
        Network.send(Network.Action.BIRTH, choice, 0);
        minecraft.setScreen(null);
    }

    /** It can also be decided later. */
    @Override
    public void onClose() {
        super.onClose();
        minecraft.gui.getChat().addMessage(Component.translatable("message.endlessheavens.birth.later", Component.keybind("key.endlessheavens.screen")));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fillGradient(0, 0, width, height, 0xC0080610, 0xE0080610);
        Ui.panel(g, left, top, W, H);
        Ui.inset(g, left + RIGHT, top + 14, W - RIGHT - 11, H - 48);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        Ui.plate(g, title, width / 2, top - 8);
        int y = top + 38;
        for (Birth.Wealth wealth : Birth.Wealth.values()) {
            Ui.heading(g, wealth.displayName(), left + 13, y + 1, LIST - 4);
            y += 50;
        }
        int x = left + RIGHT + 8, wide = W - RIGHT - 27;
        y = top + 21;
        g.drawString(font, chosen.displayName(), x, y, Ui.GOLD);
        y += 12;
        Component home = Component.translatable("city.endlessheavens." + (chosen.above ? "sky_" : "") + "kind." + chosen.home);
        Ui.small(g, Component.translatable("screen.endlessheavens.birth.home", home), x, y, Ui.TEXT, false);
        Ui.small(g, Component.translatable("screen.endlessheavens.birth.realm", Component.translatable("stage.endlessheavens." + chosen.stage, chosen.realm.displayName())), x, y + 9, Ui.TEXT, false);
        List<ItemStack> goods = new ArrayList<>(chosen.goods());
        if (chosen.stones > 0) goods.addFirst(new ItemStack(ModItems.SPIRIT_STONE.get(), chosen.stones));
        if (chosen.knows() != null) goods.add(ModItems.scroll(chosen.knows()));
        y += 20;
        ItemStack over = null;
        for (int i = 0; i < goods.size(); i++) {
            int ix = x + i * 19;
            Ui.sprite(g, "card", ix - 1, y - 1, 18, 18);
            g.renderItem(goods.get(i), ix, y);
            g.renderItemDecorations(font, goods.get(i), ix, y);
            if (Ui.over(mx, my, ix, y, 16, 16)) over = goods.get(i);
        }
        y += 23;
        String[] text = chosen.story(Component.translatable("screen.endlessheavens.birth.here")).getString().split("\n\n");
        int room = top + H - 38 - y;
        for (float scale = 0.75F; ; scale -= 0.05F) { // long languages get smaller letters
            List<List<FormattedCharSequence>> parts = new ArrayList<>();
            int lines = 0;
            for (String paragraph : text) {
                parts.add(font.split(Component.literal(paragraph), (int) (wide / scale)));
                lines += parts.getLast().size();
            }
            float step = 10.5F * scale;
            if (lines * step + 3 * parts.size() > room && scale > 0.51F) continue;
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(scale, scale, 1);
            float at = 0;
            for (List<FormattedCharSequence> part : parts) {
                for (FormattedCharSequence line : part) {
                    g.drawString(font, line, 0F, at, Ui.TEXT, true);
                    at += 10.5F;
                }
                at += 3 / scale;
            }
            g.pose().popPose();
            break;
        }
        if (over != null) g.renderTooltip(font, over, mx, my);
    }
}
