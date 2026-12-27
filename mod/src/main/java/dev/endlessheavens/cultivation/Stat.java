package dev.endlessheavens.cultivation;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Things that meridians, roots, manuals and gear can change. Amounts are fractions: 0.1 means +10%. */
public enum Stat {
    HEALTH, ATTACK, SPEED, ARMOR, MAX_QI, QI_REGEN, TECHNIQUE_DAMAGE, COOLDOWN, CULTIVATION, BODY_GAIN, INSIGHT_GAIN, CALM;

    public record Bonus(Stat stat, double amount) {
        public Component text() {
            boolean good = amount >= 0;
            return Component.translatable("stat.endlessheavens." + stat.name().toLowerCase(Locale.ROOT),
                    (good ? "+" : "") + Math.round(amount * 100) + "%").withStyle(good ? ChatFormatting.GREEN : ChatFormatting.RED);
        }
    }

    public Bonus of(double amount) { return new Bonus(this, amount); }
}
