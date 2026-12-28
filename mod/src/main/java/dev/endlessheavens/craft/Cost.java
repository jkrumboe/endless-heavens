package dev.endlessheavens.craft;

import dev.endlessheavens.block.HerbBlock;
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

    /** Like take, and says how old the herbs were on average, 0 to 3. Negative if something is missing. */
    public float take(Player p, boolean oldest) {
        if (!has(p)) return -1;
        int herbs = 0, years = 0;
        if (!p.isCreative()) for (ItemStack s : items) {
            int age = take(p, s.getItem(), s.getCount(), oldest);
            if (!HerbBlock.isHerb(s)) continue;
            herbs += s.getCount();
            years += age;
        }
        return herbs == 0 ? 0 : (float) years / herbs;
    }

    /** Young herbs are given away first, so that nobody loses a treasure by accident. */
    public static void take(Player p, Item item, int count) { take(p, item, count, false); }

    private static int take(Player p, Item item, int count, boolean oldest) {
        if (item == dev.endlessheavens.item.Purse.stone(0) && dev.endlessheavens.item.Purse.take(p, count)) return 0;
        int years = 0;
        boolean herb = HerbBlock.isHerb(item.getDefaultInstance());
        for (int k = 0; k <= (herb ? HerbBlock.OLDEST : 0); k++) for (int i = 0; i < p.getInventory().getContainerSize() && count > 0; i++) {
            ItemStack stack = p.getInventory().getItem(i);
            int age = oldest ? HerbBlock.OLDEST - k : k;
            if (!stack.is(item) || herb && HerbBlock.age(stack) != age) continue;
            int part = Math.min(count, stack.getCount());
            stack.shrink(part);
            count -= part;
            years += herb ? part * age : 0;
        }
        return years;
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
