package dev.endlessheavens.sect;

import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;

/** A task from a sect elder. */
public final class Mission {
    public enum Type {
        /** Defeat rogue cultivators. */
        ROGUES,
        /** Defeat spirit beasts. The target is a kind, or empty for any. */
        BEASTS,
        /** Bring items. The target is the item. */
        GATHER,
        /** Find and defeat one wanted cultivator at a marked place. */
        HUNT,
        /** Defeat people of an enemy sect. The target is the sect. */
        WAR
    }

    public final Type type;
    public final String target;
    public final int amount, reward;
    /** The hunt that some sects ask for before they accept you. */
    public final boolean trial;
    /** For trials: the sect that asked for it. */
    public String sect = "";
    public int progress;
    @Nullable public BlockPos place;

    public Mission(Type type, String target, int amount, int reward, boolean trial) {
        this.type = type;
        this.target = target;
        this.amount = amount;
        this.reward = reward;
        this.trial = trial;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("type", type.ordinal());
        tag.putString("target", target);
        tag.putInt("amount", amount);
        tag.putInt("reward", reward);
        tag.putBoolean("trial", trial);
        tag.putInt("progress", progress);
        tag.putString("sect", sect);
        if (place != null) tag.putLong("place", place.asLong());
        return tag;
    }

    public static Mission load(CompoundTag tag) {
        Mission m = new Mission(Type.values()[Mth.clamp(tag.getInt("type"), 0, Type.values().length - 1)], tag.getString("target"),
                Math.max(1, tag.getInt("amount")), tag.getInt("reward"), tag.getBoolean("trial"));
        m.sect = tag.getString("sect");
        m.progress = tag.getInt("progress");
        if (tag.contains("place")) m.place = BlockPos.of(tag.getLong("place"));
        return m;
    }

    public boolean isDone() { return progress >= amount; }

    public Item item() { return BuiltInRegistries.ITEM.get(ResourceLocation.parse(target)); }

    /** For example "Defeat rogue cultivators: 2 / 4". */
    public Component describe(boolean withProgress) {
        if (type == Type.HUNT) return what();
        return Component.empty().append(what()).append(withProgress ? ": " + Math.min(progress, amount) + " / " + amount : " \u00d7" + amount);
    }
    /** The same without numbers. */
    public Component what() {
        return switch (type) {
            case GATHER -> Component.translatable("mission.endlessheavens.gather", item().getDescription());
            case BEASTS -> target.isEmpty() ? Component.translatable("mission.endlessheavens.any_beast")
                    : Component.translatable("mission.endlessheavens.beasts", Component.translatable("entity.endlessheavens." + target));
            case WAR -> Component.translatable("mission.endlessheavens.war", Sect.byName(target) == null ? target : Sect.byName(target).displayName());
            default -> Component.translatable("mission.endlessheavens." + type.name().toLowerCase(Locale.ROOT));
        };
    }

    /** Three choices. The same random numbers give the same choices, so asking again does not change them. */
    static List<Mission> offers(RandomSource random, int realm, @Nullable Sect enemy) {
        List<Mission> all = new ArrayList<>();
        int level = realm + 1;
        all.add(new Mission(Type.ROGUES, "", 2 + random.nextInt(2 + realm), 20 + 12 * level, false));
        String[] kinds = {"", SpiritBeast.Kind.SPIRIT_FOX.id(), SpiritBeast.Kind.IRONBACK_BOAR.id(), SpiritBeast.Kind.MIST_TIGER.id()};
        all.add(new Mission(Type.BEASTS, kinds[random.nextInt(kinds.length)], 2 + random.nextInt(3), 18 + 12 * level, false));
        all.add(new Mission(Type.GATHER, ModBlocks.HERBS.get(random.nextInt(ModBlocks.HERBS.size())).getId().toString(), 4 + random.nextInt(5), 16 + 8 * level, false));
        all.add(new Mission(Type.GATHER, random.nextBoolean() ? ModItems.SPIRIT_STONE.getId().toString() : "minecraft:iron_ingot", 6 + random.nextInt(7), 18 + 8 * level, false));
        all.add(new Mission(Type.HUNT, "", 1, 30 + 18 * level, false));
        while (all.size() > 3) all.remove(random.nextInt(all.size()));
        if (enemy != null) all.add(new Mission(Type.WAR, enemy.getSerializedName(), 3 + random.nextInt(3), 50 + 25 * level, false));
        return all;
    }
}
