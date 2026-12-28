package dev.endlessheavens.heart;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.road.Travellers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** What people do is remembered here, the good and the bad. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Hearts {
    private Hearts() {}

    public static Heart of(ServerPlayer p) { return CultivationLogic.get(p).heart; }

    /** Once a second for everybody. */
    public static void second(ServerPlayer p, Cultivation c) {
        Heart h = c.heart;
        boolean sits = CultivationLogic.isMeditating(p);
        if (p.position().distanceToSqr(h.stood) > 0.1) h.stillSince = p.serverLevel().getGameTime();
        h.stood = p.position();
        Masters.second(p, c, sits);
        Intents.second(p, c, sits);
    }

    /** Somebody was helped. */
    public static void deed(ServerPlayer p) {
        Heart h = of(p);
        h.deeds++;
        Masters.deed(p, h);
        CultivationLogic.get(p).markChanged();
    }

    /** A promise was not kept. */
    public static void broke(ServerPlayer p) {
        Heart h = of(p);
        h.broken++;
        Masters.trust(p, h, -5);
        CultivationLogic.get(p).markChanged();
    }

    /** Somebody died who had done nothing. */
    public static void blood(ServerPlayer p) {
        Heart h = of(p);
        h.blood++;
        Masters.trust(p, h, -35); // enough for anybody who does not know them well yet
        CultivationLogic.get(p).markChanged();
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof ServerPlayer p) Masters.fell(p, of(p));
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || p == victim) return;
        Masters.killed(p, of(p));
        if (!p.isCreative() && (victim instanceof Citizen || victim.getTags().contains(Travellers.INNOCENT))) blood(p);
    }

    @SubscribeEvent
    static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) Masters.leave(p, of(p));
    }
}
