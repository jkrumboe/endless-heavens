package dev.endlessheavens.craft;

import com.mojang.serialization.Codec;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** How well something was made. */
public enum Quality implements StringRepresentable {
    FLAWED(0.6F, 1.6F, 0x9A927F), COMMON(1, 1, 0xE9E1CF), FINE(1.4F, 0.6F, 0x7FD07F), HEAVENLY(2, 0, 0xFFD65C);

    public static final Codec<Quality> CODEC = StringRepresentable.fromEnum(Quality::values);
    public final float strength;
    /** How much of a pill's poison is left. */
    public final float poison;
    public final int color;

    Quality(float strength, float poison, int color) {
        this.strength = strength;
        this.poison = poison;
        this.color = color;
    }

    /** From a score of 0 to 100. Null means it failed. */
    @Nullable
    public static Quality of(int score) { return score < 35 ? null : score < 60 ? FLAWED : score < 80 ? COMMON : score < 93 ? FINE : HEAVENLY; }

    @Override
    public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    public Component displayName() { return Component.translatable("quality.endlessheavens." + getSerializedName()).withColor(color); }
}
