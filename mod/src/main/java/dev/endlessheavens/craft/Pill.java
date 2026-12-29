package dev.endlessheavens.craft;

import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.RootTest;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.item.ModItems;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Every pill: who can refine it, how hard that is, its poison, and what goes into the cauldron. */
public enum Pill {
    QI_GATHERING(0, 2, () -> Cost.of(herb(0, 3), stones(1))),
    HEALING(0, 2, () -> Cost.of(herb(3, 2), herb(0, 2))),
    CLEAR_MIND(1, 0, () -> Cost.of(herb(1, 2), herb(0, 2))),
    BODY_TEMPERING(1, 6, () -> Cost.of(herb(2, 2), core(1))),
    SPIRIT_ASCENT(3, 12, () -> Cost.of(herb(2, 2), herb(5, 1), core(1))),
    RAGING_BLOOD(2, 8, () -> Cost.of(herb(4, 2), herb(5, 2))),
    HEAVEN_WARD(2, 5, () -> Cost.of(herb(3, 2), herb(1, 2), core(2), stones(4))),
    MARROW_CLEANSING(4, 20, () -> Cost.of(herb(0, 4), herb(1, 2), herb(2, 2), herb(3, 2), herb(4, 2), herb(5, 2), core(3), new ItemStack(Items.DIAMOND))),
    /** Gives the body another constitution, never a poorer one. */
    BONE_FORGING(4, 18, () -> Cost.of(herb(2, 6), herb(4, 4), herb(5, 4), core(6), new ItemStack(Items.NETHERITE_SCRAP))),
    /** The work of a lifetime: whoever has swallowed it returns from death once. */
    NINE_TURNS(5, 0, () -> Cost.of(herb(1, 4), herb(3, 6), herb(4, 4), herb(5, 4), core(8), stones(16), new ItemStack(Items.NETHERITE_SCRAP, 2))),
    // Not swallowed but poured into a tub, see wild/Baths
    /** Hard work for the body. */
    IRON_BONE_BATH(1, 0, () -> Cost.of(herb(2, 2), herb(7, 2), core(1))),
    /** Washes away what does not belong in a body. */
    SNOW_LOTUS_BATH(2, 0, () -> Cost.of(herb(6, 3), herb(1, 2), stones(3))),
    /** Twice as much, for those who can bear it. */
    DRAGON_BLOOD_BATH(3, 0, () -> Cost.of(herb(8, 3), herb(4, 3), herb(5, 1), core(3)));

    /** Which rank it is made for, 0 to 5. */
    public final int tier;
    public final float poison;
    public final Supplier<Cost> cost;

    Pill(int tier, float poison, Supplier<Cost> cost) {
        this.tier = tier;
        this.poison = poison;
        this.cost = cost;
    }

    private static ItemStack herb(int index, int count) { return new ItemStack(ModBlocks.HERBS.get(index).get(), count); }
    private static ItemStack stones(int count) { return new ItemStack(ModItems.SPIRIT_STONE.get(), count); }
    private static ItemStack core(int count) { return new ItemStack(ModItems.BEAST_CORE.get(), count); }

    public boolean isBath() { return ordinal() > NINE_TURNS.ordinal(); }
    /** The name of its item. */
    public String item() { return isBath() ? id() : id() + "_pill"; }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    /** What this very pill does, with its numbers. */
    public Component description(Quality quality) {
        float s = quality.strength;
        String key = "pill.endlessheavens." + id();
        return switch (this) {
            case QI_GATHERING -> Component.translatable(key, Cultivation.count(QI[quality.ordinal()]));
            case HEALING -> Component.translatable(key, percent(0.35F * s), Math.round(10 * s));
            case CLEAR_MIND -> Component.translatable(key, Math.round(25 * s), number(3 * s));
            case BODY_TEMPERING -> Component.translatable(key, Math.round(10 * s));
            case SPIRIT_ASCENT -> Component.translatable(key, percent(0.12F * s));
            case RAGING_BLOOD -> Component.translatable(key, s >= 1.4F ? "III" : "II", Math.round(60 * s));
            case HEAVEN_WARD -> Component.translatable(key, percent(ward(s)));
            case MARROW_CLEANSING -> Component.translatable(quality == Quality.HEAVENLY ? key + ".heavenly" : key);
            case BONE_FORGING, NINE_TURNS -> Component.translatable(key);
            case IRON_BONE_BATH, SNOW_LOTUS_BATH, DRAGON_BLOOD_BATH -> quality == Quality.COMMON ? Component.translatable(key)
                    : Component.translatable(key).append(" ").append(Component.translatable("pill.endlessheavens.bath_strength", percent(s)));
        };
    }
    /** How much Qi fits into a pill of each quality. */
    private static final int[] QI = {150, 400, 3000, 30000};
    private static int percent(float share) { return Math.round(100 * share); }
    private static String number(float f) { return f == Math.round(f) ? String.valueOf(Math.round(f)) : String.format(Locale.ROOT, "%.1f", f); }
    private static float ward(float strength) { return Math.min(0.7F, 0.35F * strength); }

    public ItemStack stack(Quality quality, int count) {
        ItemStack stack = new ItemStack(ModItems.PILLS.get(this).get(), count);
        stack.set(ModItems.QUALITY.get(), quality);
        return stack;
    }

    /** What happens when it is swallowed. */
    public void apply(ServerPlayer p, Quality quality) {
        Cultivation c = CultivationLogic.get(p);
        float s = quality.strength;
        switch (this) {
            case QI_GATHERING -> c.setQi(c.qi() + QI[quality.ordinal()]);
            case HEALING -> {
                p.heal(p.getMaxHealth() * 0.35F * s);
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, (int) (200 * s), 0));
            }
            case CLEAR_MIND -> {
                c.setDeviation(c.deviation() - 25 * s);
                CultivationLogic.addInsight(p, 3 * s);
            }
            case BODY_TEMPERING -> CultivationLogic.addBody(p, 10 * s * (c.realm().ordinal() + 1));
            case SPIRIT_ASCENT -> CultivationLogic.addProgress(p, c.requiredProgress() * 0.12F * s);
            case RAGING_BLOOD -> {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, (int) (1200 * s), s >= 1.4F ? 2 : 1));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, (int) (1200 * s), 0));
            }
            case HEAVEN_WARD -> {
                c.ward = ward(s);
                CultivationLogic.hint(p, "warded");
            }
            case MARROW_CLEANSING -> {
                if (c.root() == SpiritRoot.NONE) break;
                RootTest.cleanse(p, quality == Quality.HEAVENLY);
            }
            case BONE_FORGING -> RootTest.reforge(p);
            case NINE_TURNS -> {
                c.returns = true;
                p.heal(p.getMaxHealth());
                CultivationLogic.hint(p, "nine_turns");
            }
            case IRON_BONE_BATH, SNOW_LOTUS_BATH, DRAGON_BLOOD_BATH -> {}
        }
        float poisoned = poison * quality.poison;
        if (poisoned > 0) CultivationLogic.addDeviation(p, poisoned);
        c.markChanged();
    }
}
