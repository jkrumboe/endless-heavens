package dev.endlessheavens.technique;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Guarding, parrying, dodging and the light-body skill. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Combat {
    /** Raising the guard this many ticks before a hit is a perfect parry. */
    public static final int PARRY_WINDOW = 7;
    /** Game time until which someone cannot be hit. */
    private static final Map<LivingEntity, Long> DODGING = new WeakHashMap<>();
    private static final AttributeModifier GUARD_SLOW = new AttributeModifier(EndlessHeavens.id("guard"), -0.55, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    private Combat() {}

    public static void startDodge(LivingEntity entity, int ticks) { DODGING.put(entity, entity.level().getGameTime() + ticks); }

    public static void setGuard(ServerPlayer player, boolean up) {
        Cultivation c = CultivationLogic.get(player);
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (up && player.isAlive() && !CultivationLogic.isMeditating(player)) {
            // Tapping the key quickly must not give endless parries.
            boolean tooSoon = player.level().getGameTime() - c.guardEnded < 12;
            c.guardStarted = player.level().getGameTime() - (tooSoon ? PARRY_WINDOW + 1 : 0);
            c.guarding = true;
            speed.addOrUpdateTransientModifier(GUARD_SLOW);
        } else if (c.guarding) {
            c.guarding = false;
            c.guardEnded = player.level().getGameTime();
            speed.removeModifier(GUARD_SLOW);
        }
        c.markChanged();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (!(target.level() instanceof ServerLevel level) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (source.getEntity() == null) return;
        if (DODGING.getOrDefault(target, 0L) >= level.getGameTime()) {
            event.setCanceled(true);
            Qi.vanish(level, target, 6);
            return;
        }
        if (!(target instanceof ServerPlayer player)) return;
        Cultivation c = CultivationLogic.get(player);
        if (!c.guarding || !facing(player, source)) return;

        boolean parry = level.getGameTime() - c.guardStarted <= PARRY_WINDOW;
        LivingEntity attacker = source.getEntity() instanceof LivingEntity e ? e : null;
        int above = attacker == null ? 0 : Math.max(0, Realm.of(attacker).ordinal() - c.realm().ordinal());
        Vec3 front = player.getEyePosition().add(player.getLookAngle().scale(0.8));
        if (parry) {
            Qi.send(level, Qi.of(Qi.Look.FLARE, Qi.GOLD, 1.3F), front.x, front.y, front.z, 1, 0, 0, 0, 0);
            Qi.send(level, Qi.of(Qi.Look.METAL, Qi.GOLD, 1.2F), front.x, front.y, front.z, 14, 0.1, 0.1, 0.1, 0.18);
            level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_PLACE, player.getSoundSource(), 0.7F, 1.9F);
            c.setQi(c.qi() + 15 * c.realm().worth());
            CultivationLogic.addInsight(player, 0.5F + above);
            dev.endlessheavens.heart.Intents.parried(player);
            if (attacker != null) dev.endlessheavens.heart.Masters.parried(player);
            if (attacker != null && source.isDirect()) {
                attacker.knockback(0.8, player.getX() - attacker.getX(), player.getZ() - attacker.getZ());
                attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4), player);
                attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1), player);
            }
            if (above == 0) event.setCanceled(true);
            else event.setAmount(event.getAmount() * (above == 1 ? 0.3F : 0.6F)); // skill only goes so far
            return;
        }
        // The Qi of stronger people is heavier, that of weaker ones hardly to be felt
        float cost = Math.min(event.getAmount() * 1.5F * (attacker == null ? 1 : Realm.of(attacker).worth()), c.maxQi() * 0.3F);
        if (c.qi() < cost) {
            setGuard(player, false);
            CultivationLogic.hint(player, "guard_broken");
            return;
        }
        c.setQi(c.qi() - cost);
        event.setAmount(event.getAmount() * 0.45F);
        level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK, player.getSoundSource(), 0.8F, 1.2F);
    }

    private static boolean facing(LivingEntity target, DamageSource source) {
        Vec3 from = source.getSourcePosition();
        if (from == null) return false;
        Vec3 to = from.subtract(target.position()).multiply(1, 0, 1);
        return to.lengthSqr() < 0.01 || to.normalize().dot(target.getLookAngle().multiply(1, 0, 1).normalize()) > 0.2;
    }

    // --- Light-body skill, from Qi Transformation on ---

    public static boolean hasLightBody(Player player) {
        return player.getData(EndlessHeavens.CULTIVATION).realm().ordinal() >= Realm.QI_TRANSFORMATION.ordinal()
                && !player.isSpectator() && !player.isPassenger() && !player.getAbilities().flying;
    }

    /** Fights should stay fights: whoever is hit is not thrown out of reach each time. */
    @SubscribeEvent
    static void onKnockBack(net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent event) {
        LivingEntity hit = event.getEntity(), by = hit.getLastHurtByMob();
        if (!Techniques.striking && !isOurs(hit) && (by == null || !isOurs(by) && !isOurs(by.getMainHandItem().getItem()))) return; // two that have nothing to do with this mod
        event.setStrength(event.getStrength() * dev.endlessheavens.Config.KNOCKBACK.get().floatValue() * (Techniques.striking ? 0.3F : 1));
    }
    private static boolean isOurs(LivingEntity e) { return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals(EndlessHeavens.MODID); }
    private static boolean isOurs(net.minecraft.world.item.Item i) { return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(EndlessHeavens.MODID); }

    @SubscribeEvent
    static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && hasLightBody(player)) event.setDamageMultiplier(0);
    }

    /** Runs on both sides: the client moves its own player, the server only resets the fall. */
    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        Cultivation c = player.getData(EndlessHeavens.CULTIVATION);
        if (!player.isSprinting() || player.isShiftKeyDown() || !hasLightBody(player)) {
            if (player.onGround()) c.wallRunTicks = 0;
            return;
        }
        Vec3 v = player.getDeltaMovement();
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() - 0.05, player.getZ());
        if (player.level().getFluidState(feet).is(FluidTags.WATER) && !player.isEyeInFluid(FluidTags.WATER) && v.y <= 0.1
                && player.level().getBlockState(feet.above()).isAir()) {
            double surface = feet.getY() + player.level().getFluidState(feet).getHeight(player.level(), feet);
            if (player.getY() < surface + 0.1) {
                player.setPos(player.getX(), Math.max(player.getY(), surface), player.getZ());
                player.setDeltaMovement(v.x, 0, v.z);
                player.setOnGround(true);
                player.resetFallDistance();
                if (player.level().isClientSide) {
                    if (player.tickCount % 4 == 0) player.level().addParticle(Qi.of(Qi.Look.RING, 0xBFE6FF, 0.9F), player.getX(), surface + 0.04, player.getZ(), 0, 0, 0);
                    player.level().addParticle(Qi.of(Qi.Look.DROP, 0xBFE6FF, 0.8F), player.getX(), surface + 0.1, player.getZ(), 0, 0.08, 0);
                }
            }
        } else if (player.horizontalCollision && !player.onGround() && c.wallRunTicks < 45) {
            c.wallRunTicks++;
            player.setDeltaMovement(v.x, 0.28, v.z);
            player.resetFallDistance();
        } else if (player.onGround()) {
            c.wallRunTicks = 0;
        }
    }

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) { Techniques.tickOngoing(); }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        Techniques.clearOngoing();
        DODGING.clear();
    }
}
