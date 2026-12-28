package dev.endlessheavens.seal;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.util.RandomSource;

/** The lock of a seal: rings that were turned away from each other. Turning one may drag another along. All of them have to point up. */
public final class SealRings {
    public static final int STEPS = 8;
    private static final int[] RINGS = {3, 3, 4, 4, 5}, TURNS = {4, 5, 6, 7, 8};

    /** Where each ring points, 0 is up. The first one is the innermost. */
    public final int[] at;
    /** Which ring moves along with this one, or -1. */
    public final int[] linked;
    /** 1 in the same direction, -1 against it. */
    public final int[] way;
    /** Fewest turns from every position to the solved one. */
    private final byte[] left;

    private SealRings(int[] linked, int[] way) {
        this.at = new int[linked.length];
        this.linked = linked;
        this.way = way;
        left = distances();
    }

    /** The same seed always gives the same seal. Tiers run from 1 to 5. */
    public static SealRings create(int tier, RandomSource random) {
        int t = Math.clamp(tier, 1, RINGS.length) - 1, n = RINGS[t];
        int[] linked = new int[n], way = new int[n];
        Arrays.fill(linked, -1);
        int free = random.nextInt(n); // one ring always moves alone
        for (int i = 0; i < n; i++) if (i != free && (i != (free + 1) % n || t > 0)) {
            linked[i] = (i + 1 + random.nextInt(n - 1)) % n;
            way[i] = random.nextBoolean() ? 1 : -1;
        }
        SealRings rings = new SealRings(linked, way);
        List<Integer> starts = new ArrayList<>();
        for (int want = TURNS[t]; starts.isEmpty(); want--) for (int i = 0; i < rings.left.length; i++) if (rings.left[i] == want) starts.add(i);
        rings.set(starts.get(random.nextInt(starts.size())));
        return rings;
    }

    public int size() { return at.length; }

    private int index(int[] at) {
        int i = 0;
        for (int k = at.length - 1; k >= 0; k--) i = i * STEPS + at[k];
        return i;
    }

    private void set(int index) {
        for (int k = 0; k < at.length; k++, index /= STEPS) at[k] = index % STEPS;
    }

    private void turn(int[] at, int ring, int by) {
        at[ring] = Math.floorMod(at[ring] + by, STEPS);
        if (linked[ring] >= 0) at[linked[ring]] = Math.floorMod(at[linked[ring]] + by * way[ring], STEPS);
    }

    /** by: 1 with the clock, -1 against it. */
    public void turn(int ring, int by) { turn(at, ring, by); }
    /** One ring slips, without the others. */
    public void slip(int ring, int by) { at[ring] = Math.floorMod(at[ring] + by, STEPS); }

    public boolean isOpen() { return index(at) == 0; }
    /** Fewest turns that are still needed. */
    public int turnsLeft() { return left[index(at)]; }

    private byte[] distances() {
        int n = at.length, all = 1;
        for (int i = 0; i < n; i++) all *= STEPS;
        byte[] d = new byte[all];
        Arrays.fill(d, (byte) -1);
        d[0] = 0;
        ArrayDeque<Integer> next = new ArrayDeque<>(List.of(0));
        int[] a = new int[n];
        while (!next.isEmpty()) {
            int from = next.poll();
            for (int ring = 0; ring < n; ring++) for (int by = -1; by <= 1; by += 2) {
                for (int k = 0, i = from; k < n; k++, i /= STEPS) a[k] = i % STEPS;
                turn(a, ring, by);
                int to = index(a);
                if (d[to] >= 0) continue;
                d[to] = (byte) (d[from] + 1);
                next.add(to);
            }
        }
        return d;
    }

    /** The best turn from here, as ring * 2 + (1 with the clock, 0 against it), or -1 when it is open. */
    public int bestTurn() {
        if (isOpen()) return -1;
        int now = turnsLeft();
        for (int ring = 0; ring < at.length; ring++) for (int by = -1; by <= 1; by += 2) {
            int[] a = at.clone();
            turn(a, ring, by);
            if (left[index(a)] == now - 1) return ring * 2 + (by + 1) / 2;
        }
        return -1;
    }
}
