package dev.endlessheavens.road;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.DecoBlocks;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.OrnamentBlock;
import dev.endlessheavens.world.SiteStructure;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** Builds the part of the roads that lies in one chunk: the way itself, bridges, lanterns, milestones and the houses beside it. */
public class RoadFeature extends Feature<NoneFeatureConfiguration> {
    /** Points between two lanterns, and between two milestones. */
    private static final int LANTERN = 11, STONE = 58, FIRST = 10;
    public RoadFeature() { super(NoneFeatureConfiguration.CODEC); }

    private static Block deco(String name) { return DecoBlocks.ALL.get(name).get(); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        Roads roads = Roads.of(level.getLevel());
        if (roads == null) return false;
        ChunkPos chunk = new ChunkPos(context.origin());
        List<Roads.Way> ways = roads.through(chunk);
        List<Roads.Way> trails = roads.trailsThrough(chunk);
        // The paths first: where they meet a road, the road is what one sees
        for (List<Roads.Way> some : List.of(trails, ways)) for (Roads.Way way : some) {
            for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) column(level, way, x, z);
        }
        for (Roads.Way way : ways) {
            beside(level, way, chunk, List.of());
            for (Roads.Stop stop : way.stops) if (new ChunkPos(stop.pos()).equals(chunk)) house(level, stop);
        }
        for (Roads.Way trail : trails) beside(level, trail, chunk, ways);
        return !ways.isEmpty() || !trails.isEmpty();
    }

    // --- The road itself ---

    /** 0 to 99, always the same at the same place. */
    private static int dice(int x, int z) { return Math.floorMod((int) (Mth.getSeed(x, 7, z) >> 9), 100); }

    /** Trodden earth in the middle, stones and dust at the edge. Close to a gate and between great cities there are flagstones. */
    private static Block surface(int x, int z, boolean paved, boolean edge) {
        int d = dice(x, z);
        if (paved) return d < (edge ? 55 : 82) ? deco("flagstones") : d < 90 ? Blocks.GRAVEL : Blocks.DIRT_PATH;
        return d < (edge ? 60 : 90) ? Blocks.DIRT_PATH : d < (edge ? 82 : 96) ? Blocks.COARSE_DIRT : Blocks.GRAVEL;
    }

    private static void column(WorldGenLevel level, Roads.Way way, int x, int z) {
        int i = way.nearest(x + 0.5, z + 0.5);
        double off = Math.hypot(way.x[i] - x - 0.5, way.z[i] - z - 0.5);
        if (off > way.half + 9 || !way.isBuilt(i)) return;
        // Between the two nearest points, so that curves and slopes are even
        double y = way.y[i];
        for (int k = i - 1; k <= i + 1; k += 2) {
            if (k < 0 || k >= way.x.length) continue;
            double dx = way.x[k] - way.x[i], dz = way.z[k] - way.z[i], t = ((x + 0.5 - way.x[i]) * dx + (z + 0.5 - way.z[i]) * dz) / (dx * dx + dz * dz);
            if (t <= 0 || t > 1) continue;
            off = Math.hypot(way.x[i] + t * dx - x - 0.5, way.z[i] + t * dz - z - 0.5);
            y = Mth.lerp(t, way.y[i], way.y[k]);
            break;
        }
        int road = (int) Math.round(y);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, road, z);
        if (SiteStructure.isInside(level, pos)) return;
        boolean inside = off <= way.half;
        int land = ground(level, x, z);
        if (way.bridge[i]) {
            bridge(level, way, i, x, z, off, road, land);
            return;
        }
        // At the gates of a settlement the land is still as it was before anybody built there, so a path may need a high dam
        int deep = way.a == way.b && i * Roads.STEP < 24 ? 26 : 8;
        if (inside) {
            clear(level, pos, x, z, road + 1, Math.max(road + 5, Math.min(land, road + 24)));
            for (int k = road - 1; k > road - deep && !level.getBlockState(pos.set(x, k, z)).isSolidRender(level, pos); k--) level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
            int gate = Math.min(i, way.x.length - 1 - i) * Roads.STEP;
            boolean paved = way.half > 2.4 || gate < 60 && dice(z, x) * 0.4 > gate - 30;
            level.setBlock(pos.set(x, road, z), surface(x, z, paved, off > way.half - 0.9).defaultBlockState(), 2);
            return;
        }
        // The banks: cut where the land is too high, fill where it falls away
        double past = off - way.half;
        int high = road + (int) Math.floor(past * 1.3 + 0.4), low = road - (int) Math.floor(past * 1.1);
        if (past < 1.6) clear(level, pos, x, z, Math.max(road, Math.min(land, high)) + 1, road + 4);
        if (land > high) {
            BlockState top = level.getBlockState(pos.set(x, land, z));
            clear(level, pos, x, z, high + 1, Math.min(land + 2, high + 26));
            if (top.is(BlockTags.DIRT)) level.setBlock(pos.set(x, high, z), top, 2);
        } else if (land < low && land > low - (past < 3 ? deep + 1 : 9)) {
            for (int k = land + 1; k < low; k++) level.setBlock(pos.set(x, k, z), Blocks.DIRT.defaultBlockState(), 2);
            level.setBlock(pos.set(x, low, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            if (level.getBlockState(pos.set(x, land, z)).is(Blocks.GRASS_BLOCK)) level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
        }
    }

    /** The highest block that is neither plant nor water. */
    private static int ground(WorldGenLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z);
        while (pos.getY() > level.getMinBuildHeight() + 1) {
            BlockState s = level.getBlockState(pos);
            if (!s.isAir() && s.getFluidState().isEmpty() && s.isSolidRender(level, pos) && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS)) break;
            pos.move(0, -1, 0);
        }
        return pos.getY();
    }

    private static void clear(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int from, int to) {
        for (int y = to; y >= from; y--) if (!level.isEmptyBlock(pos.set(x, y, z))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
    }

    private static void bridge(WorldGenLevel level, Roads.Way way, int i, int x, int z, double off, int road, int land) {
        if (off > way.half + 1) return;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        clear(level, pos, x, z, road + 1, road + 5);
        boolean edge = off > way.half;
        level.setBlock(pos.set(x, road, z), (edge ? deco("vermilion_pillar").defaultBlockState().setValue(RotatedPillarBlock.AXIS, alongX(way, i) ? Direction.Axis.X : Direction.Axis.Z) : Blocks.DARK_OAK_PLANKS.defaultBlockState()), 2);
        if (!edge) return;
        BlockState rail = deco("vermilion_railing").defaultBlockState();
        level.setBlock(pos.set(x, road + 1, z), rail, 2);
        level.getChunk(pos).markPosForPostprocessing(pos); // joins the others once everything stands
        if (Math.floorMod(alongX(way, i) ? x : z, 7) != 0) return;
        for (int y = road - 1; y > Math.max(land - 1, road - 40); y--) level.setBlock(pos.set(x, y, z), deco("vermilion_pillar").defaultBlockState(), 2);
        if (Math.floorMod(alongX(way, i) ? x : z, 14) == 0) level.setBlock(pos.set(x, road + 2, z), deco("paper_lantern").defaultBlockState(), 2);
    }

    static boolean alongX(Roads.Way way, int i) {
        int a = Math.max(0, i - 1), b = Math.min(way.x.length - 1, i + 1);
        return Math.abs(way.x[b] - way.x[a]) > Math.abs(way.z[b] - way.z[a]);
    }

    // --- What stands beside it ---

    private static void beside(WorldGenLevel level, Roads.Way way, ChunkPos chunk, List<Roads.Way> roads) {
        boolean trail = way.a == way.b;
        int n = way.x.length;
        for (int i = FIRST; i < n - FIRST; i++) {
            boolean stone = !trail && (i == FIRST || i == n - 1 - FIRST || i % STONE == 0 && i > STONE / 2 && i < n - STONE / 2), lantern = i % LANTERN == 5;
            if (!stone && !lantern || !way.isBuilt(i) || way.bridge[i] || i > 1 && way.bridge[i - 1] || i + 1 < n && way.bridge[i + 1]) continue;
            double dx = way.x[i + 1] - way.x[i - 1], dz = way.z[i + 1] - way.z[i - 1], l = Math.hypot(dx, dz);
            int side = stone || i / LANTERN % 2 == 0 ? 1 : -1;
            if (lantern && !stone && i / LANTERN % 2 == 0 && (i - 1) % STONE < 3) side = -1;
            double far = way.half + 1.6;
            int x = (int) Math.floor(way.x[i] - dz / l * side * far), z = (int) Math.floor(way.z[i] + dx / l * side * far), y = (int) Math.round(way.y[i]);
            if (roads.stream().anyMatch(w -> w.distance(x + 0.5, z + 0.5) < w.half + 1.5)) continue;
            BlockPos pos = new BlockPos(x, y, z);
            if (!new ChunkPos(pos).equals(chunk) || SiteStructure.isInside(level, pos) || way.stops.stream().anyMatch(s -> Math.abs(s.pos().getX() - x) < 8 && Math.abs(s.pos().getZ() - z) < 8)) continue;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) { // a small niche in the slope, so that it can be seen
                int land = ground(level, x + a, z + c);
                if (land > y + 1 || land == y + 1 && way.distance(x + a + 0.5, z + c + 0.5) < far) {
                    clear(level, m, x + a, z + c, y + 1, Math.max(y + 4, Math.min(land + 2, y + 12)));
                    if (level.getBlockState(m.set(x + a, y, z + c)).is(BlockTags.DIRT)) level.setBlock(m, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                }
            }
            clear(level, m, x, z, y + 1, y + 4);
            for (int k = y; k > y - 7 && (k == y || !level.getBlockState(m.set(x, k, z)).isSolidRender(level, m)); k--) level.setBlock(m.set(x, k, z), (k == y ? deco("flagstones") : Blocks.DIRT).defaultBlockState(), 2);
            Direction to = Direction.getNearest(way.x[i] - x - 0.5, 0, way.z[i] - z - 0.5);
            if (stone) level.setBlock(pos.above(), ModBlocks.MILESTONE.get().defaultBlockState().setValue(OrnamentBlock.FACING, to), 2);
            else {
                level.setBlock(pos.above(), Blocks.STONE_BRICK_WALL.defaultBlockState(), 2);
                level.setBlock(pos.above(2), deco("stone_lantern").defaultBlockState().setValue(OrnamentBlock.FACING, to), 2);
            }
        }
    }

    /** The first layer of a template replaces the ground. What is missing below is filled up. */
    private static void house(WorldGenLevel level, Roads.Stop stop) {
        StructureTemplate template = level.getLevel().getStructureManager().getOrCreate(EndlessHeavens.id("road_" + stop.kind().name().toLowerCase(java.util.Locale.ROOT)));
        Vec3i size = template.getSize();
        if (size.getX() == 0) return;
        Rotation turn = Rotation.values()[stop.turn()];
        BlockPos middle = stop.pos();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int rx = size.getX() / 2, rz = size.getZ() / 2;
        for (int a = -rx - 2; a <= rx + 2; a++) for (int c = -rz - 2; c <= rz + 2; c++) {
            BlockPos q = new BlockPos(a, 0, c).rotate(turn).offset(middle);
            int x = q.getX(), z = q.getZ(), land = ground(level, x, z), out = Math.max(Math.abs(a) - rx, Math.abs(c) - rz);
            if (out > 0) { // a step or two down to the land, or up to it
                if (land > middle.getY() + out) clear(level, pos, x, z, middle.getY() + out + 1, land + 3);
                else for (int y = land + 1; y <= middle.getY() - out; y++) level.setBlock(pos.set(x, y, z), (y == middle.getY() - out ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), 2);
                continue;
            }
            clear(level, pos, x, z, middle.getY(), Math.max(land + 2, middle.getY() + size.getY()));
            for (int y = middle.getY() - 1; y > middle.getY() - 12 && !level.getBlockState(pos.set(x, y, z)).isSolidRender(level, pos); y--) level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
        }
        BlockPos corner = middle.offset(new BlockPos(-rx, 0, -rz).rotate(turn));
        template.placeInWorld(level, corner, corner, new StructurePlaceSettings().setRotation(turn).setFinalizeEntities(true), level.getRandom(), 2);
    }
}
