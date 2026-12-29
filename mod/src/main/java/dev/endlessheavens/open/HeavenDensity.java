package dev.endlessheavens.open;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/** Turns the map into land. With "kind" it tells the regions apart instead. */
public final class HeavenDensity implements DensityFunction.SimpleFunction {
    public static final MapCodec<HeavenDensity> DATA = RecordCodecBuilder.mapCodec(i -> i.group(DensityFunction.NoiseHolder.CODEC.fieldOf("noise").forGetter(d -> d.noise),
            Codec.BOOL.fieldOf("kind").forGetter(d -> d.kind)).apply(i, HeavenDensity::new));
    private static final KeyDispatchDataCodec<HeavenDensity> CODEC = KeyDispatchDataCodec.of(DATA);

    private static final class Column {
        int x = Integer.MIN_VALUE, z;
        double height;
    }

    private final DensityFunction.NoiseHolder noise;
    private final boolean kind;
    private final HeavenMap map;
    private final ThreadLocal<Column> last = ThreadLocal.withInitial(Column::new);

    private HeavenDensity(DensityFunction.NoiseHolder noise, boolean kind) {
        this.noise = noise;
        this.kind = kind;
        NormalNoise n = noise.noise();
        map = n == null ? null : HeavenMap.of(n);
    }

    @Override
    public double compute(FunctionContext at) {
        if (map == null) return -1;
        int x = at.blockX(), z = at.blockZ();
        if (kind) {
            HeavenMap.Land l = map.nearest(x, z);
            return HeavenMap.inside(l, x, z) ? value(l.kind()) : -1;
        }
        Column c = last.get();
        if (c.x != x || c.z != z) {
            c.x = x;
            c.z = z;
            c.height = HeavenMap.height(map.nearest(x, z), noise.noise(), x, z);
        }
        return Mth.clamp((c.height + 0.5 - at.blockY()) / 10, -1, 1);
    }

    /** Also in tools/openheaven.py. */
    static double value(HeavenMap.Kind kind) { return -0.6 + 0.3 * kind.ordinal(); }

    @Override
    public DensityFunction mapAll(Visitor visitor) { return visitor.apply(new HeavenDensity(visitor.visitNoise(noise), kind)); }
    @Override
    public double minValue() { return -1; }
    @Override
    public double maxValue() { return 1; }
    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
