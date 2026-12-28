package dev.endlessheavens.craft;

import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Refining a pill, without any picture. Every ingredient wants its own heat, and leans towards yin or yang.
 * First the fire is brought to the right heat and an ingredient chosen, then it is dissolved, and in the end the pill is condensed.
 */
public final class Brewing {
    public enum Phase { CHOOSE, DISSOLVE, CONDENSE, DONE }

    public static final class Ingredient {
        public final ItemStack stack;
        /** The heat it wants, 0 to 1. */
        public final float heat;
        /** Below 0 yin, above 0 yang. */
        public final int nature;
        public boolean used, understood;
        Ingredient(ItemStack stack) {
            this.stack = stack;
            Item i = stack.getItem();
            heat = i == herb(6) ? 0.16F : i == herb(1) ? 0.22F : i == herb(7) ? 0.5F : i == herb(8) ? 0.64F : i == Items.DIAMOND ? 0.3F : i == herb(0) ? 0.38F : i == herb(2) ? 0.46F : i == ModItems.SPIRIT_STONE.get() ? 0.54F : i == herb(3) ? 0.6F
                    : i == herb(4) ? 0.68F : i == ModItems.BEAST_CORE.get() ? 0.74F : 0.8F;
            nature = i == herb(6) || i == herb(1) || i == Items.DIAMOND || i == Items.NETHERITE_SCRAP ? -2 : i == herb(2) || i == herb(4) ? -1 : i == herb(0) ? 0 : i == herb(5) || i == herb(8) ? 2 : 1;
        }
        private static Item herb(int i) { return ModBlocks.HERBS.get(i).get().asItem(); }
    }

    /** Impurity that rises through the brew. y runs from 0 at the bottom to 1. */
    public static final class Bubble {
        public final float x, wobble;
        public float y;
        Bubble(float x, float wobble) {
            this.x = x;
            this.wobble = wobble;
        }
        public float drift() { return x + Mth.sin(y * 9 + wobble) * 0.03F; }
    }

    /** Where the ring has to be when the hand closes. */
    public static final float TARGET = 0.36F;
    public static final int LIMIT = 2, PATIENCE = 140;

    public final List<Ingredient> ingredients = new ArrayList<>();
    public final List<Bubble> bubbles = new ArrayList<>();
    public final float difficulty, zoneSize;
    private final boolean daring;
    private final int secrets;
    private final RandomSource random;
    public Phase phase = Phase.CHOOSE;
    public float heat = 0.1F, lastHeat = 0.1F, speed, zone = 0.5F, lastZone = 0.5F, purity = 100, progress, needed = 1;
    /** The ring that closes, from 1 to 0, or below 0 while there is none. */
    public float ring = -1, lastRing = -1;
    public int balance, widest, ringsLeft, rings, time, waited, flareIn, flareWay;
    /** What just happened, for the screen: part of a language key. */
    public String news = "";
    public int newsAge;
    public Ingredient current;
    private float phaseShift;
    private int pause, bubbleIn, cleanInARow, calmFlares, sinceFlare = 1000, perfectRings;
    private boolean leftZone;

    public Brewing(List<ItemStack> goods, float difficulty, int secrets, boolean daring, long seed) {
        this.difficulty = difficulty;
        this.secrets = secrets;
        this.daring = daring;
        random = RandomSource.create(seed);
        goods.forEach(s -> ingredients.add(new Ingredient(s)));
        zoneSize = Mth.clamp(0.33F - 0.021F * difficulty, 0.16F, 0.33F) * (knows(Secret.BREATHING_FIRE) ? 1.18F : 1);
        int sum = ingredients.stream().mapToInt(i -> i.nature).sum();
        do balance = random.nextInt(3) - 1; while (Math.abs(balance + sum) > LIMIT); // it always can be done
        rings = ringsLeft = 2 + (difficulty >= 3 ? 1 : 0) + (difficulty >= 5 ? 1 : 0);
        bubbleIn = 60;
        flareIn = nextFlare();
    }

    private boolean knows(Secret s) { return (secrets >> s.ordinal() & 1) != 0; }
    public int limit() { return LIMIT + (knows(Secret.YIN_AND_YANG) ? 1 : 0); }
    private int nextFlare() { return difficulty < 1.5F && !daring ? Integer.MAX_VALUE : Math.round((170 - 9 * difficulty) * (0.7F + 0.6F * random.nextFloat())); }
    public boolean inZone() { return Math.abs(heat - zone) <= zoneSize / 2; }

    private void lose(float amount) { purity = Math.max(0, purity - amount); }
    private void say(String what) {
        news = what;
        newsAge = 0;
    }

    /** One twentieth of a second. */
    public void tick(boolean bellows) {
        time++;
        newsAge++;
        lastHeat = heat;
        lastZone = zone;
        lastRing = ring;
        if (phase == Phase.DONE) return;
        speed = Mth.clamp((speed + (bellows ? 0.003F : -0.003F) * (1 + 0.04F * difficulty)) * 0.95F, -0.034F, 0.034F);
        heat += speed;
        if (heat <= 0 || heat >= 1) {
            heat = Mth.clamp(heat, 0, 1);
            speed = 0;
        }
        if (phase == Phase.CONDENSE) {
            condense();
            return;
        }
        rise();
        if (phase == Phase.CHOOSE) {
            if (++waited > PATIENCE) lose(0.05F); // the brew boils away
            return;
        }
        flare();
        float reach = 0.03F + 0.0095F * difficulty;
        zone = Mth.clamp(current.heat + reach * Mth.sin(time * (0.035F + 0.0025F * difficulty) + phaseShift), zoneSize / 2, 1 - zoneSize / 2);
        if (inZone()) progress++;
        else {
            progress += 0.2F;
            lose(0.09F + 0.013F * difficulty);
            if (progress > 12) leftZone = true;
        }
        if (progress < needed) return;
        cleanInARow = leftZone ? 0 : cleanInARow + 1;
        bestClean = Math.max(bestClean, cleanInARow);
        if (!leftZone) {
            purity = Math.min(100, purity + 1.5F);
            say("clean");
        }
        waited = 0;
        phase = Phase.CHOOSE;
        if (ingredients.stream().allMatch(i -> i.used)) {
            phase = Phase.CONDENSE;
            pause = 30;
            say("condense");
        }
    }
    private int bestClean;

    private void rise() {
        if (difficulty >= 0.4F && --bubbleIn <= 0) {
            bubbles.add(new Bubble(0.12F + 0.76F * random.nextFloat(), random.nextFloat() * 6));
            bubbleIn = Math.round(Math.max(26, 88 - 8 * difficulty) * (0.7F + 0.6F * random.nextFloat()) * (knows(Secret.MOON_DEW) ? 1.7F : 1));
        }
        bubbles.removeIf(b -> {
            b.y += 1 / Math.max(52F, 96 - 5 * difficulty);
            if (b.y < 1) return false;
            lose(1.8F);
            say("impure");
            return true;
        });
    }

    /** Now and then the fire has a will of its own. */
    private void flare() {
        if (flareIn == 24) flareWay = heat > 0.5F ? -1 : 1;
        if (--flareIn > 0) {
            if (++sinceFlare == 30 && !flareLeft) calmFlares++;
            if (sinceFlare < 30 && !inZone()) flareLeft = true;
            return;
        }
        speed += flareWay * (0.02F + 0.0016F * difficulty) * (knows(Secret.WILD_FLAME) ? 0.45F : 1);
        flareIn = nextFlare();
        sinceFlare = 0;
        flareLeft = false;
        say("flare");
    }
    private boolean flareLeft;

    /** Puts an ingredient in. Returns whether that was possible. */
    public boolean add(int index) {
        if (phase != Phase.CHOOSE || index < 0 || index >= ingredients.size() || ingredients.get(index).used) return false;
        current = ingredients.get(index);
        current.used = true;
        float miss = Math.abs(heat - current.heat);
        if (miss <= 0.1F) {
            current.understood = true;
            purity = Math.min(100, purity + 2);
            say("perfect");
        } else {
            lose(Math.min(7, (miss - 0.1F) * 15));
            say(heat < current.heat ? "too_cold" : "too_hot");
        }
        balance += current.nature;
        widest = Math.max(widest, Math.abs(balance));
        int over = Math.abs(balance) - limit();
        if (over > 0) {
            lose(5 + 3 * over);
            say(balance > 0 ? "too_yang" : "too_yin");
        }
        phase = Phase.DISSOLVE;
        progress = 0;
        leftZone = false;
        needed = (58 + 5 * difficulty) * (knows(Secret.HEART_OF_THE_CAULDRON) ? 0.8F : 1);
        phaseShift = -time * (0.035F + 0.0025F * difficulty); // starts where the ingredient wants it
        zone = lastZone = current.heat;
        return true;
    }

    /** Skims off the impurity at this place. Returns whether there was one. */
    public boolean skim(float x, float y, float radius) {
        for (Bubble b : bubbles) if ((b.drift() - x) * (b.drift() - x) + (b.y - y) * (b.y - y) <= radius * radius) {
            bubbles.remove(b);
            return true;
        }
        return false;
    }

    private float ringSpeed() { return 1 / Math.max(26F, 46 - 2.6F * difficulty); }

    private void condense() {
        if (pause > 0) {
            if (--pause == 0) ring = lastRing = 1;
            return;
        }
        ring -= ringSpeed();
        if (ring <= 0.05F) close(9, "missed");
    }

    /** The hand closes around the pill. */
    public boolean close() {
        if (phase != Phase.CONDENSE || ring <= 0 || ring > 0.95F) return false;
        float tolerance = 0.055F * (knows(Secret.ONE_BREATH) ? 1.45F : 1), miss = Math.abs(ring - TARGET) - tolerance;
        if (miss <= 0) perfectRings++;
        close(miss <= 0 ? 0 : Math.min(8, 1 + miss * 24), miss <= 0 ? "perfect" : ring > TARGET ? "too_early" : "too_late");
        return true;
    }

    private void close(float loss, String what) {
        lose(loss);
        say(what);
        ring = lastRing = -1;
        pause = 12 + random.nextInt(14);
        if (--ringsLeft == 0) phase = Phase.DONE;
    }

    public int score() { return Math.round(purity); }
    /** One more pill than usual. */
    public boolean isPlentiful() { return perfectRings == rings; }

    /** The secrets noticed while playing, one bit each, in the order of Secret. */
    public int noticed() {
        return (bestClean >= 2 && purity >= 60 ? 1 : 0) | (ingredients.size() >= 3 && widest <= 1 ? 2 : 0) | (calmFlares >= 2 ? 4 : 0) | (rings >= 3 && perfectRings == rings ? 8 : 0);
    }

    public int understood() {
        int bits = 0;
        for (int i = 0; i < ingredients.size(); i++) if (ingredients.get(i).understood) bits |= 1 << i;
        return bits;
    }
}
