package dev.endlessheavens.open;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Flight;
import dev.endlessheavens.effect.Qi;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** The last breakthrough. No enemy and no sky: a world forms around somebody and tears open again at its edges, and they have to hold it together with their own hands. */
public final class WorldBirth {
    /** How long a tear stays open, how long somebody has to stand at it, and how close. */
    public static final int OPEN = 130, HOLD = 24;
    public static final double REACH = 3;
    private static final int PAUSE = 26, COLOR = 0xB060FF;

    static final class Tear {
        final Vec3 at;
        int left, held;

        Tear(Vec3 at, int left) {
            this.at = at;
            this.left = left;
        }
    }

    private static final class Work {
        final InnerWorld.World world;
        final List<Tear> tears = new ArrayList<>();
        int pause = 80;

        Work(InnerWorld.World world) { this.world = world; }
    }

    private static final Map<ServerPlayer, Work> RUNNING = new WeakHashMap<>();

    private WorldBirth() {}

    static void clear() { RUNNING.clear(); }
    public static boolean isRunning(ServerPlayer p) { return RUNNING.containsKey(p) && CultivationLogic.get(p).inTribulation(); }
    /** For tests and bots. */
    public static List<Vec3> tears(ServerPlayer p) { return RUNNING.containsKey(p) ? RUNNING.get(p).tears.stream().map(t -> t.at).toList() : List.of(); }

    /** The number of waves is counted by the tribulation itself. */
    public static void begin(ServerPlayer p, Cultivation c) {
        if (CultivationLogic.isMeditating(p)) CultivationLogic.standUp(p);
        InnerWorld.World w = InnerWorld.begin(p, c.worldParts());
        RUNNING.put(p, new Work(w));
        InnerWorld.enter(p, w);
        for (int i = 0; i < 2; i++) p.sendSystemMessage(Component.translatable("message.endlessheavens.birth." + i).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    /** Returns whether everything is over and the world stands. */
    public static boolean tick(ServerPlayer p, Cultivation c, float force) {
        Work work = RUNNING.get(p);
        if (work == null || !InnerWorld.is(p.level())) { // left the game in the middle of it, or was carried away
            CultivationLogic.failTribulation(p);
            return false;
        }
        ServerLevel level = p.serverLevel();
        if (p.getY() < InnerWorld.HEIGHT - 30) { // whoever falls out loses time, not everything
            Flight.stop(p, false);
            var m = work.world.middle();
            p.teleportTo(level, m.getX() + 0.5, m.getY() + 0.1, m.getZ() + 2.5, p.getYRot(), 0);
            p.resetFallDistance();
        }
        for (Iterator<Tear> i = work.tears.iterator(); i.hasNext();) {
            Tear t = i.next();
            t.left--;
            boolean near = p.position().distanceToSqr(t.at) < REACH * REACH;
            if (near) t.held++;
            show(level, p, t, near);
            if (t.held >= HOLD) {
                i.remove();
                Qi.burst(level, t.at.x, t.at.y + 0.8, t.at.z, Qi.GOLD, 30, 0.15);
                level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.6F, 0.8F + 0.08F * c.strikesForShow());
            } else if (t.left <= 0) {
                i.remove();
                float before = p.getHealth();
                CultivationLogic.thunder(level, t.at);
                Qi.burst(level, t.at.x, t.at.y, t.at.z, COLOR, 50, 0.3);
                p.hurt(level.damageSources().magic(), force);
                CultivationLogic.addTribulationDamage(c, before - p.getHealth());
                CultivationLogic.hint(p, "birth.torn");
                if (!p.isAlive() || !c.inTribulation()) return false;
            }
        }
        if (!work.tears.isEmpty() || --work.pause > 0) return false;
        work.pause = PAUSE;
        int left = CultivationLogic.nextWave(c);
        InnerWorld.grow(level, work.world, Math.min(InnerWorld.SIZES[1] - 1, work.world.radius() + 2));
        if (left < 0) {
            InnerWorld.finish(p, work.world);
            RUNNING.remove(p);
            return true;
        }
        int count = left < 3 ? 3 : left < 7 ? 2 : 1;
        double turn = p.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double a = turn + i * Math.PI * 2 / count + p.getRandom().nextDouble() * 0.6, far = Math.max(5, work.world.radius() - 2.5);
            double x = work.world.middle().getX() + 0.5 + Math.cos(a) * far, z = work.world.middle().getZ() + 0.5 + Math.sin(a) * far;
            work.tears.add(new Tear(new Vec3(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z)), z), OPEN + 45 * (count - 1)));
        }
        level.playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.AMBIENT, 0.8F, 1.4F);
        CultivationLogic.hint(p, "birth.open." + (count == 1 ? "one" : "many"), count, left);
        return false;
    }

    private static void show(ServerLevel level, ServerPlayer p, Tear t, boolean near) {
        if (t.left % 20 == 19) {
            int color = t.left < 50 ? 0xFF4060 : COLOR;
            Qi.far(level, Qi.of(Qi.Look.BEAM, color, 16, 24), t.at.x, t.at.y, t.at.z, 1, 0, 0, 0, 0);
            Qi.far(level, Qi.of(Qi.Look.CIRCLE, color, (float) REACH, 24), t.at.x, t.at.y + 0.1, t.at.z, 1, 0, 0, 0, 0);
            Qi.far(level, Qi.of(Qi.Look.CRACK, color, 2, 24), t.at.x, t.at.y + 0.08, t.at.z, 1, 0, 0, 0, 0);
        }
        if (t.left % 3 == 0) Qi.far(level, Qi.of(near ? Qi.Look.GATHER : Qi.Look.INK, near ? Qi.GOLD : 0x2A1040, 1.3F), t.at.x, t.at.y + 0.8, t.at.z, near ? 5 : 3, 0.5, 0.7, 0.5, near ? 0.5 : 0.03);
        if (near && t.held % 8 == 1) level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.7F, 0.7F + 0.02F * t.held);
    }
}
