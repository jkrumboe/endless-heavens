package dev.endlessheavens.block;

import dev.endlessheavens.cultivation.RootTest;
import dev.endlessheavens.cultivation.SpiritRoot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Two blocks tall. Lay a hand on it and its runes light up: as many as the root's grade, in the colour of its element. */
public class TestingStoneBlock extends TallStoneBlock {
    public static final EnumProperty<SpiritRoot> ELEMENT = EnumProperty.create("element", SpiritRoot.class);
    public static final IntegerProperty LIT = IntegerProperty.create("lit", 0, 5);
    private static final VoxelShape LOWER = Shapes.or(Block.box(1, 0, 1, 15, 3, 15), Block.box(3, 3, 3, 13, 16, 13)), UPPER = Block.box(3, 0, 3, 13, 15, 13);

    public TestingStoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HALF, DoubleBlockHalf.LOWER).setValue(ELEMENT, SpiritRoot.NONE).setValue(LIT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(HALF, ELEMENT, LIT); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return isLower(state) ? LOWER : UPPER; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) RootTest.start(p, isLower(state) ? pos : pos.below());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The glow fades. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlockAndUpdate(pos, state.setValue(ELEMENT, SpiritRoot.NONE).setValue(LIT, 0));
    }
}
