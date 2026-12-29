package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.*;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.SkyDragon;
import dev.endlessheavens.world.SpiritWorld;
import dev.endlessheavens.entity.SectMember;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Flies to every region and building of the Jianghu and takes pictures. */
final class WorldTour {
    private static final String[] REGIONS = {"cloud_pillars", "bamboo_sea", "plum_valley", "jade_lakes", "ashen_wasteland", "blood_marsh"};
    private static final String[] PLACES = {"shrine", "tomb", "bandit_fort", "village", "village_jade", "village_fort", "village_marsh", "town", "town_jade", "town_azure", "town_fort", "town_marsh", "great_city", "great_city_jade", "great_city_azure", "great_city_fort", "lake_village", "hill_village", "river_town", "temple_town", "harbour_city", "garrison_city", "garden_city", "imperial_capital", "giant_sword", "azure_cloud", "thousand_shadows", "crimson_moon", "iron_mountain", "hundred_herbs", "sealed_gate"};
    private static BlockPos target = BlockPos.ZERO;

    static void plan(Minecraft mc) {
        String only = System.getProperty("endlessheavens.only", "");
        step(20, () -> server(mc, p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.serverLevel().setDayTime(4000);
            EndlessHeavens.LOGGER.info("SHOTRUN spawn={} biome={}", p.serverLevel().getSharedSpawnPos(), p.serverLevel().getBiome(p.blockPosition()).getRegisteredName());
        }));
        if (only.contains("homes")) {
            step(5, () -> mc.getSingleplayerServer().submit(() -> homes(mc.getSingleplayerServer().getLevel(SpiritWorld.KEY))).join());
            if (!only.contains("sky")) step(5, () -> mc.getSingleplayerServer().submit(() -> homes(mc.getSingleplayerServer().overworld())).join());
            return;
        }
        if (only.contains("find")) { // only measures how far away everything is
            step(400, () -> server(mc, p -> find(p.serverLevel(), PLACES)));
            step(400, () -> server(mc, p -> find(p.server.getLevel(SpiritWorld.KEY), SPIRIT_PLACES)));
            return;
        }
        regions(mc, only, REGIONS);
        places(mc, only, PLACES);
        if (!"spirit".matches(only + ".*") && !only.contains("spirit")) return;
        step(160, () -> server(mc, p -> {
            p.setGameMode(GameType.CREATIVE);
            CultivationLogic.advance(p, Realm.GOLDEN_CORE, 2);
            SpiritWorld.ascend(p);
        }));
        step(5, () -> shot(mc, "s_arrival"));
        step(60, () -> server(mc, p -> { p.setGameMode(GameType.SPECTATOR); look(p, p.position().add(-26, 16, 30), p.position()); }));
        step(5, () -> shot(mc, "s_gate"));
        step(20, () -> server(mc, p -> p.serverLevel().getEntitiesOfClass(SkyDragon.class, p.getBoundingBox().inflate(150)).stream().findFirst().ifPresent(d -> look(p, d.position().add(16, 5, 16), d.position()))));
        step(5, () -> shot(mc, "s_dragon"));
        String part = only.replaceFirst("\\(?spirit_?", "").replace(")", ""); // "spirit_sky_city" shows only the city
        if (part.isEmpty()) regions(mc, "", SPIRIT_REGIONS);
        places(mc, part.isEmpty() ? "" : "(" + part + ")", SPIRIT_PLACES);
    }

    private static final String[] SPIRIT_REGIONS = {"heavenly_plains", "maple_sea", "star_forest", "thunder_peaks"}, SPIRIT_PLACES = {"sky_city", "sky_capital", "nine_heavens", "sky_market", "sky_market_gold", "fallen_palace"};

    /** How long births have to look for a home, from the same places every time. */
    private static void homes(ServerLevel level) {
        var random = net.minecraft.util.RandomSource.create(5);
        for (int i = 0; i < 4; i++) {
            BlockPos from = new BlockPos(random.nextInt(4800) - 2400, 0, random.nextInt(4800) - 2400);
            for (String kind : new String[] {"village", "town", "city", "capital"}) {
                long start = System.nanoTime();
                var found = dev.endlessheavens.world.Settlement.find(level, from, 4, List.of(kind));
                EndlessHeavens.LOGGER.info("SHOTRUN home {} {} {}: {} | {} ms", level.dimension().location().getPath(), i, kind, found == null ? "none" : found.chunk(), (System.nanoTime() - start) / 1000000);
            }
            for (int radius : new int[] {10, 20}) {
                long start = System.nanoTime();
                var found = dev.endlessheavens.world.Settlement.find(level, from, radius, List.of("village", "town", "city", "capital"));
                EndlessHeavens.LOGGER.info("SHOTRUN home {} {} within {}: {} | {} ms", level.dimension().location().getPath(), i, radius, found == null ? "none" : found.chunk(), (System.nanoTime() - start) / 1000000);
            }
        }
    }

    private static void find(ServerLevel level, String[] places) {
        BlockPos spawn = level.getServer().overworld().getSharedSpawnPos();
        for (String place : places) {
            long start = System.nanoTime();
            var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, EndlessHeavens.id(place)));
            var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), spawn, 10, false);
            EndlessHeavens.LOGGER.info("SHOTRUN find {}: {} blocks away, {} ms", place, found == null ? "NOWHERE" : (int) Math.sqrt(found.getFirst().distSqr(spawn.atY(found.getFirst().getY()))), (System.nanoTime() - start) / 1000000);
        }
    }

    /** Stands in front of the teleportation array that belongs to a city or a sect. */
    private static void portal(Minecraft mc, String place) {
        step(40, () -> server(mc, p -> {
            BlockPos found = null;
            for (var chunk : net.minecraft.world.level.ChunkPos.rangeClosed(new net.minecraft.world.level.ChunkPos(target), 11).toList())
                for (var e : p.serverLevel().getChunk(chunk.x, chunk.z).getBlockEntities().values()) if (e instanceof dev.endlessheavens.array.ArrayEntity a && a.isPublicProperty()) found = e.getBlockPos();
            if (found == null) EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: no teleportation array in {}", place);
            else look(p, found.getCenter().add(1.5, 6.5, 3.5), found.getCenter());
        }));
        step(5, () -> shot(mc, "p_" + place + "_portal"));
    }

    /** The seats of the families: the gate, the yard, the hall, and whoever lives there. */
    private static void manors(Minecraft mc, String place) {
        java.util.List<dev.endlessheavens.clan.ClanSeat> seats = new java.util.ArrayList<>();
        for (int i = 0; i < (place.endsWith("capital") ? 2 : 1); i++) {
            int n = i;
            step(130, () -> server(mc, p -> {
                if (n == 0) for (var chunk : net.minecraft.world.level.ChunkPos.rangeClosed(new net.minecraft.world.level.ChunkPos(target), 13).toList())
                    for (var e : p.serverLevel().getChunk(chunk.x, chunk.z).getBlockEntities().values()) if (e instanceof dev.endlessheavens.clan.ClanSeat c) seats.add(c);
                if (n == 0) EndlessHeavens.LOGGER.info("SHOTRUN {}manors in {}: {}", seats.isEmpty() ? "PROBLEM: " : "", place, seats.stream().map(s -> s.getBlockPos().toShortString()).toList());
                if (seats.size() <= n) return;
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                look(p, seats.get(n).at(0, 2, 5).getCenter(), seats.get(n).getBlockPos().getCenter());
            }));
            step(5, () -> server(mc, p -> {
                if (seats.size() <= n) return;
                p.setGameMode(GameType.SPECTATOR);
                var seat = seats.get(n);
                int[] b = seat.bounds();
                var home = p.serverLevel().getEntitiesOfClass(dev.endlessheavens.clan.ClanMember.class, net.minecraft.world.phys.AABB.encapsulatingFullBlocks(seat.at(b[0], b[2], b[4]), seat.at(b[1], b[3], b[5])));
                EndlessHeavens.LOGGER.info("SHOTRUN manor of {} in {}: {} people {}", seat.clan(), place, home.size(), home.stream().map(m -> m.role() + "@" + m.blockPosition().toShortString()).toList());
            }));
            int[][] views = {{0, 5, 999, 0, 4, 0}, {-998, 17, 998, 0, 0, 5}, {0, 2, 7, 0, 1, 0}, {3, 2, 3, -5, 1, 12}};
            for (int v = 0; v < views.length; v++) {
                int[] w = views[v];
                int m = v;
                step(20, () -> server(mc, p -> {
                    if (seats.size() <= n) return;
                    var seat = seats.get(n);
                    int[] b = seat.bounds();
                    look(p, seat.at(w[0] == -998 ? b[0] + 3 : w[0], w[1], w[2] == 999 ? b[5] + 12 : w[2] == 998 ? b[5] + 4 : w[2] == 997 ? b[5] - 6 : w[2]).getCenter(), seat.at(w[3], w[4], w[5]).getCenter());
                }));
                step(5, () -> { if (seats.size() > n) shot(mc, "p_" + place + "_manor" + n + m); });
            }
        }
    }

    private static BlockPos gate = BlockPos.ZERO;

    /** From here to a city where nobody has been, with the people that stand on the array. */
    private static void journey(Minecraft mc, String place) {
        step(10, () -> server(mc, p -> {
            for (var chunk : net.minecraft.world.level.ChunkPos.rangeClosed(new net.minecraft.world.level.ChunkPos(target), 11).toList())
                for (var e : p.serverLevel().getChunk(chunk.x, chunk.z).getBlockEntities().values()) if (e instanceof dev.endlessheavens.array.ArrayEntity a && a.isPublicProperty()) gate = e.getBlockPos();
            long start = System.nanoTime();
            var ways = dev.endlessheavens.array.Portals.connected(p.serverLevel(), gate);
            EndlessHeavens.LOGGER.info("SHOTRUN ways from {}: {} | {} ms", place, ways.stream().map(w -> w.pos().toShortString() + " " + (int) Math.sqrt(w.pos().distSqr(gate))).toList(), (System.nanoTime() - start) / 1000000);
            p.setGameMode(GameType.CREATIVE);
            p.teleportTo(gate.getX() + 0.5, gate.getY() + 0.2, gate.getZ() + 0.5);
            p.serverLevel().getBlockState(gate).useWithoutItem(p.serverLevel(), p, new net.minecraft.world.phys.BlockHitResult(gate.getCenter(), net.minecraft.core.Direction.UP, gate, false));
        }));
        step(5, () -> { mc.options.hideGui = false; });
        step(5, () -> shot(mc, "p_" + place + "_ways"));
        step(5, () -> server(mc, p -> { dev.endlessheavens.sect.Dialogue.choose(p, 0); }));
        step(300, () -> mc.setScreen(null));
        step(5, () -> server(mc, p -> {
            boolean there = p.serverLevel().getBlockState(p.blockPosition()).getBlock() instanceof dev.endlessheavens.array.ArrayBlock && !p.blockPosition().closerThan(gate, 50);
            EndlessHeavens.LOGGER.info("SHOTRUN {}journey from {} ended at {}", there ? "" : "PROBLEM: ", place, p.blockPosition().toShortString());
            p.setGameMode(GameType.SPECTATOR);
            look(p, p.position().add(6, 4, 8), p.position());
        }));
        step(60, () -> mc.options.hideGui = true);
        step(5, () -> shot(mc, "p_" + place + "_arrived"));
    }

    private static void regions(Minecraft mc, String only, String[] regions) {
        for (String region : regions) {
            if (!region.matches(only + ".*")) continue;
            step(100, () -> server(mc, p -> {
                BlockPos middle = middleOf(p.serverLevel(), region);
                EndlessHeavens.LOGGER.info("SHOTRUN region {} at {}", region, middle);
                if (middle != null) go(p, middle, 0, 45);
            }));
            step(120, () -> server(mc, p -> settle(p, region)));
            step(5, () -> shot(mc, "r_" + region));
            if (region.equals("cloud_pillars")) {
                step(40, () -> server(mc, p -> p.teleportTo(p.serverLevel(), p.getX(), 120, p.getZ(), 120, 0)));
                step(5, () -> shot(mc, "r_cloud_pillars_2"));
            }
        }
    }

    /** Pieces of furniture that tell which room this is, all looking to the door. */
    private static final String[] ROOMS = {"throne", "bed_canopy", "treasure_pedestal", "altar_table"};

    /** Looks at a room from its door. */
    private static boolean room(ServerPlayer p, String piece, int n) {
        BlockPos middle = BlockPos.containing(viewed);
        int r = (int) half, seen = 0;
        BlockPos last = null;
        for (BlockPos q : BlockPos.betweenClosed(middle.offset(-r, -26, -r), middle.offset(r, 60, r))) {
            var state = p.serverLevel().getBlockState(q);
            if (!state.hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) || !net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().endsWith(piece)) continue;
            if (last != null && last.distSqr(q) < 900) continue; // the same room
            last = q.immutable();
            if (seen++ < n * 2) continue; // not always neighbours
            var way = state.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
            Vec3 eye = Vec3.atCenterOf(q).add(0, 1.4, 0);
            double far = 0;
            while (far < 13 && !p.serverLevel().getBlockState(BlockPos.containing(eye.relative(way, far + 1))).isSolid()) far += 0.5;
            look(p, eye.relative(way, far).add(0, far > 9 ? 1.5 : 0.3, 0), Vec3.atCenterOf(q).add(0, far > 9 ? 1.5 : 0, 0));
            return true;
        }
        return false;
    }

    /** A place of the plan of a city that is 209 wide, in the world. */
    private static Vec3 plan(double x, double y, double z) { return viewed.add(new Vec3(front.z, 0, -front.x).scale(x - 104)).add(front.scale(z - 104)).add(0, y, 0); }

    private static void places(Minecraft mc, String only, String[] places) {
        for (String place : places) {
            if (!place.matches(only + ".*")) continue;
            step(100, () -> server(mc, p -> {
                ServerLevel level = p.serverLevel();
                var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                        .getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, EndlessHeavens.id(place)));
                var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), level.getSharedSpawnPos(), 30, false);
                EndlessHeavens.LOGGER.info("SHOTRUN place {} at {}", place, found == null ? "NOWHERE" : found.getFirst().toShortString());
                if (found != null) go(p, found.getFirst(), 0, 45);
            }));
            step(dev.endlessheavens.world.Site.exists(place) ? isGiant(place) ? 1300 : place.contains("city") ? 700 : 320 : 200, () -> server(mc, p -> {
                var start = p.serverLevel().structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos(target), s -> true).stream()
                        .filter(s -> p.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(s.getStructure()).getPath().equals(place)).findFirst();
                if (start.isEmpty()) { EndlessHeavens.LOGGER.error("SHOTRUN {} is missing", place); return; }
                var box = start.get().getBoundingBox();
                boolean site = dev.endlessheavens.world.Site.exists(place);
                Vec3 middle = site ? new Vec3(box.getCenter().getX(), box.minY() + 24, box.getCenter().getZ()) : Vec3.atCenterOf(box.getCenter());
                front = start.get().getPieces().getFirst() instanceof dev.endlessheavens.world.SiteStructure.Land land ? land.front() : new Vec3(0, 0, 1);
                half = Math.min(box.getXSpan(), box.getZSpan()) / 2.0 - 16;
                double size = Math.max(box.getXSpan(), box.getZSpan());
                if (start.get().getPieces().getFirst() instanceof dev.endlessheavens.world.SiteStructure.Land land) {
                    middle = Vec3.atLowerCornerOf(land.centre());
                    half = land.reach();
                    var town = dev.endlessheavens.world.Settlement.of(p.serverLevel(), start.get());
                    if (town != null) EndlessHeavens.LOGGER.info("SHOTRUN {} is called {}", place, town.name().getString());
                }
                Vec3 eye = middle.add(size * 0.45, size * 0.45 + 5, size * 0.85);
                viewed = middle;
                if (site) eye = middle.add(front.scale(half * 1.55)).add(new Vec3(-front.z, 0, front.x).scale(half * 0.5)).add(0, half * 0.75 + 12, 0);
                look(p, eye, middle);
                EndlessHeavens.LOGGER.info("SHOTRUN {} people: {}", place, p.serverLevel().getEntitiesOfClass(SectMember.class, net.minecraft.world.phys.AABB.of(box).inflate(4)).stream().map(m -> m.getRole() + "@" + m.blockPosition().subtract(box.getCenter()).toShortString()).toList());
            }));
            step(dev.endlessheavens.world.Site.exists(place) ? 160 : 1, () -> { });
            step(5, () -> shot(mc, "p_" + place));
            step(dev.endlessheavens.world.Site.exists(place) ? 100 : 30, () -> server(mc, p -> look(p, dev.endlessheavens.world.Site.exists(place) ? viewed.add(front.scale(-half * 0.9)).add(half * 0.5 * front.z, half * 0.6 + 20, half * 0.5 * front.x) : viewed.add(-65, 45, -45), viewed)));
            step(5, () -> shot(mc, "p_" + place + "_above"));
            if (place.startsWith("great_city")) { // bridges, the hall of auctions and the northern wall. The numbers are those of city() in tools/sites.py
                double[][] views = {{88, 5, 97, 104, 2, 88}, {40, 3.5, 96, 30, 1.5, 88}, {54, 2.5, 95, 62, 0.5, 87}, {150, 7, 120, 137, 3.5, 104}, {152, 6, 106, 137, 4, 112}, {104, 24, -26, 104, 8, 12}};
                for (int i = 0; i < views.length; i++) {
                    double[] v = views[i];
                    int n = i;
                    step(30, () -> server(mc, p -> look(p, plan(v[0], v[1], v[2]), plan(v[3], v[4], v[5]))));
                    step(5, () -> shot(mc, "p_" + place + "_part" + n));
                }
            }
            if (dev.endlessheavens.world.Site.exists(place)) { // on foot: before the gate, on the street, and from the side
                for (int i = 0; i < 4; i++) {
                    int n = i;
                    step(40, () -> server(mc, p -> {
                        Vec3 side = new Vec3(-front.z, 0, front.x);
                        Vec3 eye = viewed.add(front.scale(half * new double[] {1.12, 0.62, 0.36, -0.1}[n])).add(side.scale(half * new double[] {0, 0.02, 0.12, 0.75}[n]));
                        Vec3 at = viewed.add(front.scale(half * new double[] {0.4, 0, 0.3, 0.1}[n])).add(side.scale(half * new double[] {0, 0, -0.5, 0}[n]));
                        look(p, ground(p, eye, new double[] {3, 3, 5, 14}[n]), ground(p, at, new double[] {9, 7, 4, 4}[n]));
                    }));
                    step(5, () -> shot(mc, "p_" + place + "_walk" + n));
                }
            }
            if (dev.endlessheavens.world.Site.exists(place)) { // under the eaves
                step(20, () -> server(mc, p -> {
                    for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(viewed).offset((int) -half, -26, (int) -half), BlockPos.containing(viewed).offset((int) half, 40, (int) half))) {
                        if (!p.serverLevel().getBlockState(q).is(dev.endlessheavens.block.DecoBlocks.ITEMS.stream().map(i -> ((net.minecraft.world.item.BlockItem) i.get()).getBlock()).filter(b -> b.getDescriptionId().endsWith("hall_plaque")).findFirst().orElseThrow())) continue;
                        var way = p.serverLevel().getBlockState(q).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
                        look(p, Vec3.atCenterOf(q).relative(way, 5).relative(way.getClockWise(), 5).add(0, -4, 0), Vec3.atCenterOf(q).add(0, 1, 0));
                        return;
                    }
                }));
                step(5, () -> shot(mc, "p_" + place + "_eaves"));
            }
            if (dev.endlessheavens.world.Site.exists(place)) for (String piece : ROOMS) for (int i = 0; i < (piece.equals("altar_table") ? 6 : 2); i++) { // inside
                int n = i;
                boolean[] found = {false};
                step(12, () -> server(mc, p -> found[0] = room(p, piece, n)));
                step(4, () -> { if (found[0]) shot(mc, "p_" + place + "_in_" + piece + n); });
            }
            if (place.equals("sky_city")) for (int i = 1; i < 6; i++) { // the storeys above the lord's throne
                int n = i;
                step(20, () -> server(mc, p -> {
                    if (n == 1 && room(p, "throne", 0)) floors = p.position().add(0, 0, 0);
                    if (floors != null) p.teleportTo(p.serverLevel(), floors.x, floors.y + (n == 1 ? 6 : 7), floors.z, p.getYRot(), 12);
                    if (floors != null) floors = floors.add(0, n == 1 ? 6 : 7, 0);
                }));
                step(4, () -> shot(mc, "p_" + place + "_floor" + n));
            }
            if (dev.endlessheavens.world.Site.exists(place)) { // the testing stone
                step(40, () -> server(mc, p -> {
                    for (int x = (int) -half; x <= half; x++) for (int z = (int) -half; z <= half; z++) {
                        BlockPos top = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(viewed.add(x, 0, z))).below();
                        if (!p.serverLevel().getBlockState(top).is(dev.endlessheavens.block.ModBlocks.TESTING_STONE.get())) continue;
                        look(p, Vec3.atCenterOf(top).add(front.scale(11)).add(3, 3, 3), Vec3.atCenterOf(top));
                        EndlessHeavens.LOGGER.info("SHOTRUN testing stone of {} at {}", place, top);
                        return;
                    }
                    EndlessHeavens.LOGGER.info("SHOTRUN no testing stone in {}", place);
                }));
                step(5, () -> shot(mc, "p_" + place + "_stone"));
            }
            if (dev.endlessheavens.world.Site.exists(place)) for (int i = 0; i < 4; i++) { // the notice board, and one house of every size, bought and finished
                int n = i;
                BlockPos[] seen = {null};
                step(i == 0 ? 25 : 12, () -> server(mc, p -> {
                    int houses = 0;
                    for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(viewed).offset((int) -half, -26, (int) -half), BlockPos.containing(viewed).offset((int) half, 40, (int) half))) {
                        var s = p.serverLevel().getBlockState(q);
                        if (n == 0 && s.is(dev.endlessheavens.block.ModBlocks.NOTICE_BOARD.get())) seen[0] = q.immutable();
                        if (!(p.serverLevel().getBlockEntity(q) instanceof dev.endlessheavens.city.HouseEntity h)) continue;
                        houses++;
                        if (n > 0 && h.tier() == n - 1) seen[0] = q.immutable();
                    }
                    if (n == 0) EndlessHeavens.LOGGER.info("SHOTRUN {} has {} houses for sale and a board at {}", place, houses, seen[0]);
                    if (seen[0] == null) return;
                    var way = p.serverLevel().getBlockState(seen[0]).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
                    look(p, Vec3.atCenterOf(seen[0]).relative(way, n == 0 ? 5 : 9).relative(way.getClockWise(), 3).add(0, 1, 0), Vec3.atCenterOf(seen[0]).add(0, 0.6, 0));
                }));
                step(4, () -> { if (seen[0] != null) shot(mc, "p_" + place + (n == 0 ? "_board" : "_house" + n)); });
                if (n > 0) {
                    step(20, () -> { if (seen[0] != null) server(mc, p -> {
                        var h = (dev.endlessheavens.city.HouseEntity) p.serverLevel().getBlockEntity(seen[0]);
                        for (var u : dev.endlessheavens.city.HouseEntity.Upgrade.values()) dev.endlessheavens.city.Houses.build(p, h, u);
                        var way = p.serverLevel().getBlockState(seen[0]).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
                        look(p, Vec3.atCenterOf(seen[0]).relative(way, 5).relative(way.getClockWise(), 3).add(0, 14, 0), Vec3.atCenterOf(seen[0]).relative(way.getOpposite(), 8).relative(way.getClockWise(), 3).add(0, -2, 0));
                    }); });
                    step(4, () -> { if (seen[0] != null) shot(mc, "p_" + place + "_house" + n + "_yard"); });
                }
            }
            if (place.endsWith("city") || place.equals("sky_market")) {
                step(40, () -> server(mc, p -> p.serverLevel().getEntitiesOfClass(dev.endlessheavens.entity.Merchant.class, p.getBoundingBox().inflate(250), dev.endlessheavens.entity.Merchant::isAuctioneer).stream().findFirst()
                        .ifPresentOrElse(m -> { Vec3 d = place.equals("sky_market") ? front.reverse() : front; look(p, m.getEyePosition().add(d.scale(15)).add(d.z * 4, 3, -d.x * 4), m.getEyePosition()); EndlessHeavens.LOGGER.info("SHOTRUN auction grade {} at {} yaw {}", m.grade(), m.blockPosition(), m.getYRot()); }, () -> EndlessHeavens.LOGGER.error("SHOTRUN no auctioneer"))));
                step(5, () -> shot(mc, "p_" + place + "_auction"));
            }
            if (!place.contains("city") && !place.contains("capital") && !place.startsWith("village") && !place.startsWith("town") && !place.startsWith("sky") && place.contains("_") && !place.equals("bandit_fort") && !place.equals("giant_sword") && !place.equals("fallen_palace")) { // walk up to the elder
                step(30, () -> server(mc, p -> p.serverLevel().getEntitiesOfClass(SectMember.class, p.getBoundingBox().inflate(250), m -> m.getRole() == SectMember.Role.ELDER).stream().findFirst()
                        .ifPresent(m -> look(p, m.getEyePosition().add(4, 2, 9), m.getEyePosition()))));
                step(5, () -> shot(mc, "p_" + place + "_yard"));
            }
            if (place.matches("town.*|.*city.*|.*capital.*")) manors(mc, place);
            if (place.matches("town.*|sky_market.*|.*city.*|.*capital.*|azure_cloud|crimson_moon|iron_mountain|nine_heavens")) portal(mc, place);
            if (place.matches("town|great_city|sky_city")) journey(mc, place);
        }
    }

    private static boolean isGiant(String place) { return place.endsWith("capital") || place.equals("sky_city"); }

    private static Vec3 viewed, front, floors;
    private static double half;

    private static Vec3 ground(ServerPlayer p, Vec3 at, double above) {
        p.serverLevel().getChunk(BlockPos.containing(at)); // or its height is not known yet
        return new Vec3(at.x, p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(at.x), (int) Math.floor(at.z)) + above, at.z);
    }

    /** The nearest spot that is well inside the region. */
    private static BlockPos middleOf(ServerLevel level, String region) {
        var source = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        BlockPos start = level.getSharedSpawnPos();
        for (int r = 0; r <= 48; r++) for (int i = -r; i <= r; i++) for (int side = 0; side < 4; side++) {
            BlockPos pos = start.offset(128 * (side == 0 ? i : side == 1 ? i : side == 2 ? r : -r), 0, 128 * (side == 0 ? r : side == 1 ? -r : i));
            boolean inside = true;
            for (int dx = -1; dx <= 1 && inside; dx++) for (int dz = -1; dz <= 1 && inside; dz++) {
                inside = source.getNoiseBiome(pos.getX() + dx * 110 >> 2, 20, pos.getZ() + dz * 110 >> 2, sampler).is(EndlessHeavens.id(region));
            }
            if (inside) return pos;
        }
        return null;
    }

    private static void go(ServerPlayer p, BlockPos pos, float yaw, int above) {
        target = pos;
        int y = p.serverLevel().getChunkSource().getGenerator().getBaseHeight(pos.getX(), pos.getZ(), Heightmap.Types.WORLD_SURFACE_WG, p.serverLevel(), p.serverLevel().getChunkSource().randomState());
        p.teleportTo(p.serverLevel(), pos.getX(), y + above, pos.getZ(), yaw, 20);
    }

    private static void settle(ServerPlayer p, String region) {
        int ground = p.serverLevel().getHeight(Heightmap.Types.OCEAN_FLOOR, p.getBlockX(), p.getBlockZ());
        double y = switch (region) {
            case "cloud_pillars" -> 150;
            case "bamboo_sea" -> ground + 1;
            default -> Math.max(ground, 80) + 22;
        };
        p.teleportTo(p.serverLevel(), p.getX(), y, p.getZ(), 0, region.equals("bamboo_sea") ? 0 : 12);
    }

    private static void look(ServerPlayer p, Vec3 eye, Vec3 at) {
        Vec3 d = at.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
        p.teleportTo(p.serverLevel(), eye.x, eye.y - 1.6, eye.z, yaw, pitch);
    }
}
