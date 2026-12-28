package dev.endlessheavens.craft;

import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One thing that can be made. Client and server work it out the same way. */
public record Recipe(Craft craft, int id) {
    /** What can be done to the weapon in the hand. */
    public static final int UPGRADE = 100, REFINE = 101;

    public static List<Recipe> all(Craft craft, Player p) {
        List<Recipe> all = new ArrayList<>();
        int n = switch (craft) { case ALCHEMY -> Pill.values().length; case SMITHING -> WeaponItem.Kind.COMMON.size(); case ARRAYS -> Glyph.values().length; };
        for (int i = 0; i < n; i++) all.add(new Recipe(craft, i));
        if (craft == Craft.SMITHING && p.getMainHandItem().getItem() instanceof WeaponItem) {
            all.add(new Recipe(craft, UPGRADE));
            all.add(new Recipe(craft, REFINE));
        }
        return all;
    }

    /** Null if there is no such thing, or nothing in the hand to work on. */
    @Nullable
    public static Recipe of(Craft craft, int id, Player p) {
        Recipe r = new Recipe(craft, id);
        return all(craft, p).contains(r) ? r : null;
    }

    public boolean worksOnHeld() { return id >= UPGRADE; }
    @Nullable
    public Pill pill() { return craft == Craft.ALCHEMY ? Pill.values()[id] : null; }
    @Nullable
    public Glyph glyph() { return craft == Craft.ARRAYS ? Glyph.values()[id] : null; }
    private WeaponItem.Kind kind(Player p) { return worksOnHeld() ? ((WeaponItem) p.getMainHandItem().getItem()).kind : WeaponItem.Kind.COMMON.get(id); }

    public String key() { return craft == Craft.ALCHEMY ? "pill/" + pill().id() : craft == Craft.ARRAYS ? "array/" + glyph().id() : id == UPGRADE ? "upgrade" : id == REFINE ? "refine" : "weapon/" + WeaponItem.Kind.COMMON.get(id).id(); }

    public ItemStack icon(Player p) { return craft == Craft.ALCHEMY ? new ItemStack(ModItems.PILLS.get(pill()).get()) : craft == Craft.ARRAYS ? glyph().stack(1) : worksOnHeld() ? p.getMainHandItem().copy() : kind(p).stack(); }

    public Component title(Player p) {
        if (!worksOnHeld()) return icon(p).getHoverName();
        return Component.translatable("craft.endlessheavens." + key());
    }

    public Component description(Player p) {
        if (craft == Craft.ALCHEMY) return pill().description();
        if (id == UPGRADE) return Component.translatable("craft.endlessheavens.upgrade.text", p.getMainHandItem().getHoverName(), new WeaponSoul(Math.min(WeaponSoul.LAST_GRADE, soul(p).grade() + 1), 0, 0).gradeName());
        if (id == REFINE) return Component.translatable("craft.endlessheavens.refine.text", p.getMainHandItem().getHoverName(), number(soul(p).craft()), number(limit(p)));
        return Component.translatable(icon(p).getDescriptionId() + ".text");
    }

    private static String number(float f) { return String.format(java.util.Locale.ROOT, "%.1f", f); }
    private static WeaponSoul soul(Player p) { return WeaponItem.soul(p.getMainHandItem()); }
    private static Artisan artisan(Player p) { return p.getData(dev.endlessheavens.EndlessHeavens.CULTIVATION).artisan; }

    /** How far this smith can refine the weapon in the hand. */
    public static float limit(Player p) { return soul(p).grade() + 1 + 0.8F * artisan(p).skill(Craft.SMITHING).rank; }

    /** Why nothing can be done, as part of a language key, or null. */
    @Nullable
    public String problem(Player p) {
        if (id == UPGRADE) return soul(p).grade() >= WeaponSoul.LAST_GRADE ? "finished" : !soul(p).isRipe() ? "unripe" : tooHard(p);
        if (id == REFINE && soul(p).craft() >= limit(p) - 0.01F) return "refined";
        return tooHard(p);
    }

    @Nullable
    private String tooHard(Player p) { return tier(p) > artisan(p).skill(craft).rank + 2 ? "rank" : null; }

    /** 0 to 5, like the ranks. */
    public int tier(Player p) {
        if (craft == Craft.ALCHEMY) return pill().tier;
        if (craft == Craft.ARRAYS) return glyph().tier;
        if (id == UPGRADE) return new int[] {1, 2, 4, 5}[soul(p).grade()];
        if (id == REFINE) return Math.min(5, Math.round(soul(p).craft() / 1.5F));
        return switch (WeaponItem.Kind.COMMON.get(id)) {
            case SWORD, SPEAR, DAGGER -> 0;
            case SABER, STAFF -> 1;
            case GLAIVE, HAMMER -> 2;
            default -> 3;
        };
    }

    /** From 0, a children's game, to 8, madness. */
    public float difficulty(Player p, Method method) {
        Cultivation c = p.getData(dev.endlessheavens.EndlessHeavens.CULTIVATION);
        int tier = tier(p), above = tier - c.artisan.skill(craft).rank;
        float d = tier + (above > 0 ? above * 0.9F : Math.max(-3, above) * 0.5F) - 0.3F * c.artisan.practice(key()) + method.harder;
        boolean gifted = switch (craft) {
            case ALCHEMY -> c.hasElement(SpiritRoot.FIRE) || c.hasElement(SpiritRoot.WOOD);
            case SMITHING -> c.hasElement(SpiritRoot.FIRE) || c.hasElement(SpiritRoot.METAL);
            case ARRAYS -> c.hasElement(SpiritRoot.EARTH) || c.hasElement(SpiritRoot.LIGHTNING) || c.hasElement(SpiritRoot.SHADOW);
        };
        if (gifted) d -= 0.4F;
        return Mth.clamp(d, 0, 8);
    }

    public Cost cost(Player p) {
        if (craft == Craft.ALCHEMY) return pill().cost.get();
        if (craft == Craft.ARRAYS) return glyph().cost.get();
        if (id == UPGRADE) {
            int grade = Math.min(2, soul(p).grade());
            ItemStack stones = stones(8 << grade), cores = new ItemStack(ModItems.BEAST_CORE.get(), 2 << grade);
            return switch (grade) {
                case 0 -> Cost.of(stones, cores);
                case 1 -> Cost.of(stones, cores, new ItemStack(Items.DIAMOND, 2));
                default -> Cost.of(stones, cores, new ItemStack(Items.NETHERITE_SCRAP, 2));
            };
        }
        if (id == REFINE) return Cost.of(new ItemStack(Items.IRON_INGOT, 4), stones(2 + 2 * tier(p)), new ItemStack(ModItems.BEAST_CORE.get(), 1));
        ItemStack stones = stones(4);
        return switch (WeaponItem.Kind.COMMON.get(id)) {
            case SWORD -> Cost.of(new ItemStack(Items.IRON_INGOT, 6), new ItemStack(Items.GOLD_INGOT, 2), stones);
            case SPEAR -> Cost.of(new ItemStack(Items.IRON_INGOT, 5), new ItemStack(ModBlocks.HERBS.get(2).get(), 2), stones);
            case FAN -> Cost.of(new ItemStack(Items.PAPER, 8), new ItemStack(Items.IRON_INGOT, 3), new ItemStack(ModBlocks.HERBS.get(1).get(), 2), stones);
            case SABER -> Cost.of(new ItemStack(Items.IRON_INGOT, 7), new ItemStack(Items.REDSTONE, 4), stones);
            case GLAIVE -> Cost.of(new ItemStack(Items.IRON_INGOT, 8), new ItemStack(Items.GOLD_INGOT, 2), stones);
            case DAGGER -> Cost.of(new ItemStack(Items.IRON_INGOT, 3), new ItemStack(Items.AMETHYST_SHARD, 4), stones);
            case HAMMER -> Cost.of(new ItemStack(Items.IRON_INGOT, 12), new ItemStack(Items.COPPER_INGOT, 6), stones);
            case STAFF -> Cost.of(new ItemStack(Items.BAMBOO, 12), new ItemStack(Items.GOLD_INGOT, 3), stones);
            default -> Cost.of(new ItemStack(Items.BAMBOO, 8), new ItemStack(Items.AMETHYST_SHARD, 2), stones);
        };
    }

    private static ItemStack stones(int count) { return new ItemStack(ModItems.SPIRIT_STONE.get(), count); }

    /** What a master in town takes for raising a weapon, on top of the materials. */
    public int wage(Player p) { return 12 << Math.min(2, soul(p).grade()); }

    /** How much every part of the blade has to be worked, or the points a figure runs through. */
    public int[] shape(Player p) {
        if (craft == Craft.ALCHEMY) return new int[0];
        if (craft == Craft.ARRAYS) return glyph().figure.clone();
        int[] shape = switch (kind(p).base) {
            case SWORD -> new int[] {2, 3, 3, 3, 2};
            case SPEAR -> new int[] {4, 2, 2, 1};
            case FAN -> new int[] {1, 2, 1, 2, 1, 2, 1};
            case SABER -> new int[] {2, 2, 3, 4, 3};
            case GLAIVE -> new int[] {4, 4, 2, 1, 1};
            case DAGGER -> new int[] {2, 3, 2};
            case HAMMER -> new int[] {5, 5, 4};
            case STAFF -> new int[] {3, 1, 2, 1, 3};
            default -> new int[] {1, 2, 1, 2, 2, 1};
        };
        if (id == UPGRADE) for (int i = 0; i < shape.length; i++) shape[i]++;
        if (id == REFINE) java.util.Arrays.fill(shape, 2);
        return shape;
    }
}
