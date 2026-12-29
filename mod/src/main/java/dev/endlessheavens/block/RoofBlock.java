package dev.endlessheavens.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StairsShape;

/** A sloped piece of roof. Its triangular ends only show where the roof ends, not between all of its blocks. */
public class RoofBlock extends StairBlock {
    public RoofBlock(BlockState base, Properties properties) { super(base, properties); }

    @Override
    protected boolean skipRendering(BlockState state, BlockState next, Direction side) {
        return next.is(this) && side.getAxis().isHorizontal() && side.getAxis() != state.getValue(FACING).getAxis() && next.getValue(HALF) == state.getValue(HALF)
                && (next.getValue(SHAPE) != StairsShape.STRAIGHT || next.getValue(FACING) == state.getValue(FACING)) || super.skipRendering(state, next, side);
    }
}
