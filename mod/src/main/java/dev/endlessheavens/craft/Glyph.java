package dev.endlessheavens.craft;

import dev.endlessheavens.array.ArrayKind;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.item.ModItems;
import java.util.Locale;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What can be drawn at the array table. Every one has a figure of its own that never changes, so it can be learned by heart. */
public enum Glyph {
    FIRE_TALISMAN(0, TalismanItem.Kind.FIRE, () -> paper(2, herb(5, 1), 1), 5, 8, 9, 2, 5),
    SHIELD_TALISMAN(0, TalismanItem.Kind.SHIELD, () -> paper(2, herb(2, 1), 1), 8, 2, 4, 5, 6, 8),
    THUNDER_TALISMAN(1, TalismanItem.Kind.THUNDER, () -> paper(2, herb(1, 1), 1), 2, 15, 11, 6, 4, 2),
    ESCAPE_TALISMAN(1, TalismanItem.Kind.ESCAPE, () -> paper(2, herb(3, 1), 1), 0, 11, 13, 15, 1, 3, 5),
    SEALING_SCRIPT(1, () -> paper(4, new ItemStack(Items.AMETHYST_SHARD, 2), 2), 8, 2, 4, 6, 8, 0, 4),
    GATHERING_ARRAY(1, ArrayKind.GATHERING, () -> plate(6, new ItemStack(Items.AMETHYST_SHARD, 4), new ItemStack(Items.GOLD_INGOT, 2)), 1, 3, 5, 7, 9, 11, 13, 0),
    WARDING_ARRAY(1, ArrayKind.WARDING, () -> plate(6, new ItemStack(Items.IRON_INGOT, 6), herb(2, 2)), 1, 3, 4, 5, 6, 7, 1, 13),
    HEALING_ARRAY(2, ArrayKind.HEALING, () -> plate(8, herb(3, 3), new ItemStack(Items.GOLD_INGOT, 2)), 5, 14, 7, 16, 1, 10, 3, 12, 5),
    CONCEALING_ARRAY(2, ArrayKind.CONCEALING, () -> plate(8, herb(1, 3), new ItemStack(Items.AMETHYST_SHARD, 4)), 1, 8, 7, 6, 5, 14, 15, 16, 1),
    BINDING_ARRAY(2, ArrayKind.BINDING, () -> plate(8, herb(4, 2), new ItemStack(Items.IRON_INGOT, 8)), 1, 3, 5, 7, 1, 11, 5, 15, 1),
    KILLING_ARRAY(3, ArrayKind.KILLING, () -> plate(12, herb(4, 3), new ItemStack(ModItems.BEAST_CORE.get(), 3)), 5, 0, 1, 4, 7, 2, 5, 8, 3, 6, 1),
    BARRIER_ARRAY(3, ArrayKind.BARRIER, () -> plate(16, herb(2, 4), new ItemStack(Items.DIAMOND, 2)), 1, 2, 3, 4, 5, 6, 7, 8, 1, 11, 13, 15, 1),
    TELEPORT_ARRAY(3, ArrayKind.TELEPORT, () -> plate(24, new ItemStack(ModItems.VOID_SHARD.get(), 2), new ItemStack(Items.GOLD_INGOT, 4)), 1, 3, 5, 7, 1, 2, 4, 6, 8, 2, 0),
    VOID_ARRAY(5, ArrayKind.VOID, () -> plate(48, new ItemStack(ModItems.VOID_SHARD.get(), 4), new ItemStack(ModItems.BEAST_CORE.get(), 4)), 1, 2, 3, 4, 5, 6, 7, 8, 1, 12, 15, 10, 13, 16, 11);

    /** Which rank it is made for, 0 to 5. */
    public final int tier;
    /** Null for talismans and seals. */
    @Nullable public final ArrayKind array;
    @Nullable private final TalismanItem.Kind talisman;
    public final Supplier<Cost> cost;
    /** The points it runs through: 0 is the middle, 1 to 8 lie outside, clockwise from the top, 9 to 16 half as far. */
    public final int[] figure;

    Glyph(int tier, @Nullable ArrayKind array, @Nullable TalismanItem.Kind talisman, Supplier<Cost> cost, int[] figure) {
        this.tier = tier;
        this.array = array;
        this.talisman = talisman;
        this.cost = cost;
        this.figure = figure;
    }
    Glyph(int tier, ArrayKind array, Supplier<Cost> cost, int... figure) { this(tier, array, null, cost, figure); }
    Glyph(int tier, TalismanItem.Kind talisman, Supplier<Cost> cost, int... figure) { this(tier, null, talisman, cost, figure); }
    Glyph(int tier, Supplier<Cost> cost, int... figure) { this(tier, null, null, cost, figure); }

    private static ItemStack herb(int index, int count) { return new ItemStack(ModBlocks.HERBS.get(index).get(), count); }
    private static Cost paper(int ink, ItemStack core, int stones) { return Cost.of(new ItemStack(Items.PAPER, 2), new ItemStack(Items.REDSTONE, ink), core, new ItemStack(ModItems.SPIRIT_STONE.get(), stones)); }
    private static Cost plate(int stones, ItemStack a, ItemStack b) { return Cost.of(new ItemStack(Items.POLISHED_DEEPSLATE, 4), a, b, new ItemStack(ModItems.SPIRIT_STONE.get(), stones)); }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Item item() { return array != null ? ModItems.ARRAYS.get(array).get() : talisman != null ? ModItems.TALISMANS.get(talisman).get() : ModItems.SEALING_SCRIPT.get(); }
    public ItemStack stack(int count) { return new ItemStack(item(), count); }
}
