package dev.endlessheavens.mixin;

import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Leaving while a lot of land was being made froze the game at "Saving worlds" forever. The last steps of a chunk wait in a queue for
 * the server's thread. When closing, the game only looks into that queue if a tick took less than a millisecond, and in the same tick
 * it keeps asking whether those chunks are ready, without an end. So here the queue is worked off first, and every tick has an end.
 */
@Mixin(ChunkMap.class)
abstract class ChunkMapMixin {
    private static final long LIMIT = 50_000_000L;
    @Shadow @Final ServerLevel level;

    @ModifyVariable(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At("HEAD"), argsOnly = true)
    private BooleanSupplier endlessheavens$finishWhenClosing(BooleanSupplier hasMoreTime) {
        if (level.getServer().isRunning()) return hasMoreTime;
        long start = System.nanoTime();
        while (System.nanoTime() - start < LIMIT && level.getChunkSource().pollTask()) { }
        long unload = System.nanoTime();
        return () -> hasMoreTime.getAsBoolean() && System.nanoTime() - unload < LIMIT;
    }
}
