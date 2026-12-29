package dev.endlessheavens.technique;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.heart.Intents;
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
        int light() { return technique.light(element); }
    }

    static class Ongoing {
        final Cast cast;
        final Vec3 place; // null for effects that follow their user
        int ticks;
        // For those in Arts
        int age;
        boolean done;
        Vec3 way = Vec3.ZERO, mark;
        LivingEntity foe;
        final java.util.Set<Integer> seen = new java.util.HashSet<>();
        final List<LivingEntity> held = new ArrayList<>();
        Ongoing going(Vec3 way) { this.way = way; return this; }
        Ongoing(Cast cast, int ticks, Vec3 place) { this.cast = cast; this.ticks = ticks; this.place = place; }
    }

    static void begin(Ongoing o) { ONGOING.add(o); }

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
        Intents.Flow flow = Intents.flow(player, c, t);
        float cost = c.qiCost(t) * flow.cost();
        if (c.qi() < cost) {
            CultivationLogic.hint(player, "not_enough_qi");
            return;
        }
        c.setQi(c.qi() - cost);
        if (c.presence == dev.endlessheavens.cultivation.Presence.Mode.HIDDEN) dev.endlessheavens.cultivation.Presence.set(player, dev.endlessheavens.cultivation.Presence.Mode.PLAIN, true); // nobody believes it any longer
        Intents.cast(player, c, t, flow);
        c.setCooldown(t, (int) (t.cooldown * flow.cooldown() * (1 - Math.min(0.6, c.stat(Stat.COOLDOWN)))));
        int hits = cast(new Cast(player, t, (float) (playerDamage(c, t) * flow.damage() * (1 + WeaponItem.techniqueBonus(player.getMainHandItem()) + dev.endlessheavens.craft.RobeItem.techniqueBonus(player))), c.root(), c.form(t)));
        // Space itself does not bear the greatest blows
        if (c.realm().atLeast(dev.endlessheavens.cultivation.Realm.DOMAIN_LORD) && t.damage >= 5 && player.getRandom().nextInt(10) == 0) {
            var at = player.pick(9, 1, false).getLocation();
            dev.endlessheavens.rift.SpaceCrack.open(player.serverLevel(), at.subtract(player.getLookAngle().scale(0.8)), 110, 0.7F, dev.endlessheavens.rift.SpaceCrack.Kind.WOUND).setOwner(player);
        }
        // Even a blow into the air teaches a little
        gainMastery(player, t, t.damage == 0 ? 0.8F : hits > 0 ? 1 + 0.2F * Math.min(3, hits - 1) : 0.25F);
    }

    public static float playerDamage(Cultivation c, Technique t) {
        return (float) (t.damage * (1 + 0.28 * c.level()) * c.skillFactor(t) * c.realmFactor(t) * (1 + c.stat(Stat.TECHNIQUE_DAMAGE) + c.foundationBonus()));
    }

    public static void gainMastery(ServerPlayer player, Technique t, float amount) {
        Cultivation c = CultivationLogic.get(player);
        int before = Technique.masteryLevel(c.mastery(t));
        c.addMastery(t, amount * (float) (1 + c.stat(Stat.INSIGHT_GAIN)) * (1 + 0.35F * c.lead(t)));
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
        int light = cast.light();
        user.swing(InteractionHand.MAIN_HAND, true);
        switch (cast.technique) {
            case QI_PALM -> {
                double range = master ? 8 : 5;
                Vec3 origin = user.getEyePosition().subtract(0, 0.3, 0);
                sound(user, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F);
                for (double d = 1; d <= range; d += 0.5) {
                    Vec3 p = origin.add(look.scale(d));
                    level.sendParticles(aura(cast.element), p.x, p.y, p.z, 1, d * 0.13, d * 0.13, d * 0.13, 0.01);
                    Qi.fly(level, Qi.of(Qi.Look.WISP, Qi.color(cast.element), (float) (0.7 + d * 0.2), 10), p.x, p.y, p.z, look.x * 0.25, look.y * 0.25, look.z * 0.25);
                }
                gate(cast, look, 1.3, 0.8F, 16);
                palm(cast, look, range);
                return strike(cast, range, t -> inCone(user, t, look), 1.2, 0);
            }
            case FLASH_STEP -> {
                if (user instanceof ServerPlayer p && dev.endlessheavens.star.StarStep.take(p, cast)) return 0;
                Vec3 direction = user.getDeltaMovement().multiply(1, 0, 1);
                if (user instanceof ServerPlayer p) direction = p.getKnownMovement().multiply(1, 0, 1); // where they are walking
                direction = direction.lengthSqr() < 0.002 ? look.multiply(1, 0, 1) : direction;
                direction = direction.normalize();
                Qi.vanish(level, user, 12);
                seal(cast, user.position(), 0.06, 1.3F, 22);
                for (int i = 0; i < 8; i++) Qi.fly(level, Qi.of(Qi.Look.WISP, Qi.color(cast.element), 0.9F, 14), user.getX() + direction.x * i * 0.35, user.getY() + 0.3 + 0.18 * i, user.getZ() + direction.z * i * 0.35, direction.x * 0.2, 0, direction.z * 0.2);
                user.setDeltaMovement(direction.scale(master ? 2.1 : 1.6).add(0, user.onGround() ? 0.22 : 0.1, 0));
                user.hurtMarked = true;
                sound(user, SoundEvents.ENDER_DRAGON_FLAP, 1.7F);
                Combat.startDodge(user, 6 + 2 * cast.mastery);
                return 0;
            }
            case SWORD_WAVE -> {
                sound(user, SoundEvents.TRIDENT_THROW.value(), 1.3F);
                gate(cast, look, 1.2, 1.1F, 18);
                int waves = master ? 3 : 1;
                for (int i = 0; i < waves; i++) shoot(cast, look.yRot((float) Math.toRadians((i - waves / 2) * 14)), 1.5, QiProjectile.WAVE, 4);
                return waves;
            }
            case IRON_BODY -> {
                int seconds = 8 + 2 * cast.mastery;
                user.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, seconds * 20, master ? 2 : 1, false, false, true));
                user.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, seconds * 20, cast.mastery, false, false, true));
                sound(user, SoundEvents.ANVIL_LAND, 0.6F);
                Qi.send(level, Qi.of(Qi.Look.METAL, 0xE8E2D0, 1.1F), user.getX(), user.getY() + 1, user.getZ(), 26, 0.4, 0.6, 0.4, 0.04);
                Qi.send(level, Qi.of(Qi.Look.GATHER, Qi.GOLD, 1.1F), user.getX(), user.getY() + 1, user.getZ(), 24, 0.2, 0.6, 0.2, 1.2);
                seal(cast, user.position(), 0.06, 2, 45);
                figure(cast, user.position().add(0, 1.15, 0), 1.35F, 50, Vec3.ZERO);
                return 0;
            }
            case DRAGON_UPPERCUT -> {
                sound(user, SoundEvents.ENDER_DRAGON_GROWL, 1.8F);
                Vec3 ahead = user.position().add(look.x, 0, look.z);
                for (int i = 0; i < 40; i++) { // Qi winds up around the dragon
                    double angle = i * 0.5, r = 0.6 + i * 0.03;
                    Qi.fly(level, Qi.of(Qi.Look.WISP, light, 1, 16), ahead.x + Math.cos(angle) * r, ahead.y + i * 0.09, ahead.z + Math.sin(angle) * r, 0, 0.12, 0);
                }
                seal(cast, ahead, 0.07, 2.6F, 30);
                figure(cast, ahead.add(0, 1.2, 0), 2.5F, 26, new Vec3(0, 0.16, 0));
                Qi.send(level, Qi.of(Qi.Look.RING, light, 3.4F), ahead.x, ahead.y + 0.08, ahead.z, 1, 0, 0, 0, 0);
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
                gate(cast, look, 1.1, 1.2F, 16);
                int needles = 8 + 2 * cast.mastery + (master ? 6 : 0);
                for (int i = 0; i < needles; i++) {
                    Vec3 dir = look.add(user.getRandom().nextGaussian() * 0.09, user.getRandom().nextGaussian() * 0.06, user.getRandom().nextGaussian() * 0.09);
                    shoot(cast, dir.normalize(), 1.9 + user.getRandom().nextDouble() * 0.5, QiProjectile.NEEDLE, 1);
                }
                return 1;
            }
            case PETAL_BLADES -> {
                sound(user, SoundEvents.CHERRY_LEAVES_BREAK, 0.8F);
                seal(cast, user.position(), 0.06, 3.4F, 40);
                Qi.send(level, Qi.of(Qi.Look.PETAL, light, 1.5F), user.getX(), user.getY() + 1, user.getZ(), 40, 1.4, 0.7, 1.4, 0.04);
                figure(cast, user.position().add(0, 1.1, 0), 2.5F, master ? 160 : 100, Vec3.ZERO);
                ONGOING.add(new Ongoing(cast, master ? 160 : 100, null));
                return 1;
            }
            case LIONS_ROAR -> {
                sound(user, SoundEvents.RAVAGER_ROAR, 1.1F);
                double range = 7 + cast.mastery;
                Vec3 facing = look.multiply(1, 0, 1).normalize();
                figure(cast, user.position().add(facing.scale(1.8)).add(0, 1.7, 0), 1.9F, 24, facing.scale(0.13));
                seal(cast, user.position(), 0.06, 3, 34);
                for (int i = 0; i < 3; i++) Qi.send(level, Qi.of(Qi.Look.RING, Qi.GOLD, (float) range * (0.5F + 0.25F * i), 12 + 6 * i), user.getX(), user.getY() + 0.1 + 0.5 * i, user.getZ(), 1, 0, 0, 0, 0);
                for (int i = 0; i < 48; i++) {
                    double a = i * Math.PI / 24;
                    Qi.fly(level, Qi.of(Qi.Look.MIST, 0xF4E8C8, 1.2F), user.getX(), user.getY() + 0.3, user.getZ(), Math.cos(a) * 0.6, 0.03, Math.sin(a) * 0.6);
                }
                for (LivingEntity t : targets(user, range)) {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60 + 20 * cast.mastery, 3), user);
                    t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0), user);
                }
                return strike(cast, range, t -> true, 1.0, 0.1);
            }
            case SWORD_RAIN -> {
                sound(user, SoundEvents.TRIDENT_THUNDER.value(), 1.6F);
                Vec3 at = aim(user, 22);
                seal(cast, at, sky(user, at) + 0.2, 4.2F, (master ? 60 : 40) + 14); // the swords come out of the sky
                seal(cast, at, 0.08, 3, (master ? 60 : 40) + 14);
                ONGOING.add(new Ongoing(cast, master ? 60 : 40, at));
                return 1;
            }
            case STAR_FALL -> {
                sound(user, SoundEvents.BEACON_POWER_SELECT, 0.6F);
                Vec3 at = aim(user, 32);
                seal(cast, at, 0.1, 5.5F, 46);
                Qi.far(level, Qi.of(Qi.Look.SIGIL, cast.technique, light, 7, 40), at.x + 34 * 0.35, at.y + 34 * 0.9, at.z + 34 * 0.2, 1, 0, 0, 0, 0); // where the star breaks through
                giant(cast, at.add(34 * 0.35, 34 * 0.9, 34 * 0.2), 2, 34, new Vec3(-0.35, -0.9, -0.2));
                ONGOING.add(new Ongoing(cast, 34, at));
                return 1;
            }
            case DOMAIN -> {
                sound(user, SoundEvents.END_PORTAL_SPAWN, 1.5F);
                ONGOING.removeIf(o -> o.cast.user == user && o.cast.technique == Technique.DOMAIN);
                figure(cast, user.position().add(0, 6, 0), 3.4F, master ? 400 : 300, Vec3.ZERO);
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
                    if (i % 4 == 0) Qi.send(level, Qi.of(Qi.Look.PEBBLE, 0xB08050, 1.8F), user.getX() + Math.cos(a) * r, user.getY() + 0.2, user.getZ() + Math.sin(a) * r, 1, 0.1, 0.1, 0.1, 0.15);
                }
                Qi.send(level, Qi.of(Qi.Look.RING, 0xE0B070, (float) range + 1, 16), user.getX(), user.getY() + 0.08, user.getZ(), 1, 0, 0, 0, 0);
                Qi.send(level, Qi.of(Qi.Look.CRACK, 0xFFB050, (float) range, 60), user.getX(), user.getY() + 0.05, user.getZ(), 1, 0, 0, 0, 0);
                seal(cast, user.position(), 0.07, (float) range * 0.62F, 34);
                figure(cast, user.position().add(look.multiply(1, 0, 1).normalize().scale(2.4)).add(0, 4.4, 0), 2.1F, 18, new Vec3(0, -0.24, 0)); // the mountain comes down
                return strike(cast, range, t -> {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), user);
                    return true;
                }, 0.5, 0.7);
            }
            case SPRING_RAIN -> {
                sound(user, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.3F);
                Qi.send(level, Qi.of(Qi.Look.DROP, 0x9FE0D0, 1), user.getX(), user.getY() + 3.2, user.getZ(), 90, 3, 0.4, 3, 0);
                for (int i = 0; i < 5; i++) Qi.send(level, Qi.of(Qi.Look.LOTUS, 0x9BE28A, 1.2F, 60), user.getX() + Math.cos(i * 1.2566) * 2.6, user.getY() + 0.07, user.getZ() + Math.sin(i * 1.2566) * 2.6, 1, 0, 0, 0, 0);
                Qi.send(level, Qi.of(Qi.Look.WISP, 0x9BE28A, 1), user.getX(), user.getY() + 0.5, user.getZ(), 40, 3, 0.4, 3, 0.01);
                seal(cast, user.position(), 0.05, 4, 80);
                figure(cast, user.position().add(0, 2.1, 0), 1.3F, 40, new Vec3(0, 0.012, 0));
                float part = master ? 0.4F : 0.25F;
                for (LivingEntity e : friends(user, user.getBoundingBox().inflate(8))) {
                    e.heal(e.getMaxHealth() * part);
                    if (e instanceof ServerPlayer p) CultivationLogic.get(p).setDeviation(CultivationLogic.get(p).deviation() - 4);
                }
                return 0;
            }
            case WILDFIRE -> {
                sound(user, SoundEvents.FIRECHARGE_USE, 0.8F);
                Vec3 at = aim(user, 16);
                seal(cast, at, 0.08, 4.4F, (master ? 160 : 100) + 10);
                figure(cast, at.add(0, 1.9, 0), 1.9F, master ? 160 : 100, Vec3.ZERO);
                ONGOING.add(new Ongoing(cast, master ? 160 : 100, at));
                return 1;
            }
            case MAGMA_BURST -> {
                Vec3 at = aim(user, 18);
                double range = master ? 5 : 3.5;
                Qi.send(level, Qi.of(Qi.Look.PEBBLE, 0xFF7A30, 2.2F), at.x, at.y + 0.3, at.z, 50, range / 3, 0.3, range / 3, 0.2);
                Qi.send(level, Qi.of(Qi.Look.BEAM, 0xFF6A2A, 7, 18), at.x, at.y, at.z, 1, 0, 0, 0, 0);
                Qi.send(level, Qi.of(Qi.Look.RING, 0xFF6A2A, (float) range + 1), at.x, at.y + 0.08, at.z, 1, 0, 0, 0, 0);
                Qi.send(level, Qi.of(Qi.Look.EMBER, 0xFF8A3D, 2), at.x, at.y + 1, at.z, 60, 0.6, 1.4, 0.6, 0.08);
                Qi.send(level, Qi.of(Qi.Look.CRACK, 0xFF5A20, (float) range + 0.5F, 70), at.x, at.y + 0.05, at.z, 1, 0, 0, 0, 0);
                seal(cast, at, 0.07, (float) range, 40);
                figure(cast, at.add(0, 1.9, 0), 2, 40, Vec3.ZERO);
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
                figure(cast, user.position().add(0, 1.6, 0), 1.65F, 60, Vec3.ZERO);
                for (int i = 0; i < 40; i++) {
                    double a = i * 0.7, up = i / 40.0;
                    Qi.send(level, Qi.of(i % 5 == 0 ? Qi.Look.RUNE : Qi.Look.MOTE, Qi.GOLD, 1.3F, 40), user.getX() + Math.cos(a) * (1.5 - up * 0.6), user.getY() + up * 2.4, user.getZ() + Math.sin(a) * (1.5 - up * 0.6), 1, 0, 0, 0, 0);
                }
                seal(cast, user.position(), 0.07, 2.6F, 60);
                Qi.send(level, Qi.of(Qi.Look.RING, Qi.GOLD, master ? 7 : 4.5F), user.getX(), user.getY() + 0.09, user.getZ(), 1, 0, 0, 0, 0);
                for (LivingEntity t : targets(user, master ? 7 : 4.5)) {
                    Vec3 away = t.position().subtract(user.position());
                    t.knockback(1.6, -away.x, -away.z);
                }
                return 0;
            }
            case MIRROR_BLADES -> {
                sound(user, SoundEvents.TRIDENT_RIPTIDE_2.value(), 1.5F);
                gate(cast, look, 1.2, 1.3F, 14);
                int blades = master ? 7 : 5;
                for (int i = 0; i < blades; i++) shoot(cast, look.yRot((float) Math.toRadians((i - blades / 2) * 9)), 1.7, QiProjectile.WAVE, 3);
                Qi.send(level, Qi.of(Qi.Look.DROP, 0x8FD0FF, 1.1F), user.getX() + look.x, user.getY() + 1.2, user.getZ() + look.z, 12, 0.7, 0.4, 0.7, 0.08);
                return blades;
            }
            case VERDANT_TIDE -> {
                double range = master ? 9 : 6.5;
                seal(cast, user.position(), 0.07, (float) range * 0.6F, 50);
                Vec3 wave = look.multiply(1, 0, 1).normalize();
                figure(cast, user.position().add(wave.scale(2.4)).add(0, 1.7, 0), 1.8F, 26, wave.scale(0.2));
                Qi.send(level, Qi.of(Qi.Look.RING, light, (float) range, 18), user.getX(), user.getY() + 0.09, user.getZ(), 1, 0, 0, 0, 0);
                sound(user, SoundEvents.AZALEA_LEAVES_BREAK, 0.6F);
                for (double r = 1; r <= range; r++) for (int i = 0; i < 6 * r; i++) {
                    double a = Math.PI * 2 * i / (6 * r);
                    level.sendParticles(i % 2 == 0 ? Qi.of(Qi.Look.LEAF, 0x7FD060, 1.4F) : Qi.of(Qi.Look.DROP, 0x8FD0FF, 1), user.getX() + Math.cos(a) * r, user.getY() + 0.3, user.getZ() + Math.sin(a) * r, 1, 0.1, 0.2, 0.1, 0);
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
                seal(cast, user.position(), 0.06, 1.5F, 26);
                Qi.send(level, Qi.of(Qi.Look.INK, 0x2A1840, 1.6F), user.getX(), user.getY() + 0.9, user.getZ(), 26, 0.3, 0.6, 0.3, 0.02);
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
                Qi.send(level, Qi.of(Qi.Look.INK, 0x2A1840, 1.3F), behind.x, behind.y + 0.9, behind.z, 16, 0.2, 0.5, 0.2, 0.02);
                figure(cast, behind.add(0, 1.9, 0), 1.1F, 22, new Vec3(0, 0.03, 0));
                Qi.fly(level, Qi.of(Qi.Look.SLASH, 0xB48CFF, 1.5F, 7), target.getX(), target.getY() + 1, target.getZ(), -target.getLookAngle().x * 0.05, 0.02, -target.getLookAngle().z * 0.05);
                return hit(new Cast(user, cast.technique, cast.damage * (master ? 1.5F : 1), cast.element, cast.mastery), target) ? 1 : 0;
            }
            default -> { return Arts.cast(cast); }
            case BLOOD_PALM -> {
                double range = master ? 7 : 4.5;
                sound(user, SoundEvents.WARDEN_ATTACK_IMPACT, 1.5F);
                Vec3 origin = user.getEyePosition().subtract(0, 0.3, 0);
                for (double d = 1; d <= range; d += 0.4) {
                    Vec3 p = origin.add(look.scale(d));
                    Qi.send(level, Qi.of(Qi.Look.WISP, Qi.BLOOD, 1.3F), p.x, p.y, p.z, 2, d * 0.11, d * 0.11, d * 0.11, 0.02);
                    Qi.send(level, Qi.of(Qi.Look.INK, 0x5A0A14, 0.9F), p.x, p.y, p.z, 1, d * 0.1, d * 0.1, d * 0.1, 0.01);
                }
                gate(cast, look, 1.3, 0.9F, 16);
                palm(cast, look, range);
                int hits = strike(cast, range, t -> inCone(user, t, look), 0.4, 0);
                if (hits > 0) user.heal(cast.damage * (master ? 0.6F : 0.35F) * Math.min(hits, 3));
                return hits;
            }
        }
    }

    // --- What a technique shows: its seal, a gate it comes out of, and its emblem as a large figure ---

    /** Every form of a technique is larger than the one before: a sketch, a seal, a seal with its circle, and one of gold. */
    private static final float[] SIZES = {0.85F, 1, 1.12F, 1.25F};
    static float shown(Cast cast) { return size(cast) * SIZES[Math.clamp(cast.mastery, 0, 3)]; }
    /** What is added around it once it has been practised. */
    static final int MASTERED = 0xFFE6A0;

    /** Whoever has outgrown a technique draws it larger. */
    private static float size(Cast cast) { return cast.user instanceof ServerPlayer p ? 1 + 0.08F * CultivationLogic.get(p).lead(cast.technique) : 1; }

    /** The technique's own seal lies on the ground or hangs in the air. */
    static void seal(Cast cast, Vec3 at, double up, float size, int life) {
        if (Qi.trace(dev.endlessheavens.cultivation.Realm.of(cast.user)) == null) return; // it takes a real realm to write with Qi
        float r = size * shown(cast);
        ServerLevel level = cast.level();
        Qi.send(level, Qi.of(Qi.Look.SIGIL, cast.technique, cast.light(), r, life), at.x, at.y + up, at.z, 1, 0, 0, 0, 0);
        if (cast.mastery >= 2) Qi.send(level, Qi.of(Qi.Look.CIRCLE, cast.light(), r * 1.18F, life), at.x, at.y + up + 0.01, at.z, 1, 0, 0, 0, 0);
        if (cast.mastery >= 3) { // its circle is written in gold, and the writing rises from it
            Qi.send(level, Qi.of(Qi.Look.TRIGRAMS, MASTERED, r * 1.4F, life), at.x, at.y + up + 0.02, at.z, 1, 0, 0, 0, 0);
            for (int i = 0; i < 8; i++) Qi.fly(level, Qi.of(Qi.Look.RUNE, i % 2 == 0 ? MASTERED : cast.light(), 0.9F, Math.min(life, 40)), at.x + Math.cos(i * Math.PI / 4) * r * 1.2, at.y + up + 0.2, at.z + Math.sin(i * Math.PI / 4) * r * 1.2, 0, 0.03, 0);
        }
    }

    /** The seal stands upright in front of the hand. */
    static void gate(Cast cast, Vec3 look, double ahead, float size, int life) {
        if (Qi.trace(dev.endlessheavens.cultivation.Realm.of(cast.user)) == null) return;
        Vec3 at = cast.user.getEyePosition().subtract(0, 0.3, 0).add(look.scale(ahead));
        float r = size * shown(cast);
        Qi.fly(cast.level(), Qi.of(Qi.Look.SIGIL, cast.technique, cast.light(), r, life), at.x, at.y, at.z, look.x, look.y, look.z);
        if (cast.mastery < 2) return;
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize(), top = side.cross(look).normalize(); // lights stand around the gate
        int lights = cast.mastery >= 3 ? 10 : 5;
        for (int i = 0; i < lights; i++) {
            double a = Math.PI * 2 * i / lights;
            Vec3 p = at.add(side.scale(Math.cos(a) * r * 1.25)).add(top.scale(Math.sin(a) * r * 1.25));
            Qi.fly(cast.level(), Qi.of(cast.mastery >= 3 && i % 2 == 0 ? Qi.Look.RUNE : Qi.Look.MOTE, cast.mastery >= 3 ? MASTERED : cast.light(), 0.8F, life + 4), p.x, p.y, p.z, look.x * 0.02, look.y * 0.02, look.z * 0.02);
        }
    }

    /** The shape of a technique. Without a way it still looks where its user looks. */
    static void figure(Cast cast, Vec3 at, float size, int life, Vec3 way) {
        if (way.multiply(1, 0, 1).lengthSqr() < 1e-6) way = way.add(Vec3.directionFromRotation(0, cast.user.getYRot()).scale(0.002));
        float r = size * shown(cast);
        ServerLevel level = cast.level();
        Qi.fly(level, Qi.of(Qi.Look.FIGURE, cast.technique, cast.light(), r, life), at.x, at.y, at.z, way.x, way.y, way.z);
        if (cast.mastery >= 1) Qi.send(level, Qi.of(Qi.Look.MOTE, cast.light(), 0.9F), at.x, at.y, at.z, 5 * cast.mastery, r * 0.4, r * 0.4, r * 0.4, 0.02);
        if (cast.mastery >= 3) Qi.send(level, Qi.of(Qi.Look.GATHER, MASTERED, 1.1F), at.x, at.y, at.z, 14, 0.2, 0.2, 0.2, r);
    }

    /** So large that it is seen from far away, and always exactly this size. */
    static void giant(Cast cast, Vec3 at, float size, int life, Vec3 way) {
        for (ServerPlayer viewer : cast.level().players()) cast.level().sendParticles(viewer, Qi.of(Qi.Look.FIGURE, cast.technique, cast.light(), size, life), true, at.x, at.y, at.z, 0, way.x, way.y, way.z, 1);
    }

    /** A hand of light flies ahead as far as the blow reaches. */
    private static void palm(Cast cast, Vec3 look, double range) {
        figure(cast, cast.user.getEyePosition().subtract(0, 0.25, 0).add(look.scale(1.5)), (float) (0.75 + range * 0.12), 20, look.scale(range / 16));
    }

    /** The new technique appears around the one who has just understood it. */
    public static void showLearned(ServerPlayer player, Technique t) {
        Cast cast = new Cast(player, t, 0, CultivationLogic.get(player).root(), 0);
        seal(cast, player.position(), 0.06, 2.4F, 70);
        figure(cast, player.position().add(0, 2.9, 0), 0.9F, 60, new Vec3(0, 0.008, 0));
        Qi.send(cast.level(), Qi.of(Qi.Look.GATHER, cast.light(), 1.2F), player.getX(), player.getY() + 1.1, player.getZ(), 40, 0.4, 0.4, 0.4, 2);
        Qi.send(cast.level(), Qi.of(Qi.Look.RUNE, cast.light(), 1), player.getX(), player.getY() + 1, player.getZ(), 10, 1.1, 0.6, 1.1, 0.01);
        sound(player, SoundEvents.ENCHANTMENT_TABLE_USE, 0.8F);
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F);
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
            if (Arts.tick(o)) {
                if (o.done) it.remove();
                continue;
            }
            if (o.cast.technique == Technique.WILDFIRE) {
                if (o.ticks % 2 == 0) Qi.send(o.cast.level(), Qi.of(Qi.Look.EMBER, 0xFF8A3D, 2), o.place.x, o.place.y + 0.3, o.place.z, 18, 2, 0.3, 2, 0.03);
                if (o.ticks % 3 == 0) Qi.send(o.cast.level(), Qi.of(Qi.Look.WISP, 0xFF5A24, 2.4F), o.place.x, o.place.y + 0.4, o.place.z, 7, 2, 0.2, 2, 0.02);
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
                if (o.ticks % 20 == 0) seal(o.cast, user.position(), 3.4, 2.6F, 26);
                for (int i = 0; i < 6; i++) {
                    double a = o.ticks * 0.2 + i * Math.PI / 3;
                    o.cast.level().sendParticles(Qi.of(Qi.Look.SWORD, Qi.color(o.cast.element), 1.3F, 3), user.getX() + Math.cos(a) * 2, user.getY() + 3, user.getZ() + Math.sin(a) * 2, 1, 0, 0, 0, 0);
                }
                if (o.ticks % 3 != 0) continue;
                LivingEntity prey = o.foe = foe(user, o.foe, 24);
                double a = o.ticks * 0.7;
                Vec3 from = user.position().add(Math.cos(a) * 2, 3, Math.sin(a) * 2);
                Vec3 way = prey == null ? user.getLookAngle() : prey.getBoundingBox().getCenter().add(prey.getDeltaMovement().multiply(4, 0, 4)).subtract(from).normalize();
                QiProjectile sword = new QiProjectile(EndlessHeavens.QI_PROJECTILE.get(), o.cast.level());
                sword.setup(o.cast, QiProjectile.SWORD, 1);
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
                sword.setup(o.cast, QiProjectile.SWORD, 2);
                // Every fifth falls right on the target, also when the ones before have pushed it aside.
                LivingEntity prey = o.ticks % 10 != 0 ? null : around(o, 6).stream().min(java.util.Comparator.comparingDouble(t -> t.position().distanceToSqr(o.place))).orElse(null);
                Vec3 to = prey == null ? o.place : prey.position();
                double wide = o.ticks % 10 == 0 ? 0 : 1.8;
                Vec3 from = to.add(random.nextGaussian() * wide, sky(user, to), random.nextGaussian() * wide);
                List<LivingEntity> under = around(o, 12).stream().filter(t -> t.getBoundingBox().inflate(0.3).contains(from)).toList();
                if (!under.isEmpty()) { // the ceiling is so low that the sword appears in them
                    hit(o.cast, under.getFirst());
                    continue;
                }
                sword.setPos(from);
                sword.setDeltaMovement(0, -1.4, 0);
                o.cast.level().addFreshEntity(sword);
                if (o.ticks % 6 == 0) sound(user, SoundEvents.TRIDENT_HIT_GROUND, 1.5F);
                continue;
            }
            for (int i = 0; i < 4; i++) {
                double a = o.ticks * 0.35 + i * Math.PI / 2, r = 1.5 + i % 2;
                o.cast.level().sendParticles(Qi.of(Qi.Look.PETAL, 0xFFB7D0, 1.3F, 22), user.getX() + Math.cos(a) * r, user.getY() + 1 + 0.4 * i % 1.3,
                        user.getZ() + Math.sin(a) * r, 2, 0.1, 0.1, 0.1, 0.02);
            }
            if (o.ticks % 4 == 0) for (int i = 0; i < 2; i++) { // blades of light among the petals
                double a = o.ticks * 0.35 + i * Math.PI, r = 2.4;
                Qi.fly(o.cast.level(), Qi.of(Qi.Look.SLASH, o.cast.light(), 0.8F, 7), user.getX() + Math.cos(a) * r, user.getY() + 0.8 + 0.5 * i, user.getZ() + Math.sin(a) * r, -Math.sin(a) * 0.3, 0, Math.cos(a) * 0.3);
            }
            if (o.ticks % 10 == 0) {
                if (strike(o.cast, 3.5, t -> true, 0.15, 0) > 0) sound(user, SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F);
            }
        }
    }

    /** How high above a place something can start to fall: nine blocks, less under a roof. */
    private static double sky(LivingEntity user, Vec3 place) {
        Vec3 from = place.add(0, 0.1, 0);
        var roof = user.level().clip(new ClipContext(from, place.add(0, 9.4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user));
        return roof.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? 9 : Math.max(0.1, roof.getLocation().y - place.y - 0.4);
    }

    /** The enemy ahead, or the spot the user looks at. */
    static Vec3 aim(LivingEntity user, double range) {
        LivingEntity aimed = nearestAhead(user, range);
        if (aimed != null) return aimed.position();
        Vec3 end = user.getEyePosition().add(user.getLookAngle().scale(range));
        return user.level().clip(new ClipContext(user.getEyePosition(), end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user)).getLocation();
    }

    private static List<LivingEntity> around(Ongoing o, double range) { return around(o.cast, o.place, range); }

    static List<LivingEntity> around(Cast cast, Vec3 place, double range) {
        return cast.level().getEntitiesOfClass(LivingEntity.class, new AABB(place, place).inflate(range), t -> t != cast.user && canHit(cast.user, t) && t.position().distanceTo(place) <= range);
    }

    /** A burning star comes down. A circle on the ground warns of it. */
    private static void tickStar(Ongoing o) {
        ServerLevel level = o.cast.level();
        Vec3 star = o.place.add(o.ticks * 0.35, o.ticks * 0.9, o.ticks * 0.2);
        Qi.far(level, Qi.of(Qi.Look.EMBER, 0xFF9A4A, 4), star.x, star.y, star.z, 14, 0.4, 0.4, 0.4, 0.02);
        Qi.far(level, Qi.of(Qi.Look.FLARE, 0xFFD890, 3.2F, 5), star.x, star.y, star.z, 1, 0, 0, 0, 0);
        if (o.ticks % 4 == 0) for (int i = 0; i < 20; i++) {
            double a = Math.PI * i / 10;
            level.sendParticles(Qi.of(Qi.Look.EMBER, 0xFF8A3D, 1.3F), o.place.x + Math.cos(a) * 5, o.place.y + 0.2, o.place.z + Math.sin(a) * 5, 1, 0, 0, 0, 0);
        }
        if (o.ticks > 0) return;
        Qi.far(level, Qi.of(Qi.Look.FLARE, 0xFFC070, 9, 14), o.place.x, o.place.y + 1, o.place.z, 1, 0, 0, 0, 0);
        Qi.far(level, Qi.of(Qi.Look.BEAM, 0xFF8A3D, 24, 24), o.place.x, o.place.y, o.place.z, 1, 0, 0, 0, 0);
        Qi.far(level, Qi.of(Qi.Look.CRACK, 0xFF7A30, 6, 80), o.place.x, o.place.y + 0.06, o.place.z, 1, 0, 0, 0, 0);
        Qi.send(level, Qi.of(Qi.Look.RING, 0xFF9A4A, 8, 18), o.place.x, o.place.y + 0.1, o.place.z, 1, 0, 0, 0, 0);
        Qi.send(level, Qi.of(Qi.Look.INK, 0x3A2018, 4), o.place.x, o.place.y + 1, o.place.z, 24, 2, 0.8, 2, 0.05);
        Qi.send(level, Qi.of(Qi.Look.PEBBLE, 0xFF7A30, 3), o.place.x, o.place.y + 0.5, o.place.z, 40, 2, 0.4, 2, 0.3);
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
            Qi.send(level, Qi.of(Qi.Look.RUNE, Qi.color(element), 1.6F), o.place.x, o.place.y + 1.5, o.place.z, 2, 6, 1.5, 6, 0.01);
        }
        if (o.ticks % 40 == 0) Qi.far(level, Qi.of(Qi.Look.SIGIL, o.cast.technique, Qi.color(element), (float) DOMAIN_RADIUS, 54), o.place.x, o.place.y + 0.1, o.place.z, 1, 0, 0, 0, 0);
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
    public static void clearOngoing(LivingEntity user) { ONGOING.removeIf(o -> o.cast.user == user); }

    private static void shoot(Cast cast, Vec3 direction, double speed, int kind, int pierce) {
        QiProjectile p = new QiProjectile(EndlessHeavens.QI_PROJECTILE.get(), cast.level());
        p.setup(cast, kind, pierce);
        p.setPos(cast.user.getEyePosition().subtract(0, 0.25, 0).add(direction.scale(0.6)));
        p.setDeltaMovement(direction.scale(speed));
        cast.level().addFreshEntity(p);
    }

    static int strike(Cast cast, double range, Predicate<LivingEntity> where, double knockback, double lift) {
        int hits = 0;
        for (LivingEntity target : targets(cast.user, range * size(cast))) {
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

    /** While a technique hurts somebody. The game would push them with every single hit, techniques push by themselves where they should. */
    static boolean striking;

    /** Deals the technique's damage and adds the element's effect. */
    public static boolean hit(Cast cast, LivingEntity target) {
        ServerLevel level = cast.level();
        LivingEntity user = cast.user;
        if (target == user || !canHit(user, target)) return false;
        float damage = cast.damage;
        if (cast.element == SpiritRoot.SHADOW && inCone(target, user, target.getLookAngle()) == false) damage *= 1.25F; // from behind
        if (user instanceof ServerPlayer p) damage *= Intents.sharpen(p, target);
        // Fast techniques would otherwise be swallowed by the short protection after each hit.
        target.invulnerableTime = 0;
        boolean hurt;
        striking = true;
        try {
            hurt = target.hurt(user instanceof ServerPlayer p ? level.damageSources().playerAttack(p) : level.damageSources().mobAttack(user), damage);
        } finally {
            striking = false;
        }
        if (hurt && quarrel(user, target) == 1) user.setLastHurtMob(target);
        if (!hurt) return false;
        Qi.send(level, Qi.of(Qi.Look.FLARE, Qi.color(cast.element), 0.9F), target.getX(), target.getY(0.6), target.getZ(), 1, 0.15, 0.2, 0.15, 0);
        switch (cast.element) {
            case FIRE -> target.igniteForSeconds(3);
            case ICE -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1), user);
            case WOOD -> user.heal(damage * 0.08F);
            case WATER -> { if (user instanceof ServerPlayer p) CultivationLogic.get(p).setQi(CultivationLogic.get(p).qi() + CultivationLogic.get(p).realm().flow() * 0.4F); }
            case EARTH -> user.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0, false, false, true));
            case METAL -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), user);
            case LIGHTNING -> {
                Qi.send(level, Qi.of(Qi.Look.SPARK, 0xF5E663, 1.5F), target.getX(), target.getY(0.5), target.getZ(), 9, 0.3, 0.5, 0.3, 0.05);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 5), user);
            }
            default -> { }
        }
        if (user instanceof ServerPlayer p) Intents.hit(p, cast, target, damage);
        return true;
    }

    /** Somebody who is already in the fight. What spreads by itself leaves everybody else alone. */
    public static boolean isFoe(LivingEntity user, LivingEntity t) {
        return t instanceof net.minecraft.world.entity.monster.Enemy || t instanceof Mob m && m.getTarget() == user || t == user.getLastHurtMob();
    }

    /** The closest target the user is looking at. */
    private static LivingEntity nearestAhead(LivingEntity user, double range) {
        Vec3 eye = user.getEyePosition(), look = user.getLookAngle(), end = eye.add(look.scale(range + 1));
        List<LivingEntity> ahead = targets(user, range).stream().filter(t -> t.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > 0.9).toList();
        LivingEntity best = first(user, ahead), pointed = ahead.stream().filter(t -> t.getBoundingBox().inflate(0.15).clip(eye, end).isPresent()).min(java.util.Comparator.comparingDouble(user::distanceToSqr)).orElse(null);
        return pointed != null && (quarrel(user, pointed) < 3 || quarrel(user, best) > 1) ? pointed : best; // passers-by do not catch what is meant for an enemy
    }

    /** Smaller means more: 0 the one the user has struck last, 1 who fights the user, 2 a monster, 3 somebody who only stands there. */
    static int quarrel(LivingEntity user, LivingEntity t) {
        if (user.getLastHurtMob() == t && user.tickCount - user.getLastHurtMobTimestamp() < 300) return 0;
        if (t instanceof Mob m && m.getTarget() == user || user.getLastHurtByMob() == t) return 1;
        return t instanceof net.minecraft.world.entity.monster.Enemy ? 2 : 3;
    }
    /** Whom a technique means that can only have one: whoever is in the fight comes before everybody else, then whoever is closest. */
    static LivingEntity first(LivingEntity user, List<LivingEntity> all) {
        return all.stream().min(java.util.Comparator.<LivingEntity>comparingInt(t -> quarrel(user, t)).thenComparingDouble(user::distanceToSqr)).orElse(null);
    }
    public static LivingEntity enemyFor(LivingEntity user, double range) { return foe(user, null, range); }
    /** For techniques that look for their enemy themselves: they stay with the same one, and leave people alone who have nothing to do with it. */
    static LivingEntity foe(LivingEntity user, LivingEntity before, double range) {
        if (before != null && canHit(user, before) && before.level() == user.level() && user.distanceTo(before) <= range) return before;
        LivingEntity t = first(user, targets(user, range).stream().filter(e -> user instanceof Mob || quarrel(user, e) < 3).toList());
        return t != null ? t : nearestAhead(user, range); // or whoever the user looks at
    }

    /** The user and everybody who belongs to them. */
    static List<LivingEntity> friends(LivingEntity user, AABB where) {
        return user.level().getEntitiesOfClass(LivingEntity.class, where, e -> e == user || user instanceof Player p && (e instanceof Player || e instanceof SectMember m && m.isFriendTo(p) || e instanceof Disciple d && d.isFriendTo(p)));
    }

    static List<LivingEntity> targets(LivingEntity user, double range) {
        return user.level().getEntitiesOfClass(LivingEntity.class, user.getBoundingBox().inflate(range),
                t -> canHit(user, t) && user.distanceTo(t) <= range + t.getBbWidth() / 2 && user.hasLineOfSight(t));
    }

    static boolean inCone(LivingEntity user, LivingEntity target, Vec3 look) {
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

    public static ParticleOptions aura(SpiritRoot element) { return Qi.of(element, 1); }

    static void sound(LivingEntity user, SoundEvent sound, float pitch) {
        user.level().playSound(null, user.blockPosition(), sound, user.getSoundSource(), 1F, pitch);
    }
}
