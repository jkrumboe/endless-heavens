package dev.endlessheavens.block;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.FormationBlock.Kind;
import dev.endlessheavens.cultivation.CultivationLogic;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FormationEntity extends BlockEntity {
    private static final int SECONDS_PER_STONE = 600, MOST_SECONDS = 64 * SECONDS_PER_STONE;
    /** Running gathering formations, with the last time they reported. */
    private static final Map<Level, Map<BlockPos, Long>> GATHERING = new WeakHashMap<>();

    private int seconds;
    @Nullable private UUID owner;

    public FormationEntity(BlockPos pos, BlockState state) { super(EndlessHeavens.FORMATION.get(), pos, state); }

    void setOwner(Player p) {
        owner = p.getUUID();
        setChanged();
    }

    public boolean addStone() {
        if (seconds + SECONDS_PER_STONE > MOST_SECONDS) return false;
        seconds += SECONDS_PER_STONE;
        setChanged();
        return true;
    }

    public int minutesLeft() { return (seconds + 59) / 60; }

    /** Extra Qi density from the best formation nearby. They do not add up. */
    public static float gatheredQi(ServerLevel level, BlockPos pos) {
        Map<BlockPos, Long> all = GATHERING.get(level);
        if (all == null) return 0;
        long now = level.getGameTime();
        all.values().removeIf(t -> now - t > 40 || t > now);
        return all.keySet().stream().anyMatch(p -> p.closerThan(pos, Kind.GATHERING.radius)) ? 0.7F : 0;
    }

    static void tick(Level l, BlockPos pos, BlockState state, FormationEntity f) {
        ServerLevel level = (ServerLevel) l;
        if (level.getGameTime() % 20 != 0) return;
        boolean lit = f.seconds > 0;
        if (state.getValue(FormationBlock.LIT) != lit) level.setBlockAndUpdate(pos, state.setValue(FormationBlock.LIT, lit));
        if (!lit) return;
        f.seconds--;
        f.setChanged();
        Kind kind = state.getValue(FormationBlock.KIND);
        ring(level, pos, kind);
        Vec3 centre = Vec3.atCenterOf(pos);
        if (kind == Kind.GATHERING) {
            GATHERING.computeIfAbsent(level, x -> new HashMap<>()).put(pos.immutable(), level.getGameTime());
            return;
        }
        ServerPlayer owner = f.owner == null ? null : (ServerPlayer) level.getPlayerByUUID(f.owner);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, 2 * kind.radius, 2 * kind.radius, 2 * kind.radius), e -> e instanceof Enemy && e.isAlive() && e.distanceToSqr(centre) < kind.radius * kind.radius)) {
            if (kind == Kind.PROTECTION) {
                Vec3 away = e.position().subtract(centre).multiply(1, 0, 1).normalize();
                e.push(away.x * 1.1, 0.25, away.z * 1.1);
                e.hurtMarked = true;
            } else if (level.getGameTime() % 40 == 0) {
                float damage = 4 + (owner == null ? 0 : 1.2F * CultivationLogic.get(owner).level());
                e.hurt(owner == null ? level.damageSources().magic() : level.damageSources().indirectMagic(owner, owner), damage);
                Qi.send(level, Qi.of(Qi.Look.SPARK, Qi.BLOOD, 1.4F), e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 10, 0.3, 0.5, 0.3, 0.05);
                Qi.fly(level, Qi.of(Qi.Look.SWORD, Qi.BLOOD, 2F, 8), e.getX(), e.getY() + 3, e.getZ(), 0, -0.3, 0);
            }
        }
    }

    private static void ring(ServerLevel level, BlockPos pos, Kind kind) {
        int color = switch (kind) {
            case GATHERING -> Qi.JADE;
            case PROTECTION -> Qi.GOLD;
            case KILLING -> Qi.BLOOD;
        };
        Qi.Option particle = Qi.of(kind == Kind.KILLING ? Qi.Look.WISP : Qi.Look.MOTE, color, 1.2F);
        if (level.getGameTime() % 60 < 20) Qi.send(level, Qi.of(Qi.Look.SEAL, color, 2.6F, 80), pos.getX() + 0.5, pos.getY() + 0.06, pos.getZ() + 0.5, 1, 0, 0, 0, 0);
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24 + level.getGameTime() * 0.01;
            level.sendParticles(particle, pos.getX() + 0.5 + Math.cos(a) * kind.radius, pos.getY() + 0.4, pos.getZ() + 0.5 + Math.sin(a) * kind.radius, 1, 0, 0.2, 0, 0);
        }
        Qi.send(level, Qi.of(kind == Kind.GATHERING ? Qi.Look.GATHER : Qi.Look.RUNE, color, 1), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 5, 0.3, 0.3, 0.3, kind == Kind.GATHERING ? 2.5 : 0.02);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Seconds", seconds);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        seconds = tag.getInt("Seconds");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }
}
