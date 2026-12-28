package dev.endlessheavens.board;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.random.RandomGenerator;
import javax.annotation.Nullable;

/** Chess with all of its rules. Jade (1 to 6) moves first and stands on rows 7 and 6, red is the same plus 8. A move is from + 64 * to + 4096 * what a pawn becomes (0: queen). */
public final class Chess extends Position {
    public static final int PAWN = 1, KNIGHT = 2, BISHOP = 3, ROOK = 4, QUEEN = 5, KING = 6, RED = 8;
    private static final int[][] LINES = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}}, SLANTS = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}},
            JUMPS = {{1, 2}, {2, 1}, {-1, 2}, {-2, 1}, {1, -2}, {2, -1}, {-1, -2}, {-2, -1}}, AROUND = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final int[] WORTH = {0, 100, 320, 330, 500, 900, 0};
    private static final int MATE = 100000;

    /** Bits: jade short, jade long, red short, red long. */
    private final int castling;
    /** The field a pawn has just jumped over, or -1. */
    private final int passed;
    private final int quiet;
    @Nullable private final Chess before;
    private List<Integer> moves;

    public Chess() { this(start(), FIRST, 15, -1, 0, null); }

    private Chess(byte[] cells, int turn, int castling, int passed, int quiet, @Nullable Chess before) {
        super(cells, turn);
        this.castling = castling;
        this.passed = passed;
        this.quiet = quiet;
        this.before = before;
    }

    private static byte[] start() {
        byte[] b = new byte[64], row = {ROOK, KNIGHT, BISHOP, QUEEN, KING, BISHOP, KNIGHT, ROOK};
        for (int x = 0; x < 8; x++) {
            b[x] = (byte) (row[x] + RED);
            b[8 + x] = PAWN + RED;
            b[48 + x] = PAWN;
            b[56 + x] = row[x];
        }
        return b;
    }

    /** For tests: rows from the top, small letters are red. */
    static Chess of(String rows, int turn, int castling) {
        byte[] b = new byte[64];
        String all = rows.replace("/", "");
        for (int i = 0; i < 64; i++) {
            char c = all.charAt(i);
            int kind = ".pnbrqk".indexOf(Character.toLowerCase(c));
            b[i] = (byte) (kind <= 0 ? 0 : Character.isLowerCase(c) ? kind + RED : kind);
        }
        return new Chess(b, turn, castling, -1, 0, null);
    }

    public static int side(int piece) { return piece >= RED ? SECOND : FIRST; }
    public static int kind(int piece) { return piece & 7; }

    @Override
    public List<Integer> moves() {
        if (moves != null) return moves;
        List<Integer> all = new ArrayList<>();
        for (int m : candidates()) if (!move(m).attacked(turn)) all.add(m);
        return moves = all;
    }

    @Override
    public Chess play(int move) { return move(move); }

    @Override
    public int winner() {
        if (moves().isEmpty()) return inCheck() ? 1 - turn : DRAW;
        if (quiet >= 100 || repeated() >= 3) return DRAW;
        int strong = 0, light = 0;
        for (byte p : cells) {
            int k = kind(p);
            if (k == PAWN || k == ROOK || k == QUEEN) strong++;
            if (k == KNIGHT || k == BISHOP) light++;
        }
        return strong == 0 && light < 2 ? DRAW : -1;
    }

    private int repeated() {
        int n = 1, left = quiet;
        for (Chess c = before; c != null && left > 0; c = c.before, left--) if (c.turn == turn && c.castling == castling && c.passed == passed && Arrays.equals(c.cells, cells)) n++;
        return n;
    }

    public boolean inCheck() { return attacked(turn); }

    private int king(int side) {
        for (int i = 0; i < 64; i++) if (cells[i] != 0 && kind(cells[i]) == KING && side(cells[i]) == side) return i;
        return -1;
    }

    /** Whether the king of that side could be taken. */
    private boolean attacked(int side) {
        int king = king(side);
        return king < 0 || threatened(king, side);
    }

    private boolean threatened(int at, int side) {
        int x = at % 8, y = at / 8, other = side == FIRST ? RED : 0;
        for (int[] d : JUMPS) if (get(x + d[0], y + d[1]) == other + KNIGHT) return true;
        for (int[] d : AROUND) if (get(x + d[0], y + d[1]) == other + KING) return true;
        int front = side == FIRST ? -1 : 1;
        if (get(x - 1, y + front) == other + PAWN || get(x + 1, y + front) == other + PAWN) return true;
        return ray(x, y, LINES, other + ROOK, other + QUEEN) || ray(x, y, SLANTS, other + BISHOP, other + QUEEN);
    }

    private boolean ray(int x, int y, int[][] ways, int a, int b) {
        for (int[] d : ways) for (int i = 1; i < 8; i++) {
            int p = get(x + d[0] * i, y + d[1] * i);
            if (p == a || p == b) return true;
            if (p != 0) break;
        }
        return false;
    }

    /** -1 outside the board. */
    private int get(int x, int y) { return x < 0 || y < 0 || x > 7 || y > 7 ? -1 : cells[x + y * 8]; }

    private List<Integer> candidates() {
        List<Integer> all = new ArrayList<>(48);
        for (int from = 0; from < 64; from++) {
            int p = cells[from];
            if (p == 0 || side(p) != turn) continue;
            int x = from % 8, y = from / 8;
            switch (kind(p)) {
                case PAWN -> {
                    int d = turn == FIRST ? -1 : 1;
                    if (get(x, y + d) == 0) {
                        pawn(all, from, x, y + d);
                        if (y == (turn == FIRST ? 6 : 1) && get(x, y + 2 * d) == 0) all.add(from + 64 * (x + (y + 2 * d) * 8));
                    }
                    for (int dx = -1; dx <= 1; dx += 2) {
                        int t = get(x + dx, y + d);
                        if (t > 0 && side(t) != turn || t == 0 && passed == x + dx + (y + d) * 8) pawn(all, from, x + dx, y + d);
                    }
                }
                case KNIGHT -> step(all, from, JUMPS, 1);
                case BISHOP -> step(all, from, SLANTS, 7);
                case ROOK -> step(all, from, LINES, 7);
                case QUEEN -> step(all, from, AROUND, 7);
                default -> {
                    step(all, from, AROUND, 1);
                    int bits = castling >> 2 * turn;
                    if ((bits & 3) != 0 && !threatened(from, turn)) {
                        if ((bits & 1) != 0 && cells[from + 1] == 0 && cells[from + 2] == 0 && !threatened(from + 1, turn)) all.add(from + 64 * (from + 2));
                        if ((bits & 2) != 0 && cells[from - 1] == 0 && cells[from - 2] == 0 && cells[from - 3] == 0 && !threatened(from - 1, turn)) all.add(from + 64 * (from - 2));
                    }
                }
            }
        }
        return all;
    }

    private static void pawn(List<Integer> all, int from, int x, int y) {
        int move = from + 64 * (x + y * 8);
        all.add(move);
        if (y == 0 || y == 7) for (int kind : new int[] {KNIGHT, BISHOP, ROOK}) all.add(move + 4096 * kind);
    }

    private void step(List<Integer> all, int from, int[][] ways, int far) {
        for (int[] d : ways) for (int i = 1; i <= far; i++) {
            int x = from % 8 + d[0] * i, y = from / 8 + d[1] * i, t = get(x, y);
            if (t < 0 || t > 0 && side(t) == turn) break;
            all.add(from + 64 * (x + y * 8));
            if (t > 0) break;
        }
    }

    private Chess move(int m) {
        int from = m & 63, to = m >> 6 & 63, become = m >> 12, p = cells[from], k = kind(p);
        byte[] b = cells.clone();
        boolean takes = b[to] != 0;
        b[to] = (byte) p;
        b[from] = 0;
        int jumped = -1;
        if (k == PAWN) {
            if (to == passed) b[to + (turn == FIRST ? 8 : -8)] = 0;
            if (Math.abs(to - from) == 16) jumped = (from + to) / 2;
            if (to < 8 || to >= 56) b[to] = (byte) ((become == 0 ? QUEEN : become) + (turn == SECOND ? RED : 0));
        }
        if (k == KING && Math.abs(to - from) == 2) {
            int corner = to > from ? from + 3 : from - 4;
            b[(from + to) / 2] = b[corner];
            b[corner] = 0;
        }
        int rights = castling;
        for (int at : new int[] {from, to}) rights &= switch (at) { case 63 -> ~1; case 56 -> ~2; case 60 -> ~3; case 7 -> ~4; case 0 -> ~8; case 4 -> ~12; default -> ~0; };
        return new Chess(b, 1 - turn, rights, jumped, takes || k == PAWN ? 0 : quiet + 1, this);
    }

    // --- An opponent ---

    /** From the view of whoever moves next. */
    private int value() {
        int sum = 0, light = 0;
        for (byte p : cells) if (kind(p) > PAWN && kind(p) < KING) light += WORTH[kind(p)];
        for (int i = 0; i < 64; i++) {
            int p = cells[i];
            if (p == 0) continue;
            int side = side(p), x = i % 8, y = side == FIRST ? i / 8 : 7 - i / 8, middle = 6 - Math.abs(2 * x - 7) / 2 - Math.abs(2 * y - 7) / 2;
            int v = WORTH[kind(p)] + switch (kind(p)) {
                case PAWN -> (6 - y) * (light < 2600 ? 14 : 4) + (x > 1 && x < 6 && (y == 3 || y == 4) ? 16 : 0);
                case KNIGHT -> middle * 8 - 20;
                case BISHOP -> middle * 5 - 10;
                case ROOK -> y == 1 ? 18 : 0;
                case QUEEN -> middle * 2;
                default -> light < 2600 ? middle * 8 : y == 7 && (x > 5 || x < 3) ? 30 : -14 * (7 - y);
            };
            sum += side == turn ? v : -v;
        }
        return sum;
    }

    private static final class Late extends RuntimeException {
        Late() { super(null, null, false, false); }
    }

    /** Level 0 to 2: how many moves ahead, and how often something is overlooked. */
    int think(int level, RandomGenerator random) {
        List<Integer> all = new ArrayList<>(moves());
        if (level == 0 && random.nextInt(4) == 0) return all.get(random.nextInt(all.size()));
        long until = System.nanoTime() + 1_600_000_000L;
        int best = all.get(random.nextInt(all.size())), noise = level == 0 ? 90 : level == 1 ? 24 : 6;
        java.util.Collections.shuffle(all, new java.util.Random(random.nextLong()));
        int[] extra = new int[all.size()];
        for (int i = 0; i < extra.length; i++) extra[i] = random.nextInt(noise);
        for (int depth = 1; depth <= (level == 0 ? 1 : level == 1 ? 2 : 5); depth++) {
            int most = Integer.MIN_VALUE, found = best;
            try {
                for (int i = 0; i < all.size(); i++) {
                    Chess next = move(all.get(i));
                    int v = next.repeated() >= 2 ? 0 : worth(extra[i], -next.search(depth - 1, -MATE * 2, -(most == Integer.MIN_VALUE ? -MATE * 2 : most - extra[i]), level > 0, 1, until));
                    if (v > most) {
                        most = v;
                        found = all.get(i);
                    }
                }
            } catch (Late e) {
                break;
            }
            best = found;
        }
        return best;
    }

    /** Moods only matter as long as nobody is about to win. */
    private static int worth(int mood, int value) { return Math.abs(value) > MATE / 2 ? value : value + mood; }

    private int search(int depth, int low, int high, boolean calm, int far, long until) {
        if (System.nanoTime() > until) throw new Late();
        if (depth <= 0 && !calm) return value();
        if (quiet >= 100) return 0;
        boolean check = attacked(turn);
        if (depth <= 0 && !check) { // only look at what is taken next
            int v = value();
            if (v >= high || far > 9) return v;
            low = Math.max(low, v);
        }
        List<Integer> all = candidates();
        if (depth <= 0 && !check) all.removeIf(m -> cells[m >> 6 & 63] == 0);
        all.sort(Comparator.comparingInt(m -> -(WORTH[kind(cells[m >> 6 & 63])] * 10 - (cells[m >> 6 & 63] == 0 ? 0 : kind(cells[m & 63])))));
        boolean any = false;
        for (int m : all) {
            Chess next = move(m);
            if (next.attacked(turn)) continue;
            any = true;
            int v = -next.search(depth - 1, -high, -low, calm, far + 1, until);
            if (v >= high) return v;
            low = Math.max(low, v);
        }
        if (!any && (depth > 0 || check)) return check ? -MATE + far : 0;
        return low;
    }
}
