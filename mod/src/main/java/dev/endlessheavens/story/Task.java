package dev.endlessheavens.story;

import dev.endlessheavens.story.Saga.Spot;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;

/** Something the player has promised to do. Whether it is done in time decides how the story goes on. */
public final class Task {
    public enum Kind {
        /** Defeat spirit beasts, any will do. */ BEASTS,
        /** Defeat rogue cultivators. */ BANDITS,
        /** Defeat people of the Hollow Court. */ COURT,
        /** Bring something to the settlement. */ GATHER,
        /** Be accepted by a sect. */ SECT
    }

    public final Kind kind;
    /** The scene that gave it, and which of its results follows. */
    public final String scene, done, failed;
    public final String item;
    public final int amount;
    public int progress;
    /** Where it began. Things have to be brought here. */
    public final Spot spot;
    /** Where the enemies hide, or null. */
    @Nullable public final BlockPos place;
    /** Game time, or 0 for as long as it takes. */
    public final long deadline;
    boolean warned;
    /** Not saved: those who are here because of this task. */
    List<UUID> spawned = List.of();

    Task(Kind kind, String scene, String done, String failed, String item, int amount, Spot spot, @Nullable BlockPos place, long deadline) {
        this.kind = kind;
        this.scene = scene;
        this.done = done;
        this.failed = failed;
        this.item = item;
        this.amount = amount;
        this.spot = spot;
        this.place = place;
        this.deadline = deadline;
    }

    public boolean isDone() { return progress >= amount; }
    public Item item() { return BuiltInRegistries.ITEM.get(ResourceLocation.parse(item)); }
    /** Where the arrow points. */
    @Nullable
    public BlockPos target() { return place != null ? place : kind == Kind.GATHER && isDone() ? spot.centre() : null; }

    /** For example "Hunt spirit beasts: 2 / 8". */
    public Component describe() {
        Component what = what();
        return amount == 1 ? what : Component.empty().append(what).append(": " + Math.min(progress, amount) + "/" + amount);
    }
    /** The same without numbers. */
    public Component what() {
        return kind == Kind.GATHER ? Component.translatable("task.endlessheavens.gather", item().getDescription(), spot.displayName()) : Component.translatable("task.endlessheavens." + kind.name().toLowerCase(java.util.Locale.ROOT));
    }

    /** Minutes until it is too late, or -1. */
    public int minutes(long now) { return deadline == 0 ? -1 : (int) Math.max(0, (deadline - now + 1199) / 1200); }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("kind", kind.ordinal());
        tag.putString("scene", scene);
        tag.putString("done", done);
        tag.putString("failed", failed);
        tag.putString("item", item);
        tag.putInt("amount", amount);
        tag.putInt("progress", progress);
        tag.put("spot", spot.save());
        if (place != null) tag.putLong("place", place.asLong());
        tag.putLong("deadline", deadline);
        tag.putBoolean("warned", warned);
        return tag;
    }

    static Task load(CompoundTag tag) {
        Task t = new Task(Kind.values()[Mth.clamp(tag.getInt("kind"), 0, Kind.values().length - 1)], tag.getString("scene"), tag.getString("done"), tag.getString("failed"), tag.getString("item"),
                Math.max(1, tag.getInt("amount")), Spot.load(tag.getCompound("spot")), tag.contains("place") ? BlockPos.of(tag.getLong("place")) : null, tag.getLong("deadline"));
        t.progress = tag.getInt("progress");
        t.warned = tag.getBoolean("warned");
        return t;
    }
}
