package dev.endlessheavens.sect;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

/** A player's place in the Jianghu: sect, rank, reputation and current mission. Saved as part of the cultivation. */
public final class Standing {
    @Nullable public Sect sect;
    public Rank rank = Rank.SERVANT;
    /** Contribution to spend, and everything ever earned in this sect. */
    public int contribution, earned;
    public int missionsDone;
    /** What a leader has told the sect to do, and on which day. */
    @Nullable public Order order;
    public long orderDay = -1;
    public enum Order { TRADE, GATHER, TRAIN }
    public long lastStipend = -1, lastTournament = -100, lastRaid = -100;
    @Nullable public Mission mission;
    /** What the screen shows about the player's own sect, or null. Kept up to date by OwnSects. */
    @Nullable public CompoundTag own;
    private final Map<Sect, Integer> reputation = new EnumMap<>(Sect.class);

    /** A place the HUD points to, with the translation key of its name. */
    @Nullable public BlockPos tracked;
    public String trackedName = "";
    /** What the player has marked on the map. */
    @Nullable public dev.endlessheavens.map.Waypoint waypoint;
    public boolean hasLetter;
    /** How many auction lots were called today. */
    public long auctionDay = -1;
    public int lots;

    // Not saved: a duel or trial ends when the player leaves.
    @Nullable public Duel duel;
    @Nullable public UUID hunted;
    @Nullable public Endurance endurance;

    /** What a duel is about. */
    public enum Stake { SPAR, TRIAL, PROMOTION, TOURNAMENT, PROVE, SEAT }
    public record Duel(UUID opponent, Sect sect, Stake stake, int round) {}
    /** Waves of enemies: the blood trial, or an attack on the sect. */
    public static final class Endurance {
        public final BlockPos centre;
        public int wave, wait = 3;
        public java.util.List<UUID> enemies = java.util.List.of();
        /** Who attacks the sect. Null for the trial. */
        @Nullable public final Sect raiders;
        Endurance(BlockPos centre, @Nullable Sect raiders) {
            this.centre = centre;
            this.raiders = raiders;
        }
    }

    public int reputation(Sect s) { return reputation.getOrDefault(s, 0); }
    public void addReputation(Sect s, int amount) { reputation.put(s, Mth.clamp(reputation(s) + amount, -100, 100)); }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (sect != null) tag.putString("sect", sect.getSerializedName());
        tag.putInt("rank", rank.ordinal());
        tag.putInt("contribution", contribution);
        tag.putInt("earned", earned);
        tag.putInt("missionsDone", missionsDone);
        tag.putLong("lastStipend", lastStipend);
        tag.putLong("lastTournament", lastTournament);
        tag.putLong("lastRaid", lastRaid);
        tag.putBoolean("hasLetter", hasLetter);
        tag.putLong("auctionDay", auctionDay);
        tag.putInt("lots", lots);
        tag.putLong("orderDay", orderDay);
        if (order != null) tag.putString("order", order.name());
        if (mission != null) tag.put("mission", mission.save());
        if (own != null) tag.put("own", own);
        CompoundTag rep = new CompoundTag();
        reputation.forEach((s, v) -> rep.putInt(s.getSerializedName(), v));
        tag.put("reputation", rep);
        if (waypoint != null) {
            tag.putString("wayWorld", waypoint.world());
            tag.putLong("way", waypoint.pos().asLong());
            tag.putString("wayName", waypoint.name());
            tag.putInt("wayNear", waypoint.near());
        }
        if (tracked != null) {
            tag.putLong("tracked", tracked.asLong());
            tag.putString("trackedName", trackedName);
        }
        return tag;
    }

    public static Standing load(CompoundTag tag) {
        Standing s = new Standing();
        s.sect = Sect.byName(tag.getString("sect"));
        s.rank = Rank.values()[Mth.clamp(tag.getInt("rank"), 0, Rank.values().length - 1)];
        s.contribution = tag.getInt("contribution");
        s.earned = tag.getInt("earned");
        s.missionsDone = tag.getInt("missionsDone");
        if (tag.contains("lastStipend")) s.lastStipend = tag.getLong("lastStipend");
        if (tag.contains("lastRaid")) s.lastRaid = tag.getLong("lastRaid");
        if (tag.contains("lastTournament")) s.lastTournament = tag.getLong("lastTournament");
        if (tag.contains("auctionDay")) s.auctionDay = tag.getLong("auctionDay");
        if (tag.contains("orderDay")) s.orderDay = tag.getLong("orderDay");
        for (Order o : Order.values()) if (o.name().equals(tag.getString("order"))) s.order = o;
        s.lots = tag.getInt("lots");
        s.hasLetter = tag.getBoolean("hasLetter");
        if (tag.contains("mission")) s.mission = Mission.load(tag.getCompound("mission"));
        if (tag.contains("own")) s.own = tag.getCompound("own");
        CompoundTag rep = tag.getCompound("reputation");
        for (Sect sect : Sect.values()) if (rep.contains(sect.getSerializedName())) s.reputation.put(sect, rep.getInt(sect.getSerializedName()));
        if (tag.contains("way")) s.waypoint = new dev.endlessheavens.map.Waypoint(tag.getString("wayWorld"), BlockPos.of(tag.getLong("way")), tag.getString("wayName"), tag.getInt("wayNear"));
        if (tag.contains("tracked")) {
            s.tracked = BlockPos.of(tag.getLong("tracked"));
            s.trackedName = tag.getString("trackedName");
        }
        return s;
    }
}
