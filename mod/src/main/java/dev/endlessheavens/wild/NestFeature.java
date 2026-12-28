package dev.endlessheavens.wild;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A nest in new land, with bones around it. The beast comes by itself. */
public class NestFeature extends Feature<NoneFeatureConfiguration> {
    public NestFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos pos = context.origin();
        var ground = level.getBlockState(pos.below());
        if (!level.getFluidState(pos.below()).isEmpty() || !level.getFluidState(pos).isEmpty() || !(ground.is(BlockTags.DIRT) || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(BlockTags.SAND) || ground.is(Blocks.GRAVEL) || ground.is(BlockTags.SNOW))) return false;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (Math.abs(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX() + x, pos.getZ() + z) - pos.getY()) > 1) return false;
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 2, 1))) if (!level.getBlockState(q).isAir() && !level.getBlockState(q).canBeReplaced()) return false;
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1))) if (!level.getBlockState(q).isAir()) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(pos, ModBlocks.BEAST_NEST.get().defaultBlockState(), 2);
        for (int i = 0; i < 5; i++) {
            int x = pos.getX() + context.random().nextInt(9) - 4, z = pos.getZ() + context.random().nextInt(9) - 4;
            BlockPos q = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(x - pos.getX()) + Math.abs(z - pos.getZ()) < 3 || Math.abs(q.getY() - pos.getY()) > 2 || !level.getFluidState(q.below()).isEmpty()) continue;
            if (i < 2) level.setBlock(q, Blocks.BONE_BLOCK.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, i == 0 ? net.minecraft.core.Direction.Axis.X : net.minecraft.core.Direction.Axis.Z), 2);
            else level.setBlock(q.below(), Blocks.COARSE_DIRT.defaultBlockState(), 2);
        }
        return true;
    }
}
