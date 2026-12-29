package dev.endlessheavens.open;

import dev.endlessheavens.block.HerbBlock;
import dev.endlessheavens.cultivation.Stat;
import dev.endlessheavens.item.ModItems;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The four things a world is made of, one from each of the great worlds. Each leaves four choices. */
public enum WorldPart {
    GROUND("meadow", "lakes", "peaks", "embers"), SKY("morning", "dusk", "night", "aurora"), HEART("heavy", "bright", "deep", "gentle"), LAW("life", "calm", "force", "end");

    public static final int MEADOW = 0, LAKES = 1, PEAKS = 2, EMBERS = 3, HEAVY = 0, BRIGHT = 1, DEEP = 2, GENTLE = 3, LIFE = 0, CALM = 1, FORCE = 2, END = 3;
    private static final int[] COLORS = {0x8FD07A, 0x9CC4FF, 0xFFCF70, 0xD9A8FF};

    private final String[] choices;

    WorldPart(String... choices) { this.choices = choices; }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    public int color() { return COLORS[ordinal()]; }
    public Component displayName() { return Component.translatable("world_part.endlessheavens." + id()).withColor(color()); }
    public Component choice(int i) { return Component.translatable("world_part.endlessheavens." + id() + "." + choices[i]).withColor(color()); }
    public Component effect(int i) { return Component.translatable("world_part.endlessheavens." + id() + "." + choices[i] + ".text"); }

    /** What a law gives to whoever carries a world under it, wherever they are. */
    public static List<Stat.Bonus> law(int i) {
        return switch (i) {
            case LIFE -> List.of(Stat.HEALTH.of(0.2));
            case CALM -> List.of(Stat.QI_REGEN.of(0.4), Stat.COOLDOWN.of(0.1));
            case FORCE -> List.of(Stat.TECHNIQUE_DAMAGE.of(0.15));
            case END -> List.of(Stat.ATTACK.of(0.1));
            default -> List.of();
        };
    }

    // --- What it costs ---

    /** Something that is given away. An old herb is as good as any other old herb. */
    public record Price(ItemStack icon, int count, Predicate<ItemStack> fits, Component name) {
        public int owned(Player p) {
            int n = 0;
            for (ItemStack s : p.getInventory().items) if (fits.test(s)) n += s.getCount();
            return n;
        }
    }

    private static Price of(net.minecraft.world.item.Item item, int count) { return new Price(new ItemStack(item), count, s -> s.is(item), new ItemStack(item).getHoverName()); }
    private static Price herbs(int count) {
        return new Price(HerbBlock.aged(new ItemStack(dev.endlessheavens.block.ModBlocks.HERBS.get(0).get()), 1), count, s -> HerbBlock.isHerb(s) && HerbBlock.age(s) > 0, Component.translatable("world_part.endlessheavens.old_herbs"));
    }

    /** From the Mortal World, the Spirit World and the Star Sea. A law cannot be bought. */
    public List<Price> price() {
        return switch (this) {
            case GROUND -> List.of(herbs(12), of(ModItems.BEAST_CORE.get(), 24));
            case SKY -> List.of(of(ModItems.VOID_SHARD.get(), 16), of(dev.endlessheavens.item.Purse.stone(2), 4));
            case HEART -> List.of(of(ModItems.STAR_IRON.get(), 16), of(ModItems.VOID_PEARL.get(), 4));
            case LAW -> List.of();
        };
    }

    /** What a finished world needs to grow to this size. All of the old worlds have to help. */
    public static List<Price> growth(int size) {
        return List.of(herbs(6 * size), of(ModItems.BEAST_CORE.get(), 8 * size), of(ModItems.VOID_SHARD.get(), 6 * size), of(ModItems.STAR_IRON.get(), 6 * size));
    }

    public static boolean canPay(Player p, List<Price> all) { return p.isCreative() || all.stream().allMatch(x -> x.owned(p) >= x.count); }

    public static boolean pay(Player p, List<Price> all) {
        if (!canPay(p, all)) return false;
        if (p.isCreative()) return true;
        for (Price x : all) {
            int left = x.count;
            for (ItemStack s : p.getInventory().items) if (left > 0 && x.fits.test(s)) {
                int n = Math.min(left, s.getCount());
                s.shrink(n);
                left -= n;
            }
        }
        return true;
    }

    public static Component list(Player p, List<Price> all) {
        var line = Component.empty();
        for (int i = 0; i < all.size(); i++) {
            Price x = all.get(i);
            if (i > 0) line.append(", ");
            line.append(Component.translatable("dialogue.endlessheavens.world.price", x.name, Math.min(999, x.owned(p)), x.count).withStyle(p.isCreative() || x.owned(p) >= x.count ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.RED));
        }
        return line;
    }
}
