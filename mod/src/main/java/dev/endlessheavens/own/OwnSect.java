package dev.endlessheavens.own;

import dev.endlessheavens.cultivation.Realm;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** A sect founded by a player. Friends can join it. */
public final class OwnSect {
    public static final int RADIUS = 40, MAX_LEVEL = 5, NAME_LENGTH = 24;
    private static final int[] FAME = {0, 60, 160, 320, 600};
    /** Robe and name colours: white, red, blue, green, violet, gold. */
    public static final int[] COLORS = {0xE8E8EC, 0xE0605A, 0x6FA8F0, 0x7FCB72, 0xB48AE6, 0xEBC05A};

    public final UUID id;
    public String name;
    public UUID leader;
    /** The leader's realm when last seen. Disciples cannot pass it. */
    public Realm leaderRealm = Realm.BODY_TEMPERING;
    public final Map<UUID, String> members = new LinkedHashMap<>();
    public final ResourceKey<Level> world;
    public final BlockPos centre;
    public int stones, herbs, fame, color;
    public final Set<Hall> halls = EnumSet.noneOf(Hall.class);
    public final List<Pupil> pupils = new ArrayList<>();
    final Map<UUID, Long> studied = new HashMap<>();
    long lastDay, lastRaid, recruitDay = -1;
    int interviews;

    OwnSect(UUID id, String name, UUID leader, ResourceKey<Level> world, BlockPos centre) {
        this.id = id;
        this.name = name;
        this.leader = leader;
        this.world = world;
        this.centre = centre;
    }

    public int level() {
        int level = 1;
        while (level < MAX_LEVEL && fame >= FAME[level]) level++;
        return level;
    }

    /** Fame needed for the next level, or 0 at the top. */
    public int nextFame() { return level() == MAX_LEVEL ? 0 : FAME[level()]; }
    public int capacity() { return 2 * level() + (halls.contains(Hall.QUARTERS) ? 4 : 0); }
    public MutableComponent displayName() { return Component.literal(name).withColor(COLORS[Math.floorMod(color, COLORS.length)]); }
    public boolean covers(Level level, BlockPos pos, int extra) {
        return level.dimension() == world && Math.abs(pos.getX() - centre.getX()) <= RADIUS + extra && Math.abs(pos.getZ() - centre.getZ()) <= RADIUS + extra;
    }

    @Nullable
    public Pupil pupil(UUID id) {
        for (Pupil p : pupils) if (p.id.equals(id)) return p;
        return null;
    }

    /** What the player's screen shows. */
    CompoundTag summary(UUID viewer) {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", name);
        tag.putInt("color", color);
        tag.putInt("level", level());
        tag.putInt("fame", fame);
        tag.putInt("next", nextFame());
        tag.putInt("pupils", pupils.size());
        tag.putInt("capacity", capacity());
        tag.putInt("stones", stones);
        tag.putInt("members", members.size());
        tag.putInt("halls", halls.size());
        tag.putBoolean("leader", viewer.equals(leader));
        return tag;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", id);
        tag.putString("name", name);
        tag.putUUID("leader", leader);
        tag.putInt("leaderRealm", leaderRealm.ordinal());
        tag.putString("world", world.location().toString());
        tag.putLong("centre", centre.asLong());
        tag.putInt("stones", stones);
        tag.putInt("herbs", herbs);
        tag.putInt("fame", fame);
        tag.putInt("color", color);
        tag.putLong("lastDay", lastDay);
        tag.putLong("lastRaid", lastRaid);
        tag.putLong("recruitDay", recruitDay);
        tag.putInt("interviews", interviews);
        CompoundTag people = new CompoundTag();
        members.forEach((k, v) -> people.putString(k.toString(), v));
        tag.put("members", people);
        CompoundTag study = new CompoundTag();
        studied.forEach((k, v) -> study.putLong(k.toString(), v));
        tag.put("studied", study);
        tag.putIntArray("halls", halls.stream().mapToInt(Enum::ordinal).toArray());
        ListTag list = new ListTag();
        pupils.forEach(p -> list.add(p.save()));
        tag.put("pupils", list);
        return tag;
    }

    static OwnSect load(CompoundTag tag) {
        OwnSect s = new OwnSect(tag.getUUID("id"), tag.getString("name"), tag.getUUID("leader"),
                ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("world"))), BlockPos.of(tag.getLong("centre")));
        s.leaderRealm = Realm.byIndex(tag.getInt("leaderRealm"));
        s.stones = tag.getInt("stones");
        s.herbs = tag.getInt("herbs");
        s.fame = tag.getInt("fame");
        s.color = tag.getInt("color");
        s.lastDay = tag.getLong("lastDay");
        s.lastRaid = tag.getLong("lastRaid");
        s.recruitDay = tag.getLong("recruitDay");
        s.interviews = tag.getInt("interviews");
        CompoundTag people = tag.getCompound("members"), study = tag.getCompound("studied");
        for (String k : people.getAllKeys()) s.members.put(UUID.fromString(k), people.getString(k));
        for (String k : study.getAllKeys()) s.studied.put(UUID.fromString(k), study.getLong(k));
        for (int i : tag.getIntArray("halls")) if (i >= 0 && i < Hall.values().length) s.halls.add(Hall.values()[i]);
        for (Tag t : tag.getList("pupils", Tag.TAG_COMPOUND)) s.pupils.add(Pupil.load((CompoundTag) t));
        return s;
    }
}
