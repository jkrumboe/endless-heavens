package dev.endlessheavens.board;

import com.mojang.serialization.MapCodec;
import dev.endlessheavens.block.FurnitureBlocks;
import dev.endlessheavens.block.OrnamentBlock;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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
