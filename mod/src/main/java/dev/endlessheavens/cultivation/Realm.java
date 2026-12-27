package dev.endlessheavens.cultivation;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.world.SpiritWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ServerLevelAccessor;

/** The major realms, weakest first. Add new ones at the end so old saves stay valid. */
public enum Realm {
    BODY_TEMPERING("body_tempering", 0xD9A066),
    QI_AWAKENING("qi_awakening", 0x5FD3F3),
    QI_TRANSFORMATION("qi_transformation", 0xC58BFF),
    GOLDEN_CORE("golden_core", 0xFFD24A),
    NASCENT_SOUL("nascent_soul", 0xFF9AD5),
    DOMAIN_LORD("domain_lord", 0xFF6A4D);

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

    /** A random realm for something that lives here. The farther from the world's centre, the stronger. */
    public static Realm inTheWild(ServerLevelAccessor level, BlockPos pos) {
        double distance = Math.sqrt(pos.distSqr(level.getLevel().getSharedSpawnPos().atY(pos.getY())));
        double luck = level.getRandom().nextDouble() - Math.min(distance / 12000, 0.45);
        if (SpiritWorld.is(level.getLevel())) return luck < 0.04 ? DOMAIN_LORD : luck < 0.34 ? NASCENT_SOUL : GOLDEN_CORE; // here, this is the bottom
        return luck < -0.36 ? GOLDEN_CORE : luck < 0.02 ? QI_TRANSFORMATION : luck < 0.32 ? QI_AWAKENING : BODY_TEMPERING;
    }

    /** The realm any living thing counts as. Ordinary creatures are on the lowest one. */
    public static Realm of(LivingEntity entity) {
        if (entity instanceof Player player) {
            return player.getData(EndlessHeavens.CULTIVATION).realm();
        }
        if (entity instanceof CultivatorMob cultivator) {
            return cultivator.getRealm();
        }
        if (Config.POWERFUL_MOBS_HAVE_REALMS.get()) {
            float health = entity.getMaxHealth();
            if (health >= 290) return GOLDEN_CORE;
            if (health >= 150) return QI_TRANSFORMATION;
            if (health >= 80) return QI_AWAKENING;
        }
        return BODY_TEMPERING;
    }
}
