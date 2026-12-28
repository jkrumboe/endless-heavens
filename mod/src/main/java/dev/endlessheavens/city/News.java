package dev.endlessheavens.city;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.sect.Dialogue.Page;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** What people talk about. Nothing here is made up: every line is written when it happens. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class News extends SavedData {
    private static final int MOST = 24, DAYS = 9, SHOWN = 3;
    private record Entry(long day, Component text) {}

    /** The newest first. */
    private final List<Entry> all = new ArrayList<>();

    private static News of(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(News::new, News::load), "endlessheavens_news"); }

    /** Texts are "news.endlessheavens.key". */
    public static void add(MinecraftServer server, String key, Object... args) {
        if (!Config.NEWS.get()) return;
        News n = of(server);
        n.all.addFirst(new Entry(CityLogic.day(server.overworld()), Component.translatable("news.endlessheavens." + key, args)));
        while (n.all.size() > MOST) n.all.removeLast();
        n.setDirty();
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 200 == 37 && Config.NEWS.get()) Ranking.tick(event.getServer());
    }

    private static List<Entry> recent(MinecraftServer server) {
        long now = CityLogic.day(server.overworld());
        return of(server).all.stream().filter(e -> now - e.day <= DAYS).toList();
    }

    /** One thing that somebody has heard, or null. */
    @Nullable
    public static Component rumour(ServerPlayer p) {
        if (!Config.NEWS.get()) return null;
        List<Entry> all = recent(p.server);
        return all.isEmpty() ? null : all.get(p.getRandom().nextInt(Math.min(all.size(), 8))).text;
    }

    /** The notes on the board, with the list of the great names behind them. */
    public static Page page(ServerPlayer p) { return page(p, 0); }
    private static Page page(ServerPlayer p, int from) {
        List<Entry> all = recent(p.server);
        MutableComponent text = Component.translatable(all.isEmpty() ? "dialogue.endlessheavens.news.none" : "dialogue.endlessheavens.news");
        long now = CityLogic.day(p.server.overworld());
        for (Entry e : all.subList(Math.min(from, all.size()), Math.min(from + SHOWN, all.size()))) {
            long ago = Math.max(0, now - e.day);
            text.append("\n\n").append(Component.translatable(ago == 0 ? "news.endlessheavens.today" : ago == 1 ? "news.endlessheavens.yesterday" : "news.endlessheavens.days_ago", ago).withStyle(net.minecraft.ChatFormatting.GRAY)).append(" ").append(e.text);
        }
        Page page = new Page(text);
        if (all.size() > from + SHOWN) page.option("option.older_news", q -> page(q, from + SHOWN).option("option.back", x -> page(x, from)).leave());
        return page.option("option.ranking", q -> Ranking.page(q).option("option.back", News::page).leave());
    }

    /** Whether something of this kind has happened lately. */
    public static boolean recent(MinecraftServer server, String key) {
        return recent(server).stream().anyMatch(e -> e.text.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents c && c.getKey().equals("news.endlessheavens." + key));
    }
    public static int count(MinecraftServer server) { return of(server).all.size(); }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (Entry e : all) {
            CompoundTag one = new CompoundTag();
            one.putLong("day", e.day);
            one.putString("text", Component.Serializer.toJson(e.text, provider));
            list.add(one);
        }
        tag.put("all", list);
        return tag;
    }

    private static News load(CompoundTag tag, HolderLookup.Provider provider) {
        News n = new News();
        for (Tag t : tag.getList("all", Tag.TAG_COMPOUND)) if (t instanceof CompoundTag one) {
            Component text = Component.Serializer.fromJson(one.getString("text"), provider);
            if (text != null) n.all.add(new Entry(one.getLong("day"), text));
        }
        return n;
    }
}
