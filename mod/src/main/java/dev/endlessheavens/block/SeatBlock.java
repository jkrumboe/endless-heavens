package dev.endlessheavens.block;

import com.mojang.serialization.MapCodec;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.entity.MeditationSeat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** Something to sit on. Whoever sits on a cushion meditates. */
public class SeatBlock extends OrnamentBlock {
    private final double height;
    private final boolean cushion;

    public SeatBlock(Properties properties, double height, boolean cushion, double... box) {
        super(properties, false, box);
        this.height = height;
        this.cushion = cushion;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(p -> new SeatBlock(p, height, cushion, box)); }

    public double height() { return height; }
    /** Benches, stools and chairs, but no cushions and no thrones. */
    public boolean isPlain() { return !cushion && height < 0.6; }

    public static boolean isTaken(Level level, BlockPos pos) {
        AABB box = new AABB(pos).deflate(0.2);
        return !level.getEntitiesOfClass(MeditationSeat.class, new AABB(pos)).isEmpty() || !level.getEntitiesOfClass(dev.endlessheavens.entity.CultivatorMob.class, box, m -> m.resting() == dev.endlessheavens.entity.CultivatorMob.Rest.SIT).isEmpty();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive() || player.isPassenger()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) {
            if (isTaken(level, pos) || cushion && CultivationLogic.get(p).inTribulation()) return InteractionResult.CONSUME;
            MeditationSeat seat = new MeditationSeat((cushion ? EndlessHeavens.MEDITATION_SEAT : EndlessHeavens.CHAIR_SEAT).get(), level);
            seat.setPos(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5);
            float look = state.getValue(FACING).toYRot();
            seat.setYRot(look);
            ((ServerLevel) level).addFreshEntity(seat);
            p.startRiding(seat, true);
            p.setYRot(look);
            p.setYHeadRot(look);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
