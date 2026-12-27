package dev.endlessheavens.craft;

import dev.endlessheavens.network.Network;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** Small skill games. The client plays them and reports a score from 0 to 100. */
public final class Minigame {
    /** FLAME: keep the heat inside a moving zone. TIMING: strike when the marker is in the middle. */
    public enum Kind { FLAME, TIMING }

    /** Nobody finishes faster than this many ticks. */
    private static final int SHORTEST = 40;
    private static final Map<ServerPlayer, Game> RUNNING = new WeakHashMap<>();
    private record Game(long started, BiConsumer<ServerPlayer, Integer> result) {}

    private Minigame() {}

    public static void start(ServerPlayer p, Kind kind, int difficulty, Component title, BiConsumer<ServerPlayer, Integer> result) {
        RUNNING.put(p, new Game(p.serverLevel().getGameTime(), result));
        Network.send(p, new Network.MinigamePayload(kind.ordinal(), difficulty, title));
    }

    public static void finish(ServerPlayer p, int score) {
        Game game = RUNNING.remove(p);
        if (game == null || !p.isAlive()) return;
        boolean tooFast = p.serverLevel().getGameTime() - game.started < SHORTEST;
        game.result.accept(p, tooFast ? 0 : Mth.clamp(score, 0, 100));
    }
}
