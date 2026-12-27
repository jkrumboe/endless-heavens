package dev.endlessheavens.technique;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Stat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/** A blast of Qi from the palm that hits everything in a short cone. Players and cultivator enemies share it. */
public final class QiPalm {
    public static final float COST = 25F;
    public static final double RANGE = 5.0;
    private static final int COOLDOWN = 30;
    private static final double CONE_COS = Math.cos(Math.toRadians(35));

    private QiPalm() {}

    public static void tryUse(ServerPlayer player) {
        Cultivation c = CultivationLogic.get(player);
        if (!player.isAlive() || player.isSpectator() || CultivationLogic.isMeditating(player) || c.techniqueCooldown > 0) return;
        if (c.qi() < COST) {
            player.displayClientMessage(Component.translatable("message.endlessheavens.not_enough_qi"), true);
            return;
        }
        c.setQi(c.qi() - COST);
        c.techniqueCooldown = (int) (COOLDOWN * (1 - c.stat(Stat.COOLDOWN)));
        strike(player, (float) ((5 + 1.5 * c.level()) * (1 + c.stat(Stat.TECHNIQUE_DAMAGE) + c.foundationBonus())));
    }

    public static void strike(LivingEntity user, float damage) {
        ServerLevel level = (ServerLevel) user.level();
        Vec3 look = user.getLookAngle();
        Vec3 origin = user.getEyePosition().subtract(0, 0.3, 0);
        user.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, user.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, user.getSoundSource(), 1F, 0.6F);
        for (double d = 1; d <= RANGE; d += 0.5) {
            Vec3 p = origin.add(look.scale(d));
            double spread = d * 0.15;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 5, spread, spread, spread, 0.01);
        }

        DamageSource source = user instanceof ServerPlayer player
                ? level.damageSources().playerAttack(player) : level.damageSources().mobAttack(user);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, user.getBoundingBox().inflate(RANGE),
                t -> canHit(user, t))) {
            Vec3 toTarget = target.getBoundingBox().getCenter().subtract(origin);
            boolean inCone = toTarget.lengthSqr() < 1.5 || toTarget.normalize().dot(look) >= CONE_COS;
            if (toTarget.length() > RANGE + target.getBbWidth() / 2 || !inCone || !user.hasLineOfSight(target)) continue;
            if (target.hurt(source, damage)) {
                target.knockback(1.2, -look.x, -look.z);
            }
        }
    }

    private static boolean canHit(LivingEntity user, LivingEntity target) {
        if (target == user || !target.isAlive() || target.isSpectator() || target instanceof ArmorStand) return false;
        if (user instanceof Mob mob) return target == mob.getTarget();
        if (target instanceof OwnableEntity pet && user.getUUID().equals(pet.getOwnerUUID())) return false;
        return !user.isAlliedTo(target);
    }
}
