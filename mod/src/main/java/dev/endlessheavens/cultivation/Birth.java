package dev.endlessheavens.cultivation;

import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.technique.Technique;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** The lives somebody can be born into: a world, a purse and a story. The texts are in tools/stories.py. */
public enum Birth {
    BEGGAR(false, Wealth.POOR, "town", Realm.BODY_TEMPERING, 0, 0, 0, 15, Technique.FLASH_STEP, () -> List.of(of(Items.BREAD, 3))),
    FARMER(false, Wealth.POOR, "village", Realm.BODY_TEMPERING, 0, 2, 25, 0, null, () -> List.of(of(Items.BREAD, 8), of(Items.IRON_HOE, 1), of(Items.WHEAT_SEEDS, 16))),
    SMITH(false, Wealth.COMMON, "town", Realm.BODY_TEMPERING, 1, 15, 20, 0, null, () -> List.of(of(ModItems.IRON_JIAN.get(), 1), of(Items.IRON_INGOT, 12), of(Items.BREAD, 6))),
    HEALER(false, Wealth.COMMON, "village", Realm.BODY_TEMPERING, 1, 10, 0, 20, null, () -> List.of(pill(Pill.HEALING, 4), herb(0, 8), herb(3, 4), of(Items.BREAD, 6))),
    MERCHANT(false, Wealth.RICH, "city", Realm.BODY_TEMPERING, 2, 140, 0, 0, null, () -> List.of(weapon(WeaponItem.Kind.SWORD), pill(Pill.QI_GATHERING, 6), pill(Pill.HEALING, 4), of(Items.COOKED_BEEF, 16))),
    OFFICIAL(false, Wealth.RICH, "capital", Realm.BODY_TEMPERING, 2, 90, 10, 25, Technique.SWORD_WAVE, () -> List.of(ModItems.manual(Manual.FLOWING_RIVER), of(ModItems.IRON_JIAN.get(), 1), of(Items.COOKED_BEEF, 16))),
    SWEEPER(true, Wealth.POOR, "town", Realm.QI_AWAKENING, 0, 2, 40, 10, null, () -> List.of(of(Items.BREAD, 5))),
    FALLEN(true, Wealth.POOR, "town", Realm.QI_AWAKENING, 1, 5, 20, 30, Technique.SWORD_WAVE, () -> List.of(weapon(WeaponItem.Kind.SWORD), of(Items.BREAD, 5))),
    FERRYMAN(true, Wealth.COMMON, "town", Realm.QI_AWAKENING, 2, 30, 50, 20, Technique.FLASH_STEP, () -> List.of(of(ModItems.IRON_QIANG.get(), 1), of(Items.COOKED_COD, 12))),
    SCRIBE(true, Wealth.COMMON, "city", Realm.QI_AWAKENING, 2, 35, 10, 60, null, () -> List.of(ModItems.manual(Manual.FLOWING_RIVER), pill(Pill.CLEAR_MIND, 4), of(Items.BREAD, 10))),
    CLAN(true, Wealth.RICH, "city", Realm.QI_TRANSFORMATION, 0, 220, 60, 50, Technique.SWORD_WAVE, () -> List.of(weapon(WeaponItem.Kind.SWORD), pill(Pill.QI_GATHERING, 8), pill(Pill.HEALING, 8), of(Items.GOLDEN_CARROT, 24))),
    HEIR(true, Wealth.RICH, "capital", Realm.QI_TRANSFORMATION, 1, 300, 60, 60, Technique.DRAGON_UPPERCUT, () -> List.of(ModItems.manual(Manual.HEAVEN_SWALLOWING), weapon(WeaponItem.Kind.FAN), pill(Pill.SPIRIT_ASCENT, 3), of(Items.GOLDEN_CARROT, 24)));

    public enum Wealth {
        /** Most people are poor, in every world. */
        POOR(6), COMMON(4), RICH(1);

        final int weight;
        Wealth(int weight) { this.weight = weight; }
        public Component displayName() { return Component.translatable("birth.endlessheavens.wealth." + name().toLowerCase(Locale.ROOT)); }
    }

    /** What the cultivation holds until the player has chosen. */
    public static final String PENDING = "?";

    public final boolean above;
    public final Wealth wealth;
    /** The usual kind of settlement for this life. */
    public final String home;
    public final Realm realm;
    public final int stage, stones;
    final float body, insight;
    @Nullable final Technique knows;
    private final Supplier<List<ItemStack>> goods;

    Birth(boolean above, Wealth wealth, String home, Realm realm, int stage, int stones, float body, float insight, @Nullable Technique knows, Supplier<List<ItemStack>> goods) {
        this.above = above;
        this.wealth = wealth;
        this.home = home;
        this.realm = realm;
        this.stage = stage;
        this.stones = stones;
        this.body = body;
        this.insight = insight;
        this.knows = knows;
        this.goods = goods;
    }

    private static ItemStack of(ItemLike item, int count) { return new ItemStack(item, count); }
    private static ItemStack pill(Pill pill, int count) { return new ItemStack(ModItems.PILLS.get(pill).get(), count); }
    private static ItemStack herb(int index, int count) { return new ItemStack(ModBlocks.HERBS.get(index).get(), count); }
    private static ItemStack weapon(WeaponItem.Kind kind) { return new ItemStack((Item) ModItems.WEAPONS.get(kind).get()); }

    /** Everything this life begins with, without the spirit stones. */
    public List<ItemStack> goods() { return goods.get(); }
    @Nullable
    public Technique knows() { return knows; }

    /** Most, but not all, live where one would expect. Nobody grows rice in a great city, and no governor lives in a village. */
    List<String> homes(RandomSource random) {
        List<String> all = new java.util.ArrayList<>(this == FARMER ? List.of("village") : above ? List.of("town", "city") : wealth == Wealth.RICH ? List.of("city", "town") : List.of("town", "village", "city"));
        if (wealth == Wealth.RICH || random.nextInt(6) == 0) all.add("capital");
        java.util.Collections.shuffle(all, new java.util.Random(random.nextLong()));
        if (random.nextInt(5) < 2) {
            all.remove(home);
            all.addFirst(home);
        }
        return all;
    }

    /** No two purses are the same. */
    int purse(RandomSource random) { return Math.round(stones * (0.6F + 0.8F * random.nextFloat())); }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public MutableComponent text(String part) { return Component.translatable("birth.endlessheavens." + id() + part); }
    public MutableComponent displayName() { return text(""); }
    public MutableComponent story(Component home) { return Component.translatable("birth.endlessheavens." + id() + ".story", home); }

    @Nullable
    public static Birth byId(String id) {
        for (Birth b : values()) if (b.id().equals(id)) return b;
        return null;
    }

    /** Heaven is not generous: about one in fourteen is born above, and few are born rich. */
    public static Birth random(RandomSource random) {
        int all = 0;
        for (Birth b : values()) all += b.weight();
        int n = random.nextInt(all);
        for (Birth b : values()) if ((n -= b.weight()) < 0) return b;
        return BEGGAR;
    }

    private int weight() { return wealth.weight * (above ? 1 : 13); }
}
