package dev.endlessheavens.heart;

import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.entity.PlayerDouble;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/** Doors into this package for the picture runs. */
public final class ProbeForTests {
    private ProbeForTests() {}

    public static void untilFacing(Minecraft mc) {
        ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
        if (Hearts.of(p).facing == null) dev.endlessheavens.dev.ScreenshotRun.again();
    }
    public static void beat(ServerPlayer p) {
        p.serverLevel().getEntitiesOfClass(PlayerDouble.class, p.getBoundingBox().inflate(40), d -> CultivationLogic.get(p).owns(d.getUUID())).forEach(d -> {
            d.setNoAi(true);
            d.hurt(p.damageSources().playerAttack(p), 1000000);
        });
    }
    public static void offer(ServerPlayer p, int who) {
        Heart h = Hearts.of(p);
        h.master = -1;
        h.offer = who;
        h.offerAt = 0;
    }
    public static void endanger(ServerPlayer p) { Hearts.of(p).danger = 1; }
    public static boolean isInTrouble(ServerPlayer p) { return Hearts.of(p).trouble != null; }
    public static int sweep(ServerPlayer p) {
        Heart h = Hearts.of(p);
        if (h.trouble == null) return 0;
        int n = 0;
        for (var id : List.copyOf(h.trouble.foes)) if (p.serverLevel().getEntity(id) instanceof Mob m) {
            m.setNoAi(true);
            m.hurt(p.damageSources().playerAttack(p), 1000000);
            n++;
        }
        return n;
    }
    public static Object place(ServerPlayer p) { return String.valueOf(Intents.at(p)); }
}
