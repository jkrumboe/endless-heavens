package dev.endlessheavens.road;

import com.mojang.authlib.GameProfile;
import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.city.Caravans;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.city.Hours;
import dev.endlessheavens.city.News;
import dev.endlessheavens.city.Ranking;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.world.Settlement;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** People on the way, caravans, news and the ten great names. */
@GameTestHolder(EndlessHeavens.MODID)
@PrefixGameTestTemplate(false)
public class JianghuTests {
    private static final String ARENA = "arena";

    private static ServerPlayer player(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "road-player"), false);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 pos = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        p.moveTo(pos.x, pos.y, pos.z, 0, 0);
        p.getInventory().clearContent();
        CultivationLogic.get(p).set(Realm.QI_AWAKENING, 0);
        return p;
    }
    private static void bye(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getEntitiesOfClass(CultivatorMob.class, p.getBoundingBox().inflate(7, 16, 7)).forEach(net.minecraft.world.entity.Entity::discard);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
    private static Traveller meet(GameTestHelper h, int dice) { return Travellers.create(h.getLevel(), h.absolutePos(new BlockPos(5, 2, 5)), dice, Realm.BODY_TEMPERING); }
    private static boolean choose(ServerPlayer p, String part) {
        var all = Dialogue.options(p);
        for (int i = 0; i < all.size(); i++) if (all.get(i).enabled() && all.get(i).text().getString().contains(part)) {
            Dialogue.choose(p, i);
            return true;
        }
        return false;
    }

    @GameTest(template = ARENA)
    public static void everybodyOnTheWayHasSomethingToSay(GameTestHelper h) {
        ServerPlayer p = player(h);
        Set<Traveller.Kind> kinds = new HashSet<>();
        Set<Traveller.Temper> tempers = new HashSet<>();
        for (int dice = 0; dice < 100; dice += 3) {
            Traveller t = meet(h, dice);
            kinds.add(t.kind());
            tempers.add(t.temper());
            Travellers.talk(p, t);
            h.assertTrue(!Dialogue.options(p).isEmpty(), "nothing to answer to " + t.kind());
            for (var o : Dialogue.options(p)) h.assertTrue(!o.text().getString().contains("endlessheavens."), "no text: " + o.text().getString());
            h.assertTrue(!t.getDisplayName().getString().contains("endlessheavens."), "no name: " + t.getDisplayName().getString());
            t.discard();
        }
        h.assertTrue(kinds.size() == 5 && tempers.size() == 3, "somebody never comes: " + kinds + tempers);
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void aFireIsSharedOnce(GameTestHelper h) {
        ServerPlayer p = player(h);
        Traveller t = meet(h, 0);
        t.camp();
        float before = CultivationLogic.get(p).insight();
        Travellers.talk(p, t);
        h.assertTrue(choose(p, "Sit down"), "no place at the fire");
        h.assertTrue(CultivationLogic.get(p).insight() > before, "no insight");
        Travellers.talk(p, t);
        h.assertFalse(choose(p, "Sit down"), "the same fire twice");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void greedyOnesNameAPrice(GameTestHelper h) {
        ServerPlayer p = player(h);
        Purse.give(p, 60);
        Traveller t = meet(h, 45);
        Travellers.talk(p, t);
        h.assertTrue(choose(p, "Pay 10"), "no toll");
        h.assertTrue(Purse.count(p) == 50, "wrong price: " + Purse.count(p));
        Travellers.talk(p, t);
        h.assertFalse(choose(p, "Pay"), "the same toll twice");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void aFriendlyFightEndsWithoutBlood(GameTestHelper h) {
        ServerPlayer p = player(h);
        Traveller t = meet(h, 30);
        Travellers.duel(p, t, 5);
        var foes = h.getLevel().getEntitiesOfClass(RogueCultivator.class, p.getBoundingBox().inflate(12));
        h.assertTrue(foes.size() == 1 && t.isRemoved(), "nobody to fight with");
        foes.getFirst().hurt(h.getLevel().damageSources().playerAttack(p), 1000);
        h.assertTrue(foes.getFirst().isAlive(), "the friendly fight was deadly");
        h.runAfterDelay(5, () -> {
            h.assertTrue(foes.getFirst().isRemoved(), "still fighting");
            h.assertTrue(h.getLevel().getEntitiesOfClass(Traveller.class, p.getBoundingBox().inflate(12)).size() == 1, "gone after the fight");
            h.assertTrue(Purse.count(p) == 5, "the stake was not paid: " + Purse.count(p));
            h.assertTrue(CultivationLogic.get(p).hasDiscovered("road_duel"), "nobody noticed");
            bye(h, p);
        });
    }

    /** Their pictures and models were once overwritten by empty ones, and nobody could see them. */
    @GameTest(template = ARENA)
    public static void giantWeaponsCanBeSeen(GameTestHelper h) {
        for (String name : dev.endlessheavens.block.FurnitureBlocks.MONUMENTS.keySet()) {
            String at = "/assets/endlessheavens/";
            try (var model = JianghuTests.class.getResourceAsStream(at + "models/item/" + name + ".json"); var picture = JianghuTests.class.getResourceAsStream(at + "textures/item/" + name + ".png")) {
                h.assertTrue(model != null && (picture != null || name.startsWith("statue_")), "no model or picture: " + name);
                boolean shape = new String(model.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).contains("builtin/entity");
                h.assertTrue(shape == (name.startsWith("great_")), "wrong kind of model: " + name);
                if (picture == null) continue; // statues are blocks, they show their own shape
                var head = java.nio.ByteBuffer.wrap(picture.readNBytes(24));
                h.assertTrue(head.getInt(16) >= 16 && head.getInt(20) >= 16, "empty picture: " + name);
            } catch (java.io.IOException e) { h.fail(name + ": " + e); }
        }
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void everyGateHasAStreetToIt(GameTestHelper h) {
        for (String site : List.of("village", "village_jade", "village_fort", "village_marsh", "town", "town_jade", "town_azure", "town_fort", "town_marsh", "great_city", "great_city_jade", "great_city_azure", "great_city_fort", "lake_village", "hill_village", "river_town", "temple_town", "harbour_city", "garrison_city", "garden_city", "imperial_capital")) {
            String kind = site.contains("village") ? "village" : site.contains("town") ? "town" : site.contains("capital") ? "capital" : "city";
            dev.endlessheavens.world.Site plan = dev.endlessheavens.world.Site.get(site);
            int half = 0;
            while (plan.ground(0, half + 17) != null) half++; // the land goes on for 16 blocks behind the edge
            Roads.Place place = new Roads.Place(new Settlement(kind, false, 1, 0, 0), BlockPos.ZERO, new Vec3(0, 0, 1), half);
            h.assertTrue(place.doors().size() == (kind.equals("city") ? 2 : 3), site + " has " + place.doors().size() + " gates besides the main one");
            for (Roads.Door door : place.doors()) for (int in = 0; in < 4; in++) {
                BlockPos at = door.pos().subtract(BlockPos.containing(door.out().scale(in)));
                var ground = plan.ground(at.getX(), at.getZ());
                h.assertTrue(ground != null && !ground.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK), site + ": no street at the gate " + at.toShortString() + ", but " + ground);
            }
        }
        h.succeed();
    }

    private static Roads.Way road(GameTestHelper h) {
        BlockPos a = h.absolutePos(new BlockPos(4, 2, 4)).offset(20000, 0, 0), b = a.offset(600, 0, 0);
        return Roads.straight(new Roads.Place(new Settlement("town", false, 1, a.getX(), a.getZ()), a, new Vec3(1, 0, 0), 40), new Roads.Place(new Settlement("town", false, 1, b.getX(), b.getZ()), b, new Vec3(-1, 0, 0), 40));
    }

    /** The mules of a caravan lose their leads now and then, but no litter lies on the road. */
    @GameTest(template = ARENA, timeoutTicks = 60)
    public static void mulesDropNoLeads(GameTestHelper h) {
        var mule = new Caravans.PackMule(h.getLevel());
        var pos = h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2, 2.5));
        mule.moveTo(pos.x, pos.y, pos.z);
        h.getLevel().addFreshEntity(mule);
        var holder = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new net.minecraft.core.BlockPos(4, 2, 4));
        mule.setLeashedTo(holder, true);
        h.runAfterDelay(2, () -> mule.dropLeash(true, true));
        h.runAfterDelay(6, () -> {
            h.assertTrue(!mule.isLeashed() && h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, mule.getBoundingBox().inflate(4)).isEmpty(), "a lead lies on the ground");
            mule.discard();
            holder.discard();
            h.succeed();
        });
    }

    /** Far from everybody a caravan is only a number, but it arrives, and its town has more to sell. */
    @GameTest(template = ARENA, timeoutTicks = 400)
    public static void caravansArriveAndPricesFollow(GameTestHelper h) {
        var server = h.getLevel().getServer();
        Roads.Way w = road(h);
        Caravans c = Caravans.of(server);
        Caravans.Trip t = c.send(h.getLevel(), w, true);
        t.skip(3, false);
        CompoundTag saved = c.save(new CompoundTag(), server.registryAccess());
        h.assertTrue(saved.getList("trips", 10).size() >= 1, "caravans are lost when saving");
        h.runAfterDelay(120, () -> {
            h.assertTrue(!Caravans.all(server).contains(t), "still on the way");
            h.assertTrue(Caravans.isStocked(server, t.end()) && Caravans.prices(server, t.end()) < 0, "the shelves are empty");
            h.assertTrue(News.recent(server, "caravan_arrived"), "nobody talks about it");
            Caravans.supply(server, t.end(), false);
            h.assertTrue(Caravans.prices(server, t.end()) == 20, "a lost caravan changes nothing");
            h.succeed();
        });
    }

    /** Hired on the road, there at the end: paid. Somewhere else at the end: not paid. */
    @GameTest(template = ARENA, timeoutTicks = 400)
    public static void escortsArePaidIfTheyAreThere(GameTestHelper h) {
        ServerPlayer p = player(h);
        Caravans.Trip t = Caravans.of(p.server).send(h.getLevel(), road(h), true);
        t.skip(100, false);
        Traveller leader = meet(h, 0);
        leader.set(Traveller.Kind.LEADER, Traveller.Temper.FRIENDLY, "family_merchant", null);
        leader.number = Caravans.all(p.server).indexOf(t) < 0 ? -1 : t.id();
        Travellers.talk(p, leader);
        h.assertTrue(choose(p, "walk with you"), "nobody is hired");
        Travellers.talk(p, leader);
        h.assertFalse(choose(p, "walk with you"), "hired twice");
        t.skip(6, false);
        Vec3 end = t.place();
        p.moveTo(end.x, end.y + 1, end.z);
        int before = Purse.count(p);
        h.runAfterDelay(200, () -> {
            h.assertTrue(!Caravans.all(p.server).contains(t), "still on the way");
            h.assertTrue(CultivationLogic.get(p).hasDiscovered("escort") && Purse.count(p) > before, "not paid");
            leader.discard();
            bye(h, p);
        });
    }

    @GameTest(template = ARENA)
    public static void theTenRiseAndFall(GameTestHelper h) {
        ServerPlayer p = player(h);
        List<String> before = Ranking.names(p.server).stream().map(net.minecraft.network.chat.Component::getString).toList();
        h.assertTrue(new HashSet<>(before).size() == Ranking.PLACES && before.stream().noneMatch(n -> n.contains("endlessheavens.")), "wrong list: " + before);
        for (int i = 0; i < 40; i++) Ranking.turn(p.server);
        List<String> after = Ranking.names(p.server).stream().map(net.minecraft.network.chat.Component::getString).toList();
        h.assertTrue(!before.equals(after) && new HashSet<>(after).size() == Ranking.PLACES, "the list stands still or somebody is on it twice: " + after);
        for (int m = 0; m < Ranking.MASTERS; m++) if (Ranking.place(p.server, m) == 4) {
            Ranking.beaten(p, m);
            break;
        }
        h.assertTrue(Ranking.names(p.server).get(4).getString().equals("road-player") && Ranking.names(p.server).size() == Ranking.PLACES, "the place was not taken");
        h.assertTrue(News.rumour(p) != null, "nobody has heard of it");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void everythingNewCanBeTurnedOff(GameTestHelper h) {
        h.assertTrue(Config.TRAVELLERS.getSpec().getRange().test(0.0) && Config.CARAVANS.getSpec().getRange().test(0.0) && Config.NIGHT_THIEVES.getSpec().getRange().test(0.0), "something cannot be turned off");
        h.assertTrue(Hours.time(h.getLevel()) >= 0, "no time");
        h.succeed();
    }
}
