package dev.endlessheavens.cultivation;

import static dev.endlessheavens.cultivation.Stat.*;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** The twelve channels. Opening one means choosing between two effects. x and y place it on the body picture (100 x 170). */
public enum Meridian {
    CROWN(50, 14, CULTIVATION.of(0.15), INSIGHT_GAIN.of(0.30)),
    THROAT(50, 45, CALM.of(0.30), QI_REGEN.of(0.40)),
    HEART(60, 61, HEALTH.of(0.10), TECHNIQUE_DAMAGE.of(0.10)),
    LUNG(40, 61, MAX_QI.of(0.12), QI_REGEN.of(0.50)),
    LIVER(40, 77, HEALTH.of(0.08), CALM.of(0.35)),
    SPLEEN(60, 77, BODY_GAIN.of(0.50), ARMOR.of(0.15)),
    DANTIAN(50, 87, MAX_QI.of(0.20), CULTIVATION.of(0.20)),
    RIGHT_ARM(20, 92, ATTACK.of(0.15), TECHNIQUE_DAMAGE.of(0.12)),
    LEFT_ARM(80, 92, COOLDOWN.of(0.12), ARMOR.of(0.12)),
    KIDNEY(50, 100, BODY_GAIN.of(0.60), HEALTH.of(0.08)),
    RIGHT_LEG(40, 142, SPEED.of(0.08), COOLDOWN.of(0.10)),
    LEFT_LEG(60, 142, SPEED.of(0.08), ATTACK.of(0.10));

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
