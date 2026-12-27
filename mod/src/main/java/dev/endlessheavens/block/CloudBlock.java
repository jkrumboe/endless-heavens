package dev.endlessheavens.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Thick cloud: you sink through it slowly and never hurt yourself. */
public class CloudBlock extends HalfTransparentBlock {
    public CloudBlock(Properties properties) { super(properties); }

    @Override
    protected MapCodec<? extends HalfTransparentBlock> codec() { return simpleCodec(CloudBlock::new); }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Shapes.empty(); }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) { return true; }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1; }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity.getDeltaMovement().y < -0.15) entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.9, 0.6, 0.9));
        entity.resetFallDistance();
    }
}
