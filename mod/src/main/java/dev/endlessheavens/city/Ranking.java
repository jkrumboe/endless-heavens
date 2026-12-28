package dev.endlessheavens.city;

import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.sect.Dialogue.Page;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;

/** The ten great names of a world. They challenge each other, rise and fall over the weeks, and a player can become one of them. */
public final class Ranking extends SavedData {
    public static final int PLACES = 10, MASTERS = 16;
    private static final String[] LOOKS = {"elder", "azure_cloud_master", "star_smith", "crimson_moon_woman", "stranger", "moon_keeper_woman", "iron_mountain_master", "challenger", "hundred_herbs_woman", "monk", "thousand_shadows_master", "nine_heavens_woman",
            "regent", "fortune_teller_woman", "rogue_cultivator", "azure_cloud_woman"};

    /** Either one of the masters, or a player with their name. */
    private record Entry(int master, String player) {
        Component shown() { return master >= 0 ? name(master) : Component.literal(player).withStyle(ChatFormatting.GOLD); }
    }

    private final List<Entry> list = new ArrayList<>();
    /** The day of the last change. */
    private long day = -1;

    private static Ranking of(MinecraftServer server) {
        Ranking r = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Ranking::new, Ranking::load), "endlessheavens_ranking");
        if (r.list.isEmpty()) { // a new world, or one from before
            List<Integer> all = new ArrayList<>();
            for (int i = 0; i < MASTERS; i++) all.add(i);
            java.util.Collections.shuffle(all, new java.util.Random(server.overworld().getSeed()));
            for (int i = 0; i < PLACES; i++) r.list.add(new Entry(all.get(i), ""));
            r.setDirty();
        }
        return r;
    }

    public static Component name(int master) { return Component.translatable("master.endlessheavens." + Math.floorMod(master, MASTERS)); }
    public static String look(int master) { return LOOKS[Math.floorMod(master, MASTERS)]; }
    /** From 0, or -1 for somebody who is not among them. */
    public static int place(MinecraftServer server, int master) {
        List<Entry> all = of(server).list;
        for (int i = 0; i < all.size(); i++) if (all.get(i).master == master) return i;
        return -1;
    }
    /** Nobody at the top is weak, and nobody at the end is a beginner. */
    public static Realm realm(MinecraftServer server, int master) {
        int place = place(server, master);
        return Realm.byIndex(place < 0 ? 2 : place < 2 ? 5 : place < 5 ? 4 : place < 8 ? 3 : 2);
    }
    /** Who is on the road today near a certain place, or -1. */
    public static int guest(MinecraftServer server, int where) {
        List<Integer> all = of(server).list.stream().map(Entry::master).filter(m -> m >= 0).toList();
        int n = Math.floorMod(where * 31 + (int) CityLogic.day(server.overworld()) * 7919, 3 * PLACES);
        return n < all.size() ? all.get(n) : -1;
    }

    // --- The weeks go by ---

    /** Once a day, two of them meet. */
    static void tick(MinecraftServer server) {
        Ranking r = of(server);
        long now = CityLogic.day(server.overworld());
        if (r.day == now) return;
        boolean first = r.day < 0;
        r.day = now;
        r.setDirty();
        if (!first) r.turn(server, server.overworld().random);
    }

    void turn(MinecraftServer server, RandomSource random) {
        if (random.nextInt(9) == 0) { // somebody withdraws from the world, and somebody new comes out of it
            int i = random.nextInt(list.size());
            Entry gone = list.get(i);
            List<Integer> free = new ArrayList<>();
            for (int m = 0; m < MASTERS; m++) {
                int k = m;
                if (list.stream().noneMatch(e -> e.master == k)) free.add(m);
            }
            if (gone.master >= 0 && !free.isEmpty()) {
                list.remove(i);
                int come = free.get(random.nextInt(free.size()));
                list.add(new Entry(come, ""));
                News.add(server, "master_gone", gone.shown(), name(come));
                return;
            }
        }
        int i = 1 + random.nextInt(list.size() - 1);
        Entry low = list.get(i), high = list.get(i - 1);
        if (low.master < 0 || high.master < 0) return; // players fight for themselves
        if (random.nextInt(100) < 45) {
            list.set(i - 1, low);
            list.set(i, high);
            News.add(server, "master_rises", low.shown(), high.shown(), i);
        } else News.add(server, "master_holds", high.shown(), low.shown(), i);
    }

    /** A player has won against one of them, and takes the place if it is a better one. */
    public static void beaten(ServerPlayer p, int master) {
        Ranking r = of(p.server);
        String name = p.getGameProfile().getName();
        int theirs = place(p.server, master), mine = -1;
        for (int i = 0; i < r.list.size(); i++) if (r.list.get(i).player.equals(name)) mine = i;
        if (theirs < 0) return;
        News.add(p.server, "master_beaten", Component.literal(name), name(master), theirs + 1);
        if (mine >= 0 && mine < theirs) return;
        if (mine >= 0) r.list.remove(mine);
        r.list.add(theirs, new Entry(-1, name));
        while (r.list.size() > PLACES) r.list.removeLast();
        r.setDirty();
        dev.endlessheavens.cultivation.CultivationLogic.get(p).discover("among_the_ten");
        p.sendSystemMessage(Component.translatable("message.endlessheavens.ranking", theirs + 1).withStyle(ChatFormatting.GOLD));
    }

    public static Page page(ServerPlayer p) {
        MutableComponent text = Component.translatable("dialogue.endlessheavens.ranking");
        List<Entry> all = of(p.server).list;
        for (int i = 0; i < all.size(); i++) text.append("\n").append(Component.literal((i + 1) + ". ").withStyle(i < 3 ? ChatFormatting.GOLD : ChatFormatting.GRAY)).append(all.get(i).shown());
        return new Page(text);
    }

    // --- Saving ---

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag all = new ListTag();
        for (Entry e : list) {
            CompoundTag one = new CompoundTag();
            one.putInt("master", e.master);
            one.putString("player", e.player);
            all.add(one);
        }
        tag.put("list", all);
        tag.putLong("day", day);
        return tag;
    }

    private static Ranking load(CompoundTag tag, HolderLookup.Provider provider) {
        Ranking r = new Ranking();
        for (Tag t : tag.getList("list", Tag.TAG_COMPOUND)) if (t instanceof CompoundTag one) r.list.add(new Entry(Mth.clamp(one.getInt("master"), -1, MASTERS - 1), one.getString("player")));
        r.day = tag.getLong("day");
        return r;
    }

    /** For tests. */
    public static List<Component> names(MinecraftServer server) { return of(server).list.stream().map(Entry::shown).toList(); }
    public static void turn(MinecraftServer server) { of(server).turn(server, server.overworld().random); }
}
