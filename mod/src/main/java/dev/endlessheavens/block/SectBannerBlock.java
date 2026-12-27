package dev.endlessheavens.block;

import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.own.OwnSectDialogues;
import dev.endlessheavens.own.OwnSects;
import dev.endlessheavens.sect.SectLogic;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The heart of a player's sect. Placing it founds the sect, using it opens its pages. */
public class SectBannerBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);

    public SectBannerBlock(Properties properties) { super(properties); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    public void setPlacedBy(Level l, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!(l instanceof ServerLevel level)) return;
        String problem = placer instanceof ServerPlayer p ? OwnSects.problem(p, pos) : "found_realm";
        if (problem == null) {
            var name = stack.get(DataComponents.CUSTOM_NAME);
            OwnSects.found((ServerPlayer) placer, pos, name == null ? null : name.getString());
            return;
        }
        ItemStack back = stack.copyWithCount(1);
        level.removeBlock(pos, false);
        if (placer instanceof ServerPlayer p) {
            CultivationLogic.hint(p, problem);
            if (!p.isCreative()) SectLogic.give(p, back);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (level instanceof ServerLevel l && !next.is(this)) {
            OwnSect s = OwnSects.at(l, pos);
            if (s != null) OwnSects.dissolve(l, s);
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) OwnSectDialogues.banner(p, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
