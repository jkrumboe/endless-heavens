package dev.endlessheavens.craft;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Forging a blade, without any picture. The metal has to be hot, but not too hot. The hammer wanders along the blade:
 * every part needs a certain number of blows, a long swing counts twice, and what is finished must not be hit again.
 */
public final class Smithing {
    public enum Phase { FORGE, QUENCH, DONE }
    /** From here on a swing counts twice, and at the end the arm gives in. */
    public static final int HEAVY = 9, LONGEST = 30;

    /** Blows that each part still needs. */
    public final int[] left, shape;
    public final float difficulty, coldest, hottest, sweet, water, waterSize;
    private final int secrets, par, every;
    private final float pace;
    private final RandomSource random;
    public Phase phase = Phase.FORGE;
    public float heat = 0.05F, lastHeat = 0.05F, position, lastPosition, integrity = 100, accuracy;
    public int time, charge, combo, blows, heats, rune = -1, runeTime, lastPart = -1, struck = 1000;
    public String news = "";
    public int newsAge;
    private int way = 1, runeIn, hotInARow, bestHot, bestCombo, fullBlows;
    private float quench;
    private boolean fire, exact;

    public Smithing(int[] shape, float difficulty, int secrets, long seed) {
        this.shape = shape.clone();
        left = shape.clone();
        this.difficulty = difficulty;
        this.secrets = secrets;
        random = RandomSource.create(seed);
        coldest = 0.45F + 0.017F * difficulty;
        hottest = 0.9F - 0.012F * difficulty;
        sweet = (0.27F - 0.023F * difficulty) * (knows(Secret.OLD_MASTERS) ? 1.25F : 1);
        water = 0.52F + 0.2F * random.nextFloat();
        waterSize = (0.06F - 0.004F * difficulty) * (knows(Secret.WHAT_WATER_KNOWS) ? 1.5F : 1);
        pace = 0.052F + 0.0085F * difficulty;
        int work = 0;
        for (int n : shape) work += n;
        par = 2 + (work + 5) / 6;
        every = knows(Secret.SINGING_METAL) ? 3 : 4;
        runeIn = 150;
        position = lastPosition = 0.01F;
    }

    private boolean knows(Secret s) { return (secrets >> s.ordinal() & 1) != 0; }
    public int allowedHeats() { return par; }
    public boolean isIdeal() { return heat >= coldest && heat <= hottest; }
    private void lose(float amount) { integrity = Math.max(0, integrity - amount); }
    private void say(String what) {
        news = what;
        newsAge = 0;
    }

    /** One twentieth of a second. While the metal is in the fire nobody can strike. */
    public void tick(boolean inFire, boolean hammer) {
        time++;
        newsAge++;
        struck++;
        lastHeat = heat;
        lastPosition = position;
        if (phase == Phase.DONE) return;
        if (inFire) {
            if (!fire && ++heats > par && !knows(Secret.FOLDED_STEEL)) {
                lose(2.5F);
                say("tired");
            }
            charge = 0;
            heat = Math.min(1.12F, heat + 0.014F);
            if (heat > 1) {
                lose(0.5F);
                say("burning");
            }
        } else heat = Math.max(0, heat - (0.0026F + 0.0005F * difficulty) * (knows(Secret.COLOUR_OF_HEAT) ? 0.7F : 1) * (phase == Phase.QUENCH ? 1.8F : 1));
        fire = inFire;
        if (inFire) return;
        if (phase == Phase.QUENCH) {
            if (!hammer) charge = 0;
            else if (charge++ == 0) plunge();
            return;
        }
        position += way * pace;
        if (position >= left.length - 0.01F || position <= 0.01F) {
            position = Mth.clamp(position, 0.01F, left.length - 0.01F);
            way = -way;
        }
        runes();
        if (hammer && !spent && charge < LONGEST) charge++;
        else if (charge > 0) {
            int power = charge >= HEAVY ? 2 : 1;
            charge = 0;
            spent = hammer;
            strike(power);
        }
        if (!hammer) spent = false;
    }
    private boolean spent;

    /** On difficult pieces a sign lights up now and then. Hitting it heals the metal. */
    private void runes() {
        if (rune >= 0 && --runeTime <= 0) rune = -1;
        if (difficulty < 1.5F || --runeIn > 0) return;
        runeIn = 130 + random.nextInt(90);
        for (int tries = 0; tries < 8; tries++) {
            int part = random.nextInt(left.length);
            if (left[part] <= 0) continue;
            rune = part;
            runeTime = 90;
            return;
        }
    }

    private void strike(int power) {
        int part = Mth.clamp((int) position, 0, left.length - 1);
        float off = Math.abs(position - part - 0.5F), hit = off <= sweet ? 1 : 1 - (off - sweet) / (0.5F - sweet) * 0.85F;
        lastPart = part;
        struck = 0;
        blows++;
        accuracy += (hit - accuracy) / blows;
        boolean ideal = isIdeal(), good = hit >= 0.75F && ideal && left[part] > 0;
        hotInARow = ideal ? hotInARow + 1 : 0;
        bestHot = Math.max(bestHot, hotInARow);
        combo = good ? combo + 1 : 0;
        bestCombo = Math.max(bestCombo, combo);
        if (left[part] <= 0) {
            lose(4 + 0.8F * difficulty);
            say("finished");
            return;
        }
        if (heat < coldest) {
            lose(4.5F + 0.9F * difficulty);
            say("cold");
            if (power < 2) return;
            power = 1;
        } else if (heat > hottest) {
            lose(2);
            say("hot");
        } else if (hit < 0.35F) {
            lose(1.5F + 0.6F * difficulty);
            say("glance");
            return;
        } else say(hit >= 1 ? "perfect" : "good");
        if (power > left[part]) {
            lose(2 + 0.6F * difficulty);
            say("too_much");
        }
        if (rune == part && hit >= 0.75F) {
            integrity = Math.min(100, integrity + 5);
            rune = -1;
            say("rune");
        }
        left[part] = Math.max(0, left[part] - power);
        if (good && combo % every == 0) spread(part);
        if (good && ++fullBlows % 5 == 0 && knows(Secret.THUNDER_HAMMER)) {
            for (int i = 0; i < left.length; i++) if (left[i] > 0) {
                left[i]--;
                say("thunder");
                break;
            }
        }
        for (int n : left) if (n > 0) return;
        phase = Phase.QUENCH;
        charge = 1; // the hammer has to be let go first
        rune = -1;
        say("quench");
    }

    /** Good blows in a row make the metal sing, and the next part gives way as well. */
    private void spread(int part) {
        for (int next : new int[] {part + way, part - way}) if (next >= 0 && next < left.length && left[next] > 0) {
            left[next]--;
            break;
        }
        say("sings");
    }

    private void plunge() {
        float miss = Math.abs(heat - water);
        exact = miss <= waterSize * 0.4F;
        quench = Mth.clamp(1 - (miss - waterSize) / 0.2F, 0, 1);
        say(quench >= 1 ? "perfect" : heat > water ? "too_early" : "too_late");
        phase = Phase.DONE;
    }

    public int score() { return Math.round(Mth.clamp(integrity - (1 - accuracy) * (40 + 5 * difficulty) - (1 - quench) * 13, 0, 100)); }

    /** The secrets noticed while playing, one bit each, in the order of Secret. */
    public int noticed() { return (bestHot >= 8 ? 1 : 0) | (bestCombo >= 6 ? 2 : 0) | (heats >= par + 2 && score() >= 60 ? 4 : 0) | (exact ? 8 : 0); }
}
