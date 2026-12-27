package dev.endlessheavens.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** A stone that is two blocks tall. */
public abstract class TallStoneBlock extends Block {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    protected TallStoneBlock(Properties properties) { super(properties); }

    /** The lower half draws the whole stone. */
    @Override
    protected RenderShape getRenderShape(BlockState state) { return isLower(state) ? RenderShape.MODEL : RenderShape.INVISIBLE; }

    protected static boolean isLower(BlockState state) { return state.getValue(HALF) == DoubleBlockHalf.LOWER; }

    // --- Two halves ---

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        return above.getY() < context.getLevel().getMaxBuildHeight() && context.getLevel().getBlockState(above).canBeReplaced(context) ? defaultBlockState() : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos other) {
        boolean lower = isLower(state);
        if (direction != (lower ? Direction.UP : Direction.DOWN)) return state;
        return neighbour.is(this) && isLower(neighbour) != lower ? state : Blocks.AIR.defaultBlockState();
    }

    /** Only the lower half has a drop, so breaking the upper one must break the lower one properly. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && !isLower(state) && level.getBlockState(pos.below()).is(this)) level.destroyBlock(pos.below(), !player.isCreative() && player.hasCorrectToolForDrops(state), player);
        return super.playerWillDestroy(level, pos, state, player);
    }
}
