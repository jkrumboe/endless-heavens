package dev.endlessheavens.city;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.craft.Cost;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.story.StoryLogic;
import dev.endlessheavens.story.Task;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.SpiritWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

/** Work for the people of a settlement: who has some, how it is done, and what it is worth. */
public final class Jobs {
    public static final int MOST = 3;
    private static final int PARCEL_TIME = 6000, THIEF_TIME = 2400;
    /** One citizen in this many has a wish of their own each day. */
    private static final int WISHES = 8;
    private static final Job.Type[] PERSONAL = {Job.Type.PARCEL, Job.Type.HERBS, Job.Type.MEDICINE, Job.Type.GOODS, Job.Type.CHILD, Job.Type.THIEF, Job.Type.LETTER};

    private Jobs() {}

    private static CityLife life(ServerPlayer p) { return CultivationLogic.get(p).city; }
    private static void changed(ServerPlayer p) { CultivationLogic.get(p).markChanged(); }
    private static void say(ServerPlayer p, ChatFormatting color, String key, Object... args) { p.sendSystemMessage(Component.translatable("message.endlessheavens." + key, args).withStyle(color)); }

    // --- What there is to do ---

    private static final Item[] GOODS = {Items.BREAD, Items.IRON_INGOT, Items.LEATHER, Items.STRING, Items.PAPER, Items.COAL, Items.WHEAT, Items.CLAY_BALL};
    private static final int[] GOODS_AMOUNT = {6, 5, 5, 8, 8, 12, 14, 12};

    /** The same random numbers give the same job. */
    public static Job make(ServerPlayer p, Spot town, Job.Type type, RandomSource r) {
        String item = "";
        int amount = 1, realm = Realm.of(p).ordinal();
        switch (type) {
            case HERBS -> {
                item = ModBlocks.HERBS.get(r.nextInt(ModBlocks.HERBS.size())).getId().toString();
                amount = 4 + r.nextInt(4);
            }
            case MEDICINE -> {
                item = ModItems.PILLS.get(r.nextInt(3) == 0 ? Pill.CLEAR_MIND : Pill.HEALING).getId().toString();
                amount = 1 + r.nextInt(2);
            }
            case GOODS -> {
                int i = r.nextInt(GOODS.length);
                item = BuiltInRegistries.ITEM.getKey(GOODS[i]).toString();
                amount = GOODS_AMOUNT[i];
            }
            case WATCH -> amount = 4;
            case BEASTS -> amount = 2 + r.nextInt(3);
            case BANDITS -> amount = 2 + r.nextInt(2);
            default -> { }
        }
        int tier = Math.max(0, life(p).town(town).tier());
        return new Job(type, town, item, amount, Math.round(type.stones * (0.9F + 0.3F * r.nextFloat()) * (1 + 0.5F * realm) * (1 + 0.1F * tier)), type.repute);
    }

    /** What hangs on the board of a settlement today. */
    public static List<Job> offers(ServerPlayer p, Spot town) {
        RandomSource r = RandomSource.create(CityLife.key(town).hashCode() * 31L ^ CityLogic.day(p) * 7919L ^ p.getUUID().getLeastSignificantBits());
        List<Job.Type> open = new ArrayList<>(List.of(Job.Type.values()));
        open.remove(Job.Type.ESCORT);
        if (town.radius() < 50) open.removeAll(List.of(Job.Type.PARCEL, Job.Type.WATCH, Job.Type.THIEF)); // everybody knows everybody
        List<Job> all = new ArrayList<>();
        for (int i = 0, n = town.radius() < 50 ? 3 : town.radius() < 100 ? 4 : 5; i < n; i++) all.add(make(p, town, open.remove(r.nextInt(open.size())), r));
        return all;
    }

    private static CityLife.Town today(ServerPlayer p, Spot town) {
        CityLife.Town t = life(p).town(town);
        if (t.day != CityLogic.day(p)) {
            t.day = CityLogic.day(p);
            t.taken = 0;
        }
        return t;
    }

    private static Component line(Job j) { return Component.empty().append(j.describe()).append(Component.translatable("job.endlessheavens.pays", j.reward).withStyle(ChatFormatting.GOLD)); }

    /** Everything that has to be done here. */
    public static Page board(ServerPlayer p, Spot town) {
        if (town == Spot.NOWHERE) return Page.of("board.nowhere").leave();
        CityLife.Town t = today(p, town);
        if (t.tier() < 0) return Page.of("board.unwelcome", town.displayName()).leave();
        List<Job> offers = offers(p, town);
        Page page = Page.of((t.taken & ESCORT - 1) == (1 << offers.size()) - 1 ? "board.empty" : "board", town.displayName(), CityLogic.tierName(t.tier()));
        handIn(p, town, page);
        for (int i = 0; i < offers.size(); i++) {
            if ((t.taken & 1 << i) != 0) continue;
            int n = i;
            Job j = offers.get(i);
            page.option(line(j), true, new ItemStack(j.icon()), q -> {
                Page details = new Page(Component.translatable(j.type.key() + ".text." + n % 2));
                return details.option(Component.translatable("dialogue.endlessheavens.option.take_job"), true, x -> {
                    if (life(x).jobs.size() >= MOST) return Page.of("job.too_many", MOST).leave();
                    today(x, town).taken |= 1 << n;
                    return accept(x, j);
                }).option("option.back", x -> board(x, town));
            });
        }
        var road = (t.taken & ESCORT) != 0 ? null : Caravans.road(p, town);
        if (road != null) {
            Job j = make(p, town, Job.Type.ESCORT, RandomSource.create(CityLogic.day(p)));
            j.to = Caravans.other(p, road, town);
            page.option(line(j), true, new ItemStack(j.icon()), q -> new Page(Component.translatable("job.endlessheavens.escort.text", j.to.displayName())).option(Component.translatable("dialogue.endlessheavens.option.take_job"), true, x -> {
                if (life(x).jobs.stream().anyMatch(o -> o.type == Job.Type.ESCORT)) return Page.of("caravan.one_is_enough").leave();
                if (!canTake(x)) return Page.of("job.too_many", MOST).leave();
                today(x, town).taken |= ESCORT;
                j.trip = Caravans.hire(x, road, town).id;
                j.place = BlockPos.containing(Caravans.trip(x.server, j.trip).place());
                return accept(x, j);
            }).option("option.back", x -> board(x, town)));
        }
        if (dev.endlessheavens.heart.Exams.isHeld(town)) page.option("option.board_exams", q -> dev.endlessheavens.heart.Exams.page(q, x -> board(x, town)));
        if (dev.endlessheavens.Config.NEWS.get()) page.option("option.board_news", q -> News.page(q).option("option.back", x -> board(x, town)).leave());
        return page.leave();
    }

    // --- Caravans ---

    private static final int ESCORT = 1 << 12;
    static boolean canTake(ServerPlayer p) { return life(p).jobs.size() < MOST && life(p).jobs.stream().noneMatch(j -> j.type == Job.Type.ESCORT); }

    /** Met on the road, and hired there. */
    static void join(ServerPlayer p, Caravans.Trip t) {
        Job j = make(p, t.start, Job.Type.ESCORT, p.getRandom());
        j.to = t.end;
        j.trip = t.id;
        j.place = p.blockPosition();
        accept(p, j);
    }

    private static void escort(ServerPlayer p, Job j) {
        Caravans.Trip t = Caravans.trip(p.server, j.trip);
        if (t == null || t.escort == null) { // gone while the player was away
            fail(p, j, "late");
            return;
        }
        BlockPos now = BlockPos.containing(t.place());
        if (!now.closerThan(j.place, 5)) {
            j.place = now;
            changed(p);
        }
    }

    /** The caravan has come to its end, one way or the other. */
    static void escorted(ServerPlayer p, Caravans.Trip t, boolean good) {
        for (Job j : List.copyOf(life(p).jobs)) {
            if (j.type != Job.Type.ESCORT || j.trip != t.id) continue;
            if (!good) {
                fail(p, j, "caravan");
                continue;
            }
            CityLogic.addRepute(p, t.end, 8);
            CultivationLogic.get(p).discover("escort");
            News.add(p.server, "caravan_guarded", p.getDisplayName(), t.start.displayName(), t.end.displayName());
            done(p, j);
        }
    }

    /** What was asked for in this town and is now in the player's bag. */
    public static void handIn(ServerPlayer p, Spot town, Page page) {
        for (Job j : life(p).jobs) {
            if (!j.type.isGathering() || !CityLife.key(j.town).equals(CityLife.key(town))) continue;
            update(p, j);
            if (j.isDone()) page.option(Component.translatable("dialogue.endlessheavens.option.hand_in", j.amount, j.item().getDescription()), true, new ItemStack(j.item()), q -> {
                update(q, j);
                if (!life(q).jobs.contains(j) || !j.isDone()) return null;
                if (!q.isCreative()) Cost.take(q, j.item(), j.amount);
                return finish(q, j).leave();
            });
        }
    }

    private static void update(ServerPlayer p, Job j) {
        int have = Math.min(j.amount, p.getInventory().countItem(j.item()));
        if (have != j.progress) {
            j.progress = have;
            changed(p);
        }
    }

    // --- People with a wish ---

    /** Whether this citizen has something on their mind today. The same for every player. */
    public static boolean wishes(Citizen c) {
        return c.getKind() == Citizen.Kind.CITIZEN && c.level() instanceof ServerLevel l && Math.floorMod(c.getUUID().getMostSignificantBits() ^ CityLogic.day(l) * 0x9E3779B97F4A7C15L >>> 7, (long) WISHES) == 0;
    }

    private static boolean hasMet(ServerPlayer p, Citizen c) {
        CityLife life = life(p);
        if (life.metDay != CityLogic.day(p)) {
            life.metDay = CityLogic.day(p);
            life.met.clear();
        }
        return life.met.contains(c.getStringUUID());
    }
    static boolean wishesFrom(ServerPlayer p, Citizen c) { return wishes(c) && !hasMet(p, c) && life(p).jobs.size() < MOST; }

    static Job wish(ServerPlayer p, Citizen c, Spot town) {
        RandomSource r = RandomSource.create(c.getUUID().getLeastSignificantBits() ^ CityLogic.day(p) * 104729L);
        Job.Type type = PERSONAL[r.nextInt(PERSONAL.length)];
        return make(p, town, town.radius() < 50 && (type == Job.Type.PARCEL || type == Job.Type.THIEF) ? Job.Type.HERBS : type, r);
    }

    /** Somebody in the street asks for help. */
    static Page ask(ServerPlayer p, Citizen c, Spot town) {
        Job j = wish(p, c, town);
        Page page = new Page(Component.empty().append(Component.translatable(j.type.key() + ".text." + (c.getId() & 1))).append("\n\n").append(line(j)));
        return page.option(Component.translatable("dialogue.endlessheavens.option.help"), true, new ItemStack(j.icon()), q -> {
            life(q).met.add(c.getStringUUID());
            return life(q).jobs.size() >= MOST ? Page.of("job.too_many", MOST).leave() : accept(q, j);
        }).option("option.no_time", q -> {
            life(q).met.add(c.getStringUUID());
            changed(q);
            return null;
        });
    }

    // --- Beginning ---

    public static Page accept(ServerPlayer p, Job j) {
        ServerLevel level = p.serverLevel();
        RandomSource r = p.getRandom();
        j.from = p.blockPosition();
        switch (j.type) {
            case PARCEL -> {
                List<Citizen> all = level.getEntitiesOfClass(Citizen.class, new AABB(p.blockPosition()).inflate(90, 24, 90), c -> c.getKind() == Citizen.Kind.CITIZEN && c.distanceToSqr(p) > 24 * 24);
                if (all.isEmpty()) j.place = walk(p, 34);
                else {
                    Citizen c = all.get(r.nextInt(all.size()));
                    j.person = c.getUUID();
                    j.place = c.blockPosition();
                }
                j.deadline = StoryLogic.now(p) + PARCEL_TIME;
                SectLogic.give(p, new ItemStack(ModItems.PARCEL.get()));
            }
            case LETTER -> {
                Settlement.Found f = Settlement.next(p, List.of("village", "town", "city", "capital"));
                if (f == null) return Page.of("job.no_roads").leave();
                j.to = Spot.of(f.settlement(), level.dimension().location().toString(), p.getBlockY());
            }
            case CHILD -> j.place = walk(p, 30 + r.nextInt(12));
            case THIEF -> {
                j.deadline = StoryLogic.now(p) + THIEF_TIME;
                j.place = walk(p, 9);
            }
            case WATCH -> {
                double turn = r.nextDouble() * Math.PI * 2;
                for (int i = 0; i < j.amount; i++) j.posts.add(walk(p, 22 + r.nextInt(14), turn + i * Math.PI * 2 / j.amount));
                j.trouble = 1 + r.nextInt(j.amount - 1);
            }
            case BEASTS, BANDITS -> { // outside the walls; above there is nothing outside the walls
                double angle = r.nextDouble() * Math.PI * 2, far = SpiritWorld.is(level) ? j.town.radius() * 0.6 : dev.endlessheavens.world.Settlement.sphere(level) >= dev.endlessheavens.world.Settlement.STARS ? j.town.radius() + 30 : dev.endlessheavens.star.StarSea.is(level) ? j.town.radius() + 30 : j.town.radius() * 1.2 + 45;
                j.place = j.town.centre().offset((int) (Math.cos(angle) * far), 0, (int) (Math.sin(angle) * far));
            }
            default -> update(p, j);
        }
        life(p).jobs.add(j);
        changed(p);
        p.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
        return new Page(Component.translatable(j.type.key() + ".go")).leave();
    }

    private static BlockPos walk(ServerPlayer p, int distance) { return walk(p, distance, p.getRandom().nextDouble() * Math.PI * 2); }
    /** Somewhere on foot from here, under the open sky if possible. */
    private static BlockPos walk(ServerPlayer p, int distance, double angle) {
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < 8; i++, angle += 0.5) {
            BlockPos at = p.blockPosition().offset((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance));
            if (!level.isLoaded(at)) continue;
            BlockPos free = SectLogic.openSpot(level, at, 2, p.getRandom());
            if (!free.equals(at) && level.canSeeSky(free)) return free;
        }
        return SectLogic.openSpot(level, p.blockPosition(), Math.min(distance, 10), p.getRandom());
    }

    // --- Every second ---

    static void tick(ServerPlayer p) {
        long now = StoryLogic.now(p);
        for (Job j : List.copyOf(life(p).jobs)) {
            if (j.deadline > 0 && now >= j.deadline) {
                fail(p, j, "late");
                continue;
            }
            switch (j.type) {
                case HERBS, MEDICINE, GOODS -> update(p, j);
                case PARCEL -> {
                    if (j.person != null && p.serverLevel().getEntity(j.person) instanceof Citizen c && !c.blockPosition().closerThan(j.place, 3)) {
                        j.place = c.blockPosition();
                        changed(p);
                    }
                    if (j.person != null && p.serverLevel().getEntity(j.person) instanceof Citizen c && c.distanceToSqr(p) < 24 * 24) sign(c, Qi.JADE);
                }
                case CHILD -> child(p, j);
                case THIEF -> thief(p, j);
                case WATCH -> watch(p, j);
                case BEASTS, BANDITS -> den(p, j);
                case LETTER -> { }
                case ESCORT -> escort(p, j);
            }
        }
    }

    private static void sign(Citizen c, int color) { Qi.send((ServerLevel) c.level(), Qi.of(Qi.Look.RUNE, color, 0.9F, 24), c.getX(), c.getY() + c.getBbHeight() + 0.65, c.getZ(), 1, 0, 0, 0, 0); }

    @Nullable
    private static Citizen actor(ServerPlayer p, Job j) { return j.actor != null && p.serverLevel().getEntity(j.actor) instanceof Citizen c && c.isAlive() ? c : null; }

    private static boolean isIn(ServerPlayer p, Job j) { return j.town.world().equals(p.level().dimension().location().toString()); }

    private static void child(ServerPlayer p, Job j) {
        Citizen c = actor(p, j);
        if (!isIn(p, j) || c == null && !p.blockPosition().closerThan(j.found ? p.blockPosition() : j.place, 48)) return;
        if (c == null) {
            c = Citizen.actor(p.serverLevel(), "orphan", Component.translatable("job.endlessheavens.child.name"), j.found ? SectLogic.openSpot(p.serverLevel(), p.blockPosition(), 3, p.getRandom()) : j.place, j.found ? Citizen.Errand.FOLLOW : Citizen.Errand.HIDE, p);
            j.actor = c.getUUID();
        }
        if (!j.found) {
            if (p.tickCount % 80 < 20) p.serverLevel().playSound(null, c.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.4F, 1.7F); // humming
            return;
        }
        if (p.blockPosition().closerThan(j.from, 7) && c.distanceToSqr(p) < 14 * 14) {
            c.leave();
            done(p, j);
        }
    }

    private static void thief(ServerPlayer p, Job j) {
        if (!isIn(p, j)) return;
        Citizen c = actor(p, j);
        if (c == null) {
            c = Citizen.actor(p.serverLevel(), "beggar", Component.translatable("job.endlessheavens.thief.name"), SectLogic.openSpot(p.serverLevel(), p.blockPosition(), 11, p.getRandom()), Citizen.Errand.FLEE, p);
            j.actor = c.getUUID();
        }
        if (!c.blockPosition().closerThan(j.place, 3)) {
            j.place = c.blockPosition();
            changed(p);
        }
    }

    private static void watch(ServerPlayer p, Job j) {
        if (!isIn(p, j) || j.progress >= j.posts.size()) return;
        if (foes(p, j)) return;
        BlockPos post = j.posts.get(j.progress);
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.RING, Qi.GOLD, 1.6F, 24), post.getX() + 0.5, post.getY() + 0.1, post.getZ() + 0.5, 1, 0, 0, 0, 0);
        if (!p.blockPosition().closerThan(post, 3.5)) return;
        if (j.progress == j.trouble && j.foes.isEmpty()) {
            Mob foe = StoryLogic.foe(p.serverLevel(), Task.Kind.BANDITS, Realm.byIndex(Realm.of(p).ordinal() - 1), SectLogic.openSpot(p.serverLevel(), post, 5, p.getRandom()));
            foe.setTarget(p);
            j.foes = List.of(foe.getUUID());
            say(p, ChatFormatting.RED, "watch_trouble");
            return;
        }
        j.foes = List.of();
        if (j.progress == j.trouble) j.trouble = -1;
        j.progress++;
        p.playNotifySound(SoundEvents.LANTERN_PLACE, SoundSource.PLAYERS, 1, 1);
        changed(p);
        if (j.isDone()) done(p, j);
        else p.displayClientMessage(j.describe(), true);
    }

    private static boolean foes(ServerPlayer p, Job j) { return j.foes.stream().anyMatch(id -> p.serverLevel().getEntity(id) instanceof LivingEntity e && e.isAlive()); }

    private static void den(ServerPlayer p, Job j) {
        double dx = p.getX() - j.place.getX(), dz = p.getZ() - j.place.getZ();
        if (!isIn(p, j) || dx * dx + dz * dz > 32 * 32 || foes(p, j)) return;
        List<UUID> all = new ArrayList<>();
        for (int i = 0; i < Math.min(3, j.amount - j.progress); i++) {
            Mob foe = StoryLogic.foe(p.serverLevel(), kind(j), Realm.byIndex(Realm.of(p).ordinal() - (i == 0 ? 0 : 1)), SectLogic.openSpot(p.serverLevel(), p.blockPosition(), 13, p.getRandom()));
            foe.setTarget(p);
            all.add(foe.getUUID());
        }
        j.foes = all;
    }

    private static Task.Kind kind(Job j) { return j.type == Job.Type.BEASTS ? Task.Kind.BEASTS : Task.Kind.BANDITS; }

    static void onKill(ServerPlayer p, LivingEntity victim) {
        for (Job j : List.copyOf(life(p).jobs)) {
            if (j.type != Job.Type.BEASTS && j.type != Job.Type.BANDITS || j.isDone() || !StoryLogic.counts(kind(j), victim)) continue;
            j.progress++;
            p.displayClientMessage(j.describe(), true);
            changed(p);
            if (j.isDone()) done(p, j);
            return;
        }
    }

    // --- Meeting people ---

    /** Talking to somebody the player has something for. Null: nothing special. */
    @Nullable
    static Page meet(ServerPlayer p, Citizen c, Spot here) {
        for (Job j : life(p).jobs) {
            boolean them = switch (j.type) {
                case PARCEL -> c.getUUID().equals(j.person) || (j.person == null || p.serverLevel().getEntity(j.person) == null) && c.blockPosition().closerThan(j.place, 14);
                case LETTER -> here != Spot.NOWHERE && c.getKind() != Citizen.Kind.CHILD && CityLife.key(here).equals(CityLife.key(j.to));
                default -> false;
            };
            if (!them) continue;
            if (j.type == Job.Type.PARCEL) {
                if (p.getInventory().countItem(ModItems.PARCEL.get()) == 0) {
                    fail(p, j, "lost");
                    return Page.of("job.no_parcel").leave();
                }
                Cost.take(p, ModItems.PARCEL.get(), 1);
            } else CityLogic.addRepute(p, here, 4);
            return finish(p, j).leave();
        }
        return null;
    }

    /** The child was found, or the thief was caught. */
    @Nullable
    public static Page touch(ServerPlayer p, Citizen c) {
        for (Job j : List.copyOf(life(p).jobs)) {
            if (!c.getUUID().equals(j.actor)) continue;
            if (j.type == Job.Type.THIEF) {
                c.leave();
                return finish(p, j).leave();
            }
            if (j.type == Job.Type.CHILD) {
                if (!j.found) {
                    j.found = true;
                    c.setErrand(Citizen.Errand.FOLLOW);
                    changed(p);
                }
                return new Page(Component.translatable("job.endlessheavens.child.found")).leave();
            }
        }
        return Page.of("actor.other").leave();
    }

    // --- The end ---

    private static void done(ServerPlayer p, Job j) {
        Component text = finishText(p, j);
        p.sendSystemMessage(text.copy().withStyle(ChatFormatting.GOLD));
    }
    private static Page finish(ServerPlayer p, Job j) { return new Page(finishText(p, j)); }

    private static Component finishText(ServerPlayer p, Job j) {
        life(p).jobs.remove(j);
        life(p).town(j.town).jobsDone++;
        Purse.give(p, j.reward);
        CultivationLogic.get(p).saga.addRenown(1);
        dev.endlessheavens.heart.Hearts.deed(p);
        CultivationLogic.get(p).discover("city_job");
        CultivationLogic.addInsight(p, 2 + Realm.of(p).ordinal());
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        MutableComponent text = Component.translatable(j.type.key() + ".done").append("\n\n").append(Component.translatable("job.endlessheavens.paid", j.reward, j.repute));
        if (p.getRandom().nextInt(4) == 0) { // a little something on top
            ItemStack gift = switch (p.getRandom().nextInt(4)) {
                case 0 -> new ItemStack(ModBlocks.HERBS.get(p.getRandom().nextInt(ModBlocks.HERBS.size())).get(), 3);
                case 1 -> new ItemStack(ModItems.MOONCAKE.get(), 2);
                case 2 -> new ItemStack(ModItems.SKY_LANTERN.get(), 2);
                default -> new ItemStack(ModItems.PILLS.get(Pill.QI_GATHERING).get());
            };
            text.append(" ").append(Component.translatable("job.endlessheavens.gift", gift.getCount(), gift.getHoverName()));
            SectLogic.give(p, gift);
        }
        CityLogic.addRepute(p, j.town, j.repute);
        if (j.clan >= 0) dev.endlessheavens.clan.ClanLogic.commissionDone(p, dev.endlessheavens.clan.Clan.byIndex(j.clan));
        changed(p);
        return text;
    }

    static void fail(ServerPlayer p, Job j, String why) {
        clear(p, j);
        if (!why.equals("given_up")) dev.endlessheavens.heart.Hearts.broke(p); // whoever says so in time has not broken a promise
        CityLogic.addRepute(p, j.town, -4);
        say(p, ChatFormatting.RED, "job_" + why, j.describe());
        changed(p);
    }

    private static void clear(ServerPlayer p, Job j) {
        life(p).jobs.remove(j);
        Citizen c = actor(p, j);
        if (c != null) c.leave();
        for (UUID id : j.foes) if (p.serverLevel().getEntity(id) instanceof Mob m) m.discard();
        if (j.type == Job.Type.PARCEL && p.getInventory().countItem(ModItems.PARCEL.get()) > 0) Cost.take(p, ModItems.PARCEL.get(), 1);
    }

    /** Changed one's mind. */
    public static void abandon(ServerPlayer p, int index) {
        List<Job> all = life(p).jobs;
        if (index >= 0 && index < all.size()) fail(p, all.get(index), "given_up");
    }
}
