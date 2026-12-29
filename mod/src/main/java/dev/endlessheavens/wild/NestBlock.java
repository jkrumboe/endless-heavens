package dev.endlessheavens.wild;

import com.mojang.serialization.MapCodec;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.HerbBlock;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.SectLogic;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The nest of a strong beast. What it has gathered can be taken, but the beast is not asked. After some days both are back. */
public class NestBlock extends Block {
    public static final BooleanProperty FULL = BooleanProperty.create("full");
    private static final VoxelShape SHAPE = box(-2, 0, -2, 18, 5, 18);

    public NestBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FULL, true));
    }

    @Override
    protected MapCodec<NestBlock> codec() { return simpleCodec(NestBlock::new); }
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FULL); }
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    private static List<SpiritBeast> owners(ServerLevel level, BlockPos pos) { return level.getEntitiesOfClass(SpiritBeast.class, new AABB(pos).inflate(48), b -> b.isAlive() && pos.equals(b.home())); }

    /** The beast that sleeps here, a little stronger than its neighbours. */
    public static SpiritBeast settle(ServerLevel level, BlockPos pos) {
        Realm realm = Realm.inTheWild(level, pos);
        BlockPos at = Wilds.near(level, pos, 2);
        SpiritBeast b = Wilds.create(level, Wilds.guardian(level, pos), level.random.nextInt(5) < 2 ? Realm.byIndex(Math.min(realm.ordinal() + 1, Realm.DOMAIN_LORD.ordinal())) : realm, at == null ? pos.above() : at);
        b.setHome(pos.immutable());
        level.addFreshEntity(b);
        return b;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(18) != 0 || level.hasNearbyAlivePlayer(pos.getX(), pos.getY(), pos.getZ(), 24)) return; // about once a day
        if (owners(level, pos).isEmpty()) settle(level, pos);
        else if (!state.getValue(FULL)) level.setBlockAndUpdate(pos, state.setValue(FULL, true));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(FULL)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) rob(p, pos, state);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static void rob(ServerPlayer p, BlockPos pos, BlockState state) {
        ServerLevel level = p.serverLevel();
        level.setBlockAndUpdate(pos, state.setValue(FULL, false));
        List<SpiritBeast> owners = owners(level, pos);
        int realm = owners.isEmpty() ? Realm.inTheWild(level, pos).ordinal() : owners.getFirst().getRealm().ordinal();
        RandomSource r = level.random;
        SectLogic.give(p, dev.endlessheavens.item.BeastCore.of(dev.endlessheavens.cultivation.SpiritRoot.values()[1 + p.getRandom().nextInt(5)], dev.endlessheavens.cultivation.Realm.byIndex(realm), false, 1 + r.nextInt(2 + realm)));
        SectLogic.give(p, HerbBlock.aged(new ItemStack(ModBlocks.HERBS.get(r.nextInt(ModBlocks.HERBS.size())).get(), 1 + r.nextInt(2)), r.nextInt(6) == 0 ? 2 : 1));
        if (r.nextInt(3) == 0) SectLogic.give(p, new ItemStack(ModItems.SPIRIT_STONE.get(), 3 + r.nextInt(4 + 4 * realm)));
        level.playSound(null, pos, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, 1, 0.8F);
        for (SpiritBeast b : owners) {
            if (b.trustOf(p) >= 60 || b.isBeaten()) continue;
            b.setTarget(p);
            CultivationLogic.hint(p, "nest_robbed");
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(FULL) && random.nextInt(4) == 0) level.addParticle(Qi.of(Qi.Look.MOTE, 0xFF8A5C, 0.8F), pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.4, pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0.02, 0);
    }
}
