package dev.endlessheavens.cultivation;

import static dev.endlessheavens.cultivation.Stat.*;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** The main cultivation art. A player follows one at a time. */
public enum Manual implements StringRepresentable {
    BREATHING_BASICS(Grade.MORTAL, 0, 1),
    FLOWING_RIVER(Grade.EARTH, 10, 1, CULTIVATION.of(0.15), CALM.of(0.50)),
    BLAZING_SUN(Grade.EARTH, -8, 1, CULTIVATION.of(0.60), TECHNIQUE_DAMAGE.of(0.10), CALM.of(-0.60)),
    CRIMSON_BATTLE(Grade.EARTH, 0, 3, CULTIVATION.of(-0.40), ATTACK.of(0.10)),
    STONE_BODY(Grade.EARTH, 4, 1, HEALTH.of(0.15), ARMOR.of(0.20), BODY_GAIN.of(1.0), SPEED.of(-0.05)),
    HEAVEN_SWALLOWING(Grade.HEAVEN, 0, 2, CULTIVATION.of(0.70), MAX_QI.of(0.30), CALM.of(-0.20)),
    NINE_PHOENIX(Grade.DIVINE, 10, 2, CULTIVATION.of(1.0), TECHNIQUE_DAMAGE.of(0.25), HEALTH.of(0.15), QI_REGEN.of(0.50)),
    CLOUD_SWORD(Grade.HEAVEN, 6, 1.5F, CULTIVATION.of(0.55), TECHNIQUE_DAMAGE.of(0.20), COOLDOWN.of(0.10)),
    FORMLESS_SHADOW(Grade.HEAVEN, 2, 1.5F, CULTIVATION.of(0.50), SPEED.of(0.12), COOLDOWN.of(0.15), INSIGHT_GAIN.of(0.25)),
    CRIMSON_MOON(Grade.HEAVEN, -10, 2.5F, CULTIVATION.of(0.90), ATTACK.of(0.20), CALM.of(-0.80)),
    MOUNTAIN_HEART(Grade.HEAVEN, 10, 1.5F, CULTIVATION.of(0.45), HEALTH.of(0.20), ARMOR.of(0.30)),
    HUNDRED_HERBS(Grade.HEAVEN, 8, 1, CULTIVATION.of(0.50), QI_REGEN.of(0.40), CALM.of(0.40)),
    NINE_HEAVENS(Grade.DIVINE, 12, 1.5F, CULTIVATION.of(1.2), MAX_QI.of(0.30), TECHNIQUE_DAMAGE.of(0.20), COOLDOWN.of(0.10));

    public enum Grade {
        MORTAL(ChatFormatting.WHITE), EARTH(ChatFormatting.GREEN), HEAVEN(ChatFormatting.AQUA), DIVINE(ChatFormatting.GOLD);

        public final ChatFormatting color;
        Grade(ChatFormatting color) { this.color = color; }
        public Component displayName() {
            return Component.translatable("grade.endlessheavens." + name().toLowerCase(Locale.ROOT)).withStyle(color);
        }
    }

    public static final Codec<Manual> CODEC = StringRepresentable.fromEnum(Manual::values);
    public final Grade grade;
    /** Added to the foundation score of every breakthrough. */
    public final int foundation;
    /** How much more progress fights give. */
    public final float combatProgress;
    public final Stat.Bonus[] bonuses;

    Manual(Grade grade, int foundation, float combatProgress, Stat.Bonus... bonuses) {
        this.grade = grade;
        this.foundation = foundation;
        this.combatProgress = combatProgress;
        this.bonuses = bonuses;
    }

    @Override
    public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }

    public Component displayName() {
        return Component.translatable("manual.endlessheavens." + getSerializedName()).withStyle(grade.color);
    }
}
