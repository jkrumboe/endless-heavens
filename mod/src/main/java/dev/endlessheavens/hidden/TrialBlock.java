package dev.endlessheavens.hidden;

import dev.endlessheavens.block.OrnamentBlock;
import dev.endlessheavens.effect.Qi;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A stone that tests whoever touches it, or, without a trial, the altar in the heart of a secret realm. */
public class TrialBlock extends OrnamentBlock {
    @Nullable private final Trials.Kind trial;

    public TrialBlock(Properties properties, @Nullable Trials.Kind trial) {
        super(properties, false, trial == null ? new double[] {0, 0, 0, 16, 15, 16} : new double[] {2, 0, 2, 14, 16, 14});
        this.trial = trial;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) Trials.open(p, getName(), trial == null ? Trials.heart(p) : Trials.stone(p, pos, trial));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int color = trial == null ? 0xFFE8B0 : trial.color;
        level.addParticle(Qi.of(Qi.Look.GATHER, color, 0.9F), pos.getX() + 0.5, pos.getY() + 1.4, pos.getZ() + 0.5, random.nextGaussian() * 0.05, 0.06, random.nextGaussian() * 0.05);
        if (random.nextInt(3) == 0) level.addParticle(Qi.of(Qi.Look.SPARK, color, 1), pos.getX() + random.nextDouble(), pos.getY() + 1 + random.nextDouble(), pos.getZ() + random.nextDouble(), 0, 0.02, 0);
    }
}
