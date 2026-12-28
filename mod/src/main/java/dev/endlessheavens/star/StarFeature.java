package dev.endlessheavens.star;

import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.DecoBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Runs once in every chunk of the Star Sea: docks, the way up from them, and what makes one kind of star look different from the others. */
public class StarFeature extends Feature<NoneFeatureConfiguration> {
    public StarFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        int x0 = context.origin().getX() & ~15, z0 = context.origin().getZ() & ~15;
        StarMap.Star s = StarSea.map(level.getLevel()).nearest(x0 + 8, z0 + 8);
        if (s.distance(x0 + 8, z0 + 8) > s.radius() + 40) return false;
        RandomSource r = context.random();
        switch (s.kind()) {
            case EMBER -> ember(level, s, x0, z0, r);
            case FROST -> { for (int i = r.nextInt(3); i > 0; i--) spire(level, s, x0 + r.nextInt(16), z0 + r.nextInt(16), 7 + r.nextInt(16), 2 + r.nextInt(2), r, Blocks.PACKED_ICE.defaultBlockState(), Blocks.BLUE_ICE.defaultBlockState()); }
            case IRON -> { if (r.nextInt(3) == 0) spire(level, s, x0 + r.nextInt(16), z0 + r.nextInt(16), 6 + r.nextInt(12), 2, r, Blocks.DEEPSLATE.defaultBlockState(), ModBlocks.STAR_IRON_ORE.get().defaultBlockState()); }
            case BROKEN -> { if (r.nextInt(3) == 0) debris(level, s, x0 + r.nextInt(16), z0 + r.nextInt(16), r); }
            default -> {}
        }
        if ((s.kind() == StarMap.Kind.IRON || s.kind() == StarMap.Kind.BROKEN) && r.nextInt(3) == 0) crystals(level, s, x0 + 3 + r.nextInt(10), z0 + 3 + r.nextInt(10), r);
        road(level, s, x0, z0);
        BlockPos dock = s.dock();
        if (dock.getX() >> 4 == x0 >> 4 && dock.getZ() >> 4 == z0 >> 4) StarSea.place(level, dock, "star_dock", StarSea.DECK);
        return true;
    }

    private static int top(WorldGenLevel level, int x, int z) { return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1; }

    private static boolean onRoad(StarMap.Star s, int x, int z, int wide) { return Math.abs(x - s.x()) <= wide && z > s.z(); }

    /** From the dock towards the middle. In a harbour it ends at the gate of the city. */
    private static void road(WorldGenLevel level, StarMap.Star s, int x0, int z0) {
        boolean harbour = s.kind() == StarMap.Kind.HARBOUR;
        int from = harbour ? 105 : (int) (s.radius() * 0.6), to = (int) (s.radius() * 0.95F);
        for (int x = Math.max(x0, s.x() - 4); x <= Math.min(x0 + 15, s.x() + 4); x++) for (int z = z0; z < z0 + 16; z++) {
            int dz = z - s.z(), dx = Math.abs(x - s.x());
            if (dz < from || dz > to) continue;
            int y = top(level, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            BlockState there = level.getBlockState(pos);
            if (Math.abs(y + 1 - s.y()) > 6 || !(there.is(BlockTags.DIRT) || there.is(BlockTags.BASE_STONE_OVERWORLD) || there.is(BlockTags.SAND) || there.is(BlockTags.SNOW) || there.is(BlockTags.ICE) || there.is(Blocks.BASALT) || there.is(Blocks.BLACKSTONE) || there.is(Blocks.CALCITE) || there.is(Blocks.END_STONE))) continue;
            for (int i = 1; i < 6; i++) if (!level.getBlockState(pos.above(i)).isAir()) level.setBlock(pos.above(i), Blocks.AIR.defaultBlockState(), 2);
            if (dx == 4) {
                if (dz % 14 != 0) continue;
                level.setBlock(pos, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
                level.setBlock(pos.above(), Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState(), 2);
                level.setBlock(pos.above(2), Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState(), 2);
                level.setBlock(pos.above(3), DecoBlocks.ALL.get("palace_lantern").get().defaultBlockState(), 2);
            } else if (dx <= 2 || dx == 3 && harbour) {
                Block b = dx == (harbour ? 3 : 2) ? Blocks.POLISHED_DEEPSLATE : (x * 7 + z * 13 & 7) < 2 ? Blocks.DEEPSLATE_TILES : harbour ? DecoBlocks.ALL.get("white_marble").get() : Blocks.POLISHED_ANDESITE;
                level.setBlock(pos, b.defaultBlockState(), 2);
            }
        }
    }

    /** The mountain of an ember star is open at the top. */
    private static void ember(WorldGenLevel level, StarMap.Star s, int x0, int z0, RandomSource r) {
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            if (s.distance(x, z) > s.radius() * 0.175) continue;
            int y = top(level, x, z);
            if (y < s.y()) continue;
            level.setBlock(new BlockPos(x, y, z), Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
            for (int h = y + 1; h < s.y() + 31; h++) level.setBlock(new BlockPos(x, h, z), Blocks.LAVA.defaultBlockState(), 2);
        }
        for (int i = r.nextInt(4); i > 0; i--) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = top(level, x, z);
            if (s.distance(x, z) < s.radius() * 0.26 || s.distance(x, z) > s.radius() * 0.9 || onRoad(s, x, z, 6) || y < s.y() - 5) continue;
            for (int k = 0; k < 6; k++) { // a group of basalt columns
                int px = x + r.nextInt(4), pz = z + r.nextInt(4), py = top(level, px, pz);
                if (py < s.y() - 5) continue;
                for (int h = 1 + r.nextInt(6); h > 0; h--) level.setBlock(new BlockPos(px, py + h, pz), Blocks.BASALT.defaultBlockState(), 2);
            }
        }
    }

    /** A leaning point of ice or rock with something better inside. */
    private static void spire(WorldGenLevel level, StarMap.Star s, int x, int z, int height, int wide, RandomSource r, BlockState out, BlockState in) {
        int y = top(level, x, z);
        if (y < s.y() - 4 || s.distance(x, z) > s.radius() * 0.88 || onRoad(s, x, z, 9)) return;
        double leanX = (r.nextDouble() - 0.5) * 0.4, leanZ = (r.nextDouble() - 0.5) * 0.4;
        for (int h = -3; h <= height; h++) {
            double w = (wide + 0.6) * (1 - Math.max(0, h) / (height + 1.0));
            int cx = x + (int) Math.round(leanX * h), cz = z + (int) Math.round(leanZ * h);
            for (int dx = -wide; dx <= wide; dx++) for (int dz = -wide; dz <= wide; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= w) level.setBlock(new BlockPos(cx + dx, y + h, cz + dz), d < 0.8 && r.nextInt(3) > 0 ? in : out, 2);
            }
        }
    }

    /** A group of crystal needles, never where people walk. */
    private static void crystals(WorldGenLevel level, StarMap.Star s, int x, int z, RandomSource r) {
        if (onRoad(s, x, z, 12) || s.distance(x, z) < 24 || s.distance(x, z) > s.radius() * 0.92) return;
        for (int i = 2 + r.nextInt(4); i > 0; i--) {
            int px = x + r.nextInt(5) - 2, pz = z + r.nextInt(5) - 2, y = top(level, px, pz), high = r.nextInt(5) == 0 ? 9 + r.nextInt(8) : 2 + r.nextInt(5);
            if (y < s.y() - 6) continue;
            for (int h = 1; h <= high; h++) level.setBlock(new BlockPos(px, y + h, pz), Blocks.AMETHYST_BLOCK.defaultBlockState(), 2);
            level.setBlock(new BlockPos(px, y + high + 1, pz), Blocks.AMETHYST_CLUSTER.defaultBlockState(), 2);
        }
    }

    /** Pieces that hang where the star broke. */
    private static void debris(WorldGenLevel level, StarMap.Star s, int x, int z, RandomSource r) {
        if (onRoad(s, x, z, 14) || s.distance(x, z) < s.radius() * 0.5) return;
        int y = s.y() + 14 + r.nextInt(26), size = 2 + r.nextInt(3);
        for (int dx = -size; dx <= size; dx++) for (int dy = -size; dy <= size; dy++) for (int dz = -size; dz <= size; dz++) {
            double d = Math.sqrt(dx * dx + dy * dy * 1.6 + dz * dz) + r.nextDouble() * 0.8;
            if (d > size) continue;
            level.setBlock(new BlockPos(x + dx, y + dy, z + dz), (d < 1.4 ? r.nextInt(3) == 0 ? ModBlocks.STAR_IRON_ORE.get() : Blocks.AMETHYST_BLOCK : r.nextInt(4) == 0 ? Blocks.OBSIDIAN : Blocks.END_STONE).defaultBlockState(), 2);
        }
    }
}
