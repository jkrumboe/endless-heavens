package dev.endlessheavens.road;

import com.mojang.serialization.MapCodec;
import dev.endlessheavens.block.OrnamentBlock;
import dev.endlessheavens.sect.Dialogue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Names both ends of the road. What is written on it follows from where it stands. */
public class MilestoneBlock extends OrnamentBlock {
    public MilestoneBlock(Properties properties) { super(properties, false, 3, 0, 4.5, 13, 21, 11.5); }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(MilestoneBlock::new); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) {
            var ways = Roads.here(p.serverLevel(), pos);
            if (!ways.isDone()) p.displayClientMessage(Component.translatable("message.endlessheavens.moss"), true);
            ways.thenAcceptAsync(all -> { if (p.isAlive() && p.blockPosition().closerThan(pos, 8)) Dialogue.open(p, null, getName(), read(all, pos)); }, p.server);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** What somebody reads who stands here. */
    public static Dialogue.Page read(java.util.List<Roads.Way> ways, BlockPos pos) {
        if (ways.isEmpty()) return Dialogue.Page.of("milestone.worn").leave();
        Roads.Way w = ways.getFirst();
        for (Roads.Way other : ways) if (other.distance(pos.getX(), pos.getZ()) < w.distance(pos.getX(), pos.getZ())) w = other;
        int i = w.nearest(pos.getX(), pos.getZ());
        return Dialogue.Page.of(w.whole ? "milestone" : "milestone.broken", line(w, i, w.a), line(w, i, w.b)).leave();
    }

    private static Component line(Roads.Way w, int i, Roads.Place to) {
        boolean first = to == w.a;
        int steps = (first ? i : w.size() - 1 - i) * Roads.STEP;
        Vec3 way = w.at(first ? i - 12 : i + 12).subtract(w.at(i));
        if (way.horizontalDistanceSqr() < 1) way = Vec3.atCenterOf(to.centre()).subtract(w.at(i));
        return Component.translatable("dialogue.endlessheavens.milestone.line", compass(way), to.town().name(), Math.max(10, Math.round(steps / 10F) * 10));
    }

    /** North, north-east and so on. */
    public static Component compass(Vec3 way) {
        int turn = Math.floorMod(Math.round(Math.toDegrees(Mth.atan2(way.x, -way.z)) / 45), 8);
        return Component.translatable("compass.endlessheavens." + turn);
    }
    public static Component compass(Direction d) { return compass(Vec3.atLowerCornerOf(d.getNormal())); }
}
