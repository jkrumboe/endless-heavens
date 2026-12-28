package dev.endlessheavens.star;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import dev.endlessheavens.EndlessHeavens;

/** Where every star of the Star Sea lies and what it is. All of it follows from one number, so nothing has to be saved, and the client can draw the same stars in the sky. */
public record StarMap(long seed) {
    /** One star in every square of this size. */
    public static final int CELL = 1024;
    public static final ResourceKey<NormalNoise.NoiseParameters> NOISE = ResourceKey.create(Registries.NOISE, EndlessHeavens.id("stars"));
    public static final int NAMES = 32;

    /** The number that the biomes of a star are found by is the place in this list. */
    public enum Kind {
        HARBOUR(1, 0x9CC4FF, 200), VERDANT(0.6F, 0x7FE8A8, 180), EMBER(1.25F, 0xFF8A4A, 170), FROST(0.8F, 0xC8F0FF, 165), IRON(1.6F, 0xB8A8D8, 150), BROKEN(0.4F, 0xE0A0FF, 165);

        /** What everything weighs here, compared to home. */
        public final float weight;
        public final int color;
        final int radius;

        Kind(float weight, int color, int radius) {
            this.weight = weight;
            this.color = color;
            this.radius = radius;
        }

        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
        public Component displayName() { return Component.translatable("star.endlessheavens." + id()).withColor(color); }
    }

    public record Star(int cx, int cz, int x, int z, int y, int radius, Kind kind, int name, long dice) {
        public double distance(double px, double pz) { return Math.sqrt((px - x) * (px - x) + (pz - z) * (pz - z)); }
        public MutableComponent title() { return Component.translatable("star.endlessheavens.name." + name).withColor(kind.color); }
        /** Under this key somebody remembers that they were here. */
        public String key() { return "star/" + cx + "/" + cz; }
        /** The block in the middle of the dock, on which people arrive. */
        public BlockPos dock() { return new BlockPos(x, y, z + (int) (radius * 0.95F) + 12); }
    }

    /** The noise of a world knows its seed; the seed itself is not told to anybody who makes land. */
    public static StarMap of(NormalNoise noise) { return new StarMap(Double.doubleToLongBits(noise.getValue(1234.5, 67.8, 910.11)) >>> 8); }

    private long dice(int cx, int cz) { return RandomSupport.mixStafford13(RandomSupport.mixStafford13(seed + cx * 341873128712L) + cz * 132897987541L); }

    public Star star(int cx, int cz) {
        long d = dice(cx, cz);
        Kind kind;
        if ((cx & 1) == 0 && (cz & 1) == 0) kind = Kind.HARBOUR;
        else if (Math.abs(cx) + Math.abs(cz) == 1) kind = Kind.values()[1 + (int) ((cx == 1 ? 0 : cx == -1 ? 1 : cz == 1 ? 2 : 3) + (seed & 3)) % 4]; // around the first harbour lies one of each
        else kind = Kind.values()[1 + (int) Math.floorMod(d, 5L)];
        // Cities and ruins need to know exactly where the middle is
        boolean fixed = kind == Kind.HARBOUR || kind == Kind.BROKEN;
        int x = cx * CELL + 8 + (fixed ? 0 : (int) Math.floorMod(d >> 8, 361L) - 180), z = cz * CELL + 8 + (fixed ? 0 : (int) Math.floorMod(d >> 20, 361L) - 180);
        int y = kind == Kind.HARBOUR ? 112 : 96 + 4 * (int) Math.floorMod(d >> 32, 9L);
        int r = kind.radius + (kind == Kind.HARBOUR ? 0 : (int) Math.floorMod(d >> 40, 31L) - 15);
        return new Star(cx, cz, x, z, y, r, kind, (int) Math.floorMod(cx * 7L + cz * 13L + (seed & 1023), (long) NAMES), d);
    }

    public Star nearest(double x, double z) { return star(Mth.floor((x + CELL / 2.0) / CELL), Mth.floor((z + CELL / 2.0) / CELL)); }

    /** All stars whose square is at most this many squares away, the nearest first. */
    public List<Star> around(double x, double z, int squares) {
        Star here = nearest(x, z);
        List<Star> all = new ArrayList<>();
        for (int i = -squares; i <= squares; i++) for (int k = -squares; k <= squares; k++) all.add(star(here.cx + i, here.cz + k));
        all.sort(java.util.Comparator.comparingDouble(s -> s.distance(x, z)));
        return all;
    }

    // --- Land ---

    private static double smooth(double from, double to, double v) {
        double t = Mth.clamp((v - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Fills in the highest and lowest solid height of the star itself, then of the small islands around it. Without land here the first of a pair is below the second. */
    void column(Star s, NormalNoise noise, int x, int z, double[] out) {
        out[0] = out[2] = -100;
        out[1] = out[3] = 1000;
        double dx = x - s.x, dz = z - s.z, d = Math.sqrt(dx * dx + dz * dz) / s.radius;
        if (d < 1.2) {
            double low = noise.getValue(x * 0.5, 0, z * 0.5), fine = noise.getValue(x * 1.6, 40, z * 1.6);
            double edge = d + low * (s.kind == Kind.HARBOUR ? 0.05 : 0.14) + fine * 0.03;
            double rise = switch (s.kind) {
                case HARBOUR -> 0;
                case VERDANT -> 9 * (low + 0.4) + 3 * fine;
                case EMBER -> {
                    double c = d / 0.62, hill = c > 1 ? 0 : 62 * Math.pow(1 - c, 1.15);
                    yield (d < 0.17 ? 34 - 60 * (0.17 - d) : Math.min(hill, 44)) + 4 * fine;
                }
                case FROST -> 44 * Math.pow(1 - Math.min(1, Math.abs(low) * 2.4), 3) + 3 * fine;
                case IRON -> 7 * Math.floor(3 * Mth.clamp(low + 0.5, 0, 1.4) + 0.25 * fine) + fine;
                case BROKEN -> 9 * low + 5 * Math.floor(4 * noise.getValue(x * 0.9, 90, z * 0.9));
            };
            // Whoever arrives by ship finds even ground between the dock and the inside of the star
            double way = (1 - smooth(9, 34, Math.abs(dx))) * smooth(0.5, 0.66, dz / s.radius), shore = smooth(0.8, 1, edge);
            double middle = s.kind == Kind.BROKEN ? 1 - smooth(0.34, 0.5, d) : 0;
            rise *= (1 - way) * (1 - 0.8 * shore) * (1 - middle);
            boolean pier = Math.abs(dx) < 11 && dz > 0 && dz < s.radius * 0.97;
            boolean crack = s.kind == Kind.BROKEN && middle < 0.5 && way < 0.5 && Math.abs(noise.getValue(x * 0.75, 170, z * 0.75)) < 0.05 + 0.05 * d;
            if (!crack && (edge < 1 || pier)) {
                double deep = Math.sqrt(Math.max(0, 1 - Math.min(1, edge) * Math.min(1, edge)));
                out[0] = s.y + rise;
                out[1] = s.y - (pier ? 9 : 3) - s.radius * (s.kind == Kind.BROKEN ? 0.2 : 0.4) * deep - 14 * Math.abs(fine) * deep;
            }
        }
        for (int i = 0; i < 5; i++) { // never where ships come in
            long r = RandomSupport.mixStafford13(s.dice + i * 7919L);
            double a = Math.toRadians(130 + Math.floorMod(r, 280L)), far = s.radius + 34 + Math.floorMod(r >> 10, 50L), size = 9 + Math.floorMod(r >> 20, 14L);
            double ix = dx - Math.sin(a) * far, iz = dz - Math.cos(a) * far, id = Math.sqrt(ix * ix + iz * iz) / size + 0.2 * noise.getValue(x * 2, 60, z * 2);
            if (id >= 1) continue;
            double top = s.y - 24 + Math.floorMod(r >> 30, 56L);
            out[2] = top + 2 * (1 - id);
            out[3] = top - 2 - size * 1.1 * (1 - id * id);
        }
    }

    /** Whether the star's own air reaches this far. */
    public static boolean inside(Star s, double x, double z) { return s.distance(x, z) < s.radius + 112; }
}
