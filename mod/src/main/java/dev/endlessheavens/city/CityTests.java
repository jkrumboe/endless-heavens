package dev.endlessheavens.city;

import com.mojang.authlib.GameProfile;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.TreasureChestBlock;
import dev.endlessheavens.city.HouseEntity.Upgrade;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.Trading;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.story.StoryLogic;
import dev.endlessheavens.story.Task;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Work, standing, houses, rivals and festivals. Run with: gradlew runGameTestServer */
@GameTestHolder(EndlessHeavens.MODID)
@PrefixGameTestTemplate(false)
public class CityTests {
    private static final String ARENA = "arena";

    private static ServerPlayer player(GameTestHelper h, Realm realm) {
        var server = h.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "city-player"), false);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 pos = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        p.moveTo(pos.x, pos.y, pos.z, 0, 0);
        p.getInventory().clearContent();
        CultivationLogic.get(p).set(realm, 0);
        CityLogic.PRETEND.put(p, town(p, 53));
        return p;
    }
    private static Spot town(ServerPlayer p, int radius) { return new Spot("city.endlessheavens.legend.0.end.0|city.endlessheavens.name.0", p.blockPosition(), radius, p.level().dimension().location().toString()); }
    private static void bye(GameTestHelper h, ServerPlayer p) {
        CityLogic.PRETEND.remove(p);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
    private static CityLife life(ServerPlayer p) { return CultivationLogic.get(p).city; }
    private static void answer(GameTestHelper h, ServerPlayer p, int i) {
        h.assertTrue(Dialogue.options(p).size() > i, "no such answer: " + i);
        h.assertTrue(Dialogue.options(p).get(i).enabled(), "this answer is closed: " + Dialogue.options(p).get(i).text().getString());
        Dialogue.choose(p, i);
    }
    private static void show(ServerPlayer p, Page page) { Dialogue.open(p, null, Component.empty(), page); }

    @GameTest(template = ARENA)
    public static void standingGrowsAndIsKept(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_AWAKENING);
        Spot here = CityLogic.here(p);
        int before = 0;
        for (int tier = 1; tier <= 4; tier++) {
            CityLogic.addRepute(p, here, CityLife.STEPS[tier - 1] - life(p).town(here).repute);
            h.assertTrue(CityLogic.tier(p) == tier, "tier " + tier);
            h.assertTrue(Purse.count(p) > before, "no gift for tier " + tier);
            before = Purse.count(p);
        }
        CityLogic.addRepute(p, here, -100);
        CityLogic.addRepute(p, here, 100);
        h.assertTrue(Purse.count(p) == before, "the same gift twice");
        h.assertTrue(CityLogic.price(p, 100) <= 80 && CityLogic.price(p, 1) == 1, "friends pay less: " + CityLogic.price(p, 100));
        CompoundTag saved = life(p).save();
        h.assertTrue(CityLife.load(saved).save().equals(saved), "lost when saving");
        h.assertTrue(CityLife.load(new CompoundTag()).towns.isEmpty(), "worlds without cities cannot be read");
        // Whoever is hated pays the guard first
        CityLogic.addRepute(p, here, -400);
        h.assertTrue(CityLogic.tier(p) == -1, "still welcome");
        Citizen guard = h.spawn(EndlessHeavens.CITIZEN.get(), new BlockPos(5, 2, 5));
        guard.setKind(Citizen.Kind.GUARD);
        Page page = Page.of("citizen.guard.0");
        CityLogic.options(p, guard, page);
        show(p, page);
        for (int i = 0; i < Dialogue.options(p).size(); i++) if (Dialogue.options(p).get(i).text().getString().contains("fine")) {
            answer(h, p, i);
            break;
        }
        h.assertTrue(life(p).town(here).repute == 0, "the fine changes nothing");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void everyJobCanBeDone(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_AWAKENING);
        Spot here = CityLogic.here(p);
        RandomSource r = RandomSource.create(4);
        for (Job.Type type : Job.Type.values()) {
            if (type == Job.Type.ESCORT) continue; // needs a road, see JianghuTests
            p.getInventory().clearContent();
            Job j = Jobs.make(p, here, type, r);
            if (type == Job.Type.LETTER) { // the test world has no other town
                j.to = new Spot(here.name(), here.centre().offset(900, 0, 0), 53, here.world());
                life(p).jobs.add(j);
            } else Jobs.accept(p, j);
            h.assertTrue(life(p).jobs.contains(j), type + " was not accepted");
            h.assertTrue(!j.describe().getString().contains("endlessheavens."), "no name: " + j.describe().getString());
            CompoundTag saved = j.save();
            h.assertTrue(Job.load(saved).save().equals(saved), type + " is lost when saving");
            int stones = Purse.count(p), repute = life(p).town(here).repute;
            switch (type) {
                case PARCEL, LETTER -> {
                    Citizen c = h.spawn(EndlessHeavens.CITIZEN.get(), new BlockPos(3, 2, 3));
                    if (type == Job.Type.PARCEL) {
                        j.person = c.getUUID();
                        h.assertTrue(p.getInventory().countItem(ModItems.PARCEL.get()) == 1, "no parcel");
                    } else CityLogic.PRETEND.put(p, j.to);
                    h.assertTrue(Jobs.meet(p, c, CityLogic.here(p)) != null, "nobody wants it: " + type);
                    CityLogic.PRETEND.put(p, here);
                    c.discard();
                }
                case HERBS, MEDICINE, GOODS -> {
                    Page none = new Page(Component.empty());
                    Jobs.handIn(p, here, none);
                    show(p, none);
                    h.assertTrue(Dialogue.options(p).isEmpty(), "paid for nothing");
                    p.getInventory().add(new ItemStack(j.item(), j.amount));
                    Page page = new Page(Component.empty());
                    Jobs.handIn(p, here, page);
                    show(p, page);
                    answer(h, p, 0);
                    h.assertTrue(p.getInventory().countItem(j.item()) < j.amount, "nothing was handed over");
                }
                case CHILD, THIEF -> {
                    j.place = p.blockPosition();
                    Jobs.tick(p);
                    h.assertTrue(j.actor != null && h.getLevel().getEntity(j.actor) instanceof Citizen, "nobody there: " + type);
                    Citizen c = (Citizen) h.getLevel().getEntity(j.actor);
                    if (type == Job.Type.THIEF) c.hurt(h.getLevel().damageSources().playerAttack(p), 1);
                    else {
                        h.assertTrue(c.isBaby() && c.errand() == Citizen.Errand.HIDE, "that is no child");
                        Jobs.touch(p, c);
                        h.assertTrue(c.errand() == Citizen.Errand.FOLLOW, "it stays where it is");
                        c.teleportTo(p.getX(), p.getY(), p.getZ());
                        Jobs.tick(p);
                    }
                    c.discard();
                }
                case WATCH -> {
                    h.assertTrue(j.posts.size() == j.amount && j.trouble > 0, "no posts");
                    boolean trouble = false;
                    for (int i = 0; i < 20 && life(p).jobs.contains(j); i++) {
                        BlockPos post = j.posts.get(Math.min(j.progress, j.posts.size() - 1));
                        p.moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5);
                        Jobs.tick(p);
                        if (!j.foes.isEmpty()) trouble = true; // the post may be in land that is not loaded
                        for (UUID id : j.foes) if (h.getLevel().getEntity(id) != null) h.getLevel().getEntity(id).discard();
                    }
                    h.assertTrue(trouble, "a quiet night");
                }
                case BEASTS, BANDITS -> {
                    for (int i = 0; i < j.amount; i++) {
                        Mob foe = StoryLogic.foe(h.getLevel(), type == Job.Type.BEASTS ? Task.Kind.BEASTS : Task.Kind.BANDITS, Realm.QI_AWAKENING, p.blockPosition());
                        Jobs.onKill(p, foe);
                        foe.discard();
                    }
                }
            }
            h.assertTrue(!life(p).jobs.contains(j), type + " has no end");
            h.assertTrue(Purse.count(p) > stones && life(p).town(here).repute > repute, type + " is not paid");
        }
        // Too late, or given up
        Job late = Jobs.make(p, here, Job.Type.PARCEL, r);
        Jobs.accept(p, late);
        late.deadline = 1;
        int repute = life(p).town(here).repute;
        Jobs.tick(p);
        h.assertTrue(life(p).jobs.isEmpty() && life(p).town(here).repute < repute && p.getInventory().countItem(ModItems.PARCEL.get()) == 0, "being late costs nothing");
        Jobs.accept(p, Jobs.make(p, here, Job.Type.GOODS, r));
        Jobs.abandon(p, 5);
        Jobs.abandon(p, 0);
        h.assertTrue(life(p).jobs.isEmpty(), "a job for life");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void theBoardHasNewsEveryDay(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.BODY_TEMPERING);
        for (int radius : new int[] {33, 53, 105}) {
            Spot here = town(p, radius);
            CityLogic.PRETEND.put(p, here);
            List<Job> all = Jobs.offers(p, here);
            h.assertTrue(all.size() == (radius < 50 ? 3 : radius < 100 ? 4 : 5) && all.stream().map(j -> j.type).distinct().count() == all.size(), "odd offers " + all.size());
            for (int i = 0; i < all.size(); i++) h.assertTrue(Jobs.offers(p, here).get(i).save().equals(all.get(i).save()), "the notes change while one reads them");
        }
        Spot here = CityLogic.here(p);
        life(p).jobs.clear();
        show(p, Jobs.board(p, here));
        int open = Dialogue.options(p).size();
        answer(h, p, 0);
        answer(h, p, 1); // back
        h.assertTrue(Dialogue.options(p).size() == open, "looking takes the job");
        for (int i = 0; i < Jobs.MOST; i++) life(p).jobs.add(Jobs.make(p, here, Job.Type.BEASTS, p.getRandom()));
        answer(h, p, 0);
        answer(h, p, 0);
        h.assertTrue(life(p).jobs.size() == Jobs.MOST, "too many promises");
        // Citizens with a wish: some, but not all, and never the same day after day
        int wishes = 0;
        for (int i = 0; i < 240; i++) {
            Citizen c = EndlessHeavens.CITIZEN.get().create(h.getLevel());
            if (Jobs.wishes(c)) wishes++;
        }
        h.assertTrue(wishes > 12 && wishes < 55, "wishes: " + wishes);
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void festivalsComeAround(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_AWAKENING);
        Set<Festival> kinds = EnumSet.noneOf(Festival.class);
        Set<Long> first = new HashSet<>();
        for (int t = 0; t < 40; t++) {
            Spot s = new Spot("x", new BlockPos(t * 700, 0, t * 311), 53, "minecraft:overworld");
            int days = 0;
            for (long d = 0; d < Festival.PERIOD * 4; d++) if (Festival.on(s, d) != null) {
                if (days++ == 0) first.add(d);
                kinds.add(Festival.on(s, d));
            }
            h.assertTrue(days == 4, "festivals: " + days);
        }
        h.assertTrue(kinds.size() == 4 && first.size() > 4, "all alike");
        Spot here = CityLogic.here(p);
        // Riddles: the right answers win everything
        show(p, Festivals.join(p, Festival.LANTERNS, here));
        for (int n = 0; n < 3; n++) for (int i = 0; i < 3; i++) if (Dialogue.options(p).get(i).text().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents c && c.getKey().endsWith(".0")) {
            answer(h, p, i);
            break;
        }
        h.assertTrue(life(p).town(here).feastDone == CityLogic.day(p) && Purse.count(p) >= 14 && life(p).town(here).repute == 15, "no prize for the riddles");
        h.assertTrue(Festivals.join(p, Festival.MOON, here) == null, "two prizes on one day");
        // Cakes
        life(p).towns.clear();
        Festivals.join(p, Festival.MOON, here);
        for (int i = 0; i < Festivals.CAKES; i++) {
            Citizen c = h.spawn(EndlessHeavens.CITIZEN.get(), new BlockPos(2 + i, 2, 2));
            for (int twice = 0; twice < 2; twice++) {
                Page page = new Page(Component.empty());
                Festivals.options(p, c, here, page);
                show(p, page);
                h.assertTrue(Dialogue.options(p).size() == 1 - twice, "one cake each");
                if (twice == 0) answer(h, p, 0);
            }
            c.discard();
        }
        h.assertTrue(life(p).town(here).feastDone == CityLogic.day(p) && p.getInventory().countItem(ModItems.MOONCAKE.get()) == 1, "sharing was for nothing");
        // The race: every gate counts, and flying ends it
        life(p).towns.clear();
        Festivals.join(p, Festival.SWALLOWS, here);
        h.assertTrue(Festivals.isBusy(p) && life(p).gate != null, "no race");
        for (int i = 0; i < Festivals.GATES; i++) {
            BlockPos gate = life(p).gate;
            h.assertTrue(gate != null, "the race ends early");
            p.moveTo(gate.getX() + 0.5, gate.getY(), gate.getZ() + 0.5);
            Festivals.race(p);
        }
        h.assertTrue(!Festivals.isBusy(p) && life(p).gate == null && life(p).town(here).repute == 15, "the race has no winner");
        life(p).towns.clear();
        Festivals.join(p, Festival.SWALLOWS, here);
        CultivationLogic.get(p).flying = true;
        Festivals.race(p);
        CultivationLogic.get(p).flying = false;
        h.assertTrue(!Festivals.isBusy(p) && life(p).town(here).repute < 15, "swallows with swords");
        bye(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void theRingKillsNobody(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_TRANSFORMATION);
        Spot here = CityLogic.here(p);
        Festivals.join(p, Festival.BLADES, here);
        int[] fights = {0};
        UUID[] last = {null};
        h.onEachTick(() -> {
            if (!Festivals.isBusy(p)) return;
            Festivals.tick(p, Spot.NOWHERE); // a second in every tick
            UUID foe = Festivals.opponent(p);
            if (foe == null || foe.equals(last[0]) || !(h.getLevel().getEntity(foe) instanceof RogueCultivator r)) return;
            last[0] = foe;
            fights[0]++;
            p.setHealth(p.getMaxHealth());
            r.invulnerableTime = 0;
            r.hurt(h.getLevel().damageSources().playerAttack(p), 100000);
            h.assertTrue(r.isAlive(), "somebody died at a festival");
        });
        h.succeedWhen(() -> {
            h.assertTrue(!Festivals.isBusy(p) && fights[0] == 3, "fights: " + fights[0]);
            h.assertTrue(life(p).town(here).repute == 15, "no prize");
            CityLogic.PRETEND.remove(p);
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    @GameTest(template = ARENA)
    public static void housesCanBeOwned(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_AWAKENING), other = player(h, Realm.QI_AWAKENING);
        Spot here = CityLogic.here(p);
        var level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(4, 3, 7));
        level.setBlockAndUpdate(at, ModBlocks.HOUSE_PLAQUE.get().defaultBlockState());
        HouseEntity e = (HouseEntity) level.getBlockEntity(at);
        e.survey(0, -4, 4, -2, 6, -7, -1);
        e.slot(Upgrade.GARDEN, 2, -1, -2);
        e.slot(Upgrade.GATHERING, -2, -1, -2);
        e.slot(Upgrade.STRONGROOM, 2, -1, -5);
        e.slot(Upgrade.WORKSHOP, -2, -1, -5);
        e.slot(Upgrade.KEEPER, 0, -1, -3);
        h.assertTrue(e.at(2, -1, -2).equals(at.offset(-2, -1, -2)), "left and right are mixed up");
        h.assertTrue(e.contains(at.offset(-4, 0, -7)) && !e.contains(at.offset(-5, 0, -7)) && !e.contains(at), "wrong walls");
        Purse.give(p, 1000);
        h.assertTrue(Houses.buy(p, e) == null && e.owner() == null, "strangers cannot buy");
        CityLogic.addRepute(p, here, 25);
        int before = Purse.count(p);
        show(p, Houses.page(p, e));
        answer(h, p, 0);
        h.assertTrue(p.getUUID().equals(e.owner()) && Purse.count(p) == before - 60 && life(p).houses.size() == 1 && level.getBlockState(at).getValue(HousePlaque.SOLD), "not bought");
        for (Upgrade u : Upgrade.values()) Houses.build(p, e, u);
        int herbs = 0, chests = 0, shops = 0, arrays = 0;
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-4, -2, -7), at.offset(4, 4, -1))) {
            var s = level.getBlockState(b);
            if (ModBlocks.HERBS.stream().anyMatch(x -> s.is(x.get()))) herbs++;
            if (level.getBlockEntity(b) instanceof TreasureChestBlock.Entity c && c.seal() > 0 && c.isSealedBy(p)) chests++;
            if (s.is(ModBlocks.ALCHEMY_CAULDRON.get()) || s.is(ModBlocks.SPIRIT_FORGE.get()) || s.is(ModBlocks.ARRAY_TABLE.get())) shops++;
            if (s.is(ModBlocks.ARRAY.get())) arrays++;
        }
        h.assertTrue(herbs == 4 && chests == 1 && shops == 3 && arrays == 1, "built: " + herbs + " " + chests + " " + shops + " " + arrays);
        CompoundTag saved = e.saveWithoutMetadata(level.registryAccess());
        HouseEntity copy = new HouseEntity(at, e.getBlockState());
        copy.loadWithComponents(saved, level.registryAccess());
        h.assertTrue(copy.saveWithoutMetadata(level.registryAccess()).equals(saved) && copy.upgrades().size() == 6, "the house is lost when saving");
        // Nobody else builds here
        BlockPos wall = at.offset(0, -1, -3);
        level.setBlockAndUpdate(wall, net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState());
        other.moveTo(p.getX(), p.getY(), p.getZ());
        h.assertTrue(!other.gameMode.destroyBlock(wall) && p.gameMode.destroyBlock(wall), "walls do not help");
        // Rent
        e.rentDay = CityLogic.day(p) - 30;
        before = Purse.count(p);
        show(p, Houses.page(p, e));
        answer(h, p, 1);
        h.assertTrue(Purse.count(p) == before + 14, "rent " + (Purse.count(p) - before));
        Page dinner = Houses.page(p, e);
        show(p, dinner);
        p.setHealth(3);
        answer(h, p, 0);
        h.assertTrue(p.getHealth() == p.getMaxHealth(), "dinner does no good");
        // Selling
        show(p, Houses.page(p, e));
        int sell = Dialogue.options(p).size() - 2;
        answer(h, p, sell);
        answer(h, p, 0);
        h.assertTrue(e.owner() == null && life(p).houses.isEmpty() && e.upgrades().isEmpty(), "not sold");
        CityLogic.PRETEND.remove(other);
        h.getLevel().getServer().getPlayerList().remove(other);
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void losersComeBack(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_AWAKENING);
        ItemStack lot = new ItemStack(ModItems.BEAST_CORE.get(), 4);
        String[] scenes = {"rival", "rival_knives", "rival_offer"};
        for (int who = 0; who < Trading.BIDDERS; who++) {
            Cultivation c = CultivationLogic.get(p);
            c.saga = new dev.endlessheavens.story.Saga();
            h.assertTrue(Trading.grudge(p, who, 30, lot), "no grudge");
            h.assertTrue(StoryLogic.awaits(p, scenes[Trading.temper(who)]), "nobody comes for " + who);
            h.assertTrue(!Trading.grudge(p, 0, 30, lot), "one enemy at a time");
            h.assertTrue(c.city.grudge.who() == who && CityLife.load(c.city.save()).grudge.equals(c.city.grudge), "forgotten when saving");
        }
        // The scene knows who and what it is about, and the lot can be sold back
        CultivationLogic.get(p).saga = new dev.endlessheavens.story.Saga();
        CultivationLogic.get(p).city.grudge = null;
        Trading.grudge(p, 0, 30, lot);
        p.getInventory().add(lot.copy());
        Page page = StoryLogic.open(p, "rival");
        show(p, page);
        h.assertTrue(Dialogue.text(p).getString().contains(Trading.bidder(0).getString()) && Dialogue.text(p).getString().contains(lot.getHoverName().getString()), "who are they? " + Dialogue.text(p).getString());
        int before = Purse.count(p);
        answer(h, p, 0);
        h.assertTrue(Purse.count(p) == before + 30 && p.getInventory().countItem(ModItems.BEAST_CORE.get()) == 0, "not sold back");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void cityTextsAreThere(GameTestHelper h) {
        var texts = Language.getInstance();
        Set<String> keys = new HashSet<>();
        for (Job.Type t : Job.Type.values()) for (String s : new String[] {"", ".text.0", ".text.1", ".go", ".done"}) keys.add(t.key() + s);
        for (Job.Type t : Job.Type.values()) keys.add("job.endlessheavens.place." + t.name().toLowerCase(java.util.Locale.ROOT));
        for (Festival f : Festival.values()) for (String s : new String[] {"", ".text", ".join", ".after"}) keys.add(f.key() + s);
        for (int i = 0; i < Festivals.RIDDLES; i++) for (String s : new String[] {"", ".0", ".1", ".2"}) keys.add("riddle.endlessheavens." + i + s);
        for (int i = 0; i < 6; i++) keys.add("festival.endlessheavens.moon.thanks." + i);
        for (int i = 0; i < 3; i++) keys.addAll(List.of("house.endlessheavens." + i, "house.endlessheavens." + i + ".text", "house.endlessheavens.meal." + i, "festival.endlessheavens.fighter." + i, "dialogue.endlessheavens.bidder.look." + i, "dialogue.endlessheavens.bidder.look." + i + ".mocked", "dialogue.endlessheavens.bidder.angry." + i));
        for (int i = 0; i < Trading.BIDDERS; i++) keys.add("dialogue.endlessheavens.bidder." + i);
        for (int i = -1; i < 5; i++) keys.add("repute.endlessheavens." + i);
        for (int i = 1; i < 5; i++) keys.add("message.endlessheavens.repute_gift." + i);
        for (Upgrade u : Upgrade.values()) keys.addAll(List.of(u.key(), u.key() + ".done"));
        for (String s : new String[] {"late", "lost", "given_up"}) keys.add("message.endlessheavens.job_" + s);
        for (String k : keys) h.assertTrue(texts.has(k), "missing: " + k);
        h.succeed();
    }
}
