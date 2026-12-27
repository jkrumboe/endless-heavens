package dev.endlessheavens.block;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.sect.Sect;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.sect.Trading;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PedestalEntity extends BlockEntity {
    private static final long NEW_AFTER = 5 * 24000;
    private ItemStack item = ItemStack.EMPTY;
    /** -1: belongs to nobody and holds whatever is put on it. */
    private int tier = -1, price;
    /** The sect that wants contribution for it. Null: spirit stones. */
    @Nullable private Sect sect;
    private long soldAt = Long.MIN_VALUE / 2;

    public PedestalEntity(BlockPos pos, BlockState state) { super(FurnitureBlocks.PEDESTAL_ENTITY.get(), pos, state); }

    public ItemStack item() { return item; }
    public int price() { return price; }
    @Nullable public Sect sect() { return sect; }
    public boolean isForSale() { return tier >= 0; }

    public void setItem(ItemStack stack) {
        item = stack;
        changed();
    }

    /** Makes this a place where treasures of that worth are sold. */
    public void sell(int tier, @Nullable Sect sect) {
        this.tier = tier;
        this.sect = sect;
        item = ItemStack.EMPTY;
        soldAt = Long.MIN_VALUE / 2;
        changed();
    }

    public void sold() {
        soldAt = level.getGameTime();
        Qi.burst((ServerLevel) level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.8, worldPosition.getZ() + 0.5, Qi.GOLD, 24, 0.08);
        setItem(ItemStack.EMPTY);
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    static void tick(Level l, BlockPos pos, BlockState state, PedestalEntity e) {
        if (l.getGameTime() % 40 != Math.floorMod(pos.asLong(), 40) || e.tier < 0 || !e.item.isEmpty() || l.getGameTime() - e.soldAt < NEW_AFTER) return;
        Trading.Offer offer = Trading.treasure(l.random, e.tier, e.sect);
        e.price = offer.price();
        e.setItem(offer.item());
    }

    void use(ServerPlayer p) {
        if (isForSale()) {
            if (!item.isEmpty()) Trading.openTreasure(p, this);
            else p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endlessheavens.pedestal_empty"), true);
        } else if (!item.isEmpty()) {
            SectLogic.give(p, item);
            setItem(ItemStack.EMPTY);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!item.isEmpty()) tag.put("item", item.save(registries));
        tag.putInt("tier", tier);
        tag.putInt("price", price);
        tag.putLong("soldAt", soldAt);
        if (sect != null) tag.putString("sect", sect.getSerializedName());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        item = ItemStack.parseOptional(registries, tag.getCompound("item"));
        tier = tag.contains("tier") ? tag.getInt("tier") : -1;
        price = tag.getInt("price");
        soldAt = tag.contains("soldAt") ? tag.getLong("soldAt") : Long.MIN_VALUE / 2;
        sect = Sect.byName(tag.getString("sect"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
