package dev.endlessheavens.block;

import com.mojang.serialization.MapCodec;
import dev.endlessheavens.Config;
import dev.endlessheavens.cultivation.QiDensity;
import dev.endlessheavens.effect.Qi;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A spirit herb. Also grows on bare rock and ash. Where there is much Qi, centuries pass quickly for it. */
public class HerbBlock extends BushBlock {
    private static final MapCodec<HerbBlock> CODEC = simpleCodec(HerbBlock::new);
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 12, 13);
    /** 0 an ordinary herb, 1 ten years, 2 a hundred, 3 a thousand. */
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 3);
    public static final int OLDEST = 3;
    /** Days of the game until the next age, where the Qi is as dense as in most places. */
    private static final float[] DAYS = {1, 4, 12};
    /** How often a block is asked in one day. */
    private static final float ASKED = 24000 * 3 / 4096F;

    public HerbBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected MapCodec<HerbBlock> codec() { return CODEC; }
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(AGE); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return super.mayPlaceOn(state, level, pos) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Blocks.GRAVEL) || state.is(BlockTags.SAND);
    }

    // --- Growing old ---

    public static int age(BlockState state) { return state.getBlock() instanceof HerbBlock ? state.getValue(AGE) : 0; }
    public static boolean isHerb(ItemStack stack) { return stack.getItem() instanceof BlockItem b && b.getBlock() instanceof HerbBlock; }
    /** How old a picked herb is. */
    public static int age(ItemStack stack) {
        if (!isHerb(stack)) return 0;
        Integer age = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(AGE);
        return age == null ? 0 : age;
    }
    /** Young herbs stay as they always were, so that they lie on one stack with older finds. */
    public static ItemStack aged(ItemStack stack, int age) {
        if (age > 0 && isHerb(stack)) stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(AGE, age));
        return stack;
    }

    /** How fast time passes for a herb. 1 in ordinary country with a little Qi, 0 where there is almost none. */
    public static float speed(float density) { return Mth.clamp(density - 0.5F, 0, 3); }

    @Override
    protected boolean isRandomlyTicking(BlockState state) { return state.getValue(AGE) < OLDEST; }
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        double chance = dev.endlessheavens.open.InnerWorld.growth(level, pos) * Config.HERB_GROWTH.get() / (ASKED * DAYS[age]);
        if (random.nextFloat() >= chance * 3) return; // most of the time nobody has to ask for the Qi
        if (random.nextFloat() * 3 >= speed(QiDensity.at(level, pos))) return;
        level.setBlock(pos, state.setValue(AGE, age + 1), 2);
        Qi.send(level, Qi.of(Qi.Look.MOTE, Qi.GOLD, 0.8F), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6 + 4 * age, 0.25, 0.3, 0.25, 0.02);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> all = super.getDrops(state, params);
        all.forEach(s -> aged(s, state.getValue(AGE)));
        return all;
    }
    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) { return aged(super.getCloneItemStack(state, target, level, pos, player), state.getValue(AGE)); }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        if (random.nextInt(6 - age) == 0) {
            level.addParticle(Qi.of(Qi.Look.MOTE, age >= 2 ? Qi.GOLD : Qi.JADE, 0.7F + 0.1F * age), pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.3 + random.nextDouble() * (0.5 + 0.15 * age),
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0.01, 0);
        }
        if (age == OLDEST && random.nextInt(14) == 0) level.addParticle(Qi.of(Qi.Look.WISP, Qi.GOLD, 0.8F), pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 0, 0.02, 0);
    }
}
