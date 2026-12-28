package dev.endlessheavens.block;

import com.mojang.serialization.MapCodec;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.PillItem;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.MeditationSeat;
import dev.endlessheavens.wild.Baths;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A wooden tub. Filled with hot water or with what the cauldron gives, it stays warm for a while. */
public class TubBlock extends OrnamentBlock {
    /** 0 empty, 1 water, then the three medicines. */
    public static final IntegerProperty BATH = IntegerProperty.create("bath", 0, 1 + Baths.MEDICINES.length);
    private static final int[] COLORS = {0, 0xD8E8F0, 0xE0B070, 0xD8F4FF, 0xE05A60};
    private static final VoxelShape SHAPE = box(-3, 0, -3, 19, 14, 19);

    public TubBlock(Properties properties) {
        super(properties, false, 0, 0, 0, 16, 14, 16);
        registerDefaultState(defaultBlockState().setValue(BATH, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(TubBlock::new); }
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, BATH); }
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean water = stack.is(Items.WATER_BUCKET);
        Pill pill = stack.getItem() instanceof PillItem i && i.pill().isBath() ? i.pill() : null;
        if (!water && pill == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (state.getValue(BATH) > 1 || water && state.getValue(BATH) == 1) {
            player.displayClientMessage(Component.translatable("message.endlessheavens.bath_full"), true);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level instanceof ServerLevel server) {
            Baths.fill(server, pos, state, pill == null ? 1 : 2 + Baths.index(pill), Quality.of(stack));
            if (water) player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
            else stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1, 0.8F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive() || player.isPassenger()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) {
            if (state.getValue(BATH) == 0) {
                p.displayClientMessage(Component.translatable("message.endlessheavens.bath_empty"), true);
                return InteractionResult.CONSUME;
            }
            if (SeatBlock.isTaken(level, pos) || CultivationLogic.get(p).inTribulation()) return InteractionResult.CONSUME;
            MeditationSeat seat = new MeditationSeat(EndlessHeavens.MEDITATION_SEAT.get(), level);
            seat.setPos(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5);
            float look = state.getValue(FACING).toYRot();
            seat.setYRot(look);
            level.addFreshEntity(seat);
            p.startRiding(seat, true);
            p.setYRot(look);
            p.setYHeadRot(look);
            level.playSound(null, pos, SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.5F, 0.9F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The bath has gone cold. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { Baths.cold(level, pos, state); }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int bath = state.getValue(BATH);
        if (bath == 0) return;
        for (int i = 0; i < 2; i++) level.addParticle(Qi.of(Qi.Look.MIST, COLORS[bath], 0.9F, 60), pos.getX() + random.nextDouble(), pos.getY() + 0.85, pos.getZ() + random.nextDouble(), 0, 0.025, 0);
        if (bath > 1 && random.nextInt(3) == 0) level.addParticle(Qi.of(Qi.Look.MOTE, COLORS[bath], 0.8F), pos.getX() + random.nextDouble(), pos.getY() + 0.8, pos.getZ() + random.nextDouble(), 0, 0.03, 0);
        if (random.nextInt(12) == 0) level.playLocalSound(pos, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.3F, 1, false);
    }
}
