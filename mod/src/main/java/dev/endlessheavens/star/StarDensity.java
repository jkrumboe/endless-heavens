package dev.endlessheavens.star;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/** Tells the game's land generator where the stars are. "kind" chooses the biome, everything else is about stone. */
public final class StarDensity implements DensityFunction.SimpleFunction {
    public static final MapCodec<StarDensity> DATA = RecordCodecBuilder.mapCodec(i -> i.group(DensityFunction.NoiseHolder.CODEC.fieldOf("noise").forGetter(d -> d.noise),
            Codec.BOOL.optionalFieldOf("kind", false).forGetter(d -> d.kind)).apply(i, StarDensity::new));
    private static final KeyDispatchDataCodec<StarDensity> CODEC = KeyDispatchDataCodec.of(DATA);

    private static final class Column {
        int x = Integer.MIN_VALUE, z;
        final double[] heights = new double[4];
    }

    private final DensityFunction.NoiseHolder noise;
    private final boolean kind;
    private final StarMap map;
    private final ThreadLocal<Column> last = ThreadLocal.withInitial(Column::new);

    private StarDensity(DensityFunction.NoiseHolder noise, boolean kind) {
        this.noise = noise;
        this.kind = kind;
        NormalNoise n = noise.noise();
        map = n == null ? null : StarMap.of(n);
    }

    @Override
    public double compute(FunctionContext at) {
        if (map == null) return -1;
        int x = at.blockX(), z = at.blockZ();
        if (kind) {
            StarMap.Star s = map.nearest(x, z);
            return StarMap.inside(s, x, z) ? value(s.kind()) : -1;
        }
        Column c = last.get();
        if (c.x != x || c.z != z) {
            c.x = x;
            c.z = z;
            map.column(map.nearest(x, z), noise.noise(), x, z, c.heights);
        }
        double y = at.blockY(), star = Math.min(c.heights[0] - y, y - c.heights[1]), islet = Math.min(c.heights[2] - y, y - c.heights[3]);
        return Mth.clamp(Math.max(star, islet) / 10, -1, 1);
    }

    /** Also in tools/starsea.py. */
    static double value(StarMap.Kind kind) { return -0.6 + 0.3 * kind.ordinal(); }

    @Override
    public DensityFunction mapAll(Visitor visitor) { return visitor.apply(new StarDensity(visitor.visitNoise(noise), kind)); }
    @Override
    public double minValue() { return -1; }
    @Override
    public double maxValue() { return 1; }
    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
