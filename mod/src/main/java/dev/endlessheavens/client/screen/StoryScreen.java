package dev.endlessheavens.client.screen;

import dev.endlessheavens.network.Network;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** The chronicle of a town, or the first chapter of a life. */
public class StoryScreen extends RollScreen {
    private static final int LINES = 10, MARGIN = 26;
    private final Network.StoryPayload story;
    private final List<List<FormattedCharSequence>> pages = new ArrayList<>();
    private int page;
    private InkButton next, close;

    public StoryScreen(Network.StoryPayload story) {
        super(story.title());
        this.story = story;
    }

    @Override
    protected void init() {
        super.init();
        pages.clear();
        for (Component part : story.text()) for (String paragraph : part.getString().split("\n\n")) { // paragraphs stay together if there is room
            List<FormattedCharSequence> lines = font.split(Component.literal(paragraph), W - 2 * MARGIN);
            if (pages.isEmpty() || !pages.getLast().isEmpty() && pages.getLast().size() + 1 + lines.size() > LINES) pages.add(new ArrayList<>());
            if (!pages.getLast().isEmpty()) pages.getLast().add(FormattedCharSequence.EMPTY);
            for (FormattedCharSequence line : lines) {
                if (pages.getLast().size() >= LINES) pages.add(new ArrayList<>());
                pages.getLast().add(line);
            }
        }
        page = Math.min(page, pages.size() - 1);
        next = addRenderableWidget(new InkButton(width / 2 - 104, top + H + 18, 100, 18, Component.translatable("screen.endlessheavens.page"), InkButton.Look.MAIN, () -> page = (page + 1) % pages.size()));
        close = addRenderableWidget(new InkButton(pages.size() > 1 ? width / 2 + 4 : width / 2 - 50, top + H + 18, 100, 18, Component.translatable("screen.endlessheavens.scroll_close"), this::onClose));
        update(isOpen());
    }

    @Override
    protected void update(boolean open) {
        close.visible = open;
        next.visible = open && pages.size() > 1;
    }

    @Override
    protected int light() { return 0xFFC8443A; }

    @Override
    protected void sheet(GuiGraphics g, int light) {
        Component name = title.copy().withStyle(s -> s.withBold(true));
        g.drawString(font, name, width / 2 - font.width(name) / 2, top + 20, INK, false);
        String line = story.line().getString(); // without colours: they are made for dark backgrounds
        float scale = Math.min(1, (W - 50F) / font.width(line));
        g.pose().pushPose();
        g.pose().translate(width / 2F, top + 31, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, line, -font.width(line) / 2, 0, PALE_INK, false);
        g.pose().popPose();
        g.fill(left + 60, top + 42, left + W - 60, top + 43, 0x80A07E54);
        int y = top + 49;
        for (FormattedCharSequence l : pages.get(page)) {
            g.drawString(font, l, left + MARGIN, y, INK, false);
            y += 10;
        }
        if (pages.size() > 1) Ui.small(g, Component.literal(page + 1 + " / " + pages.size()), left + W - 26, top + H - 22, PALE_INK, true);
    }
}
