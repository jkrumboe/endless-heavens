package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.array.ArrayEntity;
import dev.endlessheavens.array.Portals;
import dev.endlessheavens.array.Repairs;
import dev.endlessheavens.client.screen.CultivationScreen;
import dev.endlessheavens.client.screen.MapScreen;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.RingItem;
import dev.endlessheavens.map.Atlas;
import dev.endlessheavens.map.MapNet;
import dev.endlessheavens.map.WorldMap;
import dev.endlessheavens.star.StarSea;
import dev.endlessheavens.world.Site;
import dev.endlessheavens.world.SpiritWorld;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Maps, arrays, rings, and the places that they lead to. Tours: travel_map, travel_helm, travel_looks_a to _c. */
final class TravelRun {
    private static BlockPos array = BlockPos.ZERO, lost;
    private static Atlas.Spot spot;

    private static void log(String what, Object... args) { EndlessHeavens.LOGGER.info("SHOTRUN " + what, args); }
    private static void now(Minecraft mc, java.util.function.Consumer<ServerPlayer> what) {
        var s = mc.getSingleplayerServer();
        s.submit(() -> what.accept(s.getPlayerList().getPlayers().getFirst())).join();
    }
    private static void look(ServerPlayer p, Vec3 from, Vec3 to) {
        p.teleportTo(from.x, from.y, from.z);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, to);
    }
    private static void ready(Minecraft mc) {
        step(60, () -> now(mc, p -> {
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.server.overworld().setDayTime(4000);
            if (!p.level().dimension().equals(Level.OVERWORLD)) p.teleportTo(p.server.overworld(), 0, 150, 0, 0, 0);
            CultivationLogic.get(p).set(Realm.GOLDEN_CORE, 0);
            CultivationLogic.get(p).setQi(1e9F);
        }));
    }

    private static BlockPos find(ServerLevel l, String place) {
        var s = l.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, EndlessHeavens.id(place)));
        var found = l.getChunkSource().getGenerator().findNearestMapStructure(l, HolderSet.direct(s), l.getSharedSpawnPos(), 20, false);
        return found == null ? null : found.getFirst();
    }

    /** Above a place until everything there is loaded. */
    private static void go(Minecraft mc, String place, int wait) {
        step(wait, () -> now(mc, p -> {
            BlockPos at = find(p.serverLevel(), place);
            log("{}{} at {}", at == null ? "PROBLEM: no " : "", place, at);
            if (at != null) p.teleportTo(at.getX(), 150, at.getZ());
        }));
        step(20, () -> now(mc, p -> {
            BlockPos ground = p.serverLevel().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition());
            p.teleportTo(p.getX(), ground.getY() + 1, p.getZ());
            spot = Atlas.here(p);
            log("{}here: {}", spot == null ? "PROBLEM: " : "", spot);
            if (spot != null) { Atlas.get(p.server).see(p, spot); if (spot.array() != null) array = spot.array(); }
        }));
    }

    static void plan(Minecraft mc, String only) {
        ready(mc);
        step(1, () -> { mc.options.hideGui = false; mc.options.fov().set(70); });
        if (only.contains("guide")) guide(mc);
        else if (only.contains("broken")) broken(mc);
        else if (only.contains("people")) people(mc);
        else if (only.contains("book")) book(mc);
        else if (only.contains("map")) map(mc);
        else if (only.contains("helm")) helm(mc);
        else for (String place : only.endsWith("_a") ? List.of("harbour_city", "river_town", "great_city") : only.endsWith("_b") ? List.of("garrison_city", "temple_town", "lake_village") : List.of("garden_city", "hill_village", "town_jade")) looks(mc, place);
    }

    private static void sign(Minecraft mc, String place, String kind, double away, double high, double aim) {
        step(30, () -> now(mc, p -> {
            if (spot == null || !Site.exists(spot.site())) return;
            for (Site.Mark m : Site.get(spot.site()).marks()) if (m.kind().equals(kind)) {
                BlockPos at = spot.at(m), top = p.serverLevel().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
                Vec3 middle = Vec3.atBottomCenterOf(at.atY(spot.centre().getY()));
                Vec3 dir = Vec3.atBottomCenterOf(spot.centre()).subtract(middle).multiply(1, 0, 1);
                dir = dir.length() < 2 ? new Vec3(0.5, 0, 1).normalize() : dir.normalize();
                look(p, middle.add(dir.scale(away)).add(0, high, 0), middle.add(0, aim, 0));
                log("{} of {} at {}, top {}", kind, place, at, top.getY());
                return;
            }
            log("{} has no {}", place, kind);
        }));
        step(4, () -> shot(mc, place + "_" + kind));
    }

    private static void looks(Minecraft mc, String place) {
        go(mc, place, 160);
        step(1, () -> mc.options.hideGui = true);
        step(60, () -> now(mc, p -> { Vec3 c = Vec3.atCenterOf(spot.centre()); int r = Site.get(spot.site()).width() / 2; look(p, c.add(r * 0.75, r * 0.62 + 12, r * 0.95), c.add(0, 0, r * 0.1)); }));
        step(5, () -> shot(mc, place + "_0above"));
        sign(mc, place, "statue", 13, 5, 5);
        sign(mc, place, "market", 9, 3.5, 1);
        for (String kind : new String[] {"harbour", "barracks", "garden", "temple", "auction", "treasury"}) sign(mc, place, kind, 24, 13, 3);
    }

    private static void map(Minecraft mc) {
        go(mc, "town", 160);
        step(5, () -> now(mc, p -> {
            p.getInventory().clearContent();
            Portals.mend(p.server, Level.OVERWORLD, array);
            look(p, array.getCenter().add(0, 0, 0), array.getCenter().add(4, 1, 0));
            WorldMap.look(p);
        }));
        step(80, () -> { });
        step(3, () -> shot(mc, "m01_look"));
        step(2, () -> { if (mc.screen instanceof MapScreen s) s.show(0, spot.centre().getX(), spot.centre().getZ(), 1.6); });
        step(40, () -> { });
        step(3, () -> shot(mc, "m02_town"));
        step(5, () -> { if (mc.screen instanceof MapScreen s) s.show(-1, 0, 0, 0); });
        step(30, () -> { });
        step(3, () -> shot(mc, "m03_worlds"));
        for (int i = 0; i < 12; i++) step(20, () -> now(mc, p -> { if (p.serverLevel().getBlockEntity(array) instanceof ArrayEntity a) Portals.choices(p, a); })); // the far ones take a while
        step(20, () -> now(mc, p -> {
            p.getInventory().add(ModItems.SPATIAL_TALISMAN.get().getDefaultInstance());
            p.getInventory().add(new ItemStack(ModItems.SPIRIT_STONE.get(), 64));
            if (p.serverLevel().getBlockEntity(array) instanceof ArrayEntity a) WorldMap.atArray(p, a);
            log("{} ways of {} places", WorldMap.ways(p).size(), WorldMap.entries(p).size());
            for (MapNet.Entry e : WorldMap.entries(p)) log("  {} {} {} {} price {} flags {} {}", e.world(), e.kind(), e.name().getString(), e.x() + "/" + e.z(), e.price(), e.flags(), e.note().getString());
        }));
        step(100, () -> { });
        step(3, () -> shot(mc, "m04_array"));
        step(20, () -> { if (mc.screen instanceof MapScreen s) { var l = s.entries(); for (int i = 0; i < l.size(); i++) if (l.get(i).price() > 0) { s.select(i, -1); break; } } });
        step(3, () -> shot(mc, "m05_array_choice"));
        step(20, () -> { if (mc.screen instanceof MapScreen s) { var l = s.entries(); for (int i = 0; i < l.size(); i++) if (l.get(i).is(WorldMap.BROKEN)) { s.select(i, -1); break; } } });
        step(3, () -> shot(mc, "m06_broken_choice"));
        // Away, and back with the talisman
        step(130, () -> { mc.setScreen(null); now(mc, p -> { int i = WorldMap.way(p, "", Level.OVERWORLD); if (i < 0) log("PROBLEM: no way"); else WorldMap.travel(p, i); }); });
        for (int i = 0; i < 10; i++) step(20, () -> { });
        step(5, () -> now(mc, p -> log("{}travelled, now {} blocks away", p.blockPosition().closerThan(array, 40) ? "PROBLEM: not " : "", (int) Math.sqrt(p.blockPosition().distSqr(array)))));
        step(3, () -> shot(mc, "m07_arrived"));
        step(20, () -> now(mc, p -> { p.teleportTo(array.getX() + 700, 180, array.getZ() + 200); WorldMap.look(p); }));
        step(60, () -> { if (mc.screen instanceof MapScreen s) { var l = s.entries(); for (int i = 0; i < l.size(); i++) if (l.get(i).x() == spot.centre().getX() && l.get(i).z() == spot.centre().getZ()) { s.show(0, l.get(i).x(), l.get(i).z(), 2.4); s.select(i, 1); } } });
        step(3, () -> shot(mc, "m08_talisman"));
        step(10, () -> { mc.setScreen(null); now(mc, p -> {
            var l = WorldMap.entries(p);
            for (int i = 0; i < l.size(); i++) if (l.get(i).x() == spot.centre().getX() && l.get(i).z() == spot.centre().getZ()) { WorldMap.point(p, i, 1); WorldMap.look(p); WorldMap.step(p, i, 1); }
        }); });
        step(20, () -> mc.setScreen(null));
        step(4, () -> shot(mc, "m09_casting"));
        step(90, () -> { });
        step(5, () -> now(mc, p -> log("{}stepped to the sign, {} blocks from the array", p.blockPosition().closerThan(array, 160) ? "" : "PROBLEM: not ", (int) Math.sqrt(p.blockPosition().distSqr(array)))));
        step(3, () -> shot(mc, "m10_stepped"));
        // Somebody broke it
        step(120, () -> now(mc, p -> {
            var l = p.serverLevel();
            List<Portals.Place> all = Portals.brokenAround(p, array);
            log("{} broken around here", all.size());
            if (all.isEmpty()) return;
            lost = all.getFirst().pos();
            p.teleportTo(lost.getX() + 5, lost.getY() + 4, lost.getZ() + 5);
        }));
        step(20, () -> now(mc, p -> { if (lost != null) look(p, lost.getCenter().add(4, 3.5, 4), lost.getCenter()); }));
        step(3, () -> { mc.options.hideGui = true; shot(mc, "m11_broken"); });
        step(10, () -> { mc.options.hideGui = false; now(mc, p -> { if (lost != null && p.serverLevel().getBlockEntity(lost) instanceof ArrayEntity a) Repairs.show(p, a); }); });
        step(3, () -> shot(mc, "m12_broken_talk"));
        step(100, () -> { mc.setScreen(null); now(mc, p -> p.teleportTo(array.getX() + 4.5, array.getY() + 1, array.getZ() + 4.5)); });
        step(80, () -> { });
        step(20, () -> now(mc, p -> {
            var all = p.serverLevel().getEntitiesOfClass(dev.endlessheavens.entity.Citizen.class, p.getBoundingBox().inflate(30), c -> c.getTags().contains(Repairs.MASTER));
            log("{}{} array masters", all.isEmpty() ? "PROBLEM: " : "", all.size());
            if (all.isEmpty()) return;
            look(p, all.getFirst().position().add(2, 0.6, 2), all.getFirst().getEyePosition());
            p.interactOn(all.getFirst(), InteractionHand.MAIN_HAND);
        }));
        step(3, () -> shot(mc, "m13_master"));
        step(10, () -> mc.setScreen(null));
        step(3, () -> shot(mc, "m14_master_near"));
        // Rings
        step(20, () -> now(mc, p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            ItemStack ring = ModItems.RINGS.get(RingItem.Rank.JADE).get().getDefaultInstance();
            for (int i = 0; i < 40; i++) RingItem.store(ring, new ItemStack(ModItems.SPIRIT_STONE.get(), 64), 64, false);
            for (var item : List.of(Items.OAK_LOG, Items.COBBLESTONE, Items.DIAMOND, Items.EMERALD, Items.BREAD, Items.IRON_INGOT, Items.GOLD_INGOT, Items.ARROW, ModItems.VOID_SHARD.get(), ModItems.BEAST_CORE.get(), ModItems.SPATIAL_STONE.get()))
                for (int i = 0; i < 3 + item.toString().length() % 9; i++) RingItem.store(ring, new ItemStack(item, 61), 61, false);
            p.getInventory().setItem(0, ring);
            int slot = 1;
            for (var r : RingItem.Rank.values()) p.getInventory().setItem(slot++, ModItems.RINGS.get(r).get().getDefaultInstance());
            p.getInventory().setItem(slot++, ModItems.SPATIAL_STONE.get().getDefaultInstance());
            p.getInventory().setItem(slot, ModItems.SPATIAL_TALISMAN.get().getDefaultInstance());
            p.getInventory().setItem(12, new ItemStack(Items.COBBLESTONE, 64));
            p.getInventory().setItem(13, new ItemStack(Items.APPLE, 12));
            p.getInventory().selected = 0;
            ring.use(p.level(), p, InteractionHand.MAIN_HAND);
        }));
        step(10, () -> { });
        step(3, () -> shot(mc, "r1_ring"));
        step(10, () -> { mc.getLanguageManager().setSelected("de_de"); mc.reloadResourcePacks(); });
        step(200, () -> { });
        step(3, () -> shot(mc, "r2_ring_de"));
        step(20, () -> { mc.setScreen(null); now(mc, p -> { if (p.serverLevel().getBlockEntity(array) instanceof ArrayEntity a) { look(p, array.getCenter(), array.getCenter().add(3, 1, 0)); WorldMap.atArray(p, a); } }); });
        step(60, () -> { });
        step(3, () -> shot(mc, "m15_array_de"));
    }

    /** The guide itself, in both languages. */
    private static void book(Minecraft mc) {
        for (String lang : new String[] {"en_us", "de_de"}) {
            step(lang.equals("de_de") ? 200 : 20, () -> { mc.options.hideGui = false; mc.setScreen(null); if (!lang.equals(mc.getLanguageManager().getSelected())) { mc.getLanguageManager().setSelected(lang); mc.reloadResourcePacks(); } });
            step(100, () -> { });
            for (int page : new int[] {-1, 63, 67, 68, 72, 69, 65, 26}) {
                step(8, () -> { var s = CultivationScreen.openGuide(); mc.setScreen(s); s.guidePage(page); });
                step(3, () -> shot(mc, "g" + (page < 0 ? "00" : page) + "_" + lang));
            }
        }
        step(8, () -> mc.setScreen(null));
    }

    // --- Scenes for the pictures in the guide, in front of the statue of a great city ---

    private static boolean nameless;
    private static void noNames() {
        if (!nameless) net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderNameTagEvent e) -> e.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE));
        nameless = true;
    }

    private static BlockPos stage;
    private static int side;

    private static void scene(Minecraft mc, String name, double x, double y, double z, double tx, double ty, double tz, int wait, java.util.function.Consumer<ServerPlayer> build) {
        step(wait, () -> now(mc, p -> {
            var l = p.serverLevel();
            for (int i = -6; i <= 6; i++) for (int j = 0; j <= 5; j++) for (int k = -6; k <= 9; k++) l.setBlock(stage.offset(i * side, j, k * side), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            l.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new net.minecraft.world.phys.AABB(stage).inflate(16), e -> e != p).forEach(net.minecraft.world.entity.Entity::discard);
            build.accept(p);
            Vec3 o = Vec3.atBottomCenterOf(stage);
            look(p, o.add(x * side, y, z * side), o.add(tx * side, ty, tz * side));
        }));
        step(8, () -> now(mc, p -> { Vec3 o = Vec3.atBottomCenterOf(stage); look(p, o.add(x * side, y, z * side), o.add(tx * side, ty, tz * side)); }));
        step(4, () -> shot(mc, name));
    }
    private static void put(ServerPlayer p, int x, int y, int z, String block) {
        var b = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(EndlessHeavens.id(block));
        if (b == net.minecraft.world.level.block.Blocks.AIR) log("PROBLEM: no block {}", block);
        var state = b.defaultBlockState();
        var facing = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
        if (state.hasProperty(facing)) state = state.setValue(facing, side > 0 ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.NORTH);
        p.serverLevel().setBlockAndUpdate(stage.offset(x * side, y, z * side), state);
    }
    private static void beast(ServerPlayer p, dev.endlessheavens.entity.SpiritBeast.Kind kind, double x, double z, float turn) {
        var b = EndlessHeavens.BEASTS.get(kind).get().create(p.serverLevel());
        b.setNoAi(true);
        b.moveTo(stage.getX() + 0.5 + x * side, stage.getY(), stage.getZ() + 0.5 + z * side, turn + (side > 0 ? 0 : 180), 0);
        b.setYHeadRot(b.getYRot());
        b.setYBodyRot(b.getYRot());
        p.serverLevel().addFreshEntity(b);
    }

    private static void guide(Minecraft mc) {
        go(mc, "great_city", 200);
        step(10, () -> now(mc, p -> {
            side = spot.turned() == 0 ? 1 : -1;
            stage = spot.centre().offset(0, 0, 17 * side);
            noNames();
            log("stage {} turned {}", stage, spot.turned());
            mc.options.hideGui = true;
        }));
        step(1, () -> mc.options.fov().set(55));
        scene(mc, "z68_statue", 9, 5, 11, 0, 5, -16, 60, p -> { });
        scene(mc, "z21_crafts", 0, 2.6, 4.6, 0, 0.7, -1, 60, p -> { put(p, -3, 0, -1, "alchemy_cauldron"); put(p, 0, 0, -1, "spirit_forge"); put(p, 3, 0, -1, "array_table"); });
        scene(mc, "z19_cauldron", 1.2, 1.9, 2.6, 0, 0.6, -0.5, 60, p -> { put(p, 0, 0, -1, "alchemy_cauldron"); put(p, -3, 0, -3, "herb_cabinet"); put(p, 2, 0, -3, "wine_jars"); });
        scene(mc, "z20_forge", -1.4, 1.9, 2.8, 0, 0.6, -0.5, 60, p -> { put(p, 0, 0, -1, "spirit_forge"); put(p, 3, 0, -3, "weapon_rack"); put(p, -3, 0, -3, "weapon_rack"); });
        scene(mc, "z24_arrays", 0.8, 2.3, 2, 0, 0.7, -0.6, 60, p -> put(p, 0, 0, -1, "array_table"));
        scene(mc, "z40_music", 0, 1.9, 5.4, 0, 1, -1, 60, p -> { put(p, -3, 0, -1, "war_drum"); put(p, 0, 0, -1, "bronze_bell"); put(p, 3, 0, -1, "bronze_gong"); });
        scene(mc, "z25_chests", 0, 2, 4.4, 0, 0.4, -1, 60, p -> { String[] c = {"lacquer_chest", "iron_chest", "bronze_chest", "jade_chest"}; for (int i = 0; i < 4; i++) put(p, -3 + i * 2, 0, -1, c[i]); });
        scene(mc, "z52_bath", 1.8, 2.4, 2.4, 0, 0.4, -1, 60, p -> { put(p, 0, 0, -1, "bath_tub"); put(p, -2, 0, -3, "folding_screen"); put(p, 2, 0, -3, "herb_cabinet"); });
        scene(mc, "z06_testing", 2.2, 1.9, 4, 0, 1.2, -1, 60, p -> { put(p, 0, 0, -1, "testing_stone"); });
        scene(mc, "z53_stones", 0, 2, 4, 0, 0.4, -1, 60, p -> { put(p, -2, 0, -1, "spirit_stone_heap"); put(p, 0, 0, -1, "vein_stone"); put(p, 2, 0, -1, "radiant_spirit_stone_heap"); });
        scene(mc, "z15_beasts", 0, 2.4, 6.4, 0, 1, -2, 60, p -> { beast(p, dev.endlessheavens.entity.SpiritBeast.Kind.MIST_TIGER, -3.6, -1.6, 20); beast(p, dev.endlessheavens.entity.SpiritBeast.Kind.QILIN, 0, -2.4, 0); beast(p, dev.endlessheavens.entity.SpiritBeast.Kind.STAR_DEER, 3.6, -1.6, -20); });
        scene(mc, "z50_friend", 1.5, 1.9, 4, 0, 1, -1, 60, p -> { beast(p, dev.endlessheavens.entity.SpiritBeast.Kind.CLOUD_CRANE, -1.6, -1.4, 10); beast(p, dev.endlessheavens.entity.SpiritBeast.Kind.SPIRIT_FOX, 1.2, -1.2, -10); });
        scene(mc, "z65_divine", 1, 3, 9, 0, 1.6, -2, 60, p -> { beast(p, dev.endlessheavens.entity.SpiritBeast.Kind.WHITE_TIGER, 0, -3, 0); });
        scene(mc, "z32_goods", 0, 2.1, 3.6, 0, 0.9, -1, 60, p -> { for (int i = 0; i < 5; i++) put(p, -4 + i * 2, 0, -1, "treasure_pedestal"); });
        // The person
        for (int i = 0; i < 4; i++) {
            Realm r = new Realm[] {Realm.QI_AWAKENING, Realm.QI_TRANSFORMATION, Realm.GOLDEN_CORE, Realm.NASCENT_SOUL}[i];
            int k = i;
            scene(mc, "z_person_" + i, 0, 0, -1, 0, 1.4, 6, 20, p -> {
                p.setGameMode(GameType.SURVIVAL);
                CultivationLogic.get(p).set(r, 1);
                CultivationLogic.get(p).setQi(1e9F);
            });
            step(70, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); now(mc, p -> { if (k < 2) CultivationLogic.toggleMeditation(p); else dev.endlessheavens.cultivation.Presence.set(p, dev.endlessheavens.cultivation.Presence.Mode.SHOWN, false); }); });
            step(4, () -> shot(mc, "z_person_" + k));
            step(10, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); now(mc, p -> { CultivationLogic.standUp(p); p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities(); }); });
        }
    }

    private static void person(ServerPlayer p, String look, double x, double z, float turn) {
        var c = dev.endlessheavens.entity.Citizen.actor(p.serverLevel(), look, net.minecraft.network.chat.Component.empty(), stage, dev.endlessheavens.entity.Citizen.Errand.KEEPER, null);
        c.setNoAi(true);
        c.moveTo(stage.getX() + 0.5 + x * side, stage.getY(), stage.getZ() + 0.5 + z * side, turn + (side > 0 ? 0 : 180), 0);
        c.setYHeadRot(c.getYRot());
        c.setYBodyRot(c.getYRot());
    }
    private static void row(ServerPlayer p, double gap, String... looks) {
        for (int i = 0; i < looks.length; i++) { double x = (i - (looks.length - 1) / 2.0) * gap; person(p, looks[i], x, -1.4 + 0.12 * x * x / gap, (float) (x * 6)); }
    }

    private static void people(Minecraft mc) {
        go(mc, "great_city", 200);
        step(10, () -> now(mc, p -> {
            side = spot.turned() == 0 ? 1 : -1;
            stage = spot.centre().offset(0, 0, 17 * side);
            noNames();
            mc.options.hideGui = true;
        }));
        step(1, () -> mc.options.fov().set(55));
        scene(mc, "y12_family", 0, 1.7, 3, 0, 1.1, -1.4, 80, p -> row(p, 1.3, "family_smith", "family_farmer_woman", "family_sweeper"));
        scene(mc, "y13_story", 0, 1.7, 2.8, 0, 1.2, -1.4, 40, p -> row(p, 1.6, "fortune_teller_woman", "herald"));
        scene(mc, "y14_foes", 0, 1.7, 2.8, 0, 1.2, -1.4, 40, p -> row(p, 1.5, "challenger", "court_agent", "bandit_chief"));
        scene(mc, "y17_ranks", 0, 1.7, 4, 0, 1.1, -1.4, 40, p -> row(p, 1.4, "disciple_1", "azure_cloud", "azure_cloud_elder", "azure_cloud_master"));
        scene(mc, "y28_board", 1, 1.8, 3.4, 0, 1, -1, 40, p -> { put(p, 0, 0, -2, "notice_board"); person(p, "citizen_woman_3", 1.9, -1, 40); person(p, "citizen_4", -1.9, -1.2, -30); });
        scene(mc, "y30_rival", 0, 1.7, 2.6, 0, 1.2, -1.4, 40, p -> row(p, 1.5, "house_guard", "jin_heir_woman", "house_guard"));
        scene(mc, "y38_above", 0, 1.2, 3, 0, 1.5, -1.4, 40, p -> row(p, 1.6, "heaven_guard", "city_lord", "heaven_guard"));
        scene(mc, "y42_heads", 0, 1.7, 5, 0, 1.1, -1.4, 40, p -> row(p, 1.3, "du_patriarch", "guan_patriarch", "jin_patriarch", "lu_patriarch", "shen_patriarch", "ye_patriarch"));
        scene(mc, "y43_heirs", 0, 1.7, 5, 0, 1.1, -1.4, 40, p -> row(p, 1.3, "du_heir", "guan_heir", "jin_heir_woman", "lu_heir", "shen_heir_woman", "ye_heir"));
        scene(mc, "y54_master", 0.6, 1.6, 2.8, 0, 0.9, -1.4, 40, p -> { person(p, "beggar", 0, -1.2, 10); put(p, 1, 0, -2, "wine_jars"); put(p, -2, 0, -2, "low_table"); });
        scene(mc, "y56_demon", 0, 1.2, 2.6, 0, 1.4, -1.4, 40, p -> row(p, 2.2, "thousand_shadows", "thousand_shadows_master", "thousand_shadows"));
        scene(mc, "y57_exam", 0, 1.8, 3.6, 0, 1, -1.4, 40, p -> { person(p, "elder", 0, -2.6, 0); person(p, "family_scribe", -2, -2.6, -15); person(p, "family_smith", 2, -2.6, 15); for (int i = -1; i <= 1; i++) put(p, i * 2, 0, -2, "writing_desk"); });
        scene(mc, "y49_caravan", -2, 1.9, 4.4, 0, 1, -1.4, 40, p -> {
            for (int i = 0; i < 2; i++) {
                var m = net.minecraft.world.entity.EntityType.MULE.create(p.serverLevel());
                m.setNoAi(true);
                m.setChest(true);
                m.moveTo(stage.getX() + 0.5 + (0.4 + i * 2.6) * side, stage.getY(), stage.getZ() + 0.5 - 1.6 * side, side > 0 ? 70 : 250, 0);
                m.setYHeadRot(m.getYRot());
                m.setYBodyRot(m.getYRot());
                p.serverLevel().addFreshEntity(m);
            }
            person(p, "family_merchant", -1.6, -1, -10);
            person(p, "city_guard", 1.8, 0.2, 30);
        });
        scene(mc, "y51_tide", 0, 1.4, 5.4, 0, 1, -2, 40, p -> { var k = dev.endlessheavens.entity.SpiritBeast.Kind.values(); beast(p, dev.endlessheavens.entity.SpiritBeast.Kind.IRONBACK_BOAR, -2.4, -0.6, 0); beast(p, dev.endlessheavens.entity.SpiritBeast.Kind.MIST_TIGER, 0.4, -1.6, 0); beast(p, dev.endlessheavens.entity.SpiritBeast.Kind.IRONBACK_BOAR, 3, -1, 0); beast(p, dev.endlessheavens.entity.SpiritBeast.Kind.MIST_TIGER, -4, -3, 0); beast(p, dev.endlessheavens.entity.SpiritBeast.Kind.SPIRIT_FOX, 1.8, 0.6, 0); });
        scene(mc, "y55_intent", 0, 1.6, 5.5, 0, 1.8, -1.4, 40, p -> { put(p, -3, 0, -1, "great_moon_saber"); put(p, 0, 0, -1, "great_dawn_sword"); put(p, 3, 0, -1, "great_shadow_fang"); });
        step(20, () -> { mc.options.hideGui = false; now(mc, p -> CultivationLogic.get(p).set(Realm.QI_TRANSFORMATION, 1)); mc.setScreen(CultivationScreen.open(1)); });
        step(4, () -> shot(mc, "y05_meridians"));
        step(20, () -> now(mc, p -> {
            var c = CultivationLogic.get(p);
            for (var m : dev.endlessheavens.cultivation.Meridian.ALL) if (m.ordinal() < 9) c.setMeridian(m, 1 + m.ordinal() % 2);
        }));
        step(30, () -> { if (mc.screen instanceof CultivationScreen s) s.select(dev.endlessheavens.cultivation.Meridian.LEFT_ARM); });
        step(4, () -> shot(mc, "y05_open"));
        step(4, () -> mc.setScreen(null));
    }

    /** Looks for an array that is broken, sees what a player sees there, asks a master and has it mended. */
    private static void broken(Minecraft mc) {
        step(1, () -> dev.endlessheavens.Config.BROKEN_ARRAYS.set(100)); // so that there is one for certain
        go(mc, "river_town", 160);
        step(5, () -> now(mc, p -> { if (spot != null && spot.array() != null && Portals.isBroken(p.serverLevel(), spot.array(), spot.kind())) lost = spot.array(); }));
        step(120, () -> now(mc, p -> { if (lost == null) log("PROBLEM: nothing is broken"); else look(p, lost.getCenter().add(4, 3.5, 4), lost.getCenter()); }));
        step(3, () -> { mc.options.hideGui = true; noNames(); shot(mc, "m11_broken"); });
        step(10, () -> { mc.options.hideGui = false; now(mc, p -> { p.getInventory().add(new ItemStack(ModItems.VOID_SHARD.get(), 8)); p.getInventory().add(new ItemStack(ModItems.SPIRIT_STONE.get(), 64)); if (p.serverLevel().getBlockEntity(lost) instanceof ArrayEntity a) Repairs.show(p, a); }); });
        step(3, () -> shot(mc, "m12_broken_talk"));
        step(10, () -> { mc.setScreen(null); now(mc, WorldMap::look); });
        step(60, () -> { if (mc.screen instanceof MapScreen s) { var l = s.entries(); for (int i = 0; i < l.size(); i++) if (l.get(i).is(WorldMap.BROKEN)) { s.select(i, -1); break; } } });
        step(3, () -> shot(mc, "m06_broken_choice"));
        step(10, () -> { mc.setScreen(null); now(mc, p -> {
            var c = dev.endlessheavens.entity.Citizen.actor(p.serverLevel(), "family_scribe", net.minecraft.network.chat.Component.translatable("role.endlessheavens.array_master"), p.blockPosition(), dev.endlessheavens.entity.Citizen.Errand.KEEPER, null);
            dev.endlessheavens.sect.Dialogue.open(p, c, c.getName(), Repairs.talk(p, c));
        }); });
        step(5, () -> { });
        step(3, () -> shot(mc, "m13_master_order"));
        step(20, () -> { mc.setScreen(null); now(mc, p -> { dev.endlessheavens.Config.BROKEN_ARRAYS.set(20); Portals.mend(p.server, Level.OVERWORLD, lost); log("{}", Portals.isBroken(p.serverLevel(), lost, spot.kind()) ? "PROBLEM: still broken" : "mended"); }); });
        step(40, () -> { mc.options.hideGui = true; });
        step(3, () -> shot(mc, "m16_mended"));
        step(20, () -> { mc.options.hideGui = false; now(mc, p -> { if (p.serverLevel().getBlockEntity(lost) instanceof ArrayEntity a) WorldMap.atArray(p, a); }); });
        step(100, () -> { });
        step(3, () -> { if (mc.screen instanceof MapScreen s) s.show(0, lost.getX(), lost.getZ(), 0.16); });
        step(100, () -> { });
        step(3, () -> shot(mc, "m17_ways"));
    }

    private static void helm(Minecraft mc) {
        step(120, () -> now(mc, p -> {
            Cultivation c = CultivationLogic.get(p);
            c.set(Realm.SAINT, 0);
            ServerLevel l = p.server.getLevel(SpiritWorld.KEY);
            BlockPos dock = StarSea.spiritDock(l);
            p.teleportTo(l, dock.getX() + 0.5, dock.getY() + 1, dock.getZ() + 2.5, 0, 0);
            p.getInventory().clearContent();
            p.getInventory().add(new ItemStack(ModItems.SPIRIT_STONE.get(), 64));
        }));
        step(20, () -> now(mc, StarSea::helm));
        step(60, () -> { });
        step(3, () -> shot(mc, "h1_spirit_helm"));
        step(100, () -> { mc.setScreen(null); now(mc, p -> {
            ServerLevel l = p.server.getLevel(StarSea.KEY);
            BlockPos dock = StarSea.map(l).star(0, 0).dock();
            p.teleportTo(l, dock.getX() + 0.5, dock.getY() + 1, dock.getZ() + 2.5, 0, 0);
        }); });
        step(20, () -> now(mc, StarSea::helm));
        step(60, () -> { });
        step(3, () -> shot(mc, "h2_star_helm"));
        step(20, () -> { if (mc.screen instanceof MapScreen s) { var l = s.entries(); for (int i = 0; i < l.size(); i++) if (l.get(i).world() == 2 && l.get(i).price() > 0) { s.select(i, -1); break; } } });
        step(3, () -> shot(mc, "h3_star_choice"));
        step(30, () -> { if (mc.screen instanceof MapScreen s) s.show(-1, 0, 0, 0); });
        step(3, () -> shot(mc, "h4_worlds"));
        step(10, () -> { mc.setScreen(null); now(mc, p -> { StarSea.helm(p); WorldMap.travel(p, WorldMap.way(p, "", StarSea.KEY)); }); });
        step(200, () -> { });
        step(5, () -> now(mc, p -> log("{}on board", p.isPassenger() ? "" : "PROBLEM: not ")));
        step(3, () -> shot(mc, "h5_ship"));
    }
}
