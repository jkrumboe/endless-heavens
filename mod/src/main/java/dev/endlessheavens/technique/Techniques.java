package dev.endlessheavens.technique;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.cultivation.Stat;
import dev.endlessheavens.entity.QiProjectile;
import dev.endlessheavens.entity.Disciple;
import dev.endlessheavens.entity.SectMember;
import dev.endlessheavens.own.OwnSects;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;

/** Casting techniques. Players and enemies share the same effects. */
public final class Techniques {
    private static final double CONE_COS = Math.cos(Math.toRadians(35));
    /** Techniques that go on for a while. Only touched on the server thread. */
    private static final List<Ongoing> ONGOING = new ArrayList<>();

    private Techniques() {}

    /** Everything an effect needs to know about who is casting it. */
    public record Cast(LivingEntity user, Technique technique, float damage, SpiritRoot element, int mastery) {
        ServerLevel level() { return (ServerLevel) user.level(); }
    }

    private static class Ongoing {
        final Cast cast;
        final Vec3 place; // null for effects that follow their user
        int ticks;
        Ongoing(Cast cast, int ticks, Vec3 place) { this.cast = cast; this.ticks = ticks; this.place = place; }
    }

    // --- Players ---

    public static void use(ServerPlayer player, int slot) {
        if (slot < 0 || slot >= Technique.SLOTS) return;
        Cultivation c = CultivationLogic.get(player);
        Technique t = c.slot(slot);
        if (t == null || !player.isAlive() || player.isSpectator() || CultivationLogic.isMeditating(player) || c.cooldown(t) > 0) return;
        if (c.realm().ordinal() < t.realm().ordinal()) {
            CultivationLogic.hint(player, "technique_realm");
            return;
        }
        if (c.qi() < t.cost) {
            CultivationLogic.hint(player, "not_enough_qi");
            return;
        }
        c.setQi(c.qi() - t.cost);
        c.setCooldown(t, (int) (t.cooldown * (1 - Math.min(0.6, c.stat(Stat.COOLDOWN)))));
        int hits = cast(new Cast(player, t, (float) (playerDamage(c, t) * (1 + WeaponItem.techniqueBonus(player.getMainHandItem()))), c.root(), Technique.masteryLevel(c.mastery(t))));
        if (hits > 0 || t.damage == 0) gainMastery(player, t, t.damage == 0 ? 0.7F : 1);
    }

    public static float playerDamage(Cultivation c, Technique t) {
        double mastery = 1 + 0.2 * Technique.masteryLevel(c.mastery(t));
        return (float) (t.damage * (1 + 0.28 * c.level()) * mastery * (1 + c.stat(Stat.TECHNIQUE_DAMAGE) + c.foundationBonus()));
    }

    static void gainMastery(ServerPlayer player, Technique t, float amount) {
        Cultivation c = CultivationLogic.get(player);
        int before = Technique.masteryLevel(c.mastery(t));
        c.addMastery(t, amount * (float) (1 + c.stat(Stat.INSIGHT_GAIN)));
        int after = Technique.masteryLevel(c.mastery(t));
        if (after > before) {
            player.sendSystemMessage(Component.translatable("message.endlessheavens.mastery", t.displayName(),
                    Component.translatable("mastery.endlessheavens." + after)));
            CultivationLogic.addInsight(player, 5 * after);
        }
    }

    /** Learns a technique and puts it into a free slot. */
    public static boolean learn(ServerPlayer player, Technique t) {
        Cultivation c = CultivationLogic.get(player);
        if (c.knows(t)) {
            CultivationLogic.hint(player, "technique_known");
            return false;
        }
        if (t.isFused()) {
            CultivationLogic.hint(player, "technique_fused");
            return false;
        }
        if (c.realm().ordinal() < t.realm().ordinal()) {
            CultivationLogic.hint(player, "technique_realm");
            return false;
        }
        c.learn(t);
        player.sendSystemMessage(Component.translatable("message.endlessheavens.technique_learned", t.displayName()));
        return true;
    }

    // --- Effects ---

    /** Returns how many targets were hit at once. Projectiles count when they are thrown. */
    public static int cast(Cast cast) {
        LivingEntity user = cast.user;
        ServerLevel level = cast.level();
        Vec3 look = user.getLookAngle();
        boolean master = cast.mastery == Technique.MAX_MASTERY;
        user.swing(InteractionHand.MAIN_HAND, true);
        switch (cast.technique) {
            case QI_PALM -> {
                double range = master ? 8 : 5;
                Vec3 origin = user.getEyePosition().subtract(0, 0.3, 0);
                sound(user, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F);
                for (double d = 1; d <= range; d += 0.5) {
                    Vec3 p = origin.add(look.scale(d));
                    level.sendParticles(aura(cast.element), p.x, p.y, p.z, 5, d * 0.15, d * 0.15, d * 0.15, 0.01);
                }
                return strike(cast, range, t -> inCone(user, t, look), 1.2, 0);
            }
            case FLASH_STEP -> {
                Vec3 direction = user.getDeltaMovement().multiply(1, 0, 1);
                if (user instanceof ServerPlayer p) direction = p.getKnownMovement().multiply(1, 0, 1); // where they are walking
                direction = direction.lengthSqr() < 0.002 ? look.multiply(1, 0, 1) : direction;
                direction = direction.normalize();
                level.sendParticles(ParticleTypes.CLOUD, user.getX(), user.getY() + 0.8, user.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
                user.setDeltaMovement(direction.scale(master ? 2.1 : 1.6).add(0, user.onGround() ? 0.22 : 0.1, 0));
                user.hurtMarked = true;
                sound(user, SoundEvents.ENDER_DRAGON_FLAP, 1.7F);
                Combat.startDodge(user, 6 + 2 * cast.mastery);
                return 0;
            }
            case SWORD_WAVE -> {
                sound(user, SoundEvents.TRIDENT_THROW.value(), 1.3F);
                int waves = master ? 3 : 1;
                for (int i = 0; i < waves; i++) shoot(cast, look.yRot((float) Math.toRadians((i - waves / 2) * 14)), 1.5, QiProjectile.WAVE, 4);
                return waves;
            }
            case IRON_BODY -> {
                int seconds = 8 + 2 * cast.mastery;
                user.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, seconds * 20, master ? 2 : 1, false, false, true));
                user.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, seconds * 20, cast.mastery, false, false, true));
                sound(user, SoundEvents.ANVIL_LAND, 0.6F);
                level.sendParticles(ParticleTypes.WAX_ON, user.getX(), user.getY() + 1, user.getZ(), 30, 0.4, 0.7, 0.4, 0.1);
                return 0;
            }
            case DRAGON_UPPERCUT -> {
                sound(user, SoundEvents.ENDER_DRAGON_GROWL, 1.8F);
                for (int i = 0; i < 40; i++) {
                    double angle = i * 0.5, r = 0.4 + i * 0.03;
                    level.sendParticles(aura(cast.element), user.getX() + look.x + Math.cos(angle) * r, user.getY() + i * 0.1,
                            user.getZ() + look.z + Math.sin(angle) * r, 1, 0, 0, 0, 0);
                }
                int hits = strike(cast, 3.5, t -> inCone(user, t, look) || user.distanceTo(t) < 1.8, 0.2, master ? 1.2 : 0.85);
                if (user instanceof ServerPlayer) {
                    user.setDeltaMovement(user.getDeltaMovement().add(look.x * 0.2, 0.7, look.z * 0.2));
                    user.hurtMarked = true;
                    user.resetFallDistance();
                    user.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 25, 0, false, false, false));
                }
                return hits;
            }
            case NEEDLE_RAIN -> {
                sound(user, SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.8F);
                int needles = 8 + 2 * cast.mastery + (master ? 6 : 0);
                for (int i = 0; i < needles; i++) {
                    Vec3 dir = look.add(user.getRandom().nextGaussian() * 0.09, user.getRandom().nextGaussian() * 0.06, user.getRandom().nextGaussian() * 0.09);
                    shoot(cast, dir.normalize(), 1.9 + user.getRandom().nextDouble() * 0.5, QiProjectile.NEEDLE, 1);
                }
                return 1;
            }
            case PETAL_BLADES -> {
                sound(user, SoundEvents.CHERRY_LEAVES_BREAK, 0.8F);
                ONGOING.add(new Ongoing(cast, master ? 160 : 100, null));
                return 1;
            }
            case LIONS_ROAR -> {
                sound(user, SoundEvents.RAVAGER_ROAR, 1.1F);
                double range = 7 + cast.mastery;
                level.sendParticles(ParticleTypes.SONIC_BOOM, user.getX() + look.x, user.getEyeY(), user.getZ() + look.z, 1, 0, 0, 0, 0);
                for (int i = 0; i < 48; i++) {
                    double a = i * Math.PI / 24;
                    level.sendParticles(ParticleTypes.CLOUD, user.getX(), user.getY() + 0.3, user.getZ(), 0, Math.cos(a), 0.05, Math.sin(a), 0.6);
                }
                for (LivingEntity t : targets(user, range)) {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60 + 20 * cast.mastery, 3), user);
                    t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0), user);
                }
                return strike(cast, range, t -> true, 1.0, 0.1);
            }
            case SWORD_RAIN -> {
                sound(user, SoundEvents.TRIDENT_THUNDER.value(), 1.6F);
                ONGOING.add(new Ongoing(cast, master ? 60 : 40, aim(user, 22)));
                return 1;
            }
            case STAR_FALL -> {
                sound(user, SoundEvents.BEACON_POWER_SELECT, 0.6F);
                ONGOING.add(new Ongoing(cast, 34, aim(user, 32)));
                return 1;
            }
            case DOMAIN -> {
                sound(user, SoundEvents.END_PORTAL_SPAWN, 1.5F);
                ONGOING.removeIf(o -> o.cast.user == user && o.cast.technique == Technique.DOMAIN);
                ONGOING.add(new Ongoing(cast, master ? 400 : 300, user.position()));
                return 1;
            }
            case MOUNTAIN_CRUSH -> {
                double range = master ? 8 : 5.5;
                sound(user, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.7F);
                var ground = new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                for (double r = 1; r <= range; r++) for (int i = 0; i < 8 * r; i++) {
                    double a = Math.PI * 2 * i / (8 * r);
                    level.sendParticles(ground, user.getX() + Math.cos(a) * r, user.getY() + 0.2, user.getZ() + Math.sin(a) * r, 2, 0.1, 0.1, 0.1, 0.2);
                }
                return strike(cast, range, t -> {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), user);
                    return true;
                }, 0.5, 0.7);
            }
            case SPRING_RAIN -> {
                sound(user, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.3F);
                level.sendParticles(ParticleTypes.FALLING_WATER, user.getX(), user.getY() + 3, user.getZ(), 120, 3, 0.3, 3, 0);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, user.getX(), user.getY() + 1, user.getZ(), 40, 3, 0.6, 3, 0);
                float part = master ? 0.4F : 0.25F;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, user.getBoundingBox().inflate(8), e -> e == user || user instanceof Player p && (e instanceof Player || e instanceof SectMember m && m.isFriendTo(p) || e instanceof Disciple d && d.isFriendTo(p)))) {
                    e.heal(e.getMaxHealth() * part);
                    if (e instanceof ServerPlayer p) CultivationLogic.get(p).setDeviation(CultivationLogic.get(p).deviation() - 4);
                }
                return 0;
            }
            case WILDFIRE -> {
                sound(user, SoundEvents.FIRECHARGE_USE, 0.8F);
                ONGOING.add(new Ongoing(cast, master ? 160 : 100, aim(user, 16)));
                return 1;
            }
            case MAGMA_BURST -> {
                Vec3 at = aim(user, 18);
                double range = master ? 5 : 3.5;
                level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.3, at.z, 50, range / 3, 0.3, range / 3, 0);
                level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 1, at.z, 80, 0.6, 1.6, 0.6, 0.08);
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.MAGMA_BLOCK.defaultBlockState()), at.x, at.y + 0.5, at.z, 90, range / 2, 0.6, range / 2, 0.3);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2F, 0.9F);
                int hits = 0;
                for (LivingEntity t : around(cast, at, range)) if (hit(cast, t)) {
                    t.igniteForSeconds(5);
                    t.setDeltaMovement(t.getDeltaMovement().add(0, 0.8, 0));
                    t.hurtMarked = true;
                    hits++;
                }
                return hits;
            }
            case GOLDEN_BELL -> {
                int ticks = 20 * (8 + 2 * cast.mastery);
                user.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 2, false, false, true));
                user.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ticks, 2 + cast.mastery, false, false, true));
                sound(user, SoundEvents.BELL_BLOCK, 0.5F);
                for (int i = 0; i < 60; i++) {
                    double a = i * 0.7, up = i / 60.0;
                    level.sendParticles(ParticleTypes.WAX_ON, user.getX() + Math.cos(a) * (1.5 - up * 0.6), user.getY() + up * 2.4, user.getZ() + Math.sin(a) * (1.5 - up * 0.6), 1, 0, 0, 0, 0);
                }
                for (LivingEntity t : targets(user, master ? 7 : 4.5)) {
                    Vec3 away = t.position().subtract(user.position());
                    t.knockback(1.6, -away.x, -away.z);
                }
                return 0;
            }
            case MIRROR_BLADES -> {
                sound(user, SoundEvents.TRIDENT_RIPTIDE_2.value(), 1.5F);
                int blades = master ? 7 : 5;
                for (int i = 0; i < blades; i++) shoot(cast, look.yRot((float) Math.toRadians((i - blades / 2) * 9)), 1.7, QiProjectile.WAVE, 3);
                level.sendParticles(ParticleTypes.SPLASH, user.getX() + look.x, user.getY() + 1.2, user.getZ() + look.z, 40, 0.6, 0.3, 0.6, 0.1);
                return blades;
            }
            case VERDANT_TIDE -> {
                double range = master ? 9 : 6.5;
                sound(user, SoundEvents.AZALEA_LEAVES_BREAK, 0.6F);
                for (double r = 1; r <= range; r++) for (int i = 0; i < 6 * r; i++) {
                    double a = Math.PI * 2 * i / (6 * r);
                    level.sendParticles(i % 2 == 0 ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.SPLASH, user.getX() + Math.cos(a) * r, user.getY() + 0.3, user.getZ() + Math.sin(a) * r, 1, 0.1, 0.2, 0.1, 0);
                }
                int hits = strike(cast, range, t -> {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 4), user);
                    t.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), user);
                    return true;
                }, 0.1, 0);
                user.heal(user.getMaxHealth() * 0.05F * Math.min(hits, 4));
                return hits;
            }
            case SWORD_ARRAY -> {
                sound(user, SoundEvents.BEACON_ACTIVATE, 1.6F);
                ONGOING.add(new Ongoing(cast, master ? 100 : 70, null));
                return 1;
            }
            case SHADOW_STEP -> {
                LivingEntity target = nearestAhead(user, master ? 20 : 14);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, user.getX(), user.getY() + 0.9, user.getZ(), 30, 0.3, 0.6, 0.3, 0.02);
                sound(user, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.4F);
                if (target == null) {
                    cast(new Cast(user, Technique.FLASH_STEP, 0, cast.element, cast.mastery));
                    return 0;
                }
                Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(1.4));
                if (!level.noCollision(user, user.getDimensions(user.getPose()).makeBoundingBox(behind))) behind = target.position();
                float yaw = (float) Math.toDegrees(Math.atan2(-(target.getX() - behind.x), target.getZ() - behind.z));
                if (user instanceof ServerPlayer p) p.teleportTo(level, behind.x, behind.y, behind.z, yaw, 10);
                else user.moveTo(behind.x, behind.y, behind.z, yaw, 0);
                user.resetFallDistance();
                Combat.startDodge(user, 8);
                level.sendParticles(ParticleTypes.SQUID_INK, behind.x, behind.y + 0.9, behind.z, 15, 0.2, 0.5, 0.2, 0.02);
                return hit(new Cast(user, cast.technique, cast.damage * (master ? 1.5F : 1), cast.element, cast.mastery), target) ? 1 : 0;
            }
            case BLOOD_PALM -> {
                double range = master ? 7 : 4.5;
                sound(user, SoundEvents.WARDEN_ATTACK_IMPACT, 1.5F);
                Vec3 origin = user.getEyePosition().subtract(0, 0.3, 0);
                for (double d = 1; d <= range; d += 0.4) {
                    Vec3 p = origin.add(look.scale(d));
                    level.sendParticles(ParticleTypes.CRIMSON_SPORE, p.x, p.y, p.z, 8, d * 0.12, d * 0.12, d * 0.12, 0.01);
                    level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, p.x, p.y, p.z, 1, d * 0.1, d * 0.1, d * 0.1, 0.01);
                }
                int hits = strike(cast, range, t -> inCone(user, t, look), 0.4, 0);
                if (hits > 0) user.heal(cast.damage * (master ? 0.6F : 0.35F) * Math.min(hits, 3));
                return hits;
            }
        }
        return 0;
    }

    /** Called every server tick. */
    static void tickOngoing() {
        for (Iterator<Ongoing> it = ONGOING.iterator(); it.hasNext(); ) {
            Ongoing o = it.next();
            LivingEntity user = o.cast.user;
            if (o.ticks-- <= 0 || !user.isAlive() || user.isRemoved()) {
                it.remove();
                continue;
            }
            if (o.cast.technique == Technique.WILDFIRE) {
                if (o.ticks % 2 == 0) o.cast.level().sendParticles(ParticleTypes.FLAME, o.place.x, o.place.y + 0.3, o.place.z, 22, 2, 0.3, 2, 0.03);
                if (o.ticks % 10 != 0) continue;
                o.cast.level().playSound(null, o.place.x, o.place.y, o.place.z, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 1.2F, 1);
                for (LivingEntity t : around(o, 4)) if (hit(o.cast, t)) t.igniteForSeconds(4);
                continue;
            }
            if (o.cast.technique == Technique.STAR_FALL) {
                tickStar(o);
                continue;
            }
            if (o.cast.technique == Technique.DOMAIN) {
                tickDomain(o);
                continue;
            }
            if (o.cast.technique == Technique.SWORD_ARRAY) {
                // Swords circle above the user and dive at the nearest enemy, one after another.
                for (int i = 0; i < 6; i++) {
                    double a = o.ticks * 0.2 + i * Math.PI / 3;
                    o.cast.level().sendParticles(ParticleTypes.END_ROD, user.getX() + Math.cos(a) * 2, user.getY() + 3, user.getZ() + Math.sin(a) * 2, 1, 0, 0, 0, 0);
                }
                if (o.ticks % 3 != 0) continue;
                LivingEntity prey = null;
                for (LivingEntity t : targets(user, 24)) if (user.hasLineOfSight(t) && (prey == null || user.distanceToSqr(t) < user.distanceToSqr(prey))) prey = t;
                double a = o.ticks * 0.7;
                Vec3 from = user.position().add(Math.cos(a) * 2, 3, Math.sin(a) * 2);
                Vec3 way = prey == null ? user.getLookAngle() : prey.getBoundingBox().getCenter().add(prey.getDeltaMovement().multiply(4, 0, 4)).subtract(from).normalize();
                QiProjectile sword = new QiProjectile(EndlessHeavens.QI_PROJECTILE.get(), o.cast.level());
                sword.setup(o.cast, QiProjectile.NEEDLE, 1);
                sword.setPos(from);
                sword.setDeltaMovement(way.scale(1.7));
                o.cast.level().addFreshEntity(sword);
                if (o.ticks % 9 == 0) sound(user, SoundEvents.TRIDENT_THROW.value(), 1.5F);
                continue;
            }
            if (o.cast.technique == Technique.SWORD_RAIN) {
                if (o.ticks % 2 != 0) continue;
                var random = user.getRandom();
                QiProjectile sword = new QiProjectile(EndlessHeavens.QI_PROJECTILE.get(), o.cast.level());
                sword.setup(o.cast, QiProjectile.NEEDLE, 2);
                sword.setPos(o.place.add(random.nextGaussian() * 1.8, 9, random.nextGaussian() * 1.8));
                sword.setDeltaMovement(0, -1.4, 0);
                o.cast.level().addFreshEntity(sword);
                if (o.ticks % 6 == 0) sound(user, SoundEvents.TRIDENT_HIT_GROUND, 1.5F);
                continue;
            }
            for (int i = 0; i < 4; i++) {
                double a = o.ticks * 0.35 + i * Math.PI / 2, r = 1.5 + i % 2;
                o.cast.level().sendParticles(ParticleTypes.CHERRY_LEAVES, user.getX() + Math.cos(a) * r, user.getY() + 1 + 0.4 * i % 1.3,
                        user.getZ() + Math.sin(a) * r, 2, 0.1, 0.1, 0.1, 0.02);
            }
            if (o.ticks % 10 == 0) {
                if (strike(o.cast, 3.5, t -> true, 0.15, 0) > 0) sound(user, SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F);
            }
        }
    }

    /** The enemy ahead, or the spot the user looks at. */
    private static Vec3 aim(LivingEntity user, double range) {
        LivingEntity aimed = nearestAhead(user, range);
        if (aimed != null) return aimed.position();
        Vec3 end = user.getEyePosition().add(user.getLookAngle().scale(range));
        return user.level().clip(new ClipContext(user.getEyePosition(), end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user)).getLocation();
    }

    private static List<LivingEntity> around(Ongoing o, double range) { return around(o.cast, o.place, range); }

    private static List<LivingEntity> around(Cast cast, Vec3 place, double range) {
        return cast.level().getEntitiesOfClass(LivingEntity.class, new AABB(place, place).inflate(range), t -> t != cast.user && canHit(cast.user, t) && t.position().distanceTo(place) <= range);
    }

    /** A burning star comes down. A circle on the ground warns of it. */
    private static void tickStar(Ongoing o) {
        ServerLevel level = o.cast.level();
        Vec3 star = o.place.add(o.ticks * 0.35, o.ticks * 0.9, o.ticks * 0.2);
        level.sendParticles(ParticleTypes.FLAME, star.x, star.y, star.z, 14, 0.4, 0.4, 0.4, 0.02);
        level.sendParticles(ParticleTypes.END_ROD, star.x, star.y, star.z, 6, 0.2, 0.2, 0.2, 0.02);
        if (o.ticks % 4 == 0) for (int i = 0; i < 20; i++) {
            double a = Math.PI * i / 10;
            level.sendParticles(ParticleTypes.SMALL_FLAME, o.place.x + Math.cos(a) * 5, o.place.y + 0.2, o.place.z + Math.sin(a) * 5, 1, 0, 0, 0, 0);
        }
        if (o.ticks > 0) return;
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, o.place.x, o.place.y + 1, o.place.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.LAVA, o.place.x, o.place.y + 0.5, o.place.z, 40, 2, 0.4, 2, 0);
        level.playSound(null, o.place.x, o.place.y, o.place.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2F, 0.7F);
        for (LivingEntity t : around(o, 5.5)) if (hit(o.cast, t)) {
            Vec3 away = t.position().subtract(o.place);
            t.knockback(1.2, -away.x, -away.z);
        }
    }

    private static final double DOMAIN_RADIUS = 13;

    /** Inside a domain the rules of its lord's element apply. */
    private static void tickDomain(Ongoing o) {
        ServerLevel level = o.cast.level();
        LivingEntity lord = o.cast.user;
        SpiritRoot element = o.cast.element;
        ParticleOptions look = aura(element);
        if (o.ticks % 4 == 0) {
            for (int i = 0; i < 40; i++) { // the border and the dome above
                double a = Math.PI * i / 20 + o.ticks * 0.01, up = (i * 7 % 12) / 12.0 * Math.PI / 2;
                level.sendParticles(look, o.place.x + Math.cos(a) * DOMAIN_RADIUS, o.place.y + 0.3, o.place.z + Math.sin(a) * DOMAIN_RADIUS, 1, 0, 0.1, 0, 0);
                level.sendParticles(look, o.place.x + Math.cos(a) * Math.cos(up) * DOMAIN_RADIUS, o.place.y + Math.sin(up) * DOMAIN_RADIUS, o.place.z + Math.sin(a) * Math.cos(up) * DOMAIN_RADIUS, 1, 0, 0, 0, 0);
            }
            level.sendParticles(look, o.place.x, o.place.y + 1, o.place.z, 12, 6, 1.5, 6, 0.01);
        }
        if (o.ticks % 20 != 0) return;
        if (o.ticks % 60 == 0) level.playSound(null, o.place.x, o.place.y, o.place.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1.5F, 0.6F);
        List<LivingEntity> inside = around(o, DOMAIN_RADIUS);
        boolean home = lord.position().distanceTo(o.place) <= DOMAIN_RADIUS;
        if (home) {
            lord.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 30, 1, true, false));
            switch (element) {
                case WATER, WOOD -> lord.heal(lord.getMaxHealth() * 0.03F);
                case EARTH, METAL -> lord.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 1, true, false));
                case SHADOW -> lord.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false));
                default -> lord.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 1, true, false));
            }
        }
        for (LivingEntity t : inside) {
            boolean strikes = switch (element) {
                case LIGHTNING -> t.getRandom().nextInt(2) == 0;
                default -> true;
            };
            if (element == SpiritRoot.LIGHTNING && strikes) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                bolt.moveTo(t.position());
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
            Cast blow = strikes && element == SpiritRoot.LIGHTNING ? new Cast(lord, o.cast.technique, o.cast.damage * 2, element, o.cast.mastery) : o.cast;
            if (strikes) hit(blow, t);
            switch (element) {
                case FIRE -> t.igniteForSeconds(4);
                case WATER, EARTH -> t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3), lord);
                case WOOD -> t.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1), lord);
                case METAL -> t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1), lord);
                case ICE -> {
                    t.setTicksFrozen(Math.max(t.getTicksFrozen(), 200));
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4), lord);
                }
                case SHADOW -> t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0), lord);
                default -> t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), lord);
            }
        }
    }

    public static void clearOngoing() { ONGOING.clear(); }

    private static void shoot(Cast cast, Vec3 direction, double speed, int kind, int pierce) {
        QiProjectile p = new QiProjectile(EndlessHeavens.QI_PROJECTILE.get(), cast.level());
        p.setup(cast, kind, pierce);
        p.setPos(cast.user.getEyePosition().subtract(0, 0.25, 0).add(direction.scale(0.6)));
        p.setDeltaMovement(direction.scale(speed));
        cast.level().addFreshEntity(p);
    }

    private static int strike(Cast cast, double range, Predicate<LivingEntity> where, double knockback, double lift) {
        int hits = 0;
        for (LivingEntity target : targets(cast.user, range)) {
            if (where.test(target) && hit(cast, target)) {
                Vec3 away = target.position().subtract(cast.user.position());
                target.knockback(knockback, -away.x, -away.z);
                if (lift > 0) {
                    target.setDeltaMovement(target.getDeltaMovement().add(0, lift, 0));
                    target.hurtMarked = true;
                }
                hits++;
            }
        }
        return hits;
    }

    /** Deals the technique's damage and adds the element's effect. */
    public static boolean hit(Cast cast, LivingEntity target) {
        ServerLevel level = cast.level();
        LivingEntity user = cast.user;
        if (target == user || !canHit(user, target)) return false;
        float damage = cast.damage;
        if (cast.element == SpiritRoot.SHADOW && inCone(target, user, target.getLookAngle()) == false) damage *= 1.25F; // from behind
        // Fast techniques would otherwise be swallowed by the short protection after each hit.
        target.invulnerableTime = 0;
        boolean hurt = target.hurt(user instanceof ServerPlayer p ? level.damageSources().playerAttack(p) : level.damageSources().mobAttack(user), damage);
        if (!hurt) return false;
        switch (cast.element) {
            case FIRE -> target.igniteForSeconds(3);
            case ICE -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1), user);
            case WOOD -> user.heal(damage * 0.08F);
            case WATER -> { if (user instanceof ServerPlayer p) CultivationLogic.get(p).setQi(CultivationLogic.get(p).qi() + 3); }
            case EARTH -> user.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0, false, false, true));
            case METAL -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), user);
            case LIGHTNING -> {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY(0.5), target.getZ(), 12, 0.3, 0.5, 0.3, 0.3);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 5), user);
            }
            default -> { }
        }
        return true;
    }

    /** The closest target the user is looking at. */
    private static LivingEntity nearestAhead(LivingEntity user, double range) {
        LivingEntity best = null;
        for (LivingEntity t : targets(user, range)) {
            Vec3 to = t.getBoundingBox().getCenter().subtract(user.getEyePosition());
            if (to.normalize().dot(user.getLookAngle()) > 0.9 && (best == null || user.distanceToSqr(t) < user.distanceToSqr(best))) best = t;
        }
        return best;
    }

    private static List<LivingEntity> targets(LivingEntity user, double range) {
        return user.level().getEntitiesOfClass(LivingEntity.class, user.getBoundingBox().inflate(range),
                t -> canHit(user, t) && user.distanceTo(t) <= range + t.getBbWidth() / 2 && user.hasLineOfSight(t));
    }

    private static boolean inCone(LivingEntity user, LivingEntity target, Vec3 look) {
        Vec3 to = target.getBoundingBox().getCenter().subtract(user.getEyePosition().subtract(0, 0.3, 0));
        return to.lengthSqr() < 1.5 || to.normalize().dot(look) >= CONE_COS;
    }

    public static boolean canHit(LivingEntity user, LivingEntity target) {
        if (target == user || !target.isAlive() || target.isSpectator() || target instanceof ArmorStand) return false;
        if (user instanceof Mob mob) return target == mob.getTarget();
        if (user instanceof Player p && target instanceof SectMember m && m.isFriendTo(p) && !m.isDuelling(p)) return false;
        if (user instanceof Player p && (target instanceof Disciple d && d.isFriendTo(p) || target instanceof Player q && OwnSects.together(p, q))) return false;
        if (target instanceof OwnableEntity pet && user.getUUID().equals(pet.getOwnerUUID())) return false;
        return !user.isAlliedTo(target);
    }

    public static ParticleOptions aura(SpiritRoot element) {
        return switch (element) {
            case FIRE -> ParticleTypes.FLAME;
            case WATER -> ParticleTypes.SPLASH;
            case WOOD -> ParticleTypes.HAPPY_VILLAGER;
            case METAL -> ParticleTypes.CRIT;
            case EARTH -> ParticleTypes.WAX_ON;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case ICE -> ParticleTypes.SNOWFLAKE;
            case SHADOW -> ParticleTypes.WITCH;
            default -> ParticleTypes.SOUL_FIRE_FLAME;
        };
    }

    private static void sound(LivingEntity user, SoundEvent sound, float pitch) {
        user.level().playSound(null, user.blockPosition(), sound, user.getSoundSource(), 1F, pitch);
    }
}
