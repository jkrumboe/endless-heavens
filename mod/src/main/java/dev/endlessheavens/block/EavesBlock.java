package dev.endlessheavens.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The flat outer rows of a curved roof. The lower half comes first, then the upper one, then the steep roof stairs. */
public class EavesBlock extends StairBlock {
    private static final VoxelShape LOW = Block.box(0, 0, 0, 16, 6, 16), HIGH = Block.box(0, 0, 0, 16, 13, 16);

    public EavesBlock(BlockState base, Properties properties) { super(base, properties); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return state.getValue(HALF) == Half.BOTTOM ? LOW : HIGH; }
}
