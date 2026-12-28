package dev.endlessheavens.array;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.effect.Qi;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** What a barrier array keeps out besides living things. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
final class ArrayEvents {
    private ArrayEvents() {}

    private static boolean forbids(ServerPlayer p, Vec3 at) {
        ArrayEntity barrier = ArrayEntity.barrier(p.serverLevel(), at, p);
        if (barrier == null) return false;
        CultivationLogic.hint(p, "barrier_holds");
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.FLARE, barrier.kind().color, 1.2F), at.x, at.y, at.z, 1, 0, 0, 0, 0);
        return true;
    }

    @SubscribeEvent
    static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer p && forbids(p, Vec3.atCenterOf(event.getPos()))) event.setCanceled(true);
    }

    @SubscribeEvent
    static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && forbids(p, Vec3.atCenterOf(event.getPos()))) event.setCanceled(true);
    }

    @SubscribeEvent
    static void onExplosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        for (ArrayEntity e : ArrayEntity.running(level)) {
            if (e.kind() != ArrayKind.BARRIER) continue;
            Vec3 middle = e.middle();
            double r = e.radius();
            if (event.getExplosion().center().distanceTo(middle) < r) continue; // it came from inside
            boolean held = event.getAffectedBlocks().removeIf(b -> Vec3.atCenterOf(b).distanceTo(middle) < r) | event.getAffectedEntities().removeIf(x -> x.position().distanceTo(middle) < r);
            if (held) e.strain(60);
        }
    }
}
