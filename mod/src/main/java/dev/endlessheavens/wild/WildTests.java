package dev.endlessheavens.wild;

import com.mojang.authlib.GameProfile;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.HerbBlock;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.TubBlock;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.craft.Cost;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Method;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.Recipe;
import dev.endlessheavens.craft.Workshop;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.QiDensity;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.entity.SpiritBeast.Kind;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.road.Traveller;
import dev.endlessheavens.sect.Dialogue;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Beasts that go with people, old herbs, veins with owners and baths. */
@GameTestHolder(EndlessHeavens.MODID)
@PrefixGameTestTemplate(false)
public class WildTests {
    private static final String ARENA = "arena";

    private static ServerPlayer player(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "wild-player"), false);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 pos = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        p.moveTo(pos.x, pos.y, pos.z, 0, 0);
        p.getInventory().clearContent();
        CultivationLogic.get(p).set(Realm.GOLDEN_CORE, 0);
        return p;
    }
    private static void bye(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getEntitiesOfClass(CultivatorMob.class, p.getBoundingBox().inflate(7, 16, 7)).forEach(net.minecraft.world.entity.Entity::discard);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
    private static SpiritBeast beast(GameTestHelper h, Kind kind, Realm realm) {
        SpiritBeast b = Wilds.create(h.getLevel(), kind, realm, h.absolutePos(new BlockPos(6, 2, 4)));
        h.getLevel().addFreshEntity(b);
        return b;
    }
    private static void choose(GameTestHelper h, ServerPlayer p, String part) {
        var all = Dialogue.options(p);
        for (int i = 0; i < all.size(); i++) if (all.get(i).enabled() && all.get(i).text().getString().contains(part)) {
            Dialogue.choose(p, i);
            return;
        }
        h.fail("no answer \"" + part + "\" in " + all.stream().map(o -> o.text().getString() + (o.enabled() ? "" : " (off)")).toList() + " to " + Dialogue.text(p).getString());
    }
    private static void readable(GameTestHelper h, ServerPlayer p) {
        h.assertTrue(!Dialogue.text(p).getString().isEmpty() && !Dialogue.text(p).getString().contains("endlessheavens."), "no text: " + Dialogue.text(p).getString());
        for (var o : Dialogue.options(p)) h.assertTrue(!o.text().getString().contains("endlessheavens."), "no text: " + o.text().getString());
    }

    @GameTest(template = ARENA)
    public static void foodWinsEveryKindOfBeast(GameTestHelper h) {
        ServerPlayer p = player(h);
        for (Kind kind : Kind.values()) {
            if (kind.isDivine()) continue;
            if (kind.pride > Realm.of(p).ordinal()) CultivationLogic.get(p).set(Realm.byIndex(kind.pride), 0);
            SpiritBeast b = beast(h, kind, Realm.BODY_TEMPERING);
            ItemStack food = List.of(new ItemStack(Items.BEEF, 64), new ItemStack(Items.COD, 64), new ItemStack(ModBlocks.HERBS.get(0).get(), 64)).stream().filter(kind::eats).findFirst().orElseThrow();
            Companions.touch(p, b, food, InteractionHand.MAIN_HAND);
            int once = b.trustOf(p);
            Companions.touch(p, b, food, InteractionHand.MAIN_HAND);
            h.assertTrue(once > 0 && once < 100 && b.trustOf(p) == once && food.getCount() == 63, kind + " can be bought in one go");
            for (int i = 0; i < 5 && b.trustOf(p) < 100; i++) {
                b.setFull(0);
                Companions.touch(p, b, food, InteractionHand.MAIN_HAND);
            }
            readable(h, p);
            choose(h, p, "Come with me");
            Herd herd = Companions.herd(p);
            h.assertTrue(b.isMaster(p) && herd.side() != null && herd.side().kind == kind, kind + " does not come along");
            Companions.touch(p, b, ItemStack.EMPTY, InteractionHand.MAIN_HAND);
            if (p.isPassenger()) p.stopRiding();
            p.setShiftKeyDown(true);
            Companions.touch(p, b, ItemStack.EMPTY, InteractionHand.MAIN_HAND);
            p.setShiftKeyDown(false);
            readable(h, p);
            choose(h, p, "for good");
            choose(h, p, "Farewell");
            h.assertTrue(herd.all.isEmpty() && b.isRemoved() && herd.side == -1, kind + " is still there");
        }
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void whoeverHoldsBackDoesNotKill(GameTestHelper h) {
        ServerPlayer p = player(h);
        SpiritBeast b = beast(h, Kind.FROST_WOLF, Realm.BODY_TEMPERING);
        p.setShiftKeyDown(true);
        b.hurt(h.getLevel().damageSources().playerAttack(p), 10000);
        h.assertTrue(b.isAlive() && b.isBeaten() && b.isLying() && b.trustOf(p) == 60, "it did not give up: " + b.trustOf(p));
        ItemStack pill = Pill.HEALING.stack(Quality.COMMON, 1);
        Companions.touch(p, b, pill, InteractionHand.MAIN_HAND);
        h.assertTrue(pill.isEmpty() && b.trustOf(p) == 100, "healing does not count");
        SpiritBeast other = beast(h, Kind.FROST_WOLF, Realm.BODY_TEMPERING);
        p.setShiftKeyDown(false);
        other.invulnerableTime = 0;
        other.hurt(h.getLevel().damageSources().playerAttack(p), 10000);
        h.assertFalse(other.isAlive(), "beasts do not die anymore");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void aProudBeastWaitsForAStrongPerson(GameTestHelper h) {
        ServerPlayer p = player(h);
        CultivationLogic.get(p).set(Realm.BODY_TEMPERING, 0);
        SpiritBeast b = beast(h, Kind.QILIN, Realm.QI_AWAKENING);
        h.assertTrue("too_weak".equals(Companions.problem(p, b)), "a qilin follows anybody");
        CultivationLogic.get(p).set(Realm.GOLDEN_CORE, 0);
        h.assertTrue(Companions.problem(p, b) == null, "a qilin follows nobody");
        for (int i = 0; i < Companions.MOST; i++) Companions.herd(p).all.add(new Herd.Friend(Kind.MOON_HARE, Realm.BODY_TEMPERING));
        h.assertTrue("too_many".equals(Companions.problem(p, b)), "no end to it");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void aFallenCompanionRestsAndComesBack(GameTestHelper h) {
        ServerPlayer p = player(h);
        SpiritBeast b = beast(h, Kind.STAR_DEER, Realm.BODY_TEMPERING);
        Companions.bind(p, b);
        Herd herd = Companions.herd(p);
        Herd.Friend f = herd.side();
        h.assertTrue(p.getInventory().countItem(ModItems.BEAST_WHISTLE.get()) == 1 && CultivationLogic.get(p).hasDiscovered("companion"), "no whistle");
        b.hurt(h.getLevel().damageSources().genericKill(), 100000);
        h.assertTrue(!b.isAlive() && herd.side() == null && herd.all.contains(f) && f.rests > p.server.overworld().getGameTime(), "it is lost");
        Companions.call(p, f);
        h.assertTrue(herd.side() == null, "it does not rest");
        f.rests = 0;
        Dialogue.open(p, null, p.getName(), Companions.list(p));
        readable(h, p);
        choose(h, p, "Star Deer");
        choose(h, p, "Come to me");
        h.assertTrue(herd.side() == f, "it does not hear the whistle");
        Companions.appear(p, herd, f); // players in tests have no seconds of their own
        SpiritBeast now = herd.body;
        h.assertTrue(now != null && now.isAlive() && now.isMaster(p), "nobody comes");
        h.assertTrue(!now.shouldBeSaved(), "it would be there twice after a restart");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.assertTrue(now.isRemoved(), "it stays behind without its person");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void companionsGrowWithTheirPerson(GameTestHelper h) {
        ServerPlayer p = player(h);
        CultivationLogic.get(p).set(Realm.QI_AWAKENING, 0);
        SpiritBeast b = beast(h, Kind.CLOUD_CRANE, Realm.BODY_TEMPERING);
        Companions.bind(p, b);
        Herd.Friend f = Companions.herd(p).side();
        Companions.gain(p, 100000);
        h.assertTrue(f.realm == Realm.QI_AWAKENING && b.getRealm() == Realm.QI_AWAKENING, "it does not rise");
        Companions.gain(p, 100000);
        h.assertTrue(f.realm == Realm.QI_AWAKENING, "it has overtaken its person");
        f.name = "Feather";
        Herd copy = Cultivation.load(CultivationLogic.get(p).save()).herd;
        h.assertTrue(copy.all.size() == 1 && copy.side == 0 && copy.side().name.equals("Feather") && copy.side().realm == f.realm && copy.side().kind == f.kind, "it is not saved");
        h.assertTrue(b.canCarry(p), "a crane carries nobody");
        Companions.touch(p, b, ItemStack.EMPTY, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getVehicle() == b && b.getControllingPassenger() == p, "not in the saddle");
        p.stopRiding();
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void nestsAreGuardedAndRobbed(GameTestHelper h) {
        ServerPlayer p = player(h);
        BlockPos pos = h.absolutePos(new BlockPos(5, 2, 5));
        ServerLevel level = h.getLevel();
        level.setBlockAndUpdate(pos, ModBlocks.BEAST_NEST.get().defaultBlockState());
        SpiritBeast b = NestBlock.settle(level, pos);
        h.assertTrue(pos.equals(b.home()) && b.kind().isTerritorial() | b.kind() == Kind.CLOUD_CRANE, "nobody is at home");
        NestBlock.rob(p, pos, level.getBlockState(pos));
        h.assertTrue(p.getInventory().countItem(ModItems.BEAST_CORE.get()) > 0 && p.getInventory().items.stream().anyMatch(s -> HerbBlock.age(s) > 0), "nothing in it");
        h.assertTrue(!level.getBlockState(pos).getValue(NestBlock.FULL) && b.getTarget() == p, "nobody minds");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void herbsKeepTheirAge(GameTestHelper h) {
        BlockPos pos = h.absolutePos(new BlockPos(4, 2, 4));
        ServerLevel level = h.getLevel();
        level.setBlockAndUpdate(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        for (var herb : ModBlocks.HERBS) for (int age = 0; age <= HerbBlock.OLDEST; age++) {
            var state = herb.get().defaultBlockState().setValue(HerbBlock.AGE, age);
            level.setBlockAndUpdate(pos, state);
            var drops = Block.getDrops(state, level, pos, null);
            h.assertTrue(!drops.isEmpty() && drops.stream().allMatch(HerbBlock::isHerb), herb.getId() + " gives nothing");
            for (ItemStack s : drops) h.assertTrue(HerbBlock.age(s) == age, herb.getId() + " forgets its age");
            h.assertTrue(age > 0 || ItemStack.isSameItemSameComponents(drops.getFirst(), new ItemStack(herb.get())), "young herbs do not stack with old finds");
            h.assertTrue(!drops.getFirst().getHoverName().getString().contains("endlessheavens."), "no name");
        }
        h.assertTrue(HerbBlock.speed(0.5F) == 0 && HerbBlock.speed(2.5F) > HerbBlock.speed(1.2F), "Qi does not matter");
        ServerPlayer p = player(h);
        p.getInventory().add(HerbBlock.aged(new ItemStack(ModBlocks.HERBS.get(0).get(), 2), 3));
        p.getInventory().add(new ItemStack(ModBlocks.HERBS.get(0).get(), 2));
        Cost.take(p, ModBlocks.HERBS.get(0).asItem(), 2);
        h.assertTrue(p.getInventory().countItem(ModBlocks.HERBS.get(0).asItem()) == 2 && p.getInventory().items.stream().filter(HerbBlock::isHerb).allMatch(s -> HerbBlock.age(s) == 3), "the treasure was given away first");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void oldHerbsMakeBetterPills(GameTestHelper h) {
        ServerPlayer p = player(h);
        Recipe r = new Recipe(Craft.ALCHEMY, Pill.HEALING.ordinal());
        int[] count = new int[2], best = new int[2];
        for (int n = 0; n < 2; n++) {
            p.getInventory().clearContent();
            Workshop.done(p, r, Method.PROPER, 75, 0, ItemStack.EMPTY, 3 * n);
            for (ItemStack s : p.getInventory().items) if (s.is(ModItems.PILLS.get(Pill.HEALING).get())) {
                count[n] += s.getCount();
                best[n] = Quality.of(s).ordinal();
            }
        }
        h.assertTrue(count[0] > 0 && count[1] > count[0] && best[1] > best[0], "age does nothing: " + count[0] + "/" + best[0] + " " + count[1] + "/" + best[1]);
        h.assertTrue(CultivationLogic.get(p).hasDiscovered("old_herbs"), "nobody noticed");
        bye(h, p);
    }

    /** A vein as the world would make it, but right here. */
    private static Veins.Claim claim(GameTestHelper h, Veins.Owner owner) {
        Veins.Claim c = new Veins.Claim("nowhere", 0, 0, 2, h.absolutePos(new BlockPos(5, 2, 5)));
        c.owner = owner;
        return c;
    }

    @GameTest(template = ARENA)
    public static void veinsCanBeClaimedAndPaidFor(GameTestHelper h) {
        ServerPlayer p = player(h);
        Purse.give(p, 20);
        for (Veins.Owner owner : Veins.Owner.values()) {
            Veins.Claim c = claim(h, owner);
            Dialogue.open(p, null, p.getName(), Veins.page(p, c));
            readable(h, p);
        }
        Veins.Claim sect = claim(h, Veins.Owner.SECT);
        h.assertFalse(Veins.mayUse(p, sect), "strangers sit for free");
        Dialogue.open(p, null, p.getName(), Veins.page(p, sect));
        choose(h, p, "Pay for today");
        h.assertTrue(Veins.mayUse(p, sect) && Purse.count(p) == 20 - sect.price(), "paid for nothing");
        Veins.Claim free = claim(h, Veins.Owner.NOBODY);
        Dialogue.open(p, null, p.getName(), Veins.page(p, free));
        choose(h, p, "Put your hand");
        h.assertTrue(free.isOf(p) && CultivationLogic.get(p).hasDiscovered("vein"), "not mine");
        free.fetched = CityLogic.day(p) - 100;
        int before = Purse.count(p);
        Veins.collect(p, free);
        h.assertTrue(Purse.count(p) == before + 5 * 3 * free.grade, "wrong harvest: " + (Purse.count(p) - before));
        Veins.collect(p, free);
        h.assertTrue(Purse.count(p) == before + 5 * 3 * free.grade, "harvested twice");
        Veins.Claim copy = Veins.Claim.load(free.save());
        h.assertTrue(copy.isOf(p) && copy.stone.equals(free.stone) && copy.grade == 2 && !copy.isWaiting(), "not saved");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void aVeinIsWonFromItsKeeper(GameTestHelper h) {
        ServerPlayer p = player(h);
        Veins.Claim c = claim(h, Veins.Owner.SECT);
        Traveller t = EndlessHeavens.TRAVELLER.get().create(h.getLevel());
        t.moveTo(h.absoluteVec(new Vec3(6, 2, 4)));
        t.set(Traveller.Kind.KEEPER, Traveller.Temper.FRIENDLY, "disciple_2", null);
        h.getLevel().addFreshEntity(t);
        h.assertTrue(!t.getDisplayName().getString().contains("endlessheavens."), "no name");
        int before = CultivationLogic.get(p).standing.reputation(c.sect());
        Veins.challenge(p, t, c);
        var foes = h.getLevel().getEntitiesOfClass(RogueCultivator.class, p.getBoundingBox().inflate(12));
        h.assertTrue(foes.size() == 1, "nobody to fight with");
        foes.getFirst().hurt(h.getLevel().damageSources().playerAttack(p), 10000);
        h.runAfterDelay(5, () -> {
            h.assertTrue(c.isOf(p), "won, and still not mine");
            h.assertTrue(CultivationLogic.get(p).standing.reputation(c.sect()) < before, "the sect does not care");
            readable(h, p);
            bye(h, p);
        });
    }

    @GameTest(template = ARENA)
    public static void theSameVeinAlwaysHasTheSameOwner(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        int[] owners = new int[Veins.Owner.values().length];
        for (int i = 0; i < 400; i++) {
            Veins.Claim a = new Veins.Claim("w", i * 211, i * -97, 2 + i % 2, BlockPos.ZERO), b = new Veins.Claim("w", i * 211, i * -97, 2 + i % 2, BlockPos.ZERO);
            Veins.birth(level, a);
            Veins.birth(level, b);
            h.assertTrue(a.owner == b.owner && a.which == b.which, "it changes");
            owners[a.owner.ordinal()]++;
        }
        for (Veins.Owner o : Veins.Owner.values()) h.assertTrue(o == Veins.Owner.PLAYER ? owners[o.ordinal()] == 0 : owners[o.ordinal()] > 25, "no balance: " + java.util.Arrays.toString(owners));
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void bathsTrainTheBody(GameTestHelper h) {
        ServerPlayer p = player(h);
        Cultivation c = CultivationLogic.get(p);
        BlockPos pos = h.absolutePos(new BlockPos(5, 2, 5));
        ServerLevel level = h.getLevel();
        level.setBlockAndUpdate(pos, ModBlocks.BATH_TUB.get().defaultBlockState());
        float[] gain = new float[Baths.MEDICINES.length];
        for (int i = 0; i < gain.length; i++) {
            h.assertTrue(Baths.MEDICINES[i].isBath() && Baths.index(Baths.MEDICINES[i]) == i, "wrong order");
            c.setBody(0);
            c.setDeviation(50);
            for (int s = 1; s <= 60; s++) Baths.apply(p, c, Baths.MEDICINES[i], 1, s);
            gain[i] = c.body();
            if (i == 1) h.assertTrue(c.deviation() < 40, "snow lotus does not calm");
        }
        h.assertTrue(gain[2] > gain[0] && gain[0] > gain[1] && gain[1] > 0, "wrong effects");
        h.assertTrue(p.getHealth() < p.getMaxHealth() && p.getHealth() > p.getMaxHealth() * 0.2F, "dragon blood does not burn, or kills");
        Baths.fill(level, pos, level.getBlockState(pos), 2, Quality.COMMON);
        h.assertTrue(level.getBlockState(pos).getValue(TubBlock.BATH) == 2, "not filled");
        Baths.cold(level, pos, level.getBlockState(pos));
        h.assertTrue(level.getBlockState(pos).getValue(TubBlock.BATH) == 0, "never cold");
        bye(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 900)
    public static void aTideCanPass(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setPos(p.getX(), p.getY() + 200, p.getZ()); // away from those in other tests
        Tides.Tide t = Tides.start(p);
        h.assertTrue(Tides.near(p) == t && t.wave == 0 && t.timer > 1000, "no time to get ready");
        h.assertTrue(CultivationLogic.get(p).herd.tideDay == CityLogic.day(p), "another one could come today");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeedWhen(() -> h.assertTrue(!Tides.isRunning(t), "it waits for somebody who is gone"));
    }
}
