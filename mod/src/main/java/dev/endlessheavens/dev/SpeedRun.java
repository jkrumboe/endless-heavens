package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.open.HeavenMap;
import dev.endlessheavens.open.OpenHeaven;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/** How fast the game is where it is slowest, and which code takes the time. gradlew runClientShots -Ponly=speed_guards, runClientTour -Ponly=speed_open or speed_city, speed_sky_capital ... */
final class SpeedRun {
    private static final List<Long> FRAMES = new ArrayList<>();
    private static volatile Sampler client, host;
    private static long last;

    /** Looks many times a second at what a thread is doing. */
    private static final class Sampler extends Thread {
        final Thread who;
        final Map<String, Integer> within = new HashMap<>(), at = new HashMap<>();
        int all, idle;
        volatile boolean on = true;

        Sampler(Thread who) { this.who = who; setDaemon(true); start(); }

        @Override
        public void run() {
            while (on) {
                try { Thread.sleep(2); } catch (InterruptedException e) { return; }
                StackTraceElement[] s = who.getStackTrace();
                if (s.length == 0) continue;
                all++;
                boolean waits = false;
                for (StackTraceElement e : s) if (e.getMethodName().matches("waitUntilNextTick|swapBuffers|glfwSwapBuffers|limitDisplayFPS")) waits = true;
                if (waits) { idle++; continue; }
                at.merge(name(s[0]), 1, Integer::sum);
                Set<String> seen = new HashSet<>();
                for (StackTraceElement e : s) if (e.getClassName().startsWith("dev.endlessheavens") || e.getMethodName().matches("renderEntity|renderSectionLayer|renderBlockEntity|render|tick|aiStep|serverAiStep|customServerAiStep|tickChunk|pushEntities|travel|tickBlockEntities|sendChanges")) if (seen.add(name(e))) within.merge(name(e), 1, Integer::sum);
            }
        }
        private static String name(StackTraceElement e) { return e.getClassName().replaceAll(".*\\.", "") + "." + e.getMethodName(); }
        void tell(String what) {
            on = false;
            EndlessHeavens.LOGGER.info("SHOTRUN   {} works {}% of the time. Within: {}", what, 100 * (all - idle) / Math.max(1, all), top(within, 26));
            EndlessHeavens.LOGGER.info("SHOTRUN   {} at: {}", what, top(at, 14));
        }
        private String top(Map<String, Integer> m, int n) {
            StringBuilder b = new StringBuilder();
            m.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(n).forEach(e -> b.append(e.getKey()).append(' ').append(String.format(java.util.Locale.ROOT, "%.1f", 100.0 * e.getValue() / Math.max(1, all))).append("%, "));
            return b.toString();
        }
    }

    static void plan(Minecraft mc, String only) {
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> { long now = System.nanoTime(); if (client != null) FRAMES.add(now - last); last = now; });
        step(10, () -> { mc.options.enableVsync().set(false); mc.options.framerateLimit().set(260); mc.options.hideGui = true; server(mc, p -> { p.setGameMode(GameType.CREATIVE); p.serverLevel().setDayTime(4000); }); });
        switch (only) {
            case "speed_guards" -> guards(mc);
            case "speed_open" -> open(mc);
            case "speed_world" -> world(mc);
            case "speed_capital" -> place(mc, "imperial_capital");
            default -> place(mc, only.substring(6));
        }
    }

    private static void measure(Minecraft mc, String name) {
        step(100, () -> { FRAMES.clear(); client = new Sampler(Thread.currentThread()); host = new Sampler(mc.getSingleplayerServer().getRunningThread()); });
        step(2, () -> {
            Sampler c = client, h = host;
            client = null;
            List<Long> f = FRAMES.stream().skip(1).sorted().toList();
            double mean = f.stream().mapToLong(x -> x).average().orElse(1) / 1e6;
            long people = java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).filter(x -> x instanceof CultivatorMob).count();
            EndlessHeavens.LOGGER.info("SHOTRUN speed {}: {} fps, {} ms a frame, slowest hundredth {} ms, server {} ms a tick, {} people known here, {}", name, Math.round(1000 / mean), String.format("%.2f", mean),
                    String.format("%.1f", f.get(f.size() * 99 / 100) / 1e6), String.format("%.2f", mc.getSingleplayerServer().getAverageTickTimeNanos() / 1e6), people, mc.levelRenderer.getEntityStatistics());
            c.tell("client");
            h.tell("server");
            shot(mc, "speed_" + name.replace(' ', '_'));
        });
    }

    private static void guards(Minecraft mc) {
        Vec3[] base = new Vec3[1];
        for (int row : new int[] {4, 16, 34}) {
            step(60, () -> server(mc, p -> {
                if (base[0] == null) base[0] = p.position();
                p.serverLevel().getEntitiesOfClass(Citizen.class, new AABB(BlockPos.containing(base[0])).inflate(60)).forEach(net.minecraft.world.entity.Entity::discard);
                p.teleportTo(p.serverLevel(), base[0].x, base[0].y + 0.5, base[0].z - 2, 0, 4);
                for (int i = 0; i < 24; i++) {
                    Citizen c = EndlessHeavens.CITIZEN.get().create(p.serverLevel());
                    c.moveTo(base[0].x + 4 - i % 6 * 1.6, base[0].y, base[0].z + row + i / 6 * 3, 180, 0);
                    c.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(c.blockPosition()), MobSpawnType.EVENT, null);
                    c.setKind(Citizen.Kind.GUARD);
                    c.setNoAi(true);
                    p.serverLevel().addFreshEntity(c);
                }
            }));
            measure(mc, "guards at " + row);
        }
        step(60, () -> server(mc, p -> p.serverLevel().getEntitiesOfClass(Citizen.class, new AABB(BlockPos.containing(base[0])).inflate(60)).forEach(c -> { for (EquipmentSlot s : EquipmentSlot.values()) if (s != EquipmentSlot.BODY) c.setItemSlot(s, ItemStack.EMPTY); })));
        measure(mc, "guards at 34 without gear");
    }

    private static void open(Minecraft mc) {
        HeavenMap.Land[] land = new HeavenMap.Land[1];
        step(700, () -> server(mc, p -> {
            ServerLevel l = p.server.getLevel(OpenHeaven.KEY);
            land[0] = OpenHeaven.map(l).land(0, 0);
            stand(p, l, land[0].x(), land[0].z() + 60, land[0].x(), land[0].z());
        }));
        measure(mc, "open city, street");
        step(100, () -> server(mc, p -> stand(p, p.serverLevel(), land[0].x(), land[0].z() + 200, land[0].x(), land[0].z())));
        measure(mc, "open city, gate");
        step(100, () -> server(mc, p -> stand(p, p.serverLevel(), land[0].x() + 20, land[0].z() - 10, land[0].x() - 40, land[0].z() + 30)));
        measure(mc, "open city, middle");
    }

    private static void place(Minecraft mc, String place) {
        step(700, () -> server(mc, p -> { JianghuRun.go(p, place); p.serverLevel().setDayTime(4000); centre(p); }));
        step(100, () -> server(mc, p -> stand(p, p.serverLevel(), JianghuRun.middle.getX(), JianghuRun.middle.getZ() + 40, JianghuRun.middle.getX(), JianghuRun.middle.getZ())));
        measure(mc, place + ", street");
        step(100, () -> server(mc, p -> stand(p, p.serverLevel(), JianghuRun.middle.getX() + 12, JianghuRun.middle.getZ() - 6, JianghuRun.middle.getX() - 40, JianghuRun.middle.getZ() + 30)));
        measure(mc, place + ", middle");
        step(300, () -> server(mc, p -> p.serverLevel().setDayTime(14000)));
        measure(mc, place + ", night");
    }

    /** What is found first is only a corner. */
    private static void centre(net.minecraft.server.level.ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        var found = dev.endlessheavens.world.Settlement.find(l, JianghuRun.middle, 6, List.of("village", "town", "city", "capital"));
        if (found != null) JianghuRun.middle = new BlockPos(found.settlement().x(), JianghuRun.middle.getY(), found.settlement().z());
        stand(p, l, JianghuRun.middle.getX(), JianghuRun.middle.getZ(), JianghuRun.middle.getX(), JianghuRun.middle.getZ() - 20);
    }

    /** A world of one's own grows from the first size to the last while its owner stands in it. */
    private static void world(Minecraft mc) {
        step(60, () -> server(mc, p -> { dev.endlessheavens.cultivation.CultivationLogic.advance(p, dev.endlessheavens.cultivation.Realm.SAINT, 2); BlockPos m = dev.endlessheavens.open.InnerWorld.forShow(p, 1); p.teleportTo(p.server.getLevel(dev.endlessheavens.open.InnerWorld.KEY), m.getX() + 0.5, m.getY() + 3, m.getZ() + 5, 180, 10); }));
        for (int size = 2; size <= 5; size++) {
            int s = size;
            long[] t = new long[4];
            step(5, () -> {
                FRAMES.clear();
                client = new Sampler(Thread.currentThread());
                server(mc, p -> { t[0] = System.nanoTime(); t[1] = p.server.getTickCount(); t[2] = 0; host = new Sampler(Thread.currentThread()); dev.endlessheavens.open.InnerWorld.growForShow(p, s); });
            });
            int[] left = {900};
            step(2, () -> {
                boolean[] more = {true};
                var server = mc.getSingleplayerServer();
                long worst = 0;
                for (int i = (int) t[1] + 1; i < server.getTickCount(); i++) if (server.getTickCount() - i < 99 && server.getTickTimesNanos()[i % 100] > worst) { worst = server.getTickTimesNanos()[i % 100]; if (worst > t[2]) t[3] = i - t[1]; }
                t[2] = Math.max(t[2], worst);
                more[0] = dev.endlessheavens.open.InnerWorld.isGrowing(server.getPlayerList().getPlayers().getFirst());
                if (more[0] && left[0]-- > 0) { ScreenshotRun.again(); return; }
                Sampler c = client;
                client = null;
                List<Long> f = FRAMES.stream().skip(1).sorted().toList();
                EndlessHeavens.LOGGER.info("SHOTRUN speed world to {}: {} s, {} ticks, slowest tick {} ms (the {}th), {} fps, slowest hundredth {} ms", s, String.format("%.1f", (System.nanoTime() - t[0]) / 1e9), server.getTickCount() - t[1], t[2] / 1000000, t[3],
                        Math.round(1e9 / f.stream().mapToLong(x -> x).average().orElse(1)), String.format("%.1f", f.get(f.size() * 99 / 100) / 1e6));
                c.tell("client");
                host.tell("server");
            });
        }
    }

    private static void stand(net.minecraft.server.level.ServerPlayer p, ServerLevel l, double x, double z, double tx, double tz) {
        l.getChunk(BlockPos.containing(x, 0, z));
        p.getAbilities().flying = true;
        p.teleportTo(l, x, l.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) x, (int) z) + 1.5, z, (float) Math.toDegrees(Math.atan2(x - tx, tz - z)), 6);
        p.onUpdateAbilities();
    }
}
