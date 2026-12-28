package dev.endlessheavens.heart;

import dev.endlessheavens.clan.ClanLife;
import dev.endlessheavens.cultivation.Cultivation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.ToIntFunction;
import net.minecraft.network.chat.Component;

/** What comes back in the silence after the lightning. Everything here has really happened to this player. */
public enum Memory {
    BLOOD(c -> Math.min(3, c.heart.blood)),
    TRAITOR(c -> c.saga.has("traitor") ? 3 : 0),
    BETRAYED(c -> c.saga.has("betrayed") ? 2 : 0),
    FALLEN(c -> c.saga.has("night_fell") || c.saga.has("storm_fell") ? 2 : 0),
    ENEMY(c -> c.clans.bonds.values().stream().anyMatch(b -> b.mood == ClanLife.Mood.ENEMY) ? 1 : 0),
    SHAME(c -> c.saga.has("shame") ? 1 : 0),
    /** One broken promise is a mishap. */ BROKEN(c -> Math.min(3, c.heart.broken / 2));

    private final ToIntFunction<Cultivation> weight;

    Memory(ToIntFunction<Cultivation> weight) { this.weight = weight; }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Component displayName() { return Component.translatable("memory.endlessheavens." + id()); }
    int weight(Cultivation c) { return weight.applyAsInt(c); }
    /** What counts, for things that can happen again after they have been laid to rest. */
    int amount(Cultivation c) { return this == BLOOD ? c.heart.blood : this == BROKEN ? c.heart.broken / 2 : weight(c); }
    boolean isAwake(Cultivation c) { return weight(c) > 0 && amount(c) > c.heart.laid.getOrDefault(this, 0); }

    /** Everything that does not rest yet, the heaviest first. */
    public static List<Memory> awake(Cultivation c) {
        List<Memory> all = new ArrayList<>();
        for (Memory m : values()) if (m.isAwake(c)) all.add(m);
        all.sort(Comparator.comparingInt((Memory m) -> m.weight(c)).reversed());
        return all;
    }

    /** 0 to 4: what stands behind the player. */
    public static int light(Cultivation c) {
        int n = 0;
        if (c.saga.renown >= 20) n++;
        if (c.heart.deeds >= 5) n++;
        if (c.saga.has("mercy") && !c.saga.has("taken") || c.saga.has("night_averted") || c.saga.has("night_held") || c.saga.has("storm_averted") || c.saga.has("storm_held")) n++;
        if (c.heart.repaid || c.clans.bonds.values().stream().anyMatch(b -> b.mood == ClanLife.Mood.FRIEND)) n++;
        return n;
    }
}
