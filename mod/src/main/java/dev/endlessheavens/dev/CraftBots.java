package dev.endlessheavens.dev;

import dev.endlessheavens.craft.Brewing;
import dev.endlessheavens.craft.Inscribing;
import dev.endlessheavens.craft.Smithing;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Players of different skill for the two crafts. They see everything late and do nothing exactly. */
final class CraftBots {
    /** delay: ticks until something is noticed. shaky: how far a well-timed press is off, in ticks. careless: how often something is overlooked. */
    enum Skill {
        BEGINNER(9, 2.6F, 0.4F, false), AVERAGE(6, 1.4F, 0.15F, true), EXPERT(4, 0.6F, 0.03F, true);

        final int delay;
        final float shaky, careless;
        final boolean plans;
        Skill(int delay, float shaky, float careless, boolean plans) {
            this.delay = delay;
            this.shaky = shaky;
            this.careless = careless;
            this.plans = plans;
        }
    }

    /** What the bot does with its hands: with the bare game in the tests, through the screen in the pictures. */
    interface Brewer {
        void add(int index);
        void skim(float x, float y);
        void close();
    }

    interface Fire { boolean burns(); }

    private CraftBots() {}

    static final class Brew {
        private final Brewing b;
        private final Skill s;
        private final RandomSource random;
        private final Brewer hands;
        private final Deque<float[]> seen = new ArrayDeque<>();
        private int skimIn;
        private float closeAt = -1;
        private int choice = -1, waited;

        Brew(Brewing b, Skill s, long seed, Brewer hands) {
            this.b = b;
            this.s = s;
            this.hands = hands;
            random = RandomSource.create(seed);
        }

        /** Returns whether to feed the fire. */
        boolean think() {
            float goal = b.zone;
            if (b.phase == Brewing.Phase.CHOOSE) {
                if (choice < 0 || b.ingredients.get(choice).used) {
                    choice = s.plans ? plan() : any();
                    waited = 0;
                }
                goal = s.plans ? b.ingredients.get(choice).heat : 0.5F; // a beginner does not know better
            }
            seen.add(new float[] {b.heat, b.speed, goal});
            float[] then = seen.size() > s.delay ? seen.poll() : seen.peek();
            if (b.phase == Brewing.Phase.CHOOSE && ++waited > 15 && (Math.abs(then[0] - then[2]) < 0.06F && Math.abs(then[1]) < 0.01F || waited > 130)) hands.add(choice);
            if (b.phase == Brewing.Phase.CONDENSE) {
                float per = b.lastRing > b.ring && b.ring > 0 ? b.lastRing - b.ring : 0.025F;
                if (b.ring > 0.9F || closeAt < 0) closeAt = Brewing.TARGET + (float) random.nextGaussian() * s.shaky * per;
                if (b.ring > 0 && b.ring <= closeAt + per / 2) {
                    hands.close();
                    closeAt = -1;
                }
                return false;
            }
            if (--skimIn <= 0) for (Brewing.Bubble bubble : b.bubbles) if (bubble.y > 0.2F && random.nextFloat() > s.careless * 1.6F) {
                hands.skim(bubble.drift(), bubble.y);
                skimIn = 6 + 2 * s.delay;
                break;
            }
            float ahead = then[0] + then[1] * (s.delay + (s.plans ? 16 : 7));
            return ahead < then[2];
        }

        private int any() {
            int i = random.nextInt(b.ingredients.size());
            while (b.ingredients.get(i).used) i = (i + 1) % b.ingredients.size();
            return i;
        }

        /** Tries all orders and takes the first one that never tips over. */
        private int plan() {
            for (int i = 0; i < b.ingredients.size(); i++) if (!b.ingredients.get(i).used && works(i, b.balance, 0)) return i;
            return any();
        }

        private boolean works(int i, int balance, int taken) {
            balance += b.ingredients.get(i).nature;
            taken |= 1 << i;
            if (Math.abs(balance) > b.limit()) return false;
            boolean last = true;
            for (int k = 0; k < b.ingredients.size(); k++) if (!b.ingredients.get(k).used && (taken >> k & 1) == 0) {
                last = false;
                if (works(k, balance, taken)) return true;
            }
            return last;
        }
    }

    static final class Smith {
        private final Smithing w;
        private final Skill s;
        private final RandomSource random;
        private boolean heating = true;
        private int hold, pause;
        boolean fire, hammer;

        Smith(Smithing w, Skill s, long seed) {
            this.w = w;
            this.s = s;
            random = RandomSource.create(seed);
        }

        void think() {
            fire = hammer = false;
            float late = s.delay * 0.0035F;
            if (w.phase == Smithing.Phase.QUENCH) {
                if (heating = w.heat < w.water - w.waterSize || heating && w.heat < w.water + 0.1F) fire = true;
                else hammer = w.heat <= w.water + (float) random.nextGaussian() * s.shaky * 0.012F;
                return;
            }
            if (hold > 0) {
                hammer = --hold > 0;
                pause = 3 + s.delay / 2;
                return;
            }
            if (w.heat < w.coldest + 0.02F - late) heating = true;
            if (heating) {
                fire = true;
                if (w.heat > w.hottest - 0.02F + late) heating = false;
                return;
            }
            if (--pause > 0) return;
            for (int length : new int[] {Smithing.HEAVY + 1, 3}) {
                float at = w.position, way = Math.signum(w.position - w.lastPosition), step = Math.abs(w.position - w.lastPosition);
                for (int i = 0; i <= length; i++) {
                    at += way * step;
                    if (at >= w.left.length || at <= 0) way = -way;
                }
                int part = Mth.clamp((int) at, 0, w.left.length - 1);
                boolean fits = length > 3 ? w.left[part] >= 2 : w.left[part] == 1 || !s.plans && w.left[part] > 0;
                if (!fits && random.nextFloat() > s.careless * 0.05F || Math.abs(at - part - 0.5F) > step * 0.7F) continue;
                hold = Math.max(2, length + 1 + Math.round((float) random.nextGaussian() * s.shaky));
                hammer = true;
                return;
            }
        }
    }

    static int brew(java.util.List<net.minecraft.world.item.ItemStack> goods, float difficulty, Skill s, boolean daring, int secrets, long seed) {
        Brewing b = new Brewing(goods, difficulty, secrets, daring, seed);
        Brew bot = new Brew(b, s, seed + 1, new Brewer() {
            @Override public void add(int index) { b.add(index); }
            @Override public void skim(float x, float y) { b.skim(x, y, 0.1F); }
            @Override public void close() { b.close(); }
        });
        while (b.phase != Brewing.Phase.DONE && b.time < 6000) b.tick(bot.think());
        TICKS[0] = b.time;
        return b.score();
    }

    static int smith(int[] shape, float difficulty, Skill s, int secrets, long seed) {
        Smithing w = new Smithing(shape, difficulty, secrets, seed);
        Smith bot = new Smith(w, s, seed + 1);
        while (w.phase != Smithing.Phase.DONE && w.time < 6000) {
            bot.think();
            w.tick(bot.fire, bot.hammer);
        }
        TICKS[0] = w.time;
        return w.score();
    }

    /** Somebody with a brush. Shaky hands stray from the line, careless ones forget the way or do not see the wave. */
    static final class Scribe {
        private final Inscribing w;
        private final Skill s;
        private final RandomSource random;
        private float x, y, driftX, driftY, speed;
        private int rest, ignored, looking, lastAt = -2, wrong = -1;
        float handX, handY;
        boolean down, look;

        Scribe(Inscribing w, Skill s, long seed) {
            this.w = w;
            this.s = s;
            random = RandomSource.create(seed);
        }

        void think() {
            down = look = false;
            if (w.phase != Inscribing.Phase.DRAW) return;
            if (looking > 0) {
                looking--;
                look = true;
                return;
            }
            if (w.at != lastAt) { // which point comes next?
                lastAt = w.at;
                wrong = -1;
                speed = 0;
                rest = s.delay / 2;
                float doubt = w.faint > 0.25F ? 0 : (1 - w.faint * 4) * (s.careless * 0.7F + 0.012F * w.difficulty);
                if (random.nextFloat() < doubt) {
                    if (s.plans && random.nextFloat() < 0.7F) looking = 14;
                    else wrong = random.nextInt(17);
                }
            }
            int next = w.at < 0 ? w.path[0] : wrong >= 0 ? wrong : w.path[w.at + 1];
            if (w.newsAge == 0 && w.news.equals("wave")) ignored = random.nextFloat() < s.careless * 0.7F ? 1 : 0;
            boolean danger = w.isWave() || w.isWarning() && w.wave < 12 - s.delay && w.inking;
            if (danger && ignored == 0) {
                rest = s.delay;
                return;
            }
            if (rest > 0) {
                rest--;
                return;
            }
            if (!w.inking) { // back to the last point
                if (w.newsAge < 12 && (w.news.equals("wrong") || w.news.equals("strayed"))) wrong = -1;
                int from = w.path[Math.max(0, w.at)];
                x = Inscribing.nodeX(from);
                y = Inscribing.nodeY(from);
                driftX = driftY = 0;
                handX = x;
                handY = y;
                down = true;
                speed = 0.02F;
                return;
            }
            float dx = Inscribing.nodeX(next) - x, dy = Inscribing.nodeY(next) - y, far = Mth.sqrt(dx * dx + dy * dy);
            float wish = (w.slowest + w.fastest) / 2 * (s == Skill.BEGINNER ? 1.25F : 1) * Mth.clamp(far * 5, 0.45F, 1);
            speed = Mth.lerp(0.4F, speed, wish) * (1 + (float) random.nextGaussian() * s.shaky * 0.07F);
            if (far > 0.001F) {
                x += dx / far * Math.min(speed, far);
                y += dy / far * Math.min(speed, far);
            }
            driftX = driftX * 0.8F + (float) random.nextGaussian() * s.shaky * 0.0072F;
            driftY = driftY * 0.8F + (float) random.nextGaussian() * s.shaky * 0.0072F;
            handX = x + driftX;
            handY = y + driftY;
            down = true;
        }
    }

    static int inscribe(int[] path, float difficulty, Skill s, int secrets, long seed) {
        Inscribing w = new Inscribing(path, difficulty, secrets, seed);
        Scribe bot = new Scribe(w, s, seed + 1);
        while (w.phase != Inscribing.Phase.DONE && w.time < 6000) {
            bot.think();
            w.tick(bot.down, bot.handX, bot.handY, bot.look);
        }
        TICKS[0] = w.time;
        return w.score();
    }
    static final int[] TICKS = new int[1];
}
