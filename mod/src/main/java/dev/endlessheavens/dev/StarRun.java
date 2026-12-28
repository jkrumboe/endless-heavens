package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.star.StarMap;
import dev.endlessheavens.star.StarSea;
import dev.endlessheavens.star.StarShip;
import dev.endlessheavens.star.StarStorm;
import dev.endlessheavens.wild.Wilds;
import dev.endlessheavens.world.SpiritWorld;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Pictures of the Star Sea: one star of every kind, the docks, a journey by ship, the storm of a Saint and the beasts. */
final class StarRun {
    private static StarMap.Star star;
    private static BlockPos dock = BlockPos.ZERO;

    static void plan(Minecraft mc, String what) {
        step(40, () -> server(mc, p -> {
            p.setGameMode(GameType.CREATIVE);
            CultivationLogic.advance(p, Realm.DOMAIN_LORD, 2);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        }));
        if (what.equals("starbeasts")) step(120, () -> server(mc, p -> {
            try {
                dev.endlessheavens.star.StarTests.inTheGame(p);
                EndlessHeavens.LOGGER.info("SHOTRUN checks of the Star Sea passed");
            } catch (RuntimeException e) {
                EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: checks of the Star Sea", e);
            }
            CultivationLogic.advance(p, Realm.DOMAIN_LORD, 2);
        }));
        step(2, () -> mc.setScreen(null));
        if (what.endsWith("starship")) ship(mc);
        else if (what.equals("starcity")) kinds(mc, StarMap.Kind.HARBOUR, StarMap.Kind.BROKEN);
        else if (what.equals("starbeasts")) beasts(mc);
        else kinds(mc, StarMap.Kind.VERDANT, StarMap.Kind.EMBER, StarMap.Kind.FROST, StarMap.Kind.IRON, StarMap.Kind.BROKEN);
    }

    private static ServerLevel sea(ServerPlayer p) { return p.server.getLevel(StarSea.KEY); }
    private static void look(ServerPlayer p, ServerLevel l, Vec3 eye, Vec3 at) {
        p.teleportTo(l, eye.x, eye.y, eye.z, 0, 0);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at);
    }
    private static void view(Minecraft mc, String name, int wait, java.util.function.Function<ServerPlayer, Vec3[]> where) {
        step(wait, () -> { mc.options.hideGui = true; mc.setScreen(null); server(mc, p -> { Vec3[] v = where.apply(p); look(p, sea(p), v[0], v[1]); }); });
        step(4, () -> shot(mc, name));
    }
    private static Vec3 ground(ServerLevel l, double x, double z, double up) {
        l.getChunk(BlockPos.containing(x, 0, z));
        return new Vec3(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) x, (int) z) + up, z);
    }

    private static void kinds(Minecraft mc, StarMap.Kind... kinds) {
        for (StarMap.Kind kind : kinds) {
            String n = kind.id();
            step(5, () -> server(mc, p -> {
                p.server.overworld().setDayTime(4000);
                star = StarSea.map(sea(p)).around(0, 0, 4).stream().filter(s -> s.kind() == kind).findFirst().orElseThrow();
                EndlessHeavens.LOGGER.info("SHOTRUN star {} at {} {} {} radius {}", n, star.x(), star.y(), star.z(), star.radius());
            }));
            view(mc, n + "_far", 260, p -> new Vec3[] {new Vec3(star.x() + star.radius() * 1.25, star.y() + 60, star.z() + star.radius() * 1.7), new Vec3(star.x(), star.y() - 10, star.z())});
            view(mc, n + "_side", 60, p -> new Vec3[] {new Vec3(star.x() - 30, star.y() - 6, star.z() + star.radius() * 1.5), new Vec3(star.x(), star.y() - 8, star.z())});
            view(mc, n + "_dock", 60, p -> { BlockPos d = star.dock(); return new Vec3[] {new Vec3(d.getX() + 22, d.getY() + 12, d.getZ() + 24), new Vec3(d.getX(), d.getY(), d.getZ() - 8)}; });
            view(mc, n + "_ground", 60, p -> { Vec3 g = ground(sea(p), star.x() + 6, star.z() + star.radius() * 0.6, 5); return new Vec3[] {g, new Vec3(star.x(), star.y() + 6, star.z())}; });
            if (kind == StarMap.Kind.HARBOUR) {
                view(mc, n + "_top", 100, p -> new Vec3[] {new Vec3(star.x(), star.y() + 125, star.z() + 60), new Vec3(star.x(), star.y(), star.z())});
                view(mc, n + "_gate", 60, p -> { Vec3 g = ground(sea(p), star.x(), star.z() + 100, 4); return new Vec3[] {g, new Vec3(star.x(), star.y() + 8, star.z())}; });
                step(5, () -> server(mc, p -> p.server.overworld().setDayTime(17500)));
                view(mc, n + "_night", 60, p -> new Vec3[] {new Vec3(star.x() + 70, star.y() + 50, star.z() + 110), new Vec3(star.x(), star.y() + 4, star.z())});
            }
            if (kind == StarMap.Kind.BROKEN) view(mc, "void", 60, p -> new Vec3[] {new Vec3(star.x() + 430, 130, star.z() + 430), new Vec3(star.x() - 500, 170, star.z() - 300)});
        }
    }

    private static void ship(Minecraft mc) {
        step(200, () -> { mc.options.hideGui = true; server(mc, p -> {
            ServerLevel spirit = p.server.getLevel(SpiritWorld.KEY);
            dock = StarSea.spiritDock(spirit);
            spirit.setDayTime(4000);
            look(p, spirit, Vec3.atCenterOf(dock.offset(24, 14, 30)), Vec3.atCenterOf(dock));
        }); });
        step(4, () -> shot(mc, "a0_spirit_dock"));
        step(60, () -> server(mc, p -> look(p, p.serverLevel(), Vec3.atBottomCenterOf(dock.offset(0, 1, 2)), Vec3.atCenterOf(dock.offset(0, 1, 9)))));
        step(4, () -> shot(mc, "a1_helm"));
        step(15, () -> { mc.options.hideGui = false; server(mc, StarSea::helm); });
        step(4, () -> shot(mc, "a2_talk"));
        step(2, () -> mc.setScreen(null));
        step(118, () -> server(mc, p -> {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            Vec3 from = Vec3.atBottomCenterOf(dock).add(10.5, -0.4, 3.5);
            StarShip.call(p, from, List.of(from.add(0, 4, 40), from.add(0, 70, 150)), null, true);
        }));
        step(2, () -> server(mc, p -> look(p, p.serverLevel(), Vec3.atBottomCenterOf(dock.offset(0, 1, 9)), Vec3.atCenterOf(dock.offset(11, 1, 3)))));
        step(4, () -> shot(mc, "b0_ship"));
        step(60, () -> { mc.options.hideGui = true; mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); });
        for (int i = 0; i < 9; i++) { int k = i; step(45, () -> shot(mc, "b" + (k + 1) + "_journey")); }
        step(140, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        step(4, () -> shot(mc, "c0_arrived"));
        step(20, () -> { mc.options.hideGui = false; server(mc, p -> {
            EndlessHeavens.LOGGER.info("SHOTRUN arrived in {} at {}, a dock is at {}", p.level().dimension().location(), p.position(), StarSea.map(sea(p)).star(0, 0).dock());
            StarSea.helm(p);
        }); });
        step(4, () -> shot(mc, "c1_chart"));
        step(2, () -> mc.setScreen(null));
        step(120, () -> { mc.options.hideGui = true; server(mc, p -> {
            StarMap map = StarSea.map(p.serverLevel());
            StarMap.Star here = map.star(0, 0), to = map.around(p.getX(), p.getZ(), 2).stream().filter(s -> !s.equals(here)).findFirst().orElseThrow();
            star = to;
            StarSea.sail(p, Vec3.atBottomCenterOf(here.dock()).add(10.5, -0.4, 3.5), to);
        }); });
        step(20, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); });
        for (int i = 0; i < 8; i++) { int k = i; step(85, () -> shot(mc, "d" + k + "_to_next")); }
        int[] left = {60};
        step(20, () -> {
            boolean there = !mc.player.isPassenger() && mc.player.blockPosition().distManhattan(star.dock()) < 6;
            if (!there && left[0]-- > 0) again();
            else EndlessHeavens.LOGGER.info(there ? "SHOTRUN landed at {}, the dock is at {}" : "SHOTRUN PROBLEM: not there but at {}, the dock is at {}", mc.player.position(), star.dock());
        });
        step(4, () -> shot(mc, "d9_landed"));
    }
    private static void again() { ScreenshotRun.again(); }

    private static final List<SpiritBeast> herd = new ArrayList<>();
    private static void beasts(Minecraft mc) {
        step(200, () -> { mc.options.hideGui = true; server(mc, p -> {
            star = StarSea.map(sea(p)).around(0, 0, 4).stream().filter(s -> s.kind() == StarMap.Kind.FROST).findFirst().orElseThrow();
            sea(p).setDayTime(4000);
            Vec3 g = ground(sea(p), star.x() + 8, star.z() + star.radius() * 0.7, 3);
            look(p, sea(p), g, g.add(0, -1, -6));
        }); });
        step(30, () -> server(mc, p -> {
            int i = 0;
            for (SpiritBeast.Kind k : new SpiritBeast.Kind[] {SpiritBeast.Kind.ASTRAL_LION, SpiritBeast.Kind.VOID_RAY}) {
                Vec3 at = ground(p.serverLevel(), p.getX() - 3 + 6 * i, p.getZ() - 6, k == SpiritBeast.Kind.VOID_RAY ? 1.5 : 0);
                SpiritBeast b = Wilds.create(p.serverLevel(), k, Realm.SAINT, BlockPos.containing(at));
                b.setNoAi(true);
                b.setYRot(i == 0 ? -30 : 40);
                b.setYBodyRot(b.getYRot());
                b.setYHeadRot(b.getYRot());
                p.serverLevel().addFreshEntity(b);
                herd.add(b);
                i++;
            }
        }));
        for (int i = 0; i < 2; i++) { int k = i; for (int side = 0; side < 3; side++) { double a = side * 1.9 + 0.4; String n = "beast" + i + "_" + side;
            step(12, () -> server(mc, p -> { Vec3 c = herd.get(k).position().add(0, 0.8, 0); look(p, p.serverLevel(), c.add(Math.sin(a) * 4, 0.6, Math.cos(a) * 4), c); }));
            step(4, () -> shot(mc, n)); } }
        step(20, () -> server(mc, p -> {
            herd.forEach(net.minecraft.world.entity.Entity::discard);
            CultivationLogic.advance(p, Realm.DOMAIN_LORD, 8);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            Vec3 g = ground(p.serverLevel(), star.x() + 8, star.z() + star.radius() * 0.7, 0);
            look(p, p.serverLevel(), g, g.add(0, -4, -10));
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            CultivationLogic.beginTribulation(p);
        }));
        step(1, () -> mc.getToasts().clear());
        step(2, () -> { mc.options.hideGui = false; mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); });
        for (int i = 0; i < 10; i++) { int k = i; step(17, () -> shot(mc, "storm" + k)); }
        for (int i = 59; i < 61; i++) { int k = i;
            step(5, () -> { var s = dev.endlessheavens.client.screen.CultivationScreen.openGuide(); s.guidePage(k); mc.setScreen(s); });
            step(3, () -> shot(mc, "guide" + k)); }
    }
}
