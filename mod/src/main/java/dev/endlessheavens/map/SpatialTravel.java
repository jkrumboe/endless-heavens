package dev.endlessheavens.map;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.world.Site;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** A step through space with a spatial talisman: to a place one has been to, or to a door inside of it. */
public final class SpatialTravel {
    /** In blocks. */
    public static final int REACH = 1500;
    private static final int GATHER = 40, REST = 400, CALM = 100;
    private static final Map<ServerPlayer, Step> GOING = new WeakHashMap<>();
    private record Step(Vec3 from, ServerLevel level, BlockPos to, int qi, int price, int until, float health) {}

    private SpatialTravel() {}

    public static boolean hasTalisman(ServerPlayer p) { return p.getInventory().hasAnyMatching(s -> s.is(ModItems.SPATIAL_TALISMAN.get())); }
    public static int qi(double far) { return 15 + (int) (far / 10); }
    public static int price(double far) { return far < 260 ? 0 : (int) Math.ceil(far / 300); }

    static void begin(ServerPlayer p, Atlas.Spot spot, @Nullable Site.Mark mark) {
        Cultivation c = CultivationLogic.get(p);
        BlockPos goal = mark != null ? spot.at(mark) : spot.array() != null ? spot.array() : spot.centre();
        double far = Math.sqrt(goal.atY(0).distSqr(p.blockPosition().atY(0)));
        String problem = !hasTalisman(p) || !spot.dimension().equals(p.level().dimension()) ? "talisman_none" : far > REACH ? "talisman_far" : c.inTribulation() || p.isPassenger() || p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < CALM ? "talisman_calm"
                : p.getCooldowns().isOnCooldown(ModItems.SPATIAL_TALISMAN.get()) ? "talisman_rests" : !p.isCreative() && c.qi() < qi(far) ? "talisman_qi" : !p.isCreative() && Purse.count(p) < price(far) ? "talisman_price" : null;
        if (problem != null) {
            CultivationLogic.hint(p, problem);
            return;
        }
        GOING.put(p, new Step(p.position(), p.serverLevel(), goal, p.isCreative() ? 0 : qi(far), p.isCreative() ? 0 : price(far), p.tickCount + GATHER, p.getHealth()));
        p.serverLevel().getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, new net.minecraft.world.level.ChunkPos(goal), 2, goal);
        p.playNotifySound(SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 0.4F, 1.7F);
    }

    static void tick(ServerPlayer p) {
        Step s = GOING.get(p);
        if (s == null) return;
        if (!p.isAlive() || p.level() != s.level || p.position().distanceToSqr(s.from) > 1 || p.getHealth() < s.health) {
            GOING.remove(p);
            CultivationLogic.hint(p, "talisman_broken");
            return;
        }
        if (p.tickCount % 3 == 0) Qi.send(s.level, Qi.of(Qi.Look.RUNE, 0xB08CFF, 1, 18), p.getX(), p.getY() + 0.2 + 1.8 * (GATHER - s.until + p.tickCount) / GATHER, p.getZ(), 3, 0.6, 0.05, 0.6, 0.01);
        if (p.tickCount < s.until) return;
        GOING.remove(p);
        Cultivation c = CultivationLogic.get(p);
        BlockPos at = landing(s.level, s.to);
        if (at == null) {
            CultivationLogic.hint(p, "talisman_blocked");
            return;
        }
        if (c.qi() < s.qi || !Purse.take(p, s.price)) return;
        c.setQi(c.qi() - s.qi);
        dev.endlessheavens.cultivation.Flight.stop(p, false);
        CultivationLogic.standUp(p);
        Qi.vanish(s.level, p, 30);
        p.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        p.resetFallDistance();
        Qi.vanish(s.level, p, 30);
        s.level.playSound(null, at, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 0.7F, 1.2F);
        p.getCooldowns().addCooldown(ModItems.SPATIAL_TALISMAN.get(), REST);
    }

    /** The nearest place under the open sky where somebody can stand. */
    @Nullable
    public static BlockPos landing(ServerLevel level, BlockPos goal) {
        for (int r = 0; r <= 14; r++) for (int i = -r; i <= r; i++) for (int k = -r; k <= r; k++) {
            if (Math.max(Math.abs(i), Math.abs(k)) != r) continue;
            level.getChunk(goal.offset(i, 0, k));
            for (int dy : new int[] {0, 1, -1, 2, -2, 3, 4, -3}) {
                BlockPos at = goal.offset(i, dy, k), below = at.below();
                if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) && level.getFluidState(at).isEmpty() && level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                        && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty() && level.canSeeSky(at)) return at;
            }
        }
        return null;
    }
}
