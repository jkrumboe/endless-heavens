package dev.endlessheavens.array;

import com.mojang.serialization.MapCodec;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The plate of an array. What it is and how well it was made is kept in {@link ArrayEntity}. */
public class ArrayBlock extends BaseEntityBlock {
    public static final EnumProperty<ArrayKind> KIND = EnumProperty.create("kind", ArrayKind.class);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 2, 15);

    public ArrayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(KIND, ArrayKind.GATHERING).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(ArrayBlock::new); }
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(KIND, LIT); }
    @Override
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ArrayEntity(pos, state); }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlocks.ARRAY_ENTITY.get(), level.isClientSide ? ArrayEntity::shine : ArrayEntity::tick);
    }

    /** What a city has built belongs to everybody. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ArrayEntity e && e.isPublicProperty() ? 0 : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!state.getValue(KIND).burnsStones() || !(level.getBlockEntity(pos) instanceof ArrayEntity e)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        for (int g = 0; g <= Purse.LAST; g++) if (stack.is(Purse.stone(g))) {
            if (player instanceof ServerPlayer p) e.feed(p, stack, g);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p && level.getBlockEntity(pos) instanceof ArrayEntity e) e.use(p);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static ItemStack plate(BlockState state, @Nullable BlockEntity at) {
        ItemStack stack = state.getValue(KIND).stack();
        if (!(at instanceof ArrayEntity e)) return stack;
        if (e.quality() != Quality.COMMON || !e.maker.isEmpty()) e.quality().on(stack);
        if (!e.maker.isEmpty()) stack.set(ModItems.MAKER.get(), e.maker);
        if (e.ownName != null) stack.set(DataComponents.CUSTOM_NAME, e.ownName);
        return stack;
    }

    /** The plate itself, and the Qi that has not been used yet. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> all = new ArrayList<>();
        BlockEntity at = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        all.add(plate(state, at));
        if (at instanceof ArrayEntity e) for (int n = e.stonesLeft(); n > 0; n -= 64) all.add(new ItemStack(Purse.stone(0), Math.min(64, n)));
        return all;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) { return plate(state, level.getBlockEntity(pos)); }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this) && level instanceof net.minecraft.server.level.ServerLevel s && state.getValue(KIND) == ArrayKind.TELEPORT) Portals.forget(s, pos);
        super.onRemove(state, level, pos, next, moved);
    }
}
