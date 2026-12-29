package dev.endlessheavens.map;

import dev.endlessheavens.world.SpiritWorld;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;

/** What a piece of land looks like on the map. It follows from the seed alone, so nothing has to be loaded or built for it. */
public final class Terrain {
    /** A square is this many blocks wide, and one point of it stands for STEP blocks. One more row and column let the shadows run on. */
    public static final int SIZE = 1024, STEP = 16, POINTS = SIZE / STEP + 1;
    /** Added at the end only: the client has a colour for each. */
    public enum Kind { VOID, DEEP, WATER, BEACH, PLAINS, FOREST, DARK, JUNGLE, DESERT, SAVANNA, BADLANDS, SWAMP, SNOW, ROCK, BAMBOO, BLOSSOM, MAPLE, BLOOD, ASH, PILLARS, LAKES, THUNDER, STARS, HEAVEN }

    private Terrain() {}

    private static Kind of(Holder<Biome> b) {
        String name = b.unwrapKey().map(k -> k.location().getPath()).orElse("");
        switch (name) {
            case "bamboo_sea", "bamboo_jungle" -> { return Kind.BAMBOO; }
            case "plum_valley", "cherry_grove" -> { return Kind.BLOSSOM; }
            case "maple_sea" -> { return Kind.MAPLE; }
            case "blood_marsh" -> { return Kind.BLOOD; }
            case "ashen_wasteland" -> { return Kind.ASH; }
            case "cloud_pillars", "windswept_gravelly_hills", "windswept_hills", "windswept_forest" -> { return Kind.PILLARS; }
            case "jade_lakes" -> { return Kind.LAKES; }
            case "thunder_peaks" -> { return Kind.THUNDER; }
            case "star_forest" -> { return Kind.STARS; }
            case "heavenly_plains" -> { return Kind.HEAVEN; }
            case "desert" -> { return Kind.DESERT; }
            case "swamp", "mangrove_swamp" -> { return Kind.SWAMP; }
            case "dark_forest", "old_growth_pine_taiga", "old_growth_spruce_taiga", "taiga" -> { return Kind.DARK; }
            case "stony_peaks", "stony_shore" -> { return Kind.ROCK; }
            default -> {}
        }
        if (b.is(BiomeTags.IS_DEEP_OCEAN)) return Kind.DEEP;
        if (b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER)) return Kind.WATER;
        if (b.is(BiomeTags.IS_BEACH)) return Kind.BEACH;
        if (b.is(BiomeTags.IS_BADLANDS)) return Kind.BADLANDS;
        if (b.is(BiomeTags.IS_JUNGLE)) return Kind.JUNGLE;
        if (b.is(BiomeTags.IS_SAVANNA)) return Kind.SAVANNA;
        if (name.contains("snowy") || name.contains("frozen") || name.contains("ice") || name.equals("jagged_peaks") || name.equals("grove")) return Kind.SNOW;
        if (b.is(BiomeTags.IS_FOREST)) return Kind.FOREST;
        if (b.is(BiomeTags.IS_TAIGA)) return Kind.DARK;
        return Kind.PLAINS;
    }

    /** Safe on any thread: only reads from the noise. */
    static MapNet.LandPayload draw(ServerLevel level, int world, int tileX, int tileZ) {
        RandomState random = level.getChunkSource().randomState();
        Climate.Sampler sampler = random.sampler();
        var biomes = level.getChunkSource().getGenerator().getBiomeSource();
        boolean islands = SpiritWorld.is(level);
        DensityFunction solid = random.router().finalDensity();
        Map<Holder<Biome>, Kind> known = new HashMap<>();
        byte[] kinds = new byte[POINTS * POINTS], heights = new byte[POINTS * POINTS];
        for (int j = 0; j < POINTS; j++) for (int i = 0; i < POINTS; i++) {
            int x = tileX * SIZE + i * STEP, z = tileZ * SIZE + j * STEP, high;
            if (islands) {
                high = 0;
                for (int y = 232; y > 56 && high == 0; y -= 12) if (solid.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0) high = y;
            } else high = Math.round(64 + 128 * Climate.unquantizeCoord(sampler.sample(x >> 2, 16, z >> 2).depth()));
            int n = j * POINTS + i;
            heights[n] = (byte) Math.clamp(high / 2, 0, 127);
            kinds[n] = (byte) (islands && high == 0 ? Kind.VOID : known.computeIfAbsent(biomes.getNoiseBiome(x >> 2, islands ? 25 : 20, z >> 2, sampler), Terrain::of)).ordinal();
        }
        return new MapNet.LandPayload(world, tileX, tileZ, kinds, heights);
    }
}
