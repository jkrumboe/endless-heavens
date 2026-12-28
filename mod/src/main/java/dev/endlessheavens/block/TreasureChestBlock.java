package dev.endlessheavens.block;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The chests of this world. They hold as much as any other, but always stand alone. */
public class TreasureChestBlock extends ChestBlock {
    public enum Kind {
        LACQUER, IRON, BRONZE, JADE;
        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    public final Kind kind;

    public TreasureChestBlock(Properties properties, Kind kind) {
        super(properties, () -> FurnitureBlocks.CHEST_ENTITY.get());
        this.kind = kind;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).isSource()); }
    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState next, LevelAccessor level, BlockPos pos, BlockPos at) { return state; }
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }

    public static class Entity extends ChestBlockEntity {
        public Entity(BlockPos pos, BlockState state) { super(FurnitureBlocks.CHEST_ENTITY.get(), pos, state); }

        @Override
        protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
        public Kind kind() { return getBlockState().getBlock() instanceof TreasureChestBlock b ? b.kind : Kind.LACQUER; }
    }
}
