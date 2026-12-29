package dev.endlessheavens.cultivation;

import dev.endlessheavens.EndlessHeavens;
import javax.annotation.Nullable;
import dev.endlessheavens.block.FormationEntity;
import dev.endlessheavens.world.SpiritWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;

/** How rich the Qi is somewhere. Worked out from the world seed, so nothing has to be stored. */
public final class QiDensity {
    /** The world is split into squares of this many chunks, and each one hides a spirit vein. */
    private static final int CELL = 14;
    public static final int VEIN_RADIUS = 36;

    private static final TagKey<Biome> THIN = TagKey.create(Registries.BIOME, EndlessHeavens.id("thin_qi"));
    /** Plenty of Qi, but meditating here disturbs the mind. */
    public static final TagKey<Biome> CORRUPTED = TagKey.create(Registries.BIOME, EndlessHeavens.id("corrupted_qi"));

    private QiDensity() {}

    public record Vein(int x, int z, int grade) {}

    public static float at(ServerLevel level, BlockPos pos) {
        var biome = level.getBiome(pos);
        float density = 1;
        if (biome.is(BiomeTags.IS_MOUNTAIN)) density += 0.4F;
        else if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_JUNGLE)) density += 0.2F;
        else if (biome.is(THIN)) density -= 0.3F;
        else if (biome.is(CORRUPTED)) density += 0.5F;
        else if (biome.is(BiomeTags.IS_NETHER)) density -= 0.4F;
        else if (biome.is(BiomeTags.IS_END)) density += 0.3F;
        if (dev.endlessheavens.rift.Rift.is(level)) return 2.2F + dev.endlessheavens.array.ArrayEntity.gatheredQi(level, pos); // wild, but there is much of it
        if (dev.endlessheavens.hidden.SmallWorlds.isIn(level, pos.getZ())) return 2.4F + Math.max(FormationEntity.gatheredQi(level, pos), dev.endlessheavens.array.ArrayEntity.gatheredQi(level, pos)); // nobody has breathed it for a long time
        if (dev.endlessheavens.open.InnerWorld.is(level)) return dev.endlessheavens.open.InnerWorld.density(level, pos) + Math.max(FormationEntity.gatheredQi(level, pos), dev.endlessheavens.array.ArrayEntity.gatheredQi(level, pos));
        if (dev.endlessheavens.open.OpenHeaven.is(level)) density += 2;
        if (dev.endlessheavens.star.StarSea.is(level)) density += 1.5F;
        if (SpiritWorld.is(level)) density += biome.is(EndlessHeavens.id("thunder_peaks")) ? 1.5F : 1.1F;
        density += Mth.clamp((pos.getY() - 80) / 200F, -0.2F, 0.4F);
        Vein vein = nearestVein(level, pos);
        if (vein != null) {
            double distance = Math.sqrt(square(pos.getX() - vein.x) + square(pos.getZ() - vein.z));
            if (distance < VEIN_RADIUS) density += (float) ((0.8 + 0.5 * vein.grade) * (1 - distance / VEIN_RADIUS));
        }
        return Math.max(0.3F, density) + Math.max(FormationEntity.gatheredQi(level, pos), dev.endlessheavens.array.ArrayEntity.gatheredQi(level, pos));
    }

    /** For whom a world was made: its first and last realm. */
    private static int[] home(net.minecraft.world.level.Level level) {
        if (dev.endlessheavens.open.InnerWorld.is(level) || dev.endlessheavens.hidden.HiddenRealms.is(level)) return new int[] {0, 7}; // one's own, or as strong as whoever comes
        if (dev.endlessheavens.open.OpenHeaven.is(level)) return new int[] {6, 7};
        if (dev.endlessheavens.star.StarSea.is(level)) return new int[] {5, 5};
        return SpiritWorld.is(level) || dev.endlessheavens.rift.Rift.is(level) ? new int[] {3, 4} : new int[] {0, 2};
    }

    /** What feels dense to a beginner is thin air to those who need a hundred times as much. */
    public static float felt(net.minecraft.world.level.Level level, float density, Realm realm) {
        int[] home = home(level);
        int r = realm.ordinal();
        if (home[1] - home[0] > 3) return density;
        double middle = (home[0] + home[1]) / 2.0, fit = 1 - 0.07 * (Mth.clamp(r, home[0], home[1]) - middle);
        if (r > home[1]) fit *= Math.pow(0.65, r - home[1]);
        if (r < home[0]) fit = Math.min(1.8, fit * Math.pow(1.2, home[0] - r));
        return (float) (density * fit);
    }

    /** The closest vein in the surrounding squares, or null where there are none. */
    @Nullable
    public static Vein nearestVein(ServerLevel level, BlockPos pos) {
        if (level.dimensionType().hasCeiling()) return null;
        ChunkPos chunk = new ChunkPos(pos);
        int cx = Math.floorDiv(chunk.x, CELL), cz = Math.floorDiv(chunk.z, CELL);
        Vein best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) {
                Vein vein = veinInCell(level.getSeed(), x, z);
                double distance = square(pos.getX() - vein.x) + square(pos.getZ() - vein.z);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = vein;
                }
            }
        }
        return best;
    }

    private static Vein veinInCell(long seed, int cellX, int cellZ) {
        long h = seed ^ cellX * 341873128712L ^ cellZ * 132897987541L ^ 0x51F7L;
        h = (h ^ h >>> 33) * 0xff51afd7ed558ccdL;
        h = (h ^ h >>> 33) * 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        int size = CELL * 16;
        int x = cellX * size + (int) Math.floorMod(h, (long) size);
        int z = cellZ * size + (int) Math.floorMod(h >>> 20, (long) size);
        int roll = (int) Math.floorMod(h >>> 40, 10L);
        return new Vein(x, z, roll < 6 ? 1 : roll < 9 ? 2 : 3);
    }

    /** 0 thin to 4 overflowing, for display. */
    public static int tier(float density) {
        return density < 0.9F ? 0 : density < 1.3F ? 1 : density < 1.8F ? 2 : density < 2.4F ? 3 : 4;
    }

    private static double square(double v) { return v * v; }
}
