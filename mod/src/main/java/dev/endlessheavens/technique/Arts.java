package dev.endlessheavens.technique;

import static dev.endlessheavens.technique.Techniques.*;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.QiProjectile;
import dev.endlessheavens.technique.Techniques.Cast;
import dev.endlessheavens.technique.Techniques.Ongoing;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The second half of the techniques: what they do at once, and what they do while they last. */
final class Arts {
    private static final int SUNS = 9;

    private Arts() {}

    // --- At once ---

    static int cast(Cast cast) {
        LivingEntity user = cast.user();
        ServerLevel level = cast.level();
        Vec3 look = user.getLookAngle(), eye = user.getEyePosition().subtract(0, 0.25, 0), here = user.position();
        Vec3 flat = look.multiply(1, 0, 1).lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, user.getYRot()) : look.multiply(1, 0, 1).normalize();
        boolean master = cast.mastery() == Technique.MAX_MASTERY;
        int light = cast.light();
        switch (cast.technique()) {
            case GALE_KICK -> {
                sound(user, SoundEvents.BREEZE_JUMP, 1.2F);
                figure(cast, here.add(flat.scale(1.3)).add(0, 1, 0), 0.85F, 12, flat.scale(0.5));
                user.setDeltaMovement(flat.scale(master ? 1.5 : 1.15).add(0, 0.2, 0));
                user.hurtMarked = true;
                for (int i = 0; i < 10; i++) Qi.fly(level, Qi.of(Qi.Look.MIST, 0xE6F4FF, 0.8F, 14), here.x, here.y + 0.2 + 0.15 * i, here.z, flat.x * 0.2, 0, flat.z * 0.2);
                begin(new Ongoing(cast, 9, null));
                return 1;
            }
            case STONE_SPIKES -> {
                sound(user, SoundEvents.DEEPSLATE_BREAK, 0.6F);
                seal(cast, here, 0.06, 1.6F, 24);
                begin(new Ongoing(cast, master ? 24 : 15, here).going(flat));
                return 1;
            }
            case FINGER_RAY -> {
                double range = master ? 26 : 18;
                Vec3 end = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user)).getLocation();
                sound(user, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.8F);
                sound(user, SoundEvents.TRIDENT_THROW.value(), 2F);
                gate(cast, look, 1, 0.5F, 12);
                figure(cast, eye.add(look.scale(1.2)), 0.5F, 12, look.scale(0.05));
                double far = end.distanceTo(eye);
                for (double d = 1.5; d < far; d += 0.4) Qi.fly(level, Qi.of(Qi.Look.MOTE, light, 1.5F, 9), eye.x + look.x * d, eye.y + look.y * d, eye.z + look.z * d, 0, 0, 0);
                Qi.send(level, Qi.of(Qi.Look.FLARE, light, 0.9F), end.x, end.y, end.z, 1, 0, 0, 0, 0);
                List<LivingEntity> line = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), t -> canHit(user, t) && (t.getBoundingBox().inflate(0.35).contains(eye) || t.getBoundingBox().inflate(0.35).clip(eye, end).isPresent())));
                line.sort(Comparator.comparingDouble(user::distanceToSqr));
                int hits = 0;
                for (LivingEntity t : line) if (hits < (master ? 3 : 1) && hit(cast, t)) hits++;
                return hits;
            }
            case TURTLE_BREATH -> {
                sound(user, SoundEvents.TURTLE_AMBIENT_LAND, 0.6F);
                sound(user, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7F);
                seal(cast, here, 0.06, 1.8F, 100);
                figure(cast, here.add(0, 2.9, 0), 0.75F, 90, flat.scale(0.002));
                user.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, master ? 2 : 1, false, false, true));
                user.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1, false, false, true));
                begin(new Ongoing(cast, 101, null));
                return 0;
            }
            case TIGER_CLAWS -> {
                sound(user, SoundEvents.OCELOT_HURT, 0.5F);
                gate(cast, look, 1.2, 1, 18);
                begin(new Ongoing(cast, 16, null));
                return 1;
            }
            case CLOUD_HANDS -> {
                sound(user, SoundEvents.WOOL_PLACE, 0.6F);
                sound(user, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.4F);
                int ticks = 60 + 20 * cast.mastery();
                seal(cast, here, 0.06, 2.4F, 40);
                figure(cast, here.add(flat.scale(1.25)).add(0, 1.2, 0), 1.1F, ticks, flat.scale(0.002));
                begin(new Ongoing(cast, ticks, null));
                return 1;
            }
            case FROZEN_MOON -> {
                double range = master ? 8.5 : 6.5;
                sound(user, SoundEvents.GLASS_BREAK, 0.5F);
                sound(user, SoundEvents.POWDER_SNOW_BREAK, 0.6F);
                seal(cast, here, 0.06, (float) range * 0.6F, 40);
                figure(cast, here.add(flat.scale(5)).add(0, 3.8, 0), 1.6F, 34, flat.scale(0.002).add(0, 0.012, 0));
                Qi.send(level, Qi.of(Qi.Look.RING, light, (float) range, 18), here.x, here.y + 0.09, here.z, 1, 0, 0, 0, 0);
                Qi.send(level, Qi.of(Qi.Look.FROST, 0xE8F8FF, 1.6F), here.x, here.y + 1, here.z, 110, range / 2.4, 0.6, range / 2.4, 0.03);
                return strike(cast, range, t -> {
                    t.setTicksFrozen(Math.max(t.getTicksFrozen(), 240));
                    slow(user, t, 4, 70);
                    return true;
                }, 0.1, 0);
            }
            case THOUSAND_FISTS -> {
                sound(user, SoundEvents.PLAYER_ATTACK_STRONG, 1.2F);
                gate(cast, look, 1.2, 1, 26);
                begin(new Ongoing(cast, master ? 33 : 24, null));
                return 1;
            }
            case SPIRIT_CHAINS -> {
                sound(user, SoundEvents.CHAIN_PLACE, 0.6F);
                seal(cast, here, 0.06, 2, 30);
                List<LivingEntity> near = targets(user, 14);
                near.sort(Comparator.<LivingEntity>comparingInt(t -> Techniques.quarrel(user, t)).thenComparingDouble(user::distanceToSqr));
                Ongoing o = new Ongoing(cast, master ? 90 : 60, here);
                for (LivingEntity t : near) if (o.held.size() < (master ? 5 : 3) && hit(cast, t)) seize(o, t, 0.75F * Math.max(1, t.getBbWidth()));
                begin(o);
                return o.held.size();
            }
            case WHIRLWIND -> {
                Vec3 at = aim(user, 18);
                sound(user, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.7F);
                seal(cast, at, 0.07, 3, 80);
                giant(cast, at.add(0, 2.4, 0), 2.4F, master ? 110 : 80, flat.scale(0.002));
                begin(new Ongoing(cast, master ? 110 : 80, at));
                return 1;
            }
            case CRANE_DIVE -> {
                Vec3 way = aim(user, 14).subtract(here);
                sound(user, SoundEvents.PARROT_FLY, 0.6F);
                sound(user, SoundEvents.ENDER_DRAGON_FLAP, 1.5F);
                figure(cast, here.add(0, 1.3, 0), 1.3F, 30, flat.scale(0.002));
                Qi.send(level, Qi.of(Qi.Look.MIST, 0xF4F8FF, 1.2F), here.x, here.y + 0.3, here.z, 20, 0.5, 0.1, 0.5, 0.06);
                user.setDeltaMovement(way.x / 9, 0.82 + Math.clamp(way.y * 0.06, 0, 0.5), way.z / 9);
                user.hurtMarked = true;
                begin(new Ongoing(cast, 60, null));
                return 1;
            }
            case SOUL_CHIME -> {
                double range = master ? 11 : 8;
                sound(user, SoundEvents.BELL_RESONATE, 1.6F);
                sound(user, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F);
                figure(cast, here.add(flat.scale(2.2)).add(0, 2.9, 0), 1, 46, flat.scale(0.002));
                seal(cast, here, 0.06, 2.4F, 40);
                for (int i = 0; i < 3; i++) Qi.send(level, Qi.of(Qi.Look.RING, light, (float) range * (0.4F + 0.3F * i), 14 + 8 * i), here.x, here.y + 0.1 + 0.6 * i, here.z, 1, 0, 0, 0, 0);
                return strike(cast, range, t -> {
                    t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1), user);
                    slow(user, t, 1, 80);
                    if (t instanceof Player) t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0), user);
                    else if (t instanceof Mob m) { // forgets for a moment whom it wanted
                        m.setTarget(null);
                        m.getNavigation().stop();
                    }
                    return true;
                }, 0, 0);
            }
            case PHOENIX_FLIGHT -> {
                sound(user, SoundEvents.BLAZE_SHOOT, 0.6F);
                sound(user, SoundEvents.PARROT_IMITATE_PHANTOM, 0.6F);
                gate(cast, look, 1.2, 1.6F, 24);
                Vec3 from = eye.add(look.scale(1.8));
                int ticks = reach(user, from, look, master ? 30 : 22, 0.95);
                giant(cast, from, 1.9F, ticks, look.scale(0.95));
                begin(new Ongoing(cast, ticks, from).going(look.scale(0.95)));
                return 1;
            }
            case BLACK_TORTOISE -> {
                int ticks = master ? 320 : 220;
                sound(user, SoundEvents.CONDUIT_ACTIVATE, 0.6F);
                giant(cast, here.add(0, 5.4, 0), 2, ticks, flat.scale(0.002));
                begin(new Ongoing(cast, ticks, here));
                return 0;
            }
            case THUNDER_DRUM -> {
                giant(cast, here.add(flat.scale(5)).add(0, 3.4, 0), 1.6F, 44, flat.scale(0.002));
                seal(cast, here, 0.06, 3, 46);
                begin(new Ongoing(cast, master ? 41 : 29, here));
                return 1;
            }
            case HEAVEN_PALM -> {
                Vec3 at = aim(user, 24);
                sound(user, SoundEvents.BEACON_POWER_SELECT, 0.7F);
                seal(cast, at, 14, 3.6F, 26);
                seal(cast, at, 0.09, master ? 5 : 4, 30);
                giant(cast, at.add(0, 13.4, 0), 3, 17, flat.scale(0.002).add(0, -0.78, 0));
                begin(new Ongoing(cast, 17, at).going(flat));
                return 1;
            }
            case VOID_SWALLOW -> {
                Vec3 at = aim(user, 20);
                sound(user, SoundEvents.PORTAL_TRIGGER, 1.5F);
                seal(cast, at, 0.08, 4, 50);
                giant(cast, at.add(0, 2, 0), 1.7F, 46, flat.scale(0.002));
                begin(new Ongoing(cast, 46, at));
                return 1;
            }
            case WHITE_TIGER -> {
                sound(user, SoundEvents.RAVAGER_ROAR, 1.5F);
                Vec3 from = here.add(flat.scale(2));
                int ticks = reach(user, from.add(0, 1.4, 0), flat, master ? 32 : 24, 0.9);
                seal(cast, from, 0.06, 2.4F, 26);
                giant(cast, from.add(0, 1.75, 0), 1.8F, ticks, flat.scale(0.9));
                begin(new Ongoing(cast, ticks, from).going(flat.scale(0.9)));
                return 1;
            }
            case AZURE_DRAGON -> {
                Vec3 at = aim(user, 22);
                int ticks = master ? 124 : 84;
                sound(user, SoundEvents.ENDER_DRAGON_GROWL, 1.3F);
                seal(cast, at, 0.08, 5, ticks);
                giant(cast, at.add(0, 6.4, 0), 3.6F, ticks, flat.scale(0.002));
                Qi.send(level, Qi.of(Qi.Look.INK, 0x303850, 3, ticks), at.x, at.y + 8.4, at.z, 24, 3, 0.4, 3, 0.01);
                begin(new Ongoing(cast, ticks, at));
                return 1;
            }
            case MOUNTAIN_SEAL -> {
                Vec3 at = aim(user, 24);
                sound(user, SoundEvents.BEACON_POWER_SELECT, 0.5F);
                seal(cast, at, 0.09, master ? 6 : 5, 34);
                giant(cast, at.add(0, 15.6, 0), 3.2F, 15, flat.scale(0.002).add(0, -0.86, 0));
                begin(new Ongoing(cast, 15, at).going(flat));
                return 1;
            }
            case STILL_WORLD -> {
                int ticks = master ? 140 : 100;
                sound(user, SoundEvents.BEACON_DEACTIVATE, 0.6F);
                sound(user, SoundEvents.BELL_RESONATE, 0.5F);
                giant(cast, here.add(flat.scale(6)).add(0, 4, 0), 1.6F, ticks, flat.scale(0.002));
                Qi.far(level, Qi.of(Qi.Look.SIGIL, cast.technique(), light, 12, ticks), here.x, here.y + 0.09, here.z, 1, 0, 0, 0, 0);
                begin(new Ongoing(cast, ticks, here));
                return 0;
            }
            case HEAVEN_SEVERING -> {
                float size = master ? 14 : 11;
                sound(user, SoundEvents.TRIDENT_THUNDER.value(), 0.6F);
                Vec3 hilt = here.add(flat.scale(2.6)).add(0, 1.4, 0);
                seal(cast, here, 0.06, 3.4F, 40);
                giant(cast, hilt.add(0, 0.9 * size, 0), size, 26, flat.scale(0.002));
                begin(new Ongoing(cast, 15, here).going(flat));
                return 1;
            }
            case NINE_SUNS -> {
                sound(user, SoundEvents.BEACON_ACTIVATE, 0.6F);
                seal(cast, here, 0.06, 4, 100);
                Ongoing o = new Ongoing(cast, 27 + 8 * SUNS, here);
                o.foe = Techniques.foe(user, null, 22);
                for (int i = 0; i < SUNS; i++) giant(cast, sun(here, i), 0.85F, 20 + 8 * i, flat.scale(0.002));
                begin(o);
                return 1;
            }
            case WORLD_TURNING -> {
                sound(user, SoundEvents.END_PORTAL_SPAWN, 0.6F);
                giant(cast, here.add(flat.scale(13)).add(0, 13, 0), 5, 46, flat.scale(0.002));
                Qi.far(level, Qi.of(Qi.Look.SIGIL, cast.technique(), light, 15, 50), here.x, here.y + 0.1, here.z, 1, 0, 0, 0, 0);
                begin(new Ongoing(cast, 39, here));
                return 1;
            }
            case STEAM_BURST -> {
                double range = master ? 9 : 6.5;
                sound(user, SoundEvents.FIRE_EXTINGUISH, 0.6F);
                figure(cast, ground(level, here.add(flat.scale(2.2))).add(0, 1.1, 0), 1.1F, 26, flat.scale(0.002));
                for (int i = 0; i < 46; i++) {
                    Vec3 way = look.add(user.getRandom().nextGaussian() * 0.24, user.getRandom().nextGaussian() * 0.16, user.getRandom().nextGaussian() * 0.24).normalize().scale(0.5 + user.getRandom().nextDouble() * 0.5);
                    Qi.fly(level, Qi.of(Qi.Look.MIST, 0xF2F8FA, 2), eye.x + look.x, eye.y + look.y, eye.z + look.z, way.x, way.y, way.z);
                }
                return strike(cast, range, t -> {
                    if (!inCone(user, t, look)) return false;
                    t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0), user);
                    slow(user, t, 1, 60);
                    return true;
                }, 0.9, 0.1);
            }
            case MOLTEN_BLADE -> {
                double range = master ? 7 : 5.5;
                sound(user, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F);
                sound(user, SoundEvents.BLAZE_SHOOT, 0.7F);
                figure(cast, here.add(0, 1.1, 0), (float) range / 2, 13, flat.scale(0.002));
                for (int i = 0; i < 26; i++) {
                    double a = Math.atan2(flat.z, flat.x) + (i / 25.0 - 0.5) * 3;
                    Qi.send(level, Qi.of(Qi.Look.EMBER, 0xFF7A30, 2), here.x + Math.cos(a) * range * 0.75, here.y + 1.1, here.z + Math.sin(a) * range * 0.75, 3, 0.4, 0.1, 0.4, 0.04);
                }
                return strike(cast, range, t -> {
                    if (t.position().subtract(here).multiply(1, 0, 1).normalize().dot(flat) < 0.05 && user.distanceTo(t) > 1.6) return false;
                    t.igniteForSeconds(6);
                    return true;
                }, 0.7, 0.1);
            }
            case THORN_GARDEN -> {
                Vec3 at = aim(user, 15);
                int ticks = master ? 130 : 80;
                sound(user, SoundEvents.SWEET_BERRY_BUSH_PLACE, 0.6F);
                seal(cast, at, 0.07, 3.6F, ticks);
                giant(cast, at.add(0, 1.8, 0), 1.8F, ticks, flat.scale(0.002));
                begin(new Ongoing(cast, ticks, at));
                return 1;
            }
            case ANCIENT_ROOTS -> {
                Vec3 at = aim(user, 17);
                double range = master ? 5.5 : 4;
                sound(user, SoundEvents.ROOTED_DIRT_BREAK, 0.5F);
                sound(user, SoundEvents.WOOD_BREAK, 0.5F);
                seal(cast, at, 0.07, (float) range, 60);
                giant(cast, at.add(0, 1.6, 0), 1.6F, 64, flat.scale(0.002));
                dust(level, at, range, Blocks.ROOTED_DIRT);
                Ongoing o = new Ongoing(cast, master ? 80 : 60, at);
                for (LivingEntity t : around(cast, at, range)) if (hit(cast, t)) o.held.add(t);
                begin(o);
                return o.held.size();
            }
            case SWALLOWING_MIRE -> {
                Vec3 at = aim(user, 17);
                int ticks = master ? 140 : 100;
                sound(user, SoundEvents.MUD_BREAK, 0.5F);
                seal(cast, at, 0.07, 4, ticks);
                giant(cast, at.add(0, 1.6, 0), 1.7F, ticks, flat.scale(0.002));
                begin(new Ongoing(cast, ticks, at));
                return 1;
            }
            default -> { return 0; }
        }
    }

    // --- While it lasts ---

    /** Returns whether this was one of the techniques here. */
    static boolean tick(Ongoing o) {
        Cast cast = o.cast;
        LivingEntity user = cast.user();
        ServerLevel level = cast.level();
        boolean master = cast.mastery() == Technique.MAX_MASTERY;
        int age = o.age++, light = cast.light();
        Vec3 look = user.getLookAngle(), here = user.position();
        switch (cast.technique()) {
            case GALE_KICK -> {
                user.resetFallDistance();
                for (LivingEntity t : around(cast, here.add(0, 0.5, 0), 2.1)) if (o.seen.add(t.getId()) && hit(cast, t)) {
                    t.knockback(1.5, -look.x, -look.z);
                    lift(t, 0.25);
                }
            }
            case STONE_SPIKES -> {
                if (age % 3 != 0) return true;
                Vec3 at = ground(level, o.place.add(o.way.scale(2 + age / 3 * 1.7)));
                figure(cast, at.add(0, 1, 0), 1, 26, o.way.scale(0.002));
                dust(level, at, 0.8, Blocks.STONE);
                level.playSound(null, BlockPos.containing(at), SoundEvents.POINTED_DRIPSTONE_LAND, SoundSource.PLAYERS, 1, 0.7F);
                for (LivingEntity t : around(cast, at, 1.7)) if (o.seen.add(t.getId()) && hit(cast, t)) lift(t, 0.55);
            }
            case TURTLE_BREATH -> {
                if (age % 4 == 0) Qi.send(level, Qi.of(Qi.Look.GATHER, light, 1.1F), here.x, here.y + 1, here.z, 4, 0.2, 0.3, 0.2, 2);
                if (age % 20 != 19) return true;
                if (user instanceof ServerPlayer p) {
                    Cultivation c = CultivationLogic.get(p);
                    c.setQi(c.qi() + c.maxQi() * (0.07F + 0.01F * cast.mastery()));
                    c.setDeviation(c.deviation() - 1);
                } else user.heal(user.getMaxHealth() * 0.04F);
            }
            case TIGER_CLAWS -> {
                if (age % 5 != 0) return true;
                Vec3 side = new Vec3(-look.z, 0, look.x).scale((age / 5 % 2 - 0.5) * 1.1), at = user.getEyePosition().add(look.scale(1.9)).add(side).subtract(0, 0.2, 0);
                figure(cast, at, 1, 8, look.scale(0.12));
                sound(user, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F + 0.15F * (age / 5));
                strike(cast, master ? 6 : 4.5, t -> inCone(user, t, look), 0.15, 0);
            }
            case CLOUD_HANDS -> {
                for (Projectile shot : level.getEntitiesOfClass(Projectile.class, user.getBoundingBox().inflate(4.5), s -> s.getOwner() != user && !s.onGround() && s.getDeltaMovement().lengthSqr() > 0.01)) {
                    Vec3 back = shot.getOwner() != null ? shot.getOwner().getEyePosition().subtract(shot.position()).normalize() : shot.position().subtract(user.getEyePosition()).normalize();
                    shot.setDeltaMovement(back.scale(shot.getDeltaMovement().length()));
                    if (shot instanceof QiProjectile q) q.turn(cast);
                    else shot.setOwner(user);
                    shot.hurtMarked = true;
                    Qi.send(level, Qi.of(Qi.Look.RING, light, 0.9F, 10), shot.getX(), shot.getY(), shot.getZ(), 1, 0, 0, 0, 0);
                    sound(user, SoundEvents.SHIELD_BLOCK, 1.5F);
                }
                if (age % 3 == 0) Qi.send(level, Qi.of(Qi.Look.MIST, 0xF0F6FF, 0.9F), here.x, here.y + 1, here.z, 2, 0.8, 0.4, 0.8, 0.02);
                if (age % 10 == 0) for (LivingEntity t : targets(user, 3)) {
                    if (age % 20 == 0) hit(cast, t);
                    Vec3 away = t.position().subtract(here);
                    t.knockback(0.9, -away.x, -away.z);
                }
            }
            case THOUSAND_FISTS -> {
                if (age % 3 != 0) return true;
                Vec3 at = user.getEyePosition().add(look.scale(1.5)).add(user.getRandom().nextGaussian() * 0.3, user.getRandom().nextGaussian() * 0.2 - 0.3, user.getRandom().nextGaussian() * 0.3);
                figure(cast, at, 0.85F, 8, look.scale(0.36));
                sound(user, SoundEvents.PLAYER_ATTACK_STRONG, 0.9F + 0.04F * age);
                strike(cast, master ? 6 : 4.5, t -> inCone(user, t, look), 0.05, 0);
            }
            case SPIRIT_CHAINS, ANCIENT_ROOTS -> {
                o.held.removeIf(t -> !t.isAlive() || t.level() != level);
                for (LivingEntity t : o.held) hold(user, t);
                if (age % 20 == 0 && !o.held.isEmpty()) level.playSound(null, o.held.getFirst().blockPosition(), cast.technique() == Technique.SPIRIT_CHAINS ? SoundEvents.CHAIN_STEP : SoundEvents.ROOTED_DIRT_STEP, SoundSource.PLAYERS, 1, 0.8F);
            }
            case WHIRLWIND -> {
                pull(cast, o.place, 6, 0.1, 0.09, 2.6);
                if (age % 2 == 0) Qi.send(level, Qi.of(Qi.Look.MIST, 0xE8F2F8, 1.4F), o.place.x, o.place.y + 0.3, o.place.z, 3, 1.4, 0.1, 1.4, 0.04);
                if (age % 20 == 0) level.playSound(null, BlockPos.containing(o.place), SoundEvents.BREEZE_WHIRL, SoundSource.PLAYERS, 1.2F, 0.8F);
                if (age % 10 == 5) for (LivingEntity t : around(cast, o.place, 4.5)) hit(cast, t);
            }
            case CRANE_DIVE -> {
                user.resetFallDistance();
                if (age < 5 || !user.onGround() && !user.isInWater() && o.ticks > 0) return true;
                o.ticks = 0;
                double range = master ? 5 : 3.8;
                sound(user, SoundEvents.MACE_SMASH_GROUND, 1.1F);
                Qi.send(level, Qi.of(Qi.Look.RING, light, (float) range + 0.6F, 14), here.x, here.y + 0.08, here.z, 1, 0, 0, 0, 0);
                Qi.send(level, Qi.of(Qi.Look.CRACK, light, (float) range * 0.7F, 40), here.x, here.y + 0.05, here.z, 1, 0, 0, 0, 0);
                Qi.send(level, Qi.of(Qi.Look.MIST, 0xF4F8FF, 1.4F), here.x, here.y + 0.3, here.z, 26, range / 2.5, 0.1, range / 2.5, 0.08);
                strike(cast, range, t -> true, 0.8, 0.35);
                o.done = true;
            }
            case PHOENIX_FLIGHT, WHITE_TIGER -> {
                boolean bird = cast.technique() == Technique.PHOENIX_FLIGHT;
                Vec3 at = o.place.add(o.way.scale(age));
                if (bird) {
                    Qi.send(level, Qi.of(Qi.Look.EMBER, 0xFF8A3D, 2.4F), at.x, at.y, at.z, 9, 0.9, 0.3, 0.9, 0.03);
                    Qi.send(level, Qi.of(Qi.Look.WISP, 0xFF5A24, 1.8F), at.x, at.y, at.z, 3, 0.6, 0.2, 0.6, 0.02);
                } else {
                    Qi.send(level, Qi.of(Qi.Look.MIST, 0xF0F4FF, 1.5F), at.x, at.y + 0.3, at.z, 5, 0.8, 0.1, 0.8, 0.03);
                    if (age % 5 == 0) level.playSound(null, BlockPos.containing(at), SoundEvents.RAVAGER_STEP, SoundSource.PLAYERS, 1.2F, 0.8F);
                }
                for (LivingEntity t : around(cast, bird ? at.subtract(0, 0.8, 0) : at.add(0, 0.5, 0), 3)) if (o.seen.add(t.getId()) && hit(cast, t)) {
                    if (bird) t.igniteForSeconds(6);
                    else {
                        t.knockback(1.7, -o.way.x, -o.way.z);
                        lift(t, 0.35);
                    }
                }
                if (o.ticks > 0) return true;
                Qi.send(level, Qi.of(Qi.Look.FLARE, light, 2.6F), at.x, at.y + 0.8, at.z, 1, 0, 0, 0, 0);
                if (bird) level.playSound(null, BlockPos.containing(at), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1, 0.7F);
            }
            case BLACK_TORTOISE -> {
                if (age % 40 == 0) Qi.far(level, Qi.of(Qi.Look.SIGIL, cast.technique(), light, 5.5F, 54), o.place.x, o.place.y + 0.08, o.place.z, 1, 0, 0, 0, 0);
                if (age % 10 != 0) return true;
                for (LivingEntity e : friends(user, new AABB(o.place, o.place).inflate(5.5))) {
                    e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 1, true, false));
                    e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
                }
                for (LivingEntity t : around(cast, o.place, 6)) {
                    Vec3 away = t.position().subtract(o.place);
                    t.knockback(1, -away.x, -away.z);
                    slow(user, t, 1, 40);
                }
            }
            case THUNDER_DRUM -> {
                if (age % 12 != 3) return true;
                double range = 5 + 2 * (age / 12);
                level.playSound(null, BlockPos.containing(here), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 3, 0.7F);
                level.playSound(null, BlockPos.containing(here), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.8F, 1.3F);
                Qi.send(level, Qi.of(Qi.Look.RING, light, (float) range, 12), here.x, here.y + 0.1, here.z, 1, 0, 0, 0, 0);
                for (int i = 0; i < 40; i++) {
                    double a = Math.PI * i / 20;
                    Qi.send(level, Qi.of(Qi.Look.SPARK, light, 2), here.x + Math.cos(a) * range * 0.8, here.y + 0.6, here.z + Math.sin(a) * range * 0.8, 1, 0.2, 0.4, 0.2, 0);
                }
                strike(cast, range, t -> true, 0.7, 0.1);
            }
            case HEAVEN_PALM -> {
                if (o.ticks > 0) return true;
                double range = master ? 5.5 : 4.2;
                giant(cast, o.place.add(0, 0.7, 0), 3, 16, o.way.scale(0.002));
                crash(cast, o.place, range);
                for (LivingEntity t : around(cast, o.place, range)) if (hit(cast, t)) slow(user, t, 3, 60);
            }
            case MOUNTAIN_SEAL -> {
                if (o.ticks > 0) return true;
                double range = master ? 6.5 : 5;
                giant(cast, o.place.add(0, 3.1, 0), 3.2F, 34, o.way.scale(0.002));
                crash(cast, o.place, range);
                for (LivingEntity t : around(cast, o.place, range)) if (hit(cast, t)) {
                    slow(user, t, 5, 80);
                    t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 1), user);
                }
            }
            case VOID_SWALLOW -> {
                pull(cast, o.place.add(0, 0.6, 0), 9, 0.17, 0.02, 1.2);
                Qi.send(level, Qi.of(Qi.Look.GATHER, light, 1.4F), o.place.x, o.place.y + 2, o.place.z, 5, 0.1, 0.1, 0.1, 6);
                if (age % 15 == 0) level.playSound(null, BlockPos.containing(o.place), SoundEvents.PORTAL_AMBIENT, SoundSource.PLAYERS, 1, 0.5F);
                if (o.ticks > 0) return true;
                Qi.far(level, Qi.of(Qi.Look.FLARE, light, 6, 12), o.place.x, o.place.y + 1.6, o.place.z, 1, 0, 0, 0, 0);
                Qi.send(level, Qi.of(Qi.Look.INK, 0x2A1840, 2.4F), o.place.x, o.place.y + 1.4, o.place.z, 26, 1.2, 0.8, 1.2, 0.1);
                Qi.send(level, Qi.of(Qi.Look.RING, light, 6, 14), o.place.x, o.place.y + 0.1, o.place.z, 1, 0, 0, 0, 0);
                level.playSound(null, BlockPos.containing(o.place), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2F, 0.6F);
                for (LivingEntity t : around(cast, o.place, master ? 6 : 4.5)) if (hit(cast, t)) {
                    Vec3 away = t.position().subtract(o.place);
                    t.knockback(1.2, -away.x, -away.z);
                    lift(t, 0.4);
                }
            }
            case AZURE_DRAGON -> {
                if (age % 3 == 0) Qi.send(level, Qi.of(Qi.Look.SPARK, 0xDCEBFF, 2), o.place.x, o.place.y + 6.4, o.place.z, 3, 2.4, 0.6, 2.4, 0);
                if (age % 10 != 9) return true;
                List<LivingEntity> below = around(cast, o.place, 8);
                LivingEntity t = o.foe != null && below.contains(o.foe) ? o.foe : (o.foe = Techniques.first(user, below));
                if (t == null) return true;
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                bolt.moveTo(t.position());
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
                hit(cast, t);
            }
            case STILL_WORLD -> {
                for (Projectile shot : level.getEntitiesOfClass(Projectile.class, new AABB(o.place, o.place).inflate(14), s -> s.getOwner() != user)) {
                    shot.setDeltaMovement(shot.getDeltaMovement().scale(0.4));
                    shot.hurtMarked = true;
                }
                List<LivingEntity> all = around(cast, o.place, 14);
                for (LivingEntity t : all) hold(user, t);
                if (age % 10 == 0) for (LivingEntity t : all) t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 30, 3), user);
                if (age % 20 == 0) level.playSound(null, BlockPos.containing(o.place), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1.6F, 0.6F);
            }
            case HEAVEN_SEVERING -> {
                if (o.ticks > 0) return true;
                double range = master ? 28 : 22;
                level.playSound(null, BlockPos.containing(o.place), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 3, 1.4F);
                level.playSound(null, BlockPos.containing(o.place), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5F, 0.6F);
                for (double d = 2; d < range; d += 2) {
                    Vec3 at = ground(level, o.place.add(o.way.scale(d)));
                    Qi.far(level, Qi.of(Qi.Look.CRACK, light, 2.2F, 70), at.x, at.y + 0.05, at.z, 1, 0, 0, 0, 0);
                    Qi.send(level, Qi.of(Qi.Look.WISP, light, 2.4F), at.x, at.y + 0.5, at.z, 6, 0.4, 0.6, 0.4, 0.08);
                    if ((int) d % 4 == 0) dust(level, at, 0.8, Blocks.STONE);
                }
                Vec3 end = o.place.add(o.way.scale(range));
                for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, new AABB(o.place, end).inflate(3, 5, 3), t -> canHit(user, t))) {
                    Vec3 to = t.position().subtract(o.place);
                    double ahead = to.x * o.way.x + to.z * o.way.z, beside = Math.abs(to.x * o.way.z - to.z * o.way.x);
                    if (ahead > 0 && ahead < range && beside < 2.3 + t.getBbWidth() / 2 && hit(cast, t)) lift(t, 0.4);
                }
            }
            case NINE_SUNS -> {
                int n = age - 19, i = n / 8;
                if (n >= 0 && n % 8 == 0 && i < SUNS) { // this one falls
                    o.foe = Techniques.foe(user, o.foe, 22);
                    o.mark = o.foe == null ? ground(level, aim(user, 22)) : o.foe.position();
                    Vec3 from = sun(o.place, i);
                    giant(cast, from, 0.85F, 7, o.mark.subtract(from).scale(1 / 6.0));
                    level.playSound(null, BlockPos.containing(from), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.6F, 0.6F);
                }
                if (n < 0 || n % 8 != 6 || i >= SUNS || o.mark == null) return true;
                Qi.far(level, Qi.of(Qi.Look.FLARE, 0xFFD070, 4, 10), o.mark.x, o.mark.y + 0.8, o.mark.z, 1, 0, 0, 0, 0);
                Qi.send(level, Qi.of(Qi.Look.RING, light, 3.6F, 12), o.mark.x, o.mark.y + 0.1, o.mark.z, 1, 0, 0, 0, 0);
                Qi.send(level, Qi.of(Qi.Look.EMBER, 0xFF8A3D, 2.4F), o.mark.x, o.mark.y + 0.6, o.mark.z, 26, 1.1, 0.5, 1.1, 0.08);
                level.playSound(null, BlockPos.containing(o.mark), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 1.1F);
                for (LivingEntity t : around(cast, o.mark, 3.2)) if (hit(cast, t)) t.igniteForSeconds(5);
            }
            case WORLD_TURNING -> {
                double range = master ? 18 : 14;
                List<LivingEntity> all = around(cast, o.place, range + 6);
                if (age < 30) for (LivingEntity t : all) if (t.position().multiply(1, 0, 1).distanceTo(o.place.multiply(1, 0, 1)) < range) { // up becomes down
                    t.setDeltaMovement(t.getDeltaMovement().x * 0.5, t.getY() < o.place.y + 7 ? 0.32 : 0.02, t.getDeltaMovement().z * 0.5);
                    t.hurtMarked = true;
                    t.resetFallDistance();
                    o.seen.add(t.getId());
                }
                if (age % 3 == 0 && age < 30) Qi.send(level, Qi.of(Qi.Look.PEBBLE, 0xB09A7A, 2), o.place.x, o.place.y + 0.4, o.place.z, 16, range / 2, 0.3, range / 2, 0.5);
                if (age == 30) for (LivingEntity t : all) if (o.seen.contains(t.getId())) {
                    t.setDeltaMovement(0, -2.4, 0);
                    t.hurtMarked = true;
                }
                if (o.ticks > 0) return true;
                crash(cast, o.place, range);
                for (LivingEntity t : all) if (o.seen.contains(t.getId())) {
                    t.resetFallDistance(); // the blow is all there is
                    hit(cast, t);
                    slow(user, t, 2, 80);
                }
            }
            case THORN_GARDEN -> {
                if (age % 4 == 0) Qi.send(level, Qi.of(Qi.Look.LEAF, 0x7FB060, 1.3F), o.place.x, o.place.y + 0.6, o.place.z, 4, 1.8, 0.4, 1.8, 0.02);
                if (age % 10 != 5) return true;
                level.playSound(null, BlockPos.containing(o.place), SoundEvents.SWEET_BERRY_BUSH_BREAK, SoundSource.PLAYERS, 1, 0.7F);
                for (LivingEntity t : around(cast, o.place, 4)) if (hit(cast, t)) slow(user, t, 2, 20);
            }
            case SWALLOWING_MIRE -> {
                if (age % 6 == 0) dust(level, o.place, 3.4, Blocks.MUD);
                for (LivingEntity t : around(cast, o.place, 4.5)) {
                    slow(user, t, 5, 12);
                    t.setDeltaMovement(t.getDeltaMovement().multiply(0.4, t.getDeltaMovement().y > 0 ? 0.2 : 1, 0.4));
                    t.hurtMarked = true;
                    if (age % 20 == 10) hit(cast, t);
                }
                if (age % 20 == 10) level.playSound(null, BlockPos.containing(o.place), SoundEvents.MUD_STEP, SoundSource.PLAYERS, 1.4F, 0.5F);
            }
            default -> { return false; }
        }
        return true;
    }

    // --- What many of them need ---

    /** Where the suns wait above their master. */
    private static Vec3 sun(Vec3 here, int i) { return here.add(Math.cos(i * Math.PI * 2 / SUNS) * 9, 6.4 + 0.7 * (i % 2), Math.sin(i * Math.PI * 2 / SUNS) * 9); }

    /** How many ticks something can fly before it meets a wall. */
    private static int reach(LivingEntity user, Vec3 from, Vec3 way, double far, double speed) {
        double free = user.level().clip(new ClipContext(from, from.add(way.scale(far)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user)).getLocation().distanceTo(from);
        return Math.max(4, (int) (free / speed));
    }

    /** The top of the ground near this place, a little above or below. */
    static Vec3 ground(ServerLevel level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at.x, at.y + 0.2, at.z);
        for (int i : new int[] {0, -1, 1, -2, 2, -3, 3}) {
            BlockPos q = pos.above(i);
            var floor = level.getBlockState(q.below()).getCollisionShape(level, q.below());
            if (!floor.isEmpty() && level.getBlockState(q).getCollisionShape(level, q).isEmpty()) return new Vec3(at.x, q.getY() - 1 + floor.max(net.minecraft.core.Direction.Axis.Y), at.z);
        }
        return at;
    }

    private static void dust(ServerLevel level, Vec3 at, double wide, Block block) { level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState()), at.x, at.y + 0.3, at.z, (int) (14 + wide * 8), wide / 2, 0.2, wide / 2, 0.2); }

    /** Something very heavy has come down. */
    private static void crash(Cast cast, Vec3 at, double range) {
        ServerLevel level = cast.level();
        Qi.far(level, Qi.of(Qi.Look.CRACK, cast.light(), (float) range, 80), at.x, at.y + 0.06, at.z, 1, 0, 0, 0, 0);
        Qi.far(level, Qi.of(Qi.Look.RING, cast.light(), (float) range + 1.5F, 16), at.x, at.y + 0.1, at.z, 1, 0, 0, 0, 0);
        Qi.send(level, Qi.of(Qi.Look.MIST, 0xE8E0D0, 2.4F), at.x, at.y + 0.4, at.z, 30, range / 2, 0.2, range / 2, 0.1);
        dust(level, at, Math.min(range, 8), Blocks.STONE);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 2, 0.6F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1, 0.6F);
    }

    private static void slow(LivingEntity user, LivingEntity t, int level, int ticks) { t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level), user); }

    private static void lift(LivingEntity t, double up) {
        t.setDeltaMovement(t.getDeltaMovement().add(0, up * 0.7, 0));
        t.hurtMarked = true;
    }

    /** Cannot leave. Players are slowed down instead, because nothing is worse than not being able to do anything. */
    private static void hold(LivingEntity user, LivingEntity t) {
        slow(user, t, t instanceof Player ? 3 : 9, 12);
        if (t instanceof Player) return;
        t.setDeltaMovement(0, Math.min(0, t.getDeltaMovement().y), 0);
        if (t instanceof Mob m) m.getNavigation().stop();
    }

    private static void seize(Ongoing o, LivingEntity t, float size) {
        o.held.add(t);
        figure(o.cast, t.position().add(0, t.getBbHeight() * 0.5, 0), size, o.ticks, new Vec3(0.002, 0, 0));
    }

    /** Towards the middle, and up to a certain height. */
    private static void pull(Cast cast, Vec3 to, double range, double strength, double up, double high) {
        for (LivingEntity t : around(cast, to, range)) {
            Vec3 way = to.subtract(t.position()).multiply(1, 0, 1);
            double part = t instanceof Player ? 0.5 : 1;
            way = way.lengthSqr() < 0.6 ? Vec3.ZERO : way.normalize().scale(strength * part);
            t.setDeltaMovement(t.getDeltaMovement().scale(0.9).add(way.x, t.getY() < to.y + high ? up * part : 0, way.z));
            t.hurtMarked = true;
            t.resetFallDistance();
        }
    }
}
