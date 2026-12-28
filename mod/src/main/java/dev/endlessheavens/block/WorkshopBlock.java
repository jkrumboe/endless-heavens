package dev.endlessheavens.block;

import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Workshop;
import dev.endlessheavens.effect.Qi;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The cauldron, the forge and the array table. */
public class WorkshopBlock extends OrnamentBlock {
    public final Craft craft;

    public WorkshopBlock(Properties properties, Craft craft, double... box) {
        super(properties, false, box);
        this.craft = craft;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH)); // buildings from older versions look this way
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(p -> new WorkshopBlock(p, craft, box)); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) Workshop.open(p, craft, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Steam in slow curls above the cauldron, sparks above the coals. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5, z = pos.getZ() + 0.5;
        if (craft == Craft.ARRAYS) { // characters that rise from the page
            if (random.nextInt(3) == 0) level.addParticle(Qi.of(Qi.Look.RUNE, craft.color, 0.7F), x + (random.nextDouble() - 0.5) * 0.7, pos.getY() + 0.95, z + (random.nextDouble() - 0.5) * 0.7, 0, 0.015, 0);
            if (random.nextInt(3) == 0) level.addParticle(Qi.of(Qi.Look.MOTE, craft.color, 0.6F), x + (random.nextDouble() - 0.5) * 0.7, pos.getY() + 0.95, z + (random.nextDouble() - 0.5) * 0.7, 0, 0.02, 0);
            return;
        }
        if (craft == Craft.ALCHEMY) {
            double a = random.nextDouble() * Math.PI * 2;
            level.addParticle(Qi.of(Qi.Look.MIST, 0xBFE8D8, 0.7F, 50), x + Math.cos(a) * 0.3, pos.getY() + 1.05, z + Math.sin(a) * 0.3, 0, 0.02, 0);
            if (random.nextInt(4) == 0) level.addParticle(Qi.of(Qi.Look.WISP, 0x6FD8B4, 0.6F), x, pos.getY() + 1.1, z, 0, 0.03, 0);
            if (random.nextInt(3) == 0) level.addParticle(Qi.of(Qi.Look.EMBER, 0xFF8A3D, 0.6F), x + (random.nextDouble() - 0.5) * 0.4, pos.getY() + 0.12, z + (random.nextDouble() - 0.5) * 0.4, 0, 0.01, 0);
            return;
        }
        Direction front = state.getValue(FACING);
        x -= front.getStepX() * 0.2;
        z -= front.getStepZ() * 0.2;
        for (int i = 0; i < 2; i++) level.addParticle(Qi.of(Qi.Look.EMBER, 0xFF8A3D, 0.8F), x + (random.nextDouble() - 0.5) * 0.5, pos.getY() + 0.75, z + (random.nextDouble() - 0.5) * 0.5, 0, 0.03, 0);
        if (random.nextInt(5) == 0) level.addParticle(Qi.of(Qi.Look.SPARK, 0xFFD27A, 0.7F), x, pos.getY() + 0.8, z, (random.nextDouble() - 0.5) * 0.05, 0.05, (random.nextDouble() - 0.5) * 0.05);
        if (random.nextInt(30) == 0) level.playLocalSound(pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.5F, 0.8F, false);
    }
}
