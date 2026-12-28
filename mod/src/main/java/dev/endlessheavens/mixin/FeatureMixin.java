package dev.endlessheavens.mixin;

import dev.endlessheavens.world.SiteStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nothing wild grows inside of a settlement or on a road, or half a tree would hang over it. */
@Mixin(Feature.class)
abstract class FeatureMixin {
    @Inject(method = "place(Lnet/minecraft/world/level/levelgen/feature/configurations/FeatureConfiguration;Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
    private void endlessheavens$keepSettlementsClear(FeatureConfiguration config, WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        if ((Object) this instanceof dev.endlessheavens.road.RoadFeature) return;
        if (SiteStructure.isBuiltUp(level, pos) || dev.endlessheavens.road.Roads.covers(level.getLevel(), pos)) result.setReturnValue(false);
    }
}
