package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.WindowBlock;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.Merchant;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.road.Roads;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** The living world in a real one: a day and a night in a town, roads, travellers and caravans. Run with: gradlew runClientTour -Ponly=nights_town */
final class JianghuRun {
    private static BlockPos middle = BlockPos.ZERO;
    private static long spent, ticks;

    static void plan(Minecraft mc, String only) {
        if (only.startsWith("old_nights_")) nights(mc, only.substring(11));
        else if (only.startsWith("nights_")) nights(mc, only.substring(7));
        else if (only.equals("roads")) roads(mc);
        else if (only.equals("road_life")) life(mc);
        else if (only.equals("doors")) doors(mc);
    }

    private static void log(String what, Object... args) { EndlessHeavens.LOGGER.info("SHOTRUN " + what, args); }

    static void look(ServerPlayer p, Vec3 eye, Vec3 at) {
        Vec3 d = at.subtract(eye);
        p.getAbilities().flying = p.isCreative();
        p.onUpdateAbilities();
        p.teleportTo(p.serverLevel(), eye.x, eye.y - 1.6, eye.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
    }

    /** Average time of a server tick from now on, written down when the next measurement begins. */
    private static void measure(Minecraft mc, String name, int length) {
        step(length, () -> server(mc, p -> { spent = 0; ticks = p.server.getTickCount(); }));
        step(1, () -> server(mc, p -> log("ticktime {}: {} ms average of the last 100, {} ticks", name, String.format("%.2f", p.server.getAverageTickTimeNanos() / 1e6), p.server.getTickCount() - ticks)));
    }

    private static List<Citizen> people(ServerPlayer p) { return p.serverLevel().getEntitiesOfClass(Citizen.class, new net.minecraft.world.phys.AABB(middle).inflate(130, 80, 130)); }

    private static void count(Minecraft mc, String name) {
        step(1, () -> server(mc, p -> {
            var all = people(p);
            var merchants = p.serverLevel().getEntitiesOfClass(Merchant.class, new net.minecraft.world.phys.AABB(middle).inflate(130, 80, 130));
            int lit = 0, windows = 0;
            for (BlockPos q : BlockPos.betweenClosed(middle.offset(-70, -6, -70), middle.offset(70, 24, 70))) {
                var s = p.serverLevel().getBlockState(q);
                if (s.getBlock() instanceof WindowBlock w && w.glows()) { windows++; if (s.getValue(WindowBlock.LIT)) lit++; }
            }
            log("{}: {} people, {} guards, {} asleep, {} sitting, {} with lantern, {} of {} merchants closed, {} inns, {} of {} windows lit", name, all.size(), all.stream().filter(c -> c.getKind() == Citizen.Kind.GUARD).count(), all.stream().filter(LivingEntity::isSleeping).count(),
                    all.stream().filter(c -> c.resting() == CultivatorMob.Rest.SIT).count(), all.stream().filter(c -> !c.getOffhandItem().isEmpty()).count(), merchants.stream().filter(Merchant::isClosed).count(), merchants.size(), merchants.stream().filter(Merchant::keepsInn).count(), lit, windows);
            log("{}: {} dozing, {} under the open sky", name, all.stream().filter(c -> c.resting() == CultivatorMob.Rest.DOZE).count(), all.stream().filter(c -> p.serverLevel().canSeeSky(c.blockPosition().above())).count());
        }));
    }

    /** Stands in front of somebody. */
    private static void portrait(Minecraft mc, String name, double far, double up, Function<ServerPlayer, java.util.Optional<? extends LivingEntity>> who) {
        for (int i = 0; i < 2; i++) step(i == 0 ? 30 : 4, () -> server(mc, p -> who.apply(p).ifPresentOrElse(e -> {
            Vec3 best = null;
            for (int a = 0; a < 16 && best == null; a++) for (double r = far; r > 1.4 && best == null; r -= 0.7) {
                double turn = Math.toRadians(e.getYRot() + 90 + a * 22.5);
                Vec3 eye = e.position().add(Math.cos(turn) * r, up, Math.sin(turn) * r);
                if (r > far * 0.7 && p.serverLevel().getBlockState(BlockPos.containing(eye)).getCollisionShape(p.level(), BlockPos.containing(eye)).isEmpty()
                        && p.serverLevel().clip(new net.minecraft.world.level.ClipContext(eye, e.getEyePosition(), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) best = eye;
            }
            look(p, best == null ? e.position().add(1.5, 2.6, 1.5) : best, e.position().add(0, 0.8, 0));
        }, () -> log("PROBLEM: nobody for {}", name))));
        step(3, () -> shot(mc, name));
    }

    private static void over(Minecraft mc, String name, int wait, double x, double y, double z) {
        step(wait, () -> server(mc, p -> look(p, Vec3.atCenterOf(middle).add(x, y, z), Vec3.atCenterOf(middle))));
        step(3, () -> shot(mc, name));
    }

    static boolean go(ServerPlayer p, String place) {
        var level = p.serverLevel();
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, EndlessHeavens.id(place)));
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), level.getSharedSpawnPos(), 30, false);
        if (found == null) { log("PROBLEM: no {}", place); return false; }
        middle = found.getFirst();
        int y = level.getChunkSource().getGenerator().getBaseHeight(middle.getX(), middle.getZ(), Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState());
        middle = middle.atY(y);
        p.setGameMode(GameType.CREATIVE);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        look(p, Vec3.atCenterOf(middle).add(0, 40, 0), Vec3.atCenterOf(middle).add(20, 0, 0));
        return true;
    }

    private static void nights(Minecraft mc, String place) {
        step(place.contains("city") ? 900 : 600, () -> server(mc, p -> { go(p, place); p.serverLevel().setDayTime(3000); }));
        step(5, () -> { mc.options.hideGui = true; });
        measure(mc, "day, no routine (people walk about)", 1);
        step(300, () -> server(mc, p -> Config.DAYS_AND_NIGHTS.set(false)));
        measure(mc, "without days and nights", 300);
        step(600, () -> server(mc, p -> Config.DAYS_AND_NIGHTS.set(true)));
        measure(mc, "day", 300);
        count(mc, "day");
        over(mc, "n01_day", 20, 30, 34, 44);
        portrait(mc, "n02_work", 3, 1.8, p -> people(p).stream().filter(c -> !c.getMainHandItem().isEmpty() && c.getKind() == Citizen.Kind.CITIZEN).findFirst());
        portrait(mc, "n03_bench", 3, 1.6, p -> people(p).stream().filter(c -> c.resting() == CultivatorMob.Rest.SIT).findFirst());
        step(1200, () -> server(mc, p -> p.serverLevel().setDayTime(12100)));
        count(mc, "evening");
        measure(mc, "evening", 200);
        portrait(mc, "n04_inn", 5, 2.2, p -> p.serverLevel().getEntitiesOfClass(Merchant.class, new net.minecraft.world.phys.AABB(middle).inflate(110, 60, 110), Merchant::keepsInn).stream().min(Comparator.comparingDouble(m -> -people(p).stream().filter(c -> c.resting() == CultivatorMob.Rest.SIT && c.distanceToSqr(m) < 100).count())));
        portrait(mc, "n05_guest", 3.4, 2, p -> people(p).stream().filter(c -> c.resting() == CultivatorMob.Rest.SIT).findFirst());
        step(400, () -> server(mc, p -> p.serverLevel().setDayTime(14300)));
        count(mc, "going home");
        over(mc, "n06_windows", 40, 26, 22, 38);
        over(mc, "n07_street", 40, -14, 8, 22);
        portrait(mc, "n08_watch", 3.6, 1.6, p -> people(p).stream().filter(c -> !c.getOffhandItem().isEmpty()).min(Comparator.comparingDouble(c -> c.distanceToSqr(Vec3.atCenterOf(middle)))));
        step(1000, () -> server(mc, p -> p.serverLevel().setDayTime(17900)));
        count(mc, "night");
        measure(mc, "night", 200);
        over(mc, "n09_night", 40, 26, 22, 38);
        portrait(mc, "n10_sleep", 2.6, 2.1, p -> people(p).stream().filter(LivingEntity::isSleeping).findFirst());
        portrait(mc, "n11_merchant", 3, 1.6, p -> p.serverLevel().getEntitiesOfClass(Merchant.class, new net.minecraft.world.phys.AABB(middle).inflate(110, 60, 110), Merchant::isClosed).stream().findFirst());
        step(700, () -> server(mc, p -> p.serverLevel().setDayTime(48600)));
        count(mc, "next morning");
    }

    // --- Roads ---

    private static List<Roads.Way> ways = List.of();
    private static Roads.Way way(int n) { return ways.isEmpty() ? null : ways.get(n % ways.size()); }

    /** Looks along the road at a point of it. */
    private static void along(Minecraft mc, String name, int wait, double up, java.util.function.Supplier<Roads.Way> which, java.util.function.ToIntFunction<Roads.Way> point) {
        for (int k = 0; k < 2; k++) step(k == 0 ? wait : 3, () -> server(mc, p -> {
            Roads.Way w = which.get();
            if (w == null) return;
            int i = net.minecraft.util.Mth.clamp(point.applyAsInt(w), 0, w.size() - 1), to = i + 9 < w.size() ? i + 9 : i - 9;
            look(p, w.at(i).add(0, up, 0), w.at(to).add(0, 1, 0));
        }));
        step(3, () -> shot(mc, name));
    }

    private static void find(Minecraft mc) {
        long[] begin = new long[1];
        step(20, () -> server(mc, p -> {
            p.setGameMode(GameType.CREATIVE);
            p.serverLevel().setDayTime(3000);
            p.serverLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, p.server);
            begin[0] = System.nanoTime();
            Roads.near(p.serverLevel(), p.serverLevel().getSharedSpawnPos(), 400);
        }));
        step(5, () -> { mc.options.hideGui = true; });
        step(10, () -> { var level = mc.getSingleplayerServer().overworld(); if (!Roads.isKnown(level, level.getSharedSpawnPos())) ScreenshotRun.again(); });
        step(20, () -> server(mc, p -> {
            log("roads known after {} ms", (System.nanoTime() - begin[0]) / 1000000);
            ways = Roads.near(p.serverLevel(), p.serverLevel().getSharedSpawnPos(), 400).stream().sorted(Comparator.comparingInt(w -> (w.whole ? 0 : 1000000) + w.length() - 400 * w.stops().size()
                    - (w.stops().stream().anyMatch(s -> s.kind() == Roads.StopKind.TEAHOUSE) ? 3000 : 0))).toList();
            for (Roads.Way w : ways) log("way {} - {}: {} blocks, whole {}, stops {}", w.a.town().name().getString() + " " + w.a.centre().toShortString(), w.b.town().name().getString() + " " + w.b.centre().toShortString(), w.length(), w.whole, w.stops());
        }));
    }

    /** The gates at the sides and at the back: whether a path leads to each, and what it looks like. */
    private static void doors(Minecraft mc) {
        List<Roads.Place> shown = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
        boolean[] done = {false};
        step(20, () -> {
            mc.options.hideGui = true;
            server(mc, p -> { p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities(); });
            var level = mc.getSingleplayerServer().overworld();
            java.util.concurrent.CompletableFuture.runAsync(() -> {
                Roads roads = Roads.of(level);
                int gates = 0, whole = 0, none = 0;
                long time = System.nanoTime();
                List<Roads.Place> all = new java.util.ArrayList<>(roads.settlements(level.getSharedSpawnPos(), 1500));
                for (Roads.Place p : all) roads.ways(p.centre().getX(), p.centre().getZ(), 60);
                log("the main roads: {} ms", (System.nanoTime() - time) / 1000000);
                time = System.nanoTime();
                all.sort(Comparator.comparingDouble(p -> p.centre().distSqr(level.getSharedSpawnPos())));
                for (Roads.Place p : all) {
                    var trails = roads.trails(p);
                    gates += p.doors().size();
                    none += p.doors().size() - trails.size();
                    for (Roads.Way w : trails) {
                        if (w.whole) whole++;
                        for (int i = 3; i < w.size(); i++) if (w.isBuilt(i) && Math.abs(w.at(i).x - p.centre().getX()) < p.half() && Math.abs(w.at(i).z - p.centre().getZ()) < p.half()) { log("PROBLEM: a path runs through {} at {}", p.town().kind(), p.centre().toShortString()); break; }
                    }
                    if (shown.stream().noneMatch(q -> q.town().kind().equals(p.town().kind())) && trails.stream().allMatch(w -> w.whole)) shown.add(p);
                }
                log("{} settlements, {} other gates: {} with a whole path, {} with a short one, {} with none. {} ms", all.size(), gates, whole, gates - whole - none, none, (System.nanoTime() - time) / 1000000);
            }).whenComplete((x, e) -> { if (e != null) EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM", e); done[0] = true; });
        });
        step(10, () -> { if (!done[0]) ScreenshotRun.again(); });
        for (int n = 0; n < 4; n++) {
            int k = n;
            for (int d = 0; d < 3; d++) {
                int m = d;
                for (int f = 0; f < 2; f++) step(f == 0 ? m == 0 ? 200 : 120 : 3, () -> server(mc, p -> {
                    if (shown.size() <= k || shown.get(k).doors().size() <= m) return;
                    Roads.Door door = shown.get(k).doors().get(m);
                    Vec3 at = Vec3.atCenterOf(door.pos()), side = new Vec3(-door.out().z, 0, door.out().x);
                    p.serverLevel().setDayTime(4000);
                    look(p, at.add(door.out().scale(6)).add(side.scale(18)).add(0, 22, 0), at.add(door.out().scale(12)));
                }));
                step(3, () -> { if (shown.size() > k && shown.get(k).doors().size() > m) shot(mc, "d" + k + "_" + shown.get(k).town().kind() + "_gate" + m); });
            }
            for (int f = 0; f < 2; f++) step(f == 0 ? 120 : 3, () -> server(mc, p -> {
                if (shown.size() <= k) return;
                Roads.Place place = shown.get(k);
                for (BlockPos q : BlockPos.betweenClosed(place.centre().offset(-place.half(), -3, -place.half()), place.centre().offset(place.half(), 6, place.half()))) {
                    var s = p.serverLevel().getBlockState(q);
                    if (!s.is(dev.endlessheavens.block.ModBlocks.NOTICE_BOARD.get())) continue;
                    Vec3 front = Vec3.atLowerCornerOf(s.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING).getNormal());
                    look(p, Vec3.atCenterOf(q).add(front.scale(9)).add(front.z * 4, 6, -front.x * 4), Vec3.atCenterOf(q));
                    return;
                }
                log("PROBLEM: no board in {}", place.town().kind());
            }));
            step(3, () -> { if (shown.size() > k) shot(mc, "d" + k + "_" + shown.get(k).town().kind() + "_board"); });
        }
    }

    private static void roads(Minecraft mc) {
        long[] begin = new long[1];
        find(mc);
        for (int n = 0; n < 1; n++) {
            int k = n;
            along(mc, "r" + n + "0_gate", 260, 9, () -> way(k), w -> 2);
            along(mc, "r" + n + "1_start", 60, 4, () -> way(k), w -> 14);
            along(mc, "r" + n + "2_far", 160, 3, () -> way(k), w -> w.size() / 3);
            along(mc, "r" + n + "3_high", 60, 26, () -> way(k), w -> w.size() / 3);
            for (int s = 0; s < 2; s++) {
                int m = s;
                for (int f = 0; f < 2; f++) step(f == 0 ? 180 : 3, () -> server(mc, p -> {
                    if (way(k) == null || way(k).stops().size() <= m) return;
                    Roads.Stop stop = way(k).stops().get(m);
                    Vec3 at = Vec3.atCenterOf(stop.pos()), road = way(k).at(stop.at()), out = road.subtract(at).multiply(1, 0, 1).normalize();
                    look(p, road.add(out.scale(4)).add(out.z * 6, 6, -out.x * 6), at.add(0, 2, 0));
                }));
                step(3, () -> shot(mc, "r" + k + "4_stop" + m));
            }
            along(mc, "r" + n + "5_bridge", 160, 6, () -> way(k), w -> { for (int i = 0; i < w.size(); i++) if (w.isBridge(i)) return i - 5; return w.size() * 2 / 3; });
            along(mc, "r" + n + "6_steep", 160, 6, () -> way(k), w -> { int best = 0; for (int i = 10; i + 10 < w.size(); i++) if (Math.abs(w.at(i + 9).y - w.at(i).y) > Math.abs(w.at(best + 9).y - w.at(best).y)) best = i; return best; });
        }
        for (int f = 0; f < 2; f++) step(f == 0 ? 100 : 3, () -> server(mc, p -> {
            Roads.Way w = way(0);
            if (w == null) return;
            for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(w.at(10)).offset(-6, -3, -6), BlockPos.containing(w.at(10)).offset(6, 5, 6))) {
                var s = p.serverLevel().getBlockState(q);
                if (!s.is(dev.endlessheavens.block.ModBlocks.MILESTONE.get())) continue;
                Vec3 front = Vec3.atLowerCornerOf(s.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING).getNormal());
                look(p, Vec3.atCenterOf(q).add(front.scale(2.4)).add(front.z * 0.8, 1, -front.x * 0.8), Vec3.atCenterOf(q).add(0, 0.3, 0));
                begin[0] = q.asLong();
            }
        }));
        step(3, () -> shot(mc, "r80_milestone"));
        step(20, () -> { mc.options.hideGui = false; server(mc, p -> dev.endlessheavens.sect.Dialogue.open(p, null, net.minecraft.network.chat.Component.translatable("block.endlessheavens.milestone"), dev.endlessheavens.road.MilestoneBlock.read(ways, BlockPos.of(begin[0])))); });
        step(3, () -> shot(mc, "r81_text"));
    }

    private static dev.endlessheavens.city.Caravans.Trip trip;
    private static List<dev.endlessheavens.road.Traveller> travellers(ServerPlayer p) { return p.serverLevel().getEntitiesOfClass(dev.endlessheavens.road.Traveller.class, p.getBoundingBox().inflate(110)); }
    private static int half(Roads.Way w) { return w.size() / 2; }
    /** Beside the road, with a view of a place on it. */
    private static void beside(ServerPlayer p, Vec3 at, double far, double up) {
        Roads.Way w = way(0);
        int i = w.nearest(at.x, at.z);
        Vec3 d = w.at(i + 2).subtract(w.at(i)).multiply(1, 0, 1).normalize();
        Vec3 eye = null;
        for (int side = -1; side <= 1; side += 2) { // not from inside a hill
            Vec3 e = at.add(-d.z * far * side + d.x * far * 0.6, up, d.x * far * side + d.z * far * 0.6);
            double land = p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(e.x), (int) Math.floor(e.z)) + 1.5;
            if (e.y < land) e = new Vec3(e.x, land, e.z);
            if (eye == null || e.y < eye.y) eye = e;
        }
        look(p, eye, at.add(0, 0.8, 0));
    }

    private static void life(Minecraft mc) {
        find(mc);
        along(mc, "l00_road", 260, 6, () -> way(0), JianghuRun::half);
        // Everybody once
        step(50, () -> server(mc, p -> {
            Roads.Way w = way(0);
            int[] dice = {5, 30, 45, 60, 75, 85, 95};
            for (int i = 0; i < dice.length; i++) {
                BlockPos at = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(w.at(half(w) + 5 + i * 0.5)));
                dev.endlessheavens.road.Travellers.create(p.serverLevel(), at, dice[i], Realm.QI_AWAKENING).follow(w, half(w) + 5, i % 2 * 2 - 1);
            }
            beside(p, w.at(half(w) + 6), 7, 3);
        }));
        step(3, () -> shot(mc, "l01_people"));
        for (int i = 0; i < 7; i++) {
            int k = i;
            step(8, () -> { mc.options.hideGui = false; server(mc, p -> { var all = travellers(p); if (all.size() > k) { look(p, all.get(k).position().add(2, 1.7, 2), all.get(k).position().add(0, 1.4, 0)); dev.endlessheavens.road.Travellers.talk(p, all.get(k)); } }); });
            step(3, () -> shot(mc, "l02_talk" + k));
        }
        step(20, () -> { mc.options.hideGui = true; mc.setScreen(null); server(mc, p -> { var all = travellers(p); log("{} travellers, walked: {}", all.size(), all.stream().map(t -> t.kind() + " " + t.blockPosition().toShortString()).toList()); }); });
        step(200, () -> { });
        step(20, () -> server(mc, p -> { log("ten seconds later: {}", travellers(p).stream().map(t -> t.kind() + " " + t.blockPosition().toShortString()).toList()); travellers(p).forEach(net.minecraft.world.entity.Entity::discard); }));
        // A caravan by day
        measure(mc, "road without a caravan", 100);
        step(80, () -> server(mc, p -> {
            Roads.Way w = way(0);
            trip = dev.endlessheavens.city.Caravans.of(p.server).send(p.serverLevel(), w, true);
            trip.skip(half(w) - 9, false);
            beside(p, trip.place(), 10, 4);
        }));
        for (int i = 0; i < 3; i++) {
            int k = i;
            step(6, () -> server(mc, p -> { log("caravan at {}, there {}, people {}", BlockPos.containing(trip.place()).toShortString(), trip.isThere(), travellers(p).size()); beside(p, trip.place(), 9, 3.5); }));
            step(160, () -> shot(mc, "l1" + k + "_caravan"));
        }
        measure(mc, "with a caravan", 100);
        step(50, () -> server(mc, p -> { trip.skip(trip.left() - 0.01, true); beside(p, trip.place(), 11, 5); }));
        step(60, () -> server(mc, p -> beside(p, trip.place(), 11, 5)));
        step(40, () -> shot(mc, "l20_attack"));
        step(40, () -> shot(mc, "l21_attack"));
        step(10, () -> { if (trip.isFighting()) ScreenshotRun.again(); });
        step(60, () -> server(mc, p -> { log("fight over, still going: {}", dev.endlessheavens.city.Caravans.all(p.server).contains(trip)); beside(p, trip.place(), 9, 3.5); }));
        step(5, () -> shot(mc, "l22_after"));
        // Night
        step(60, () -> server(mc, p -> {
            p.serverLevel().setDayTime(15500);
            Roads.Way w = way(0);
            BlockPos at = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(w.at(half(w) + 20)).offset(4, 0, 4));
            var t = dev.endlessheavens.road.Travellers.create(p.serverLevel(), at, 5, Realm.QI_AWAKENING);
            t.camp();
            look(p, t.position().add(t.getLookAngle().multiply(1, 0, 1).normalize().yRot(0.6F).scale(4)).add(0, 2, 0), t.position().add(0, 0.6, 0));
        }));
        step(3, () -> shot(mc, "l30_camp"));
        step(60, () -> server(mc, p -> {
            Roads.Way w = way(0);
            var tea = w.stops().stream().filter(s -> s.kind() == Roads.StopKind.TEAHOUSE).findFirst().map(s -> w.at(s.at())).orElse(w.at(half(w)));
            BlockPos at = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(tea));
            var t = dev.endlessheavens.road.Travellers.master(p.serverLevel(), at, Math.max(0, java.util.stream.IntStream.range(0, 16).filter(m -> dev.endlessheavens.city.Ranking.place(p.server, m) == 1).findFirst().orElse(0)));
            beside(p, t.position(), 6, 3);
        }));
        step(3, () -> shot(mc, "l31_master"));
        // What people say about it
        step(30, () -> { mc.options.hideGui = false; server(mc, p -> { for (int i = 0; i < 4; i++) dev.endlessheavens.city.Ranking.turn(p.server); dev.endlessheavens.sect.Dialogue.open(p, null, net.minecraft.network.chat.Component.literal("News"), dev.endlessheavens.city.News.page(p)); }); });
        step(3, () -> shot(mc, "l40_news"));
        step(10, () -> server(mc, p -> dev.endlessheavens.sect.Dialogue.open(p, null, net.minecraft.network.chat.Component.literal("Ranking"), dev.endlessheavens.city.Ranking.page(p))));
        step(3, () -> shot(mc, "l41_ranking"));
        for (int i = 0; i < 3; i++) {
            int k = i;
            step(6, () -> mc.setScreen(dev.endlessheavens.client.screen.CultivationScreen.openGuide()));
            step(4, () -> { if (mc.screen instanceof dev.endlessheavens.client.screen.CultivationScreen s) s.guidePage(47 + k); });
            step(3, () -> shot(mc, "l5" + k + "_guide"));
        }
        // A while on the road, left alone. What comes by itself?
        step(20, () -> { mc.setScreen(null); mc.options.hideGui = true; server(mc, p -> {
            p.serverLevel().setDayTime(3000);
            travellers(p).forEach(net.minecraft.world.entity.Entity::discard);
            p.serverLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(true, p.server);
            look(p, way(0).at(half(way(0))).add(0, 5, 0), way(0).at(half(way(0)) + 9));
        }); });
        java.util.Set<java.util.UUID> seen = new java.util.HashSet<>();
        for (int i = 0; i < 20; i++) step(100, () -> server(mc, p -> travellers(p).forEach(t -> { if (seen.add(t.getUUID())) log("came by: {} {} {}", t.kind(), t.temper(), t.blockPosition().toShortString()); })));
        step(5, () -> server(mc, p -> log("in two minutes {} came by, {} caravans on the way, {} news", seen.size(), dev.endlessheavens.city.Caravans.all(p.server).size(), dev.endlessheavens.city.News.count(p.server))));
        measure(mc, "road with everything on", 100);
    }
}
