package dev.endlessheavens.block;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.item.ModItems;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The heart of a formation. Runs on spirit stones; an empty hand changes what it does. */
public class FormationBlock extends Block implements EntityBlock {
    public enum Kind implements StringRepresentable {
        GATHERING(8), PROTECTION(14), KILLING(10);
        public final int radius;
        Kind(int radius) { this.radius = radius; }
        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
        public Component displayName() { return Component.translatable("formation.endlessheavens." + getSerializedName()); }
    }

    public static final EnumProperty<Kind> KIND = EnumProperty.create("kind", Kind.class);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 3, 16);

    public FormationBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(KIND, Kind.GATHERING).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(KIND, LIT); }
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FormationEntity(pos, state); }

    @Override
    @Nullable
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != EndlessHeavens.FORMATION.get() ? null : (BlockEntityTicker<T>) (BlockEntityTicker<FormationEntity>) FormationEntity::tick;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (placer instanceof Player p && level.getBlockEntity(pos) instanceof FormationEntity f) f.setOwner(p);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.SPIRIT_STONE.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.getBlockEntity(pos) instanceof FormationEntity f && !level.isClientSide) {
            if (!f.addStone()) return ItemInteractionResult.FAIL;
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.7F, 1.3F);
            tell(player, state, f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof FormationEntity f && !level.isClientSide) {
            BlockState next = state.cycle(KIND);
            level.setBlockAndUpdate(pos, next);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1F, 1F);
            tell(player, next, f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void tell(Player player, BlockState state, FormationEntity f) {
        player.displayClientMessage(Component.translatable("message.endlessheavens.formation", state.getValue(KIND).displayName(), f.minutesLeft()), true);
    }
}
