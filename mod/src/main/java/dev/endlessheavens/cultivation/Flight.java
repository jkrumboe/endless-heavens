package dev.endlessheavens.cultivation;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.network.Network;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Riding a sword through the sky, from Golden Core on. Costs Qi. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Flight {
    private static final float COST_PER_TICK = 3, DARK_COST = 15, NORMAL_SPEED = 0.05F;
    private static final AttributeModifier LIFT = new AttributeModifier(EndlessHeavens.id("sword_flight"), 1, AttributeModifier.Operation.ADD_VALUE);

    private Flight() {}

    public static void toggle(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        if (c.flying) stop(p, false);
        else if (c.realm().ordinal() < Realm.GOLDEN_CORE.ordinal()) CultivationLogic.hint(p, "flight_realm");
        else if (c.qi() < 100) CultivationLogic.hint(p, "not_enough_qi");
        else if (p.isAlive() && !p.isSpectator() && !c.inTribulation()) {
            if (p.isPassenger()) CultivationLogic.standUp(p);
            c.flying = true;
            p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT).addOrUpdateTransientModifier(LIFT);
            p.getAbilities().flying = true;
            p.getAbilities().setFlyingSpeed(NORMAL_SPEED * (1.5F + 0.1F * (c.level() - 9)));
            // First up, then fly: whoever still stands on the ground stops flying at once
            p.setDeltaMovement(p.getDeltaMovement().x, 0.6, p.getDeltaMovement().z);
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
            p.onUpdateAbilities();
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_1.value(), SoundSource.PLAYERS, 0.7F, 1.3F);
            tell(p, true);
        }
    }

    static void tick(ServerPlayer p, Cultivation c) {
        if (!c.flying) return;
        if (!p.getAbilities().flying || !p.isAlive() || p.isPassenger()) stop(p, false); // landed
        else {
            float drain = dev.endlessheavens.star.StarSea.drain(p);
            c.setQi(c.qi() - (drain > 1 ? DARK_COST * drain : COST_PER_TICK)); // between the stars there is nothing to stand on
            if (c.qi() <= 0) stop(p, true);
        }
    }

    public static void stop(ServerPlayer p, boolean exhausted) {
        Cultivation c = CultivationLogic.get(p);
        if (!c.flying) return;
        c.flying = false;
        p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT).removeModifier(LIFT);
        if (!p.isCreative()) p.getAbilities().flying = false;
        p.getAbilities().setFlyingSpeed(NORMAL_SPEED);
        p.onUpdateAbilities();
        p.resetFallDistance();
        if (exhausted) {
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160));
            CultivationLogic.hint(p, "flight_exhausted");
        }
        tell(p, false);
    }

    /** Everyone nearby has to see the sword. */
    private static void tell(ServerPlayer p, boolean flying) {
        for (ServerPlayer viewer : p.serverLevel().players()) Network.send(viewer, new Network.FlightPayload(p.getId(), flying));
    }

    @SubscribeEvent
    static void onSeen(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer other && CultivationLogic.get(other).flying && event.getEntity() instanceof ServerPlayer viewer) {
            Network.send(viewer, new Network.FlightPayload(other.getId(), true));
        }
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) stop(p, false);
    }
}
