package dev.endlessheavens.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A wooden lattice. The axis says along which way the wall runs; upright (y) it is a full block with lattice on every side. */
public class WindowBlock extends RotatedPillarBlock {
    private static final VoxelShape X = Block.box(0, 0, 5.5, 16, 16, 10.5), Z = Block.box(5.5, 0, 0, 10.5, 16, 16);

    /** Somebody is at home. Only windows with silk in them. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty LIT = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

    public WindowBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }
    public boolean glows() { return this == DecoBlocks.ALL.get("lattice_window").get(); }

    @Override
    public MapCodec<? extends RotatedPillarBlock> codec() { return simpleCodec(WindowBlock::new); }

    /** It joins the wall it stands in; alone it faces whoever places it. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelReader level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        int x = 0, z = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState next = level.getBlockState(pos.relative(d));
            boolean joins = next.is(this) ? next.getValue(AXIS) != Direction.Axis.Y && next.getValue(AXIS) == d.getAxis() : next.isFaceSturdy(level, pos.relative(d), d.getOpposite());
            if (joins && d.getAxis() == Direction.Axis.X) x++;
            else if (joins) z++;
        }
        Direction.Axis axis = x != z ? x > z ? Direction.Axis.X : Direction.Axis.Z : context.getHorizontalDirection().getClockWise().getAxis();
        return defaultBlockState().setValue(AXIS, axis);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> X;
            case Z -> Z;
            default -> super.getShape(state, level, pos, context);
        };
    }

    /** Rows of windows do not hide their own silk, but neighbours do not draw what lies between them. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState next, Direction side) {
        return next.getBlock() instanceof WindowBlock && state.getValue(AXIS) == Direction.Axis.Y && next.getValue(AXIS) == Direction.Axis.Y || super.skipRendering(state, next, side);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1; }
    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) { return true; }
}
