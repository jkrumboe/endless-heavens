package dev.endlessheavens.heart;

import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.city.News;
import dev.endlessheavens.craft.Artisan;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Method;
import dev.endlessheavens.craft.Minigame;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.Recipe;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.story.Saga.Spot;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** The guilds of the great cities confirm what somebody can do. One question, one piece of work, and people will know. */
public final class Exams {
    public static final int QUESTIONS = 4, ANSWERS = 3;
    private static final int KNOWS = 12;

    private Exams() {}

    /** Only large cities have guilds. */
    public static boolean isHeld(Spot town) { return town.radius() >= 100; }
    public static int fee(int rank) { return 6 * rank * rank + 4; }
    /** Out of 100. */
    public static int needed(int rank) { return 50 + 5 * rank; }

    public static Page page(ServerPlayer p, java.util.function.Function<ServerPlayer, Page> back) {
        Cultivation c = CultivationLogic.get(p);
        Page page = Page.of("exam");
        for (Craft craft : Craft.values()) {
            int rank = c.artisan.skill(craft).rank, badge = c.heart.badge(craft);
            ItemStack icon = new ItemStack(craft.station());
            if (rank <= badge) {
                page.option(Component.translatable("dialogue.endlessheavens.option.exam_" + (badge == 0 ? "early" : "done"), craft.displayName(), craft.rankName(badge)), false, icon, q -> null);
                continue;
            }
            boolean today = c.heart.examDay[craft.ordinal()] == CityLogic.day(p);
            page.option(Component.translatable("dialogue.endlessheavens.option.exam" + (today ? "_tomorrow" : ""), craft.displayName(), craft.rankName(rank), fee(rank)), !today && Purse.count(p) >= fee(rank), icon, q -> begin(q, craft));
        }
        return page.option("option.back", back).leave();
    }

    private static Page begin(ServerPlayer p, Craft craft) {
        Cultivation c = CultivationLogic.get(p);
        int rank = c.artisan.skill(craft).rank;
        if (rank <= c.heart.badge(craft) || c.heart.examDay[craft.ordinal()] == CityLogic.day(p) || !Purse.take(p, fee(rank))) return null;
        c.heart.examDay[craft.ordinal()] = CityLogic.day(p);
        c.markChanged();
        int n = p.getRandom().nextInt(QUESTIONS);
        String key = "exam." + craft.id() + "." + n;
        Page page = Page.of(key);
        List<Integer> order = new ArrayList<>(IntStream.range(0, ANSWERS).boxed().toList());
        java.util.Collections.shuffle(order, new java.util.Random(p.getRandom().nextLong()));
        for (int a : order) page.option(Component.translatable("dialogue.endlessheavens." + key + "." + a), true, q -> Page.of(a == 0 ? "exam.right" : "exam.wrong").option("option.exam_work", x -> {
            work(x, craft, rank, a == 0);
            return null;
        }));
        return page;
    }

    /** Something the candidate should be able to make. The guild pays for what goes into it. */
    static Recipe piece(ServerPlayer p, Craft craft, int rank, RandomSource random) {
        List<Recipe> all = Recipe.all(craft, p).stream().filter(r -> !r.worksOnHeld() && r.pill() != Pill.NINE_TURNS && r.tier(p) <= rank).toList();
        int best = all.stream().mapToInt(r -> r.tier(p)).max().orElse(0);
        all = all.stream().filter(r -> r.tier(p) == best).toList();
        return all.get(random.nextInt(all.size()));
    }

    private static void work(ServerPlayer p, Craft craft, int rank, boolean knows) {
        Artisan a = CultivationLogic.get(p).artisan;
        Recipe r = piece(p, craft, rank, p.getRandom());
        Minigame.start(p, 80 + 10 * r.tier(p), false, (q, score, extra) -> judge(q, craft, rank, score, knows));
        Network.send(p, new Network.CraftPayload(craft.ordinal(), r.id(), Method.PROPER.ordinal(), Math.max(0.8F * rank, r.difficulty(p, Method.PROPER)), a.bits(), p.getRandom().nextLong(), r.cost(p).items(),
                IntStream.of(r.shape(p)).boxed().toList()));
    }

    static void judge(ServerPlayer p, Craft craft, int rank, int score, boolean knows) {
        Cultivation c = CultivationLogic.get(p);
        int points = Math.min(100, score + (knows ? KNOWS : 0));
        Component guild = Component.translatable("dialogue.endlessheavens.exam.guild." + craft.id());
        if (points < needed(rank)) {
            Dialogue.open(p, null, guild, Page.of("exam.failed", points, needed(rank)).leave());
            return;
        }
        boolean first = c.heart.badge(craft) == 0;
        c.heart.setBadge(craft, rank);
        c.discover("badge");
        if (rank == Craft.LAST_RANK) c.discover("badge_best");
        if (first) SectLogic.give(p, new ItemStack(ModItems.BADGES.get(craft).get()));
        c.saga.addRenown(2 + rank);
        CultivationLogic.addInsight(p, 8 * rank);
        c.markChanged();
        if (rank >= 3) News.add(p.server, "exam", p.getDisplayName(), craft.rankName(rank));
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1);
        Dialogue.open(p, null, guild, Page.of("exam.passed", points, craft.rankName(rank)).leave());
    }

    /** What a shop takes off for somebody with a name, in percent. */
    public static int discount(ServerPlayer p) {
        Heart h = Hearts.of(p);
        Craft best = h.pride();
        return best == null ? 0 : 2 * h.badge(best);
    }
}
