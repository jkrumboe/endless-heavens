package dev.endlessheavens.world;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.GateGuardian;
import dev.endlessheavens.sect.SectLogic;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;

/** The sealed gate at the end of the Mortal World. */
public final class Gate {
    public static final String OPENED = "gate_opened";
    private static final ResourceKey<Structure> PLACE = ResourceKey.create(Registries.STRUCTURE, EndlessHeavens.id("sealed_gate"));

    private Gate() {}

    /** Someone lays a hand on the seal. */
    public static void touch(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        if (c.realm().ordinal() < Realm.GOLDEN_CORE.ordinal()) {
            CultivationLogic.hint(p, "gate_ignores");
            return;
        }
        if (c.hasDiscovered(OPENED)) {
            p.sendSystemMessage(Component.translatable("message.endlessheavens.gate_open").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
            return;
        }
        if (p.serverLevel().getEntitiesOfClass(GateGuardian.class, p.getBoundingBox().inflate(60)).isEmpty()) summon(p);
    }

    public static GateGuardian summon(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        GateGuardian guardian = EndlessHeavens.GATE_GUARDIAN.get().create(level);
        Vec3 at = p.position().subtract(p.getLookAngle().multiply(1, 0, 1).normalize().scale(9)); // behind the player, in the open arena
        guardian.moveTo(at.x, at.y + 0.2, at.z, p.getYRot(), 0);
        guardian.finalizeSpawn(level, level.getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.EVENT, null);
        guardian.setTarget(p);
        level.addFreshEntity(guardian);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 2, at.z, 150, 0.5, 2, 0.5, 0.25);
        level.playSound(null, p.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1F, 0.8F);
        p.sendSystemMessage(Component.translatable("message.endlessheavens.guardian_wakes").withStyle(ChatFormatting.GOLD));
        return guardian;
    }

    /** Points the way to the nearest gate. */
    public static boolean track(ServerPlayer p) { return SectLogic.find(p, PLACE, "place.endlessheavens.sealed_gate"); }
}
