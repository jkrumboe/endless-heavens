package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.open.HeavenMap;
import dev.endlessheavens.open.InnerWorld;
import dev.endlessheavens.open.OpenHeaven;
import dev.endlessheavens.open.WorldBirth;
import dev.endlessheavens.open.WorldPart;
import dev.endlessheavens.star.StarSea;
import dev.endlessheavens.star.StarShip;
import dev.endlessheavens.wild.Wilds;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Pictures of Open Heaven, of a world being born, and of what can become of it. */
final class HeavenRun {
    private static HeavenMap.Land land;
    private static BlockPos middle = BlockPos.ZERO;

    static void plan(Minecraft mc, String what) {
        step(40, () -> server(mc, p -> {
            p.setGameMode(GameType.CREATIVE);
            CultivationLogic.advance(p, Realm.SAINT, 2);
            fly(p, true);
        }));
        step(2, () -> mc.setScreen(null));
        switch (what.replace("old_", "")) {
            case "heavenlands" -> { lands(mc, HeavenMap.Kind.LIFE, HeavenMap.Kind.CALM); }
            case "heavenlands2" -> { lands(mc, HeavenMap.Kind.FORCE, HeavenMap.Kind.END); }
            case "heavencity" -> { city(mc); kun(mc); }
            case "heavenship" -> ship(mc);
            case "heavenworlds" -> { worlds(mc); }
            case "heavenbirth" -> birth(mc);
            default -> checks(mc);
        }
    }

    private static ServerLevel heaven(ServerPlayer p) { return p.server.getLevel(OpenHeaven.KEY); }
    private static void fly(ServerPlayer p, boolean on) {
        p.getAbilities().flying = on;
        p.onUpdateAbilities();
    }
    private static void look(ServerPlayer p, ServerLevel l, Vec3 eye, Vec3 at) {
        p.teleportTo(l, eye.x, eye.y, eye.z, 0, 0);
        fly(p, true);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at);
    }
    private static void view(Minecraft mc, String name, int wait, Function<ServerPlayer, Vec3[]> where) { view(mc, name, wait, OpenHeaven.KEY, where); }
    private static void view(Minecraft mc, String name, int wait, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> world, Function<ServerPlayer, Vec3[]> where) {
        step(wait, () -> { mc.options.hideGui = true; mc.setScreen(null); server(mc, p -> { Vec3[] v = where.apply(p); look(p, p.server.getLevel(world), v[0], v[1]); }); });
        step(4, () -> shot(mc, name));
    }
    private static Vec3 ground(ServerLevel l, double x, double z, double up) {
        l.getChunk(BlockPos.containing(x, 0, z));
        return new Vec3(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) x, (int) z) + up, z);
    }

    private static void lands(Minecraft mc, HeavenMap.Kind... kinds) {
        for (HeavenMap.Kind kind : kinds) {
            String n = kind.id();
            step(5, () -> server(mc, p -> {
                p.server.overworld().setDayTime(4000);
                land = OpenHeaven.map(heaven(p)).around(0, 0, 1).stream().filter(l -> l.kind() == kind && Math.abs(l.cx()) + Math.abs(l.cz()) == 1).findFirst().orElseThrow();
                EndlessHeavens.LOGGER.info("SHOTRUN land {} at {} {} radius {}", n, land.x(), land.z(), land.radius());
            }));
            view(mc, n + "_far", 260, p -> new Vec3[] {new Vec3(land.x() + 60, 150, land.z() + land.radius() * 1.0), new Vec3(land.x(), 75, land.z())});
            view(mc, n + "_mid", 100, p -> { Vec3 g = ground(heaven(p), land.x() - 90, land.z() + 80, 6); return new Vec3[] {g, new Vec3(land.x(), g.y - 2, land.z())}; });
            view(mc, n + "_ground", 60, p -> { Vec3 g = ground(heaven(p), land.x() + 110, land.z() - 60, 2); return new Vec3[] {g, new Vec3(land.x(), g.y + 6, land.z() + 40)}; });
            view(mc, n + "_stone", 60, p -> new Vec3[] {Vec3.atCenterOf(land.centre().offset(9, 4, 15)), Vec3.atCenterOf(land.centre().above())});
            step(12, () -> { mc.options.hideGui = false; server(mc, OpenHeaven::stone); });
            step(4, () -> shot(mc, n + "_talk"));
            step(2, () -> mc.setScreen(null));
        }
    }

    private static void city(Minecraft mc) {
        step(5, () -> server(mc, p -> {
            p.server.overworld().setDayTime(4000);
            land = OpenHeaven.map(heaven(p)).land(0, 0);
        }));
        view(mc, "city_dock", 260, p -> { BlockPos d = land.dock(); return new Vec3[] {new Vec3(d.getX() + 26, d.getY() + 20, d.getZ() + 34), new Vec3(d.getX(), d.getY(), d.getZ() - 40)}; });
        view(mc, "city_cradle", 60, p -> { BlockPos d = land.cradle(); return new Vec3[] {new Vec3(d.getX() + 12, d.getY() + 7, d.getZ() + 17), Vec3.atCenterOf(d.above())}; });
        view(mc, "city_cradle_near", 40, p -> { BlockPos d = land.cradle(); return new Vec3[] {Vec3.atCenterOf(d).add(1.6, 0.2, 2.2), Vec3.atCenterOf(d).add(0, 0.4, 0)}; });
        step(12, () -> { mc.options.hideGui = false; server(mc, OpenHeaven::cradle); });
        step(12, () -> { shot(mc, "talk_cradle"); server(mc, p -> dev.endlessheavens.sect.Dialogue.choose(p, 2)); });
        step(4, () -> shot(mc, "talk_heart"));
        step(2, () -> mc.setScreen(null));
        view(mc, "city_gate", 60, p -> { Vec3 g = ground(heaven(p), land.x(), land.z() + 210, 5); return new Vec3[] {g, new Vec3(land.x(), g.y + 6, land.z())}; });
        view(mc, "city_top", 200, p -> new Vec3[] {new Vec3(land.x() + 10, 220, land.z() + 150), new Vec3(land.x(), 78, land.z())});
        view(mc, "city_street", 80, p -> { Vec3 g = ground(heaven(p), land.x(), land.z() + 120, 3); return new Vec3[] {g, new Vec3(land.x(), g.y + 4, land.z())}; });
        step(5, () -> server(mc, p -> p.server.overworld().setDayTime(17500)));
        view(mc, "city_night", 80, p -> new Vec3[] {new Vec3(land.x() + 70, 140, land.z() + 190), new Vec3(land.x(), 90, land.z())});
        step(5, () -> server(mc, p -> p.server.overworld().setDayTime(4000)));
    }

    private static void kun(Minecraft mc) {
        SpiritBeast[] beast = new SpiritBeast[1];
        view(mc, "sea", 80, p -> new Vec3[] {new Vec3(land.x() + 230, 76, land.z() + 290), new Vec3(land.x() + 500, 90, land.z() + 420)});
        step(20, () -> server(mc, p -> {
            beast[0] = Wilds.create(p.serverLevel(), SpiritBeast.Kind.CLOUD_KUN, Realm.SAINT, BlockPos.containing(p.position().add(18, 3, 6)));
            beast[0].setNoAi(true);
            p.serverLevel().addFreshEntity(beast[0]);
        }));
        for (int i = 0; i < 3; i++) { double a = i * 2.1 + 0.6; String n = "kun_" + i;
            step(12, () -> server(mc, p -> { Vec3 c = beast[0].position().add(0, 1.5, 0); look(p, p.serverLevel(), c.add(Math.sin(a) * 9, 2.5 - 2 * a / 5, Math.cos(a) * 9), c); }));
            step(4, () -> shot(mc, n)); }
        step(30, () -> server(mc, p -> {
            beast[0].discard();
            SpiritBeast b = Wilds.create(p.serverLevel(), SpiritBeast.Kind.CLOUD_KUN, Realm.SAINT, BlockPos.containing(p.position()));
            p.serverLevel().addFreshEntity(b);
            beast[0] = b;
        }));
        step(80, () -> { mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); server(mc, p -> { fly(p, false); p.startRiding(beast[0], true); }); });
        step(4, () -> shot(mc, "kun_ride"));
        step(10, () -> { mc.options.setCameraType(CameraType.FIRST_PERSON); EndlessHeavens.LOGGER.info("SHOTRUN riding: {} at {}", mc.player.isPassenger(), mc.player.position()); });
    }

    /** From a harbour of the Star Sea up to Open Heaven and back again. */
    private static void ship(Minecraft mc) {
        step(200, () -> { mc.options.hideGui = false; server(mc, p -> {
            BlockPos d = StarSea.map(p.server.getLevel(StarSea.KEY)).star(0, 0).dock();
            look(p, p.server.getLevel(StarSea.KEY), Vec3.atBottomCenterOf(d.offset(0, 1, 9)), Vec3.atCenterOf(d.offset(11, 1, 3)));
            fly(p, false);
        }); });
        step(15, () -> server(mc, StarSea::helm));
        step(4, () -> shot(mc, "ship0_helm"));
        step(60, () -> { mc.setScreen(null); server(mc, p -> { dev.endlessheavens.item.Purse.give(p, 100); StarSea.helm(p); dev.endlessheavens.map.WorldMap.travel(p, dev.endlessheavens.map.WorldMap.way(p, "dock", OpenHeaven.KEY)); }); });
        step(1, () -> { mc.setScreen(null); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); });
        for (int i = 0; i < 9; i++) { int k = i; step(55, () -> shot(mc, "ship" + (k + 1))); }
        int[] left = {50};
        step(20, () -> {
            boolean there = mc.level.dimension() == OpenHeaven.KEY && !mc.player.isPassenger();
            if (!there && left[0]-- > 0) ScreenshotRun.again();
            else EndlessHeavens.LOGGER.info(there ? "SHOTRUN arrived in Open Heaven at {}" : "SHOTRUN PROBLEM: not in Open Heaven but at {}", mc.player.position());
        });
        step(4, () -> shot(mc, "ship_there"));
        step(60, () -> { mc.options.setCameraType(CameraType.FIRST_PERSON); server(mc, StarSea::helm); });
        step(4, () -> shot(mc, "ship_back_helm"));
        step(60, () -> { mc.setScreen(null); server(mc, p -> { StarSea.helm(p); dev.endlessheavens.map.WorldMap.travel(p, dev.endlessheavens.map.WorldMap.way(p, "", StarSea.KEY)); }); });
        step(1, () -> mc.setScreen(null));
        int[] more = {50};
        step(20, () -> {
            boolean there = mc.level.dimension() == StarSea.KEY && !mc.player.isPassenger();
            if (!there && more[0]-- > 0) ScreenshotRun.again();
            else EndlessHeavens.LOGGER.info(there ? "SHOTRUN back in the Star Sea at {}" : "SHOTRUN PROBLEM: not back in the Star Sea but at {}", mc.player.position());
        });
        step(4, () -> shot(mc, "ship_home"));
    }

    private static void checks(Minecraft mc) {
        step(120, () -> server(mc, p -> {
            try {
                dev.endlessheavens.open.OpenTests.inTheGame(p);
            } catch (RuntimeException e) {
                EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: checks of Open Heaven", e);
            }
        }));
    }

    /** The real thing, with a player who runs from tear to tear. */
    private static void birth(Minecraft mc) {
        step(120, () -> { mc.setScreen(null); mc.options.hideGui = false; server(mc, p -> {
            CultivationLogic.advance(p, Realm.SAINT, Realm.STAGES - 1);
            Cultivation c = CultivationLogic.get(p);
            c.worldPart(WorldPart.GROUND, WorldPart.MEADOW);
            c.worldPart(WorldPart.SKY, 1);
            c.worldPart(WorldPart.HEART, WorldPart.DEEP);
            c.worldPart(WorldPart.LAW, WorldPart.CALM);
            BlockPos d = OpenHeaven.map(heaven(p)).land(0, 0).cradle();
            look(p, heaven(p), Vec3.atBottomCenterOf(d.offset(0, 0, 4)), Vec3.atCenterOf(d));
            fly(p, false);
            p.setGameMode(GameType.SURVIVAL);
        }); });
        step(20, () -> server(mc, p -> {
            Cultivation c = CultivationLogic.get(p);
            c.setProgress(c.requiredProgress());
            p.setHealth(p.getMaxHealth());
            EndlessHeavens.LOGGER.info("SHOTRUN barrier: {}", CultivationLogic.breakthroughBarrier(c));
            CultivationLogic.beginTribulation(p);
        }));
        step(50, () -> { mc.getToasts().clear(); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); });
        step(4, () -> shot(mc, "birth_a"));
        for (int i = 0; i < 26; i++) { int k = i; step(8, () -> server(mc, p -> {
                var t = WorldBirth.tears(p);
                if (!t.isEmpty()) { p.teleportTo(p.serverLevel(), t.getFirst().x, t.getFirst().y, t.getFirst().z, (float) Math.toDegrees(Math.atan2(p.getX() - middle.getX(), 0)) + k * 20, 25); }
            }));
            step(14, () -> { if (k % 2 == 0) shot(mc, "birth_b" + (char) ('a' + k / 2)); }); }
        int[] left = {140};
        step(5, () -> {
            server(mc, p -> { var t = WorldBirth.tears(p); if (!t.isEmpty()) p.setPos(t.getFirst()); if (!t.isEmpty()) p.connection.teleport(t.getFirst().x, t.getFirst().y, t.getFirst().z, 0, 20); });
            Cultivation c = mc.player.getData(EndlessHeavens.CULTIVATION);
            if (c.realm() != Realm.WORLD_CREATOR && left[0]-- > 0) ScreenshotRun.again();
            else EndlessHeavens.LOGGER.info(c.realm() == Realm.WORLD_CREATOR ? "SHOTRUN a world is born" : "SHOTRUN PROBLEM: no world is born, {} health", mc.player.getHealth());
        });
        step(30, () -> shot(mc, "birth_done"));
        step(60, () -> mc.setScreen(null));
        step(4, () -> shot(mc, "birth_after"));
        step(20, () -> { mc.options.setCameraType(CameraType.FIRST_PERSON); mc.setScreen(new dev.endlessheavens.client.screen.CultivationScreen()); });
        step(4, () -> shot(mc, "overview"));
        for (int i = 61; i < 63; i++) { int k = i;
            step(5, () -> { var s = dev.endlessheavens.client.screen.CultivationScreen.openGuide(); s.guidePage(k); mc.setScreen(s); });
            step(3, () -> shot(mc, "guide" + k)); }
        step(20, () -> { mc.setScreen(null); server(mc, CultivationLogic::tryBreakthrough); });
        step(4, () -> { shot(mc, "outside"); EndlessHeavens.LOGGER.info("SHOTRUN after the key: {}", mc.level.dimension().location()); });
    }

    /** One world of every kind of ground under every sky, at its smallest and at its largest. */
    private static void worlds(Minecraft mc) {
        for (int i = 0; i < 4; i++) {
            int k = i;
            String n = "world_" + "meadow lakes peaks embers".split(" ")[i];
            step(60, () -> { mc.options.hideGui = true; server(mc, p -> {
                if (InnerWorld.is(p.level())) InnerWorld.leave(p);
                Cultivation c = CultivationLogic.get(p);
                CultivationLogic.advance(p, Realm.WORLD_CREATOR, 0);
                c.worldPart(WorldPart.GROUND, k);
                c.worldPart(WorldPart.SKY, (k + 1) % 4);
                c.worldPart(WorldPart.HEART, k);
                c.worldPart(WorldPart.LAW, k);
                middle = InnerWorld.forShow(p, 1);
            }); });
            view(mc, n + "_1", 40, InnerWorld.KEY, p -> new Vec3[] {Vec3.atCenterOf(middle.offset(22, 14, 26)), Vec3.atCenterOf(middle.below(3))});
            step(420, () -> server(mc, p -> { InnerWorld.forShow(p, 5); }));
            view(mc, n + "_5", 60, InnerWorld.KEY, p -> new Vec3[] {Vec3.atCenterOf(middle.offset(75, 50, 85)), Vec3.atCenterOf(middle.below(6))});
            view(mc, n + "_in", 30, InnerWorld.KEY, p -> { Vec3 g = ground(p.server.getLevel(InnerWorld.KEY), middle.getX() + 14, middle.getZ() + 22, 2.5); return new Vec3[] {g, Vec3.atCenterOf(middle.offset(-14, 3, -20))}; });
            view(mc, n + "_hall", 30, InnerWorld.KEY, p -> new Vec3[] {Vec3.atCenterOf(middle.offset(-8, 14, -16)), Vec3.atCenterOf(middle.offset(-37, 5, -42))});
        }
    }
}
