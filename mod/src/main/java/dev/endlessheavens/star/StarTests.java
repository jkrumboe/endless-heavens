package dev.endlessheavens.star;

import com.mojang.authlib.GameProfile;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.craft.WeaponSoul;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.map.WorldMap;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The seventh realm and the stars. */
@GameTestHolder(EndlessHeavens.MODID)
@PrefixGameTestTemplate(false)
public class StarTests {
    private static final String ARENA = "arena";

    private static ServerPlayer player(GameTestHelper h, Realm realm) {
        var server = h.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "star-player"), false);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 pos = h.absoluteVec(new Vec3(1.5, 2, 4.5));
        p.moveTo(pos.x, pos.y, pos.z, 0, 0);
        p.getInventory().clearContent();
        CultivationLogic.advance(p, realm, 0);
        return p;
    }
    private static void bye(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
    private static boolean exists(Component c) { return !c.getString().contains("endlessheavens."); }

    /** Realms are saved by name now. Worlds from before that only have numbers. */
    @GameTest(template = ARENA)
    public static void realmsAreSavedByName(GameTestHelper h) {
        for (Realm r : Realm.values()) {
            CompoundTag tag = new CompoundTag(), old = new CompoundTag();
            r.save(tag, "realm");
            old.putInt("realm", r.ordinal());
            h.assertTrue(Realm.load(tag, "realm") == r && Realm.load(old, "realm") == r, r + " is not the same any more");
            Cultivation c = new Cultivation(0, 0, 0, 0);
            c.set(r, 2);
            CompoundTag all = c.save();
            h.assertTrue(Cultivation.load(all).realm() == r, r + " is lost in a cultivation");
            all.putInt("realm", r.ordinal());
            h.assertTrue(Cultivation.load(all).realm() == r, r + " is lost in an old cultivation");
        }
        h.assertTrue(Realm.values()[Realm.values().length - 1] == Realm.WORLD_CREATOR && Realm.SAINT.ordinal() == 6 && Realm.WORLD_CREATOR.ordinal() == 7, "realms may only be added at the end");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void theFirstHarbourHasFourNeighbours(GameTestHelper h) {
        Set<Component> names = new HashSet<>();
        for (long seed = 1; seed < 40; seed++) {
            StarMap map = new StarMap(seed * 7919);
            StarMap.Star first = map.star(0, 0);
            h.assertTrue(first.kind() == StarMap.Kind.HARBOUR && first.x() == 8 && first.z() == 8 && first.equals(new StarMap(seed * 7919).star(0, 0)), "the first star is no harbour");
            Set<StarMap.Kind> kinds = new HashSet<>();
            for (int[] n : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) kinds.add(map.star(n[0], n[1]).kind());
            h.assertTrue(kinds.size() == 4 && !kinds.contains(StarMap.Kind.HARBOUR), "neighbours: " + kinds);
            for (StarMap.Star s : map.around(0, 0, 4)) {
                h.assertTrue(map.nearest(s.x(), s.z()).equals(s) && map.nearest(s.dock().getX(), s.dock().getZ()).equals(s), "a star is not nearest to itself");
                if (exists(s.title()) && exists(s.kind().displayName())) names.add(s.title());
                else h.fail("no name for star " + s.name());
            }
        }
        h.assertTrue(names.size() > 60, "too few names: " + names.size());
        for (StarMap.Kind k : StarMap.Kind.values()) h.assertTrue(exists(Component.translatable("message.endlessheavens.star." + k.id())), "no words for " + k);
        h.succeed();
    }

    private static final class Check {
        static void assertTrue(boolean right, String what) { if (!right) throw new IllegalStateException(what); }
    }

    /** For the game itself, since the test server knows only one world. */
    public static void inTheGame(ServerPlayer p) {
        GameType mode = p.gameMode.getGameModeForPlayer();
        p.setGameMode(GameType.SURVIVAL);
        starsHaveWeight(p);
        helmsAskForMoney(p);
        p.setGameMode(mode);
    }

    /** Every star weighs something else, flying in the dark is dear, and nobody falls for ever. */
    private static void starsHaveWeight(ServerPlayer p) {
        CultivationLogic.advance(p, Realm.DOMAIN_LORD, 0);
        Cultivation c = CultivationLogic.get(p);
        ServerLevel stars = p.server.getLevel(StarSea.KEY);
        Check.assertTrue(stars != null, "there is no Star Sea");
        StarMap.Star iron = StarSea.map(stars).around(0, 0, 1).stream().filter(s -> s.kind() == StarMap.Kind.IRON).findFirst().orElseThrow();
        BlockPos dock = iron.dock();
        p.teleportTo(stars, dock.getX() + 0.5, dock.getY() + 1, dock.getZ() + 0.5, 180, 0);
        Check.assertTrue(!stars.getBlockState(dock.below()).isAir() && stars.getBlockState(dock).isAir(), "nowhere to stand on the dock: " + stars.getBlockState(dock.below()) + ", " + stars.getBlockState(dock));
        p.tickCount = 300;
        StarSea.tick(p, c);
        Check.assertTrue(Math.abs(p.getAttributeValue(Attributes.GRAVITY) - 0.08 * 1.6) < 0.001, "gravity is " + p.getAttributeValue(Attributes.GRAVITY));
        Check.assertTrue(StarSea.training(p) > 1.5F && StarSea.drain(p) == 1 && c.hasDiscovered(iron.key()), "the iron star teaches nothing");
        p.setPos(iron.x() + 520, 150, iron.z() + 520);
        Check.assertTrue(StarSea.drain(p) > 1 && StarSea.training(p) == 1, "the dark is too cheap");
        c.setQi(50);
        p.setPos(iron.x() + 180, 2, iron.z() + 60);
        StarSea.tick(p, c);
        Check.assertTrue(p.blockPosition().distManhattan(dock) < 4 && c.qi() == 0, "nobody caught them: " + p.position());
        CultivationLogic.advance(p, Realm.SAINT, 0);
        p.setPos(iron.x() + 520, 150, iron.z() + 520);
        Check.assertTrue(StarSea.drain(p) == 1, "a Saint is at home there");
        p.teleportTo(p.server.overworld(), 0, 200, 0, 0, 0);
        p.tickCount = 310;
        StarSea.tick(p, c);
        Check.assertTrue(Math.abs(p.getAttributeValue(Attributes.GRAVITY) - 0.08) < 0.001, "the weight of the star has come along");
    }

    /** The helm only listens to Domain Lords, and a ship of one's own is free. */
    private static void helmsAskForMoney(ServerPlayer p) {
        p.getInventory().clearContent();
        CultivationLogic.advance(p, Realm.GOLDEN_CORE, 0);
        ServerLevel stars = p.server.getLevel(StarSea.KEY);
        BlockPos dock = StarSea.map(stars).star(0, 0).dock();
        p.teleportTo(stars, dock.getX() + 0.5, dock.getY() + 1, dock.getZ() + 0.5, 180, 0);
        StarSea.helm(p);
        Check.assertTrue(Dialogue.options(p).size() == 1 && exists(Dialogue.text(p)), "a Golden Core commands a ship");
        CultivationLogic.advance(p, Realm.DOMAIN_LORD, 0);
        StarSea.helm(p);
        int star = WorldMap.way(p, "", StarSea.KEY), home = WorldMap.way(p, "dock", dev.endlessheavens.world.SpiritWorld.KEY);
        Check.assertTrue(star >= 0 && home >= 0 && WorldMap.ways(p).size() >= 5, "only " + WorldMap.ways(p).size() + " ways");
        for (var e : WorldMap.entries(p)) Check.assertTrue(exists(e.name()) && exists(e.note()), "no text: " + e.name().getString());
        WorldMap.travel(p, star);
        Check.assertTrue(!p.isPassenger(), "ships are free");
        Purse.give(p, 200);
        StarSea.helm(p);
        int before = Purse.count(p);
        WorldMap.travel(p, WorldMap.way(p, "", StarSea.KEY));
        Check.assertTrue(Purse.count(p) < before, "nobody has paid");
        before = Purse.count(p);
        p.getInventory().add(ModItems.STAR_SHIP.get().getDefaultInstance());
        p.stopRiding();
        StarSea.helm(p);
        WorldMap.travel(p, WorldMap.way(p, "", StarSea.KEY));
        Check.assertTrue(Purse.count(p) == before, "their own ship costs money");
    }

    /** The storm strikes circles, not people. */
    @GameTest(template = ARENA)
    public static void aSaintsStormHitsPlaces(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.DOMAIN_LORD);
        Cultivation c = CultivationLogic.get(p);
        CultivationLogic.advance(p, Realm.DOMAIN_LORD, Realm.STAGES - 1);
        c.setBody(c.trainingCap());
        c.setInsight(c.trainingCap());
        c.setProgress(c.requiredProgress());
        CultivationLogic.applyBonuses(p);
        c.setQi(c.maxQi());
        h.assertTrue("need_star_sea".equals(CultivationLogic.breakthroughProblem(c)), "a Saint needs the Star Sea, not " + CultivationLogic.breakthroughProblem(c));
        c.amongStars(true);
        h.assertTrue(CultivationLogic.breakthroughProblem(c) == null, "still: " + CultivationLogic.breakthroughProblem(c));
        StarStorm.mark(p, c);
        double[][] marks = CultivationLogic.marks(c);
        h.assertTrue(marks.length >= 7 && Math.abs(marks[0][0] - p.getX()) < 0.01, "no circle under the player");
        CultivationLogic.marks(c, new double[][] {{p.getX(), p.getZ()}});
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 5));
        h.assertTrue(StarStorm.strike(p, c, 4) && zombie.getHealth() < zombie.getMaxHealth(), "whoever stands in the circle must be hit");
        CultivationLogic.marks(c, new double[][] {{p.getX() + 6, p.getZ()}});
        h.assertTrue(!StarStorm.strike(p, c, 4) && CultivationLogic.marks(c).length == 0, "whoever has left must not be hit");
        bye(h, p);
    }

    /** From here to there without anything in between. */
    @GameTest(template = ARENA)
    public static void saintsStepAcross(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.SAINT);
        Cultivation c = CultivationLogic.get(p);
        c.learn(Technique.FLASH_STEP);
        c.setQi(c.maxQi());
        p.setYRot(-90);
        p.setXRot(10);
        Vec3 from = p.position();
        Techniques.use(p, Technique.MOVEMENT_SLOT);
        h.assertTrue(p.getX() - from.x > 2.4 && Math.abs(p.getZ() - from.z) < 0.3 && p.level().noCollision(p), "stepped from " + from + " to " + p.position());
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void starIronLiftsHeavenlyWeapons(GameTestHelper h) {
        WeaponSoul heaven = new WeaponSoul(WeaponSoul.LAST_GRADE, 0, 8), star = heaven.upgrade(1);
        h.assertTrue(star.grade() == WeaponSoul.STAR_GRADE && star.upgrade(1).grade() == WeaponSoul.STAR_GRADE && exists(star.gradeName()), "no star grade");
        h.assertTrue(new WeaponSoul(4, 5000, 8).isAwake(), "a star weapon has no spirit");
        for (String kind : new String[] {"city"}) for (int i = 0; i < 40; i++) {
            var s = new dev.endlessheavens.world.Settlement(kind, dev.endlessheavens.world.Settlement.STARS, 77, i * 977, i * 31);
            h.assertTrue(exists(s.name()) && s.realm() == Realm.DOMAIN_LORD, "a city without a name: " + s.name().getString());
        }
        h.succeed();
    }
}
