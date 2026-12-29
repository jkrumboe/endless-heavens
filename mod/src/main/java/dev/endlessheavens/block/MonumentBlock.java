package dev.endlessheavens.block;

import com.mojang.serialization.MapCodec;
import dev.endlessheavens.effect.Qi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The sign of a sect, or a blade as tall as a house. One block, drawn large. Using it changes the size. */
public class MonumentBlock extends BaseEntityBlock {
    public enum Shape {
        /** Hangs on the wall behind it. */
        SIGN(1, 2, 3, 5, 7, 9),
        /** Hovers and turns. */
        FLOATING(1, 2, 4, 6, 9, 13),
        /** Stuck in the ground, point down. */
        PLANTED(2, 4, 7, 11, 16, 24),
        STANDING(2, 4, 7, 11, 16, 24),
        /** Somebody in stone, on a plinth. */
        STATUE(2, 4, 7, 11, 16, 24);

        private final int[] sizes;
        Shape(int... sizes) { this.sizes = sizes; }
    }

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, 5);
    private static final VoxelShape BASE = Block.box(4, 0, 4, 12, 16, 12);
    public final Shape shape;

    public MonumentBlock(Properties properties, Shape shape) {
        super(properties);
        this.shape = shape;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SIZE, 2));
    }

    /** In blocks. */
    public int size(BlockState state) { return shape.sizes[state.getValue(SIZE)]; }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(p -> new MonumentBlock(p, shape)); }
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, SIZE); }
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
    /** Buildings are turned when the world is made, and their signs with them. */
    @Override
    protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation turn) { return state.setValue(FACING, turn.rotate(state.getValue(FACING))); }
    @Override
    protected BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }

    @Override
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MonumentEntity(pos, state); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (shape != Shape.SIGN) return BASE;
        return switch (state.getValue(FACING)) {
            case SOUTH -> Block.box(0, 0, 0, 16, 16, 3);
            case EAST -> Block.box(0, 0, 0, 3, 16, 16);
            case WEST -> Block.box(13, 0, 0, 16, 16, 16);
            default -> Block.box(0, 0, 13, 16, 16, 16);
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape == Shape.PLANTED || shape == Shape.STANDING || shape == Shape.STATUE ? BASE : Shapes.empty();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (shape == Shape.STATUE && !player.isSecondaryUseActive()) { // whoever stands here is part of the history of the place
            if (player instanceof net.minecraft.server.level.ServerPlayer p) {
                var here = dev.endlessheavens.world.Settlement.at(p.serverLevel(), pos);
                if (here == null) p.displayClientMessage(net.minecraft.network.chat.Component.translatable("city.endlessheavens.blank"), true);
                else dev.endlessheavens.network.Network.send(p, new dev.endlessheavens.network.Network.StoryPayload(here.name(), here.line(), here.history()));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!player.isSecondaryUseActive() || !player.mayBuild()) return InteractionResult.PASS; // nobody should do this by accident
        if (!level.isClientSide) level.setBlockAndUpdate(pos, state.cycle(SIZE));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (shape == Shape.SIGN || shape == Shape.STATUE || random.nextInt(2) == 0) return;
        double r = size(state) * (shape == Shape.FLOATING ? 0.5 : 0.08), a = random.nextDouble() * Math.PI * 2;
        boolean moon = shape == Shape.FLOATING;
        level.addAlwaysVisibleParticle(Qi.of(moon ? Qi.Look.DROP : Qi.Look.WISP, moon ? Qi.BLOOD : Qi.PALE, moon ? 1.6F : 0.9F, 50), pos.getX() + 0.5 + Math.cos(a) * r, pos.getY() + 0.5 + (moon ? -r * 0.6 : random.nextDouble() * size(state)), pos.getZ() + 0.5 + Math.sin(a) * r, 0, moon ? -0.03 : 0.02, 0);
    }
}
