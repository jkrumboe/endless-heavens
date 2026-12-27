package dev.endlessheavens.sect;

import dev.endlessheavens.craft.Cost;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.network.Network;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** A counter with goods on it. The server keeps the prices, the client only shows them and says what it wants. */
public final class Shop {
    /** What is paid with. */
    public enum Currency { STONES, CONTRIBUTION }

    /**
     * Something on the counter. The note says why it cannot be bought, or is empty. most: how many times it can be taken at once.
     * The action hands it over; paying has already happened then.
     */
    public record Ware(ItemStack item, int price, int most, Component note, java.util.function.BiConsumer<ServerPlayer, Integer> action) {
        public boolean isOpen() { return most > 0; }
    }

    /** goods: what is sold. wanted: what the player can sell here, with "most" being how much of it the player has. */
    public record Counter(@Nullable LivingEntity seller, Component name, Component greeting, Currency currency, Function<ServerPlayer, List<Ware>> goods, @Nullable Function<ServerPlayer, List<Ware>> wanted,
            @Nullable java.util.function.Consumer<ServerPlayer> back) {}

    private record Session(Counter counter, List<Ware> goods, List<Ware> wanted) {}
    private static final Map<ServerPlayer, Session> OPEN = new WeakHashMap<>();
    public static final int MOST = 64;

    private Shop() {}

    public static int balance(ServerPlayer p, Currency c) { return c == Currency.STONES ? p.getInventory().countItem(ModItems.SPIRIT_STONE.get()) : SectLogic.get(p).contribution; }

    public static Ware ware(ItemStack item, int price, int most) { return new Ware(item, price, most, Component.empty(), (p, n) -> { for (int i = 0; i < n; i++) SectLogic.give(p, item.copy()); }); }
    public static Ware closed(ItemStack item, int price, Component why) { return new Ware(item, price, 0, why, (p, n) -> {}); }

    public static void open(ServerPlayer p, Counter c) {
        List<Ware> goods = c.goods.apply(p), wanted = c.wanted == null ? List.of() : c.wanted.apply(p);
        OPEN.put(p, new Session(c, goods, wanted));
        Network.send(p, new Network.ShopPayload(new Network.ShopHead(c.seller == null ? -1 : c.seller.getId(), c.name, c.greeting, c.currency.ordinal(), balance(p, c.currency)), entries(goods), entries(wanted), (c.wanted == null ? 0 : 1) | (c.back == null ? 0 : 2)));
    }

    private static List<Network.ShopEntry> entries(List<Ware> all) { return all.stream().map(w -> new Network.ShopEntry(w.item, w.price, w.most, w.note)).toList(); }

    @Nullable
    private static Session session(ServerPlayer p) {
        Session s = OPEN.get(p);
        if (s == null || s.counter.seller != null && (!s.counter.seller.isAlive() || s.counter.seller.distanceToSqr(p) > 100)) return null;
        return s;
    }

    public static void buy(ServerPlayer p, int index, int amount) {
        Session s = session(p);
        if (s == null || index < 0 || index >= s.goods.size() || amount < 1) return;
        Ware seen = s.goods.get(index), w = s.counter.goods.apply(p).stream().filter(x -> x.price == seen.price && ItemStack.matches(x.item, seen.item)).findFirst().orElse(null);
        if (w == null) { // somebody was faster
            open(p, s.counter);
            return;
        }
        int n = Math.min(amount, Math.min(w.most, MOST));
        if (n < 1 || balance(p, s.counter.currency) < (long) w.price * n) return;
        if (s.counter.currency == Currency.STONES) Cost.take(p, ModItems.SPIRIT_STONE.get(), w.price * n);
        else {
            SectLogic.get(p).contribution -= w.price * n;
            CultivationLogic.get(p).markChanged();
        }
        w.action.accept(p, n);
        done(p, s.counter);
    }

    public static void sell(ServerPlayer p, int index, int amount) {
        Session s = session(p);
        if (s == null || index < 0 || index >= s.wanted.size() || amount < 1) return;
        Ware w = s.wanted.get(index);
        int each = w.item.getCount(), n = Math.min(amount, count(p, w.item) / each);
        if (n < 1) return;
        int left = n * each;
        for (ItemStack stack : p.getInventory().items) {
            if (left == 0) break;
            if (!ItemStack.isSameItemSameComponents(stack, w.item)) continue;
            int take = Math.min(left, stack.getCount());
            stack.shrink(take);
            left -= take;
        }
        for (int stones = n * w.price; stones > 0; stones -= 64) SectLogic.give(p, new ItemStack(ModItems.SPIRIT_STONE.get(), Math.min(64, stones)));
        done(p, s.counter);
    }

    private static void done(ServerPlayer p, Counter c) {
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.4F);
        open(p, c);
    }

    public static void leave(ServerPlayer p, boolean back) {
        Session s = OPEN.remove(p);
        if (back && s != null && s.counter.back != null) s.counter.back.accept(p);
    }

    static int count(ServerPlayer p, ItemStack like) { return p.getInventory().items.stream().filter(s -> ItemStack.isSameItemSameComponents(s, like)).mapToInt(ItemStack::getCount).sum(); }

    /** For tests: what is on the counter in front of the player. */
    public static List<Ware> goods(ServerPlayer p) { return OPEN.get(p) == null ? List.of() : OPEN.get(p).goods; }
    public static List<Ware> wanted(ServerPlayer p) { return OPEN.get(p) == null ? List.of() : OPEN.get(p).wanted; }
}
