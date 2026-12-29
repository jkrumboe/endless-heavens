package dev.endlessheavens.cultivation;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.CultivatorMob;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/** Whether somebody lets everybody feel how strong they are, or nobody. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Presence {
    public enum Mode {
        PLAIN,
        /** The aura burns openly and presses on everybody weaker. */ SHOWN,
        /** Looks like somebody who has never cultivated, except to those who are stronger. */ HIDDEN;
        public static Mode byIndex(int i) { return i >= 0 && i < values().length ? values()[i] : PLAIN; }
    }

    /** The realm from which on each of them works. Before the second one Qi cannot be kept in. */
    public static final Realm SHOW = Realm.QI_AWAKENING, HIDE = Realm.QI_TRANSFORMATION;

    private Presence() {}

    /** A key was pressed: into this mode, or out of it again. */
    public static void toggle(ServerPlayer p, Mode mode) {
        Cultivation c = CultivationLogic.get(p);
        if (mode == Mode.PLAIN || p.isSpectator() || !p.isAlive()) return;
        Realm needed = mode == Mode.SHOWN ? SHOW : HIDE;
        if (!c.realm().atLeast(needed)) {
            CultivationLogic.hint(p, mode == Mode.SHOWN ? "aura_weak" : "hide_weak", needed.displayName());
            return;
        }
        if (mode == Mode.SHOWN && c.presence != mode && c.qi() < c.maxQi() * 0.1F) {
            CultivationLogic.hint(p, "not_enough_qi");
            return;
        }
        set(p, c.presence == mode ? Mode.PLAIN : mode, true);
    }

    public static void set(ServerPlayer p, Mode mode, boolean tell) {
        Cultivation c = CultivationLogic.get(p);
        if (c.presence == mode) return;
        Mode before = c.presence;
        c.presence = mode;
        c.markChanged();
        CultivationEvents.showRealm(p);
        ServerLevel level = p.serverLevel();
        int color = c.root() == SpiritRoot.NONE ? c.realm().color : c.root().color;
        if (mode == Mode.SHOWN) {
            int r = c.realm().ordinal();
            level.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2.value(), SoundSource.PLAYERS, 0.7F, 0.5F);
            Qi.send(level, Qi.of(Qi.Look.RING, color, (float) range(c.realm()), 16), p.getX(), p.getY() + 0.1, p.getZ(), 1, 0, 0, 0, 0);
            Qi.send(level, Qi.of(Qi.Look.BEAM, color, 3 + r, 16), p.getX(), p.getY(), p.getZ(), 1, 0, 0, 0, 0);
            Qi.send(level, Qi.of(Qi.Look.WISP, color, 1.4F), p.getX(), p.getY() + 0.6, p.getZ(), 24 + 6 * r, 0.4, 0.5, 0.4, 0.12);
            if (r >= 3) Qi.send(level, Qi.of(Qi.Look.CRACK, color, 1.4F + 0.4F * r, 60), p.getX(), p.getY() + 0.05, p.getZ(), 1, 0, 0, 0, 0);
        } else if (mode == Mode.HIDDEN) {
            level.playSound(null, p.blockPosition(), SoundEvents.CANDLE_EXTINGUISH, SoundSource.PLAYERS, 1, 0.6F);
            Qi.send(level, Qi.of(Qi.Look.GATHER, color, 1), p.getX(), p.getY() + 1, p.getZ(), 24, 0.1, 0.3, 0.1, 1.4);
        }
        if (tell) p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endlessheavens.presence." + (mode == Mode.PLAIN ? before == Mode.SHOWN ? "shown_off" : "hidden_off" : mode == Mode.SHOWN ? "shown" : "hidden")), true);
    }

    /** What somebody else believes. Whoever stands higher cannot be fooled. */
    static Realm seen(ServerPlayer p, Player by) {
        Cultivation c = CultivationLogic.get(p);
        return c.presence == Mode.HIDDEN && Realm.of(by).ordinal() <= c.realm().ordinal() ? Realm.BODY_TEMPERING : c.realm();
    }

    public static double range(Realm r) { return 7 + 2 * r.ordinal(); }

    /** Every tick for every player. */
    static void tick(ServerPlayer p, Cultivation c) {
        if (c.presence == Mode.HIDDEN && !c.realm().atLeast(HIDE)) set(p, Mode.PLAIN, false);
        if (c.presence != Mode.SHOWN || p.tickCount % 10 != 0) return;
        c.setQi(c.qi() - c.realm().flow() * 0.25F); // about two minutes from a full dantian
        if (c.qi() < c.maxQi() * 0.03F || !p.isAlive() || p.isSpectator()) {
            set(p, Mode.PLAIN, true);
            return;
        }
        for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range(c.realm())), e -> e != p && e.isAlive())) {
            int above = c.realm().ordinal() - Realm.of(e).ordinal();
            if (above <= 0 || !presses(p, e)) continue;
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, Math.min(above - 1, 2), true, false, true), p);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 0, true, false, true), p);
            if (above >= 2 && e instanceof Mob m && m.getTarget() == p && !m.isNoAi() && !(m instanceof CultivatorMob k && k.isBold())) {
                m.setTarget(null); // it understands whom it has in front of it
                var away = net.minecraft.world.phys.Vec3.atLowerCornerOf(m.blockPosition()).add(m.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(10));
                m.getNavigation().moveTo(away.x, away.y, away.z, 1.4);
            }
        }
    }

    /** People who mean no harm feel it, but it does not weigh on them. */
    private static boolean presses(ServerPlayer p, LivingEntity e) {
        if (e instanceof Player other) return p.server.isPvpAllowed() && !other.isCreative() && !other.isSpectator() && dev.endlessheavens.technique.Techniques.canHit(p, other);
        return e instanceof Mob m && (m.getTarget() == p || e instanceof Enemy) && dev.endlessheavens.technique.Techniques.canHit(p, e);
    }

    /** What the eyes of others make of it. */
    @SubscribeEvent
    static void onLooked(LivingEvent.LivingVisibilityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(event.getLookingEntity() instanceof LivingEntity by)) return;
        Cultivation c = CultivationLogic.get(p);
        int above = c.realm().ordinal() - Realm.of(by).ordinal();
        if (c.presence == Mode.HIDDEN) event.modifyVisibility(above >= 0 ? 0.35 : 0.7);
        else if (c.presence == Mode.SHOWN && above >= 2 && by instanceof Mob && !(by instanceof CultivatorMob k && k.isBold())) event.modifyVisibility(0.05);
    }
}
