package dev.endlessheavens.heart;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.Soul;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.PlayerDouble;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** After the lightning it is quiet, and in the silence something speaks that the player knows. */
public final class Demons {
    /** Ticks to answer. Saying nothing is an answer as well. */
    private static final int PATIENCE = 900;

    private Demons() {}

    private static void say(ServerPlayer p, ChatFormatting color, String key, Object... args) { p.sendSystemMessage(Component.translatable("message.endlessheavens." + key, args).withStyle(color)); }

    /** Returns whether something has to be said before the breakthrough goes on. */
    public static boolean begin(ServerPlayer p, Cultivation c) {
        if (!Config.INNER_DEMONS.get() || c.realm() == Realm.BODY_TEMPERING) return false;
        List<Memory> awake = Memory.awake(c);
        if (awake.isEmpty()) return false;
        Memory m = awake.getFirst();
        c.heart.facing = m;
        c.heart.wait = PATIENCE;
        c.markChanged();
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.INK, 0x2A0A16, 1.6F), p.getX(), p.getY() + 1, p.getZ(), 40, 1.2, 0.8, 1.2, 0.02);
        p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.5F, 0.7F);
        speak(p, c, m);
        return true;
    }

    private static void speak(ServerPlayer p, Cultivation c, Memory m) {
        Page page = Page.of("demon." + m.id());
        page.option("option.demon_carry", q -> {
            carry(q);
            return null;
        });
        page.option("option.demon_necessary", q -> {
            fight(q, false);
            return null;
        });
        page.option("option.demon_deny", q -> {
            fight(q, true);
            return null;
        });
        Dialogue.open(p, null, m.displayName(), page);
    }

    public static void tick(ServerPlayer p, Cultivation c) {
        Heart h = c.heart;
        if (--h.wait == PATIENCE / 3) say(p, ChatFormatting.DARK_RED, "demon_waits");
        if (h.wait <= 0) fight(p, true);
    }

    /** It is true, and it stays true. That is heavy, and then it is quiet. */
    private static void carry(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        Memory m = c.heart.facing;
        if (m == null) return;
        c.heart.facing = null;
        c.setQi(0);
        c.setDeviation(c.deviation() + Math.max(4, 8 * m.weight(c) - 3 * Memory.light(c)));
        rest(p, c, m);
        CultivationLogic.afterStorm(p);
    }

    private static void rest(ServerPlayer p, Cultivation c, Memory m) {
        c.heart.laid.put(m, m.amount(c));
        c.discover("demon_laid");
        CultivationLogic.addInsight(p, 10 * m.weight(c));
        say(p, ChatFormatting.GOLD, "demon_rests", m.displayName());
        c.markChanged();
    }

    private static void fight(ServerPlayer p, boolean denied) {
        Cultivation c = CultivationLogic.get(p);
        Heart h = c.heart;
        if (h.facing == null) return;
        Memory m = h.facing;
        h.facing = null;
        h.fighting = m;
        h.denied = denied;
        if (CultivationLogic.isMeditating(p)) CultivationLogic.standUp(p);
        int light = Memory.light(c);
        if (light >= 2) say(p, ChatFormatting.GOLD, "demon_light");
        PlayerDouble demon = EndlessHeavens.PLAYER_DOUBLE.get().create(p.serverLevel());
        demon.setupDemon(p);
        demon.setCustomName(Component.translatable("entity.endlessheavens.demon." + m.id()));
        Soul.summon(p, c, demon, strength(m.weight(c), light, denied));
        say(p, ChatFormatting.DARK_RED, denied ? "demon_denied" : "demon_answers");
        c.markChanged();
    }

    /** Heavier memories hit harder, good deeds stand between them and the player. */
    static double strength(int weight, int light, boolean denied) { return (denied ? 0.95 : 0.7) + 0.08 * weight - 0.1 * light; }

    /** It has been beaten. Returns whether it was the last thing in the way. */
    public static boolean won(ServerPlayer p, Cultivation c) {
        Memory m = c.heart.fighting;
        c.heart.fighting = null;
        if (m == null) return true;
        if (c.heart.denied) say(p, ChatFormatting.GRAY, "demon_returns", m.displayName());
        else rest(p, c, m);
        return c.realm() == Realm.GOLDEN_CORE; // on this step there is only ever one demon
    }

    public static void failed(Cultivation c) {
        c.heart.facing = null;
        c.heart.fighting = null;
    }
}
