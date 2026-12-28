package dev.endlessheavens.craft;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Drawing a figure in one go, without any picture. First it shines, then it fades and has to be drawn from memory: from point to
 * point, along straight lines, neither too fast nor too slow. Now and then a wave of Qi runs through the plate. Until it has
 * passed, the brush must not touch it.
 */
public final class Inscribing {
    public enum Phase { STUDY, DRAW, DONE }
    /** How close the brush has to come to a point. */
    public static final float REACH = 0.1F;

    /** The numbers of the points, in the order in which they are visited. */
    public final int[] path;
    public final float difficulty, tolerance, slowest, fastest;
    /** How well the figure can still be seen from memory. */
    public final float faint;
    public final int study, allowedLooks, patience;
    private final int secrets, warning, waveLength;
    private final RandomSource random;
    public Phase phase = Phase.STUDY;
    /** The brush, from -1 to 1. */
    public float x, y, lastX, lastY, integrity = 100;
    /** at: the last point that was reached, as a place in the path, or -1. */
    public int time, at = -1, looks, lifts, waves;
    public boolean inking, looking;
    /** Counts down to the wave, then below zero while it runs. */
    public int wave;
    /** How fast the brush moves, smoothed. */
    public float flow;
    public String news = "";
    public int newsAge;
    /** What was drawn: x, y and thickness. Null breaks the line. */
    public final List<float[]> ink = new ArrayList<>();
    private int inkedFrom;
    private final float[] lines;
    private float off, steady;
    private int ticks, drawing, blots, wavesSurvived, cooldown;
    private boolean lookedBefore, blottedInWave;

    public Inscribing(int[] path, float difficulty, int secrets, long seed) {
        this.path = path.clone();
        this.difficulty = difficulty;
        this.secrets = secrets;
        random = RandomSource.create(seed);
        lines = new float[path.length - 1];
        tolerance = (0.088F - 0.0062F * difficulty) * (knows(Secret.STARLIGHT) ? 1.25F : 1);
        fastest = (0.088F - 0.0042F * difficulty) * (knows(Secret.STEADY_BRUSH) ? 1.2F : 1);
        slowest = (0.010F + 0.0016F * difficulty) * (knows(Secret.STEADY_BRUSH) ? 0.75F : 1);
        faint = Mth.clamp(0.42F - 0.12F * difficulty + (knows(Secret.MEMORY_OF_LINES) ? 0.14F : 0), 0, 0.5F);
        study = Math.round((50 + 11 * lines.length - 5 * difficulty) * (knows(Secret.MEMORY_OF_LINES) ? 1.4F : 1));
        allowedLooks = Math.max(0, 3 - Math.round(difficulty / 2.6F));
        patience = 300 + 90 * lines.length;
        warning = Math.round((24 - 1.3F * difficulty) * (knows(Secret.RIDING_THE_WAVE) ? 1.5F : 1));
        waveLength = Math.round(16 + 1.5F * difficulty);
        wave = nextWave();
    }

    private boolean knows(Secret s) { return (secrets >> s.ordinal() & 1) != 0; }
    private int nextWave() { return difficulty < 0.6F ? Integer.MAX_VALUE : Math.round(150 - 9 * difficulty) + random.nextInt(70); }

    /** Where a point lies. */
    public static float nodeX(int node) { return node == 0 ? 0 : (node > 8 ? 0.45F : 0.9F) * Mth.sin((node - 1) % 8 * Mth.PI / 4); }
    public static float nodeY(int node) { return node == 0 ? 0 : -(node > 8 ? 0.45F : 0.9F) * Mth.cos((node - 1) % 8 * Mth.PI / 4); }
    /** How far a place is from the line between two points. */
    public static float distance(float x, float y, int a, int b) {
        float ax = nodeX(a), ay = nodeY(a), dx = nodeX(b) - ax, dy = nodeY(b) - ay;
        float t = Mth.clamp(((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy), 0, 1);
        return Mth.sqrt(Mth.square(x - ax - t * dx) + Mth.square(y - ay - t * dy));
    }

    public boolean isWave() { return wave <= 0; }
    public boolean isWarning() { return wave > 0 && wave <= warning; }
    public int linesDrawn() { return Math.max(0, at); }
    public int linesLeft() { return lines.length - linesDrawn(); }
    /** -1 too slow, 0 right, 1 too fast. */
    public int pace() { return flow > fastest ? 1 : flow < slowest ? -1 : 0; }

    private void say(String what) {
        news = what;
        newsAge = 0;
    }

    private void blot(String why, float harm) {
        integrity = Math.max(0, integrity - harm);
        blots++;
        cooldown = 8;
        say(why);
        // The ink of the unfinished line is lost, the brush has to start again from the last point
        while (ink.size() > inkedFrom) ink.removeLast();
        ink.add(null);
        inkedFrom = ink.size();
        inking = false;
        off = steady = 0;
        ticks = 0;
        if (integrity <= 0) phase = Phase.DONE;
    }

    /** One twentieth of a second. down: the brush touches the plate. look: the pattern is asked to shine once more. */
    public void tick(boolean down, float toX, float toY, boolean look) {
        if (phase == Phase.DONE) return;
        time++;
        newsAge++;
        lastX = x;
        lastY = y;
        x = Mth.clamp(toX, -1.1F, 1.1F);
        y = Mth.clamp(toY, -1.1F, 1.1F);
        float moved = Mth.sqrt(Mth.square(x - lastX) + Mth.square(y - lastY));
        flow = Mth.lerp(0.3F, flow, moved);
        if (phase == Phase.STUDY) {
            if (time < study && !(down && time > 15)) return;
            phase = Phase.DRAW;
            say("begin");
            return;
        }
        if (cooldown > 0) cooldown--;
        looking = look && !inking;
        if (looking && !lookedBefore) {
            looks++;
            say(looks > allowedLooks ? "look_costly" : "look");
            if (looks > allowedLooks) integrity = Math.max(1, integrity - 6);
        }
        lookedBefore = looking;
        if (--wave == warning) say("warning");
        if (wave == 0) {
            waves++;
            blottedInWave = false;
            say("wave");
        }
        if (wave < 0 && wave <= -waveLength) {
            if (!blottedInWave) wavesSurvived++;
            wave = nextWave();
            say("passed");
        }
        if (++drawing > patience) { // the ink dries
            if (drawing % 20 == 0) integrity = Math.max(1, integrity - 1);
            if (drawing == patience + 1) say("drying");
        }
        if (!down || cooldown > 0) {
            if (inking) lift();
            return;
        }
        if (!inking) {
            int from = Math.max(at, 0);
            if (Mth.square(x - nodeX(path[from])) + Mth.square(y - nodeY(path[from])) > Mth.square(REACH * 1.25F)) return; // it only draws from where the line ends
            if (at < 0) at = 0;
            inking = true;
            flow = (slowest + fastest) / 2;
            ink.add(null);
            inkedFrom = ink.size();
            off = steady = 0;
            ticks = 0;
        }
        if (isWave()) {
            blottedInWave = true;
            blot("burnt", 9 + difficulty);
            return;
        }
        int a = path[at], b = path[at + 1];
        float far = distance(x, y, a, b);
        ink.add(new float[] {x, y, Mth.clamp(1.6F - flow * 14, 0.45F, 1.6F)});
        off += far;
        ticks++;
        if (pace() == 0 || ticks < 4) steady++;
        if (Mth.square(x - nodeX(b)) + Mth.square(y - nodeY(b)) < REACH * REACH) {
            arrive();
            return;
        }
        if (far > tolerance * 3.2F) {
            blot(isOther(b) ? "wrong" : "strayed", 6 + 0.8F * difficulty);
            return;
        }
        if (flow > fastest * 1.9F) blot("spilled", 5 + 0.6F * difficulty);
    }

    /** Whether the brush runs towards a point that does not come next. */
    private boolean isOther(int next) {
        for (int n : path) if (n != next && n != path[at] && Mth.square(x - nodeX(n)) + Mth.square(y - nodeY(n)) < 0.09F) return true;
        return false;
    }

    private void arrive() {
        float straight = Mth.clamp(1.25F - off / ticks / tolerance, 0, 1), even = steady / ticks;
        lines[at] = 0.7F * straight + 0.3F * even;
        steadySum += even;
        say(lines[at] > 0.93F ? "perfect" : lines[at] > 0.7F ? "good" : even < 0.6F ? pace() > 0 ? "too_fast" : "too_slow" : "crooked");
        at++;
        inkedFrom = ink.size();
        off = steady = 0;
        ticks = 0;
        if (at == lines.length) phase = Phase.DONE;
    }
    private float steadySum;

    private void lift() {
        inking = false;
        boolean onPoint = Mth.square(x - nodeX(path[at])) + Mth.square(y - nodeY(path[at])) < Mth.square(REACH * 1.5F);
        if (onPoint || ticks < 3) return;
        lifts++;
        while (ink.size() > inkedFrom) ink.removeLast();
        if (!knows(Secret.ONE_STROKE)) integrity = Math.max(1, integrity - 3);
        say("lifted");
    }

    public int score() {
        if (at < lines.length) return 0;
        float sum = 0;
        for (float l : lines) sum += l;
        return Mth.clamp(Math.round(100 * sum / lines.length - (100 - integrity)), 0, 100);
    }

    /** The secrets that were noticed, as bits, and one more for an especially clean figure. */
    public int noticed() {
        if (at < lines.length) return 0;
        int bits = 0;
        if (lines.length >= 5 && steadySum / lines.length > 0.93F) bits |= 1;
        if (lines.length >= 6 && blots == 0 && lifts == 0) bits |= 2;
        if (difficulty >= 1.5F && looks == 0 && blots == 0) bits |= 4;
        if (wavesSurvived >= 2) bits |= 8;
        if (score() >= 95) bits |= 16;
        return bits;
    }
}
