package dev.endlessheavens.craft;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What can be done at the cauldron and at the forge. */
public final class Crafting {
    private Crafting() {}

    private static Component text(String key, Object... args) { return Component.translatable("dialogue.endlessheavens." + key, args); }

    private static void sound(ServerPlayer p, SoundEvent sound, float pitch) { p.serverLevel().playSound(null, p.blockPosition(), sound, SoundSource.BLOCKS, 1F, pitch); }

    // --- Alchemy ---

    public static void openCauldron(ServerPlayer p) { Dialogue.open(p, null, ModBlocks.ALCHEMY_CAULDRON.get().getName(), pills(p)); }

    private static Page pills(ServerPlayer p) {
        Page page = Page.of("alchemy");
        for (Pill pill : Pill.values()) {
            boolean able = CultivationLogic.get(p).realm().ordinal() >= pill.realm().ordinal();
            ItemStack icon = new ItemStack(ModItems.PILLS.get(pill).get());
            page.option(able ? icon.getHoverName() : text("option.locked", icon.getHoverName(), pill.realm().displayName()), able, icon, q -> pill(q, pill));
        }
        return page.leave();
    }

    private static Page pill(ServerPlayer p, Pill pill) {
        ItemStack icon = new ItemStack(ModItems.PILLS.get(pill).get());
        Cost cost = pill.cost.get();
        return new Page(Component.empty().append(icon.getHoverName()).append("\n").append(pill.description()).append("\n").append(cost.text(p)))
                .option(text("option.refine"), cost.has(p), q -> {
                    if (cost.take(q)) Minigame.start(q, Minigame.Kind.FLAME, pill.difficulty, icon.getHoverName(), (r, score) -> refined(r, pill, score));
                    return null;
                }).option("option.back", Crafting::pills);
    }

    static void refined(ServerPlayer p, Pill pill, int score) {
        Quality quality = Quality.of(score);
        if (quality == null) {
            p.sendSystemMessage(Component.translatable("message.endlessheavens.pill_failed"));
            Qi.send(p.serverLevel(), Qi.of(Qi.Look.INK, Qi.INK_COLOR, 1.3F), p.getX(), p.getY() + 1, p.getZ(), 24, 0.5, 0.5, 0.5, 0.05);
            sound(p, SoundEvents.GENERIC_EXTINGUISH_FIRE, 0.8F);
            return;
        }
        ItemStack made = pill.stack(quality, quality == Quality.HEAVENLY ? 3 : 2);
        p.sendSystemMessage(Component.translatable("message.endlessheavens.pill_made", made.getCount(), made.getHoverName(), quality.displayName()));
        SectLogic.give(p, made);
        CultivationLogic.addInsight(p, 1 + quality.ordinal());
        sound(p, SoundEvents.BREWING_STAND_BREW, 1.2F);
    }

    // --- Forging ---

    private static Cost price(WeaponItem.Kind kind) {
        ItemStack stones = new ItemStack(ModItems.SPIRIT_STONE.get(), 4);
        return switch (kind) {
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

    private static Cost upgradePrice(int grade) {
        ItemStack stones = new ItemStack(ModItems.SPIRIT_STONE.get(), 8 << grade), cores = new ItemStack(ModItems.BEAST_CORE.get(), 2 << grade);
        return switch (grade) {
            case 0 -> Cost.of(stones, cores);
            case 1 -> Cost.of(stones, cores, new ItemStack(Items.DIAMOND, 2));
            default -> Cost.of(stones, cores, new ItemStack(Items.NETHERITE_SCRAP, 2));
        };
    }

    public static void openForge(ServerPlayer p) { Dialogue.open(p, null, ModBlocks.SPIRIT_FORGE.get().getName(), forge(p)); }

    private static Page forge(ServerPlayer p) {
        Page page = Page.of("forge");
        for (WeaponItem.Kind kind : WeaponItem.Kind.COMMON) {
            ItemStack icon = new ItemStack(ModItems.WEAPONS.get(kind).get());
            page.option(icon.getHoverName(), true, icon, q -> weapon(q, kind));
        }
        ItemStack held = p.getMainHandItem();
        if (held.getItem() instanceof WeaponItem) {
            WeaponSoul soul = WeaponItem.soul(held);
            boolean last = soul.grade() == WeaponSoul.LAST_GRADE;
            Component label = last ? text("option.weapon_last") : soul.isRipe() ? text("option.upgrade", held.getHoverName()) : text("option.weapon_unripe", soul.level(), soul.highestLevel());
            page.option(label, !last && soul.isRipe(), held.copy(), Crafting::upgrade);
        }
        return page.leave();
    }

    private static Page weapon(ServerPlayer p, WeaponItem.Kind kind) {
        ItemStack icon = new ItemStack(ModItems.WEAPONS.get(kind).get());
        Cost cost = price(kind);
        return new Page(Component.empty().append(icon.getHoverName()).append("\n").append(Component.translatable(icon.getDescriptionId() + ".text")).append("\n").append(cost.text(p)))
                .option(text("option.forge"), cost.has(p), q -> {
                    if (cost.take(q)) Minigame.start(q, Minigame.Kind.TIMING, 0, icon.getHoverName(), (r, score) -> forged(r, icon.copy(), WeaponSoul.NEW, score));
                    return null;
                }).option("option.back", Crafting::forge);
    }

    private static Page upgrade(ServerPlayer p) {
        ItemStack held = p.getMainHandItem();
        if (!(held.getItem() instanceof WeaponItem)) return null;
        WeaponSoul soul = WeaponItem.soul(held);
        Cost cost = upgradePrice(soul.grade());
        return new Page(Component.empty().append(held.getHoverName()).append("\n").append(text("upgrade", new WeaponSoul(soul.grade() + 1, 0, 0).gradeName())).append("\n").append(cost.text(p)))
                .option(text("option.forge"), cost.has(p), q -> {
                    if (cost.take(q)) Minigame.start(q, Minigame.Kind.TIMING, 1 + soul.grade(), held.getHoverName(), Crafting::upgraded);
                    return null;
                }).option("option.back", Crafting::forge);
    }

    static void forged(ServerPlayer p, ItemStack weapon, WeaponSoul soul, int score) {
        Quality quality = Quality.of(score);
        if (quality == null) {
            p.sendSystemMessage(Component.translatable("message.endlessheavens.forge_failed"));
            sound(p, SoundEvents.ITEM_BREAK, 0.8F);
            return;
        }
        weapon.set(ModItems.SOUL.get(), new WeaponSoul(soul.grade(), soul.growth(), quality.ordinal() * 0.5F));
        p.sendSystemMessage(Component.translatable("message.endlessheavens.forged", weapon.getHoverName(), quality.displayName()));
        SectLogic.give(p, weapon);
        sound(p, SoundEvents.ANVIL_USE, 1.1F);
    }

    /** A failed upgrade costs the materials, never the weapon. */
    static void upgraded(ServerPlayer p, int score) {
        ItemStack held = p.getMainHandItem();
        Quality quality = Quality.of(score);
        if (quality == null || !(held.getItem() instanceof WeaponItem) || !WeaponItem.soul(held).isRipe()) {
            p.sendSystemMessage(Component.translatable("message.endlessheavens.forge_failed"));
            sound(p, SoundEvents.ITEM_BREAK, 0.8F);
            return;
        }
        held.set(ModItems.SOUL.get(), WeaponItem.soul(held).upgrade(quality.ordinal() * 0.5F));
        p.sendSystemMessage(Component.translatable("message.endlessheavens.forged", held.getHoverName(), WeaponItem.soul(held).gradeName()));
        sound(p, SoundEvents.ANVIL_USE, 0.8F);
    }
}
