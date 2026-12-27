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
    private static final String[] PLACES = {"shrine", "tomb", "bandit_fort", "town", "giant_sword", "azure_cloud", "thousand_shadows", "crimson_moon", "iron_mountain", "hundred_herbs", "sealed_gate"};
    private static BlockPos target = BlockPos.ZERO;

    static void plan(Minecraft mc) {
        String only = System.getProperty("endlessheavens.only", "");
        step(20, () -> server(mc, p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.serverLevel().setDayTime(4000);
            EndlessHeavens.LOGGER.info("SHOTRUN spawn={} biome={}", p.serverLevel().getSharedSpawnPos(), p.serverLevel().getBiome(p.blockPosition()).getRegisteredName());
        }));
        regions(mc, only, REGIONS);
        places(mc, only, PLACES);
        if (!"spirit".matches(only + ".*")) return;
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
        regions(mc, "", SPIRIT_REGIONS);
        places(mc, "", SPIRIT_PLACES);
    }

    private static final String[] SPIRIT_REGIONS = {"heavenly_plains", "maple_sea", "star_forest", "thunder_peaks"}, SPIRIT_PLACES = {"nine_heavens", "sky_market", "fallen_palace"};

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
            step(120, () -> server(mc, p -> {
                var start = p.serverLevel().structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos(target), s -> true).stream()
                        .filter(s -> p.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(s.getStructure()).getPath().equals(place)).findFirst();
                if (start.isEmpty()) { EndlessHeavens.LOGGER.error("SHOTRUN {} is missing", place); return; }
                var box = start.get().getBoundingBox();
                Vec3 middle = Vec3.atCenterOf(box.getCenter());
                double size = Math.max(box.getXSpan(), box.getZSpan());
                Vec3 eye = middle.add(size * 0.45, size * 0.45 + 5, size * 0.85);
                viewed = middle;
                look(p, eye, middle);
                EndlessHeavens.LOGGER.info("SHOTRUN {} people: {}", place, p.serverLevel().getEntitiesOfClass(SectMember.class, net.minecraft.world.phys.AABB.of(box).inflate(4)).stream().map(m -> m.getRole() + "@" + m.blockPosition().subtract(box.getCenter()).toShortString()).toList());
            }));
            step(5, () -> shot(mc, "p_" + place));
            step(30, () -> server(mc, p -> look(p, viewed.add(-65, 45, -45), viewed)));
            step(5, () -> shot(mc, "p_" + place + "_above"));
            if (place.contains("_") && !place.equals("bandit_fort") && !place.equals("giant_sword") && !place.equals("fallen_palace")) { // walk up to the elder
                step(30, () -> server(mc, p -> p.serverLevel().getEntitiesOfClass(SectMember.class, p.getBoundingBox().inflate(150), m -> m.getRole() == SectMember.Role.ELDER).stream().findFirst()
                        .ifPresent(m -> look(p, m.getEyePosition().add(4, 2, 9), m.getEyePosition()))));
                step(5, () -> shot(mc, "p_" + place + "_yard"));
            }
        }
    }

    private static Vec3 viewed;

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
