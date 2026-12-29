package dev.endlessheavens.map;

import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.sect.Standing;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** The place that somebody has marked on their map. The HUD shows the way. */
public record Waypoint(String world, BlockPos pos, String name, int near) {
    public static void set(ServerPlayer p, ResourceKey<Level> world, BlockPos pos, String name, int near) {
        Standing s = CultivationLogic.get(p).standing;
        s.waypoint = new Waypoint(world.location().toString(), pos, name, near);
        CultivationLogic.get(p).markChanged();
    }

    public static void clear(ServerPlayer p) {
        CultivationLogic.get(p).standing.waypoint = null;
        CultivationLogic.get(p).markChanged();
    }

    public boolean isIn(Level level) { return level.dimension().location().toString().equals(world); }
    public Component title() { return dev.endlessheavens.world.Settlement.named(name); }

    /** Whoever has arrived does not need to be shown the way. */
    static void check(ServerPlayer p) {
        @Nullable Waypoint w = CultivationLogic.get(p).standing.waypoint;
        if (w == null || !w.isIn(p.level()) || p.blockPosition().atY(0).distSqr(w.pos.atY(0)) > w.near * w.near) return;
        clear(p);
        p.displayClientMessage(Component.translatable("message.endlessheavens.map.arrived", w.title()), true);
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.2F);
    }
}
