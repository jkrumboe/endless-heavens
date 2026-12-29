package dev.endlessheavens.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.endlessheavens.EndlessHeavens;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** A whole settlement: first the land is shaped, then the buildings are placed tile by tile, so that size costs little. */
public class SiteStructure extends Structure {
    public static final MapCodec<SiteStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
            Codec.STRING.fieldOf("site").forGetter(s -> s.site),
            Codec.INT.optionalFieldOf("rough", 16).forGetter(s -> s.rough),
            Codec.INT.optionalFieldOf("lowest", 64).forGetter(s -> s.lowest),
            Codec.BOOL.optionalFieldOf("floating", false).forGetter(s -> s.floating),
            Codec.STRING.optionalFieldOf("kind", "").forGetter(s -> s.kind),
            Codec.STRING.optionalFieldOf("world", "").forGetter(s -> s.world),
            SpreadPlacement.Grid.MAP.codec().optionalFieldOf("grid").forGetter(s -> s.grid)).apply(i, SiteStructure::new));

    private final String site;
    /** How uneven the land may be, in blocks. */
    private final int rough, lowest;
    /** Brings its own island and does not need any ground. */
    private final boolean floating;
    /** village, town, city or capital. Empty for everything where no citizens live. */
    private final String kind;
    /** Only set where it does not follow from whether it floats. */
    private final String world;
    /** Only for places that are too large for one start. */
    private final Optional<SpreadPlacement.Grid> grid;

    public SiteStructure(StructureSettings settings, String site, int rough, int lowest, boolean floating, String kind, String world, Optional<SpreadPlacement.Grid> grid) {
        super(settings);
        this.site = site;
        this.rough = rough;
        this.lowest = lowest;
        this.floating = floating;
        this.kind = kind;
        this.world = world;
        this.grid = grid;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        Site s = Site.get(site);
        ChunkPos start = grid.isEmpty() ? c.chunkPos() : grid.get().middle(c.seed(), c.chunkPos().x, c.chunkPos().z);
        if (start == null) return Optional.empty();
        BlockPos middle = start.getMiddleBlockPosition(0);
        // The game checks the biome last, but it is much cheaper than looking at the land, and most places fail here.
        if (!c.validBiome().test(c.biomeSource().getNoiseBiome(middle.getX() >> 2, 100 >> 2, middle.getZ() >> 2, c.randomState().sampler()))) return Optional.empty();
        // If a mountain is in the way, a step to the side is often enough. The game only looks eight chunks around a start.
        int step = grid.isPresent() ? 0 : Math.min(40, 120 - Math.max(s.width, s.depth) / 2), base = NOWHERE;
        for (int i = 0; i < (step >= 12 ? 5 : 1) && base == NOWHERE; i++) {
            BlockPos there = i == 0 ? middle : middle.relative(Direction.from2DDataValue(i - 1), step);
            base = level(c, s, there);
            if (base != NOWHERE) middle = there;
        }
        if (base == NOWHERE) return Optional.empty();
        BlockPos chosen = middle;
        // The front of the template is in the south. Turn it to where the way in is most even.
        RandomSource dice = c.random();
        if (grid.isPresent()) { // every start has to come to the same result
            WorldgenRandom same = new WorldgenRandom(new LegacyRandomSource(0));
            same.setLargeFeatureSeed(c.seed(), start.x, start.z);
            dice = same;
        }
        List<Rotation> rotations = Util.toShuffledList(Arrays.stream(Rotation.values()), dice);
        Rotation best = rotations.getFirst();
        int bestStep = Integer.MAX_VALUE;
        if (sphere() >= Settlement.STARS) best = Rotation.NONE; // the dock is always in the south
        else if (!floating) for (Rotation r : rotations) {
            BlockPos front = chosen.offset(new BlockPos(0, 0, s.depth / 2 + 6).rotate(r));
            int high = Math.abs(ground(c, front.getX(), front.getZ()) - base);
            if (high < bestStep) {
                best = r;
                bestStep = high;
            }
        }
        BlockPos centre = middle.atY(base);
        Rotation rotation = best;
        return Optional.of(new GenerationStub(centre, builder -> addPieces(builder, site, centre, rotation, c.chunkPos().x - start.x, c.chunkPos().z - start.z, grid.map(SpreadPlacement.Grid::step).orElse(0))));
    }

    private static final int NOWHERE = Integer.MIN_VALUE;

    /** The height somebody would build at here, or NOWHERE if the land is too rough. */
    private int level(GenerationContext c, Site s, BlockPos middle) {
        int bottom = c.heightAccessor().getMinBuildHeight();
        int[] heights = new int[49];
        for (int i = 0; i < 49; i++) {
            heights[i] = ground(c, middle.getX() + (i % 7 - 3) * s.width / 7, middle.getZ() + (i / 7 - 3) * s.depth / 7);
            if (heights[i] > bottom + 20) continue;
            if (!floating) return NOWHERE;
            heights[i] = lowest;
        }
        Arrays.sort(heights);
        if (heights[44] - heights[4] > rough) return NOWHERE;
        int base = Math.max(lowest, heights[24]);
        // How far the land around may rise above the settlement, or fall below it. More would be cut off like cake.
        int rise = Math.clamp(14 + rough / 5, 16, floating ? 16 : 24), fall = 14 + rough / 2;
        int bad = !floating && rough > 100 ? -6 : 0; // sects on a peak live with a few cliffs
        for (int side = 0; side < 4; side++) for (int i = 0; i < 8; i++) { // all around, where the land has to meet the settlement
            double along = i / 8.0 - 0.5;
            int x = (int) (s.width * (side == 0 ? along : side == 1 ? 0.5 : side == 2 ? -along : -0.5)), z = (int) (s.depth * (side == 0 ? -0.5 : side == 1 ? along : side == 2 ? 0.5 : -along));
            int edge = ground(c, middle.getX() + x, middle.getZ() + z);
            if ((edge > base + rise || !floating && edge < base - fall) && ++bad > 0) return NOWHERE;
        }
        return base;
    }

    private static int ground(GenerationContext c, int x, int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState());
    }

    private static void addPieces(StructurePiecesBuilder builder, String site, BlockPos centre, Rotation rotation, int dx, int dz, int step) {
        Site s = Site.get(site);
        BoundingBox all = s.box(centre, rotation, 0, -24, 0, s.width, s.top + 24, s.depth);
        if (step > 0) {
            int x = centre.getX(), z = centre.getZ(), half = step * 8;
            all = new BoundingBox(dx < 0 ? all.minX() : x + (dx > 0 ? half : -half), all.minY(), dz < 0 ? all.minZ() : z + (dz > 0 ? half : -half),
                    dx > 0 ? all.maxX() : x + (dx < 0 ? -half : half) - 1, all.maxY(), dz > 0 ? all.maxZ() : z + (dz < 0 ? -half : half) - 1);
        }
        builder.addPiece(new Land(site, centre, rotation, all));
        for (int i = 0; i < s.tiles.length; i++) {
            BoundingBox tile = s.tileBox(i, centre, rotation);
            if (step == 0) builder.addPiece(new Tile(site, i, centre, rotation, tile));
            // A giant place is built from nine starts in any order. Each keeps to its own part, or the ground of one would bury what another has built.
            else if (all.intersects(tile.minX(), tile.minZ(), tile.maxX(), tile.maxZ())) builder.addPiece(new Tile(site, i, centre, rotation, new BoundingBox(
                    Math.max(tile.minX(), all.minX()), tile.minY(), Math.max(tile.minZ(), all.minZ()), Math.min(tile.maxX(), all.maxX()), tile.maxY(), Math.min(tile.maxZ(), all.maxZ()))));
        }
    }

    public String site() { return site; }
    public String kind() { return kind; }
    public boolean isAbove() { return sphere() == Settlement.SKY; }
    /** Which world this belongs to: Settlement.EARTH, SKY or STARS. */
    public int sphere() { return world.equals("heaven") ? Settlement.HEAVEN : world.equals("stars") ? Settlement.STARS : floating ? Settlement.SKY : Settlement.EARTH; }
    /** How many chunks lie between the starts of a giant place, 0 for all others. */
    public int starts() { return grid.map(SpreadPlacement.Grid::step).orElse(0); }

    /** Puts the part of a plan that lies in one chunk into a world that is already there. */
    public static void build(net.minecraft.server.level.ServerLevel level, String site, BlockPos centre, BoundingBox box, ChunkPos chunk) {
        Site s = Site.get(site);
        level.getChunk(chunk.x, chunk.z);
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        new Land(site, centre, Rotation.NONE, s.box(centre, Rotation.NONE, 0, -24, 0, s.width, s.top + 24, s.depth)).postProcess(level, level.structureManager(), generator, level.random, box, chunk, centre);
        for (int i = 0; i < s.tiles.length; i++) {
            BoundingBox tile = s.tileBox(i, centre, Rotation.NONE);
            if (tile.intersects(box)) new Tile(site, i, centre, Rotation.NONE, tile).postProcess(level, level.structureManager(), generator, level.random, box, chunk, centre);
        }
    }

    /** During world generation: whether a settlement will stand here. Ores and caves far below are not affected. */
    public static boolean isBuiltUp(WorldGenLevel level, BlockPos pos) { return covers(level, pos, 12); }
    /** The same without the slope around it, where a road may already begin. */
    public static boolean isInside(WorldGenLevel level, BlockPos pos) { return covers(level, pos, 1); }

    private static boolean covers(WorldGenLevel level, BlockPos pos, int edge) {
        if (!(level instanceof net.minecraft.server.level.WorldGenRegion region)) return false;
        // Only the chunk in the middle may be asked: the starts of its neighbours can be out of reach.
        for (var start : region.getLevel().structureManager().forWorldGenRegion(region).startsForStructure(region.getCenter(), s -> s instanceof SiteStructure)) {
            if (start.getPieces().getFirst() instanceof Land land && land.covers(pos, edge)) return true;
        }
        return false;
    }

    @Override
    public StructureType<?> type() { return EndlessHeavens.SITE_STRUCTURE.get(); }

    /** What both kinds of pieces have to remember. */
    private abstract static class SitePiece extends StructurePiece {
        final String site;
        final BlockPos centre;
        final Rotation rotation;

        SitePiece(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType type, String site, BlockPos centre, Rotation rotation, BoundingBox box) {
            super(type, 0, box);
            this.site = site;
            this.centre = centre;
            this.rotation = rotation;
            setOrientation(Direction.NORTH);
        }

        SitePiece(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType type, CompoundTag tag) {
            super(type, tag);
            site = tag.getString("Site");
            centre = BlockPos.of(tag.getLong("Centre"));
            rotation = Rotation.valueOf(tag.getString("Rot"));
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putString("Site", site);
            tag.putLong("Centre", centre.asLong());
            tag.putString("Rot", rotation.name());
        }
    }

    private static final Block[] FLOWERS = {Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.DANDELION};

    private static final Block[] CROPS = {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS};

    /** Levels the ground and blends its edge into the land around. */
    public static class Land extends SitePiece {
        Land(String site, BlockPos centre, Rotation rotation, BoundingBox box) { super(EndlessHeavens.SITE_LAND.get(), site, centre, rotation, box); }
        public Land(StructurePieceSerializationContext context, CompoundTag tag) { super(EndlessHeavens.SITE_LAND.get(), tag); }

        private static Rotation reverse(Rotation r) { return r == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : r == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : r; }

        private int index(Site s, int x, int z) {
            BlockPos local = new BlockPos(x - centre.getX(), 0, z - centre.getZ()).rotate(reverse(rotation));
            return s.index(local.getX() + s.width / 2, local.getZ() + s.depth / 2);
        }

        boolean covers(BlockPos pos, int edge) {
            if (pos.getY() < centre.getY() - 24) return false;
            Site s = Site.get(site);
            int i = index(s, pos.getX(), pos.getZ());
            return i >= 0 && s.material[i] >= 0 && s.blend[i] < edge;
        }

        public BlockPos centre() { return centre; }
        public String site() { return site; }
        /** How far the plan is turned, in quarters. */
        public int turned() { return rotation.ordinal(); }
        /** Where the public teleportation array stands, or null. */
        @javax.annotation.Nullable
        public BlockPos array() {
            BlockPos local = Site.get(site).array;
            return local == null ? null : centre.offset(local.rotate(rotation));
        }
        /** From the middle to the edge of what is built on. */
        public int reach() { return Site.get(site).width / 2 - 16; }

        /** Where the main gate looks. */
        public net.minecraft.world.phys.Vec3 front() { return net.minecraft.world.phys.Vec3.atLowerCornerOf(new BlockPos(0, 0, 1).rotate(rotation)); }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
            Site s = Site.get(site);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            int min = level.getMinBuildHeight() + 1;
            for (int x = Math.max(box.minX(), boundingBox.minX()); x <= Math.min(box.maxX(), boundingBox.maxX()); x++) {
                for (int z = Math.max(box.minZ(), boundingBox.minZ()); z <= Math.min(box.maxZ(), boundingBox.maxZ()); z++) {
                    int i = index(s, x, z);
                    if (i < 0 || s.material[i] < 0 || s.blend[i] > 0 && dev.endlessheavens.road.Roads.crosses(level.getLevel(), chunk, x, z)) continue;
                    column(level, s, i, x, z, min, pos);
                }
            }
        }

        private void column(WorldGenLevel level, Site s, int i, int x, int z, int min, BlockPos.MutableBlockPos pos) {
            int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1, floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
            int goal = centre.getY() + s.height[i];
            BlockState top = s.palette[s.material[i]];
            if (s.blend[i] > 0) { // outside: slowly back to the natural height
                if (floor <= min + 8 || s.floating && floor < goal - 10) return; // an island may simply end
                float t = s.blend[i] / 16F;
                goal = Math.round(Mth.lerp(t * t * (3 - 2 * t), goal, floor));
                BlockState natural = level.getBlockState(pos.set(x, floor, z));
                if (goal == floor) return;
                if (goal >= surface || floor == surface) top = natural.is(net.minecraft.tags.BlockTags.DIRT) && floor == surface || !natural.isSolidRender(level, pos) ? Blocks.GRASS_BLOCK.defaultBlockState() : natural;
                else top = natural;
            }
            // Plants grew before the settlement came, so the present height counts here.
            int highest = s.blend[i] > 8 ? surface : Math.max(surface, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1);
            for (int y = goal + 1; y <= highest; y++) if (!level.isEmptyBlock(pos.set(x, y, z))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            boolean above = s.floating && s.blend[i] > 0; // next to a floating town there may be nothing below
            if (above && goal < floor && !level.getBlockState(pos.set(x, goal, z)).isSolidRender(level, pos)) return; // that was only an overhang
            level.setBlock(pos.set(x, goal, z), top, 2);
            boolean rock = !top.is(net.minecraft.tags.BlockTags.DIRT);
            int deep = s.thickness[i] & 255; // 0: down to solid ground
            for (int y = goal - 1; y > min; y--) {
                int d = goal - y;
                if (above && y <= floor) break;
                if (deep > 0 ? d > deep : d > 4 && y <= floor && level.getBlockState(pos.set(x, y, z)).isSolidRender(level, pos)) break;
                if (deep > 0 && y <= floor && d > 4 && level.getBlockState(pos.set(x, y, z)).isSolidRender(level, pos)) continue;
                Block block = !rock && d < 4 ? Blocks.DIRT : s.rock(x, y, z);
                level.setBlock(pos.set(x, y, z), block.defaultBlockState(), 2);
            }
            if (top.is(Blocks.GRASS_BLOCK)) {
                int r = Math.floorMod((x * 73428767 ^ z * 912931) >> 4, 100);
                Block plant = r < 12 ? Blocks.SHORT_GRASS : r < 14 ? FLOWERS[Math.floorMod(x / 7 + z / 9, FLOWERS.length)] : null;
                if (plant != null) level.setBlock(pos.set(x, goal + 1, z), plant.defaultBlockState(), 2);
            }
        }
    }

    /** One square of buildings. */
    public static class Tile extends SitePiece {
        private final int index;

        Tile(String site, int index, BlockPos centre, Rotation rotation, BoundingBox box) {
            super(EndlessHeavens.SITE_TILE.get(), site, centre, rotation, box);
            this.index = index;
        }

        public Tile(StructurePieceSerializationContext context, CompoundTag tag) {
            super(EndlessHeavens.SITE_TILE.get(), tag);
            index = tag.getInt("Tile");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            super.addAdditionalSaveData(context, tag);
            tag.putInt("Tile", index);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
            Site s = Site.get(site);
            if (index >= s.tiles.length) return;
            Site.TileInfo t = s.tiles[index];
            BoundingBox mine = boundingBox;
            box = new BoundingBox(Math.max(box.minX(), mine.minX()), box.minY(), Math.max(box.minZ(), mine.minZ()), Math.min(box.maxX(), mine.maxX()), box.maxY(), Math.min(box.maxZ(), mine.maxZ()));
            if (box.minX() > box.maxX() || box.minZ() > box.maxZ()) return;
            StructureTemplate template = level.getLevel().getStructureManager().getOrCreate(EndlessHeavens.id("site/" + site + "/" + t.name()));
            BlockPos at = centre.offset(new BlockPos(t.x() - s.width / 2, t.y(), t.z() - s.depth / 2).rotate(rotation));
            StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation).setBoundingBox(box).setRandom(random).setFinalizeEntities(true);
            template.placeInWorld(level, at, at, settings, random, 2);
            // There is no light yet, so crops do not survive the way blocks are normally placed. Sow them again.
            for (Block crop : CROPS) for (var b : template.filterBlocks(at, settings, crop)) level.setBlock(b.pos(), b.state(), 2 | 16);
        }
    }
}
