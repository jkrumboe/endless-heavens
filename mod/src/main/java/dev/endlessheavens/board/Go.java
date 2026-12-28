package dev.endlessheavens.board;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.random.RandomGenerator;

/** Go on nine lines. Area counts, and the second player gets six and a half points for coming second. */
public final class Go extends Position {
    public static final int N = 9, PASS = N * N;
    public static final float KOMI = 6.5F;
    private static final int LONGEST = 300;
    private static final int[][] NEXT = new int[N * N][];
    static {
        for (int p = 0; p < N * N; p++) {
            int x = p % N, y = p / N, n = 0;
            int[] all = new int[4];
            if (x > 0) all[n++] = p - 1;
            if (x < N - 1) all[n++] = p + 1;
            if (y > 0) all[n++] = p - N;
            if (y < N - 1) all[n++] = p + N;
            NEXT[p] = Arrays.copyOf(all, n);
        }
    }

    /** Where nobody may play just now, because the same position would come back. */
    private final int ko;
    public final int passes, played;
    /** Stones taken by the first and by the second player. */
    public final int[] taken;
    private int winner = -2;

    public Go() { this(new byte[N * N], FIRST, -1, 0, 0, new int[2]); }

    private Go(byte[] cells, int turn, int ko, int passes, int played, int[] taken) {
        super(cells, turn);
        this.ko = ko;
        this.passes = passes;
        this.played = played;
        this.taken = taken;
    }

    @Override
    public List<Integer> moves() {
        List<Integer> all = new ArrayList<>();
        for (int p = 0; p < PASS; p++) if (cells[p] == 0 && p != ko && legal(cells, p, (byte) (turn + 1))) all.add(p);
        all.add(PASS);
        return all;
    }

    @Override
    public Go play(int move) {
        if (move == PASS) return new Go(cells, 1 - turn, -1, passes + 1, played + 1, taken);
        byte[] next = cells.clone();
        int[] result = put(next, move, (byte) (turn + 1));
        int[] sum = taken.clone();
        sum[turn] += result[0];
        return new Go(next, 1 - turn, result[1], 0, played + 1, sum);
    }

    @Override
    public int winner() {
        if (passes < 2 && played < LONGEST) return -1;
        if (winner == -2) {
            float[] score = score();
            winner = score[0] > score[1] ? FIRST : SECOND;
        }
        return winner;
    }

    /** Points of both, after stones that cannot live have been taken off. */
    public float[] score() {
        byte[] left = withoutDead();
        int[] area = area(left);
        return new float[] {area[0], area[1] + KOMI};
    }

    /** Plays the end many times at random: groups that nearly always die are dead. */
    byte[] withoutDead() {
        var random = new java.util.SplittableRandom(Arrays.hashCode(cells));
        int rounds = 160;
        int[] mine = new int[PASS];
        for (int i = 0; i < rounds; i++) {
            byte[] end = playout(cells.clone(), i % 2, random);
            for (int p = 0; p < PASS; p++) if (cells[p] != 0 && end[p] == cells[p]) mine[p]++;
        }
        byte[] left = cells.clone();
        boolean[] seen = new boolean[PASS];
        for (int p = 0; p < PASS; p++) {
            if (cells[p] == 0 || seen[p]) continue;
            int[] group = group(cells, p);
            int sum = 0;
            for (int q : group) {
                seen[q] = true;
                sum += mine[q];
            }
            if (sum < 0.4 * rounds * group.length) for (int q : group) left[q] = 0;
        }
        return left;
    }

    // --- Stones ---

    static int[] area(byte[] b) {
        int[] area = new int[2];
        boolean[] seen = new boolean[PASS];
        for (int p = 0; p < PASS; p++) {
            if (b[p] != 0) {
                area[b[p] - 1]++;
                continue;
            }
            if (seen[p]) continue;
            int[] empty = group(b, p);
            int touches = 0;
            for (int q : empty) {
                seen[q] = true;
                for (int n : NEXT[q]) touches |= b[n];
            }
            if (touches == 1 || touches == 2) area[touches - 1] += empty.length;
        }
        return area;
    }

    private static int[] group(byte[] b, int from) {
        int[] all = new int[PASS];
        boolean[] in = new boolean[PASS];
        int n = 1;
        all[0] = from;
        in[from] = true;
        for (int i = 0; i < n; i++) for (int q : NEXT[all[i]]) if (b[q] == b[from] && !in[q]) {
            in[q] = true;
            all[n++] = q;
        }
        return Arrays.copyOf(all, n);
    }

    private static boolean breathes(byte[] b, int from) {
        byte color = b[from];
        for (int q : NEXT[from]) if (b[q] == 0) return true;
        for (int p : group(b, from)) for (int q : NEXT[p]) if (b[q] == 0) return true;
        return color == 0;
    }

    private static boolean legal(byte[] b, int p, byte color) {
        for (int q : NEXT[p]) if (b[q] == 0) return true;
        b[p] = color;
        boolean ok = breathes(b, p);
        for (int q : NEXT[p]) if (!ok && b[q] == 3 - color && !breathes(b, q)) ok = true;
        b[p] = 0;
        return ok;
    }

    /** Puts a stone and takes away what has no air left. Returns how many, and the place of the ko or -1. */
    private static int[] put(byte[] b, int p, byte color) {
        b[p] = color;
        int count = 0, last = -1;
        for (int q : NEXT[p]) if (b[q] == 3 - color && !breathes(b, q)) for (int r : group(b, q)) {
            b[r] = 0;
            last = r;
            count++;
        }
        boolean ko = count == 1 && group(b, p).length == 1;
        if (ko) for (int q : NEXT[p]) if (b[q] == 0 && q != last) ko = false;
        return new int[] {count, ko ? last : -1};
    }

    private static boolean ownEye(byte[] b, int p, byte color) {
        for (int q : NEXT[p]) if (b[q] != color) return false;
        int x = p % N, y = p / N, bad = 0, corners = 0;
        for (int dx = -1; dx <= 1; dx += 2) for (int dy = -1; dy <= 1; dy += 2) {
            if (x + dx < 0 || x + dx >= N || y + dy < 0 || y + dy >= N) continue;
            corners++;
            if (b[p + dx + dy * N] == 3 - color) bad++;
        }
        return corners < 4 ? bad == 0 : bad < 2;
    }

    /** Both sides play anywhere except into their own eyes until nothing is left to do. */
    static byte[] playout(byte[] b, int turn, RandomGenerator random) {
        int[] free = new int[PASS];
        int ko = -1, passes = 0;
        for (int moves = 0; moves < 180 && passes < 2; moves++, turn = 1 - turn) {
            byte color = (byte) (turn + 1);
            int n = 0;
            for (int p = 0; p < PASS; p++) if (b[p] == 0) free[n++] = p;
            int at = -1;
            while (n > 0) {
                int i = random.nextInt(n), p = free[i];
                free[i] = free[--n];
                if (p == ko || ownEye(b, p, color) || !legal(b, p, color)) continue;
                at = p;
                break;
            }
            if (at < 0) {
                passes++;
                ko = -1;
                continue;
            }
            passes = 0;
            ko = put(b, at, color)[1];
        }
        return b;
    }

    // --- An opponent ---

    private static final class Node {
        final Go at;
        final int move;
        final List<Node> next = new ArrayList<>();
        private List<Integer> open;
        int visits;
        /** For whoever moved to get here. */
        double wins;

        Node(Go at, int move) {
            this.at = at;
            this.move = move;
        }
    }

    /** Level 0 to 2. Tries out many endings and picks the move after which most of them were good. */
    int think(int level, RandomGenerator random) {
        long until = System.nanoTime() + 1_600_000_000L;
        if (passes == 1) { // the other one thinks it is over
            float[] score = score();
            if (score[turn] > score[1 - turn]) return PASS;
        }
        Node root = new Node(this, -1);
        int rounds = level == 0 ? 90 : level == 1 ? 900 : 9000;
        for (int i = 0; i < rounds && (i % 32 != 0 || System.nanoTime() < until); i++) {
            List<Node> path = new ArrayList<>(List.of(root));
            Node n = root;
            while (true) {
                if (n.open == null) {
                    n.open = new ArrayList<>();
                    if (n.at.passes < 2) for (int m : n.at.moves()) if (m == PASS || !ownEye(n.at.cells, m, (byte) (n.at.turn + 1)) && n.at.sensible(m)) n.open.add(m);
                    if (n.open.size() > 1 && n.at.played < 30) n.open.remove((Integer) PASS);
                }
                if (!n.open.isEmpty()) {
                    int m = n.open.remove(random.nextInt(n.open.size()));
                    Node child = new Node(n.at.play(m), m);
                    n.next.add(child);
                    path.add(child);
                    n = child;
                    break;
                }
                if (n.next.isEmpty()) break;
                Node best = null;
                double most = -1, log = Math.log(n.visits + 1);
                for (Node c : n.next) {
                    double value = c.wins / c.visits + 0.7 * Math.sqrt(log / c.visits);
                    if (value > most) {
                        most = value;
                        best = c;
                    }
                }
                path.add(best);
                n = best;
            }
            int[] area = area(n.at.passes >= 2 ? n.at.cells : playout(n.at.cells.clone(), n.at.turn, random));
            int won = area[0] > area[1] + KOMI ? 0 : 1;
            for (Node p : path) {
                p.visits++;
                if (1 - p.at.turn == won) p.wins++;
            }
        }
        Node best = null;
        for (Node c : root.next) if (best == null || c.visits > best.visits) best = c;
        return best == null ? PASS : best.move;
    }

    /** The first moves of a game do not belong on the edge. */
    private boolean sensible(int p) {
        if (played > 14) return true;
        int x = p % N, y = p / N;
        if (x > 0 && y > 0 && x < N - 1 && y < N - 1) return true;
        for (int q : NEXT[p]) if (cells[q] != 0) return true;
        return false;
    }
}
