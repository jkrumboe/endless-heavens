package dev.endlessheavens.cultivation;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.MeditationSeat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Server-side rules: gaining Qi, meditating, advancing and tribulations. */
public final class CultivationLogic {
    private static final int STRIKE_INTERVAL = 40;
    private static final float PASSIVE_QI_PER_SECOND = 1F;

    private CultivationLogic() {}

    public static Cultivation get(ServerPlayer player) {
        return player.getData(EndlessHeavens.CULTIVATION);
    }

    public static void tick(ServerPlayer player) {
        Cultivation c = get(player);
        if (c.techniqueCooldown > 0) c.techniqueCooldown--;
        if (!player.isAlive()) return;
        if (c.inTribulation()) tickTribulation(player, c);

        if (player.tickCount % 20 != 0) return;
        if (isMeditating(player)) {
            c.setQi(c.qi() + c.maxQi() * 0.05F);
            addProgress(player, 1F);
            player.serverLevel().sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.6, player.getZ(),
                    12, 0.4, 0.3, 0.4, 0.6);
        } else {
            c.setQi(c.qi() + PASSIVE_QI_PER_SECOND);
        }
    }

    // --- Meditation ---

    public static boolean isMeditating(ServerPlayer player) {
        return player.getVehicle() instanceof MeditationSeat;
    }

    public static void toggleMeditation(ServerPlayer player) {
        if (isMeditating(player)) {
            player.stopRiding();
            return;
        }
        if (!player.isAlive() || player.isSpectator()) return;
        if (!player.onGround() || player.isPassenger() || player.isInWater() || get(player).inTribulation()) {
            player.displayClientMessage(Component.translatable("message.endlessheavens.cannot_meditate"), true);
            return;
        }
        MeditationSeat seat = new MeditationSeat(EndlessHeavens.MEDITATION_SEAT.get(), player.serverLevel());
        seat.setPos(player.position());
        seat.setYRot(player.getYRot());
        player.serverLevel().addFreshEntity(seat);
        player.startRiding(seat, true);
    }

    // --- Advancing ---

    public static void addProgress(ServerPlayer player, float amount) {
        Cultivation c = get(player);
        if (c.isProgressFull() || c.inTribulation()) return;
        c.setProgress(c.progress() + amount * Config.CULTIVATION_SPEED.get().floatValue());
        if (!c.isProgressFull()) return;

        if (!c.isLastStage()) {
            advance(player, c.realm(), c.stage() + 1);
        } else if (!c.realm().isLast()) {
            player.sendSystemMessage(Component.translatable("message.endlessheavens.bottleneck",
                    Component.keybind("key.endlessheavens.breakthrough")).withStyle(ChatFormatting.GOLD));
        } else {
            player.sendSystemMessage(Component.translatable("message.endlessheavens.world_limit")
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        }
    }

    public static void advance(ServerPlayer player, Realm realm, int stage) {
        Cultivation c = get(player);
        c.set(realm, stage);
        c.setQi(c.maxQi());
        applyBonuses(player);
        player.setHealth(player.getMaxHealth());
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1F, 0.7F);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 40, 0.5, 0.8, 0.5, 0.08);
        player.sendSystemMessage(Component.translatable("message.endlessheavens.advanced", c.title()));
    }

    public static void applyBonuses(ServerPlayer player) {
        Cultivation c = get(player);
        int realm = c.realm().ordinal();
        bonus(player, Attributes.MAX_HEALTH, 2 * c.level() + 4 * realm, AttributeModifier.Operation.ADD_VALUE);
        bonus(player, Attributes.ATTACK_DAMAGE, 0.5 * c.level() + realm, AttributeModifier.Operation.ADD_VALUE);
        bonus(player, Attributes.MOVEMENT_SPEED, 0.02 * c.level(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private static void bonus(ServerPlayer player, Holder<Attribute> attribute, double amount, AttributeModifier.Operation op) {
        var instance = player.getAttribute(attribute);
        if (instance != null) {
            // Saved with the player, so health above 20 survives a relog.
            instance.addOrReplacePermanentModifier(new AttributeModifier(EndlessHeavens.id("cultivation"), amount, op));
        }
    }

    // --- Tribulation: survive the lightning to enter the next realm ---

    public static void tryBreakthrough(ServerPlayer player) {
        Cultivation c = get(player);
        if (!player.isAlive() || player.isSpectator() || c.inTribulation()) return;
        String problem = null;
        if (!c.isLastStage() || !c.isProgressFull()) problem = "not_ready";
        else if (c.realm().isLast()) problem = "world_limit";
        else if (c.qi() < c.maxQi()) problem = "need_full_qi";
        else if (!player.serverLevel().canSeeSky(player.blockPosition())) problem = "need_sky";
        if (problem != null) {
            player.displayClientMessage(Component.translatable("message.endlessheavens." + problem), true);
            return;
        }
        if (isMeditating(player)) player.stopRiding();
        c.strikesLeft = 3 + c.realm().ordinal();
        c.strikeTimer = STRIKE_INTERVAL;
        player.sendSystemMessage(Component.translatable("message.endlessheavens.tribulation", c.strikesLeft)
                .withStyle(ChatFormatting.RED));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 2F, 0.5F);
    }

    private static void tickTribulation(ServerPlayer player, Cultivation c) {
        if (--c.strikeTimer > 0) return;
        c.strikeTimer = STRIKE_INTERVAL;
        ServerLevel level = player.serverLevel();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(player.position());
            bolt.setVisualOnly(true); // no fire and no harm to anything nearby
            level.addFreshEntity(bolt);
        }
        player.hurt(level.damageSources().lightningBolt(),
                Config.TRIBULATION_DAMAGE.get().floatValue() + c.realm().ordinal());
        // Death is handled by failTribulation, which has already ended it.
        if (player.isAlive() && c.inTribulation() && --c.strikesLeft == 0) {
            advance(player, Realm.byIndex(c.realm().ordinal() + 1), 0);
        }
    }

    public static void failTribulation(ServerPlayer player) {
        Cultivation c = get(player);
        if (!c.inTribulation()) return;
        c.strikesLeft = 0;
        c.setProgress(c.progress() / 2);
        player.sendSystemMessage(Component.translatable("message.endlessheavens.tribulation_failed").withStyle(ChatFormatting.RED));
    }

    // --- Realm suppression ---

    public static float suppressedDamage(Realm attacker, Realm target, float amount) {
        int above = target.ordinal() - attacker.ordinal();
        if (above > 0) return amount * (float) Math.pow(Config.WEAKER_DAMAGE_FACTOR.get(), above);
        return amount * (1 - above * Config.STRONGER_DAMAGE_BONUS.get().floatValue());
    }
}
