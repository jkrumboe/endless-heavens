package dev.endlessheavens.craft;

import dev.endlessheavens.network.Network;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** Games of skill. The client plays them and reports a score from 0 to 100. */
public final class Minigame {
    /** Nobody finishes the beats of the heart faster than this many ticks. */
    private static final int SHORTEST = 40;
    private static final Map<ServerPlayer, Game> RUNNING = new WeakHashMap<>();
    /** quits: leaving before the start has no consequences. */
    private record Game(long earliest, boolean quits, Result result) {}
    public interface Result { void accept(ServerPlayer p, int score, int extra); }

    private Minigame() {}

    /** Five beats: strike when the marker is in the middle. */
    public static void start(ServerPlayer p, int difficulty, Component title, BiConsumer<ServerPlayer, Integer> result) {
        start(p, SHORTEST, (q, score, extra) -> result.accept(q, score));
        Network.send(p, new Network.MinigamePayload(difficulty, title));
    }

    static void start(ServerPlayer p, int shortest, Result result) { start(p, shortest, false, result); }
    public static void start(ServerPlayer p, int shortest, boolean quits, Result result) { RUNNING.put(p, new Game(p.serverLevel().getGameTime() + shortest, quits, result)); }
    static boolean isPlaying(ServerPlayer p) { return RUNNING.containsKey(p); }

    public static void finish(ServerPlayer p, int score, int extra) {
        Game game = RUNNING.remove(p);
        if (game == null || !p.isAlive() || score < 0 && game.quits) return;
        boolean tooFast = p.serverLevel().getGameTime() < game.earliest;
        game.result.accept(p, tooFast ? 0 : Mth.clamp(score, 0, 100), tooFast ? 0 : extra);
    }
}
