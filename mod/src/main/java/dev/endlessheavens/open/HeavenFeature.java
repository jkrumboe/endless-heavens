package dev.endlessheavens.open;

import dev.endlessheavens.block.DecoBlocks;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.star.StarSea;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** What a law leaves behind in its land: giant trees, rings of stone, floating rock, and the shells of dead worlds. Also the places in the middle and the way into the city. */
public class HeavenFeature extends Feature<NoneFeatureConfiguration> {
    public HeavenFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        int x0 = context.origin().getX() & ~15, z0 = context.origin().getZ() & ~15;
        HeavenMap.Land l = OpenHeaven.map(level.getLevel()).nearest(x0 + 8, z0 + 8);
        double far = l.distance(x0 + 8, z0 + 8);
        if (far > l.radius() + 60) return false;
        RandomSource r = context.random();
        int x = x0 + 4 + r.nextInt(8), z = z0 + 4 + r.nextInt(8);
        boolean open = far > 48 && far < l.radius() * 0.9;
        switch (l.kind()) {
            case LIFE -> { if (open && r.nextInt(9) == 0) giant(level, x, z, r); }
            case CALM -> { if (open && r.nextInt(13) == 0) ring(level, x, z, r); }
            case FORCE -> { if (open && r.nextInt(3) == 0) floating(level, x, z, r); }
            case END -> shells(level, l, x0, z0);
            case CITY -> {
                road(level, l, x0, z0);
                dais(level, l.cradle(), x0, z0, Blocks.POLISHED_DIORITE, DecoBlocks.ALL.get("white_marble").get(), Blocks.QUARTZ_PILLAR, Blocks.GOLD_BLOCK, ModBlocks.WORLD_CRADLE.get());
                BlockPos dock = l.dock();
                if (dock.getX() >> 4 == x0 >> 4 && dock.getZ() >> 4 == z0 >> 4) StarSea.place(level, dock, "star_dock", 8);
            }
        }
        switch (l.kind()) {
            case LIFE -> dais(level, l.centre(), x0, z0, Blocks.MOSSY_STONE_BRICKS, Blocks.MOSS_BLOCK, Blocks.OAK_LOG, Blocks.SHROOMLIGHT, ModBlocks.LAW_STONE.get());
            case CALM -> dais(level, l.centre(), x0, z0, Blocks.CALCITE, Blocks.SMOOTH_QUARTZ, Blocks.QUARTZ_PILLAR, Blocks.SEA_LANTERN, ModBlocks.LAW_STONE.get());
            case FORCE -> dais(level, l.centre(), x0, z0, Blocks.POLISHED_DEEPSLATE, Blocks.WAXED_CUT_COPPER, Blocks.WAXED_COPPER_BLOCK, Blocks.LIGHTNING_ROD, ModBlocks.LAW_STONE.get());
            case END -> dais(level, l.centre(), x0, z0, Blocks.POLISHED_TUFF, Blocks.CHISELED_TUFF_BRICKS, Blocks.BASALT, Blocks.SOUL_LANTERN, ModBlocks.LAW_STONE.get());
            default -> {}
        }
        return true;
    }

    private static int top(WorldGenLevel level, int x, int z) { return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1; }
    private static void set(WorldGenLevel level, int x, int y, int z, BlockState s) { level.setBlock(new BlockPos(x, y, z), s, 2); }

    /** A round place with eight pillars around whatever stands in its middle. */
    private static void dais(WorldGenLevel level, BlockPos middle, int x0, int z0, Block floor, Block inlay, Block pillar, Block light, Block heart) {
        for (int x = Math.max(x0, middle.getX() - 14); x <= Math.min(x0 + 15, middle.getX() + 14); x++) for (int z = Math.max(z0, middle.getZ() - 14); z <= Math.min(z0 + 15, middle.getZ() + 14); z++) {
            int dx = x - middle.getX(), dz = z - middle.getZ(), y = middle.getY() - 1;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > 13.4) continue;
            for (int h = 1; h < 12; h++) if (!level.isEmptyBlock(new BlockPos(x, y + h, z))) set(level, x, y + h, z, Blocks.AIR.defaultBlockState());
            for (int h = 0; h < 7; h++) if (h < 2 || !level.getBlockState(new BlockPos(x, y - h, z)).isSolid()) set(level, x, y - h, z, floor.defaultBlockState());
            boolean cross = (dx == 0 || dz == 0) && d > 4 && d < 11, circle = Math.abs(d - 4) < 0.6 || Math.abs(d - 12) < 0.6;
            if (cross || circle) set(level, x, y, z, inlay.defaultBlockState());
            if (floor == Blocks.CALCITE && !cross && d > 5 && d < 11.2) { // the water that has never moved
                set(level, x, y - 1, z, inlay.defaultBlockState());
                set(level, x, y, z, Blocks.WATER.defaultBlockState());
            }
            boolean straight = Math.abs(dx) == 10 && dz == 0 || Math.abs(dz) == 10 && dx == 0;
            if (straight || Math.abs(dx) == 7 && Math.abs(dz) == 7) { // the outer ones are higher
                int high = straight ? 7 : 4;
                for (int h = 0; h <= high; h++) set(level, x, y + h, z, pillar.defaultBlockState());
                set(level, x, y + high + 1, z, light.defaultBlockState());
            }
            if (dx == 0 && dz == 0) {
                set(level, x, y, z, inlay.defaultBlockState());
                set(level, x, y + 1, z, heart.defaultBlockState());
            }
        }
    }

    /** From the dock to the gate of the city. */
    private static void road(WorldGenLevel level, HeavenMap.Land l, int x0, int z0) {
        for (int x = Math.max(x0, l.x() - 6); x <= Math.min(x0 + 15, l.x() + 6); x++) for (int z = z0; z < z0 + 16; z++) {
            int dz = z - l.z(), dx = Math.abs(x - l.x()), y = HeavenMap.GROUND - 1;
            if (dz < 153 || dz > l.radius() * 0.95F) continue;
            for (int h = 1; h < 9; h++) if (!level.isEmptyBlock(new BlockPos(x, y + h, z))) set(level, x, y + h, z, Blocks.AIR.defaultBlockState());
            if (dx <= 5) set(level, x, y, z, (dx == 5 ? Blocks.QUARTZ_BRICKS : dx == 0 && dz % 3 != 0 ? Blocks.CHISELED_QUARTZ_BLOCK : (x * 7 + z * 13 & 7) < 2 ? Blocks.POLISHED_DIORITE : DecoBlocks.ALL.get("white_marble").get()).defaultBlockState());
            else if (dz % 12 == 0) {
                for (int h = 1; h < 5; h++) set(level, x, y + h, z, Blocks.QUARTZ_PILLAR.defaultBlockState());
                set(level, x, y + 5, z, DecoBlocks.ALL.get("palace_lantern").get().defaultBlockState());
            }
        }
        // the short way to the place where worlds are made
        BlockPos c = l.cradle();
        for (int x = Math.max(x0, l.x() + 6); x <= Math.min(x0 + 15, c.getX() - 13); x++) for (int z = Math.max(z0, c.getZ() - 2); z <= Math.min(z0 + 15, c.getZ() + 2); z++) {
            for (int h = 0; h < 8; h++) set(level, x, HeavenMap.GROUND + h, z, Blocks.AIR.defaultBlockState());
            set(level, x, HeavenMap.GROUND - 1, z, (Math.abs(z - c.getZ()) == 2 ? Blocks.QUARTZ_BRICKS : DecoBlocks.ALL.get("white_marble").get()).defaultBlockState());
        }
    }

    /** A tree that has never been told how large trees are. */
    private static void giant(WorldGenLevel level, int x, int z, RandomSource r) {
        int y = top(level, x, z), high = 26 + r.nextInt(14);
        if (y < HeavenMap.SEA + 2 || !level.getBlockState(new BlockPos(x, y, z)).is(net.minecraft.tags.BlockTags.DIRT)) return;
        boolean pink = r.nextInt(3) == 0;
        BlockState wood = (pink ? Blocks.CHERRY_WOOD : Blocks.OAK_WOOD).defaultBlockState(), leaf = (pink ? Blocks.CHERRY_LEAVES : r.nextBoolean() ? Blocks.AZALEA_LEAVES : Blocks.OAK_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int h = -3; h <= high; h++) {
            double w = h < 6 ? 2.1 + (6 - h) * 0.3 : h < high - 10 ? 2.1 : 1.3;
            for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) if (Math.sqrt(dx * dx + dz * dz) + ((dx * 5 + dz * 3 & 3) == 0 && h < 5 ? -0.7 : 0) <= w) set(level, x + dx, y + h, z + dz, wood);
        }
        int crowns = 5 + r.nextInt(3);
        for (int i = 0; i <= crowns; i++) {
            double a = i * 2.4 + r.nextDouble(), out = i == 0 ? 0 : 5 + r.nextDouble() * 3;
            int cx = x + (int) Math.round(Math.cos(a) * out), cz = z + (int) Math.round(Math.sin(a) * out), cy = y + high - (i == 0 ? -1 : 2 + r.nextInt(9));
            for (double t = 0; t < 1; t += 0.1) set(level, (int) Math.round(x + (cx - x) * t), (int) Math.round(cy - 4 + 4 * t), (int) Math.round(z + (cz - z) * t), wood);
            double size = 4.4 + r.nextDouble() * 1.4;
            for (int dx = -6; dx <= 6; dx++) for (int dy = -3; dy <= 4; dy++) for (int dz = -6; dz <= 6; dz++) {
                double d = Math.sqrt(dx * dx + dy * dy * 2.4 + dz * dz) + r.nextDouble() * 0.9;
                BlockPos p = new BlockPos(cx + dx, cy + dy, cz + dz);
                if (d < size && level.isEmptyBlock(p)) level.setBlock(p, r.nextInt(70) == 0 ? Blocks.SHROOMLIGHT.defaultBlockState() : leaf, 2);
            }
        }
    }

    /** A ring that stands upright in the water. Nobody knows who walked through it. */
    private static void ring(WorldGenLevel level, int x, int z, RandomSource r) {
        int size = 5 + r.nextInt(5), y = top(level, x, z) + size - 2;
        boolean along = r.nextBoolean(), broken = r.nextInt(3) == 0;
        for (int i = -size - 1; i <= size + 1; i++) for (int h = -size - 1; h <= size + 1; h++) {
            double d = Math.sqrt(i * i + h * h);
            if (Math.abs(d - size) > 0.8 || broken && i > 1 && h > 1) continue;
            for (int k = 0; k < 2; k++) set(level, along ? x + i : x + k, y + h, along ? z + k : z + i, (Math.abs(i) < 1 || Math.abs(h) < 1 ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.SMOOTH_QUARTZ).defaultBlockState());
        }
    }

    /** Rock that a blow has thrown up and that has not come down yet. */
    private static void floating(WorldGenLevel level, int x, int z, RandomSource r) {
        int y = top(level, x, z) + 12 + r.nextInt(20), size = 2 + r.nextInt(4);
        for (int dx = -size; dx <= size; dx++) for (int dz = -size; dz <= size; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz) + r.nextDouble() * 0.7;
            if (d > size) continue;
            int deep = 1 + (int) ((size - d) * 1.6);
            for (int h = 0; h < deep; h++) set(level, x + dx, y - h, z + dz, (h == 0 ? Blocks.TUFF : r.nextInt(12) == 0 ? ModBlocks.STAR_IRON_ORE.get() : Blocks.DEEPSLATE).defaultBlockState());
        }
        if (size > 3) {
            for (int h = 1; h < 4; h++) set(level, x, y + h, z, Blocks.WAXED_CUT_COPPER.defaultBlockState());
            set(level, x, y + 4, z, Blocks.LIGHTNING_ROD.defaultBlockState());
        }
    }

    /** Worlds that somebody has given up. Only the shell is left, half sunk into the ash. */
    private static void shells(WorldGenLevel level, HeavenMap.Land l, int x0, int z0) {
        for (int i = 0; i < 9; i++) {
            long d = RandomSupport.mixStafford13(l.dice() + i * 7919L);
            double a = Math.toRadians(i * 40 + Math.floorMod(d, 25L)), out = l.radius() * (0.36 + 0.44 * Math.floorMod(d >> 10, 100L) / 100.0);
            int size = 13 + (int) Math.floorMod(d >> 20, 20L), cx = l.x() + (int) (Math.cos(a) * out), cz = l.z() + (int) (Math.sin(a) * out), cy = 70 + size / 4;
            if (cx + size < x0 || cx - size > x0 + 15 || cz + size < z0 || cz - size > z0 + 15) continue;
            double tilt = Math.floorMod(d >> 30, 628L) / 100.0;
            for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) for (int y = Math.max(62, cy - size); y <= cy + size; y++) {
                double dx = x - cx, dy = y - cy, dz = z - cz, far = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (far > size) continue;
                BlockPos p = new BlockPos(x, y, z);
                if (far < size - 2.2) {
                    if (y > 72 && !level.isEmptyBlock(p)) set(level, x, y, z, Blocks.AIR.defaultBlockState());
                    continue;
                }
                // broken open on one side, with cracks running through the rest
                double hole = (dx * Math.cos(tilt) + dz * Math.sin(tilt) + 0.9 * dy) / size, turn = Math.atan2(dz, dx), crack = Math.sin(turn * 5 + dy * 0.35 + i) + 0.6 * Math.sin(turn * 11 - dy * 0.6);
                if (hole > 0.62 || Math.abs(crack) < 0.12) {
                    if (y > 74 && !level.isEmptyBlock(p)) set(level, x, y, z, Blocks.AIR.defaultBlockState());
                    continue;
                }
                boolean inner = far < size - 1.2;
                int pick = Math.floorMod((x * 73428767 ^ y * 912931 ^ z * 42317861) >> 5, 24);
                level.setBlock(p, (inner ? pick == 0 ? Blocks.OCHRE_FROGLIGHT : pick < 9 ? Blocks.CALCITE : Blocks.SMOOTH_BASALT : pick < 5 ? Blocks.TUFF : pick < 8 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.BASALT).defaultBlockState().trySetValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), 2);
            }
        }
    }
}
