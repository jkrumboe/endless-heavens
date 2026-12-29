package dev.endlessheavens.cultivation;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.PlayerDouble;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.technique.Technique;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** What a Nascent Soul can do: leave the body, and survive its death once a day. Also the last enemy of a high breakthrough. */
public final class Soul {
    private static final double MAX_DISTANCE = 90;
    private static final float COST_PER_TICK = 5;
    private static final long RECOVERY = 24000;

    private Soul() {}

    // --- Leaving the body ---

    public static void toggle(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        if (c.bodyPlace != null) {
            back(p, 0);
            return;
        }
        if (c.realm().ordinal() < Realm.NASCENT_SOUL.ordinal()) {
            CultivationLogic.hint(p, "soul_realm");
            return;
        }
        if (!p.isAlive() || p.isSpectator() || c.inTribulation() || c.flying || p.isPassenger() || !p.onGround() || c.standing.duel != null || c.standing.endurance != null) {
            CultivationLogic.hint(p, "soul_calm");
            return;
        }
        if (c.qi() < 600) {
            CultivationLogic.hint(p, "not_enough_qi");
            return;
        }
        PlayerDouble body = EndlessHeavens.PLAYER_DOUBLE.get().create(p.serverLevel());
        body.setupBody(p);
        p.serverLevel().addFreshEntity(body);
        c.bodyPlace = p.position();
        c.bodyWorld = p.level().dimension().location().toString();
        c.bodyMode = p.gameMode.getGameModeForPlayer().getId();
        c.bodyId = body.getUUID();
        p.setGameMode(GameType.SPECTATOR);
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.WISP, Qi.PALE, 1.5F), p.getX(), p.getY() + 1, p.getZ(), 36, 0.3, 0.7, 0.3, 0.05);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.5F, 0.8F);
        CultivationLogic.hint(p, "soul_out");
    }

    static void tick(ServerPlayer p, Cultivation c) {
        if (c.bodyPlace == null) return;
        c.setQi(c.qi() - COST_PER_TICK);
        boolean elsewhere = !p.level().dimension().location().toString().equals(c.bodyWorld);
        if (c.qi() <= 0 || elsewhere || p.position().distanceTo(c.bodyPlace) > MAX_DISTANCE) back(p, 0);
    }

    /** Returns to the body. If the body was hit, the soul feels it. */
    public static void back(ServerPlayer p, float hurt) {
        Cultivation c = CultivationLogic.get(p);
        if (c.bodyPlace == null) return;
        Vec3 at = c.bodyPlace;
        c.bodyPlace = null;
        ServerLevel level = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(c.bodyWorld)));
        if (level == null) level = p.serverLevel();
        p.teleportTo(level, at.x, at.y, at.z, p.getYRot(), p.getXRot());
        p.setGameMode(GameType.byId(c.bodyMode));
        Entity body = c.bodyId == null ? null : level.getEntity(c.bodyId);
        if (body != null) body.discard();
        c.bodyId = null;
        p.resetFallDistance();
        if (hurt > 0) {
            CultivationLogic.hint(p, "soul_hurt");
            p.hurt(level.damageSources().magic(), hurt);
            CultivationLogic.addDeviation(p, 8);
        }
    }

    // --- Surviving death ---

    /** Returns true if the soul saved the player. */
    public static boolean escapeDeath(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        long now = p.serverLevel().getGameTime();
        if (c.inTribulation()) return false;
        boolean pill = c.realm().ordinal() < Realm.NASCENT_SOUL.ordinal() || now < c.soulReady;
        if (pill && !c.returns) return false;
        if (pill) c.returns = false;
        else c.soulReady = now + RECOVERY;
        p.setHealth(p.getMaxHealth() * 0.35F);
        p.removeAllEffects();
        p.clearFire();
        p.invulnerableTime = 60;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 2));
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100));
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.WISP, Qi.PALE, 1.8F), p.getX(), p.getY() + 1, p.getZ(), 90, 0.5, 1, 0.5, 0.12);
        Qi.burst(p.serverLevel(), p.getX(), p.getY(), p.getZ(), Qi.PALE, 30, 0.3);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1F, 0.7F);
        p.sendSystemMessage(Component.translatable("message.endlessheavens." + (pill ? "returned" : "soul_saved")).withStyle(ChatFormatting.LIGHT_PURPLE));
        CultivationLogic.applyBonuses(p);
        return true;
    }

    // --- The last enemy of a breakthrough ---

    /** After the lightning: the inner demon, or for a future Domain Lord a rival. */
    public static void summonFoe(ServerPlayer p, Cultivation c) {
        ServerLevel level = p.serverLevel();
        LivingEntity foe;
        if (c.realm() == Realm.GOLDEN_CORE) {
            PlayerDouble demon = EndlessHeavens.PLAYER_DOUBLE.get().create(level);
            demon.setupDemon(p);
            foe = demon;
        } else {
            RogueCultivator lord = EndlessHeavens.ROGUE_CULTIVATOR.get().create(level);
            lord.finalizeSpawn(level, level.getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.EVENT, null);
            lord.makeLord(c.realm());
            foe = lord;
        }
        summon(p, c, foe, 1);
        p.sendSystemMessage(Component.translatable("message.endlessheavens." + (c.realm() == Realm.GOLDEN_CORE ? "inner_demon" : "rival_lord")).withStyle(ChatFormatting.DARK_RED));
    }

    /** Whoever stands between the player and the next realm. strength: 1 is as strong as usual. */
    public static void summon(ServerPlayer p, Cultivation c, LivingEntity foe, double strength) {
        ServerLevel level = p.serverLevel();
        CultivationLogic.unstick(p);
        Vec3 at = placeFor(p, foe);
        double y = at.y;
        Vec3 way = p.position().subtract(at);
        foe.moveTo(at.x, y, at.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), 0);
        for (var kind : java.util.List.of(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)) {
            var value = foe.getAttribute(kind); // doubts feed it
            if (value != null) value.setBaseValue(value.getBaseValue() * (1 + c.breakRisk / 100.0) * strength);
        }
        foe.setHealth(foe.getMaxHealth());
        ((net.minecraft.world.entity.Mob) foe).setTarget(p);
        ((net.minecraft.world.entity.Mob) foe).setPersistenceRequired();
        level.addFreshEntity(foe);
        Qi.send(level, Qi.of(Qi.Look.INK, 0x2A0A16, 1.8F), at.x, y + 1, at.z, 70, 0.5, 1, 0.5, 0.05);
        Qi.send(level, Qi.of(Qi.Look.SEAL, Qi.BLOOD, 3, 60), at.x, y + 0.08, at.z, 1, 0, 0, 0, 0);
        level.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.7F, 1.2F);
        c.foe = foe.getUUID();
        c.foeMissing = 0;
    }

    /** Somewhere in front of the player where the foe fits, stands on something and can be seen. If there is no such place, exactly where the player is. */
    static Vec3 placeFor(ServerPlayer p, LivingEntity foe) {
        ServerLevel level = p.serverLevel();
        var size = foe.getDimensions(foe.getPose());
        for (double far : new double[] {5, 4, 6, 3, 2}) for (int turn : new int[] {0, 35, -35, 70, -70, 110, -110, 150, -150, 180}) {
            double a = Math.toRadians(p.getYRot() + turn), x = p.getX() - Math.sin(a) * far, z = p.getZ() + Math.cos(a) * far;
            for (int up : new int[] {0, 1, -1, 2, -2, 3, -3}) {
                BlockPos floor = BlockPos.containing(x, p.getY() + 0.01 + up - 1, z);
                var shape = level.getBlockState(floor).getCollisionShape(level, floor);
                if (shape.isEmpty()) continue;
                double y = floor.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
                if (!level.noBlockCollision(foe, size.makeBoundingBox(x, y + 0.01, z)) || !level.getFluidState(floor.above()).isEmpty()) continue;
                var sight = new net.minecraft.world.level.ClipContext(p.getEyePosition(), new Vec3(x, y + size.eyeHeight(), z), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p);
                if (level.clip(sight).getType() == net.minecraft.world.phys.HitResult.Type.MISS) return new Vec3(x, y, z);
            }
        }
        return p.position();
    }

    /** Running away counts as losing. */
    static void tickFoe(ServerPlayer p, Cultivation c) {
        if (p.tickCount % 10 == 0) CultivationLogic.unstick(p);
        Entity foe = p.serverLevel().getEntity(c.foe);
        if (foe != null && foe.isAlive() && foe.distanceTo(p) < 60) c.foeMissing = 0;
        else if (++c.foeMissing > 60) {
            if (foe != null) foe.discard();
            CultivationLogic.failTribulation(p);
        }
    }

    /** Techniques that work for something that aims by itself. */
    public static boolean canBeCopied(Technique t) { return t != null && t.damage > 0 && !t.isMovement() && t != Technique.DOMAIN; }
}
