package dev.endlessheavens.clan;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

/** What the families think of a player, and how things stand between the player and each heir. */
public final class ClanLife {
    public static final int LOWEST = -100, HIGHEST = 260;
    /** From -1, enemy, over 0, stranger, to 4, sworn kin. */
    public static final int[] STEPS = {15, 50, 110, 200};

    /** How an heir feels about the player. */
    public enum Mood { UNKNOWN, RIVAL, PEACE, FRIEND, ENEMY }

    public static final class Bond {
        public int face;
        /** The highest standing ever reached, so that every gift is given only once. */
        public int best;
        public Mood mood = Mood.UNKNOWN;
        public int wins, losses;
        /** How often the player has been decent to the heir. */
        public int respect;
        /** The heir's realm. They never fall back. */
        public int power;
        long day = -1;
        /** What has been done today, one bit each. */
        int done;

        public int tier() { return tierOf(face); }
        public boolean isNew() { return face == 0 && best == 0 && mood == Mood.UNKNOWN; }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("face", face);
            tag.putInt("best", best);
            tag.putInt("mood", mood.ordinal());
            tag.putInt("wins", wins);
            tag.putInt("losses", losses);
            tag.putInt("respect", respect);
            tag.putInt("power", power);
            tag.putLong("day", day);
            tag.putInt("done", done);
            return tag;
        }

        static Bond load(CompoundTag tag) {
            Bond b = new Bond();
            b.face = tag.getInt("face");
            b.best = tag.getInt("best");
            b.mood = Mood.values()[Mth.clamp(tag.getInt("mood"), 0, Mood.values().length - 1)];
            b.wins = tag.getInt("wins");
            b.losses = tag.getInt("losses");
            b.respect = tag.getInt("respect");
            b.power = tag.getInt("power");
            b.day = tag.getLong("day");
            b.done = tag.getInt("done");
            return b;
        }
    }

    public static int tierOf(int face) {
        if (face <= -25) return -1;
        int tier = 0;
        for (int s : STEPS) if (face >= s) tier++;
        return tier;
    }

    /** Only those the player has had to do with. */
    public final Map<Clan, Bond> bonds = new EnumMap<>(Clan.class);

    public Bond bond(Clan clan) { return bonds.computeIfAbsent(clan, c -> new Bond()); }
    /** An heir who has not finished with the player yet. Only one at a time. */
    public boolean hasRival() { return bonds.values().stream().anyMatch(b -> b.mood == Mood.RIVAL); }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        bonds.forEach((c, b) -> tag.put(c.id(), b.save()));
        return tag;
    }

    public static ClanLife load(CompoundTag tag) {
        ClanLife l = new ClanLife();
        for (Clan c : Clan.values()) if (tag.contains(c.id())) l.bonds.put(c, Bond.load(tag.getCompound(c.id())));
        return l;
    }
}
