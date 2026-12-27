package dev.endlessheavens.cultivation;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.RogueCultivator;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** The major realms, weakest first. Add new ones at the end so old saves stay valid. */
public enum Realm {
    BODY_TEMPERING("body_tempering", 0xD9A066),
    QI_AWAKENING("qi_awakening", 0x5FD3F3),
    QI_TRANSFORMATION("qi_transformation", 0xC58BFF);

    public static final int STAGES = 3;
    private static final Realm[] VALUES = values();

    private final String key;
    public final int color;

    Realm(String key, int color) {
        this.key = key;
        this.color = color;
    }

    public static Realm byIndex(int index) {
        return VALUES[Math.clamp(index, 0, VALUES.length - 1)];
    }

    public boolean isLast() {
        return ordinal() == VALUES.length - 1;
    }

    public Component displayName() {
        return Component.translatable("realm.endlessheavens." + key).withColor(color);
    }

    /** The realm any living thing counts as. Ordinary creatures are on the lowest one. */
    public static Realm of(LivingEntity entity) {
        if (entity instanceof Player player) {
            return player.getData(EndlessHeavens.CULTIVATION).realm();
        }
        if (entity instanceof RogueCultivator cultivator) {
            return cultivator.getRealm();
        }
        if (Config.POWERFUL_MOBS_HAVE_REALMS.get()) {
            float health = entity.getMaxHealth();
            if (health >= 150) return QI_TRANSFORMATION;
            if (health >= 80) return QI_AWAKENING;
        }
        return BODY_TEMPERING;
    }
}
