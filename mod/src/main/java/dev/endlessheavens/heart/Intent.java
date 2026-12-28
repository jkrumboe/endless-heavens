package dev.endlessheavens.heart;

import dev.endlessheavens.EndlessHeavens;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

/** What somebody's techniques are really about. Found by sitting in the right place, see {@link Intents}. */
public enum Intent {
    MOUNTAIN(0xC8A878), RIVER(0x6FB8E8), LEAF(0x9ACB6A), EDGE(0xE6ECF4), FLAME(0xFF8A3D), MOON(0xB8C4FF);

    /** Depth needed for each step after the first. */
    private static final int[] STEPS = {60, 200};
    public static final int DEEPEST = STEPS.length + 1;
    public final int color;

    Intent(int color) { this.color = color; }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public MutableComponent displayName() { return Component.translatable("intent.endlessheavens." + id()).withColor(color); }
    /** What it does to techniques. */
    public Component effect() { return Component.translatable("intent.endlessheavens." + id() + ".effect"); }
    public ResourceLocation icon() { return EndlessHeavens.id("textures/gui/intent/" + id() + ".png"); }

    @Nullable
    public static Intent byId(String id) {
        for (Intent i : values()) if (i.id().equals(id)) return i;
        return null;
    }

    /** 1 glimpsed, 2 understood, 3 embodied. */
    public static int step(float depth) { return depth >= STEPS[1] ? 3 : depth >= STEPS[0] ? 2 : 1; }
    public static Component stepName(int step) { return Component.translatable("intent.endlessheavens.step." + step); }
    /** Part of the way to the next step. */
    public static float progress(float depth) {
        int step = step(depth), from = step == 1 ? 0 : STEPS[step - 2];
        return step == DEEPEST ? 1 : (depth - from) / (STEPS[step - 1] - from);
    }
}
