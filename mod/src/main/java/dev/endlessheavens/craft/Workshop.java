package dev.endlessheavens.craft;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.WorkshopBlock;
import dev.endlessheavens.craft.Artisan.Order;
import dev.endlessheavens.craft.Artisan.Skill;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.world.Settlement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The server's side of the cauldron and the forge: who may make what, what comes of it, and what is learned. */
public final class Workshop {
    /** So many of a kind are made at once when the hands know the way. */
    private static final int CUSTOMERS = 6;
    /** Added to the method: the oldest herbs go into the cauldron, not the youngest. */
    public static final int OLD_HERBS = 16;
    private static final Map<ServerPlayer, Place> OPEN = new WeakHashMap<>();
    private record Place(Craft craft, BlockPos pos) {}

    private Workshop() {}

    private static Artisan artisan(Player p) { return p.getData(EndlessHeavens.CULTIVATION).artisan; }
    private static void sound(ServerPlayer p, SoundEvent sound, float pitch) { p.serverLevel().playSound(null, p.blockPosition(), sound, SoundSource.BLOCKS, 1F, pitch); }

    public static void open(ServerPlayer p, Craft craft, BlockPos pos) {
        OPEN.put(p, new Place(craft, pos));
        newOrders(p, craft);
        show(p);
    }

    /** Sends the page again with everything that has changed. */
    private static void show(ServerPlayer p) {
        Place place = OPEN.get(p);
        if (place == null) return;
        CultivationLogic.get(p).markChanged();
        Network.sync(p, CultivationLogic.get(p));
        Network.send(p, new Network.WorkshopPayload(place.craft.ordinal(), Settlement.at(p.serverLevel(), place.pos) != null));
    }

    private static boolean isThere(ServerPlayer p) {
        Place place = OPEN.get(p);
        return place != null && p.isAlive() && place.pos.distToCenterSqr(p.position()) < 64 && p.serverLevel().getBlockState(place.pos).getBlock() instanceof WorkshopBlock b && b.craft == place.craft;
    }

    // --- Making things ---

    /** The player has chosen what to make and how. */
    public static void make(ServerPlayer p, int id, int choice) {
        int how = choice & ~OLD_HERBS;
        if (!isThere(p) || Minigame.isPlaying(p) || how < 0 || how >= Method.values().length) return;
        Craft craft = OPEN.get(p).craft;
        Method method = Method.values()[how];
        Recipe r = Recipe.of(craft, id, p);
        if (r == null) return;
        String problem = r.problem(p);
        if (problem != null && !(method == Method.HIRED && problem.equals("rank"))) return;
        Artisan a = artisan(p);
        Skill skill = a.skill(craft);
        if (method == Method.DARING && skill.rank < 1 || method == Method.ROUTINE && !canDoBlindly(p, r)) return;
        if (method == Method.HIRED) {
            if (id != Recipe.UPGRADE || Settlement.at(p.serverLevel(), OPEN.get(p).pos) == null) return;
            ItemStack wage = new ItemStack(ModItems.SPIRIT_STONE.get(), r.wage(p));
            List<ItemStack> all = new ArrayList<>(r.cost(p).items());
            all.replaceAll(s -> s.is(wage.getItem()) ? s.copyWithCount(s.getCount() + wage.getCount()) : s);
            if (!new Cost(all).take(p)) return;
            done(p, r, method, 70, 0, p.getMainHandItem());
            show(p);
            return;
        }
        Cost cost = r.cost(p);
        float age = cost.take(p, (choice & OLD_HERBS) != 0);
        if (age < 0) return;
        ItemStack held = p.getMainHandItem();
        if (method == Method.ROUTINE) {
            done(p, r, method, 70, 0, held, age);
            show(p);
            return;
        }
        long seed = p.getRandom().nextLong();
        int tier = r.tier(p);
        Minigame.start(p, 80 + 10 * tier, (q, score, extra) -> {
            done(q, r, method, score, extra, held, age);
            if (isThere(q)) show(q);
        });
        Network.send(p, new Network.CraftPayload(craft.ordinal(), id, how, r.difficulty(p, method), a.bits(), seed, cost.items(), IntStream.of(r.shape(p)).boxed().toList()));
    }

    /** Well-known things need no more attention. */
    public static boolean canDoBlindly(Player p, Recipe r) { return r.id() != Recipe.UPGRADE && artisan(p).practice(r.key()) >= 2 && artisan(p).skill(r.craft()).rank >= r.tier(p); }

    /** score: 0 to 100. extra: bits 0 to 3 are noticed secrets, bit 4 says that there is more than usual, from bit 8 on ingredients that are understood. */
    public static void done(ServerPlayer p, Recipe r, Method method, int score, int extra, ItemStack held) { done(p, r, method, score, extra, held, 0); }
    /** age: how old the herbs were, 0 to 3. They forgive mistakes, and there is more in them. */
    public static void done(ServerPlayer p, Recipe r, Method method, int score, int extra, ItemStack held, float age) {
        Artisan a = artisan(p);
        Craft craft = r.craft();
        Skill skill = a.skill(craft);
        if (r.worksOnHeld() && (p.getMainHandItem() != held || !(held.getItem() instanceof WeaponItem))) return; // it was put away
        int tier = r.tier(p);
        List<ItemStack> goods = r.cost(p).items();
        if (method.isPlayed()) {
            if (craft == Craft.ALCHEMY) for (int i = 0; i < goods.size() && i < 16; i++) if ((extra >> 8 + i & 1) != 0) a.taste(goods.get(i).getItem());
            List<Secret> own = Secret.of(craft);
            for (int i = 0; i < 4; i++) if ((extra >> i & 1) != 0) discover(p, own.get(i));
        }
        Quality quality = Quality.of(Math.min(score + (method == Method.DARING ? 4 : 0) + Math.round(6 * age), Math.min(100, method.best + Math.round(5 * age))));
        if (quality == null) {
            fail(p, craft, tier, goods, method);
            return;
        }
        Component product = r.title(p);
        if (craft == Craft.ALCHEMY) {
            int n = 2 + (quality == Quality.HEAVENLY ? 1 : 0) + (method.isPlayed() && (extra >> 4 & 1) != 0 ? 1 : 0) + (method == Method.DARING ? 1 : 0) + (p.getRandom().nextInt(100) < a.thrift(craft, r.key()) ? 1 : 0);
            n += age >= 2.5F ? 2 : age >= 1 ? 1 : 0;
            if (r.pill() == Pill.NINE_TURNS || r.pill().isBath()) n = quality == Quality.HEAVENLY || age >= 2 ? 2 : 1;
            if (age >= 1) CultivationLogic.get(p).discover("old_herbs");
            ItemStack made = r.pill().stack(quality, n);
            made.set(ModItems.MAKER.get(), p.getGameProfile().getName());
            p.sendSystemMessage(Component.translatable("message.endlessheavens.pill_made", n, made.getHoverName(), quality.displayName()));
            SectLogic.give(p, made);
            sound(p, SoundEvents.BREWING_STAND_BREW, 1.2F);
        } else if (craft == Craft.ARRAYS) {
            Glyph g = r.glyph();
            if (p.getRandom().nextInt(100) < a.thrift(craft, r.key())) giveBack(p, goods, 3);
            int n = g.array != null ? 1 : 2 + (quality == Quality.HEAVENLY ? 1 : 0) + (method.isPlayed() && (extra >> 4 & 1) != 0 ? 1 : 0) + (method == Method.DARING ? 1 : 0);
            ItemStack made = quality.on(g.stack(n));
            made.set(ModItems.MAKER.get(), p.getGameProfile().getName());
            p.sendSystemMessage(Component.translatable("message.endlessheavens.pill_made", n, made.getHoverName(), quality.displayName()));
            SectLogic.give(p, made);
            sound(p, SoundEvents.ENCHANTMENT_TABLE_USE, 1.2F);
            CultivationLogic.get(p).discover("array_made");
        } else {
            if (p.getRandom().nextInt(100) < a.thrift(craft, r.key())) giveBack(p, goods, 3);
            float hand = quality.ordinal() * 0.5F + (method == Method.HIRED ? 0 : 0.1F * skill.rank);
            if (r.id() == Recipe.UPGRADE) {
                held.set(ModItems.SOUL.get(), WeaponItem.soul(held).upgrade(hand));
                p.sendSystemMessage(Component.translatable("message.endlessheavens.forged", held.getHoverName(), WeaponItem.soul(held).gradeName()));
            } else if (r.id() == Recipe.REFINE) {
                WeaponSoul soul = WeaponItem.soul(held);
                held.set(ModItems.SOUL.get(), new WeaponSoul(soul.grade(), soul.growth(), Math.max(soul.craft(), Math.min(Recipe.limit(p), soul.craft() + 0.25F * (quality.ordinal() + 1)))));
                Quality now = Quality.of(held);
                if (quality.ordinal() > now.ordinal()) Quality.values()[now.ordinal() + 1].on(held); // one step at a time
                p.sendSystemMessage(Component.translatable("message.endlessheavens.refined", held.getHoverName(), quality.displayName()));
            } else {
                ItemStack made = r.icon(p);
                made.set(ModItems.SOUL.get(), new WeaponSoul(0, a.knows(Secret.BLOOD_OATH) ? 12 : 0, hand));
                made.set(ModItems.QUALITY.get(), quality);
                made.set(ModItems.MAKER.get(), p.getGameProfile().getName());
                p.sendSystemMessage(Component.translatable("message.endlessheavens.forged", made.getHoverName(), quality.displayName()));
                SectLogic.give(p, made);
            }
            sound(p, SoundEvents.ANVIL_USE, 1.1F);
        }
        Qi.send(p.serverLevel(), Qi.of(craft == Craft.ALCHEMY ? Qi.Look.LOTUS : craft == Craft.ARRAYS ? Qi.Look.SEAL : Qi.Look.RING, quality.color, 1.4F), p.getX(), p.getY() + 0.1, p.getZ(), 1, 0, 0, 0, 0);
        if (method == Method.HIRED) return;
        if (method.isPlayed()) finds(p, craft);
        boolean first = a.made(r.key()) == 0;
        a.count(r.key());
        if (quality.ordinal() >= Quality.FINE.ordinal() && tier >= skill.rank && !skill.masterpiece && skill.rank > 0 && skill.rank < Craft.LAST_RANK) {
            skill.masterpiece = true;
            p.sendSystemMessage(Component.translatable("message.endlessheavens.masterpiece", product).withStyle(ChatFormatting.GOLD));
        }
        float worth = quality.strength * method.teaches;
        learn(p, craft, (6 + 8 * tier) * worth * (tier < skill.rank - 1 ? 0.35F : 1) * (first ? 1.5F : 1));
        // Whoever makes something also makes something of themselves.
        Cultivation c = CultivationLogic.get(p);
        CultivationLogic.addProgress(p, c.requiredProgress() * Math.min(0.12F, 0.008F * (tier + 1) * worth));
        CultivationLogic.addInsight(p, (1 + quality.ordinal()) * method.teaches);
    }

    private static void fail(ServerPlayer p, Craft craft, int tier, List<ItemStack> goods, Method method) {
        Skill skill = artisan(p).skill(craft);
        p.sendSystemMessage(Component.translatable("message.endlessheavens." + switch (craft) { case ALCHEMY -> "pill_failed"; case SMITHING -> "forge_failed"; case ARRAYS -> "array_failed"; }));
        if (craft != Craft.SMITHING) Qi.send(p.serverLevel(), Qi.of(Qi.Look.INK, Qi.INK_COLOR, 1.3F), p.getX(), p.getY() + 1, p.getZ(), 24, 0.5, 0.5, 0.5, 0.05);
        sound(p, craft == Craft.ALCHEMY ? SoundEvents.GENERIC_EXTINGUISH_FIRE : SoundEvents.ITEM_BREAK, 0.8F);
        Secret saving = switch (craft) { case ALCHEMY -> Secret.READING_ASHES; case SMITHING -> Secret.VOICE_OF_CRACKS; case ARRAYS -> Secret.BROKEN_LINES; };
        if (artisan(p).knows(saving)) giveBack(p, goods, 2);
        if (++skill.failures >= 3) discover(p, saving);
        learn(p, craft, (2 + 2 * tier) * method.teaches);
    }

    private static void giveBack(ServerPlayer p, List<ItemStack> goods, int part) {
        if (p.isCreative()) return;
        for (ItemStack s : goods) if (s.getCount() / part > 0) SectLogic.give(p, s.copyWithCount(s.getCount() / part));
        p.sendSystemMessage(Component.translatable("message.endlessheavens.left_over").withStyle(ChatFormatting.GREEN));
    }

    public static void learn(ServerPlayer p, Craft craft, float amount) {
        Skill skill = artisan(p).skill(craft);
        boolean promoted = skill.learn(amount);
        CultivationLogic.get(p).markChanged();
        if (!promoted) return;
        CultivationLogic.title(p, craft.rankName(skill.rank).copy().withColor(craft.color), "craft_rank");
        CultivationLogic.addInsight(p, 10 * skill.rank);
        CultivationLogic.get(p).saga.addRenown(2 * skill.rank);
        Qi.burst(p.serverLevel(), p.getX(), p.getY(), p.getZ(), craft.color, 40, 0.15);
        sound(p, SoundEvents.PLAYER_LEVELUP, 0.9F);
    }

    // --- Secrets ---

    /** Secrets that depend on where and when something succeeds. */
    private static void finds(ServerPlayer p, Craft craft) {
        BlockPos pos = OPEN.get(p) == null ? p.blockPosition() : OPEN.get(p).pos;
        if (craft == Craft.ALCHEMY) {
            if (p.serverLevel().isNight() && p.serverLevel().canSeeSky(pos.above())) discover(p, Secret.MOON_DEW);
            return;
        }
        if (craft == Craft.ARRAYS) {
            if (p.serverLevel().isNight() && p.serverLevel().canSeeSky(pos.above())) discover(p, Secret.STARLIGHT);
            if (dev.endlessheavens.cultivation.QiDensity.at(p.serverLevel(), pos) >= 1.8F) discover(p, Secret.DRAGON_VEIN);
            return;
        }
        if (p.serverLevel().isThundering()) discover(p, Secret.THUNDER_HAMMER);
        if (p.getHealth() < p.getMaxHealth() * 0.5F) discover(p, Secret.BLOOD_OATH);
        if (p.getInventory().contains(s -> s.getItem() instanceof WeaponItem w && w.kind.isTreasure())) discover(p, Secret.OLD_MASTERS);
    }

    public static void discover(ServerPlayer p, Secret secret) {
        if (!artisan(p).secrets().add(secret)) return;
        p.sendSystemMessage(Component.translatable("message.endlessheavens.secret", secret.displayName().copy().withStyle(ChatFormatting.GOLD), secret.effect()).withStyle(ChatFormatting.LIGHT_PURPLE));
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 0.7F);
        CultivationLogic.addInsight(p, 12);
        learn(p, secret.craft, 15);
    }

    /** Whoever sits down next to a burning cauldron hears it breathe. */
    public static void meditated(ServerPlayer p) {
        if (BlockPos.findClosestMatch(p.blockPosition(), 3, 1, q -> p.serverLevel().getBlockState(q).is(ModBlocks.ALCHEMY_CAULDRON.get())).isPresent()) discover(p, Secret.HEART_OF_THE_CAULDRON);
    }

    /** Swallowing one's own mistakes teaches more than any book. */
    static void swallowed(ServerPlayer p, ItemStack pill) {
        if (pill.get(ModItems.QUALITY.get()) == Quality.FLAWED && p.getGameProfile().getName().equals(pill.get(ModItems.MAKER.get()))) discover(p, Secret.BITTER_TONGUE);
    }

    // --- Orders ---

    /** Three people a day want something. The better the name, the more they ask for and pay. */
    private static void newOrders(ServerPlayer p, Craft craft) {
        Skill skill = artisan(p).skill(craft);
        long day = p.serverLevel().getDayTime() / 24000;
        if (skill.orderDay == day && !skill.orders.isEmpty()) return;
        skill.orderDay = day;
        skill.orders.clear();
        RandomSource random = p.getRandom();
        List<Recipe> able = Recipe.all(craft, p).stream().filter(r -> !r.worksOnHeld() && r.tier(p) <= skill.rank + (skill.rank > 0 ? 1 : 0) && r.pill() != Pill.NINE_TURNS && (r.glyph() == null || r.glyph().array != dev.endlessheavens.array.ArrayKind.VOID)).toList();
        for (int i = 0; i < 3; i++) {
            Recipe r = able.get(random.nextInt(able.size()));
            for (int tries = 0; tries < 4 && (r.tier(p) < skill.rank - 1 || holds(skill.orders, r)); tries++) r = able.get(random.nextInt(able.size()));
            int quality = Math.min(Quality.HEAVENLY.ordinal(), (random.nextInt(5) + skill.rank) / 3), count = craft == Craft.ALCHEMY || r.glyph() != null && r.glyph().array == null ? 1 + random.nextInt(3) : 1, tier = r.tier(p);
            float stones = (craft == Craft.ALCHEMY ? 1.5F + 2.5F * tier : r.glyph() != null && r.glyph().array == null ? 2.5F + 3 * tier : 10 + 6 * tier) * count * new float[] {0.8F, 1, 1.8F, 3.2F}[quality] * (1 + 0.1F * CultivationLogic.get(p).heart.badge(craft));
            skill.orders.add(new Order(r.id(), quality, count, Math.max(2, Math.round(stones)), random.nextInt(CUSTOMERS), false));
        }
    }

    private static boolean holds(List<Order> orders, Recipe r) { return orders.stream().anyMatch(o -> o.recipe() == r.id()); }

    /** Only what the player made with their own hands counts. */
    public static boolean fits(Player p, Craft craft, Order o, ItemStack s) {
        Recipe r = new Recipe(craft, o.recipe());
        return s.is(r.icon(p).getItem()) && s.getOrDefault(ModItems.QUALITY.get(), Quality.COMMON).ordinal() >= o.quality() && p.getGameProfile().getName().equals(s.get(ModItems.MAKER.get()));
    }

    public static int ready(Player p, Craft craft, Order o) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (fits(p, craft, o, s)) n += s.getCount();
        return n;
    }

    public static void deliver(ServerPlayer p, int index) {
        if (!isThere(p)) return;
        Craft craft = OPEN.get(p).craft;
        Skill skill = artisan(p).skill(craft);
        if (index < 0 || index >= skill.orders.size()) return;
        Order o = skill.orders.get(index);
        if (o.done() || ready(p, craft, o) < o.count()) return;
        int left = o.count();
        for (int better = o.quality(); better < 4; better++) for (ItemStack s : p.getInventory().items) { // the plainest first
            if (left <= 0 || !fits(p, craft, o, s) || s.getOrDefault(ModItems.QUALITY.get(), Quality.COMMON).ordinal() != better) continue;
            int part = Math.min(left, s.getCount());
            s.shrink(part);
            left -= part;
        }
        skill.orders.set(index, o.finished());
        dev.endlessheavens.item.Purse.give(p, o.stones());
        CultivationLogic.get(p).saga.addRenown(1);
        learn(p, craft, 5 + 4 * new Recipe(craft, o.recipe()).tier(p) + 3 * o.quality());
        sound(p, SoundEvents.VILLAGER_YES, 1);
        show(p);
    }
}
