package dev.endlessheavens.block;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.world.Gate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A stele that one chain of the Sealed Gate is tied to. */
public class SealAnchorBlock extends Block {
    public static final BooleanProperty BROKEN = BooleanProperty.create("broken");
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 24, 15);

    public SealAnchorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BROKEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(BROKEN); }
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) Gate.touchAnchor(p, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(BROKEN)) return;
        double a = random.nextDouble() * Math.PI * 2;
        level.addParticle(Qi.of(Qi.Look.WISP, 0xC08CFF, 0.8F), pos.getX() + 0.5 + Math.cos(a) * 0.6, pos.getY() + 0.3, pos.getZ() + 0.5 + Math.sin(a) * 0.6, 0, 0.03, 0);
        if (random.nextInt(3) == 0) level.addParticle(Qi.of(Qi.Look.RUNE, 0xD8B4FF, 0.8F), pos.getX() + 0.5, pos.getY() + 1.9, pos.getZ() + 0.5, 0, 0.02, 0);
    }
}
