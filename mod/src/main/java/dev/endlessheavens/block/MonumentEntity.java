package dev.endlessheavens.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Only there so that something can be drawn. */
public class MonumentEntity extends BlockEntity {
    public MonumentEntity(BlockPos pos, BlockState state) { super(FurnitureBlocks.MONUMENT_ENTITY.get(), pos, state); }
}
