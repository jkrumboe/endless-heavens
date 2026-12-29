package dev.endlessheavens.cultivation;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.world.SpiritWorld;
import dev.endlessheavens.star.StarSea;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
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
    DOMAIN_LORD("domain_lord", 0xFF6A4D),
    SAINT("saint", 0x8FA8FF),
    WORLD_CREATOR("world_creator", 0xFFE2A0);

    public static final int STAGES = 3;
    private static final Realm[] VALUES = values();

    private final String key;
    public final int color;

    Realm(String key, int color) {
        this.key = key;
        this.color = color;
    }

    // --- How much Qi all of this is about. Everything is an amount, so a small thing stays small when somebody grows ---

    private static final int[] STORAGE = {100, 300, 900, 3000, 9000, 30000, 100000, 300000}, STAGE = {25, 60, 150, 500, 1500, 5000, 15000, 50000};
    private static final float[] FLOW = {6, 12, 30, 80, 200, 550, 1500, 4000}, WORTH = {1, 1.4F, 2.6F, 6.5F, 16, 43, 120, 320};
    /** What a body of this realm holds, without any gifts. Every bottleneck more than doubles it. */
    public int storage(int stage) { return STORAGE[ordinal()] + STAGE[ordinal()] * stage; }
    /** What it can draw in every second while meditating, where the Qi is right for it. */
    public float flow() { return FLOW[ordinal()]; }
    /** How heavy the Qi of this realm is: what a blow costs that costs 1 at the beginning. */
    public float worth() { return WORTH[ordinal()]; }
    /** What is spared of hunger. The strongest live on Qi alone. */
    private static final float[] SPARED = {0, 0.25F, 0.5F, 0.7F, 0.85F, 0.95F, 1, 1};
    public float sparedHunger() { return SPARED[ordinal()]; }

    public static Realm byIndex(int index) {
        return VALUES[Math.clamp(index, 0, VALUES.length - 1)];
    }

    /** Saved by name, so that nobody loses anything when the list of realms changes. */
    public void save(CompoundTag tag, String name) { tag.putString(name, key); }

    /** Also understands the numbers that were saved before version 2.0. */
    public static Realm load(CompoundTag tag, String name) {
        if (!tag.contains(name, Tag.TAG_STRING)) return byIndex(tag.getInt(name));
        for (Realm r : VALUES) if (r.key.equals(tag.getString(name))) return r;
        return BODY_TEMPERING;
    }

    public boolean atLeast(Realm other) { return ordinal() >= other.ordinal(); }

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
        if (dev.endlessheavens.open.OpenHeaven.is(level.getLevel())) return luck < -0.15 ? WORLD_CREATOR : luck < 0.6 ? SAINT : DOMAIN_LORD;
        if (StarSea.is(level.getLevel())) return luck < -0.1 ? SAINT : luck < 0.4 ? DOMAIN_LORD : NASCENT_SOUL;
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
