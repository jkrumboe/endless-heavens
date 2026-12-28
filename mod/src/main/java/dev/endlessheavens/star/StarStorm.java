package dev.endlessheavens.star;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.SpiritBeast;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The tribulation of a Saint. It does not look for one person, it hits the whole area, but the sky shows where. */
public final class StarStorm {
    /** So long before a wave its circles can be seen. */
    public static final int WARNING = 34;
    public static final double RADIUS = 3.6;
    private static final double REACH = 17;

    private StarStorm() {}

    /** One circle under the player, one where they are running to, and more with every wave. */
    public static void mark(ServerPlayer p, Cultivation c) {
        var r = p.getRandom();
        int count = Math.clamp(16 - CultivationLogic.strikes(c), 7, 14);
        double[][] marks = new double[count][];
        Vec3 run = p.getKnownMovement().multiply(1, 0, 1);
        marks[0] = new double[] {p.getX(), p.getZ()};
        marks[1] = run.lengthSqr() < 0.004 ? around(p, r.nextDouble(), 0.35) : new double[] {p.getX() + run.x * WARNING, p.getZ() + run.z * WARNING};
        for (int i = 2; i < count; i++) marks[i] = around(p, r.nextDouble(), 0.3 + 0.7 * Math.sqrt(r.nextDouble()));
        CultivationLogic.marks(c, marks);
        ServerLevel level = p.serverLevel();
        for (double[] m : marks) {
            double y = ground(level, p, m) + 0.12;
            Qi.far(level, Qi.of(Qi.Look.CIRCLE, 0x8FA8FF, (float) RADIUS, WARNING), m[0], y, m[1], 1, 0, 0, 0, 0);
            for (float ring : new float[] {0.97F, 0.62F}) Qi.far(level, Qi.of(Qi.Look.CIRCLE, 0x4458FF, (float) RADIUS * ring, WARNING), m[0], y + 0.02, m[1], 1, 0, 0, 0, 0);
            Qi.far(level, Qi.of(Qi.Look.GATHER, 0xDCE6FF, 1.2F), m[0], y + 0.4, m[1], 10, RADIUS / 2, 0.2, RADIUS / 2, 0.6);
        }
        level.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.WEATHER, 0.5F, 1.7F);
    }

    private static double[] around(ServerPlayer p, double turn, double far) {
        return new double[] {p.getX() + Math.cos(turn * Math.PI * 2) * far * REACH, p.getZ() + Math.sin(turn * Math.PI * 2) * far * REACH};
    }

    private static double ground(ServerLevel level, ServerPlayer p, double[] m) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(m[0]), (int) Math.floor(m[1]));
        return Math.abs(y - p.getY()) > 24 ? p.getY() : y;
    }

    /** Hits everything that stands in a circle. Returns whether the player did. */
    public static boolean strike(ServerPlayer p, Cultivation c, float force) {
        ServerLevel level = p.serverLevel();
        boolean hit = false;
        for (double[] m : CultivationLogic.marks(c)) {
            double y = ground(level, p, m);
            CultivationLogic.thunder(level, new Vec3(m[0], y, m[1]));
            Qi.burst(level, m[0], y + 0.5, m[1], 0xBFD0FF, 14, 0.25);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(m[0] - RADIUS, y - 12, m[1] - RADIUS, m[0] + RADIUS, y + 40, m[1] + RADIUS))) {
                double dx = e.getX() - m[0], dz = e.getZ() - m[1];
                if (dx * dx + dz * dz > RADIUS * RADIUS || e instanceof SpiritBeast b && b.master() != null) continue;
                if (e == p) hit = true;
                else e.hurt(level.damageSources().lightningBolt(), force);
            }
        }
        CultivationLogic.marks(c, new double[0][]);
        return hit;
    }
}
