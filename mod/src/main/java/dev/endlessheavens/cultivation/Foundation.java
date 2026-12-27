package dev.endlessheavens.cultivation;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** How cleanly a breakthrough was made. Kept forever, one per realm passed. */
public enum Foundation {
    FLAWED(-0.04, ChatFormatting.GRAY), SOLID(0.04, ChatFormatting.WHITE),
    PERFECT(0.09, ChatFormatting.AQUA), HEAVENLY(0.15, ChatFormatting.GOLD);

    /** Added to health, attack, Qi and technique damage. */
    public final double bonus;
    private final ChatFormatting color;

    Foundation(double bonus, ChatFormatting color) {
        this.bonus = bonus;
        this.color = color;
    }

    public static Foundation fromScore(double score) {
        return score >= 85 ? HEAVENLY : score >= 62 ? PERFECT : score >= 35 ? SOLID : FLAWED;
    }

    public Component displayName() {
        return Component.translatable("foundation.endlessheavens." + name().toLowerCase(Locale.ROOT)).withStyle(color);
    }
}
