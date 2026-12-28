package dev.endlessheavens.board;

import com.mojang.serialization.MapCodec;
import dev.endlessheavens.block.FurnitureBlocks;
import dev.endlessheavens.block.OrnamentBlock;
import dev.endlessheavens.block.SeatBlock;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A low table on which people play. What stands on it can be seen by everybody who passes. */
public class BoardBlock extends OrnamentBlock implements EntityBlock {
    public enum Game {
        GO, CHESS;
        public String id() { return name().toLowerCase(Locale.ROOT); }
        public Position start() { return this == GO ? new Go() : new Chess(); }
    }

    public final Game game;

    public BoardBlock(Properties properties, Game game) {
        super(properties, false, 0, 0, 0, 16, 9, 16);
        this.game = game;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(p -> new BoardBlock(p, game)); }
    /** The players sit where the cushions are, so the board turns towards them. */
    static BlockState towardsSeats(BlockState state, LevelReader level, BlockPos pos) {
        int[] seats = new int[2];
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState there = level.getBlockState(pos.relative(d));
            if (there.getBlock() instanceof SeatBlock && there.getValue(FACING) == d.getOpposite()) seats[d.getAxis() == Direction.Axis.X ? 0 : 1]++;
        }
        boolean lengthwise = state.getValue(FACING).getAxis() == Direction.Axis.X;
        return seats[lengthwise ? 1 : 0] > seats[lengthwise ? 0 : 1] ? state.setValue(FACING, state.getValue(FACING).getClockWise()) : state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) { return towardsSeats(super.getStateForPlacement(context), context.getLevel(), context.getClickedPos()); }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState beside, LevelAccessor level, BlockPos pos, BlockPos there) {
        return towardsSeats(super.updateShape(state, side, beside, level, pos, there), level, pos);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new BoardEntity(pos, state); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p && level.getBlockEntity(pos) instanceof BoardEntity e) e.use(p);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, pos, s, e) -> { if (e instanceof BoardEntity b) b.tick(); };
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof BoardEntity e) e.breakUp();
        super.onRemove(state, level, pos, next, moved);
    }
}
