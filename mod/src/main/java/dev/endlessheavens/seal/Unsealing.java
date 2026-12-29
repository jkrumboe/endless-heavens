package dev.endlessheavens.seal;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.network.Network;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Somebody works on a seal. Every turn is checked here, the screen only shows it. */
public final class Unsealing {
    public enum News { WORKING, BACKLASH, BROKEN, NO_QI, NO_INSIGHT, TOO_STRONG }
    /** Instead of the number of a ring. */
    public static final int LOOK = 100, FORCE = 101, LEAVE = 102;
    public static final float LOOK_COST = 4;

    private static final Map<ServerPlayer, Work> RUNNING = new WeakHashMap<>();

    private static final class Work {
        final BlockPos pos;
        final int tier, bears;
        final SealRings rings;
        final Component name;
        final Consumer<ServerPlayer> broken;
        int strain;

        Work(ServerPlayer p, BlockPos pos, int tier, Component name, Consumer<ServerPlayer> broken) {
            this.pos = pos;
            this.tier = tier;
            this.name = name;
            this.broken = broken;
            rings = SealRings.create(tier, RandomSource.create(p.serverLevel().getSeed() ^ pos.asLong() * 31 + tier));
            Cultivation c = CultivationLogic.get(p);
            bears = Math.max(rings.turnsLeft() + 1, rings.turnsLeft() + 2 + Math.round(5 * c.insight() / c.trainingCap()) + 3 * (c.realm().ordinal() - realm(tier).ordinal())) + (c.artisan.knows(dev.endlessheavens.craft.Secret.KEY_AND_LOCK) ? 4 : 0);
        }
    }

    private Unsealing() {}

    /** The realm of whoever could have made such a seal. */
    public static Realm realm(int tier) { return Realm.byIndex(Mth.clamp(tier, 1, 5)); }

    public static void start(ServerPlayer p, BlockPos pos, int tier, Component name, Consumer<ServerPlayer> broken) {
        Work w = new Work(p, pos, tier, name, broken);
        RUNNING.put(p, w);
        p.serverLevel().playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1, 1.4F);
        tell(p, w, News.WORKING, -1);
    }

    /** For tests and bots. */
    @Nullable
    public static SealRings rings(ServerPlayer p) { return RUNNING.containsKey(p) ? RUNNING.get(p).rings : null; }

    public static float turnCost(Cultivation c, int tier) { return realm(tier).storage(0) * (0.03F + 0.005F * tier); }

    public static void act(ServerPlayer p, int what, int by) {
        Work w = RUNNING.get(p);
        if (w == null) return;
        if (what == LEAVE || !p.isAlive() || !p.blockPosition().closerThan(w.pos, 10)) {
            RUNNING.remove(p);
            return;
        }
        Cultivation c = CultivationLogic.get(p);
        ServerLevel level = p.serverLevel();
        if (what == LOOK) {
            if (c.insight() < LOOK_COST) tell(p, w, News.NO_INSIGHT, -1);
            else {
                c.setInsight(c.insight() - LOOK_COST);
                tell(p, w, News.WORKING, w.rings.bestTurn());
            }
            return;
        }
        if (what == FORCE) {
            if (c.realm().ordinal() < realm(w.tier).ordinal()) tell(p, w, News.TOO_STRONG, -1);
            else if (c.qi() < c.maxQi() * 0.6F) tell(p, w, News.NO_QI, -1);
            else {
                c.setQi(0);
                wound(p, 0.45F);
                CultivationLogic.addDeviation(p, 18);
                if (p.isAlive()) open(p, w, false);
            }
            return;
        }
        if (what < 0 || what >= w.rings.size() || by != 1 && by != -1) return;
        if (c.qi() < turnCost(c, w.tier)) {
            tell(p, w, News.NO_QI, -1);
            return;
        }
        c.setQi(c.qi() - turnCost(c, w.tier));
        w.rings.turn(what, by);
        level.playSound(null, w.pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F, 0.7F + 0.12F * what);
        if (w.rings.isOpen()) {
            open(p, w, true);
            return;
        }
        if (++w.strain < w.bears) {
            tell(p, w, News.WORKING, -1);
            return;
        }
        // The seal strikes back, and one ring slips
        w.strain = 0;
        w.rings.slip(level.random.nextInt(w.rings.size()), level.random.nextBoolean() ? 1 : -1);
        if (w.rings.isOpen()) w.rings.slip(0, 1);
        wound(p, 0.12F + 0.04F * w.tier);
        CultivationLogic.addDeviation(p, 4 + 2 * w.tier);
        level.playSound(null, w.pos, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.7F, 1.5F);
        Qi.send(level, Qi.of(Qi.Look.SPARK, 0xC08CFF, 2), p.getX(), p.getY() + 1, p.getZ(), 24, 0.4, 0.7, 0.4, 0.05);
        tell(p, w, News.BACKLASH, -1);
    }

    /** Hurts, but never kills. */
    private static void wound(ServerPlayer p, float part) {
        float harm = Math.min(p.getHealth() - 1, p.getMaxHealth() * part);
        if (harm > 0) p.setHealth(p.getHealth() - harm);
        p.hurtMarked = true;
    }

    private static void open(ServerPlayer p, Work w, boolean skill) {
        RUNNING.remove(p);
        tell(p, w, News.BROKEN, -1);
        ServerLevel level = p.serverLevel();
        double x = w.pos.getX() + 0.5, y = w.pos.getY() + 0.6, z = w.pos.getZ() + 0.5;
        level.playSound(null, w.pos, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 1.6F, 0.6F);
        level.playSound(null, w.pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.4F, 1.3F);
        Qi.burst(level, x, y, z, skill ? Qi.GOLD : 0xC08CFF, 40, 0.15);
        Qi.send(level, Qi.of(Qi.Look.RUNE, Qi.GOLD, 1.3F, 50), x, y + 0.5, z, 14, 0.6, 0.6, 0.6, 0.04);
        if (skill) CultivationLogic.addInsight(p, 5 * w.tier + 3);
        CultivationLogic.get(p).discover("unsealed");
        if (skill && w.tier >= 2) dev.endlessheavens.craft.Workshop.discover(p, dev.endlessheavens.craft.Secret.KEY_AND_LOCK);
        w.broken.accept(p);
    }

    private static void tell(ServerPlayer p, Work w, News news, int hint) {
        List<Integer> at = new ArrayList<>(), links = new ArrayList<>();
        for (int i = 0; i < w.rings.size(); i++) {
            at.add(w.rings.at[i]);
            links.add(w.rings.linked[i] < 0 ? -1 : w.rings.linked[i] * 2 + (w.rings.way[i] > 0 ? 1 : 0));
        }
        Network.send(p, new Network.UnsealPayload(w.tier, at, links, w.strain, w.bears, news.ordinal(), hint, w.name));
    }
}
