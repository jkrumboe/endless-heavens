package dev.endlessheavens.own;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Buildings of a player's own sect. Each can stand once. */
public enum Hall {
    QUARTERS(10, 1), TRAINING(16, 1), LIBRARY(24, 2), GARDEN(20, 2), POOL(32, 3);

    /** Price in spirit stones and the sect level it needs. */
    public final int cost, level;

    Hall(int cost, int level) {
        this.cost = cost;
        this.level = level;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Component displayName() { return Component.translatable("hall.endlessheavens." + id()); }
    public Component effect() { return Component.translatable("hall.endlessheavens." + id() + ".text"); }
}
