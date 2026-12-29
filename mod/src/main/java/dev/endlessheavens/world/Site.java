package dev.endlessheavens.world;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import java.util.zip.GZIPInputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The plan of a settlement as drawn by tools/sites.py: the shape of its land and where its tiles go. */
public final class Site {
    private static final Map<String, Site> LOADED = new ConcurrentHashMap<>();
    private static final Block[] ROCK = {Blocks.STONE, Blocks.STONE, Blocks.STONE, Blocks.ANDESITE, Blocks.STONE, Blocks.TUFF};

    record TileInfo(String name, int x, int y, int z, int w, int h, int d) {}

    final int width, depth, top;
    /** Water that is in the way at the edge is taken out as well. */
    final boolean floods;
    final BlockState[] palette;
    final TileInfo[] tiles;
    final short[] height;
    /** Index into the palette, or -1 where nothing is changed. */
    final byte[] material;
    /** 0 inside, up to 15 where the natural land begins. */
    final byte[] blend;
    /** How many blocks of rock are below, for floating islands. */
    final byte[] thickness;
    /** Where the teleportation array stands, counted from the middle of the plan. Null if there is none. */
    @Nullable final BlockPos array;
    /** Brings its own island. */
    final boolean floating;
    /** What people look for here: the market, the smith, the auction house. Counted from the middle of the plan. */
    public record Mark(String kind, int x, int z) {}
    private final Mark[] marks;
    public java.util.List<Mark> marks() { return java.util.List.of(marks); }
    public boolean has(String kind) { for (Mark m : marks) if (m.kind.equals(kind)) return true; return false; }

    /** What the ground is made of, counted from the middle. Null outside of the plan. */
    @Nullable
    public BlockState ground(int x, int z) {
        int i = index(x + width / 2, z + depth / 2);
        return i < 0 || material[i] < 0 ? null : palette[material[i]];
    }

    private Site(DataInputStream in) throws IOException {
        width = in.readInt();
        depth = in.readInt();
        top = in.readInt();
        floods = in.readBoolean();
        palette = new BlockState[in.readInt()];
        for (int i = 0; i < palette.length; i++) palette[i] = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(in.readUTF())).defaultBlockState();
        tiles = new TileInfo[in.readInt()];
        for (int i = 0; i < tiles.length; i++) tiles[i] = new TileInfo(in.readUTF(), in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readInt());
        int n = width * depth;
        height = new short[n];
        for (int i = 0; i < n; i++) height[i] = in.readShort();
        material = in.readNBytes(n);
        blend = in.readNBytes(n);
        thickness = in.readNBytes(n);
        array = in.readBoolean() ? new BlockPos(in.readInt() - width / 2, in.readInt(), in.readInt() - depth / 2) : null;
        marks = new Mark[in.readInt()];
        for (int i = 0; i < marks.length; i++) marks[i] = new Mark(in.readUTF(), in.readInt() - width / 2, in.readInt() - depth / 2);
        boolean island = false;
        for (byte b : thickness) island |= b != 0;
        floating = island;
    }

    public static Site get(String name) {
        return LOADED.computeIfAbsent(name, n -> {
            try (InputStream file = Site.class.getResourceAsStream("/data/endlessheavens/site/" + n + ".bin")) {
                if (file == null) throw new IllegalStateException("No site plan " + n);
                return new Site(new DataInputStream(new BufferedInputStream(new GZIPInputStream(file))));
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read the site plan " + n, e);
            }
        });
    }

    public static boolean exists(String name) { return Site.class.getResource("/data/endlessheavens/site/" + name + ".bin") != null; }
    public int width() { return width; }
    public int depth() { return depth; }
    public int tileCount() { return tiles.length; }
    public String tile(int i) { return tiles[i].name; }

    int index(int x, int z) { return x < 0 || z < 0 || x >= width || z >= depth ? -1 : z * width + x; }

    Block rock(int x, int y, int z) { return ROCK[Math.floorMod((x * 73428767 ^ z * 912931 ^ (y / 2) * 19349663) >> 5, ROCK.length)]; }

    BoundingBox box(BlockPos centre, Rotation r, int x, int y, int z, int w, int h, int d) {
        return BoundingBox.fromCorners(centre.offset(new BlockPos(x - width / 2, y, z - depth / 2).rotate(r)), centre.offset(new BlockPos(x + w - 1 - width / 2, y + h - 1, z + d - 1 - depth / 2).rotate(r)));
    }

    BoundingBox tileBox(int i, BlockPos centre, Rotation r) {
        TileInfo t = tiles[i];
        return box(centre, r, t.x, t.y, t.z, t.w, t.h, t.d);
    }
}
