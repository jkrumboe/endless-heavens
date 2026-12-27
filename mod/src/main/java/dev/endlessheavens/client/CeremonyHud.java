package dev.endlessheavens.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.client.screen.Ui;
import dev.endlessheavens.cultivation.Constitution;
import dev.endlessheavens.cultivation.RootGrade;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.network.Network.CeremonyPayload;
import dev.endlessheavens.network.Network.CeremonyPayload.Stage;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** What the player sees while the testing stone looks into them: five runes, then the root, then the body. */
final class CeremonyHud {
    private static final int RUNES = 5, BAR = 26;
    private static final ResourceLocation SEAL = EndlessHeavens.id("textures/particle/seal_0.png");
    private static final long[] litAt = new long[RUNES];
    @Nullable private static Stage stage;
    @Nullable private static CeremonyPayload news, body;
    private static long begun, changed, revealed, bodyAt, ended;

    /** What the people around the stone say. It stands below the picture instead of in the chat. */
    private record Word(Component text, long at) {}
    private static final java.util.List<Word> words = new java.util.ArrayList<>();
    private static final int LINES = 3, SPOKEN = 7000;

    private CeremonyHud() {}

    /** Notes the words of the crowd as they arrive. They stay in the chat for later. */
    static void hear(Component message) {
        if (!isActive() || !isWord(message)) return;
        words.add(new Word(message, Util.getMillis()));
        if (words.size() > LINES) words.removeFirst();
    }

    private static boolean isWord(Component c) {
        return c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && (t.getKey().startsWith("dialogue.endlessheavens.crowd") || t.getKey().endsWith(".elder_comes"))
                || c.getSiblings().stream().anyMatch(CeremonyHud::isWord);
    }


    static void clear() {
        stage = null;
        news = body = null;
        words.clear();
    }

    static boolean isActive() { return stage != null; }

    static void show(CeremonyPayload p) {
        long now = Util.getMillis();
        Stage next = Stage.values()[Mth.clamp(p.stage(), 0, Stage.values().length - 1)];
        if (next == Stage.START) {
            clear();
            begun = now;
            java.util.Arrays.fill(litAt, 0);
            ended = revealed = bodyAt = 0;
        } else if (stage == null) return;
        stage = next;
        changed = now;
        if (next == Stage.END) {
            ended = now;
            return;
        }
        news = p;
        for (int i = 0; i < Math.min(p.lit(), RUNES); i++) if (litAt[i] == 0) litAt[i] = now;
        if (next == Stage.REVEAL) revealed = now;
        if (next == Stage.BODY) {
            body = p;
            bodyAt = now;
        }
    }

    private static float ease(long since, float millis) {
        float t = Mth.clamp((Util.getMillis() - since) / millis, 0, 1);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (stage == null || news == null || mc.player == null || mc.options.hideGui) return;
        float in = ease(begun, 700), out = ended == 0 ? 1 : 1 - ease(ended, 900), shown = Math.min(in, out);
        if (ended != 0 && out <= 0.01F) {
            clear();
            return;
        }
        int w = g.guiWidth(), h = g.guiHeight(), bar = Math.round(BAR * shown), foot = Math.round((BAR + 20) * shown);
        SpiritRoot element = SpiritRoot.values()[news.element()];
        int color = element.color;
        g.fill(0, 0, w, bar, 0xF00A080E);
        g.fill(0, h - foot, w, h, 0xF00A080E);
        g.fill(0, bar, w, bar + 1, Ui.fade(Ui.GOLD, shown));
        g.fill(0, h - foot - 1, w, h - foot, Ui.fade(Ui.GOLD, shown));
        if (stage == Stage.REVEAL && Util.getMillis() - revealed < 450) // the light blinds for a moment
            g.fill(0, 0, w, h, Ui.fade(0xFF000000 | color, (1 - (Util.getMillis() - revealed) / 450F) * (0.12F + 0.13F * Math.max(0, news.grade()))));
        if (shown < 0.1F) return;
        Component caption = Component.translatable("screen.endlessheavens.ceremony." + (stage == Stage.END && revealed == 0 ? "left" : stage == Stage.END ? "body" : stage.name().toLowerCase(java.util.Locale.ROOT)));
        g.drawCenteredString(mc.font, caption, w / 2, 9, Ui.fade(Ui.TEXT, shown));

        for (int i = 0; i < words.size(); i++) {
            Word word = words.get(i);
            float age = Util.getMillis() - word.at, a = Math.min(age / 300, (SPOKEN - age) / 800) * shown * (i == words.size() - 1 ? 1 : 0.6F);
            if (a > 0.05F) g.drawCenteredString(mc.font, word.text.getString().isEmpty() ? word.text : line(mc, word.text, w - 20), w / 2, h - 11 - 12 * (words.size() - 1 - i) - 3, Ui.fade(Ui.TEXT, a));
        }

        int gap = Math.min(44, w / 7), y = BAR + 26;
        for (int i = 0; i < RUNES; i++) rune(g, w / 2 + (i - RUNES / 2) * gap, y, i, color, shown);

        if (revealed == 0 || news.grade() < 0) return;
        RootGrade grade = RootGrade.values()[news.grade()];
        float a = ease(revealed, 700) * out;
        Component name = Component.translatable("screen.endlessheavens.ceremony.result", grade.displayName(), element.displayName());
        // A dark band behind the result, so that it can be read in front of the light
        int height = body == null || bodyAt == 0 ? 44 : 44 + Math.round(64 * ease(bodyAt, 500)), wide = Math.min(w / 2, 170);
        for (int i = 0; i < wide; i += 2) for (int s = -1; s <= 1; s += 2) {
            int x = w / 2 + s * i - (s < 0 ? 2 : 0);
            g.fill(x, y + 20, x + 2, y + 20 + height, Ui.fade(0xD0080610, a * Math.min(1, (1 - (float) i / wide) * 2.2F)));
        }
        big(g, name, w / 2, y + 27, Math.min(2.2F, (w - 30F) / mc.font.width(name)) * (1.35F - 0.35F * ease(revealed, 500)), grade.color, a);
        int line = y + 50;
        if (!news.minor().isEmpty()) {
            MutableComponent minor = Component.empty();
            for (int m : news.minor()) minor.append(minor.getSiblings().isEmpty() ? "" : "  ").append(SpiritRoot.values()[m].displayName());
            Component all = Component.translatable("screen.endlessheavens.root_minor", minor);
            g.drawCenteredString(mc.font, all, w / 2, line, Ui.fade(Ui.TEXT, a));
        }
        if (body == null || bodyAt == 0) return;
        Constitution c = Constitution.values()[Mth.clamp(body.body(), 0, Constitution.values().length - 1)];
        float b = ease(bodyAt, 700) * out;
        int by = line + 18, half = Math.min(w / 2 - 12, 120);
        g.fill(w / 2 - Math.round(half * b), by, w / 2 + Math.round(half * b), by + 1, Ui.fade(0xFF000000 | c.color, b));
        big(g, c.displayName(), w / 2, by + 7, 1.5F, c.color, b);
        g.drawCenteredString(mc.font, c.rarityName(), w / 2, by + 23, Ui.fade(Ui.MUTED, b));
        int ty = by + 35;
        for (var text : mc.font.split(c.description(), half * 2)) {
            g.drawCenteredString(mc.font, text, w / 2, ty, Ui.fade(Ui.TEXT, b));
            ty += 10;
        }
    }

    private static Component line(Minecraft mc, Component text, int width) {
        return mc.font.width(text) <= width ? text : Component.literal(mc.font.substrByWidth(text, width - 6).getString() + "\u2026");
    }

    private static void big(GuiGraphics g, Component text, int x, int y, float scale, int color, float alpha) {
        if (alpha < 0.05F) return;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawCenteredString(Ui.font(), text, 0, 0, Ui.fade(0xFF000000 | color, alpha));
        g.pose().popPose();
    }

    /** An empty ring that fills with a turning seal and a character. */
    private static void rune(GuiGraphics g, int x, int y, int i, int color, float shown) {
        boolean lit = litAt[i] != 0;
        float pop = lit ? ease(litAt[i], 450) : 0, size = 15 + (lit ? 5 * (1 - pop) : 0);
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, shown * (lit ? 0.5F : 0.22F));
        picture(g, SEAL, x, y, 15, Util.getMillis() / 40F * (i % 2 == 0 ? 1 : -1));
        if (lit) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            float r = (color >> 16 & 255) / 255F, gr = (color >> 8 & 255) / 255F, b = (color & 255) / 255F;
            float pulse = 0.85F + 0.15F * Mth.sin(Util.getMillis() / 260F + i);
            g.setColor(r, gr, b, shown * pulse);
            picture(g, SEAL, x, y, size, Util.getMillis() / 40F * (i % 2 == 0 ? 1 : -1));
            g.setColor(r, gr, b, shown);
            picture(g, EndlessHeavens.id("textures/particle/mote_0.png"), x, y, 13 + 16 * (1 - pop), 0);
            RenderSystem.defaultBlendFunc();
            g.setColor(1, 1, 1, shown * pop);
            picture(g, EndlessHeavens.id("textures/particle/rune_" + i * 2 + ".png"), x, y, 7.5F + 5 * (1 - pop), 0);
        }
        g.setColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
    }

    private static void picture(GuiGraphics g, ResourceLocation what, float x, float y, float half, float turn) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(turn));
        g.pose().scale(half / 32, half / 32, 1);
        g.blit(what, -32, -32, 0, 0, 64, 64, 64, 64);
        g.pose().popPose();
    }
}
