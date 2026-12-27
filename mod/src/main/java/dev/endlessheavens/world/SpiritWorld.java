package dev.endlessheavens.world;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Flight;
import dev.endlessheavens.entity.SkyDragon;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/** The world above. Everybody arrives at the same gate, which is built when the first person comes. */
public final class SpiritWorld {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, EndlessHeavens.id("spirit_world"));
    public static final String ARRIVED = "spirit_world";
    /** Below this height there are only clouds. */
    private static final int BOTTOM = 8;

    private SpiritWorld() {}

    public static boolean is(Level level) { return level.dimension() == KEY; }

    private static class Arrival extends SavedData {
        @Nullable BlockPos gate;

        static Arrival load(CompoundTag tag, HolderLookup.Provider provider) {
            Arrival a = new Arrival();
            a.gate = BlockPos.of(tag.getLong("gate"));
            return a;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            if (gate != null) tag.putLong("gate", gate.asLong());
            return tag;
        }
    }

    /** The middle of the arrival platform, on its floor. */
    public static BlockPos gate(ServerLevel spirit) {
        Arrival data = spirit.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Arrival::new, Arrival::load), "endlessheavens_arrival");
        if (data.gate == null) {
            data.gate = findIsland(spirit);
            var template = spirit.getStructureManager().getOrCreate(EndlessHeavens.id("heaven_gate"));
            BlockPos corner = data.gate.offset(-template.getSize().getX() / 2, -1, -template.getSize().getZ() / 2);
            template.placeInWorld(spirit, corner, corner, new StructurePlaceSettings(), spirit.random, 2);
            SkyDragon dragon = EndlessHeavens.SKY_DRAGON.get().create(spirit);
            dragon.setAnchor(data.gate.above(42));
            dragon.moveTo(data.gate.getX() + 40, data.gate.getY() + 42, data.gate.getZ());
            spirit.addFreshEntity(dragon);
            data.setDirty();
        }
        return data.gate;
    }

    /** Broad, even ground near the middle of the world. */
    private static BlockPos findIsland(ServerLevel level) {
        var generator = level.getChunkSource().getGenerator();
        var state = level.getChunkSource().randomState();
        for (int r = 0; r < 60; r++) for (int i = -r; i <= r; i++) for (int side = 0; side < 4; side++) {
            int x = 32 * (side < 2 ? i : side == 2 ? r : -r), z = 32 * (side == 0 ? r : side == 1 ? -r : i);
            int min = 1000, max = 0;
            for (int dx = -20; dx <= 20; dx += 20) for (int dz = -20; dz <= 20; dz += 20) {
                int y = generator.getBaseHeight(x + dx, z + dz, Heightmap.Types.OCEAN_FLOOR_WG, level, state);
                min = Math.min(min, y);
                max = Math.max(max, y);
            }
            if (min > 60 && max - min < 7) return new BlockPos(x, (min + max) / 2 + 1, z);
        }
        return new BlockPos(0, 110, 0); // the platform floats on its own
    }

    public static void ascend(ServerPlayer p) {
        ServerLevel spirit = p.server.getLevel(KEY);
        if (spirit == null) return;
        Cultivation c = CultivationLogic.get(p);
        Flight.stop(p, false);
        c.mortalGate = p.blockPosition();
        Vec3 at = Vec3.atBottomCenterOf(gate(spirit));
        p.teleportTo(spirit, at.x, at.y, at.z + 2, 0, -20);
        p.resetFallDistance();
        spirit.playSound(null, p.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.4F, 1.4F);
        if (c.discover(ARRIVED) && !c.isBornAbove()) {
            CultivationLogic.title(p, Component.translatable("place.endlessheavens.spirit_world"), "ant_again");
            for (int i = 0; i < 3; i++) p.sendSystemMessage(Component.translatable("message.endlessheavens.arrival." + i).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
            CultivationLogic.addInsight(p, 60);
        }
    }

    /** Back through the gate, or straight down if somebody falls off an island. */
    public static void descend(ServerPlayer p, boolean fallen) {
        ServerLevel mortal = p.server.overworld();
        Cultivation c = CultivationLogic.get(p);
        Flight.stop(p, false);
        BlockPos at = c.mortalGate == null ? mortal.getSharedSpawnPos() : c.mortalGate;
        p.teleportTo(mortal, at.getX() + 0.5, fallen ? 310 : at.getY() + 0.2, at.getZ() + 0.5, p.getYRot(), 20);
        p.resetFallDistance();
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, fallen ? 1200 : 100, 0, true, false));
        if (fallen) p.sendSystemMessage(Component.translatable("message.endlessheavens.fallen").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    public static void tick(ServerPlayer p) {
        if (is(p.level()) && p.getY() < BOTTOM && p.isAlive() && !p.isSpectator()) descend(p, true);
    }
}
