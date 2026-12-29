package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.client.EndlessHeavensClient;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.RobeItem;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.craft.WeaponSoul;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.open.HeavenMap;
import dev.endlessheavens.open.InnerWorld;
import dev.endlessheavens.open.OpenHeaven;
import dev.endlessheavens.open.WorldPart;
import dev.endlessheavens.star.StarMap;
import dev.endlessheavens.star.StarSea;
import dev.endlessheavens.star.StarShip;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import dev.endlessheavens.wild.Wilds;
import dev.endlessheavens.world.SpiritWorld;
import java.io.File;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Pictures for the page of the mod, from a camera that stands anywhere. gradlew runClientTour -Pbig -Ponly=poster_open, _sky, _star, _home, _arts or _world */
final class PosterRun {
    private static volatile Vec3 eye = Vec3.ZERO, at = Vec3.ZERO;
    private static BlockPos middle = BlockPos.ZERO;
    private static HeavenMap.Land land;
    private static ArmorStand camera;

    static void plan(Minecraft mc, String only) {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(PosterRun::quiet);
        step(60, () -> {
            mc.options.hideGui = true;
            mc.options.renderDistance().set(24);
            mc.options.broadcastOptions(); // or the server goes on sending only what it was asked for before
            mc.options.bobView().set(false);
            mc.options.fovEffectScale().set(0.0);
            mc.options.fov().set(60);
            server(mc, p -> {
                p.setGameMode(GameType.CREATIVE);
                p.serverLevel().setWeatherParameters(1000000, 0, false, false);
                CultivationLogic.advance(p, Realm.WORLD_CREATOR, 1);
                CultivationLogic.get(p).setRoot(SpiritRoot.WATER);
                dress(p, RobeItem.Set.CLOUD, RobeItem.Piece.MANTLE, WeaponItem.Kind.CLOUD_PARTING_SWORD);
                fly(p, true);
            });
        });
        switch (only) {
            case "poster_open" -> open(mc);
            case "poster_view" -> view(mc);
            case "poster_garden" -> garden(mc);
            case "poster_sky" -> sky(mc);
            case "poster_star" -> star(mc);
            case "poster_home" -> home(mc);
            case "poster_arts" -> arts(mc);
            case "poster_shapes" -> shapes(mc, false);
            case "poster_shapes_huge" -> shapes(mc, true);
            default -> world(mc);
        }
    }

    private static void quiet(net.neoforged.neoforge.client.event.RenderNameTagEvent e) { e.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE); }

    // --- People ---

    private static void dress(LivingEntity e, RobeItem.Set set, RobeItem.Piece robe, WeaponItem.Kind weapon) {
        for (var p : RobeItem.Piece.COMMON) if (p.set() == set) e.setItemSlot(p.type().getSlot(), fine(p.stack()));
        if (robe != null) e.setItemSlot(EquipmentSlot.CHEST, fine(robe.stack()));
        if (weapon != null) e.setItemSlot(EquipmentSlot.MAINHAND, fine(weapon.stack()));
    }
    private static ItemStack fine(ItemStack s) {
        s.set(ModItems.SOUL.get(), new WeaponSoul(3, 300, 1));
        return Quality.HEAVENLY.on(s);
    }
    private static void fly(ServerPlayer p, boolean on) {
        p.getAbilities().flying = on;
        p.onUpdateAbilities();
    }
    private static float yaw(Vec3 from, Vec3 to) { return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z)); }
    private static void put(ServerPlayer p, ServerLevel l, Vec3 where, Vec3 towards, boolean flying) {
        p.teleportTo(l, where.x, where.y, where.z, yaw(where, towards), 4);
        fly(p, flying);
    }
    /** The sword is under the feet. */
    private static void ride(Minecraft mc, boolean on) { EndlessHeavensClient.setFlying(new Network.FlightPayload(mc.player.getId(), on)); }

    // --- Camera ---

    /** where: for the server, gives where the camera stands and what it looks at. */
    private static void aim(Minecraft mc, int wait, Function<ServerPlayer, Vec3[]> where) {
        step(6, () -> server(mc, p -> { Vec3[] v = where.apply(p); eye = v[0]; at = v[1]; }));
        step(wait, () -> look(mc));
    }
    private static void look(Minecraft mc) {
        if (camera == null || camera.level() != mc.level) camera = new ArmorStand(mc.level, eye.x, eye.y, eye.z);
        Vec3 d = at.subtract(eye), feet = eye.subtract(0, camera.getEyeHeight(), 0);
        float turn = yaw(eye, at), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        camera.moveTo(feet.x, feet.y, feet.z, turn, pitch);
        camera.yRotO = turn;
        camera.xRotO = pitch;
        camera.yHeadRot = camera.yHeadRotO = turn;
        mc.setCameraEntity(camera);
    }
    private static void take(Minecraft mc, String name) {
        step(3, () -> { mc.setScreen(null); mc.getToasts().clear(); mc.particleEngine.getClass(); });
        step(3, () -> shot(mc, name));
    }
    private static int calm, drawn, tries;
    /** Goes on only when all land around the player is there and has been drawn, or the pictures end in empty sky. */
    private static void ready(Minecraft mc) {
        step(1, () -> { calm = 0; tries = 0; });
        step(10, () -> {
            int r = mc.options.renderDistance().get() - 1, missing = 0;
            var there = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().level().dimension();
            if (mc.level == null || mc.level.dimension() != there || mc.screen != null) missing = -1;
            else {
                var m = mc.player.chunkPosition();
                for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (x * x + z * z <= r * r && !mc.level.getChunkSource().hasChunk(m.x + x, m.z + z)) missing++;
            }
            int now = mc.levelRenderer.countRenderedSections();
            calm = missing == 0 && mc.levelRenderer.hasRenderedAllSections() && Math.abs(now - drawn) <= 2 ? calm + 1 : 0;
            drawn = now;
            if (tries % 60 == 59) EndlessHeavens.LOGGER.info("SHOTRUN waiting: {} chunks missing, {} sections drawn", missing, now);
            if (calm < 4 && ++tries < 500) ScreenshotRun.again();
            else EndlessHeavens.LOGGER.info("SHOTRUN {} after {} looks: {} chunks missing, {} sections drawn", calm < 4 ? "PROBLEM: not ready" : "ready", tries, missing, now);
        });
    }
    private static void picture(Minecraft mc, String name, int wait, Function<ServerPlayer, Vec3[]> where) {
        aim(mc, wait, where);
        ready(mc);
        take(mc, name);
    }
    /** A picture without the player, who waits behind the camera. */
    private static void away(Minecraft mc, String name, Function<ServerPlayer, Vec3[]> where) {
        step(20, () -> { ride(mc, false); server(mc, p -> { Vec3[] v = where.apply(p); put(p, p.serverLevel(), v[0].subtract(v[1].subtract(v[0]).normalize().scale(9)), v[1], true); }); });
        picture(mc, name, 20, where);
    }
    /** Six pictures around one point, for the title screen. Only the eyes of the player can turn for it. */
    private static void around(Minecraft mc, String name, Function<ServerPlayer, Vec3[]> where) {
        step(100, () -> { ride(mc, false); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); mc.setCameraEntity(mc.player); server(mc, p -> { Vec3[] v = where.apply(p); put(p, p.serverLevel(), v[0], v[1], true); }); });
        // Everything around has to be drawn once before, or there are holes.
        for (int i = 0; i < 10; i++) { int k = i; step(5, () -> { mc.player.setYRot(k * 45); mc.player.setXRot(k < 8 ? 15 : 88); }); ready(mc); }
        step(6, () -> { mc.player.setYRot(180); mc.player.setXRot(0); mc.player.yRotO = 180; mc.player.xRotO = 0; });
        step(4, () -> {
            File f = new File(mc.gameDirectory, name);
            new File(f, "screenshots").mkdirs();
            mc.grabPanoramixScreenshot(f, 1024, 1024);
        });
    }
    private static Vec3 ground(ServerLevel l, double x, double z, double up) {
        l.getChunk(BlockPos.containing(x, 0, z));
        return new Vec3(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z)) + up, z);
    }
    private static Vec3[] v(Vec3 a, Vec3 b) { return new Vec3[] {a, b}; }

    // --- Scenes ---

    private static void open(Minecraft mc) {
        Vec3[] c = new Vec3[1];
        step(200, () -> server(mc, p -> {
            ServerLevel l = p.server.getLevel(OpenHeaven.KEY);
            p.server.overworld().setDayTime(17200);
            land = OpenHeaven.map(l).land(0, 0);
            c[0] = new Vec3(land.x(), 0, land.z());
            put(p, l, c[0].add(-6, 124, 128), c[0].add(0, 124, 0), true);
        }));
        step(20, () -> ride(mc, true));
        picture(mc, "hero_night", 30, p -> v(p.position().add(4.2, 2.6, 7.5), p.position().add(-0.5, 0.6, -8)));
        picture(mc, "hero_night_wide", 10, p -> v(p.position().add(5, 1.2, 9), p.position().add(2.5, 2.2, -8)));
        picture(mc, "hero_night_front", 10, p -> v(p.position().add(2.8, 0.6, -4.2), p.position().add(0, 1.2, 0)));
        around(mc, "pano_night", p -> v(c[0].add(0, 108, 66), c[0].add(0, 108, 0)));
        away(mc, "open_night", p -> v(c[0].add(60, 122, 170), c[0].add(0, 96, 0)));
        step(200, () -> server(mc, p -> p.server.overworld().setDayTime(4000)));
        away(mc, "open_day", p -> v(c[0].add(-62, 118, 168), c[0].add(0, 92, 0)));
        step(60, () -> server(mc, p -> put(p, p.serverLevel(), ground(p.serverLevel(), c[0].x - 1.5, c[0].z + 57, 0), c[0], false)));
        step(20, () -> ride(mc, false));
        picture(mc, "street", 30, p -> v(p.position().add(2.4, 1.9, 4.2), p.position().add(0.6, 2.4, -6)));
        picture(mc, "street_front", 10, p -> v(p.position().add(1.4, 1.3, -3.4), p.position().add(0, 1.25, 0)));
        step(80, () -> server(mc, p -> { BlockPos d = land.dock(); put(p, p.serverLevel(), new Vec3(d.getX() + 40, d.getY() + 7, d.getZ() + 60), Vec3.atCenterOf(d), true); }));
        SpiritBeast[] b = new SpiritBeast[1];
        step(60, () -> server(mc, p -> {
            b[0] = Wilds.create(p.serverLevel(), SpiritBeast.Kind.CLOUD_KUN, Realm.SAINT, BlockPos.containing(p.position()));
            b[0].setNoAi(true);
            p.serverLevel().addFreshEntity(b[0]);
            b[0].moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
            fly(p, false);
            p.startRiding(b[0], true);
        }));
        picture(mc, "kun", 40, p -> { Vec3 k = b[0].position(); return v(k.add(9, 3.4, 12), k.add(-1, 1.5, -4)); });
        picture(mc, "kun_side", 10, p -> { Vec3 k = b[0].position(); return v(k.add(12, 2, 1), k.add(0, 1.5, 0)); });
    }

    /** Only what is behind the title screen. */
    private static void view(Minecraft mc) {
        Vec3[] c = new Vec3[1];
        step(200, () -> server(mc, p -> {
            ServerLevel l = p.server.getLevel(OpenHeaven.KEY);
            p.server.overworld().setDayTime(17200);
            land = OpenHeaven.map(l).land(0, 0);
            c[0] = new Vec3(land.x(), 0, land.z());
            put(p, l, c[0].add(0, 108, 66), c[0], true);
        }));
        around(mc, "pano_night", p -> v(c[0].add(0, 108, 66), c[0].add(0, 108, 0)));
    }

    /** Things side by side that have to look as if one hand had made them: herbs of every age, ores, a front of a house, beasts and people. */
    private static void garden(Minecraft mc) {
        BlockPos[] o = new BlockPos[1];
        step(100, () -> server(mc, p -> {
            ServerLevel l = p.serverLevel();
            l.setDayTime(3000);
            l.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, p.server);
            o[0] = p.blockPosition().atY(180);
            BlockPos b = o[0];
            var B = dev.endlessheavens.block.ModBlocks.HERBS;
            for (int x = -16; x <= 24; x++) for (int z = -16; z <= 16; z++) l.setBlock(b.offset(x, -1, z), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            int i = 0;
            for (var h : B) { for (int a = 0; a < 4; a++) l.setBlock(b.offset(i * 2 - 8, 0, -a * 2), h.get().defaultBlockState().setValue(dev.endlessheavens.block.HerbBlock.AGE, a), 2); i++; }
            String[] ores = {"spirit_stone_ore", "deepslate_spirit_stone_ore", "radiant_spirit_stone_ore", "star_iron_ore"}, rock = {"stone", "deepslate", "stone", "deepslate"};
            for (int k = 0; k < 4; k++) for (int x = 0; x < 5; x++) for (int y = 0; y < 4; y++) for (int z = 0; z < 2; z++) l.setBlock(b.offset(-14 + k * 5 + x, y, 9 + z), block((x * 3 + y * 5 + k + z * 2) % 4 == 1 ? "endlessheavens:" + ores[k] : "minecraft:" + rock[k]), 2);
            String[] front = {"city_bricks", "carved_marble", "white_marble", "flagstones", "carved_flagstones", "white_plaster", "timbered_plaster", "vermilion_wall", "painted_beam", "vermilion_pillar", "gilded_pillar", "lacquer_pillar", "azure_tiles", "gold_tiles", "jade_tiles", "crimson_tiles", "gray_tiles", "lattice_window"};
            for (int k = 0; k < front.length; k++) for (int x = 0; x < 2; x++) for (int y = 0; y < 2; y++) l.setBlock(b.offset(-14 + (k % 9) * 3 + x, k / 9 * 3 + y, -14), block("endlessheavens:" + front[k]), 2);
            int n = 0;
            for (var kind : SpiritBeast.Kind.values()) {
                if (kind == SpiritBeast.Kind.CLOUD_KUN) continue;
                var beast = Wilds.create(l, kind, Realm.QI_AWAKENING, b);
                beast.setNoAi(true); l.addFreshEntity(beast);
                beast.moveTo(b.getX() + 17.5 + n % 3 * 3, b.getY(), b.getZ() - 8 + n / 3 * 4, 90, 0); beast.setYHeadRot(90); beast.setYBodyRot(90); n++;
            }
            put(p, l, Vec3.atCenterOf(b).add(0, 14, 0), Vec3.atCenterOf(b), true);
        }));
        step(5, () -> { mc.options.renderDistance().set(8); mc.options.broadcastOptions(); });
        Function<ServerPlayer, Vec3> c = p -> Vec3.atBottomCenterOf(o[0]);
        picture(mc, "herbs", 60, p -> v(c.apply(p).add(0, 5.5, 6.5), c.apply(p).add(0, 0, -3)));
        for (int i = 0; i < 3; i++) { int k = i; picture(mc, "herbs_" + k, 10, p -> v(c.apply(p).add(k * 6 - 6, 2.0, 3.2), c.apply(p).add(k * 6 - 6, 0.5, -1.6))); }
        picture(mc, "ores", 10, p -> v(c.apply(p).add(-6, 3, 1.5), c.apply(p).add(-4.6, 1.7, 9)));
        picture(mc, "ore_near", 10, p -> v(c.apply(p).add(-12.4, 2.4, 6.2), c.apply(p).add(-11.4, 1.6, 9)));
        picture(mc, "ore_near_2", 10, p -> v(c.apply(p).add(-3.4, 2.6, 5.4), c.apply(p).add(-2, 1.9, 9)));
        picture(mc, "ore_top", 10, p -> v(c.apply(p).add(-3, 6.6, 6), c.apply(p).add(-3, 3.6, 9.5)));
        picture(mc, "ore_back", 10, p -> v(c.apply(p).add(-4, 4, 17), c.apply(p).add(-4, 2, 10)));
        picture(mc, "front", 10, p -> v(c.apply(p).add(-1, 3, -5), c.apply(p).add(-1, 2.2, -14)));
        picture(mc, "beasts", 10, p -> v(c.apply(p).add(10, 3.2, 0), c.apply(p).add(20, 0.6, -1)));
        step(20, () -> server(mc, p -> p.serverLevel().setDayTime(18000)));
        picture(mc, "herbs_night", 60, p -> v(c.apply(p).add(0, 4.5, 5.5), c.apply(p).add(0, 0, -3)));
        picture(mc, "ores_night", 10, p -> v(c.apply(p).add(-6, 3, 1.5), c.apply(p).add(-4.6, 1.7, 9)));
    }
    private static net.minecraft.world.level.block.state.BlockState block(String id) { return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(id)).defaultBlockState(); }

    private static BlockPos find(ServerLevel l, String place, BlockPos from) {
        var s = l.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, EndlessHeavens.id(place)));
        var found = l.getChunkSource().getGenerator().findNearestMapStructure(l, HolderSet.direct(s), from, 40, false);
        if (found == null) { EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: no {}", place); return from; }
        l.getChunk(found.getFirst());
        BlockPos m = found.getFirst();
        for (var start : l.structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos(m), x -> x == s.value())) m = start.getBoundingBox().getCenter();
        l.getChunk(m);
        return new BlockPos(m.getX(), l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, m.getX(), m.getZ()), m.getZ());
    }

    /** The hero flies in front of a place, seen from two sides. */
    private static void over(Minecraft mc, String name, ResourceKey<net.minecraft.world.level.Level> world, String place, int time, double away, double high, double turn) {
        step(150, () -> { ride(mc, false); server(mc, p -> {
            ServerLevel l = p.server.getLevel(world);
            l.setDayTime(time);
            p.server.overworld().setDayTime(time);
            middle = find(l, place, new BlockPos(0, 100, 0));
            EndlessHeavens.LOGGER.info("SHOTRUN {} at {}", place, middle);
            Vec3 m = Vec3.atCenterOf(middle);
            put(p, l, m.add(Math.sin(turn) * away, high, Math.cos(turn) * away), m, true);
            l.setWeatherParameters(1000000, 0, false, false);
        }); });
        step(20, () -> ride(mc, true));
        for (int i = 0; i < 2; i++) { int k = i; picture(mc, name + (k == 0 ? "" : "_b"), 20, p -> {
            Vec3 m = Vec3.atCenterOf(middle), f = new Vec3(m.x - p.getX(), 0, m.z - p.getZ()).normalize(), s = new Vec3(-f.z, 0, f.x).scale(k == 0 ? 4.4 : -4);
            return v(p.position().subtract(f.scale(8)).add(s).add(0, 2.6, 0), p.position().add(f.scale(8)).add(s.scale(0.35)).add(0, -0.6 - high * 0.06, 0));
        }); }
        away(mc, name + "_empty", p -> { Vec3 m = Vec3.atCenterOf(middle); double t = turn + 0.5; return v(m.add(Math.sin(t) * away * 0.9, high * 0.9 + 4, Math.cos(t) * away * 0.9), m.add(0, 6, 0)); });
    }

    private static void sky(Minecraft mc) {
        over(mc, "sky_city", SpiritWorld.KEY, "sky_city", 5000, 125, 34, 0.5);
        over(mc, "nine_heavens", SpiritWorld.KEY, "nine_heavens", 5000, 105, 30, 0.2);
    }

    private static void home(Minecraft mc) {
        var w = net.minecraft.world.level.Level.OVERWORLD;
        over(mc, "azure_cloud", w, "azure_cloud", 1500, 88, 26, 0.3);
        over(mc, "town_night", w, "town", 13600, 52, 17, 0.4);
        over(mc, "capital", w, "imperial_capital", 1500, 130, 36, 0.4);
    }

    private static void star(Minecraft mc) {
        StarMap.Star[] s = new StarMap.Star[2];
        step(200, () -> server(mc, p -> {
            ServerLevel l = p.server.getLevel(StarSea.KEY);
            StarMap map = StarSea.map(l);
            s[0] = map.star(0, 0);
            s[1] = map.around(s[0].x(), s[0].z(), 2).stream().filter(x -> !x.equals(s[0])).findFirst().orElseThrow();
            put(p, l, Vec3.atBottomCenterOf(s[0].dock()).add(0, 1, 9), Vec3.atCenterOf(s[0].dock()), false);
        }));
        picture(mc, "harbour", 20, p -> { BlockPos d = s[0].dock(); return v(new Vec3(d.getX() + 34, d.getY() + 16, d.getZ() + 42), new Vec3(d.getX(), d.getY() + 4, d.getZ() - 40)); });
        step(150, () -> server(mc, p -> StarSea.sail(p, Vec3.atBottomCenterOf(s[0].dock()).add(10.5, -0.4, 3.5), s[1])));
        // The camera flies along until everything it sees has been drawn, and only then takes the picture.
        double[] sides = {2.5, 0.5, 0.9, -0.7, 2.2, 0.5};
        for (int i = 0; i < sides.length; i++) {
            int k = i;
            step(1, () -> tries = 0);
            step(1, () -> {
                var ship = mc.player.isPassenger() ? mc.player.getVehicle() : mc.player;
                double t = Math.toRadians(-ship.getYRot()) + Math.PI + sides[k];
                eye = ship.position().add(Math.sin(t) * 11, 3.5 + k % 2 * 2.5, Math.cos(t) * 11);
                at = ship.position().add(0, 3.6, 0);
                look(mc);
                mc.getToasts().clear();
                calm = mc.levelRenderer.hasRenderedAllSections() ? calm + 1 : 0;
                if (++tries < 45 || calm < 6 && tries < 110) ScreenshotRun.again();
                else { EndlessHeavens.LOGGER.info("SHOTRUN ship {} after {} ticks, calm {}", k, tries, calm); shot(mc, "ship_" + k); }
            });
        }
    }

    private static void world(Minecraft mc) {
        for (int i = 0; i < 2; i++) {
            int k = i;
            String n = "own_" + "meadow lakes peaks embers".split(" ")[i];
            step(200, () -> server(mc, p -> {
                if (InnerWorld.is(p.level())) InnerWorld.leave(p);
                Cultivation c = CultivationLogic.get(p);
                CultivationLogic.advance(p, Realm.WORLD_CREATOR, 0);
                c.worldPart(WorldPart.GROUND, k);
                c.worldPart(WorldPart.SKY, new int[] {0, 2, 3, 1}[k]);
                c.worldPart(WorldPart.HEART, k);
                c.worldPart(WorldPart.LAW, k);
                InnerWorld.forShow(p, 1);
                middle = InnerWorld.forShow(p, 5);
                put(p, p.server.getLevel(InnerWorld.KEY), Vec3.atCenterOf(middle.offset(30, 34, 108)), Vec3.atCenterOf(middle), true);
            }));
            step(10, () -> ride(mc, true));
            picture(mc, n, 20, p -> v(p.position().add(5, 3, 8), Vec3.atCenterOf(middle.offset(18, 14, 0))));
            away(mc, n + "_empty", p -> v(Vec3.atCenterOf(middle.offset(-60, 46, 96)), Vec3.atCenterOf(middle.below(6))));
        }
    }

    /** Fights, a storm, beasts and what people wear. All of it in the valley of plum trees or on the square of the Open City. */
    /** Every technique from the side, to check its shape. */
    private static void shapes(Minecraft mc, boolean onlyHuge) {
        Vec3[] c = new Vec3[1];
        step(200, () -> server(mc, p -> {
            ServerLevel l = p.server.getLevel(OpenHeaven.KEY);
            p.server.overworld().setDayTime(4000);
            land = OpenHeaven.map(l).land(0, 0);
            c[0] = ground(l, land.x() + 0.5, land.z() + 60, 0);
            p.setInvulnerable(true);
            put(p, l, c[0], c[0].add(0, 0, -20), false);
        }));
        step(20, () -> server(mc, p -> p.serverLevel().getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(40)).forEach(net.minecraft.world.entity.Entity::discard)));
        for (Technique t : Technique.values()) {
            if (t.isMovement()) continue;
            boolean huge = switch (t) { case STAR_FALL, DOMAIN, BLACK_TORTOISE, HEAVEN_PALM, AZURE_DRAGON, MOUNTAIN_SEAL, HEAVEN_SEVERING, NINE_SUNS, WORLD_TURNING, STILL_WORLD -> true; default -> false; };
            if (onlyHuge && !huge) continue;
            step(14, () -> server(mc, p -> {
                Techniques.clearOngoing();
                p.serverLevel().getEntitiesOfClass(RogueCultivator.class, p.getBoundingBox().inflate(120)).forEach(net.minecraft.world.entity.Entity::discard);
                p.setDeltaMovement(Vec3.ZERO);
                put(p, p.serverLevel(), c[0], c[0].add(0, 0, -20), false);
                p.removeAllEffects();
                for (int i = 0; i < 3; i++) {
                    RogueCultivator r = EndlessHeavens.ROGUE_CULTIVATOR.get().create(p.serverLevel());
                    r.setRealm(Realm.SAINT);
                    r.setNoAi(true);
                    r.moveTo(c[0].x - 2.2 + 2.2 * i, c[0].y, c[0].z - 5 - (i % 2) * 1.6, 0, 0);
                    r.setYHeadRot(0);
                    p.serverLevel().addFreshEntity(r);
                }
            }));
            aim(mc, 1, p -> huge ? v(c[0].add(5, 3.6, 11), c[0].add(0, 6, -6)) : v(c[0].add(6.4, 2.8, 2.6), c[0].add(-0.4, 1.7, -3)));
            step(6, () -> server(mc, p -> Techniques.cast(new Techniques.Cast(p, t, 1, t.isFused() ? t.first : SpiritRoot.LIGHTNING, 1))));
            int pause = switch (t) { case NINE_SUNS, WORLD_TURNING -> 17; case STAR_FALL -> 13; default -> 8; };
            for (int i = 0; i < 3; i++) { int k = i; step(pause, () -> { mc.getToasts().clear(); mc.setScreen(null); shot(mc, String.format("%02d_%s_%d", t.ordinal(), t.getSerializedName(), k)); }); }
        }
    }

    private static void arts(Minecraft mc) {
        Vec3[] c = new Vec3[1];
        step(200, () -> server(mc, p -> {
            ServerLevel l = p.server.getLevel(OpenHeaven.KEY);
            p.server.overworld().setDayTime(4000);
            land = OpenHeaven.map(l).land(0, 0);
            c[0] = ground(l, land.x() + 0.5, land.z() + 60, 0);
            p.setInvulnerable(true);
            put(p, l, c[0], c[0].add(0, 0, -20), false);
        }));
        step(4, () -> server(mc, p -> p.serverLevel().getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(26)).forEach(net.minecraft.world.entity.Entity::discard)));
        // The six robes, one behind the other
        step(60, () -> server(mc, p -> {
            put(p, p.serverLevel(), c[0].add(0, 40, 30), c[0], true);
            int i = 0;
            for (var t : RobeItem.Piece.TREASURES) {
                ArmorStand a = new ArmorStand(p.serverLevel(), c[0].x - 3.6 + 1.45 * i, c[0].y, c[0].z - 1.2 * (i == 0 || i == 5 ? 0 : i == 1 || i == 4 ? 0.5 : 1) + 1);
                a.setShowArms(true);
                a.setNoBasePlate(true);
                a.setYRot(-(i - 2.5F) * 6);
                a.yBodyRot = a.yHeadRot = a.getYRot();
                a.setRightArmPose(new net.minecraft.core.Rotations(-40, 0, 8));
                a.setLeftArmPose(new net.minecraft.core.Rotations(-6, 0, -8));
                dress(a, t.set(), t, WeaponItem.Kind.TREASURES.get(i % WeaponItem.Kind.TREASURES.size()));
                p.serverLevel().addFreshEntity(a);
                i++;
            }
        }));
        picture(mc, "robes", 40, p -> v(c[0].add(0, 1.2, 5.6), c[0].add(0, 1.5, 0)));
        picture(mc, "robes_low", 10, p -> v(c[0].add(2.6, 0.5, 4.4), c[0].add(-0.6, 1.7, 0)));
        step(10, () -> server(mc, p -> p.serverLevel().getEntitiesOfClass(ArmorStand.class, p.getBoundingBox().inflate(120)).forEach(net.minecraft.world.entity.Entity::discard)));
        Technique[] all = {Technique.SWORD_ARRAY, Technique.DOMAIN, Technique.WILDFIRE, Technique.PETAL_BLADES};
        for (int night = 0; night < 2; night++) for (Technique t : all) {
            String n = "art_" + t.getSerializedName() + (night == 1 ? "_night" : "");
            boolean dark = night == 1;
            step(16, () -> server(mc, p -> {
                p.server.overworld().setDayTime(dark ? 17200 : 4000);
                Techniques.clearOngoing();
                p.serverLevel().getEntitiesOfClass(RogueCultivator.class, p.getBoundingBox().inflate(120)).forEach(net.minecraft.world.entity.Entity::discard);
                put(p, p.serverLevel(), c[0], c[0].add(0, 0, -20), false);
                p.setHealth(p.getMaxHealth());
                for (int i = 0; i < 4; i++) {
                    RogueCultivator r = EndlessHeavens.ROGUE_CULTIVATOR.get().create(p.serverLevel());
                    r.setRealm(Realm.SAINT);
                    r.setNoAi(true);
                    r.moveTo(c[0].x - 3.3 + 2.2 * i, c[0].y, c[0].z - 6 - (i % 2) * 1.6, 0, 0);
                    r.setYHeadRot(0);
                    r.setItemSlot(EquipmentSlot.MAINHAND, WeaponItem.Kind.COMMON.get(i).stack());
                    p.serverLevel().addFreshEntity(r);
                }
            }));
            aim(mc, 1, p -> v(c[0].add(3.6, 1.7, 4.8), c[0].add(-0.7, t == Technique.DOMAIN || t == Technique.STAR_FALL || t == Technique.SWORD_RAIN ? 3.2 : 1.9, -3.5)));
            ready(mc);
            step(6, () -> server(mc, p -> Techniques.cast(new Techniques.Cast(p, t, 1, SpiritRoot.WATER, 3))));
            for (int i = 0; i < 5; i++) { int k = i; step(6, () -> { mc.getToasts().clear(); mc.setScreen(null); shot(mc, n + "_" + k); }); }
        }
        step(20, () -> server(mc, p -> {
            Techniques.clearOngoing();
            p.serverLevel().getEntitiesOfClass(RogueCultivator.class, p.getBoundingBox().inflate(120)).forEach(net.minecraft.world.entity.Entity::discard);
            p.server.overworld().setDayTime(17200);
            CultivationLogic.advance(p, Realm.NASCENT_SOUL, 2);
            put(p, p.serverLevel(), c[0], c[0].add(0, 0, -20), false);
            Cultivation u = CultivationLogic.get(p);
            u.setProgress(u.requiredProgress());
        }));
        aim(mc, 1, p -> v(p.position().add(3.4, 0.9, 6.4), p.position().add(-0.6, 3.4, 0)));
        ready(mc);
        step(1, () -> server(mc, CultivationLogic::beginTribulation));
        for (int i = 0; i < 40; i++) { int k = i; step(5, () -> { mc.getToasts().clear(); mc.setScreen(null); server(mc, p -> p.setHealth(p.getMaxHealth())); shot(mc, String.format("storm_%02d", k)); }); }
    }
}
