package dev.endlessheavens.item;

import dev.endlessheavens.sect.SectLogic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Spirit stones of all grades as one sum of money, counted in low stones. */
public final class Purse {
    public static final int RATIO = 10, LAST = 3;

    private Purse() {}

    public static Item stone(int grade) {
        return switch (grade) {
            case 0 -> ModItems.SPIRIT_STONE.get();
            case 1 -> ModItems.MIDDLE_STONE.get();
            case 2 -> ModItems.HIGH_STONE.get();
            default -> ModItems.SUPREME_STONE.get();
        };
    }

    public static int worth(int grade) {
        int worth = 1;
        for (int i = 0; i < grade; i++) worth *= RATIO;
        return worth;
    }

    public static int count(Player p) {
        long sum = 0;
        for (int g = 0; g <= LAST; g++) sum += (long) p.getInventory().countItem(stone(g)) * worth(g);
        return (int) Math.min(Integer.MAX_VALUE, sum);
    }

    /** Spirit stones of all grades count together, everything else by itself. */
    public static int count(Player p, Item item) { return item == stone(0) ? count(p) : p.getInventory().countItem(item); }

    /** Pays with the plainest stones first and gets change for a better one. Returns whether there was enough. */
    public static boolean take(Player p, int amount) {
        if (amount <= 0) return true;
        if (count(p) < amount) return false;
        int left = amount;
        for (int g = 0; g <= LAST && left > 0; g++) {
            int w = worth(g), use = Math.min(p.getInventory().countItem(stone(g)), left / w + (left % w > 0 ? 1 : 0));
            remove(p.getInventory(), stone(g), use);
            left -= use * w;
        }
        if (left < 0) give(p, -left);
        return true;
    }

    private static void remove(Inventory all, Item item, int count) {
        for (int i = 0; i < all.getContainerSize() && count > 0; i++) {
            ItemStack stack = all.getItem(i);
            if (!stack.is(item)) continue;
            int part = Math.min(count, stack.getCount());
            stack.shrink(part);
            count -= part;
        }
    }

    /** Large sums come in better stones, so that they still fit into a pocket. */
    public static void give(Player p, int amount) {
        for (int g = LAST; g >= 0; g--) {
            int w = worth(g), n = g == 0 ? amount : amount >= 10 * w ? amount / w - (g == 1 ? 1 : 0) : 0;
            amount -= n * w;
            for (; n > 0; n -= 64) hand(p, new ItemStack(stone(g), Math.min(64, n)));
        }
    }

    private static void hand(Player p, ItemStack stack) {
        if (p instanceof ServerPlayer s) SectLogic.give(s, stack);
        else p.getInventory().add(stack);
    }
}
