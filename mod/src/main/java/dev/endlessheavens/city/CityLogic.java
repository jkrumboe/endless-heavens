package dev.endlessheavens.city;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.array.ArrayKind;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.TalismanItem;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.sect.Trading;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.story.StoryLogic;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** How a settlement treats somebody: standing, prices, gifts, and what happens to those who misbehave. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class CityLogic {
    /** Below this the guards draw their weapons. */
    private static final int HUNTED = -60;
    /** For tests and scripts, where nobody has built a city. */
    public static final Map<ServerPlayer, Spot> PRETEND = new WeakHashMap<>();

    private CityLogic() {}

    public static CityLife life(ServerPlayer p) { return CultivationLogic.get(p).city; }
    private static void changed(ServerPlayer p) { CultivationLogic.get(p).markChanged(); }

    /** The settlement the player is in, or NOWHERE. */
    public static Spot here(ServerPlayer p) {
        Spot s = PRETEND.get(p);
        return s != null ? s : StoryLogic.spot(p);
    }

    /** Days as people count them: a night in bed is over in the morning. */
    public static long day(ServerPlayer p) { return day(p.serverLevel()); }
    public static long day(ServerLevel level) { return level.getServer().overworld().getDayTime() / 24000; }

    // --- Standing ---

    public static Component tierName(int tier) { return Component.translatable("repute.endlessheavens." + tier); }
    public static int tier(ServerPlayer p, Spot spot) {
        CityLife.Town t = spot == Spot.NOWHERE ? null : life(p).towns.get(CityLife.key(spot));
        return t == null ? 0 : t.tier();
    }
    public static int tier(ServerPlayer p) { return tier(p, here(p)); }

    public static void addRepute(ServerPlayer p, Spot spot, int amount) {
        if (amount == 0 || spot.name().isEmpty()) return;
        CityLife.Town t = life(p).town(spot);
        int before = t.tier();
        t.add(amount);
        changed(p);
        int now = t.tier();
        if (now == before) return;
        p.sendSystemMessage(Component.translatable(now > before ? "message.endlessheavens.repute_up" : "message.endlessheavens.repute_down", spot.displayName(), tierName(now)).withStyle(now > before ? ChatFormatting.GOLD : ChatFormatting.RED));
        while (t.best < now) reward(p, spot, ++t.best);
    }

    /** A settlement thanks somebody it has come to know. */
    private static void reward(ServerPlayer p, Spot spot, int tier) {
        int realm = Realm.of(p).ordinal();
        ItemStack gift = switch (tier) {
            case 1 -> Pill.QI_GATHERING.stack(Quality.FINE, 3);
            case 2 -> Quality.FINE.on(new ItemStack(ModItems.TALISMANS.get(TalismanItem.Kind.values()[p.getRandom().nextInt(TalismanItem.Kind.values().length)]).get(), 3));
            case 3 -> Quality.FINE.on(ArrayKind.GATHERING.stack());
            default -> Trading.treasure(p.getRandom(), 1, null).item();
        };
        int stones = Math.round(new int[] {5, 15, 40, 100}[tier - 1] * (1 + 0.5F * realm));
        p.sendSystemMessage(Component.translatable("message.endlessheavens.repute_gift." + tier, spot.displayName(), stones, gift.getHoverName()).withStyle(ChatFormatting.YELLOW));
        Purse.give(p, stones);
        SectLogic.give(p, gift);
        if (tier == 4) CultivationLogic.get(p).discover("honoured");
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6F, 1);
    }

    /** Percent. Nobody gives things away, or friends could sell them again at a profit. */
    public static final int MOST_OFF = 40;

    /** A price in stones, for somebody known here. Festivals make it lower still. */
    public static int price(ServerPlayer p, int price) {
        Spot here = here(p);
        if (here == Spot.NOWHERE) return price;
        int off = 5 * Math.max(0, tier(p, here)) + (Festival.today(p, here) != null ? 10 : 0) - Caravans.prices(p.server, here) + dev.endlessheavens.heart.Exams.discount(p);
        return Math.max(1, (price * (100 - Math.min(MOST_OFF, off)) + 99) / 100);
    }

    // --- Talking ---

    /** Whatever a citizen has to say because of the city, before any small talk. Null: nothing special. */
    @Nullable
    public static Page greet(ServerPlayer p, Citizen c) {
        Spot here = here(p);
        Page page = Jobs.meet(p, c, here);
        if (page != null || here == Spot.NOWHERE) return page;
        return Jobs.wishesFrom(p, c) && tier(p, here) >= 0 ? Jobs.ask(p, c, here) : null;
    }

    /** Answers that belong to the city: work, festivals, fines. */
    public static void options(ServerPlayer p, Citizen c, Page page) {
        Spot here = here(p);
        if (here == Spot.NOWHERE) return;
        Festivals.options(p, c, here, page);
        if (c.getKind() == Citizen.Kind.CHILD || c.getKind() == Citizen.Kind.MONK) return;
        if (tier(p, here) < 0) {
            if (c.getKind() != Citizen.Kind.GUARD) return;
            int fine = Math.round(12 * (1 + 0.5F * Realm.of(p).ordinal()));
            page.option(Component.translatable("dialogue.endlessheavens.option.fine", fine), Purse.count(p) >= fine, q -> {
                if (!Purse.take(q, fine)) return null;
                CityLife.Town t = life(q).town(here);
                addRepute(q, here, -t.repute);
                return Page.of("fine_paid").leave();
            });
            return;
        }
        Jobs.handIn(p, here, page);
        if (c.getKind() == Citizen.Kind.CITIZEN || c.getKind() == Citizen.Kind.GUARD || c.getKind() == Citizen.Kind.LORD) page.option("option.work", q -> Jobs.board(q, here));
    }

    /** When people celebrate here. */
    public static Page nextFestival(ServerPlayer p, Spot here) {
        for (int i = 0; i < Festival.PERIOD; i++) {
            Festival f = Festival.on(here, day(p) + i);
            if (f != null) return i == 0 ? Page.of("festival.today", f.displayName()) : Page.of(i == 1 ? "festival.tomorrow" : "festival.next", f.displayName(), i);
        }
        return Page.of("festival.today", Component.empty());
    }

    // --- Events ---

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator()) return;
        Festivals.race(p);
        if (p.tickCount % 20 != 13) return;
        Jobs.tick(p);
        Spot here = here(p);
        Festivals.tick(p, here);
        NightLife.tick(p, here);
        if (here != Spot.NOWHERE && p.tickCount % 100 == 13 && !p.isCreative()) {
            CityLife.Town t = life(p).towns.get(CityLife.key(here));
            if (t != null && t.repute <= HUNTED) for (Citizen g : p.serverLevel().getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(14, 6, 14), g -> g.getKind() == Citizen.Kind.GUARD && g.getTarget() == null)) g.setTarget(p);
        }
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof ServerPlayer p) {
            Festivals.stop(p);
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer p)) return;
        Jobs.onKill(p, victim);
        if (victim instanceof Citizen && !p.isCreative()) addRepute(p, here(p), -30);
    }

    /** Whoever strikes a citizen loses what the city thought of them. */
    public static void struck(ServerPlayer p) { addRepute(p, here(p), -2); }

    /** A light over those who want something. */
    public static void showWish(Citizen c) {
        if (c.tickCount % 24 != 0 || !Jobs.wishes(c)) return;
        ServerLevel level = (ServerLevel) c.level();
        for (ServerPlayer p : level.players()) if (p.distanceToSqr(c) < 28 * 28 && here(p) != Spot.NOWHERE && Jobs.wishesFrom(p, c)) level.sendParticles(p, Qi.of(Qi.Look.RUNE, Qi.PALE, 0.8F, 28), false, c.getX(), c.getY() + c.getBbHeight() + 0.6, c.getZ(), 1, 0, 0, 0, 0);
    }
}
