package dev.endlessheavens.clan;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A long cloth in the colours of a family. Two blocks high, on a wall. */
public class ClanBanner extends HorizontalDirectionalBlock {
    public static final IntegerProperty CLAN = IntegerProperty.create("clan", 0, 5);
    public static final BooleanProperty TOP = BooleanProperty.create("top");

    public ClanBanner(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(CLAN, 0).setValue(TOP, true));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(ClanBanner::new); }
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, CLAN, TOP); }

    /** Below another one it is the lower half. Placed again, it takes the next family. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState above = context.getLevel().getBlockState(context.getClickedPos().above());
        BlockState s = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        return above.is(this) && above.getValue(TOP) ? above.setValue(TOP, false) : s.setValue(CLAN, context.getPlayer() == null ? 0 : Math.floorMod(context.getPlayer().getInventory().selected, 6));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> box(1, 0, 0, 15, 16, 2);
            case NORTH -> box(1, 0, 14, 15, 16, 16);
            case EAST -> box(0, 0, 1, 2, 16, 15);
            default -> box(14, 0, 1, 16, 16, 15);
        };
    }
}
