package dev.endlessheavens.sect;

import dev.endlessheavens.craft.Cost;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.PillItem;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.TalismanItem;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.craft.WeaponSoul;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.cultivation.Manual;
import dev.endlessheavens.entity.Merchant;
import dev.endlessheavens.item.ManualItem;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.ScrollItem;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.world.SpiritWorld;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Buying, selling and bidding with spirit stones. */
public final class Trading {
    private static final int GOODS = 6, LOTS_PER_DAY = 3;

    private Trading() {}

    private record Offer(ItemStack item, int price) {}

    private static Component text(String key, Object... args) { return Component.translatable("dialogue.endlessheavens." + key, args); }
    private static int stones(ServerPlayer p) { return p.getInventory().countItem(ModItems.SPIRIT_STONE.get()); }
    private static Component count(ItemStack stack) { return Component.empty().append(stack.getCount() > 1 ? stack.getCount() + " \u00d7 " : "").append(stack.getHoverName()); }

    public static void talk(ServerPlayer p, Merchant m) {
        Component name = Component.empty().append(m.getName()).append(", ").append(Component.translatable(m.isAuctioneer() ? "role.endlessheavens.auctioneer" : "role.endlessheavens.merchant"));
        Dialogue.open(p, m, name, m.isAuctioneer() ? auction(p, m.grade()) : shop(p, m));
    }

    // --- Shop ---

    private static List<Offer> goods(ServerPlayer p, Merchant m) {
        List<Offer> all = new ArrayList<>();
        for (var herb : ModBlocks.HERBS) all.add(new Offer(new ItemStack(herb.get(), 4), 2));
        for (Pill pill : new Pill[] {Pill.QI_GATHERING, Pill.HEALING, Pill.CLEAR_MIND, Pill.BODY_TEMPERING}) all.add(new Offer(pill.stack(Quality.COMMON, 2), 5));
        all.add(new Offer(Pill.HEAVEN_WARD.stack(Quality.COMMON, 1), 12));
        for (var talisman : ModItems.TALISMANS.values()) all.add(new Offer(new ItemStack(talisman.get(), 2), 4));
        for (Technique t : new Technique[] {Technique.SWORD_WAVE, Technique.IRON_BODY}) all.add(new Offer(ModItems.scroll(t), 14));
        for (Manual x : new Manual[] {Manual.FLOWING_RIVER, Manual.STONE_BODY}) all.add(new Offer(ModItems.manual(x), 18));
        all.add(new Offer(new ItemStack(ModItems.BEAST_CORE.get()), 5));
        all.add(new Offer(new ItemStack(ModBlocks.ALCHEMY_CAULDRON.get()), 10));
        if (SpiritWorld.is(p.level())) { // better goods, and nobody sells the simple ones
            all.clear();
            for (Pill pill : Pill.values()) all.add(new Offer(pill.stack(Quality.FINE, 2), 14));
            all.add(new Offer(Pill.SPIRIT_ASCENT.stack(Quality.HEAVENLY, 1), 30));
            for (Technique t : new Technique[] {Technique.STAR_FALL, Technique.SWORD_ARRAY, Technique.SWORD_RAIN}) all.add(new Offer(ModItems.scroll(t), 60));
            for (Manual x : new Manual[] {Manual.NINE_PHOENIX, Manual.HEAVEN_SWALLOWING}) all.add(new Offer(ModItems.manual(x), 90));
            all.add(new Offer(new ItemStack(ModItems.BEAST_CORE.get(), 4), 14));
            all.add(new Offer(new ItemStack(ModBlocks.FORMATION_CORE.get()), 24));
        }
        RandomSource random = RandomSource.create(m.getUUID().getLeastSignificantBits() ^ SectLogic.day(p) * 7919);
        while (all.size() > GOODS) all.remove(random.nextInt(all.size()));
        return all;
    }

    private static Page shop(ServerPlayer p, Merchant m) {
        Page page = Page.of("shop", stones(p));
        for (Offer o : goods(p, m)) page.option(text("option.price", count(o.item), o.price), stones(p) >= o.price, o.item, q -> {
            if (stones(q) < o.price) return shop(q, m);
            Cost.take(q, ModItems.SPIRIT_STONE.get(), o.price);
            SectLogic.give(q, o.item.copy());
            return shop(q, m);
        });
        return page.option("option.sell", q -> sell(q, m)).leave();
    }

    /** What the merchant pays, for how many of it. Null if it is of no interest. */
    private static Offer worth(ItemStack s) {
        if (s.is(ModItems.HERBS)) return new Offer(s.copyWithCount(6), 1);
        if (s.is(ModItems.BEAST_CORE.get())) return new Offer(s.copyWithCount(1), 2);
        if (s.is(Items.EMERALD)) return new Offer(s.copyWithCount(2), 1);
        if (s.is(Items.DIAMOND)) return new Offer(s.copyWithCount(1), 4);
        if (s.is(Items.GOLD_INGOT)) return new Offer(s.copyWithCount(3), 1);
        if (s.getItem() instanceof ManualItem) return new Offer(s.copyWithCount(1), 7);
        if (s.getItem() instanceof ScrollItem) return new Offer(s.copyWithCount(1), 5);
        if (s.getItem() instanceof PillItem) return new Offer(s.copyWithCount(1), 1 + s.getOrDefault(ModItems.QUALITY.get(), Quality.COMMON).ordinal());
        return null;
    }

    private static Page sell(ServerPlayer p, Merchant m) {
        Page page = Page.of("sell", stones(p));
        Set<Item> seen = new LinkedHashSet<>();
        for (ItemStack s : p.getInventory().items) {
            if (s.isEmpty() || seen.size() >= 8) continue;
            Offer o = worth(s);
            if (o == null || !seen.add(s.getItem())) continue;
            page.option(text("option.sell_for", count(o.item), o.price), s.getCount() >= o.item.getCount(), o.item, q -> {
                if (s.getCount() >= o.item.getCount() && ItemStack.isSameItemSameComponents(s, o.item) && q.getInventory().items.contains(s)) {
                    s.shrink(o.item.getCount());
                    SectLogic.give(q, new ItemStack(ModItems.SPIRIT_STONE.get(), o.price));
                }
                return sell(q, m);
            });
        }
        return page.option("option.back", q -> shop(q, m));
    }

    // --- Auction ---

    /** The value is what rivals think it is worth, more or less. */
    private static Offer lot(RandomSource r, int grade) {
        if (grade > 0 && r.nextInt(7) == 0) return new Offer(new ItemStack(ModItems.SOUL_LOTUS.get()), grade == 1 ? 140 : 220);
        ItemStack weapon = new ItemStack(ModItems.WEAPONS.get(WeaponItem.Kind.values()[r.nextInt(3)]).get());
        weapon.set(ModItems.SOUL.get(), new WeaponSoul(1, 60, 1));
        List<Offer> all = List.of(new Offer(weapon, 40), new Offer(ModItems.manual(Manual.HEAVEN_SWALLOWING), 60), new Offer(ModItems.manual(Manual.BLAZING_SUN), 26),
                new Offer(ModItems.manual(Manual.CRIMSON_BATTLE), 26), new Offer(ModItems.scroll(Technique.PETAL_BLADES), 24), new Offer(ModItems.scroll(Technique.LIONS_ROAR), 24),
                new Offer(ModItems.scroll(Technique.DRAGON_UPPERCUT), 20), new Offer(Pill.MARROW_CLEANSING.stack(Quality.FINE, 1), 45), new Offer(Pill.SPIRIT_ASCENT.stack(Quality.HEAVENLY, 2), 30),
                new Offer(Pill.HEAVEN_WARD.stack(Quality.HEAVENLY, 1), 34), new Offer(new ItemStack(ModBlocks.FORMATION_CORE.get()), 20), new Offer(new ItemStack(Items.NETHERITE_SCRAP, 2), 28));
        if (grade > 0 && r.nextInt(3) > 0) { // the treasures of the great houses
            ItemStack fine = weapon.copy();
            fine.set(ModItems.SOUL.get(), new WeaponSoul(grade + 1, 60, 1));
            all = grade == 1
                    ? List.of(new Offer(fine, 95), new Offer(ModItems.scroll(Technique.SWORD_RAIN), 70), new Offer(ModItems.scroll(Technique.SPRING_RAIN), 65), new Offer(ModItems.manual(Manual.HEAVEN_SWALLOWING), 60),
                            new Offer(Pill.MARROW_CLEANSING.stack(Quality.HEAVENLY, 1), 80), new Offer(Pill.SPIRIT_ASCENT.stack(Quality.HEAVENLY, 4), 58), new Offer(new ItemStack(ModItems.BEAST_CORE.get(), 12), 40))
                    : List.of(new Offer(fine, 180), new Offer(ModItems.scroll(Technique.STAR_FALL), 130), new Offer(ModItems.scroll(Technique.SWORD_ARRAY), 120), new Offer(ModItems.manual(Manual.NINE_PHOENIX), 170),
                            new Offer(Pill.MARROW_CLEANSING.stack(Quality.HEAVENLY, 3), 210), new Offer(Pill.HEAVEN_WARD.stack(Quality.HEAVENLY, 4), 120), new Offer(new ItemStack(Items.NETHERITE_INGOT, 2), 150));
        }
        return all.get(r.nextInt(all.size()));
    }

    private static Page auction(ServerPlayer p, int grade) {
        Standing s = SectLogic.get(p);
        long day = SectLogic.day(p);
        if (s.auctionDay != day) {
            s.auctionDay = day;
            s.lots = 0;
        }
        if (s.lots >= lotsPerDay(grade)) return Page.of("auction_over").leave();
        RandomSource r = p.getRandom();
        Offer lot = lot(r, grade);
        int start = Math.max(1, lot.price / 3), limit = Math.max(start, (int) (lot.price * ((isTreasure(lot) ? 1 : 0.5) + r.nextDouble()))); // nobody lets a lotus go cheaply
        return Page.of("auction", lotsPerDay(grade) - s.lots, stones(p)).option("option.next_lot", q -> {
            s.lots++;
            return bidding(q, lot, start, limit, rival(q), grade);
        }).leave();
    }

    private static boolean isTreasure(Offer lot) { return lot.item.is(ModItems.SOUL_LOTUS.get()); }

    private static int lotsPerDay(int grade) { return LOTS_PER_DAY + 2 * grade; }

    private static Component rival(ServerPlayer p) {
        return p.getRandom().nextInt(4) == 0 ? text("bidder.stranger") : Sect.values()[p.getRandom().nextInt(Sect.values().length)].displayName();
    }

    private static Page bidding(ServerPlayer p, Offer lot, int bid, int limit, Component holder, int grade) {
        Page page = new Page(text(isTreasure(lot) ? "bidding_treasure" : "bidding", count(lot.item), bid, holder, stones(p)));
        for (int raise : new int[] {1, Math.max(3, lot.price / 6), Math.max(6, lot.price / 3)}) {
            int mine = bid + raise;
            page.option(text("option.bid", mine), stones(p) >= mine, lot.item, q -> {
                // Big raises can scare the others away early.
                boolean scared = q.getRandom().nextInt(100) < 60 * raise / lot.price;
                if (mine < limit && !scared) return bidding(q, lot, mine + 1 + q.getRandom().nextInt(Math.max(1, lot.price / 10)), limit, rival(q), grade);
                if (stones(q) < mine) return auction(q, grade);
                Cost.take(q, ModItems.SPIRIT_STONE.get(), mine);
                SectLogic.give(q, lot.item.copy());
                return new Page(text("auction_won", count(lot.item), mine)).option("option.back", x -> auction(x, grade));
            });
        }
        return page.option("option.withdraw", x -> auction(x, grade));
    }
}
