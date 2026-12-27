package dev.endlessheavens.cultivation;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/** How well a spirit root draws in Qi. It decides how fast someone rises, never how far. */
public enum RootGrade {
    /** Whoever has so little talent learns to work: body and insight grow faster. */
    WASTE(14, 0x8A8580, Stat.CULTIVATION.of(-0.35), Stat.BODY_GAIN.of(0.2), Stat.INSIGHT_GAIN.of(0.2)),
    YELLOW(34, 0xD8C25A, Stat.CULTIVATION.of(-0.15)),
    BLACK(31, 0x9C8FC0),
    EARTH(16, 0xD08A4A, Stat.CULTIVATION.of(0.2)),
    HEAVEN(5, 0x7FE8FF, Stat.CULTIVATION.of(0.4));

    private final int weight;
    public final int color;
    public final Stat.Bonus[] bonuses;

    RootGrade(int weight, int color, Stat.Bonus... bonuses) {
        this.weight = weight;
        this.color = color;
        this.bonuses = bonuses;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Component displayName() { return Component.translatable("root_grade.endlessheavens." + id()).withColor(color); }
    public RootGrade next() { return values()[Math.min(ordinal() + 1, values().length - 1)]; }

    @Nullable
    public static RootGrade byName(String name) {
        for (RootGrade g : values()) if (g.id().equals(name)) return g;
        return null;
    }

    public static RootGrade random(RandomSource random) {
        int roll = random.nextInt(100);
        for (RootGrade g : values()) if ((roll -= g.weight) < 0) return g;
        return BLACK;
    }
}
