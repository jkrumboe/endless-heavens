package dev.endlessheavens.craft;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** A trade that can fill a whole life. */
public enum Craft {
    ALCHEMY(0x6FD8B4), SMITHING(0xFF9A4A), ARRAYS(0x9A8CFF);

    public static final int LAST_RANK = 5;
    /** What each rank takes before the next one. */
    private static final int[] NEEDED = {45, 130, 300, 650, 1300};
    public final int color;

    Craft(int color) { this.color = color; }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Component displayName() { return Component.translatable("craft.endlessheavens." + id()); }
    public Component rankName(int rank) { return Component.translatable("craft.endlessheavens." + id() + ".rank." + rank); }
    /** The place where it is done. */
    public net.minecraft.world.level.block.Block station() {
        return switch (this) {
            case ALCHEMY -> dev.endlessheavens.block.ModBlocks.ALCHEMY_CAULDRON.get();
            case SMITHING -> dev.endlessheavens.block.ModBlocks.SPIRIT_FORGE.get();
            case ARRAYS -> dev.endlessheavens.block.ModBlocks.ARRAY_TABLE.get();
        };
    }
    public static int needed(int rank) { return rank >= LAST_RANK ? 0 : NEEDED[rank]; }
}
