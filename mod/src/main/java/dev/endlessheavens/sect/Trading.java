package dev.endlessheavens.sect;

import javax.annotation.Nullable;
import dev.endlessheavens.block.PedestalEntity;
import dev.endlessheavens.city.CityLife;
import dev.endlessheavens.city.CityLogic;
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
import dev.endlessheavens.story.StoryLogic;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.world.SpiritWorld;
import java.util.ArrayList;
import java.util.List;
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

    public record Offer(ItemStack item, int price) {}

    private static Component text(String key, Object... args) { return Component.translatable("dialogue.endlessheavens." + key, args); }
    private static int stones(ServerPlayer p) { return dev.endlessheavens.item.Purse.count(p); }
    private static Component count(ItemStack stack) { return Component.empty().append(stack.getCount() > 1 ? stack.getCount() + " \u00d7 " : "").append(stack.getHoverName()); }

    public static void talk(ServerPlayer p, Merchant m) {
        Component name = Component.empty().append(m.getName()).append(", ").append(Component.translatable(m.isAuctioneer() ? "role.endlessheavens.auctioneer" : "role.endlessheavens.merchant"));
        if (CityLogic.tier(p) < 0) {
            Dialogue.open(p, m, name, Page.of("shop.unwelcome").leave());
            return;
        }
        if (m.isClosed()) {
            Dialogue.open(p, m, name, Page.of("shop.closed." + p.getRandom().nextInt(3)).option("option.wake_merchant", q -> {
                m.rouse(2400);
                shop(q, m, name);
                return null;
            }).leave());
            return;
        }
        if (!m.isAuctioneer()) {
            shop(p, m, name);
            return;
        }
        Dialogue.open(p, m, name, auction(p, m.grade()));
    }

    // --- Shop ---

    private static List<Offer> stock(int sphere) {
        List<Offer> all = new ArrayList<>();
        for (var herb : ModBlocks.HERBS) all.add(new Offer(new ItemStack(herb.get(), 4), 2));
        for (Pill pill : new Pill[] {Pill.QI_GATHERING, Pill.HEALING, Pill.CLEAR_MIND, Pill.BODY_TEMPERING}) all.add(new Offer(pill.stack(Quality.COMMON, 2), 6));
        all.add(new Offer(Pill.HEAVEN_WARD.stack(Quality.COMMON, 1), 12));
        for (var talisman : ModItems.TALISMANS.values()) all.add(new Offer(new ItemStack(talisman.get(), 2), 4));
        for (Technique t : new Technique[] {Technique.SWORD_WAVE, Technique.IRON_BODY, Technique.GALE_KICK, Technique.STONE_SPIKES, Technique.FINGER_RAY, Technique.TURTLE_BREATH}) all.add(new Offer(ModItems.scroll(t), 14));
        for (Manual x : new Manual[] {Manual.FLOWING_RIVER, Manual.STONE_BODY}) all.add(new Offer(ModItems.manual(x), 18));
        all.add(new Offer(new ItemStack(ModItems.BEAST_CORE.get()), 5));
        all.add(new Offer(new ItemStack(ModBlocks.ALCHEMY_CAULDRON.get()), 10));
        all.add(new Offer(new ItemStack(ModBlocks.ARRAY_TABLE.get()), 10));
        all.add(new Offer(new ItemStack(ModItems.SEALING_SCRIPT.get()), 9));
        all.add(new Offer(new ItemStack(ModItems.SPATIAL_TALISMAN.get()), 60));
        all.add(new Offer(new ItemStack(ModItems.RINGS.get(dev.endlessheavens.item.RingItem.Rank.BRONZE).get()), 45));
        all.add(new Offer(new ItemStack(ModItems.VOID_SHARD.get()), 16));
        if (sphere != dev.endlessheavens.world.Settlement.EARTH) { // better goods, and nobody sells the simple ones
            all.clear();
            for (Pill pill : Pill.values()) if (pill != Pill.NINE_TURNS) all.add(new Offer(pill.stack(Quality.FINE, 2), 14));
            all.add(new Offer(Pill.SPIRIT_ASCENT.stack(Quality.HEAVENLY, 1), 30));
            for (Technique t : new Technique[] {Technique.STAR_FALL, Technique.SWORD_ARRAY, Technique.SWORD_RAIN, Technique.PHOENIX_FLIGHT, Technique.THUNDER_DRUM, Technique.VOID_SWALLOW, Technique.WHITE_TIGER}) all.add(new Offer(ModItems.scroll(t), 60));
            for (Manual x : new Manual[] {Manual.NINE_PHOENIX, Manual.HEAVEN_SWALLOWING}) all.add(new Offer(ModItems.manual(x), 90));
            all.add(new Offer(new ItemStack(ModItems.BEAST_CORE.get(), 4), 14));
            all.add(new Offer(new ItemStack(ModBlocks.FORMATION_CORE.get()), 24));
            for (var kind : new dev.endlessheavens.array.ArrayKind[] {dev.endlessheavens.array.ArrayKind.HEALING, dev.endlessheavens.array.ArrayKind.BARRIER, dev.endlessheavens.array.ArrayKind.TELEPORT}) all.add(new Offer(kind.stack(), 70));
            all.add(new Offer(new ItemStack(ModItems.VOID_SHARD.get(), 2), 26));
            all.add(new Offer(new ItemStack(ModItems.SPATIAL_STONE.get()), 60));
            all.add(new Offer(new ItemStack(ModItems.RINGS.get(dev.endlessheavens.item.RingItem.Rank.SILVER).get()), 110));
            if (sphere >= dev.endlessheavens.world.Settlement.STARS) {
                all.add(new Offer(new ItemStack(ModItems.STAR_IRON.get(), 2), 45));
                all.add(new Offer(new ItemStack(ModItems.VOID_PEARL.get()), 70));
            }
        }
        return all;
    }

    private static List<Offer> goods(ServerPlayer p, Merchant m) {
        List<Offer> all = stock(dev.endlessheavens.world.Settlement.sphere(p.level()));
        RandomSource random = RandomSource.create(m.getUUID().getLeastSignificantBits() ^ SectLogic.day(p) * 7919);
        int most = GOODS + (dev.endlessheavens.city.Caravans.isStocked(p.server, CityLogic.here(p)) ? 4 : 0);
        while (all.size() > most) all.remove(random.nextInt(all.size()));
        return all;
    }

    private static void shop(ServerPlayer p, Merchant m, Component name) {
        Shop.open(p, new Shop.Counter(m, name, text(m.isGrumpy() ? "shop.night" : dev.endlessheavens.city.Caravans.prices(p.server, CityLogic.here(p)) > 0 ? "shop.scarce" : dev.endlessheavens.city.Caravans.isStocked(p.server, CityLogic.here(p)) ? "shop.plenty" : CityLogic.tier(p) > 1 ? "shop.friend" : "shop"), Shop.Currency.STONES, q -> goods(q, m).stream().map(o -> Shop.ware(o.item, CityLogic.price(q, m.isGrumpy() ? (o.price * 5 + 3) / 4 : o.price), Shop.MOST)).toList(), Trading::wanted, null));
    }

    /** Everything in the player's bag that the merchant wants. */
    private static List<Shop.Ware> wanted(ServerPlayer p) {
        List<Shop.Ware> all = new ArrayList<>();
        for (ItemStack s : p.getInventory().items) {
            Offer o = s.isEmpty() ? null : worth(s);
            if (o == null || all.size() >= 48 || all.stream().anyMatch(w -> ItemStack.isSameItemSameComponents(w.item(), s))) continue;
            int have = Shop.count(p, s) / o.item.getCount();
            all.add(new Shop.Ware(o.item, o.price, have, have > 0 ? Component.empty() : text("shop.too_few", o.item.getCount()), (q, n) -> {}));
        }
        return all;
    }

    // --- Treasure halls ---

    /** Something precious. The sects want contribution for it, which is harder to earn than stones. */
    public static Offer treasure(RandomSource r, int tier, @Nullable Sect sect) {
        List<Offer> all = new ArrayList<>();
        ItemStack weapon = r.nextInt(3) == 0 ? dev.endlessheavens.craft.RobeItem.found(r, 1, 0) : WeaponItem.Kind.COMMON.get(r.nextInt(WeaponItem.Kind.COMMON.size())).stack();
        weapon.set(ModItems.SOUL.get(), new WeaponSoul(Math.min(2, tier), 20 + 20 * tier, 1));
        all.add(new Offer(weapon, 30 + 40 * tier));
        all.add(new Offer(weapon, 30 + 40 * tier));
        if (tier == 0) {
            all.addAll(List.of(new Offer(Pill.BODY_TEMPERING.stack(Quality.FINE, 3), 16), new Offer(new ItemStack(ModItems.BEAST_CORE.get(), 4), 16), new Offer(ModItems.scroll(Technique.SWORD_WAVE), 18), new Offer(Pill.HEAVEN_WARD.stack(Quality.FINE, 1), 20)));
        } else if (tier == 1) {
            all.addAll(List.of(new Offer(ModItems.manual(Manual.BLAZING_SUN), 40), new Offer(ModItems.scroll(Technique.PETAL_BLADES), 36), new Offer(ModItems.scroll(Technique.LIONS_ROAR), 36), new Offer(ModItems.scroll(Technique.WHIRLWIND), 36), new Offer(ModItems.scroll(Technique.SPIRIT_CHAINS), 36), new Offer(Pill.MARROW_CLEANSING.stack(Quality.FINE, 1), 60), new Offer(Pill.HEAVEN_WARD.stack(Quality.HEAVENLY, 1), 40), new Offer(new ItemStack(ModBlocks.FORMATION_CORE.get()), 30)));
        } else {
            ItemStack great = dev.endlessheavens.craft.RobeItem.treasure(r, sect);
            great.set(ModItems.SOUL.get(), new WeaponSoul(2, 60, 1));
            all.addAll(List.of(new Offer(great, 260), new Offer(great, 260), new Offer(Pill.BONE_FORGING.stack(Quality.HEAVENLY, 1), 140), new Offer(Pill.MARROW_CLEANSING.stack(Quality.HEAVENLY, 1), 130), new Offer(new ItemStack(ModItems.SOUL_LOTUS.get()), 170), new Offer(ModItems.scroll(Technique.SWORD_RAIN), 110), new Offer(ModItems.scroll(Technique.HEAVEN_PALM), 130), new Offer(ModItems.scroll(Technique.AZURE_DRAGON), 170)));
        }
        Offer o = all.get(r.nextInt(all.size()));
        return sect == null ? o : new Offer(o.item, o.price * 2);
    }

    public static void openTreasure(ServerPlayer p, PedestalEntity e) {
        Sect sect = e.sect();
        Component name = sect == null ? text("treasure.city") : text("treasure.sect", sect.displayName());
        Shop.open(p, new Shop.Counter(null, name, text("treasure"), sect == null ? Shop.Currency.STONES : Shop.Currency.CONTRIBUTION, q -> {
            if (e.isRemoved() || e.item().isEmpty() || q.distanceToSqr(e.getBlockPos().getCenter()) > 100) return List.of();
            ItemStack item = e.item().copy();
            if (sect != null && SectLogic.get(q).sect != sect) return List.of(Shop.closed(item, e.price(), text("treasure.members", sect.displayName())));
            return List.of(new Shop.Ware(item, e.price(), 1, Component.empty(), (r, n) -> {
                e.sold();
                SectLogic.give(r, item.copy());
            }));
        }, null, null));
    }

    /** What the merchant pays, for how many of it. Null if it is of no interest. */
    private static Offer worth(ItemStack s) {
        if (s.is(ModItems.HERBS)) return switch (dev.endlessheavens.block.HerbBlock.age(s)) { case 0 -> new Offer(s.copyWithCount(6), 1); case 1 -> new Offer(s.copyWithCount(1), 1); case 2 -> new Offer(s.copyWithCount(1), 5); default -> new Offer(s.copyWithCount(1), 24); };
        if (s.is(ModItems.BEAST_CORE.get())) return new Offer(s.copyWithCount(1), dev.endlessheavens.item.BeastCore.price(s));
        if (s.is(ModItems.STAR_IRON.get())) return new Offer(s.copyWithCount(1), 9);
        if (s.is(ModItems.VOID_PEARL.get())) return new Offer(s.copyWithCount(1), 24);
        if (s.is(Items.EMERALD)) return new Offer(s.copyWithCount(2), 1);
        if (s.is(Items.DIAMOND)) return new Offer(s.copyWithCount(1), 4);
        if (s.is(Items.GOLD_INGOT)) return new Offer(s.copyWithCount(3), 1);
        if (s.getItem() instanceof ManualItem) return new Offer(s.copyWithCount(1), 7);
        if (s.getItem() instanceof ScrollItem) return new Offer(s.copyWithCount(1), 5);
        if (s.getItem() instanceof PillItem) return new Offer(s.copyWithCount(1), 1 + s.getOrDefault(ModItems.QUALITY.get(), Quality.COMMON).ordinal());
        return null;
    }

    /** For tests: whatever could be bought and sold again at a profit, by the best of friends or by a lucky bidder. */
    public static String tooGood(RandomSource r) {
        List<Offer> all = new ArrayList<>(), lots = new ArrayList<>();
        for (int sphere = 0; sphere < 4; sphere++) all.addAll(stock(sphere));
        for (int i = 0; i < 400; i++) for (int k = 0; k < 3; k++) {
            all.add(treasure(r, k, null));
            lots.add(lot(r, k));
        }
        int goods = all.size();
        all.addAll(lots);
        java.util.Set<String> bad = new java.util.TreeSet<>();
        for (int i = 0; i < all.size(); i++) {
            Offer o = all.get(i), back = worth(o.item);
            if (back == null) continue;
            double get = (double) back.price * o.item.getCount() / back.item.getCount(), pay = Math.ceil(o.price * (i < goods ? 1 - CityLogic.MOST_OFF / 100.0 : 0.5));
            if (get > pay) bad.add(o.item + " costs " + o.price + " and brings " + get);
        }
        return String.join("\n", bad);
    }

    // --- Auction ---

    /** The value is what rivals think it is worth, more or less. */
    private static Offer lot(RandomSource r, int grade) {
        if (grade > 0 && r.nextInt(7) == 0) return new Offer(new ItemStack(ModItems.SOUL_LOTUS.get()), grade == 1 ? 140 : 220);
        ItemStack weapon = r.nextInt(3) == 0 ? dev.endlessheavens.craft.RobeItem.found(r, 1, 0) : WeaponItem.Kind.COMMON.get(r.nextInt(WeaponItem.Kind.COMMON.size())).stack();
        weapon.set(ModItems.SOUL.get(), new WeaponSoul(1, 60, 1));
        List<Offer> all = List.of(new Offer(weapon, 40), new Offer(ModItems.manual(Manual.HEAVEN_SWALLOWING), 60), new Offer(ModItems.manual(Manual.BLAZING_SUN), 26),
                new Offer(ModItems.manual(Manual.CRIMSON_BATTLE), 26), new Offer(ModItems.scroll(Technique.PETAL_BLADES), 24), new Offer(ModItems.scroll(Technique.LIONS_ROAR), 24), new Offer(ModItems.scroll(Technique.TIGER_CLAWS), 24), new Offer(ModItems.scroll(Technique.FROZEN_MOON), 26), new Offer(ModItems.scroll(Technique.THOUSAND_FISTS), 24), new Offer(ModItems.scroll(Technique.CRANE_DIVE), 26),
                new Offer(ModItems.scroll(Technique.DRAGON_UPPERCUT), 20), new Offer(Pill.MARROW_CLEANSING.stack(Quality.FINE, 1), 45), new Offer(Pill.SPIRIT_ASCENT.stack(Quality.HEAVENLY, 2), 30),
                new Offer(Pill.HEAVEN_WARD.stack(Quality.HEAVENLY, 1), 34), new Offer(new ItemStack(ModBlocks.FORMATION_CORE.get()), 20), new Offer(new ItemStack(Items.NETHERITE_SCRAP, 2), 28));
        if (grade > 0 && r.nextInt(3) > 0) { // the treasures of the great houses
            ItemStack fine = grade == 1 && r.nextInt(3) > 0 ? weapon.copy() : dev.endlessheavens.craft.RobeItem.treasure(r, null);
            fine.set(ModItems.SOUL.get(), new WeaponSoul(grade + 1, 60, 1));
            all = grade == 1
                    ? List.of(new Offer(fine, 95), new Offer(ModItems.scroll(Technique.SWORD_RAIN), 70), new Offer(ModItems.scroll(Technique.SPRING_RAIN), 65), new Offer(ModItems.scroll(Technique.PHOENIX_FLIGHT), 80), new Offer(ModItems.scroll(Technique.HEAVEN_PALM), 90), new Offer(ModItems.scroll(Technique.BLACK_TORTOISE), 80), new Offer(ModItems.manual(Manual.HEAVEN_SWALLOWING), 60),
                            new Offer(Pill.MARROW_CLEANSING.stack(Quality.HEAVENLY, 1), 80), new Offer(Pill.SPIRIT_ASCENT.stack(Quality.HEAVENLY, 4), 58), new Offer(new ItemStack(ModItems.BEAST_CORE.get(), 12), 56))
                    : List.of(new Offer(fine, 180), new Offer(ModItems.scroll(Technique.STAR_FALL), 130), new Offer(ModItems.scroll(Technique.SWORD_ARRAY), 120), new Offer(ModItems.scroll(Technique.AZURE_DRAGON), 140), new Offer(ModItems.scroll(Technique.MOUNTAIN_SEAL), 160), new Offer(ModItems.scroll(Technique.STILL_WORLD), 190), new Offer(ModItems.scroll(Technique.WORLD_TURNING), 300), new Offer(ModItems.manual(Manual.NINE_PHOENIX), 170),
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
            return bidding(q, lot, start, limit, new Room(q.getRandom().nextInt(BIDDERS), grade, false));
        }).leave();
    }

    private static boolean isTreasure(Offer lot) { return lot.item.is(ModItems.SOUL_LOTUS.get()); }

    private static int lotsPerDay(int grade) { return LOTS_PER_DAY + 2 * grade; }

    // --- Those who bid against the player ---

    /** How somebody takes a defeat. */
    public static final int PROUD = 0, QUIET = 1, RICH = 2, BIDDERS = 9;
    public static int temper(int who) { return who % 3; }
    public static Component bidder(int who) { return text("bidder." + who); }

    /** Whoever sits in the box opposite, and whether they have been laughed at already. */
    private record Room(int who, int grade, boolean mocked) {}

    private static Page bidding(ServerPlayer p, Offer lot, int bid, int limit, Room room) {
        Page page = new Page(Component.empty().append(text(isTreasure(lot) ? "bidding_treasure" : "bidding", count(lot.item), bid, bidder(room.who), stones(p))).append("\n").append(text("bidder.look." + temper(room.who) + (room.mocked ? ".mocked" : ""))));
        for (int raise : new int[] {1, Math.max(3, lot.price / 6), Math.max(6, lot.price / 3)}) {
            int mine = bid + raise;
            page.option(text("option.bid", mine), stones(p) >= mine, lot.item, q -> {
                // Big raises can scare the others away early.
                boolean scared = q.getRandom().nextInt(100) < 60 * raise / lot.price;
                if (mine < limit && !scared) return bidding(q, lot, mine + 1 + q.getRandom().nextInt(Math.max(1, lot.price / 10)), limit, room);
                if (stones(q) < mine) return auction(q, room.grade);
                dev.endlessheavens.item.Purse.take(q, mine);
                SectLogic.give(q, lot.item.copy());
                dev.endlessheavens.city.News.add(q.server, "auction", q.getDisplayName(), count(lot.item), mine);
                Page won = new Page(Component.empty().append(text("auction_won", count(lot.item), mine)).append(resent(q, lot, mine, room) ? Component.literal("\n\n").append(text("bidder.angry." + temper(room.who), bidder(room.who))) : Component.empty()));
                return won.option("option.back", x -> auction(x, room.grade));
            });
        }
        if (!room.mocked) page.option("option.mock", q -> mock(q, lot, bid, limit, room));
        return page.option("option.give_way", q -> {
            CityLogic.addRepute(q, CityLogic.here(q), 1);
            return new Page(text("gave_way", bidder(room.who), count(lot.item))).option("option.back", x -> auction(x, room.grade));
        }).option("option.withdraw", x -> auction(x, room.grade));
    }

    /** Pride costs money, theirs or the player's. */
    private static Page mock(ServerPlayer p, Offer lot, int bid, int limit, Room room) {
        Room now = new Room(room.who, room.grade, true);
        if (temper(room.who) == QUIET && p.getRandom().nextInt(5) < 3) { // leaves without a word
            return bidding(p, lot, bid, bid + 1, now);
        }
        return bidding(p, lot, bid + 1 + p.getRandom().nextInt(Math.max(1, lot.price / 8)), (int) (limit * (temper(room.who) == PROUD ? 1.4 : 1.15)) + 1, now);
    }

    /** Whether the loser will come after the player. */
    private static boolean resent(ServerPlayer p, Offer lot, int paid, Room room) {
        int chance = (room.mocked ? 75 : 15) + (temper(room.who) == PROUD ? 20 : 0) + (paid >= lot.price ? 10 : 0);
        return p.getRandom().nextInt(100) < chance && grudge(p, room.who, paid, lot.item);
    }

    /** One enemy of this kind at a time is enough. */
    public static boolean grudge(ServerPlayer p, int who, int paid, ItemStack lot) {
        if (!dev.endlessheavens.Config.STORY.get() || StoryLogic.awaits(p, "rival")) return false;
        var c = dev.endlessheavens.cultivation.CultivationLogic.get(p);
        c.city.grudge = new CityLife.Grudge(who, temper(who), paid, (net.minecraft.nbt.CompoundTag) lot.saveOptional(p.registryAccess()));
        c.markChanged();
        StoryLogic.plan(p, switch (temper(who)) { case PROUD -> "rival"; case QUIET -> "rival_knives"; default -> "rival_offer"; }, 0.05 + 0.25 * p.getRandom().nextDouble());
        return true;
    }
}
