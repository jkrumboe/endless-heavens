package dev.endlessheavens.wild;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.HerbBlock;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.SectMember;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** How a beast is won, how it grows, and how it finds its way back to the person it has chosen. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Companions {
    public static final int MOST = 3, DIGEST = 600, REST = 12000, ENOUGH = 100;
    /** Who has been growled at, and when. */
    private static final Map<UUID, Long> GROWLED = new HashMap<>();

    private Companions() {}

    public static Herd herd(ServerPlayer p) { return CultivationLogic.get(p).herd; }
    private static long now(ServerPlayer p) { return p.server.overworld().getGameTime(); }
    private static void say(ServerPlayer p, ChatFormatting color, String key, Object... args) { p.sendSystemMessage(Component.translatable("message.endlessheavens." + key, args).withStyle(color)); }
    private static void hint(ServerPlayer p, String key, Object... args) { p.displayClientMessage(Component.translatable("message.endlessheavens." + key, args), true); }

    // --- Winning a beast ---

    /** A hand on a beast, with something in it or not. Returns whether that meant anything. */
    public static boolean touch(ServerPlayer p, SpiritBeast b, ItemStack held, InteractionHand hand) {
        if (b.isMaster(p)) return own(p, b, held, hand);
        if (b.master() != null) {
            if (hand == InteractionHand.MAIN_HAND) hint(p, "beast_taken");
            return hand == InteractionHand.MAIN_HAND;
        }
        boolean pill = held.is(ModItems.PILLS.get(Pill.HEALING).get());
        if (pill && b.getHealth() < b.getMaxHealth() * 0.6F) {
            held.consume(1, p);
            b.heal(b.getMaxHealth() * 0.6F);
            b.setTarget(null);
            grow(p, b, 50);
            return true;
        }
        if (b.kind().eats(held) && b.getTarget() == null) {
            if (b.isFull()) {
                hint(p, "beast_full", b.getDisplayName());
                return true;
            }
            int age = HerbBlock.age(held);
            held.consume(1, p);
            b.setFull(b.level().getGameTime() + DIGEST);
            b.heal(b.getMaxHealth() * 0.1F);
            grow(p, b, 25 + 15 * age);
            return true;
        }
        if (hand != InteractionHand.MAIN_HAND || b.trustOf(p) < ENOUGH) return false;
        offer(p, b);
        return true;
    }

    private static void grow(ServerPlayer p, SpiritBeast b, int amount) {
        b.addTrust(p, amount);
        b.playSound(SoundEvents.GENERIC_EAT, 0.8F, 1);
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.MOTE, Qi.GOLD, 0.8F), b.getX(), b.getY() + b.getBbHeight(), b.getZ(), 5 + b.trustOf(p) / 12, 0.3, 0.2, 0.3, 0.02);
        if (b.trustOf(p) >= ENOUGH) offer(p, b);
        else hint(p, "trust." + Mth.clamp(b.trustOf(p) / 34, 0, 2), b.getDisplayName());
    }

    /** Why this beast does not come along, as part of a key, or null. */
    @Nullable
    public static String problem(ServerPlayer p, SpiritBeast b) {
        int realm = Realm.of(p).ordinal();
        return realm < b.kind().pride || realm < b.getRealm().ordinal() ? "too_weak" : herd(p).all.size() >= MOST ? "too_many" : null;
    }

    private static void offer(ServerPlayer p, SpiritBeast b) {
        String problem = problem(p, b);
        if (problem != null) {
            Dialogue.open(p, b, b.getDisplayName(), Page.of("beast." + problem, b.getDisplayName(), Realm.byIndex(Math.max(b.kind().pride, b.getRealm().ordinal())).displayName(), MOST).leave());
            return;
        }
        Dialogue.open(p, b, b.getDisplayName(), Page.of("beast.offer." + b.kind().id()).option("option.beast_take", q -> {
            if (b.isAlive() && b.master() == null && problem(q, b) == null) bind(q, b);
            return null;
        }).option("option.beast_later", q -> null));
    }

    /** From now on it goes with this person. */
    public static void bind(ServerPlayer p, SpiritBeast b) {
        Herd h = herd(p);
        home(p);
        Herd.Friend f = new Herd.Friend(b.kind(), b.getRealm());
        if (b.hasCustomName()) f.name = b.getCustomName().getString();
        h.all.add(f);
        h.side = h.all.size() - 1;
        h.body = b;
        Veins.freed(p, b);
        b.setMaster(p.getUUID());
        b.setHealth(b.getMaxHealth());
        CultivationLogic.get(p).discover("companion");
        CultivationLogic.addInsight(p, 10);
        if (!p.getInventory().contains(new ItemStack(ModItems.BEAST_WHISTLE.get()))) SectLogic.give(p, new ItemStack(ModItems.BEAST_WHISTLE.get()));
        CultivationLogic.title(p, f.title(), "beast_joined");
        say(p, ChatFormatting.GOLD, "beast_bound", f.title());
        dev.endlessheavens.city.News.add(p.server, "beast_bound", p.getDisplayName(), Component.translatable("entity.endlessheavens." + f.kind.id()));
        Qi.burst(p.serverLevel(), b.getX(), b.getY(), b.getZ(), Qi.GOLD, 40, 0.12);
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.CIRCLE, Qi.GOLD, 1.6F, 40), b.getX(), b.getY() + 0.1, b.getZ(), 1, 0, 0, 0, 0);
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6F, 1.2F);
        CultivationLogic.get(p).markChanged();
    }

    /** Somebody comes too close to a nest. */
    public static void growl(ServerPlayer p, SpiritBeast b) {
        long now = b.level().getGameTime();
        if (now - GROWLED.getOrDefault(p.getUUID(), -10000L) < 900) return;
        GROWLED.put(p.getUUID(), now);
        hint(p, "territory", b.getDisplayName());
        p.serverLevel().playSound(null, b.blockPosition(), b.kind() == SpiritBeast.Kind.MARSH_SERPENT ? SoundEvents.CAT_HISS : SoundEvents.WOLF_GROWL, SoundSource.HOSTILE, 2, 0.6F);
    }

    // --- At the player's side ---

    private static boolean own(ServerPlayer p, SpiritBeast b, ItemStack held, InteractionHand hand) {
        Herd h = herd(p);
        Herd.Friend f = h.side();
        if (f == null || h.body != b) return false;
        if (held.is(Items.NAME_TAG) && held.has(DataComponents.CUSTOM_NAME)) {
            f.name = held.getHoverName().getString();
            b.setCustomName(Component.literal(f.name));
            held.consume(1, p);
            CultivationLogic.get(p).markChanged();
            return true;
        }
        if (held.is(ModItems.BEAST_CORE.get())) {
            if (f.realm.ordinal() >= Realm.of(p).ordinal() || f.isGrown()) hint(p, "beast_waits_for_you", f.title());
            else if (now(p) - f.fed < 1200) hint(p, "beast_full", f.title());
            else {
                held.consume(1, p);
                f.fed = now(p);
                b.playSound(SoundEvents.GENERIC_EAT, 1, 0.8F);
                gain(p, 25);
                hint(p, "beast_grows", f.title(), f.percent());
            }
            return true;
        }
        if (f.kind.eats(held) && b.getHealth() < b.getMaxHealth()) {
            held.consume(1, p);
            b.heal(b.getMaxHealth() * 0.25F);
            b.playSound(SoundEvents.GENERIC_EAT, 1, 1);
            Qi.send(p.serverLevel(), Qi.of(Qi.Look.MOTE, Qi.JADE, 0.8F), b.getX(), b.getY() + 0.6, b.getZ(), 8, 0.4, 0.3, 0.4, 0.02);
            return true;
        }
        if (hand != InteractionHand.MAIN_HAND) return false;
        if (b.canCarry(p) && !p.isSecondaryUseActive()) {
            b.waits = f.waits = false;
            p.startRiding(b);
            if (CultivationLogic.get(p).discover("ride")) say(p, ChatFormatting.GRAY, f.kind.flies() ? "ride_crane" : "ride");
            return true;
        }
        Dialogue.open(p, b, f.title(), page(p, f).leave());
        return true;
    }

    private static Page page(ServerPlayer p, Herd.Friend f) {
        Page page = new Page(Component.translatable("dialogue.endlessheavens.beast.page", f.title(), f.realm.displayName(), f.percent()).append("\n\n").append(Component.translatable("dialogue.endlessheavens.beast.gift." + f.kind.id())));
        if (herd(p).side() == f) {
            page.option(f.waits ? "option.beast_follow" : "option.beast_wait", q -> {
                f.waits = !f.waits;
                if (herd(q).body != null) herd(q).body.waits = f.waits;
                return null;
            });
            page.option("option.beast_home", q -> {
                home(q);
                return null;
            });
        } else page.option(Component.translatable("dialogue.endlessheavens.option.beast_call"), f.rests <= now(p), q -> {
            call(q, f);
            return null;
        });
        page.option("option.beast_free", q -> Page.of("beast.free", f.title()).option("option.beast_free_yes", x -> {
            free(x, f);
            return null;
        }).option("option.back", x -> page(x, f).leave()));
        return page;
    }

    /** What the whistle shows. */
    public static Page list(ServerPlayer p) {
        Herd h = herd(p);
        if (h.all.isEmpty()) return Page.of("beast.none").leave();
        Page page = Page.of("beast.list");
        for (Herd.Friend f : h.all) {
            long left = f.rests - now(p);
            String state = h.side() == f ? "here" : left > 0 ? "rests" : "ready";
            page.option(Component.translatable("dialogue.endlessheavens.beast.line." + state, f.title(), f.realm.displayName(), Math.max(1, left / 1000)), true, new ItemStack(ModItems.BEAST_CORE.get()), q -> page(q, f).option("option.back", Companions::list).leave());
        }
        return page.leave();
    }

    public static void call(ServerPlayer p, Herd.Friend f) {
        Herd h = herd(p);
        if (f.rests > now(p) || !h.all.contains(f)) return;
        home(p);
        h.side = h.all.indexOf(f);
        f.waits = false;
        h.waiting = 0;
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.5F, 1.4F);
        CultivationLogic.get(p).markChanged();
    }

    /** Whoever is at the player's side goes back to the wild for a while. */
    public static void home(ServerPlayer p) {
        Herd h = herd(p);
        vanish(h);
        h.side = -1;
        CultivationLogic.get(p).markChanged();
    }

    private static void free(ServerPlayer p, Herd.Friend f) {
        Herd h = herd(p);
        Herd.Friend other = h.side() == f ? null : h.side();
        if (h.side() == f) home(p);
        h.all.remove(f);
        h.side = other == null ? -1 : h.all.indexOf(other);
        say(p, ChatFormatting.GRAY, "beast_freed", f.title());
        CultivationLogic.get(p).markChanged();
    }

    private static void vanish(Herd h) {
        if (h.body == null) return;
        Herd.Friend f = h.side();
        if (f != null && h.body.isAlive()) f.health = h.body.getHealth() / h.body.getMaxHealth();
        h.body.ejectPassengers();
        if (!h.body.isRemoved()) {
            if (h.body.level() instanceof ServerLevel level) Qi.vanish(level, h.body, 16);
            h.body.discard();
        }
        h.body = null;
    }

    /** It is wounded, not lost. */
    public static void fell(SpiritBeast b) {
        if (!(b.level().getPlayerByUUID(b.master()) instanceof ServerPlayer p)) return;
        Herd h = herd(p);
        Herd.Friend f = h.side();
        if (f == null || h.body != b) return;
        f.rests = now(p) + REST;
        f.health = 1;
        h.body = null;
        h.side = -1;
        say(p, ChatFormatting.RED, "beast_fell", f.title());
        CultivationLogic.get(p).markChanged();
    }

    /** Puts the beast somewhere near its person. */
    public static void beside(ServerPlayer p, SpiritBeast b) {
        BlockPos at = SectLogic.openSpot(p.serverLevel(), p.blockPosition(), 3, p.getRandom());
        b.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        b.getNavigation().stop();
        b.setDeltaMovement(0, 0, 0);
        b.fallDistance = 0;
    }

    static void appear(ServerPlayer p, Herd h, Herd.Friend f) {
        ServerLevel level = p.serverLevel();
        SpiritBeast b = EndlessHeavens.BEASTS.get(f.kind).get().create(level);
        BlockPos at = SectLogic.openSpot(level, p.blockPosition(), 3, p.getRandom());
        b.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot(), 0);
        b.setRealm(f.realm);
        b.setMaster(p.getUUID());
        if (!f.name.isEmpty()) b.setCustomName(Component.literal(f.name));
        b.setHealth(Math.max(1, b.getMaxHealth() * f.health));
        b.waits = f.waits;
        if (!level.addFreshEntity(b)) return;
        h.body = b;
        Qi.vanish(level, b, 16);
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 9) return;
        Cultivation c = CultivationLogic.get(p);
        Herd h = c.herd;
        Herd.Friend f = h.side();
        if (f == null) return;
        if (h.body != null && (h.body.isRemoved() || h.body.level() != p.level() || !p.isAlive() || p.isSpectator())) {
            if (h.body.isRemoved()) h.body = null;
            else vanish(h);
        }
        if (h.body == null) {
            boolean room = p.isAlive() && !p.isSpectator() && !p.isPassenger() && (p.onGround() || p.isInWater()) && !dev.endlessheavens.rift.Rift.is(p.level());
            if (!room) h.waiting = 0;
            else if (++h.waiting >= 2) appear(p, h, f);
            return;
        }
        h.waiting = 0;
        SpiritBeast b = h.body;
        if (f.waits && b.distanceToSqr(p) > 90 * 90) f.waits = b.waits = false; // it has waited long enough
        LivingEntity foe = p.getLastHurtByMob() != null ? p.getLastHurtByMob() : p.getLastHurtMob();
        if (b.getTarget() == null && !b.waits && !b.isVehicle() && foe != null && foe.isAlive() && !(foe instanceof SectMember m && m.isInDuel()) && !(foe instanceof dev.endlessheavens.entity.RogueCultivator r && r.isDuel())
                && b.distanceToSqr(foe) < 400 && p.tickCount - Math.max(p.getLastHurtByMobTimestamp(), p.getLastHurtMobTimestamp()) < 200 && b.canAttack(foe)) b.setTarget(foe);
        if (b.getTarget() != null && (b.waits || b.distanceToSqr(p) > 40 * 40)) b.setTarget(null);
        if (b.getTarget() == null && b.getHealth() < b.getMaxHealth()) b.heal(b.getMaxHealth() * 0.012F);
        if (b.distanceToSqr(p) > 24 * 24) return;
        if (CultivationLogic.isMeditating(p)) gain(p, 0.1F * c.density);
        if (p.tickCount % 40 == 9) gift(p, c, b);
    }

    /** Every kind has something that it does for its person. */
    private static void gift(ServerPlayer p, Cultivation c, SpiritBeast b) {
        ServerLevel level = p.serverLevel();
        switch (b.kind()) {
            case SPIRIT_FOX -> c.setQi(c.qi() + c.maxQi() * 0.008F);
            case MIST_TIGER -> { if (p.getHealth() < p.getMaxHealth() * 0.4F) effect(p, MobEffects.DAMAGE_BOOST, 0); }
            case IRONBACK_BOAR -> { if (p.getHealth() < p.getMaxHealth() * 0.5F) effect(p, MobEffects.DAMAGE_RESISTANCE, 0); }
            case QILIN -> c.setDeviation(c.deviation() - 0.4F);
            case MIRROR_TORTOISE -> { if (p.isUnderWater()) effect(p, MobEffects.WATER_BREATHING, 0); }
            case ASTRAL_LION -> { if (!level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(14), e -> e instanceof Enemy && e.isAlive()).isEmpty()) effect(p, MobEffects.DAMAGE_BOOST, 0); }
            case CLOUD_KUN -> { if (!level.isDay() || p.getY() > 140) effect(p, MobEffects.REGENERATION, 0); if (!p.onGround() && p.fallDistance > 4 && !p.isPassenger()) effect(p, MobEffects.SLOW_FALLING, 0); }
            case CLOUD_CRANE, VOID_RAY -> { if (!p.onGround() && p.fallDistance > 4 && !p.isPassenger()) effect(p, MobEffects.SLOW_FALLING, 0); }
            case STAR_DEER -> { if (b.getTarget() == null) effect(p, MobEffects.MOVEMENT_SPEED, 0); }
            case MOON_HARE -> sniff(p, b);
            case FROST_WOLF -> level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(20), e -> e instanceof Enemy && e.isAlive()).stream().limit(6)
                    .forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, true, false)));
            case MARSH_SERPENT -> {
                p.removeEffect(MobEffects.POISON);
                p.removeEffect(MobEffects.WITHER);
            }
        }
    }
    private static void effect(ServerPlayer p, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> what, int level) { p.addEffect(new MobEffectInstance(what, 60, level, true, false, true)); }

    /** Old herbs have a smell of their own. */
    private static void sniff(ServerPlayer p, SpiritBeast b) {
        if (p.tickCount % 200 != 9 || b.waits) return;
        ServerLevel level = p.serverLevel();
        Optional<BlockPos> found = BlockPos.findClosestMatch(b.blockPosition(), 14, 5, q -> level.getBlockState(q).getBlock() instanceof HerbBlock);
        if (found.isEmpty()) return;
        BlockPos q = found.get();
        Qi.send(level, Qi.of(Qi.Look.BEAM, Qi.JADE, 5 + 3 * HerbBlock.age(level.getBlockState(q)), 60), q.getX() + 0.5, q.getY(), q.getZ() + 0.5, 1, 0, 0, 0, 0);
        if (b.distanceToSqr(p) < 100 && q.distSqr(p.blockPosition()) > 16) b.getNavigation().moveTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5, 1);
        b.playSound(SoundEvents.RABBIT_AMBIENT, 1, 1.4F);
    }

    /** Growth, up to the realm of the person. */
    public static void gain(ServerPlayer p, float amount) {
        Herd h = herd(p);
        Herd.Friend f = h.side();
        if (f == null || f.isGrown()) return;
        f.growth = Math.min(f.needed(), f.growth + amount);
        if (f.growth < f.needed() || f.realm.ordinal() >= Realm.of(p).ordinal()) return;
        f.growth = 0;
        f.realm = Realm.byIndex(f.realm.ordinal() + 1);
        if (h.body != null) {
            h.body.setRealm(f.realm);
            Qi.burst(p.serverLevel(), h.body.getX(), h.body.getY(), h.body.getZ(), Qi.GOLD, 60, 0.18);
        }
        CultivationLogic.title(p, f.realm.displayName(), "beast_rose");
        say(p, ChatFormatting.GOLD, "beast_risen", f.title(), f.realm.displayName());
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1, 0.8F);
        CultivationLogic.get(p).discover("companion_grown");
        CultivationLogic.get(p).markChanged();
    }

    // --- Fights ---

    /** Whoever sneaks holds back: the beast lies down instead of dying. */
    @SubscribeEvent(priority = EventPriority.LOW)
    static void onDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof SpiritBeast b) || !(event.getSource().getEntity() instanceof ServerPlayer p) || !p.isShiftKeyDown() || !b.canYield() || event.getNewDamage() < b.getHealth()) return;
        event.setNewDamage(Math.max(0, b.getHealth() - 1));
        b.giveIn(p);
        hint(p, "beast_yields", b.getDisplayName());
        if (b.trustOf(p) >= ENOUGH) p.server.tell(new net.minecraft.server.TickTask(p.server.getTickCount(), () -> offer(p, b)));
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof CultivatorMob) && !(event.getEntity() instanceof Enemy)) return;
        var killer = event.getSource().getEntity();
        ServerPlayer p = killer instanceof ServerPlayer q ? q : killer instanceof SpiritBeast b && b.master() != null && b.level().getPlayerByUUID(b.master()) instanceof ServerPlayer q ? q : null;
        if (p == null || event.getEntity() instanceof Player) return;
        Herd h = herd(p);
        if (h.body != null && h.body != event.getEntity() && h.body.distanceToSqr(event.getEntity()) < 32 * 32) gain(p, 4 + 9 * Realm.of(event.getEntity()).ordinal());
    }

    @SubscribeEvent
    static void onQuit(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) vanish(herd(p)); // it waits until the player is back
    }
}
