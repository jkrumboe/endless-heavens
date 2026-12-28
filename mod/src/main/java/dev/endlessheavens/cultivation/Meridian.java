package dev.endlessheavens.cultivation;

import static dev.endlessheavens.cultivation.Stat.*;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** The twelve channels. Opening one means choosing between two effects. x and y place it on the body picture (100 x 170). */
public enum Meridian {
    CROWN(50, 6, CULTIVATION.of(0.15), INSIGHT_GAIN.of(0.30)),
    THROAT(50, 30, CALM.of(0.30), QI_REGEN.of(0.40)),
    HEART(56, 48, HEALTH.of(0.10), TECHNIQUE_DAMAGE.of(0.10)),
    LUNG(41, 52, MAX_QI.of(0.12), QI_REGEN.of(0.50)),
    LIVER(43, 68, HEALTH.of(0.08), CALM.of(0.35)),
    SPLEEN(58, 68, BODY_GAIN.of(0.50), ARMOR.of(0.15)),
    DANTIAN(50, 84, MAX_QI.of(0.20), CULTIVATION.of(0.20)),
    RIGHT_ARM(17, 74, ATTACK.of(0.15), TECHNIQUE_DAMAGE.of(0.12)),
    LEFT_ARM(83, 74, COOLDOWN.of(0.12), ARMOR.of(0.12)),
    KIDNEY(50, 98, BODY_GAIN.of(0.60), HEALTH.of(0.08)),
    RIGHT_LEG(36, 134, SPEED.of(0.08), COOLDOWN.of(0.10)),
    LEFT_LEG(64, 134, SPEED.of(0.08), ATTACK.of(0.10));

    public static final Meridian[] ALL = values();
    public final int x, y;
    public final Stat.Bonus first, second;

    Meridian(int x, int y, Stat.Bonus first, Stat.Bonus second) {
        this.x = x;
        this.y = y;
        this.first = first;
        this.second = second;
    }

    private String key() { return name().toLowerCase(Locale.ROOT); }
    /** The gate at the end of the channel. */
    public Component gateName() { return Component.translatable("meridian.endlessheavens." + key() + ".gate"); }
    /** What the old masters knew about it. */
    public Component lore() { return Component.translatable("meridian.endlessheavens." + key() + ".lore"); }
    /** What somebody feels once it is open. */
    public Component after() { return Component.translatable("meridian.endlessheavens." + key() + ".after"); }

    public Component displayName() {
        return Component.translatable("meridian.endlessheavens." + name().toLowerCase(Locale.ROOT));
    }
}
