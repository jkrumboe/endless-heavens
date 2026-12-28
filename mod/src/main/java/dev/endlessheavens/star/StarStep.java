package dev.endlessheavens.star;

import dev.endlessheavens.technique.Combat;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.technique.Techniques;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What becomes of the Flash Step when a Saint uses it: no more running, only arriving. Whoever sneaks still makes the old, short step. */
public final class StarStep {
    private static final double REACH = 24;

    private StarStep() {}

    public static boolean take(ServerPlayer p, Techniques.Cast cast) {
        if (!Realm.of(p).atLeast(Realm.SAINT) || p.isShiftKeyDown() || p.isPassenger()) return false;
        Vec3 to = target(p, REACH + 4 * cast.mastery());
        if (to == null) return false;
        ServerLevel level = p.serverLevel();
        Vec3 from = p.position(), way = to.subtract(from);
        Qi.vanish(level, p, 26);
        Qi.send(level, Qi.of(Qi.Look.TRIGRAMS, Realm.SAINT.color, 1.3F, 24), from.x, from.y + 0.08, from.z, 1, 0, 0, 0, 0);
        for (int i = 1; i < 14; i++) Qi.fly(level, Qi.of(Qi.Look.WISP, i % 3 == 0 ? 0xFFFFFF : Realm.SAINT.color, 0.7F, 16), from.x + way.x * i / 14, from.y + 1 + way.y * i / 14, from.z + way.z * i / 14, 0, 0.01, 0);
        p.connection.teleport(to.x, to.y, to.z, p.getYRot(), p.getXRot());
        p.resetFallDistance();
        Qi.burst(level, to.x, to.y + 1, to.z, Realm.SAINT.color, 26, 0.14);
        level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1, 1.6F);
        level.playSound(null, p.blockPosition(), SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.5F, 1.5F);
        Combat.startDodge(p, 6 + 2 * cast.mastery());
        return true;
    }

    /** The farthest free place in the line of sight, or null if there is a wall right in front. */
    private static Vec3 target(ServerPlayer p, double reach) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        var hit = p.level().clip(new ClipContext(eye, eye.add(look.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double far = hit.getType() == HitResult.Type.MISS ? reach : hit.getLocation().distanceTo(eye);
        if (hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == net.minecraft.core.Direction.UP) { // onto the ground that was looked at
            Vec3 on = hit.getLocation().add(0, 0.05, 0);
            if (far > 2.5 && free(p, on)) return on;
        }
        for (double d = far - 0.3; d > 2.5; d -= 0.4) {
            Vec3 feet = eye.add(look.scale(d)).subtract(0, 0.9, 0);
            if (free(p, feet)) return feet;
        }
        return null;
    }

    private static boolean free(ServerPlayer p, Vec3 feet) {
        return p.level().hasChunkAt(net.minecraft.core.BlockPos.containing(feet)) && p.level().getWorldBorder().isWithinBounds(feet.x, feet.z) && p.level().noCollision(p, p.getBoundingBox().move(feet.subtract(p.position())));
    }
}
