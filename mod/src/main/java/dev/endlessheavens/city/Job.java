package dev.endlessheavens.city;

import dev.endlessheavens.story.Saga.Spot;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;

/** Something the people of a settlement want done. */
public final class Job {
    public enum Type {
        /** Carry something to one person in the same town, in time. */ PARCEL(4, 6, "endlessheavens:parcel"),
        /** The same, to another settlement. */ LETTER(9, 10, "minecraft:paper"),
        HERBS(6, 6, ""), MEDICINE(8, 9, ""), GOODS(6, 6, ""),
        /** Somebody small is hiding somewhere and wants to be brought home. */ CHILD(6, 9, "minecraft:rabbit_foot"),
        /** Has to be caught, not killed. */ THIEF(7, 9, "minecraft:leather_boots"),
        /** A walk along four posts. One of them is not as quiet as the others. */ WATCH(8, 8, "endlessheavens:paper_lantern"),
        BEASTS(8, 8, "endlessheavens:beast_core"), BANDITS(10, 10, "endlessheavens:iron_dao"),
        /** Along with a caravan to the next town. Not on the board every day: there has to be a road. */ ESCORT(16, 12, "minecraft:lead");

        final int stones, repute;
        final String icon;
        Type(int stones, int repute, String icon) {
            this.stones = stones;
            this.repute = repute;
            this.icon = icon;
        }
        /** Things that are handed over to anybody in town. */
        public boolean isGathering() { return this == HERBS || this == MEDICINE || this == GOODS; }
        public String key() { return "job.endlessheavens." + name().toLowerCase(Locale.ROOT); }
    }

    public final Type type;
    /** Who wants it done. */
    public final Spot town;
    public final String item;
    public final int amount, reward, repute;
    public int progress;
    /** The family that ordered it, or -1. */
    public int clan = -1;
    /** Game time when it is too late, or 0. */
    public long deadline;
    /** Where the player has to go, and where it began. */
    @Nullable public BlockPos place;
    BlockPos from = BlockPos.ZERO;
    /** For letters. */
    Spot to = Spot.NOWHERE;
    /** For parcels: who gets it. */
    @Nullable UUID person;
    final List<BlockPos> posts = new ArrayList<>();
    /** Which post is the dangerous one. */
    int trouble = -1;
    /** The number of the caravan. */
    int trip = -1;
    /** The child comes along. */
    public boolean found;

    // Not saved: whoever is here only for this
    @Nullable UUID actor;
    List<UUID> foes = List.of();

    public Job(Type type, Spot town, String item, int amount, int reward, int repute) {
        this.type = type;
        this.town = town;
        this.item = item;
        this.amount = amount;
        this.reward = reward;
        this.repute = repute;
    }

    public Item item() { return BuiltInRegistries.ITEM.get(ResourceLocation.parse(item)); }
    public Item icon() { return type.isGathering() ? item() : BuiltInRegistries.ITEM.get(ResourceLocation.parse(type.icon)); }
    public boolean isDone() { return progress >= amount; }
    /** Full minutes left, or -1 if there is no hurry. */
    public int minutes(long now) { return deadline == 0 ? -1 : (int) Math.max(0, (deadline - now) / 1200); }

    /** For example "Hunt spirit beasts: 1 / 3". */
    public Component describe() {
        Component what = what();
        return amount == 1 ? what : Component.empty().append(what).append(": " + Math.min(progress, amount) + " / " + amount);
    }
    /** The same without numbers. */
    public Component what() {
        return switch (type) {
            case HERBS, MEDICINE, GOODS -> Component.translatable("job.endlessheavens.bring", item().getDescription(), town.displayName());
            case LETTER -> Component.translatable(type.key(), to.name().isEmpty() ? Component.translatable("job.endlessheavens.elsewhere") : to.displayName());
            case ESCORT -> Component.translatable(type.key(), to.displayName());
            case CHILD -> Component.translatable(found ? "job.endlessheavens.child.home" : type.key());
            default -> Component.translatable(type.key());
        };
    }

    /** What the HUD points to, or null. */
    @Nullable
    public BlockPos target() {
        return switch (type) {
            case LETTER -> to.name().isEmpty() ? null : to.centre();
            case HERBS, MEDICINE, GOODS -> isDone() ? from : null;
            case WATCH -> progress < posts.size() ? posts.get(progress) : null;
            case CHILD -> found ? from : place == null ? null : place.offset(Math.floorMod(place.hashCode(), 13) - 6, 0, Math.floorMod(place.hashCode() / 13, 13) - 6); // nobody knows exactly
            case BEASTS, BANDITS -> isDone() ? null : place;
            default -> place;
        };
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("type", type.ordinal());
        tag.put("town", town.save());
        tag.putString("item", item);
        tag.putInt("amount", amount);
        tag.putInt("reward", reward);
        tag.putInt("repute", repute);
        tag.putInt("progress", progress);
        tag.putLong("deadline", deadline);
        if (place != null) tag.putLong("place", place.asLong());
        tag.putLong("from", from.asLong());
        if (!to.name().isEmpty()) tag.put("to", to.save());
        if (person != null) tag.putUUID("person", person);
        tag.putLongArray("posts", posts.stream().mapToLong(BlockPos::asLong).toArray());
        tag.putInt("trouble", trouble);
        if (clan >= 0) tag.putInt("clan", clan);
        tag.putBoolean("found", found);
        if (trip >= 0) tag.putInt("trip", trip);
        return tag;
    }

    public static Job load(CompoundTag tag) {
        Job j = new Job(Type.values()[Mth.clamp(tag.getInt("type"), 0, Type.values().length - 1)], Spot.load(tag.getCompound("town")), tag.getString("item"), Math.max(1, tag.getInt("amount")), tag.getInt("reward"), tag.getInt("repute"));
        j.progress = tag.getInt("progress");
        j.deadline = tag.getLong("deadline");
        if (tag.contains("place")) j.place = BlockPos.of(tag.getLong("place"));
        j.from = BlockPos.of(tag.getLong("from"));
        if (tag.contains("to")) j.to = Spot.load(tag.getCompound("to"));
        if (tag.hasUUID("person")) j.person = tag.getUUID("person");
        for (long l : tag.getLongArray("posts")) j.posts.add(BlockPos.of(l));
        j.trouble = tag.getInt("trouble");
        j.found = tag.getBoolean("found");
        if (tag.contains("trip")) j.trip = tag.getInt("trip");
        if (tag.contains("clan")) j.clan = tag.getInt("clan");
        return j;
    }
}
