package dev.endlessheavens.item;

import dev.endlessheavens.EndlessHeavens;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

/** An open spatial ring. The heaps are not slots: they are part of the ring, which lies in the inventory and is sent to the client with it. */
public class RingMenu extends AbstractContainerMenu {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, EndlessHeavens.MODID);
    public static final Supplier<MenuType<RingMenu>> TYPE = MENUS.register("ring", () -> IMenuTypeExtension.create((id, inventory, buf) -> new RingMenu(id, inventory, buf.readVarInt())));
    /** What a click does. TAKE and HALF put it into the hand, QUICK into the bags. STORE and ONE put in what is in the hand. */
    public enum Act { TAKE, HALF, QUICK, STORE, ONE, ALIKE, ALL, GATHER }
    /** Where the bags are drawn. */
    public static final int BAGS_X = 24, BAGS_Y = 158;

    private final Inventory inventory;
    private final int ring;

    public RingMenu(int id, Inventory inventory, int ring) {
        super(TYPE.get(), id);
        this.inventory = inventory;
        this.ring = ring;
        for (int i = 0; i < 27; i++) addSlot(new Bag(inventory, 9 + i, BAGS_X + i % 9 * 18, BAGS_Y + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Bag(inventory, i, BAGS_X + i * 18, BAGS_Y + 58));
        addSlot(new Bag(inventory, 40, -4000, 0)); // not to be seen, but the client has to know what is in a ring in the other hand
    }

    /** The open ring itself stays where it is. */
    private class Bag extends Slot {
        Bag(Inventory inventory, int index, int x, int y) { super(inventory, index, x, y); }
        @Override
        public boolean mayPickup(Player p) { return getContainerSlot() != ring; }
        @Override
        public boolean mayPlace(ItemStack stack) { return getContainerSlot() != ring; }
    }

    public ItemStack ring() { return inventory.getItem(ring); }

    @Override
    public boolean stillValid(Player p) { return ring().getItem() instanceof RingItem; }

    @Override
    public void clicked(int slot, int button, ClickType type, Player p) {
        if (type == ClickType.SWAP && (button == ring || slot >= 0 && slot < slots.size() && slots.get(slot).getContainerSlot() == ring)) return;
        super.clicked(slot, button, type, p);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot s = slots.get(index);
        if (s.hasItem() && s.mayPickup(p) && !p.level().isClientSide && RingItem.store(ring(), s.getItem(), s.getItem().getCount(), false) > 0) {
            s.setChanged();
            inventory.setChanged();
        }
        return ItemStack.EMPTY;
    }

    public static void act(ServerPlayer p, int act, int index) {
        if (!(p.containerMenu instanceof RingMenu m) || !m.stillValid(p) || act < 0 || act >= Act.values().length) return;
        ItemStack ring = m.ring(), hand = m.getCarried();
        var heaps = RingItem.in(ring).heaps();
        boolean there = index >= 0 && index < heaps.size();
        switch (Act.values()[act]) {
            case TAKE, HALF -> {
                if (!there || !hand.isEmpty()) return;
                int most = Math.min(heaps.get(index).count(), heaps.get(index).item().getMaxStackSize());
                m.setCarried(RingItem.take(ring, index, act == Act.TAKE.ordinal() ? most : (most + 1) / 2));
            }
            case QUICK -> {
                if (!there) return;
                ItemStack out = RingItem.take(ring, index, 64);
                p.getInventory().add(out);
                if (!out.isEmpty()) RingItem.store(ring, out, out.getCount(), false); // no room
            }
            case STORE, ONE -> RingItem.store(ring, hand, act == Act.ONE.ordinal() ? 1 : hand.getCount(), false);
            case ALIKE, ALL -> {
                boolean all = act == Act.ALL.ordinal();
                for (int i = all ? 9 : 0; i < 36; i++) if (i != m.ring) RingItem.store(ring, p.getInventory().getItem(i), 64, !all);
            }
            case GATHER -> ring.set(ModItems.RING.get(), new RingItem.Contents(heaps, !RingItem.in(ring).gathers()));
        }
        p.getInventory().setChanged();
        p.playNotifySound(SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.5F, 1.2F);
        m.broadcastChanges();
    }
}
