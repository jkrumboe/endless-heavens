package dev.endlessheavens.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** Solid, but not visible. */
public class CoreBlock extends Block {
    public CoreBlock(Properties properties) { super(properties); }

    @Override
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
}
