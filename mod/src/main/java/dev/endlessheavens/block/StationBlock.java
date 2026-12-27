package dev.endlessheavens.block;

import dev.endlessheavens.effect.Qi;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A workplace that opens a page when used. */
public class StationBlock extends Block {
    private final Consumer<ServerPlayer> open;
    private final VoxelShape shape;

    public StationBlock(Properties properties, VoxelShape shape, Consumer<ServerPlayer> open) {
        super(properties);
        this.shape = shape;
        this.open = open;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return shape; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) open.accept(p);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        ParticleOptions particle = random.nextInt(3) == 0 ? Qi.of(Qi.Look.EMBER, 0xFF8A3D, 0.9F) : random.nextInt(4) == 0 ? Qi.of(Qi.Look.RUNE, Qi.GOLD, 0.6F) : Qi.of(Qi.Look.MIST, 0xC8D8D0, 0.6F);
        level.addParticle(particle, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y), pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.01, 0);
    }
}
