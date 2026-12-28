package dev.endlessheavens.city;

import dev.endlessheavens.block.OrnamentBlock;
import dev.endlessheavens.sect.Dialogue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Stands in every settlement. Whoever needs help hangs a note on it. */
public class NoticeBoardBlock extends OrnamentBlock {
    public NoticeBoardBlock(Properties properties) { super(properties, false, 0, 0, 6, 16, 24, 10); }

    @Override
    protected com.mojang.serialization.MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(NoticeBoardBlock::new); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) Dialogue.open(p, null, getName(), Jobs.board(p, CityLogic.here(p)));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
