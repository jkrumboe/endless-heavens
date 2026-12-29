package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.*;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.client.screen.DialogueScreen;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationEvents;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.own.OwnSectDialogues;
import dev.endlessheavens.own.OwnSects;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.technique.Techniques;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import org.lwjgl.glfw.GLFW;

/** Two real games on one computer: one opens its world to the network, the other joins. Run with tools/multi.sh */
final class MultiRun {
    private static final int PORT = 25577;
    private static final Path READY = Path.of(System.getProperty("endlessheavens.multiReady", "multi-ready"));

    static boolean hostReady() { return Files.exists(READY); }

    static void connect(Minecraft mc) {
        ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString("127.0.0.1:" + PORT), new ServerData("test", "127.0.0.1:" + PORT, ServerData.Type.OTHER), false, null);
    }

    private static void check(String what, boolean ok) { EndlessHeavens.LOGGER.info("SHOTRUN multi {}: {}", ok ? "ok" : "PROBLEM", what); }

    private static void both(Minecraft mc, BiConsumer<ServerPlayer, ServerPlayer> action) {
        server(mc, host -> host.server.getPlayerList().getPlayers().stream().filter(p -> p != host).findFirst().ifPresentOrElse(guest -> action.accept(host, guest), () -> check("guest is here", false)));
    }

    /** The guest acts at fixed moments after joining, so the host waits for the join and then checks in between. */
    static void host(Minecraft mc) {
        step(20, () -> mc.getSingleplayerServer().execute(() -> {
            mc.getSingleplayerServer().setUsesAuthentication(false); // test accounts
            check("world opened", mc.getSingleplayerServer().publishServer(GameType.SURVIVAL, false, PORT));
            try {
                Files.writeString(READY, "ready");
            } catch (java.io.IOException e) {
                check("ready file", false);
            }
        }));
        step(20, () -> { if (mc.getSingleplayerServer().getPlayerCount() < 2) again(); });
        step(20, () -> both(mc, (host, guest) -> { // both talk to the same person on the road, and each of them can sit down once
            var t = dev.endlessheavens.road.Travellers.create(host.serverLevel(), guest.blockPosition().offset(2, 0, 0), 5, Realm.BODY_TEMPERING);
            t.camp();
            for (ServerPlayer p : java.util.List.of(host, guest)) {
                p.teleportTo(t.getX() + 1, t.getY(), t.getZ() + 1);
                dev.endlessheavens.road.Travellers.talk(p, t);
                var fire = dev.endlessheavens.sect.Dialogue.options(p).stream().filter(o -> o.text().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents c && c.getKey().endsWith("option.sit_down")).findFirst();
                check("a place at the fire for " + p.getGameProfile().getName(), fire.isPresent());
                if (fire.isPresent()) dev.endlessheavens.sect.Dialogue.choose(p, dev.endlessheavens.sect.Dialogue.options(p).indexOf(fire.get()));
            }
            dev.endlessheavens.city.Ranking.turn(host.server);
            check("both hear the news", dev.endlessheavens.city.News.rumour(host) != null && dev.endlessheavens.city.News.rumour(guest) != null);
            t.discard();
            // Two disciples of the same person: each has their own lessons, and one leaving does not end the other
            for (ServerPlayer p : java.util.List.of(host, guest)) dev.endlessheavens.heart.Masters.accept(p, 4);
            var mine = dev.endlessheavens.heart.Hearts.of(host);
            var theirs = dev.endlessheavens.heart.Hearts.of(guest);
            var one = dev.endlessheavens.heart.Masters.appear(host, 4);
            var two = dev.endlessheavens.heart.Masters.appear(guest, 4);
            check("each has their own time with the master", one != two && one.isAlive() && two.isAlive() && mine.hasMaster() && theirs.hasMaster());
            dev.endlessheavens.road.Travellers.talk(guest, two);
            choose(guest, "option.next_lesson");
            check("lessons are counted for each alone", theirs.progress == 0 && mine.progress == -1);
            dev.endlessheavens.heart.Hearts.blood(guest);
            check("the guilt of one is not the guilt of the other", mine.blood == 0 && mine.amends == 0 && theirs.blood == 1 && theirs.amends > 0);
            one.discard();
            two.discard();
        }));
        step(60, () -> both(mc, (host, guest) -> {
            CultivationLogic.advance(host, Realm.GOLDEN_CORE, 0);
            CultivationLogic.advance(guest, Realm.QI_AWAKENING, 1);
            CultivationEvents.fill(guest);
            guest.teleportTo(host.getX(), host.getY(), host.getZ() + 4);
            guest.setYRot(180);
            guest.connection.teleport(guest.getX(), guest.getY(), guest.getZ(), 180, 0);
            host.connection.teleport(host.getX(), host.getY(), host.getZ(), 0, 0);
        }));
        // t = 60: the guest sits down
        step(60, () -> { });
        step(20, () -> both(mc, (host, guest) -> {
            check("guest meditates with the key", CultivationLogic.isMeditating(guest));
            check("both got their handbook", host.getInventory().countItem(dev.endlessheavens.item.ModItems.HANDBOOK.get()) == 1 && guest.getInventory().countItem(dev.endlessheavens.item.ModItems.HANDBOOK.get()) == 1);
            check("players keep separate progress", CultivationLogic.get(host).realm() == Realm.GOLDEN_CORE && CultivationLogic.get(guest).realm() == Realm.QI_AWAKENING);
        }));
        step(5, () -> shot(mc, "m1_host_sees_guest"));
        step(20, () -> both(mc, (host, guest) -> {
            guest.stopRiding();
            float before = guest.getHealth();
            check("strangers can fight", Techniques.canHit(host, guest));
            BlockPos banner = host.blockPosition().east(3);
            host.serverLevel().setBlockAndUpdate(banner, ModBlocks.SECT_BANNER.get().defaultBlockState());
            OwnSect s = OwnSects.found(host, banner, "Two Rivers Sect");
            s.stones = 30;
            OwnSects.answer(host.server, s, OwnSects.applicant(host.server, s), true);
            OwnSects.tick(host.server, s);
            OwnSectDialogues.banner(host, banner);
            choose(host, "own.more");
            choose(host, "own.invite");
        }));
        step(60, () -> mc.setScreen(null)); // the guest answers the invitation
        step(10, () -> both(mc, (host, guest) -> {
            check("guest accepted the invitation", OwnSects.together(host, guest));
            check("members do not hit each other", !Techniques.canHit(host, guest) && !Techniques.canHit(guest, host));
        }));
        step(20, () -> press(GLFW.GLFW_KEY_H)); // the guest should see the sword
        step(20, () -> both(mc, (host, guest) -> check("host flies", CultivationLogic.get(host).flying)));
        step(5, () -> shot(mc, "m3_host_flying"));
        step(60, () -> { });
        step(60, () -> both(mc, (host, guest) -> { // a beast carries the guest through the air
            CultivationLogic.get(guest).set(Realm.GOLDEN_CORE, 0);
            var crane = dev.endlessheavens.wild.Wilds.create(host.serverLevel(), dev.endlessheavens.entity.SpiritBeast.Kind.CLOUD_CRANE, Realm.QI_AWAKENING, guest.blockPosition());
            host.serverLevel().addFreshEntity(crane);
            dev.endlessheavens.wild.Companions.bind(guest, crane);
            guest.startRiding(crane, true);
        }));
        step(5, () -> both(mc, (host, guest) -> check("the server knows that the crane flies", guest.getVehicle() != null && guest.getVehicle().isNoGravity() && guest.getY() > host.getY() + 2 && !dev.endlessheavens.wild.Companions.herd(guest).all.isEmpty() && dev.endlessheavens.wild.Companions.herd(host).all.isEmpty())));
        step(160, () -> shot(mc, "m6_host_sees_crane"));
        step(60, () -> both(mc, (host, guest) -> { // one of them may command a ship, the other one only stands close
            CultivationLogic.get(host).set(Realm.DOMAIN_LORD, 0);
            guest.stopRiding();
            var spirit = host.server.getLevel(dev.endlessheavens.world.SpiritWorld.KEY);
            var dock = dev.endlessheavens.star.StarSea.spiritDock(spirit);
            for (ServerPlayer p : java.util.List.of(host, guest)) {
                dev.endlessheavens.cultivation.Flight.stop(p, false);
                p.teleportTo(spirit, dock.getX() + (p == host ? 0.5 : 2.5), dock.getY(), dock.getZ() + 2.5, 0, 0);
            }
            dev.endlessheavens.item.Purse.give(host, 50);
        }));
        step(100, () -> both(mc, (host, guest) -> {
            dev.endlessheavens.star.StarSea.helm(host);
            dev.endlessheavens.map.WorldMap.travel(host, dev.endlessheavens.map.WorldMap.way(host, "", dev.endlessheavens.star.StarSea.KEY));
        }));
        int[] left = {80};
        step(10, () -> {
            boolean there = mc.player.getVehicle() instanceof dev.endlessheavens.star.StarShip ship && ship.getPassengers().size() == 2;
            if (!there && left[0]-- > 0) again();
            else check("both are on board", there);
        });
        step(10, () -> { left[0] = 100; mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); });
        step(5, () -> shot(mc, "m8_host_on_ship"));
        step(20, () -> { if (!(dev.endlessheavens.star.StarSea.is(mc.level) && !mc.player.isPassenger() && mc.player.onGround()) && left[0]-- > 0) again(); /* not in the moment between two ships */ });
        step(10, () -> both(mc, (host, guest) -> check("both have landed in the Star Sea", dev.endlessheavens.star.StarSea.is(host.level()) && host.level() == guest.level() && !guest.isPassenger() && host.distanceToSqr(guest) < 100 && host.onGround() && guest.onGround())));
        step(20, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        step(60, () -> both(mc, (host, guest) -> { // one of them carries a world, the other one is asked in
            var c = CultivationLogic.get(host);
            CultivationLogic.advance(host, Realm.WORLD_CREATOR, 0);
            for (var part : dev.endlessheavens.open.WorldPart.values()) c.worldPart(part, 1);
            guest.teleportTo(host.serverLevel(), host.getX() + 1, host.getY(), host.getZ(), 0, 0);
            CultivationLogic.tryBreakthrough(host);
        }));
        step(20, () -> both(mc, (host, guest) -> {
            check("the host is in their own world", dev.endlessheavens.open.InnerWorld.is(host.level()) && !dev.endlessheavens.open.InnerWorld.is(guest.level()));
            choose(guest, "world.follow");
        }));
        step(10, () -> { mc.setScreen(null); both(mc, (host, guest) -> check("the guest has followed", dev.endlessheavens.open.InnerWorld.is(guest.level()) && guest.distanceTo(host) < 40)); });
        step(5, () -> shot(mc, "n0_host_world"));
        step(60, () -> both(mc, (host, guest) -> CultivationLogic.tryBreakthrough(host)));
        step(20, () -> both(mc, (host, guest) -> {
            check("the host is outside and the guest may stay", dev.endlessheavens.star.StarSea.is(host.level()) && dev.endlessheavens.open.InnerWorld.is(guest.level()));
            dev.endlessheavens.open.InnerWorld.leave(guest);
            var ring = dev.endlessheavens.item.ModItems.RINGS.get(dev.endlessheavens.item.RingItem.Rank.BRONZE).get().getDefaultInstance();
            for (int i = 0; i < 5; i++) dev.endlessheavens.item.RingItem.store(ring, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 64), 64, false);
            guest.getInventory().selected = 0;
            guest.getInventory().setItem(0, ring);
            ring.use(guest.level(), guest, net.minecraft.world.InteractionHand.MAIN_HAND);
        }));
        step(200, () -> both(mc, (host, guest) -> check("the guest is back where they came from", dev.endlessheavens.star.StarSea.is(guest.level()) && guest.distanceTo(host) < 12)));
        step(20, () -> check("the crane has left with the guest", mc.getSingleplayerServer().overworld().getEntitiesOfClass(dev.endlessheavens.entity.SpiritBeast.class, mc.player.getBoundingBox().inflate(150), b -> b.master() != null).isEmpty()));
        step(5, () -> check("guest left in peace", mc.getSingleplayerServer().getPlayerCount() == 1));
    }

    private static void choose(ServerPlayer p, String key) {
        var options = Dialogue.options(p);
        for (int i = 0; i < options.size(); i++) {
            if (options.get(i).text().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().equals("dialogue.endlessheavens." + key)) {
                Dialogue.choose(p, i);
                return;
            }
        }
        check("answer " + key, false);
    }

    static void guest(Minecraft mc) {
        step(5, () -> { if (mc.player.getData(EndlessHeavens.CULTIVATION).realm() != Realm.QI_AWAKENING) again(); }); // until the host has set things up
        step(30, () -> mc.setScreen(null)); // the talk at the fire is over
        step(40, () -> press(GLFW.GLFW_KEY_V));
        step(5, () -> { log(mc); shot(mc, "m2_guest_meditating"); });
        step(3, () -> { if (!(mc.screen instanceof DialogueScreen)) again(); });
        step(10, () -> shot(mc, "m4_invitation"));
        step(10, () -> { mc.setScreen(null); dev.endlessheavens.network.Network.send(dev.endlessheavens.network.Network.Action.DIALOGUE, 0, 0); });
        step(150, () -> { });
        step(5, () -> {
            Cultivation c = mc.player.getData(EndlessHeavens.CULTIVATION);
            check("guest knows the sect", c.standing.own != null && c.standing.own.getString("name").equals("Two Rivers Sect"));
            mc.player.setXRot(-25);
        });
        step(5, () -> shot(mc, "m5_guest_sees_flight"));
        step(5, () -> { if (!(mc.player.getVehicle() instanceof dev.endlessheavens.entity.SpiritBeast)) again(); });
        step(110, () -> { mc.player.setXRot(-20); mc.options.keyUp.setDown(true); mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); });
        step(5, () -> { shot(mc, "m7_guest_on_crane"); check("the guest rides far: " + mc.player.blockPosition().toShortString(), mc.player.getVehicle() != null); mc.options.keyUp.setDown(false); });
        step(50, () -> { if (!(mc.player.getVehicle() instanceof dev.endlessheavens.star.StarShip)) again(); });
        step(5, () -> shot(mc, "m9_guest_on_ship"));
        step(20, () -> { if (!dev.endlessheavens.star.StarSea.is(mc.level) || mc.player.isPassenger() || !mc.player.onGround()) again(); });
        step(5, () -> { shot(mc, "m9_guest_landed"); check("the guest knows the stars", mc.player.getData(EndlessHeavens.CULTIVATION).starSeed != 0); });
        step(20, () -> { if (!dev.endlessheavens.open.InnerWorld.is(mc.level)) again(); });
        step(10, () -> { mc.setScreen(null); shot(mc, "n1_guest_in_world"); });
        step(20, () -> { if (dev.endlessheavens.open.InnerWorld.is(mc.level)) again(); });
        step(5, () -> { if (!(mc.screen instanceof dev.endlessheavens.client.screen.RingScreen)) again(); });
        step(15, () -> {
            var heaps = dev.endlessheavens.item.RingItem.in(mc.player.getInventory().getItem(0)).heaps();
            check("the guest sees one heap of 320: " + heaps, heaps.size() == 1 && heaps.getFirst().count() == 320);
            dev.endlessheavens.network.Network.send(dev.endlessheavens.network.Network.Action.RING, dev.endlessheavens.item.RingMenu.Act.TAKE.ordinal(), 0);
        });
        step(15, () -> {
            check("the guest holds a stack from it", mc.player.containerMenu.getCarried().getCount() == 64 && dev.endlessheavens.item.RingItem.in(mc.player.getInventory().getItem(0)).heaps().getFirst().count() == 256);
            dev.endlessheavens.network.Network.send(dev.endlessheavens.network.Network.Action.RING, dev.endlessheavens.item.RingMenu.Act.STORE.ordinal(), 0);
        });
        step(5, () -> {
            check("and puts it back", mc.player.containerMenu.getCarried().isEmpty() && dev.endlessheavens.item.RingItem.in(mc.player.getInventory().getItem(0)).heaps().getFirst().count() == 320);
            mc.player.closeContainer();
            dev.endlessheavens.network.Network.send(dev.endlessheavens.network.Network.Action.MAP, 0, 0);
        });
        step(5, () -> { if (!(mc.screen instanceof dev.endlessheavens.client.screen.MapScreen)) again(); });
        step(5, () -> { check("the guest has a map with stars", mc.screen instanceof dev.endlessheavens.client.screen.MapScreen s && s.entries().stream().anyMatch(e -> e.kind().equals("star"))); shot(mc, "n2_guest_map"); });
        step(10, () -> mc.setScreen(null));
    }
}
