package dev.endlessheavens.map;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.array.Portals;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.item.RingItem;
import dev.endlessheavens.item.RingMenu;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.Site;
import dev.endlessheavens.world.SiteStructure;
import dev.endlessheavens.world.SpiritWorld;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndlessHeavens.MODID)
@PrefixGameTestTemplate(false)
public final class MapTests {
    private static final String ARENA = "arena";

    private MapTests() {}

    private static ServerPlayer player(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(UUID.randomUUID(), "map-player"), false);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 2, 4.5));
        p.moveTo(at.x, at.y, at.z, 0, 0);
        p.getInventory().clearContent();
        return p;
    }

    private static void done(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    private static ItemStack ring(RingItem.Rank r) { return ModItems.RINGS.get(r).get().getDefaultInstance(); }

    /** Whatever the plans call by name needs a sign on the map, a word and an explanation. */
    @GameTest(template = ARENA)
    public static void everySignHasAWord(GameTestHelper h) {
        var texts = Language.getInstance();
        int plans = 0;
        for (var s : h.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE)) {
            if (!(s instanceof SiteStructure site)) continue;
            plans++;
            h.assertTrue(!site.kind().isEmpty() || texts.has("sect.endlessheavens." + site.site()) || texts.has("place.endlessheavens." + site.site()), "no name for " + site.site());
            h.assertTrue(MapTests.class.getResource("/assets/endlessheavens/textures/map/" + site.site() + ".png") != null, "no picture of " + site.site());
            Site plan = Site.get(site.site());
            for (Site.Mark m : plan.marks()) {
                h.assertTrue(texts.has("mark.endlessheavens." + m.kind()) && texts.has("mark.endlessheavens." + m.kind() + ".text"), "no word for " + m.kind());
                h.assertTrue(MapTests.class.getResource("/assets/endlessheavens/textures/gui/map/mark/" + m.kind() + ".png") != null, "no sign for " + m.kind());
                h.assertTrue(Math.abs(m.x()) <= plan.width() / 2 && Math.abs(m.z()) <= plan.depth() / 2, m.kind() + " lies outside of " + site.site());
            }
        }
        h.assertTrue(plans > 30, "only " + plans + " plans");
        // Not everything is everywhere
        h.assertTrue(Site.get("great_city").has("auction") && !Site.get("garden_city").has("auction") && !Site.get("town").has("auction"), "auction houses are not special");
        Set<Set<String>> kinds = new HashSet<>();
        for (String city : List.of("great_city", "great_city_jade", "great_city_azure", "great_city_fort", "harbour_city", "garrison_city", "garden_city")) {
            Set<String> has = new HashSet<>();
            for (Site.Mark m : Site.get(city).marks()) has.add(m.kind());
            kinds.add(has);
        }
        h.assertTrue(kinds.size() == 7, "some cities offer the same");
        h.succeed();
    }

    /** Every page is in exactly one chapter and has a picture. */
    @GameTest(template = ARENA)
    public static void theGuideIsComplete(GameTestHelper h) {
        var texts = Language.getInstance();
        Set<Integer> pages = new HashSet<>();
        int[][] chapters = dev.endlessheavens.item.Guide.CHAPTERS;
        for (int i = 0; i < chapters.length; i++) {
            h.assertTrue(texts.has("guide.endlessheavens.chapter." + i), "chapter " + i + " has no name");
            for (int p : chapters[i]) h.assertTrue(pages.add(p), "page " + p + " is there twice");
        }
        for (int p = 0; p < dev.endlessheavens.item.Guide.PAGES; p++) {
            h.assertTrue(pages.contains(p) && texts.has("guide.endlessheavens." + p + ".title") && texts.has("guide.endlessheavens." + p + ".text"), "page " + p + " is missing");
            h.assertTrue(MapTests.class.getResource("/assets/endlessheavens/textures/gui/guide/" + p + ".png") != null, "page " + p + " has no picture");
        }
        h.assertTrue(pages.size() == dev.endlessheavens.item.Guide.PAGES && !texts.has("guide.endlessheavens." + pages.size() + ".title"), "a page is in no chapter");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void ringsKeepHeaps(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack ring = ring(RingItem.Rank.BRONZE);
        p.getInventory().setItem(0, ring);
        for (int i = 0; i < 16; i++) RingItem.store(ring, new ItemStack(ModItems.SPIRIT_STONE.get(), 64), 64, false);
        h.assertTrue(RingItem.in(ring).heaps().size() == 1 && RingItem.in(ring).heaps().getFirst().count() == 1024, "not one heap");
        ItemStack more = new ItemStack(ModItems.SPIRIT_STONE.get(), 5);
        h.assertTrue(RingItem.store(ring, more, 5, false) == 0 && more.getCount() == 5, "more than there is room for");
        h.assertTrue(Purse.count(p) == 1024, "the purse does not know the ring: " + Purse.count(p));
        p.getInventory().setItem(1, new ItemStack(ModItems.SPIRIT_STONE.get(), 10));
        h.assertTrue(Purse.take(p, 100) && Purse.count(p) == 934, "paid wrongly: " + Purse.count(p));
        h.assertTrue(RingItem.store(ring, ring(RingItem.Rank.BRONZE), 1, false) == 0 && RingItem.store(ring, new ItemStack(Items.SHULKER_BOX), 1, false) == 0, "a space inside of a space");
        int kinds = 1;
        for (var item : List.of(Items.DIRT, Items.STONE, Items.SAND, Items.GRAVEL, Items.CLAY, Items.COAL, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND)) if (RingItem.store(ring, new ItemStack(item, 3), 3, false) > 0) kinds++;
        h.assertTrue(kinds == 9 && RingItem.in(ring).heaps().size() == 9, "has room for " + kinds);
        // It is saved with everything in it
        var ops = p.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        ItemStack again = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, ring).getOrThrow()).getOrThrow();
        h.assertTrue(ItemStack.isSameItemSameComponents(ring, again) && RingItem.count(p, ModItems.SPIRIT_STONE.get()) == RingItem.in(again).heaps().get(RingItem.in(again).find(new ItemStack(ModItems.SPIRIT_STONE.get()))).count(), "something was lost");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void handsInTheRing(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack ring = ring(RingItem.Rank.SILVER);
        p.getInventory().setItem(0, ring);
        p.getInventory().setItem(9, new ItemStack(Items.DIRT, 64));
        p.getInventory().setItem(10, new ItemStack(Items.DIRT, 30));
        p.getInventory().setItem(11, new ItemStack(Items.APPLE, 7));
        RingMenu m = new RingMenu(1, p.getInventory(), 0);
        p.containerMenu = m;
        m.quickMoveStack(p, 0);
        h.assertTrue(p.getInventory().getItem(9).isEmpty() && RingItem.count(p, Items.DIRT) == 64, "the first stack stayed outside");
        RingMenu.act(p, RingMenu.Act.ALIKE.ordinal(), 0);
        h.assertTrue(RingItem.count(p, Items.DIRT) == 94 && p.getInventory().getItem(11).getCount() == 7, "alike took something else");
        RingMenu.act(p, RingMenu.Act.ALL.ordinal(), 0);
        h.assertTrue(p.getInventory().getItem(11).isEmpty() && p.getInventory().getItem(0) == ring, "all did not take all");
        RingMenu.act(p, RingMenu.Act.TAKE.ordinal(), 0);
        h.assertTrue(m.getCarried().getCount() == 64 && RingItem.count(p, Items.DIRT) == 30, "took " + m.getCarried());
        RingMenu.act(p, RingMenu.Act.ONE.ordinal(), 0);
        RingMenu.act(p, RingMenu.Act.STORE.ordinal(), 0);
        h.assertTrue(m.getCarried().isEmpty() && RingItem.count(p, Items.DIRT) == 94, "nothing may get lost");
        m.clicked(27, 0, net.minecraft.world.inventory.ClickType.PICKUP, p);
        m.clicked(0, 0, net.minecraft.world.inventory.ClickType.SWAP, p);
        h.assertTrue(p.getInventory().getItem(0) == ring && m.getCarried().isEmpty(), "the open ring can be taken away");
        RingMenu.act(p, RingMenu.Act.GATHER.ordinal(), 0);
        ItemStack found = new ItemStack(Items.DIRT, 6), other = new ItemStack(Items.STICK, 6);
        h.assertTrue(RingItem.gather(p, found) && RingItem.count(p, Items.DIRT) == 100 && !RingItem.gather(p, other), "it gathers the wrong things");
        p.containerMenu = p.inventoryMenu;
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void someArraysAreBroken(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        int broken = 0;
        BlockPos one = null;
        for (int i = 0; i < 1000; i++) {
            BlockPos at = new BlockPos(100000 + i * 317, 70, i * 611);
            if (Portals.isBroken(level, at, "capital") || Portals.isBroken(level, at, "sect")) h.fail("capitals and sects look after theirs");
            if (!Portals.isBroken(level, at, "town")) continue;
            broken++;
            one = at;
        }
        h.assertTrue(broken > 120 && broken < 250, broken + " of 1000 are broken");
        Portals.mend(level.getServer(), level.dimension(), one);
        h.assertTrue(!Portals.isBroken(level, one, "town"), "it is still broken");
        ServerPlayer p = player(h);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        BlockPos here = p.blockPosition();
        var near = new Portals.Place(level.dimension(), here.offset(3000, 0, 0), "", null, true);
        var far = new Portals.Place(level.dimension(), here.offset(9000, 0, 0), "", null, true);
        var beyond = new Portals.Place(SpiritWorld.KEY, here, "", null, true);
        h.assertTrue(Portals.inReach(p, Portals.Rank.of("town", Settlement.EARTH), near) && !Portals.inReach(p, Portals.Rank.of("town", Settlement.EARTH), far), "towns");
        h.assertTrue(Portals.inReach(p, Portals.Rank.of("city", Settlement.EARTH), far) && !Portals.inReach(p, Portals.Rank.of("city", Settlement.EARTH), beyond), "cities");
        h.assertTrue(Portals.inReach(p, Portals.Rank.of("capital", Settlement.EARTH), beyond) && Portals.inReach(p, Portals.Rank.of(Quality.HEAVENLY), beyond) && !Portals.inReach(p, Portals.Rank.of(Quality.FLAWED), near), "capitals and own ones");
        done(h, p);
    }

    /** The land follows from the seed. Nothing is loaded for it, and it does not take long. */
    @GameTest(template = ARENA)
    public static void theLandIsDrawn(GameTestHelper h) {
        for (var world : List.of(Level.OVERWORLD, SpiritWorld.KEY)) {
            ServerLevel level = h.getLevel().getServer().getLevel(world);
            Set<Byte> kinds = new HashSet<>();
            if (level == null) continue; // flat test worlds have only one
            long start = System.nanoTime();
            for (int i = 0; i < 4; i++) {
                var land = Terrain.draw(level, WorldMap.WORLDS.indexOf(world), i * 5, -i * 3);
                h.assertTrue(land.kinds().length == Terrain.POINTS * Terrain.POINTS && land.heights().length == land.kinds().length, "wrong size");
                for (byte b : land.kinds()) kinds.add(b);
            }
            long ms = (System.nanoTime() - start) / 4000000;
            EndlessHeavens.LOGGER.info("MAP one square of {} takes {} ms and has {} kinds of land", world.location(), ms, kinds.size());
            h.assertTrue(ms < 1500, "one square takes " + ms + " ms");
        }
        h.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void talismansStepThroughSpace(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        for (int i = 0; i < 9; i++) for (int k = 0; k < 9; k++) h.setBlock(new BlockPos(i, 1, k), Blocks.STONE);
        BlockPos from = h.absolutePos(new BlockPos(1, 2, 1)), to = h.absolutePos(new BlockPos(7, 2, 7));
        p.moveTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5);
        p.getInventory().add(ModItems.SPATIAL_TALISMAN.get().getDefaultInstance());
        var c = dev.endlessheavens.cultivation.CultivationLogic.get(p);
        dev.endlessheavens.cultivation.CultivationLogic.advance(p, dev.endlessheavens.cultivation.Realm.GOLDEN_CORE, 0);
        c.setQi(c.maxQi());
        Atlas atlas = Atlas.get(p.server);
        Atlas.Spot spot = atlas.put(new Atlas.Spot(h.getLevel().dimension(), to, "village", "", 0, "place.endlessheavens.village", null));
        h.assertTrue(atlas.see(p, spot) && !atlas.see(p, spot), "seen twice");
        WorldMap.look(p);
        List<Integer> ways = WorldMap.ways(p);
        h.assertTrue(!ways.isEmpty(), "the talisman knows no way");
        int index = ways.stream().filter(i -> WorldMap.entries(p).get(i).x() == to.getX() && WorldMap.entries(p).get(i).z() == to.getZ()).findFirst().orElse(-1);
        WorldMap.point(p, index, -1);
        h.assertTrue(c.standing.waypoint != null && c.standing.waypoint.pos().equals(to), "nothing is marked");
        float qi = c.qi();
        WorldMap.travel(p, index);
        h.onEachTick(() -> { p.tickCount++; SpatialTravel.tick(p); });
        h.runAfterDelay(90, () -> {
            h.assertTrue(p.blockPosition().distManhattan(to) < 4, "ended up at " + h.relativePos(p.blockPosition()));
            h.assertTrue(c.qi() < qi, "it was free");
            // A saved atlas is the same as before
            var tag = atlas.save(new net.minecraft.nbt.CompoundTag(), p.registryAccess());
            h.assertTrue(tag.getList("spots", 10).stream().anyMatch(t -> ((net.minecraft.nbt.CompoundTag) t).getLong("at") == to.asLong()), "not saved");
            done(h, p);
        });
    }
}
