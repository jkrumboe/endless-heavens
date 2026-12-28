package dev.endlessheavens.block;

import dev.endlessheavens.seal.Unsealing;
import java.util.Locale;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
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

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof Entity e) || e.seal == 0 || e.isSealedBy(player)) return super.useWithoutItem(state, level, pos, player, hit);
        if (player instanceof ServerPlayer p) Unsealing.start(p, pos, e.seal, Component.translatable("screen.endlessheavens.unseal.chest"), q -> e.setSeal(0));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** What is sealed cannot simply be smashed. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Entity e && e.seal > 0 && !e.isSealedBy(player) ? 0 : super.getDestroyProgress(state, player, level, pos);
    }

    public static class Entity extends ChestBlockEntity {
        /** 0 for none, or how strong it is. */
        private int seal;

        /** Whoever has laid it opens it whenever they like. */
        @Nullable private UUID sealer;

        public int seal() { return seal; }
        public boolean isSealedBy(Player p) { return p.getUUID().equals(sealer); }
        public void seal(int tier, UUID by) {
            sealer = by;
            setSeal(tier);
        }
        public void setSeal(int tier) {
            seal = tier;
            if (tier == 0) sealer = null;
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        @Override
        public boolean canTakeItem(Container to, int slot, ItemStack stack) { return seal == 0 && super.canTakeItem(to, slot, stack); }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            if (seal > 0) tag.putInt("Seal", seal);
            if (sealer != null) tag.putUUID("Sealer", sealer);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            seal = tag.getInt("Seal");
            sealer = tag.hasUUID("Sealer") ? tag.getUUID("Sealer") : null;
        }

        /** Only the seal: what lies inside is nobody's business yet. */
        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            CompoundTag tag = super.getUpdateTag(registries);
            tag.putInt("Seal", seal);
            if (sealer != null) tag.putUUID("Sealer", sealer);
            return tag;
        }

        @Override
        public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

        public Entity(BlockPos pos, BlockState state) { super(FurnitureBlocks.CHEST_ENTITY.get(), pos, state); }

        @Override
        protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
        public Kind kind() { return getBlockState().getBlock() instanceof TreasureChestBlock b ? b.kind : Kind.LACQUER; }
    }
}
