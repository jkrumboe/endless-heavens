package dev.endlessheavens.city;

import dev.endlessheavens.Config;
import dev.endlessheavens.block.WindowBlock;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.Merchant;
import dev.endlessheavens.world.Settlement;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** What time it is for the people of a settlement, and what wakes them. */
public final class Hours {
    public static final int DAY = 24000, MORNING = 23400, EVENING = 11600, HOME = 13700, LIGHTS_OUT = 15200, CLOSING = 13300, LAST_ORDER = 17600;
    /** On a festival night everybody stays up longer. */
    public static final int FEAST = 3000;

    private Hours() {}

    /** Whether people here know day and night at all. */
    public static boolean count(Level level) { return Config.DAYS_AND_NIGHTS.get() && !level.dimensionType().hasFixedTime(); }
    public static int time(Level level) { return (int) Math.floorMod(level.getDayTime(), (long) DAY); }
    public static boolean isDark(Level level) {
        int t = time(level);
        return t >= 12600 && t < MORNING;
    }

    /** How much later people go to bed today in the place around here. */
    public static int feast(ServerLevel level, BlockPos pos) {
        Settlement here = Settlement.at(level, pos);
        return here != null && Festival.on(dev.endlessheavens.story.Saga.Spot.of(here, level.dimension().location().toString(), pos.getY()), CityLogic.day(level)) != null ? FEAST : 0;
    }

    /** A bell, or somebody at the door. Those who come to look go to the player, if there is one. Returns how many woke up. */
    public static int wake(ServerLevel level, BlockPos pos, double radius, int ticks, @Nullable ServerPlayer who) {
        int woken = 0;
        AABB around = new AABB(pos).inflate(radius, 8, radius);
        for (Citizen c : level.getEntitiesOfClass(Citizen.class, around)) if (c.rouse(ticks, woken < 2 ? who : null)) woken++;
        for (Merchant m : level.getEntitiesOfClass(Merchant.class, around)) if (m.rouse(ticks)) woken++;
        return woken;
    }

    /** Lamps are lit behind the windows of a room, or put out. */
    public static void windows(ServerLevel level, BlockPos room, boolean lit) {
        for (BlockPos p : BlockPos.betweenClosed(room.offset(-6, 0, -6), room.offset(6, 3, 6))) {
            if (!level.isLoaded(p)) continue;
            BlockState state = level.getBlockState(p);
            if (state.getBlock() instanceof WindowBlock w && w.glows() && state.getValue(WindowBlock.LIT) != lit) level.setBlock(p, state.setValue(WindowBlock.LIT, lit), 2);
        }
    }
}
