package dev.endlessheavens.open;

import dev.endlessheavens.EndlessHeavens;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/** Where the lands of Open Heaven lie. One in every square of a grid, each under a law of its own, with a shining sea between them. Every fourth square in both directions holds the great city. */
public record HeavenMap(long seed) {
    /** Four squares are exactly the 160 chunks between two cities, see tools/sites.py. */
    public static final int CELL = 640, GROUND = 78, SEA = 63;
    public static final ResourceKey<NormalNoise.NoiseParameters> NOISE = ResourceKey.create(Registries.NOISE, EndlessHeavens.id("heaven"));

    /** Added at the end only: tools/openheaven.py counts on the order. */
    public enum Kind {
        CITY(0xFFE2A0, 78), LIFE(0x7CE08A, 86), CALM(0xBFE6F0, 66), FORCE(0xC79BFF, 128), END(0xB8AFA6, 76);

        public final int color;
        /** How high the middle lies. */
        public final int middle;

        Kind(int color, int middle) {
            this.color = color;
            this.middle = middle;
        }

        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
        public Component displayName() { return Component.translatable("heaven.endlessheavens." + id()).withColor(color); }
    }

    public record Land(int cx, int cz, int x, int z, int radius, Kind kind, long dice) {
        public double distance(double px, double pz) { return Math.sqrt((px - x) * (px - x) + (pz - z) * (pz - z)); }
        /** The block in the middle of the dock, only at a city. */
        public BlockPos dock() { return new BlockPos(x, GROUND, z + (int) (radius * 0.95F) + 12); }
        /** Where worlds are made: next to the road from the dock to the gate. */
        public BlockPos cradle() { return new BlockPos(x + 46, GROUND, z + 222); }
        /** The first block of air above the middle. */
        public BlockPos centre() { return new BlockPos(x, kind.middle, z); }
    }

    public static HeavenMap of(NormalNoise noise) { return new HeavenMap(Double.doubleToLongBits(noise.getValue(4321.5, 87.6, 119.1)) >>> 8); }

    private long dice(int cx, int cz) { return RandomSupport.mixStafford13(RandomSupport.mixStafford13(seed + cx * 341873128712L) + cz * 132897987541L); }

    public Land land(int cx, int cz) {
        long d = dice(cx, cz);
        Kind kind;
        if ((cx & 3) == 0 && (cz & 3) == 0) kind = Kind.CITY;
        else if (Math.abs(cx) + Math.abs(cz) == 1) kind = Kind.values()[1 + (int) ((cx == 1 ? 0 : cx == -1 ? 1 : cz == 1 ? 2 : 3) + (seed & 3)) % 4]; // one of each around the first city
        else kind = Kind.values()[1 + (int) Math.floorMod(d, 4L)];
        boolean city = kind == Kind.CITY;
        int x = cx * CELL + 8 + (city ? 0 : (int) Math.floorMod(d >> 8, 81L) - 40), z = cz * CELL + 8 + (city ? 0 : (int) Math.floorMod(d >> 20, 81L) - 40);
        return new Land(cx, cz, x, z, city ? 300 : 250 + (int) Math.floorMod(d >> 40, 41L), kind, d);
    }

    public Land nearest(double x, double z) { return land(Mth.floor((x + CELL / 2.0) / CELL), Mth.floor((z + CELL / 2.0) / CELL)); }

    public List<Land> around(double x, double z, int squares) {
        Land here = nearest(x, z);
        List<Land> all = new ArrayList<>();
        for (int i = -squares; i <= squares; i++) for (int k = -squares; k <= squares; k++) all.add(land(here.cx + i, here.cz + k));
        all.sort(Comparator.comparingDouble(l -> l.distance(x, z)));
        return all;
    }

    public Land city(double x, double z) { return land(4 * Mth.floor((x + 2 * CELL) / (4 * CELL)), 4 * Mth.floor((z + 2 * CELL) / (4 * CELL))); }

    static double smooth(double from, double to, double v) {
        double t = Mth.clamp((v - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** The height of the ground, below or above the sea. */
    static double height(Land l, NormalNoise noise, int x, int z) {
        double low = noise.getValue(x * 0.5, 0, z * 0.5), fine = noise.getValue(x * 1.7, 40, z * 1.7), bed = 52 + 4 * fine;
        double dx = x - l.x, dz = z - l.z, d = Math.sqrt(dx * dx + dz * dz) / l.radius;
        if (l.kind == Kind.CITY && Math.abs(dx) < 11 && dz > 0 && dz < l.radius * 0.97) return GROUND - 1;
        double edge = d + low * (l.kind == Kind.CITY ? 0.05 : 0.2) + fine * 0.04;
        if (edge >= 1) return bed;
        double rise = switch (l.kind) {
            case CITY -> GROUND - 1;
            case LIFE -> 80 + 16 * low + 4 * fine;
            case CALM -> 61.6 + 3 * fine + 1.5 * low;
            case FORCE -> 74 + 15 * Math.floor(4.6 * Mth.clamp(0.5 + 0.8 * low + 0.55 * noise.getValue(x * 1.3, 90, z * 1.3), 0, 1.15) + 0.2 * fine);
            case END -> 68 + 13 * Math.pow(1 - Math.min(1, Math.abs(low) * 2.2), 2) + 2 * fine;
        };
        if (l.kind != Kind.CITY) rise = Mth.lerp(1 - smooth(20.0 / l.radius, 44.0 / l.radius, d), rise, l.kind.middle - 1);
        double shore = smooth(l.kind == Kind.FORCE ? 0.95 : 0.8, 1, edge);
        return Mth.lerp(shore, rise, bed);
    }

    /** Whether this place belongs to a land and not to the sea. */
    public static boolean inside(Land l, double x, double z) { return l.distance(x, z) < l.radius + 26; }
}
