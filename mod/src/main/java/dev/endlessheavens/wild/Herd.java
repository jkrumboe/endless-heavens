package dev.endlessheavens.wild;

import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.SpiritBeast;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** The beasts that have chosen a player, and which of them is at their side. */
public final class Herd {
    /** What is needed to rise from one realm to the next. */
    private static final int[] NEEDED = {120, 300, 700, 1400, 2600};

    /** One beast. Its body in the world comes and goes, this stays. */
    public static final class Friend {
        public final SpiritBeast.Kind kind;
        public String name = "";
        public Realm realm;
        public float growth;
        /** Game time until which it heals its wounds. */
        public long rests;
        /** Part of its health that is left. */
        public float health = 1;
        public boolean waits;
        /** The last time it was given a core. */
        public long fed = -100000;

        public Friend(SpiritBeast.Kind kind, Realm realm) {
            this.kind = kind;
            this.realm = realm;
        }

        public Component title() { return name.isEmpty() ? Component.translatable("entity.endlessheavens." + kind.id()) : Component.literal(name); }
        public boolean isGrown() { return realm.ordinal() >= NEEDED.length; }
        public int needed() { return NEEDED[Mth.clamp(realm.ordinal(), 0, NEEDED.length - 1)]; }
        public int percent() { return isGrown() ? 100 : Mth.clamp((int) (100 * growth / needed()), 0, 100); }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("kind", kind.id());
            tag.putString("name", name);
            tag.putInt("realm", realm.ordinal());
            tag.putFloat("growth", growth);
            tag.putLong("rests", rests);
            tag.putFloat("health", health);
            tag.putBoolean("waits", waits);
            tag.putLong("fed", fed);
            return tag;
        }
    }

    public final List<Friend> all = new ArrayList<>();
    /** Which one is at the player's side, or -1. */
    public int side = -1;
    /** Day of the last beast tide. */
    public long tideDay = -1;
    /** Day of the last bath that did its full work. */
    public long bathDay = -1;
    /** Not saved: how it stands in the world right now. */
    @Nullable public SpiritBeast body;
    int waiting;

    @Nullable public Friend side() { return side >= 0 && side < all.size() ? all.get(side) : null; }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        all.forEach(f -> list.add(f.save()));
        tag.put("all", list);
        tag.putInt("side", side);
        tag.putLong("tideDay", tideDay);
        tag.putLong("bathDay", bathDay);
        return tag;
    }

    public static Herd load(CompoundTag tag) {
        Herd h = new Herd();
        for (Tag t : tag.getList("all", Tag.TAG_COMPOUND)) for (SpiritBeast.Kind k : SpiritBeast.Kind.values()) if (t instanceof CompoundTag one && k.id().equals(one.getString("kind"))) {
            Friend f = new Friend(k, Realm.byIndex(one.getInt("realm")));
            f.name = one.getString("name");
            f.growth = one.getFloat("growth");
            f.rests = one.getLong("rests");
            f.health = one.contains("health") ? one.getFloat("health") : 1;
            f.waits = one.getBoolean("waits");
            f.fed = one.getLong("fed");
            h.all.add(f);
        }
        h.side = tag.contains("side") ? tag.getInt("side") : -1;
        h.tideDay = tag.contains("tideDay") ? tag.getLong("tideDay") : -1;
        h.bathDay = tag.contains("bathDay") ? tag.getLong("bathDay") : -1;
        return h;
    }
}
