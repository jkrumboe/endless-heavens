package dev.endlessheavens.city;

import dev.endlessheavens.story.Saga.Spot;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Every settlement celebrates one day in eight, and has a calendar of its own. */
public enum Festival {
    /** Riddles, and lanterns that rise into the night. */ LANTERNS,
    /** Three opponents in one ring. */ BLADES,
    /** A race through eight gates of light, over the roofs for those who can. */ SWALLOWS,
    /** Cakes that are only good if they are shared. */ MOON;

    public static final int PERIOD = 8;

    public Component displayName() { return Component.translatable(key()); }
    public String key() { return "festival.endlessheavens." + name().toLowerCase(Locale.ROOT); }

    @Nullable
    public static Festival on(Spot spot, long day) {
        int hash = CityLife.key(spot).hashCode() * 0x9E3779B1 >>> 4;
        long shifted = day + hash % PERIOD;
        return shifted % PERIOD != 0 ? null : values()[(int) Math.floorMod(shifted / PERIOD + hash / PERIOD, (long) values().length)];
    }

    @Nullable
    public static Festival today(ServerPlayer p, Spot spot) { return spot == Spot.NOWHERE ? null : on(spot, CityLogic.day(p)); }
}
