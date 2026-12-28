package dev.endlessheavens.wild;

import com.mojang.serialization.MapCodec;
import dev.endlessheavens.effect.Qi;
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

/** Marks the middle of a strong spirit vein. Whoever wants the vein has to talk to its owner here. */
public class VeinStone extends Block {
    public static final BooleanProperty OWNED = BooleanProperty.create("owned");
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 16, 13);

    public VeinStone(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OWNED, false));
    }

    @Override
    protected MapCodec<VeinStone> codec() { return simpleCodec(VeinStone::new); }
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(OWNED); }
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) Veins.open(p, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(Qi.of(random.nextInt(3) == 0 ? Qi.Look.WISP : Qi.Look.MOTE, state.getValue(OWNED) ? Qi.GOLD : Qi.JADE, 0.8F), pos.getX() + random.nextDouble(), pos.getY() + 0.2 + random.nextDouble(), pos.getZ() + random.nextDouble(), 0, 0.025, 0);
    }
}
