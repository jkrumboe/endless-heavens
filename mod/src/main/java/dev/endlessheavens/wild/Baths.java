package dev.endlessheavens.wild;

import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.TubBlock;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.effect.Qi;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/** Medicinal baths. One a day does its full work on the body. */
public final class Baths {
    public static final Pill[] MEDICINES = {Pill.IRON_BONE_BATH, Pill.SNOW_LOTUS_BATH, Pill.DRAGON_BLOOD_BATH};
    /** How long a bath stays warm, in ticks. */
    public static final int WARM = 3600;
    /** How well the bath in a tub was made. After a restart nobody remembers. */
    private static final Map<GlobalPos, Quality> MADE = new HashMap<>();
    /** Who is bathing: where, for how many seconds, and whether it is the first one today. */
    private record Bather(BlockPos tub, int seconds, boolean first) {}
    private static final Map<UUID, Bather> IN = new HashMap<>();

    private Baths() {}

    public static int index(Pill pill) { return pill.ordinal() - Pill.IRON_BONE_BATH.ordinal(); }

    public static void fill(ServerLevel level, BlockPos pos, BlockState state, int bath, Quality quality) {
        level.setBlockAndUpdate(pos, state.setValue(TubBlock.BATH, bath));
        level.scheduleTick(pos, state.getBlock(), WARM);
        MADE.put(GlobalPos.of(level.dimension(), pos.immutable()), quality);
    }

    public static void cold(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getValue(TubBlock.BATH) == 0) return;
        level.setBlockAndUpdate(pos, state.setValue(TubBlock.BATH, 0));
        MADE.remove(GlobalPos.of(level.dimension(), pos));
        level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.6F, 0.7F);
    }

    /** Once a second for everybody who sits still. */
    public static void second(ServerPlayer p, Cultivation c) {
        BlockPos pos = p.getVehicle() == null ? p.blockPosition() : p.getVehicle().blockPosition();
        BlockState state = p.serverLevel().getBlockState(pos);
        int bath = state.is(ModBlocks.BATH_TUB.get()) ? state.getValue(TubBlock.BATH) : 0;
        if (bath == 0) {
            IN.remove(p.getUUID());
            return;
        }
        if (bath == 1) {
            c.setDeviation(c.deviation() - 0.1F);
            return;
        }
        Quality quality = MADE.getOrDefault(GlobalPos.of(p.level().dimension(), pos), Quality.COMMON);
        Bather b = IN.get(p.getUUID());
        long today = CityLogic.day(p);
        if (b == null || !b.tub.equals(pos)) {
            b = new Bather(pos, 0, c.herd.bathDay != today);
            if (!b.first) CultivationLogic.hint(p, "bath_again");
        }
        b = new Bather(b.tub, b.seconds + 1, b.first);
        IN.put(p.getUUID(), b);
        if (b.seconds == 30 && b.first) {
            c.herd.bathDay = today;
            c.discover("bath");
        }
        apply(p, c, MEDICINES[bath - 2], quality.strength * (b.first ? 1 : 0.25F), b.seconds);
    }

    /** strength: 1 for one second in an ordinary bath. */
    public static void apply(ServerPlayer p, Cultivation c, Pill medicine, float strength, int seconds) {
        int step = c.realm().ordinal() + 1;
        int color = 0xE0A050;
        switch (medicine) {
            case IRON_BONE_BATH -> CultivationLogic.addBody(p, 0.17F * step * strength);
            case SNOW_LOTUS_BATH -> {
                c.setDeviation(c.deviation() - 0.3F * strength);
                p.heal(p.getMaxHealth() * 0.01F * strength);
                CultivationLogic.addInsight(p, 0.07F * strength);
                CultivationLogic.addBody(p, 0.05F * step * strength);
                color = 0xD8F4FF;
            }
            default -> { // it burns, and that is the point
                CultivationLogic.addBody(p, 0.34F * step * strength);
                color = 0xE04048;
                if (seconds % 5 == 0 && p.getHealth() > p.getMaxHealth() * 0.3F && !p.isCreative()) {
                    p.setHealth(p.getHealth() - p.getMaxHealth() * 0.05F);
                    p.playNotifySound(SoundEvents.PLAYER_HURT_ON_FIRE, SoundSource.PLAYERS, 0.3F, 1.2F);
                }
                if (seconds == 1) p.sendSystemMessage(Component.translatable("message.endlessheavens.bath_burns").withStyle(ChatFormatting.RED));
            }
        }
        if (seconds % 2 == 0) Qi.send(p.serverLevel(), Qi.of(Qi.Look.GATHER, color, 0.9F), p.getX(), p.getY() + 0.7, p.getZ(), 5, 0.1, 0.2, 0.1, 0.9);
    }
}
