package dev.endlessheavens.city;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.array.ArrayBlock;
import dev.endlessheavens.array.ArrayEntity;
import dev.endlessheavens.array.ArrayKind;
import dev.endlessheavens.block.FurnitureBlocks;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.TreasureChestBlock;
import dev.endlessheavens.city.HouseEntity.Upgrade;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.story.Saga.Spot;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Buying a house in a city, and what can be done with it. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Houses {
    private static final int[] PRICES = {60, 180, 600}, RENT = {2, 5, 12};
    /** What people have to think of someone before they want them as a neighbour. */
    private static final int[] STANDING = {1, 2, 3};
    private static final int RENT_DAYS = 7;

    private Houses() {}

    private static CityLife life(ServerPlayer p) { return CultivationLogic.get(p).city; }
    private static Component text(String key, Object... args) { return Component.translatable("house.endlessheavens." + key, args); }

    /** Somebody reads the plaque, or talks to the housekeeper. */
    public static void open(ServerPlayer p, HouseEntity e, @Nullable Citizen keeper) { Dialogue.open(p, keeper, keeper == null ? e.displayName() : keeper.getName(), page(p, e)); }

    public static Page page(ServerPlayer p, HouseEntity e) {
        if (e.isRemoved()) return Page.of("actor.other").leave();
        if (e.owner == null) return offer(p, e);
        if (!e.owner.equals(p.getUUID())) return new Page(text("others", e.ownerName)).leave();
        return own(p, e);
    }

    // --- Buying ---

    private static Spot spot(ServerPlayer p, HouseEntity e) {
        Spot s = e.spot();
        return s == Spot.NOWHERE ? CityLogic.here(p) : s;
    }

    private static Page offer(ServerPlayer p, HouseEntity e) {
        Spot spot = spot(p, e);
        int price = PRICES[e.tier], needs = STANDING[e.tier];
        boolean welcome = spot == Spot.NOWHERE || CityLogic.tier(p, spot) >= needs;
        Page page = new Page(Component.empty().append(text(e.tier + ".text")).append("\n\n").append(text("offer", price, CityLogic.tierName(needs), CityLogic.tierName(CityLogic.tier(p, spot)))));
        page.option(text(welcome ? "buy" : "buy_unknown", price), welcome && Purse.count(p) >= price, new ItemStack(ModBlocks.HOUSE_PLAQUE.get()), q -> buy(q, e));
        return page.leave();
    }

    @Nullable
    public static Page buy(ServerPlayer p, HouseEntity e) {
        Spot spot = spot(p, e);
        if (e.owner != null || e.isRemoved() || spot != Spot.NOWHERE && CityLogic.tier(p, spot) < STANDING[e.tier] || !Purse.take(p, PRICES[e.tier])) return null;
        e.owner = p.getUUID();
        e.ownerName = p.getGameProfile().getName();
        e.rentDay = e.gardenDay = CityLogic.day(p);
        changed(e, true);
        life(p).houses.add(new CityLife.House(e.getBlockPos(), p.level().dimension().location().toString(), spot.name(), e.tier));
        CultivationLogic.get(p).discover("own_house");
        CultivationLogic.get(p).markChanged();
        CityLogic.addRepute(p, spot, 5);
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1);
        return new Page(text("bought")).option("option.back", q -> page(q, e)).leave();
    }

    private static void changed(HouseEntity e, boolean sold) {
        e.setChanged();
        e.getLevel().setBlock(e.getBlockPos(), e.getBlockState().setValue(HousePlaque.SOLD, sold), Block.UPDATE_ALL);
    }

    // --- Owning ---

    private static int rent(ServerPlayer p, HouseEntity e) { return e.upgrades.contains(Upgrade.LODGERS) ? RENT[e.tier] * (int) Math.clamp(CityLogic.day(p) - e.rentDay, 0, RENT_DAYS) : 0; }

    private static Page own(ServerPlayer p, HouseEntity e) {
        int rent = rent(p, e);
        Page page = new Page(text("own", p.getDisplayName()));
        if (e.upgrades.contains(Upgrade.KEEPER)) page.option(text("meal"), e.mealDay != CityLogic.day(p), new ItemStack(Items.COOKED_CHICKEN), q -> meal(q, e));
        if (e.upgrades.contains(Upgrade.LODGERS)) page.option(text("rent", rent), rent > 0, new ItemStack(Purse.stone(0)), q -> {
            int now = rent(q, e);
            e.rentDay = CityLogic.day(q);
            e.setChanged();
            if (now > 0) Purse.give(q, now);
            q.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1);
            return page(q, e);
        });
        if (e.upgrades.contains(Upgrade.GARDEN)) page.option(text("tend"), e.gardenDay < CityLogic.day(p), new ItemStack(ModBlocks.HERBS.get(0).get()), q -> {
            if (e.gardenDay >= CityLogic.day(q)) return null;
            plant(q.serverLevel(), e);
            return new Page(text("tended")).option("option.back", x -> page(x, e)).leave();
        });
        if (e.upgrades.size() < Upgrade.values().length) page.option(text("improve"), true, q -> improve(q, e));
        return page.option(text("sleep"), true, q -> {
            BlockPos bed = e.slot(Upgrade.KEEPER);
            q.setRespawnPosition(q.level().dimension(), bed, q.getYRot(), true, false);
            return new Page(text("slept")).option("option.back", x -> page(x, e)).leave();
        }).option(text("sell", PRICES[e.tier] * 7 / 10), true, q -> new Page(text("sell_sure")).option(text("sell_yes"), true, x -> sell(x, e)).option("option.back", x -> page(x, e))).leave();
    }

    @Nullable
    private static Page meal(ServerPlayer p, HouseEntity e) {
        if (e.mealDay == CityLogic.day(p)) return null;
        e.mealDay = CityLogic.day(p);
        e.setChanged();
        p.getFoodData().eat(20, 1);
        p.heal(p.getMaxHealth());
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600));
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 24000, e.tier));
        CultivationLogic.addInsight(p, 2 + e.tier);
        p.playNotifySound(SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.4F, 1);
        return new Page(text("meal." + p.getRandom().nextInt(3))).leave();
    }

    private static Page improve(ServerPlayer p, HouseEntity e) {
        Page page = new Page(text("improve.text"));
        for (Upgrade u : Upgrade.values()) {
            if (e.upgrades.contains(u)) continue;
            int price = u.price(e.tier);
            page.option(Component.empty().append(Component.translatable(u.key())).append(Component.translatable("job.endlessheavens.pays", price)), Purse.count(p) >= price, new ItemStack(icon(u)), q -> {
                if (e.upgrades.contains(u) || !e.getBlockPos().closerToCenterThan(q.position(), 40) || !Purse.take(q, price)) return null;
                build(q, e, u);
                return new Page(Component.translatable(u.key() + ".done")).option("option.back", x -> page(x, e)).leave();
            });
        }
        return page.option("option.back", q -> page(q, e));
    }

    private static net.minecraft.world.level.ItemLike icon(Upgrade u) {
        return switch (u) {
            case GARDEN -> ModBlocks.HERBS.get(1).get();
            case STRONGROOM -> chest(1);
            case WORKSHOP -> ModBlocks.ALCHEMY_CAULDRON.get();
            case GATHERING -> ModItems.ARRAYS.get(ArrayKind.GATHERING).get();
            case KEEPER -> Items.COOKED_CHICKEN;
            case LODGERS -> Purse.stone(0);
        };
    }
    private static Block chest(int tier) { return FurnitureBlocks.CHESTS.get(tier + 1).get(); }

    public static void build(ServerPlayer p, HouseEntity e, Upgrade u) {
        ServerLevel level = p.serverLevel();
        Direction out = e.getBlockState().getValue(HousePlaque.FACING);
        e.upgrades.add(u);
        switch (u) {
            case GARDEN -> plant(level, e);
            case STRONGROOM -> {
                BlockPos at = e.slot(u);
                level.setBlockAndUpdate(at, chest(e.tier).defaultBlockState().setValue(TreasureChestBlock.FACING, out));
                if (level.getBlockEntity(at) instanceof TreasureChestBlock.Entity c) c.seal(e.tier + 1, p.getUUID());
            }
            case WORKSHOP -> {
                for (Block b : new Block[] {ModBlocks.ALCHEMY_CAULDRON.get(), ModBlocks.SPIRIT_FORGE.get(), ModBlocks.ARRAY_TABLE.get()}) level.setBlockAndUpdate(e.slot(u), facing(b.defaultBlockState(), out));
            }
            case GATHERING -> {
                BlockPos at = e.slot(u);
                level.setBlockAndUpdate(at, ModBlocks.ARRAY.get().defaultBlockState().setValue(ArrayBlock.KIND, ArrayKind.GATHERING));
                if (level.getBlockEntity(at) instanceof ArrayEntity a) {
                    a.lay((e.tier == 2 ? Quality.HEAVENLY : Quality.FINE).on(ArrayKind.GATHERING.stack()), p);
                    a.fill(24 + 20 * e.tier);
                }
            }
            case LODGERS -> e.rentDay = CityLogic.day(p);
            case KEEPER -> { }
        }
        e.setChanged();
        level.playSound(null, p.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6F, 1.2F);
    }

    private static BlockState facing(BlockState s, Direction d) {
        return s.hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) ? s.setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, d) : s;
    }

    /** A bed of herbs, a little larger in a larger house. What is still there stays. */
    private static void plant(ServerLevel level, HouseEntity e) {
        e.gardenDay = level.getServer().overworld().getDayTime() / 24000;
        BlockPos middle = null;
        int left = 4 + 2 * e.tier;
        for (int i = 0; i < 9 && left > 0; i++) {
            if (middle == null) middle = e.gardenAt == null ? e.slot(Upgrade.GARDEN) : e.gardenAt;
            BlockPos at = middle.offset(i % 3 - 1, 0, i / 3 - 1);
            if (!e.contains(at) || !level.getBlockState(at).canBeReplaced() || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) continue;
            level.setBlockAndUpdate(at.below(), Blocks.GRASS_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(at, ModBlocks.HERBS.get(level.random.nextInt(ModBlocks.HERBS.size())).get().defaultBlockState());
            left--;
        }
        e.gardenAt = middle;
        e.setChanged();
    }

    @Nullable
    private static Page sell(ServerPlayer p, HouseEntity e) {
        if (!p.getUUID().equals(e.owner)) return null;
        e.owner = null;
        e.ownerName = "";
        e.dismissKeeper();
        e.upgrades.clear();
        for (BlockPos at : BlockPos.betweenClosed(e.getBlockPos().offset(-34, -4, -34), e.getBlockPos().offset(34, 12, 34)))
            if (e.contains(at) && p.level().getBlockEntity(at) instanceof TreasureChestBlock.Entity c && c.isSealedBy(p)) c.setSeal(0);
        changed(e, false);
        life(p).houses.removeIf(h -> h.pos().equals(e.getBlockPos()) && h.world().equals(p.level().dimension().location().toString()));
        CultivationLogic.get(p).markChanged();
        Purse.give(p, PRICES[e.tier] * 7 / 10);
        return new Page(text("sold")).leave();
    }

    // --- Nobody else has any business here ---

    private static boolean isIntruder(Player p, BlockPos pos) {
        if (p.isCreative() || p.level().isClientSide) return false;
        HouseEntity e = HouseEntity.owned(p.level(), pos);
        if (e == null || p.getUUID().equals(e.owner)) return false;
        p.displayClientMessage(text("others", e.ownerName), true);
        return true;
    }

    @SubscribeEvent
    static void onBreak(BlockEvent.BreakEvent event) { if (isIntruder(event.getPlayer(), event.getPos())) event.setCanceled(true); }
    @SubscribeEvent
    static void onPlace(BlockEvent.EntityPlaceEvent event) { if (event.getEntity() instanceof Player p && isIntruder(p, event.getPos())) event.setCanceled(true); }
    /** Doors stay open to guests, chests do not. */
    @SubscribeEvent
    static void onUse(PlayerInteractEvent.RightClickBlock event) {
        var at = event.getLevel().getBlockEntity(event.getPos());
        if (at instanceof net.minecraft.world.Container && isIntruder(event.getEntity(), event.getPos())) event.setUseBlock(TriState.FALSE);
    }
}
