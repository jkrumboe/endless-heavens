package dev.endlessheavens.dev;

import static dev.endlessheavens.clan.ClanTests.check;
import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.client.screen.CultivationScreen;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Presence;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.entity.DivineBeast;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.hidden.HiddenRealms;
import dev.endlessheavens.hidden.SmallWorlds;
import dev.endlessheavens.hidden.Veil;
import dev.endlessheavens.item.BeastCore;
import dev.endlessheavens.item.ModItems;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Bath tub, meditation, aura, divine beasts, hidden arrays, small worlds and the pages about them. gradlew runClientShots -Ponly=new, or newworlds for the small worlds. */
final class NewRun {
    private static Vec3 o = Vec3.ZERO;

    private static void look(ServerPlayer p, double x, double y, double z, double tx, double ty, double tz) {
        p.teleportTo(o.x + x, o.y + y, o.z + z);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, o.add(tx, ty, tz));
    }
    private static void view(Minecraft mc, String name, double x, double y, double z, double tx, double ty, double tz) {
        step(12, () -> { mc.setScreen(null); server(mc, p -> look(p, x, y, z, tx, ty, tz)); });
        step(4, () -> server(mc, p -> look(p, x, y, z, tx, ty, tz)));
        step(3, () -> shot(mc, name));
    }
    private static void quiet(Minecraft mc) { mc.getToasts().clear(); mc.gui.getChat().clearMessages(true); }

    static void plan(Minecraft mc) {
        step(40, () -> server(mc, p -> {
            var l = p.serverLevel();
            l.setDayTime(3000);
            BlockPos at = p.blockPosition().atY(200);
            for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) for (int y = -1; y < 1; y++) l.setBlockAndUpdate(at.offset(x, y, z), y < 0 ? Blocks.STONE.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
            o = Vec3.atBottomCenterOf(at.above());
            CultivationLogic.get(p).set(Realm.GOLDEN_CORE, 0);
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            var tub = BuiltInRegistries.BLOCK.get(EndlessHeavens.id("bath_tub")).defaultBlockState();
            l.setBlockAndUpdate(at.offset(-6, 1, -6), tub);
            int i = 0;
            for (SpiritBeast.Kind k : SpiritBeast.Kind.values()) {
                if (!k.isDivine()) continue;
                SpiritBeast b = EndlessHeavens.BEASTS.get(k).get().create(l);
                b.setNoAi(true);
                b.moveTo(o.x - 9 + 9 * i, o.y + (k == SpiritBeast.Kind.VERMILION_BIRD ? 0 : 0), o.z + 8, 180, 0);
                b.setYHeadRot(180);
                b.setYBodyRot(180);
                b.setRealm(Realm.GOLDEN_CORE);
                l.addFreshEntity(b);
                i++;
            }
        }));
        step(40, () -> { mc.options.hideGui = true; mc.options.fov().set(60); quiet(mc); });
        view(mc, "n01_tub", -4.4, 0.6, -4.2, -6, 0.4, -6);
        view(mc, "n02_tub_top", -5, 1.6, -5, -6, 0.3, -6);
        view(mc, "n03_beasts", 0, 2.5, -4, 0, 1.6, 8);
        view(mc, "n04_bird", -5, 1.5, 3, -9, 1.6, 8);
        view(mc, "n05_tiger", 4, 1.5, 2.5, 0, 1.4, 8);
        view(mc, "n06_tortoise", 13, 2, 2.5, 9, 1.4, 8);
        view(mc, "n07_tortoise_side", 15.5, 2, 9, 9, 1.4, 8);
        step(20, () -> server(mc, p -> { // the bird in the air
            for (SpiritBeast b : p.serverLevel().getEntitiesOfClass(SpiritBeast.class, new AABB(BlockPos.containing(o)).inflate(30))) if (b.kind() == SpiritBeast.Kind.VERMILION_BIRD) { b.setNoGravity(true); b.moveTo(o.x - 9, o.y + 5, o.z + 8, 180, 0); }
        }));
        view(mc, "n08_flying", -5, 4, -1, -9, 5.4, 8);
        view(mc, "n09_flying_below", -12, 1, 1, -9, 5.8, 8);
        // Arrays that hide something
        step(20, () -> server(mc, p -> {
            p.serverLevel().getEntitiesOfClass(SpiritBeast.class, new AABB(BlockPos.containing(o)).inflate(30)).forEach(net.minecraft.world.entity.Entity::discard);
            Veil.raise(p.serverLevel(), BlockPos.containing(o.add(-3, 0, 6)), "veil/a", Veil.Kind.TREASURE, SmallWorlds.Kind.PEACH, 2, false);
            Veil.raise(p.serverLevel(), BlockPos.containing(o.add(3, 0, 6)), "veil/b", Veil.Kind.WORLD, SmallWorlds.Kind.TIGER, 2, false);
        }));
        for (Realm r : new Realm[] {Realm.BODY_TEMPERING, Realm.QI_TRANSFORMATION, Realm.GOLDEN_CORE, Realm.DOMAIN_LORD}) {
            step(50, () -> server(mc, p -> { CultivationLogic.get(p).set(r, 0); CultivationLogic.get(p).markChanged(); look(p, 0, 0.5, -2, 0, 1.7, 6); }));
            step(3, () -> shot(mc, "n10_veil_" + r.ordinal()));
        }
        // The person: sitting, and with an aura
        step(20, () -> server(mc, p -> {
            p.serverLevel().getEntitiesOfClass(Veil.class, new AABB(BlockPos.containing(o)).inflate(30)).forEach(net.minecraft.world.entity.Entity::discard);
            p.setGameMode(GameType.SURVIVAL);
            look(p, 0, 0, 0, 0, 1.2, -6);
            CultivationLogic.toggleMeditation(p);
        }));
        step(40, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(3, () -> shot(mc, "n11_meditation"));
        step(10, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        step(3, () -> shot(mc, "n12_meditation_back"));
        for (Realm r : new Realm[] {Realm.QI_AWAKENING, Realm.GOLDEN_CORE, Realm.SAINT}) {
            step(50, () -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); server(mc, p -> { CultivationLogic.standUp(p); CultivationLogic.get(p).set(r, 0); CultivationLogic.get(p).setQi(1e9F); Presence.set(p, Presence.Mode.byIndex(1), false); }); });
            step(3, () -> shot(mc, "n13_aura_" + r.ordinal()));
        }
        // Things, and pages
        step(20, () -> server(mc, p -> {
            Presence.set(p, Presence.Mode.PLAIN, false);
            CultivationLogic.get(p).set(Realm.GOLDEN_CORE, 1);
            int i = 9;
            for (SpiritRoot e : SpiritRoot.values()) p.getInventory().setItem(i++, BeastCore.of(e, Realm.byIndex(i % 6), false, 3));
            p.getInventory().setItem(i++, BeastCore.of(SpiritRoot.FIRE, Realm.GOLDEN_CORE, true, 1));
            for (var t : ModItems.TROPHIES.values()) p.getInventory().setItem(i++, new ItemStack(t.get()));
            for (String egg : new String[] {"vermilion_bird", "white_tiger", "black_tortoise"}) p.getInventory().setItem(i++, new ItemStack(BuiltInRegistries.ITEM.get(EndlessHeavens.id(egg + "_spawn_egg"))));
            CultivationLogic.get(p).markChanged();
        }));
        for (int german = 0; german < 2; german++) {
            String n = german == 1 ? "_de" : "";
            if (german == 1) step(200, () -> { mc.setScreen(null); mc.getLanguageManager().setSelected("de_de"); mc.reloadResourcePacks(); });
            step(20, () -> { mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); quiet(mc); mc.setScreen(new InventoryScreen(mc.player)); });
            step(3, () -> shot(mc, "n20_items" + n));
            step(10, () -> mc.setScreen(CultivationScreen.open(0)));
            step(3, () -> shot(mc, "n21_overview" + n));
            step(10, () -> mc.setScreen(CultivationScreen.open(2)));
            step(3, () -> shot(mc, "n22_techniques" + n));
            for (int page = 63; page < 67; page++) {
                int k = page;
                step(8, () -> { var s = CultivationScreen.openGuide(); s.guidePage(k); mc.setScreen(s); });
                step(3, () -> shot(mc, "n23_guide_" + k + n));
            }
        }
        step(10, () -> mc.setScreen(null));
    }

    private static void log(String what, Object... args) { EndlessHeavens.LOGGER.info("SHOTRUN " + what, args); }
    private static BlockPos gate;
    private static dev.endlessheavens.hidden.HiddenPlaces.Spot spot;
    private static int riftsTried;
    private static volatile boolean there;
    /** Waits until the server has done it. */
    private static void now(Minecraft mc, java.util.function.Consumer<ServerPlayer> what) {
        var s = mc.getSingleplayerServer();
        s.submit(() -> what.accept(s.getPlayerList().getPlayers().getFirst())).join();
    }

    /** In a real world, new or old: the array of a sect, a hidden treasure found on foot, and a small world inside a rift. Tour with -Ponly=secrets or old_secrets. */
    static void secrets(Minecraft mc) {
        step(200, () -> now(mc, p -> {
            p.setGameMode(GameType.CREATIVE);
            if (!p.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) p.teleportTo(p.server.overworld(), 0, 150, 0, 0, 0);
            var l = p.server.overworld();
            l.setDayTime(4000);
            CultivationLogic.get(p).set(Realm.GOLDEN_CORE, 0);
            log("Qi {} of {}", CultivationLogic.get(p).qi(), CultivationLogic.get(p).maxQi());
            var sect = l.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, EndlessHeavens.id("azure_cloud")));
            var found = l.getChunkSource().getGenerator().findNearestMapStructure(l, net.minecraft.core.HolderSet.direct(sect), l.getSharedSpawnPos(), 20, false);
            log("azure_cloud at {}", found.getFirst());
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(l, found.getFirst().getX(), 170, found.getFirst().getZ(), 0, 60);
        }));
        step(100, () -> now(mc, p -> {
            var at = p.chunkPosition();
            for (var c : net.minecraft.world.level.ChunkPos.rangeClosed(at, 11).toList()) for (var e : p.serverLevel().getChunk(c.x, c.z).getBlockEntities().values()) if (e instanceof dev.endlessheavens.array.ArrayEntity a && a.isPublicProperty()) gate = e.getBlockPos();
            log("{}array of the sect at {}", gate == null ? "PROBLEM: no " : "", gate);
            if (gate != null) { p.teleportTo(gate.getX() + 9.5, gate.getY() + 7, gate.getZ() + 9.5); p.lookAt(EntityAnchorArgument.Anchor.EYES, gate.getCenter()); }
        }));
        step(3, () -> { mc.options.hideGui = true; shot(mc, "s1_array"); });
        step(20, () -> now(mc, p -> {
            log("leads to {}", dev.endlessheavens.array.Portals.connected(p.serverLevel(), gate).stream().map(q -> q.pos().toShortString()).toList());
            p.teleportTo(gate.getX() + 0.5, gate.getY() + 0.2, gate.getZ() + 0.5);
            p.serverLevel().getBlockState(gate).useWithoutItem(p.serverLevel(), p, new net.minecraft.world.phys.BlockHitResult(gate.getCenter(), net.minecraft.core.Direction.UP, gate, false));
        }));
        step(5, () -> { mc.options.hideGui = false; quiet(mc); });
        step(3, () -> shot(mc, "s2_ways"));
        step(300, () -> { mc.setScreen(null); now(mc, p -> dev.endlessheavens.sect.Dialogue.choose(p, 0)); });
        for (int i = 0; i < 30; i++) step(40, () -> { if (!there) now(mc, p -> there = !p.blockPosition().closerThan(gate, 50)); });
        step(5, () -> now(mc, p -> log("{}arrived at {}", p.blockPosition().closerThan(gate, 50) ? "PROBLEM: not " : "", p.blockPosition().toShortString())));
        step(3, () -> shot(mc, "s3_arrived"));
        // Something hidden, found by walking past
        step(100, () -> now(mc, p -> {
            double least = 1e12;
            int cx = p.getBlockX() >> 9, cz = p.getBlockZ() >> 9, all = 0;
            for (int x = cx - 8; x <= cx + 8; x++) for (int z = cz - 8; z <= cz + 8; z++) {
                var s = dev.endlessheavens.hidden.HiddenPlaces.in(p.serverLevel(), x, z);
                if (s == null) continue;
                all++;
                var biome = p.serverLevel().getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(s.x() >> 2, 20, s.z() >> 2, p.serverLevel().getChunkSource().randomState().sampler());
                if (s.kind() == Veil.Kind.TREASURE && !biome.is(net.minecraft.tags.BiomeTags.IS_OCEAN) && !biome.is(net.minecraft.tags.BiomeTags.IS_RIVER) && p.distanceToSqr(s.x(), p.getY(), s.z()) < least) { least = p.distanceToSqr(s.x(), p.getY(), s.z()); spot = s; }
            }
            log("{} hidden places in 289 squares, the next treasure: {}", all, spot);
            p.teleportTo(p.serverLevel(), spot.x() + 60, 160, spot.z(), 90, 20);
        }));
        step(60, () -> now(mc, p -> p.teleportTo(p.serverLevel(), spot.x() + 60, p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, spot.x() + 60, spot.z()) + 2, spot.z(), 90, 5)));
        step(20, () -> now(mc, p -> {
            boolean knows = CultivationLogic.get(p).hasDiscovered(spot.key());
            Veil v = dev.endlessheavens.hidden.HiddenPlaces.veil(p.serverLevel(), spot);
            log("{}sensed: {}, array at {}", knows && v != null ? "" : "PROBLEM (or no room there): ", knows, v == null ? null : v.blockPosition());
            if (v == null) return;
            gate = v.blockPosition();
            p.teleportTo(v.getX() + 7, v.getY() + 1.5, v.getZ() + 3);
            p.lookAt(EntityAnchorArgument.Anchor.EYES, v.position().add(0, 1.6, 0));
        }));
        step(40, () -> {});
        step(3, () -> shot(mc, "s4_treasure_hidden"));
        step(40, () -> now(mc, p -> { p.teleportTo(gate.getX() + 0.5, gate.getY(), gate.getZ() + 0.5); }));
        step(30, () -> now(mc, p -> { p.teleportTo(gate.getX() + 7, gate.getY() + 2.5, gate.getZ() + 5); p.lookAt(EntityAnchorArgument.Anchor.EYES, gate.getCenter()); }));
        step(3, () -> { quiet(mc); shot(mc, "s5_treasure"); });
        // Rifts, until one of them hides a world
        for (int i = 0; i < 30; i++) step(40, () -> now(mc, p -> {
            if (riftsTried < 0) return;
            var inside = p.serverLevel().getEntitiesOfClass(Veil.class, p.getBoundingBox().inflate(60));
            if (dev.endlessheavens.rift.Rift.is(p.level()) && !inside.isEmpty()) { log("a hidden world in rift number {}: {}", riftsTried, inside.getFirst().land()); riftsTried = -1; return; }
            if (dev.endlessheavens.rift.Rift.is(p.level())) dev.endlessheavens.rift.Rift.leave(p, false);
            else { o = p.position(); dev.endlessheavens.rift.Rift.enter(p, null); riftsTried++; }
        }));
        step(30, () -> now(mc, p -> {
            if (riftsTried >= 0) { log("no hidden world in {} rifts", riftsTried); return; }
            CultivationLogic.get(p).set(Realm.DOMAIN_LORD, 0);
            Veil v = p.serverLevel().getEntitiesOfClass(Veil.class, p.getBoundingBox().inflate(60)).getFirst();
            p.teleportTo(v.getX() + 5, v.getY() + 1.5, v.getZ() + 5);
            p.lookAt(EntityAnchorArgument.Anchor.EYES, v.position().add(0, 1.6, 0));
        }));
        step(3, () -> shot(mc, "s6_rift"));
        step(80, () -> now(mc, p -> { for (Veil v : p.serverLevel().getEntitiesOfClass(Veil.class, p.getBoundingBox().inflate(60))) { p.teleportTo(v.getX(), v.getY(), v.getZ()); break; } }));
        step(3, () -> { quiet(mc); shot(mc, "s7_world_in_rift"); });
        step(40, () -> now(mc, p -> { log("inside: {}", SmallWorlds.isIn(p)); if (SmallWorlds.isIn(p)) dev.endlessheavens.rift.Rift.leave(p, false); }));
        step(5, () -> now(mc, p -> log("{}home again, {} blocks from where the rift opened", p.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD) && p.position().distanceTo(o) < 12 ? "" : "PROBLEM: not ", (int) p.position().distanceTo(o))));
    }

    /** Every small world from the inside, and a fight in each lair. */
    static void worlds(Minecraft mc) {
        Vec3[] home = new Vec3[1];
        step(40, () -> server(mc, p -> { home[0] = p.position(); mc.options.fov().set(75); }));
        for (SmallWorlds.Kind k : SmallWorlds.Kind.values()) {
            String n = k.name().toLowerCase(java.util.Locale.ROOT);
            step(90, () -> server(mc, p -> {
                p.setGameMode(GameType.CREATIVE);
                CultivationLogic.get(p).set(Realm.DOMAIN_LORD, 0);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 99999, 4, false, false));
                SmallWorlds.enter(p, "test/" + k, k, 2);
                check(HiddenRealms.is(p.level()) && SmallWorlds.isIn(p), "not inside " + k);
                var l = p.serverLevel();
                check(!l.getBlockState(p.blockPosition().below()).isAir() && l.noCollision(p), "no ground in " + k);
                String biome = l.getBiome(p.blockPosition()).unwrapKey().orElseThrow().location().getPath();
                EndlessHeavens.LOGGER.info("SHOTRUN {} lies in {}, Qi {}", k, biome, dev.endlessheavens.cultivation.QiDensity.at(l, p.blockPosition()));
                o = p.position().add(0, 0, -29);
            }));
            step(20, () -> { mc.options.hideGui = true; quiet(mc); });
            step(3, () -> shot(mc, "w_" + n + "_1_arrival"));
            view(mc, "w_" + n + "_2_middle", 9, 5, 16, 0, 1.5, 0);
            view(mc, "w_" + n + "_3_above", 16, 26, 30, 0, 0, -2);
            view(mc, "w_" + n + "_4_exit", 0, 1, 24, 0, 1, 33);
            if (k.beast != null) {
                step(30, () -> server(mc, p -> {
                    look(p, 0, 0, 13, 0, 1, 0);
                    p.setGameMode(GameType.SURVIVAL);
                    p.setHealth(p.getMaxHealth());
                }));
                step(60, () -> { mc.options.hideGui = false; server(mc, p -> look(p, 0, 0, 13, 0, 1, 0)); });
                for (int i = 0; i < 5; i++) { int j = i; step(35, () -> { mc.gui.getChat().clearMessages(true); shot(mc, "w_" + n + "_5_fight_" + j); server(mc, p -> { p.setHealth(p.getMaxHealth()); for (DivineBeast b : p.serverLevel().getEntitiesOfClass(DivineBeast.class, p.getBoundingBox().inflate(70))) { p.lookAt(EntityAnchorArgument.Anchor.EYES, b.getBoundingBox().getCenter()); } }); }); }
                step(60, () -> server(mc, p -> {
                    var all = p.serverLevel().getEntitiesOfClass(DivineBeast.class, p.getBoundingBox().inflate(70));
                    check(all.size() == 1 && all.getFirst().isAwake(), all.size() + " beasts in " + k);
                }));
                for (int i = 0; i < 6; i++) step(100, () -> server(mc, p -> { for (DivineBeast b : p.serverLevel().getEntitiesOfClass(DivineBeast.class, p.getBoundingBox().inflate(70))) { b.invulnerableTime = 0; b.hurt(p.damageSources().playerAttack(p), 99999); } }));
                step(20, () -> server(mc, p -> {
                    check(p.serverLevel().getEntitiesOfClass(DivineBeast.class, p.getBoundingBox().inflate(70)).isEmpty(), k + " still stands");
                    p.setGameMode(GameType.CREATIVE);
                    look(p, 3, 1, 9, 0, 1, 0);
                    EndlessHeavens.LOGGER.info("SHOTRUN {} leaves {}", k, p.serverLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40)).stream().map(e -> e.getItem().toString()).toList());
                }));
                step(3, () -> shot(mc, "w_" + n + "_6_treasure"));
            }
            step(40, () -> server(mc, p -> { p.setGameMode(GameType.SURVIVAL); look(p, 0, 0, 33, 0, 1, 40); })); // into the exit
            step(5, () -> server(mc, p -> check(!HiddenRealms.is(p.level()) && p.position().distanceTo(home[0]) < 6, "the gate of " + k + " leads to " + p.level().dimension().location() + p.position())));
            step(5, () -> server(mc, p -> p.teleportTo(home[0].x, home[0].y, home[0].z)));
        }
    }
}
