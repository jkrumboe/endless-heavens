package dev.endlessheavens.cultivation;

import static dev.endlessheavens.cultivation.Stat.*;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/** The elements a spirit root can have. The last three are mutations, which are rare and always pure. */
public enum SpiritRoot implements StringRepresentable {
    NONE(0, 0x999999),
    FIRE(18, 0xFF6A3D, TECHNIQUE_DAMAGE.of(0.12)),
    WATER(18, 0x4D9DE0, QI_REGEN.of(0.40), CALM.of(0.10)),
    WOOD(18, 0x6BBF59, HEALTH.of(0.12)),
    METAL(18, 0xE0D8B0, ATTACK.of(0.12)),
    EARTH(18, 0xB08050, ARMOR.of(0.20), BODY_GAIN.of(0.20)),
    LIGHTNING(4, 0xF5E663, TECHNIQUE_DAMAGE.of(0.10), SPEED.of(0.06)),
    ICE(3, 0xA8E8F9, MAX_QI.of(0.15), CALM.of(0.15)),
    SHADOW(3, 0x8E6BBF, ATTACK.of(0.08), COOLDOWN.of(0.08));

    private final int weight;
    public final int color;
    public final Stat.Bonus[] bonuses;

    SpiritRoot(int weight, int color, Stat.Bonus... bonuses) {
        this.weight = weight;
        this.color = color;
        this.bonuses = bonuses;
    }

    @Override
    public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }

    public boolean isMutant() { return ordinal() >= LIGHTNING.ordinal(); }

    public Component displayName() {
        return Component.translatable("root.endlessheavens." + getSerializedName()).withColor(color);
    }

    public static SpiritRoot random(RandomSource random) {
        int roll = random.nextInt(100);
        for (SpiritRoot root : values()) {
            roll -= root.weight;
            if (roll < 0) return root;
        }
        return FIRE;
    }
}
