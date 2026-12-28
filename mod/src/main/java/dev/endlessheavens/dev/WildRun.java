package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.HerbBlock;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.TubBlock;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.QiDensity;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.entity.SpiritBeast.Kind;
import dev.endlessheavens.wild.Baths;
import dev.endlessheavens.wild.Companions;
import dev.endlessheavens.wild.NestBlock;
import dev.endlessheavens.wild.Tides;
import dev.endlessheavens.wild.Veins;
import dev.endlessheavens.wild.Wilds;
import dev.endlessheavens.sect.Dialogue;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Beasts, herbs, baths and veins. On flat land: gradlew runClientShots -Ponly=wild. In a real world: gradlew runClientTour -Ponly=wild */
final class WildRun {
    private static Vec3 base = Vec3.ZERO;
    private static SpiritBeast mount;
    private static long nanos;

    private static void log(String what, Object... args) { EndlessHeavens.LOGGER.info("SHOTRUN " + what, args); }

    private static BlockPos at(double x, double y, double z) { return BlockPos.containing(base.add(x, y, z)); }

    static void plan(Minecraft mc) {
        step(40, () -> server(mc, p -> {
            base = p.position();
            p.setGameMode(GameType.CREATIVE);
            CultivationLogic.get(p).set(Realm.GOLDEN_CORE, 0);
            p.serverLevel().setDayTime(3000);
            int i = 0;
            for (Kind k : Kind.values()) {
                if (!k.isNew()) continue;
                SpiritBeast b = Wilds.create(p.serverLevel(), k, Realm.QI_AWAKENING, at(-7.5 + 3 * i++, 0, 8));
                b.setNoAi(true);
                b.setYRot(150);
                b.setYBodyRot(150);
                b.setYHeadRot(160);
                p.serverLevel().addFreshEntity(b);
            }
            JianghuRun.look(p, base.add(0, 3, 0), base.add(0, 0.6, 8));
        }));
        step(3, () -> { mc.options.hideGui = true; shot(mc, "w01_beasts"); });
        step(20, () -> server(mc, p -> beasts(p).forEach(b -> { b.setYRot(90); b.setYBodyRot(90); b.setYHeadRot(90); })));
        step(3, () -> shot(mc, "w02_side"));
        step(20, () -> server(mc, p -> beasts(p).forEach(b -> { b.setNoAi(false); b.giveIn(p); })));
        step(3, () -> shot(mc, "w03_lying"));
        // Riding
        for (Kind k : List.of(Kind.MIRROR_TORTOISE, Kind.CLOUD_CRANE, Kind.STAR_DEER, Kind.FROST_WOLF, Kind.QILIN, Kind.MIST_TIGER, Kind.IRONBACK_BOAR)) {
            step(25, () -> server(mc, p -> {
                beasts(p).forEach(SpiritBeast::discard);
                p.stopRiding();
                Companions.herd(p).all.clear();
                Companions.herd(p).side = -1;
                Companions.herd(p).body = null;
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
                p.teleportTo(p.serverLevel(), base.x, base.y, base.z, 0, 5);
                mount = Wilds.create(p.serverLevel(), k, Realm.QI_AWAKENING, at(1, 0, 1));
                p.serverLevel().addFreshEntity(mount);
                Companions.bind(p, mount);
                if (k == Kind.CLOUD_CRANE) mount.moveTo(base.x, base.y + 6, base.z);
                p.startRiding(mount, true);
            }));
            step(25, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); mc.options.keyUp.setDown(true); mc.player.setYRot(35); mc.player.setXRot(k == Kind.CLOUD_CRANE ? -10 : 5); });
            step(2, () -> shot(mc, "w04_ride_" + k.id()));
            step(1, () -> { mc.options.keyUp.setDown(false); server(mc, p -> log("ride {}: {} blocks from the start, passenger {}", k, String.format("%.1f", p.position().distanceTo(base)), p.isPassenger())); });
        }
        step(30, () -> server(mc, p -> {
            p.stopRiding();
            p.teleportTo(p.serverLevel(), base.x, base.y, base.z, 0, 5);
        }));
        step(20, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); mc.options.hideGui = false; server(mc, p -> Dialogue.open(p, null, new ItemStack(dev.endlessheavens.item.ModItems.BEAST_WHISTLE.get()).getHoverName(), Companions.list(p))); });
        step(3, () -> shot(mc, "w05_whistle"));
        step(20, () -> server(mc, p -> Dialogue.choose(p, 0)));
        step(3, () -> shot(mc, "w06_companion"));
        // Herbs, nest, stone, tubs
        step(40, () -> { mc.setScreen(null); mc.options.hideGui = true; server(mc, p -> {
            Companions.home(p);
            beasts(p).forEach(SpiritBeast::discard);
            ServerLevel level = p.serverLevel();
            for (int i = 0; i < ModBlocks.HERBS.size(); i++) for (int age = 0; age < 4; age++) level.setBlockAndUpdate(at(-4 + i, 0, 4 + age), ModBlocks.HERBS.get(i).get().defaultBlockState().setValue(HerbBlock.AGE, age));
            JianghuRun.look(p, base.add(0.5, 3.2, 0.5), base.add(0.5, 0, 5.5));
        }); });
        step(3, () -> shot(mc, "w07_herbs"));
        step(60, () -> server(mc, p -> {
            ServerLevel level = p.serverLevel();
            for (int x = -5; x < 7; x++) for (int z = 3; z < 9; z++) level.removeBlock(at(x, 0, z), false);
            level.setBlockAndUpdate(at(-5, 0, 5), ModBlocks.BEAST_NEST.get().defaultBlockState());
            level.setBlockAndUpdate(at(-3, 0, 5), ModBlocks.BEAST_NEST.get().defaultBlockState().setValue(NestBlock.FULL, false));
            level.setBlockAndUpdate(at(-1, 0, 5), ModBlocks.VEIN_STONE.get().defaultBlockState());
            level.setBlockAndUpdate(at(0.5, 0, 5), ModBlocks.VEIN_STONE.get().defaultBlockState().setValue(dev.endlessheavens.wild.VeinStone.OWNED, true));
            for (int b = 0; b < 5; b++) level.setBlockAndUpdate(at(b < 3 ? 3 + 2 * b : 4 + 2 * (b - 3), 0, b < 3 ? 6 : 3.5), ModBlocks.BATH_TUB.get().defaultBlockState().setValue(TubBlock.BATH, b));
            JianghuRun.look(p, base.add(1, 4, -1), base.add(1, 0, 5));
        }));
        step(3, () -> shot(mc, "w08_blocks"));
        step(60, () -> server(mc, p -> {
            BlockPos tub = at(0, 0, -5);
            p.serverLevel().setBlockAndUpdate(tub, ModBlocks.BATH_TUB.get().defaultBlockState().setValue(TubBlock.FACING, net.minecraft.core.Direction.SOUTH));
            Baths.fill(p.serverLevel(), tub, p.serverLevel().getBlockState(tub), 4, Quality.FINE);
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(p.serverLevel(), base.x, base.y, base.z - 3, 180, 10);
            p.gameMode.useItemOn(p, p.serverLevel(), ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(tub), net.minecraft.core.Direction.UP, tub, false));
            log("in the bath: {}, body {}", CultivationLogic.isMeditating(p), CultivationLogic.get(p).body());
        }));
        step(3, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); });
        step(3, () -> shot(mc, "w09_bath"));
        step(30, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); server(mc, p -> {
            log("after the bath: body {}, health {}", CultivationLogic.get(p).body(), p.getHealth());
            p.stopRiding();
            p.getInventory().clearContent();
            for (int i = 0; i < 9; i++) p.getInventory().add(HerbBlock.aged(new ItemStack(ModBlocks.HERBS.get(i).get(), 5), i % 4));
            for (Pill k : Baths.MEDICINES) p.getInventory().add(k.stack(Quality.FINE, 2));
            p.getInventory().add(new ItemStack(dev.endlessheavens.item.ModItems.BEAST_WHISTLE.get()));
            p.getInventory().add(new ItemStack(ModBlocks.BATH_TUB.get()));
            p.getInventory().add(new ItemStack(ModBlocks.BEAST_NEST.get()));
            p.getInventory().add(new ItemStack(ModBlocks.VEIN_STONE.get()));
            for (Kind k : Kind.values()) if (k.isNew()) p.getInventory().add(new ItemStack(dev.endlessheavens.item.ModItems.ITEMS.getEntries().stream().filter(e -> e.getId().getPath().equals(k.id() + "_spawn_egg")).findFirst().orElseThrow().get()));
        }); });
        step(10, () -> { mc.options.hideGui = false; mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)); });
        step(3, () -> shot(mc, "w10_items"));
        step(10, () -> mc.setScreen(new dev.endlessheavens.client.screen.WorkshopScreen(new dev.endlessheavens.network.Network.WorkshopPayload(0, true))));
        step(3, () -> shot(mc, "w11_cauldron"));
        for (int i = 50; i < 54; i++) {
            int page = i;
            step(6, () -> { var s = dev.endlessheavens.client.screen.CultivationScreen.openGuide(); s.guidePage(page); mc.setScreen(s); });
            step(2, () -> shot(mc, "w12_guide" + page));
        }
        step(5, () -> mc.setScreen(null));
    }

    private static List<SpiritBeast> beasts(ServerPlayer p) { return p.serverLevel().getEntitiesOfClass(SpiritBeast.class, p.getBoundingBox().inflate(120)); }

    /** Across a lake on the back of a tortoise, and a nest as the world makes it. */
    private static void lake(Minecraft mc) {
        step(200, () -> server(mc, p -> {
            var found = p.serverLevel().findClosestBiome3d(b -> b.is(ResourceKey.create(Registries.BIOME, EndlessHeavens.id("jade_lakes"))), p.blockPosition(), 6400, 64, 64);
            BlockPos q = found.getFirst();
            for (int r = 0; r < 400; r += 8) for (int k = 0; k < 16; k++) { // deep water on all sides
                BlockPos w = q.offset((int) (Math.cos(k * 0.39) * r), 0, (int) (Math.sin(k * 0.39) * r));
                p.serverLevel().getChunk(w);
                w = p.serverLevel().getHeightmapPos(Heightmap.Types.WORLD_SURFACE, w);
                boolean deep = true;
                for (BlockPos o : new BlockPos[] {w, w.north(8), w.south(8), w.east(8), w.west(8)}) deep &= !p.serverLevel().getFluidState(o.below()).isEmpty() && !p.serverLevel().getFluidState(o.below(3)).isEmpty();
                if (!deep) continue;
                base = Vec3.atBottomCenterOf(w);
                p.teleportTo(p.serverLevel(), base.x, base.y, base.z, 0, 0);
                log("lake at {}", w.toShortString());
                return;
            }
            log("PROBLEM: no lake");
        }));
        step(20, () -> server(mc, p -> {
            CultivationLogic.get(p).set(Realm.GOLDEN_CORE, 0);
            mount = Wilds.create(p.serverLevel(), Kind.MIRROR_TORTOISE, Realm.QI_AWAKENING, BlockPos.containing(base));
            p.serverLevel().addFreshEntity(mount);
            Companions.bind(p, mount);
            p.startRiding(mount, true);
        }));
        step(14, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); mc.options.keyUp.setDown(true); mc.player.setXRot(10); });
        step(1, () -> server(mc, p -> log("tortoise swims: {} away, height {}, speed {}", String.format("%.1f", p.position().distanceTo(base)), String.format("%.2f", mount.getY() - base.y), p.isPassenger())));
        step(14, () -> { shot(mc, "y01_tortoise"); mc.player.setXRot(60); });
        step(1, () -> server(mc, p -> log("tortoise dives: height {}, still riding {}, air {}", String.format("%.2f", mount.getY() - base.y), p.isPassenger(), p.getAirSupply())));
        step(3, () -> { shot(mc, "y02_dives"); mc.options.keyUp.setDown(false); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); });
        step(60, () -> server(mc, p -> {
            p.stopRiding();
            p.setGameMode(GameType.CREATIVE);
            var feature = p.serverLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(EndlessHeavens.id("nest"));
            int tries = 0;
            for (int r = 24; r < 200; r += 4) for (int k = 0; k < 12; k++) {
                BlockPos w = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(base).offset((int) (Math.cos(k * 0.52) * r), 0, (int) (Math.sin(k * 0.52) * r)));
                p.serverLevel().getChunk(w);
                tries++;
                if (!feature.place(p.serverLevel(), p.serverLevel().getChunkSource().getGenerator(), p.getRandom(), w)) continue;
                log("nest after {} tries: {}", tries, NestBlock.settle(p.serverLevel(), w).kind());
                JianghuRun.look(p, Vec3.atCenterOf(w).add(5, 4, 5), Vec3.atCenterOf(w));
                return;
            }
            log("PROBLEM: no place for a nest");
        }));
        step(3, () -> { mc.options.hideGui = true; shot(mc, "y03_nest"); });
    }

    /** In a real world: what comes by itself, a vein with its owner, a nest and a tide. */
    static void tour(Minecraft mc) {
        if (System.getProperty("endlessheavens.only", "").equals("wild_lake")) {
            lake(mc);
            return;
        }
        for (String biome : List.of("cloud_pillars", "jade_lakes", "plum_valley", "bamboo_sea")) {
            step(200, () -> server(mc, p -> {
                ServerLevel level = p.serverLevel();
                p.setGameMode(GameType.CREATIVE);
                p.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, p.server);
                CultivationLogic.get(p).set(Realm.QI_AWAKENING, 0);
                level.setDayTime(4000);
                var found = level.findClosestBiome3d(b -> b.is(ResourceKey.create(Registries.BIOME, EndlessHeavens.id(biome))), p.blockPosition(), 6400, 64, 64);
                if (found == null) { log("PROBLEM: no {}", biome); return; }
                BlockPos q = found.getFirst();
                level.getChunk(q);
                q = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, q);
                JianghuRun.look(p, Vec3.atCenterOf(q).add(0, 12, 0), Vec3.atCenterOf(q).add(20, 4, 20));
            }));
            step(20, () -> server(mc, p -> {
                List<SpiritBeast> all = List.of();
                for (int i = 0; i < 20 && all.isEmpty(); i++) all = Wilds.arrive(p);
                log("{}: arrived {}", biome, all.stream().map(b -> b.kind() + " " + b.getRealm() + " " + b.blockPosition().toShortString()).toList());
                if (all.isEmpty()) return;
                Vec3 there = all.getFirst().position();
                JianghuRun.look(p, there.add(6, 5, 6), there.add(0, 1, 0));
            }));
            step(3, () -> { mc.options.hideGui = true; shot(mc, "x01_" + biome); });
        }
        step(240, () -> server(mc, p -> {
            ServerLevel level = p.serverLevel();
            int seen = 0;
            for (int r = 0; r < 40; r++) { // walks outwards until a vein has a keeper
                for (int k = 0; k < 8; k++) {
                    BlockPos q = p.blockPosition().offset((int) (Math.cos(k * 0.785) * r * 220), 0, (int) (Math.sin(k * 0.785) * r * 220));
                    QiDensity.Vein v = QiDensity.nearestVein(level, q);
                    if (v == null || v.grade() < 2 || seen++ > 40) continue;
                    level.getChunk(v.x() >> 4, v.z() >> 4);
                    Veins.Claim c = Veins.raise(level, v);
                    if (c == null || c.owner != Veins.Owner.SECT && c.owner != Veins.Owner.CLAN) continue;
                    log("vein of {} after {} tries at {}", c.owner, seen, c.stone.toShortString());
                    base = Vec3.atBottomCenterOf(c.stone);
                    JianghuRun.look(p, base.add(6, 4, 6), base.add(0, 1, 0));
                    return;
                }
            }
            log("PROBLEM: no vein with an owner, seen {}", seen);
        }));
        step(80, () -> server(mc, p -> { Veins.Claim c = Veins.near(p.serverLevel(), BlockPos.containing(base), 24); if (c != null) Veins.people(p, c); }));
        step(3, () -> shot(mc, "x02_vein"));
        step(20, () -> { mc.options.hideGui = false; server(mc, p -> p.serverLevel().getEntitiesOfClass(dev.endlessheavens.road.Traveller.class, new AABB(BlockPos.containing(base)).inflate(30)).stream().findFirst().ifPresentOrElse(t -> {
            JianghuRun.look(p, t.position().add(2, 1.7, 2), t.getEyePosition());
            dev.endlessheavens.road.Travellers.talk(p, t);
        }, () -> log("PROBLEM: no keeper"))); });
        step(3, () -> shot(mc, "x03_keeper"));
        // Sits down without asking
        step(300, () -> { mc.setScreen(null); server(mc, p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.setInvulnerable(true);
            BlockPos q = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(base).offset(3, 0, 3));
            p.teleportTo(p.serverLevel(), q.getX() + 0.5, q.getY(), q.getZ() + 0.5, 135, 5);
        }); });
        step(1, () -> server(mc, CultivationLogic::toggleMeditation));
        step(280, () -> server(mc, p -> log("sits: {}", CultivationLogic.isMeditating(p))));
        step(2, () -> shot(mc, "x04_warned"));
        step(620, () -> mc.setScreen(null));
        step(1, () -> server(mc, p -> log("still sits after being warned: {} (should be false)", CultivationLogic.isMeditating(p))));
        // A tide
        step(1, () -> server(mc, p -> { nanos = 0; Tides.Tide t = Tides.start(p); log("tide begins, ms per tick {}", String.format("%.2f", p.server.getAverageTickTimeNanos() / 1e6)); t.timer = 300; }));
        step(200, () -> { });
        step(180, () -> shot(mc, "x05_warning"));
        step(3, () -> server(mc, p -> {
            Tides.Tide t = Tides.near(p);
            log("tide: wave {} left {} ms per tick {}", t == null ? -1 : t.wave, t == null ? -1 : t.left(), String.format("%.2f", p.server.getAverageTickTimeNanos() / 1e6));
            beasts(p).stream().filter(b -> b.getTarget() == p).min(java.util.Comparator.comparingDouble(b -> b.distanceToSqr(p))).ifPresent(b -> JianghuRun.look(p, p.getEyePosition(), b.position()));
        }));
        step(3, () -> shot(mc, "x06_wave"));
        for (int i = 0; i < 4; i++) step(60, () -> server(mc, p -> {
            var hit = p.serverLevel().getEntitiesOfClass(SpiritBeast.class, p.getBoundingBox().inflate(120), b -> b.getTags().contains(dev.endlessheavens.story.StoryLogic.TAG) && b.home() == null);
            hit.forEach(b -> b.hurt(p.damageSources().playerAttack(p), 100000));
            log("beaten {}", hit.size());
        }));
        step(5, () -> server(mc, p -> log("tide won: {} stones {}", CultivationLogic.get(p).hasDiscovered("tide"), dev.endlessheavens.item.Purse.count(p))));
        step(3, () -> shot(mc, "x07_won"));
    }
}
