package dev.endlessheavens.block;

import com.mojang.serialization.MapCodec;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.BoneCultivator;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A stone in the floor of a tomb that is not like the others. It clicks before anything happens; whoever sneaks does not set it off, and careful hands can disarm it. */
public class TrapBlock extends Block {
    public enum Kind { SPIKES, ARROWS, GAS, BONES, PIT }

    public static final BooleanProperty SPRUNG = BooleanProperty.create("sprung");
    /** From the click to what follows. Enough to jump aside. */
    public static final int DELAY = 11;
    public final Kind kind;

    public TrapBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(SPRUNG, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() { return simpleCodec(p -> new TrapBlock(p, kind)); }
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(SPRUNG); }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity who) {
        if (level instanceof ServerLevel s && who instanceof Player p && !p.isSpectator() && !p.isSteppingCarefully()) set(s, pos, state);
        super.stepOn(level, pos, state, who);
    }

    public void set(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getValue(SPRUNG) || level.getBlockTicks().hasScheduledTick(pos, this)) return;
        level.playSound(null, pos, SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, SoundSource.BLOCKS, 1.6F, 0.5F);
        level.scheduleTick(pos, this, DELAY);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(SPRUNG)) {
            if (kind != Kind.BONES) level.setBlock(pos, state.setValue(SPRUNG, false), 3);
            return;
        }
        level.setBlock(pos, state.setValue(SPRUNG, true), 3);
        level.scheduleTick(pos, this, 100);
        Vec3 top = Vec3.atBottomCenterOf(pos.above());
        switch (kind) {
            case SPIKES -> {
                level.playSound(null, pos, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.BLOCKS, 1.2F, 0.7F);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos.above()))) e.hurt(level.damageSources().cactus(), bite(e, 0.24F));
            }
            case ARROWS -> {
                level.playSound(null, pos, SoundEvents.DISPENSER_LAUNCH, SoundSource.BLOCKS, 1.2F, 0.8F);
                Player victim = level.getNearestPlayer(top.x, top.y, top.z, 8, false);
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int far = 1;
                    while (far < 9 && level.getBlockState(pos.above(2).relative(d, far)).getCollisionShape(level, pos.above(2).relative(d, far)).isEmpty()) far++;
                    if (far >= 9) continue; // no wall, no hole for an arrow
                    for (int i = 0; i < 2; i++) {
                        Vec3 from = top.add(d.getStepX() * (far - 0.7), 1.2, d.getStepZ() * (far - 0.7));
                        Arrow arrow = new Arrow(level, from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
                        arrow.shoot(-d.getStepX(), 0.05, -d.getStepZ(), 1.5F, 5);
                        arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
                        arrow.setBaseDamage(victim == null ? 2 : bite(victim, 0.07F));
                        level.addFreshEntity(arrow);
                    }
                }
            }
            case GAS -> {
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.2F, 0.5F);
                AreaEffectCloud cloud = new AreaEffectCloud(level, top.x, top.y, top.z);
                cloud.setRadius(3);
                cloud.setDuration(140);
                cloud.setWaitTime(4);
                cloud.setRadiusPerTick(-0.008F);
                cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1));
                cloud.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160));
                level.addFreshEntity(cloud);
            }
            case BONES -> {
                level.playSound(null, pos, SoundEvents.SKELETON_AMBIENT, SoundSource.BLOCKS, 1.6F, 0.5F);
                for (int i = 0; i < 2; i++) {
                    BlockPos at = dev.endlessheavens.sect.SectLogic.openSpot(level, pos.above(), 3, random);
                    BoneCultivator b = EndlessHeavens.BONE_CULTIVATOR.get().spawn(level, at, MobSpawnType.TRIGGERED);
                    if (b != null) b.rise();
                }
            }
            case PIT -> {
                level.playSound(null, pos, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 2, 0.5F);
                Set<BlockPos> all = new HashSet<>(Set.of(pos));
                ArrayDeque<BlockPos> next = new ArrayDeque<>(all);
                while (!next.isEmpty() && all.size() < 40) {
                    BlockPos p = next.poll();
                    for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(p.relative(d)).is(this) && all.add(p.relative(d))) next.add(p.relative(d));
                }
                for (BlockPos p : all) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.05);
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    /** Strong bodies are hurt as much as weak ones: the masters who built this knew who would come. */
    private static float bite(LivingEntity e, float part) { return Math.max(2, e.getMaxHealth() * part); }

    /** Sneaking with an empty hand: most of the time it works. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(SPRUNG) || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) {
            if (p.getRandom().nextInt(100) < Math.min(95, 60 + 8 * CultivationLogic.get(p).realm().ordinal())) {
                level.setBlock(pos, DecoBlocks.ALL.get("tomb_floor").get().defaultBlockState(), 3);
                level.playSound(null, pos, SoundEvents.TRIPWIRE_DETACH, SoundSource.BLOCKS, 1, 0.7F);
                CultivationLogic.addInsight(p, 2);
                CultivationLogic.hint(p, "trap_disarmed");
                Qi.send(p.serverLevel(), Qi.of(Qi.Look.RUNE, Qi.JADE, 0.8F), pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 1, 0, 0, 0, 0);
            } else {
                CultivationLogic.hint(p, "trap_slipped");
                set(p.serverLevel(), pos, state);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
