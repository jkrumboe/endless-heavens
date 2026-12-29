package dev.endlessheavens.sect;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Which player leads which sect. There is only one seat in each. */
public final class SectSeats extends SavedData {
    private static final SavedData.Factory<SectSeats> FACTORY = new SavedData.Factory<>(SectSeats::new, SectSeats::load);
    private final Map<Sect, UUID> seats = new EnumMap<>(Sect.class);
    private final Map<Sect, String> names = new EnumMap<>(Sect.class);

    private static SectSeats get(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "endlessheavens_seats"); }

    public static boolean holds(MinecraftServer server, Sect sect, UUID who) { return who.equals(get(server).seats.get(sect)); }
    @Nullable public static String leader(MinecraftServer server, Sect sect) { return get(server).names.get(sect); }

    static void take(MinecraftServer server, Sect sect, UUID who, String name) {
        SectSeats s = get(server);
        s.seats.put(sect, who);
        s.names.put(sect, name);
        s.setDirty();
    }

    static void giveUp(MinecraftServer server, Sect sect, UUID who) {
        SectSeats s = get(server);
        if (!who.equals(s.seats.get(sect))) return;
        s.seats.remove(sect);
        s.names.remove(sect);
        s.setDirty();
    }

    private static SectSeats load(CompoundTag tag, HolderLookup.Provider provider) {
        SectSeats s = new SectSeats();
        for (Sect sect : Sect.values()) if (tag.hasUUID(sect.getSerializedName())) {
            s.seats.put(sect, tag.getUUID(sect.getSerializedName()));
            s.names.put(sect, tag.getString(sect.getSerializedName() + "_name"));
        }
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        seats.forEach((sect, id) -> {
            tag.putUUID(sect.getSerializedName(), id);
            tag.putString(sect.getSerializedName() + "_name", names.get(sect));
        });
        return tag;
    }
}
