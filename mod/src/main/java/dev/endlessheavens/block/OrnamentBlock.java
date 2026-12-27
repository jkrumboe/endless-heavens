package dev.endlessheavens.block;

import dev.endlessheavens.effect.Qi;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A decoration that looks towards one side: brackets, statues, plaques, ridge ends. */
public class OrnamentBlock extends HorizontalDirectionalBlock {
    /** The box is given for facing north. */
    protected final double[] box;
    private final boolean smokes;

    public OrnamentBlock(Properties properties, boolean smokes, double... box) {
        super(properties);
        this.box = box;
        this.smokes = smokes;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(p -> new OrnamentBlock(p, smokes, box)); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        double x1 = box[0], z1 = box[2], x2 = box[3], z2 = box[5];
        return switch (state.getValue(FACING)) {
            case SOUTH -> Block.box(16 - x2, box[1], 16 - z2, 16 - x1, box[4], 16 - z1);
            case EAST -> Block.box(16 - z2, box[1], x1, 16 - z1, box[4], x2);
            case WEST -> Block.box(z1, box[1], 16 - x2, z2, box[4], 16 - x1);
            default -> Block.box(x1, box[1], z1, x2, box[4], z2);
        };
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (smokes) level.addParticle(Qi.of(Qi.Look.MIST, 0xD8D2E4, 0.8F, 70), pos.getX() + 0.4 + random.nextDouble() * 0.2, pos.getY() + 1, pos.getZ() + 0.4 + random.nextDouble() * 0.2, 0, 0.045, 0);
    }
}
