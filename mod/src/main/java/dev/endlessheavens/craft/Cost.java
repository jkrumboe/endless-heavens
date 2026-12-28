package dev.endlessheavens.craft;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Things that have to be handed over. */
public record Cost(List<ItemStack> items) {
    public static Cost of(ItemStack... items) { return new Cost(List.of(items)); }

    public boolean has(Player p) { return p.isCreative() || items.stream().allMatch(s -> dev.endlessheavens.item.Purse.count(p, s.getItem()) >= s.getCount()); }

    public boolean take(Player p) {
        if (!has(p)) return false;
        if (!p.isCreative()) items.forEach(s -> take(p, s.getItem(), s.getCount()));
        return true;
    }

    public static void take(Player p, Item item, int count) {
        if (item == dev.endlessheavens.item.Purse.stone(0) && dev.endlessheavens.item.Purse.take(p, count)) return;
        for (int i = 0; i < p.getInventory().getContainerSize() && count > 0; i++) {
            ItemStack stack = p.getInventory().getItem(i);
            if (!stack.is(item)) continue;
            int part = Math.min(count, stack.getCount());
            stack.shrink(part);
            count -= part;
        }
    }

    /** One line per item with what the player carries, green or red. */
    public MutableComponent text(Player p) {
        MutableComponent text = Component.empty();
        for (ItemStack s : items) {
            int have = dev.endlessheavens.item.Purse.count(p, s.getItem());
            text.append("\n").append(Component.empty().append(Math.min(have, s.getCount()) + " / " + s.getCount() + "  ").append(s.getHoverName())
                    .withStyle(have >= s.getCount() ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
        return text;
    }
}
