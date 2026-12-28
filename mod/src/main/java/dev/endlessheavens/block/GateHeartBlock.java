package dev.endlessheavens.block;

import dev.endlessheavens.effect.Qi;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.Vec3;

/** The middle of a gate. Draws the great seal, its chains and what lies behind it. */
public class GateHeartBlock extends SealVeilBlock implements EntityBlock {
    /** Where the open place in front of the gate is. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Was never sealed: the gate at the other end. */
    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    public GateHeartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, OPEN); }
    @Override
    protected BlockState rotate(BlockState state, Rotation r) { return state.setValue(FACING, r.rotate(state.getValue(FACING))); }
    @Override
    protected BlockState mirror(BlockState state, Mirror m) { return state.setValue(FACING, m.mirror(state.getValue(FACING))); }
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? (l, pos, s, e) -> { if (e instanceof Entity h) h.animate(l); } : null;
    }

    public static class Entity extends BlockEntity {
        public static final int RINGS = 5;
        /** Degrees per tick while a ring is locked, and once the way is open. */
        private static final float[] RESTLESS = {-0.42F, 0.3F, -0.22F, 0.16F, -0.1F}, FREE = {3.2F, -2.3F, 1.7F, -1.2F, 0.8F};
        private int radius = 10, broken;

        // Only for drawing
        public final float[] angle = {40, 130, 220, 300, 75}, before = angle.clone(), gold = new float[RINGS], chain = {1, 1, 1, 1};
        public float open, openBefore;
        private boolean woken;

        public Entity(BlockPos pos, BlockState state) { super(ModBlocks.GATE_HEART_ENTITY.get(), pos, state); }

        public int radius() { return radius; }
        public void setRadius(int r) { radius = r; changed(); }
        public boolean isBroken(int anchor) { return (broken & 1 << anchor) != 0; }
        public int brokenCount() { return Integer.bitCount(broken); }
        public void breakAnchor(int anchor) { broken |= 1 << anchor; changed(); }

        private void changed() {
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        /** Ring 0 is the innermost here. The last one is held by the guardian. */
        private void animate(Level level) {
            var player = level.getNearestPlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 200, false);
            boolean free = getBlockState().getValue(OPEN) || dev.endlessheavens.client.EndlessHeavensClient.seesOpenGates();
            openBefore = open;
            float goal = free ? 1 : 0;
            open = woken ? open + Mth.clamp(goal - open, -0.0125F, 0.0125F) : goal;
            for (int i = 0; i < RINGS; i++) {
                boolean solved = free || i < brokenCount();
                before[i] = angle[i];
                gold[i] = woken ? gold[i] + ((solved ? 1 : 0) - gold[i]) * 0.06F : solved ? 1 : 0;
                float home = Mth.wrapDegrees(-angle[i]) * 0.09F;
                angle[i] += solved ? Mth.lerp(open * open, home, FREE[i]) : RESTLESS[i];
            }
            for (int i = 0; i < 4; i++) {
                float left = free || isBroken(i) ? 0 : 1;
                chain[i] = woken ? chain[i] + Mth.clamp(left - chain[i], -0.02F, 0.02F) : left;
            }
            woken = true;
            if (player == null || player.distanceToSqr(Vec3.atCenterOf(worldPosition)) > 96 * 96) return;
            // Qi is drawn in from the ring, and flows out once the way is free
            var random = level.random;
            Direction front = getBlockState().getValue(FACING), side = front.getClockWise();
            for (int i = 0; i < 2; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = radius * (open > 0.5 ? random.nextDouble() : 0.85 + 0.2 * random.nextDouble()), u = Math.cos(a) * r, v = Math.sin(a) * r, out = random.nextBoolean() ? 0.6 : -0.6;
                double x = worldPosition.getX() + 0.5 + side.getStepX() * u + front.getStepX() * out, y = worldPosition.getY() + 0.5 + v, z = worldPosition.getZ() + 0.5 + side.getStepZ() * u + front.getStepZ() * out;
                if (open > 0.5) level.addParticle(Qi.of(random.nextInt(5) == 0 ? Qi.Look.RUNE : Qi.Look.MOTE, random.nextBoolean() ? Qi.GOLD : 0xBFF6EC, 1.5F), x, y, z, front.getStepX() * out * 0.12, 0.01, front.getStepZ() * out * 0.12);
                else level.addParticle(Qi.of(random.nextInt(6) == 0 ? Qi.Look.RUNE : Qi.Look.WISP, 0xB07CF0, 1.6F), x, y, z, -side.getStepX() * u * 0.012, -v * 0.012, -side.getStepZ() * u * 0.012);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Radius", radius);
            tag.putInt("Broken", broken);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            if (tag.contains("Radius")) radius = tag.getInt("Radius");
            broken = tag.getInt("Broken");
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveCustomOnly(registries); }
        @Override
        public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    }
}
