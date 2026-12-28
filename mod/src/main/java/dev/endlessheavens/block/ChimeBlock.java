package dev.endlessheavens.block;

import com.mojang.serialization.MapCodec;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.effect.Qi;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** Bells calm the mind, gongs betray who means harm, and drums give courage. */
public class ChimeBlock extends OrnamentBlock implements EntityBlock {
    public enum Kind { BELL, GONG, DRUM }

    /** Everybody feels the effect of one kind only once in a while. */
    private static final int REST = 1200;
    public final Kind kind;

    public ChimeBlock(Properties properties, Kind kind, double... box) {
        super(properties, false, box);
        this.kind = kind;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(p -> new ChimeBlock(p, kind, box)); }
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel s) ring(s, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) { if (level instanceof ServerLevel s) ring(s, hit.getBlockPos()); }

    public void ring(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof Entity e) || level.getGameTime() - e.rungAt < 8) return;
        level.blockEvent(pos, this, 1, 0);
        e.rungAt = level.getGameTime();
        double x = pos.getX() + 0.5, y = pos.getY() + 1, z = pos.getZ() + 0.5;
        switch (kind) {
            case BELL -> {
                level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3, 0.55F);
                level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.4F, 0.6F);
            }
            case GONG -> {
                level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3, 0.5F);
                level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.5F, 0.5F);
                level.playSound(null, pos, SoundEvents.TRIDENT_RETURN, SoundSource.BLOCKS, 2, 0.5F);
            }
            case DRUM -> {
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.BLOCKS, 3, 0.5F);
                level.playSound(null, pos, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 2, 0.9F);
            }
        }
        dev.endlessheavens.city.Hours.wake(level, pos, 26, 1200, null);
        Qi.send(level, Qi.of(Qi.Look.RING, kind == Kind.DRUM ? 0xD8443A : Qi.GOLD, 1.6F), x, y, z, 1, 0, 0, 0, 0);
        AABB around = new AABB(pos).inflate(kind == Kind.GONG ? 28 : 18);
        int found = 0;
        if (kind == Kind.GONG) for (LivingEntity m : level.getEntitiesOfClass(LivingEntity.class, around, m -> m instanceof Enemy)) {
            m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240));
            found++;
        }
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, around)) {
            if (kind == Kind.GONG) {
                p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endlessheavens.gong", found), true);
                continue;
            }
            if (p.getCooldowns().isOnCooldown(asItem())) continue;
            p.getCooldowns().addCooldown(asItem(), REST);
            Cultivation c = CultivationLogic.get(p);
            if (kind == Kind.BELL) {
                c.setDeviation(c.deviation() - 4);
                c.markChanged();
            } else p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400));
            CultivationLogic.hint(p, kind.name().toLowerCase(Locale.ROOT));
        }
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide && kind != Kind.DRUM ? (l, pos, s, e) -> { if (e instanceof Entity c && c.swing > 0) c.swing--; } : null;
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
        if (level.getBlockEntity(pos) instanceof Entity e) e.swing = Entity.SWINGS;
        return true;
    }

    public static class Entity extends BlockEntity {
        static final int SWINGS = 90;
        private int swing;
        private long rungAt;

        public Entity(BlockPos pos, BlockState state) { super(FurnitureBlocks.CHIME_ENTITY.get(), pos, state); }

        /** How far it hangs to one side, in radians. */
        public float angle(float partial) {
            float left = Math.max(0, swing - partial);
            return left <= 0 ? 0 : (float) Math.sin((SWINGS - left) * 0.32F) * 0.34F * (left / SWINGS) * (left / SWINGS);
        }
    }
}
