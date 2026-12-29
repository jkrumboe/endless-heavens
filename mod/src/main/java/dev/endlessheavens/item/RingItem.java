package dev.endlessheavens.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.endlessheavens.EndlessHeavens;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/** A ring with a small space inside. Everything of one kind lies on one heap there, however much it is. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public class RingItem extends Item {
    /** How many kinds of things fit in, and how much of each. */
    public enum Rank {
        BRONZE(9, 1024), SILVER(18, 4096), JADE(36, 16384), STAR(72, 65536);
        public final int kinds, most;
        Rank(int kinds, int most) {
            this.kinds = kinds;
            this.most = most;
        }
        public String id() { return name().toLowerCase(java.util.Locale.ROOT) + "_ring"; }
    }

    /** One heap. item is always a single one. */
    public record Heap(ItemStack item, int count) {
        static final Codec<Heap> CODEC = RecordCodecBuilder.create(i -> i.group(ItemStack.SINGLE_ITEM_CODEC.fieldOf("item").forGetter(Heap::item), Codec.intRange(1, 1 << 20).fieldOf("count").forGetter(Heap::count)).apply(i, Heap::new));
        @Override
        public boolean equals(Object o) { return o instanceof Heap h && h.count == count && ItemStack.isSameItemSameComponents(item, h.item); }
        @Override
        public int hashCode() { return 31 * ItemStack.hashItemAndComponents(item) + count; }
    }

    /** gathers: picks up whatever it already has a heap of. */
    public record Contents(List<Heap> heaps, boolean gathers) {
        public static final Contents EMPTY = new Contents(List.of(), false);
        public static final Codec<Contents> CODEC = RecordCodecBuilder.create(i -> i.group(Heap.CODEC.listOf().fieldOf("heaps").forGetter(Contents::heaps), Codec.BOOL.optionalFieldOf("gathers", false).forGetter(Contents::gathers)).apply(i, Contents::new));

        public int find(ItemStack like) {
            for (int i = 0; i < heaps.size(); i++) if (ItemStack.isSameItemSameComponents(heaps.get(i).item, like)) return i;
            return -1;
        }
    }

    private final Rank rank;
    public RingItem(Properties properties, Rank rank) {
        super(properties);
        this.rank = rank;
    }
    public Rank rank() { return rank; }

    public static Contents in(ItemStack ring) { return ring.getOrDefault(ModItems.RING.get(), Contents.EMPTY); }

    /** A space inside of a space would tear both. */
    public static boolean fits(ItemStack stack) { return !stack.isEmpty() && !(stack.getItem() instanceof RingItem) && !stack.has(DataComponents.CONTAINER) && !stack.has(DataComponents.BUNDLE_CONTENTS) && stack.getItem().canFitInsideContainerItems(); }

    /** Puts in as much as there is room for and takes it out of the stack. onlyKnown: only what already has a heap. Returns how much it was. */
    public static int store(ItemStack ring, ItemStack stack, int amount, boolean onlyKnown) {
        if (!(ring.getItem() instanceof RingItem r) || !fits(stack)) return 0;
        Contents c = in(ring);
        int at = c.find(stack);
        if (at < 0 && (onlyKnown || c.heaps.size() >= r.rank.kinds)) return 0;
        int have = at < 0 ? 0 : c.heaps.get(at).count, n = Math.min(Math.min(amount, stack.getCount()), r.rank.most - have);
        if (n <= 0) return 0;
        List<Heap> heaps = new ArrayList<>(c.heaps);
        Heap heap = new Heap(stack.copyWithCount(1), have + n);
        if (at < 0) heaps.add(heap);
        else heaps.set(at, heap);
        ring.set(ModItems.RING.get(), new Contents(List.copyOf(heaps), c.gathers));
        stack.shrink(n);
        return n;
    }

    /** Takes some of one heap out, at most one stack. */
    public static ItemStack take(ItemStack ring, int index, int amount) {
        Contents c = in(ring);
        if (index < 0 || index >= c.heaps.size() || amount <= 0) return ItemStack.EMPTY;
        Heap h = c.heaps.get(index);
        int n = Math.min(Math.min(amount, h.count), h.item.getMaxStackSize());
        List<Heap> heaps = new ArrayList<>(c.heaps);
        if (n == h.count) heaps.remove(index);
        else heaps.set(index, new Heap(h.item, h.count - n));
        ring.set(ModItems.RING.get(), new Contents(List.copyOf(heaps), c.gathers));
        return h.item.copyWithCount(n);
    }

    // --- For everybody who asks what somebody carries ---

    private static List<ItemStack> rings(Player p) {
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).getItem() instanceof RingItem) all.add(p.getInventory().getItem(i));
        return all;
    }

    public static int count(Player p, Item item) {
        long n = 0;
        for (ItemStack ring : rings(p)) for (Heap h : in(ring).heaps) if (h.item.is(item)) n += h.count;
        return (int) Math.min(Integer.MAX_VALUE, n);
    }

    /** Returns how much was taken. */
    public static int remove(Player p, Item item, int amount) {
        int left = amount;
        for (ItemStack ring : rings(p)) for (int i = in(ring).heaps.size() - 1; i >= 0; i--) {
            while (left > 0 && i < in(ring).heaps.size() && in(ring).heaps.get(i).item.is(item)) {
                int n = take(ring, i, left).getCount();
                if (n == 0) break;
                left -= n;
            }
        }
        return amount - left;
    }

    /** Whatever a gathering ring already knows goes straight into it. Returns whether nothing is left. */
    public static boolean gather(Player p, ItemStack stack) {
        for (ItemStack ring : rings(p)) if (!stack.isEmpty() && in(ring).gathers) store(ring, stack, stack.getCount(), true);
        return stack.isEmpty();
    }

    @SubscribeEvent
    static void onPickup(ItemEntityPickupEvent.Pre event) {
        var entity = event.getItemEntity();
        if (!(event.getPlayer() instanceof ServerPlayer p) || entity.hasPickUpDelay() || event.canPickup() == TriState.FALSE || p.isSpectator() || entity.getTarget() != null && !entity.getTarget().equals(p.getUUID())) return;
        ItemStack stack = entity.getItem().copy();
        int before = stack.getCount();
        boolean all = gather(p, stack);
        if (stack.getCount() == before) return;
        p.take(entity, before - stack.getCount());
        entity.setItem(stack);
        if (all) {
            entity.discard();
            event.setCanPickup(TriState.FALSE);
        }
    }

    // --- The item itself ---

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack ring = user.getItemInHand(hand);
        if (user instanceof ServerPlayer p) {
            int slot = hand == InteractionHand.OFF_HAND ? 40 : p.getInventory().selected;
            p.openMenu(new SimpleMenuProvider((id, inventory, q) -> new RingMenu(id, inventory, slot), ring.getHoverName()), b -> b.writeVarInt(slot));
        }
        return InteractionResultHolder.sidedSuccess(ring, level.isClientSide);
    }

    @Override
    public boolean canFitInsideContainerItems() { return false; }
    @Override
    public boolean isBarVisible(ItemStack ring) { return !in(ring).heaps.isEmpty(); }
    @Override
    public int getBarWidth(ItemStack ring) { return Math.max(1, Math.round(13F * in(ring).heaps.size() / rank.kinds)); }
    @Override
    public int getBarColor(ItemStack ring) { return 0xB08CFF; }

    @Override
    public void appendHoverText(ItemStack ring, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Contents c = in(ring);
        lines.add(Component.translatable("tooltip.endlessheavens.ring", c.heaps.size(), rank.kinds, String.format("%,d", rank.most)).withStyle(ChatFormatting.GRAY));
        for (int i = 0; i < Math.min(5, c.heaps.size()); i++) lines.add(Component.literal(" " + String.format("%,d", c.heaps.get(i).count) + " \u00d7 ").append(c.heaps.get(i).item.getHoverName()).withStyle(ChatFormatting.DARK_AQUA));
        if (c.heaps.size() > 5) lines.add(Component.translatable("tooltip.endlessheavens.ring_more", c.heaps.size() - 5).withStyle(ChatFormatting.DARK_GRAY));
        if (c.gathers) lines.add(Component.translatable("tooltip.endlessheavens.ring_gathers").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
