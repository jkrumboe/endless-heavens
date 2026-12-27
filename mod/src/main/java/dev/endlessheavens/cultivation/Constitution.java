package dev.endlessheavens.cultivation;

import static dev.endlessheavens.cultivation.Stat.*;

import dev.endlessheavens.effect.Qi;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * The body someone is born with. The spirit root decides how Qi flows in, the constitution what the flesh does with it.
 * It sleeps at first and wakes up step by step while the body is trained. Add new ones at the end.
 */
public enum Constitution {
    MORTAL(40, 0, 0xB8AE9C, INSIGHT_GAIN.of(0.10), BODY_GAIN.of(0.10)),
    IRON_BONES(11, 1, 0xB9C0CC, ARMOR.of(0.20), HEALTH.of(0.10)),
    CLEAR_VESSEL(11, 1, 0x7FD8F0, MAX_QI.of(0.15), QI_REGEN.of(0.25)),
    SWIFT_WIND(10, 1, 0xA8E6C0, SPEED.of(0.08), COOLDOWN.of(0.06)),
    /** Blows poison, and no poison works. */
    HUNDRED_POISONS(7, 2, 0x8CC63F, HEALTH.of(0.08), CALM.of(0.10)),
    /** Burns whoever is hit, and fire does little. */
    SCORCHING_SUN(6, 2, 0xFF9A3D, TECHNIQUE_DAMAGE.of(0.15), CALM.of(-0.10)),
    /** Slows whoever is hit, and Qi returns twice as fast at night. */
    COLD_MOON(6, 2, 0xB8D8FF, MAX_QI.of(0.10), CALM.of(0.20)),
    /** Lightning, that of a tribulation too, does half as much. */
    THUNDER_MARROW(4, 3, 0xF5E663, SPEED.of(0.06), TECHNIQUE_DAMAGE.of(0.10)),
    /** Whoever is nearly dead starts to heal. */
    EMBER_PHOENIX(3, 3, 0xFF6A4D, HEALTH.of(0.15), QI_REGEN.of(0.20)),
    DRAGON_BLOOD(1, 4, 0xE0484E, ATTACK.of(0.18), HEALTH.of(0.20), BODY_GAIN.of(0.25)),
    /** One blow in eight goes through as if nobody were there. */
    PRIMAL_CHAOS(1, 4, 0xC79BFF, CULTIVATION.of(0.20), TECHNIQUE_DAMAGE.of(0.12), COOLDOWN.of(0.10));

    /** Body training at which it stirs, wakes and is complete. */
    private static final int[] BODY = {0, 60, 200};
    private static final double[] SHARE = {0.5, 1, 1.5};
    public static final int STEPS = 3;

    private final int weight;
    /** 0 ordinary, 1 good, 2 rare, 3 precious, 4 once in a thousand years. */
    public final int rarity;
    public final int color;
    public final Stat.Bonus[] bonuses;

    Constitution(int weight, int rarity, int color, Stat.Bonus... bonuses) {
        this.weight = weight;
        this.rarity = rarity;
        this.color = color;
        this.bonuses = bonuses;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Component displayName() { return Component.translatable("constitution.endlessheavens." + id()).withColor(color); }
    public Component description() { return Component.translatable("constitution.endlessheavens." + id() + ".text"); }
    public Component rarityName() { return Component.translatable("constitution.endlessheavens.rarity." + rarity); }
    public boolean isSpecial() { return this != MORTAL; }

    /** 0 asleep, 1 awake, 2 complete. */
    public static int step(float body) { return body >= BODY[2] ? 2 : body >= BODY[1] ? 1 : 0; }
    /** Body training needed for the next step, or 0. */
    public static int next(float body) { return step(body) == STEPS - 1 ? 0 : BODY[step(body) + 1]; }
    public static double share(float body) { return SHARE[step(body)]; }
    public static Component stepName(int step) { return Component.translatable("constitution.endlessheavens.step." + step); }

    @Nullable
    public static Constitution byName(String name) {
        for (Constitution c : values()) if (c.id().equals(name)) return c;
        return null;
    }

    public static Constitution random(RandomSource random) {
        int roll = random.nextInt(100);
        for (Constitution c : values()) if ((roll -= c.weight) < 0) return c;
        return MORTAL;
    }

    /** Another one that is at least as rare. */
    static Constitution better(Constitution than, RandomSource random) {
        for (int i = 0; i < 400; i++) {
            Constitution c = random(random);
            if (c != than && c.isSpecial() && c.rarity >= than.rarity) return c;
        }
        return than == DRAGON_BLOOD ? PRIMAL_CHAOS : DRAGON_BLOOD;
    }

    // --- What a body does by itself ---

    /** Damage the player is about to take. */
    static float taken(ServerPlayer p, DamageSource source, float amount) {
        Cultivation c = CultivationLogic.get(p);
        int step = step(c.body());
        switch (c.constitution()) {
            case SCORCHING_SUN -> { if (source.is(DamageTypeTags.IS_FIRE)) amount *= new float[] {0.6F, 0.35F, 0.1F}[step]; }
            case THUNDER_MARROW -> { if (source.is(DamageTypeTags.IS_LIGHTNING)) amount *= new float[] {0.75F, 0.5F, 0.35F}[step]; }
            case PRIMAL_CHAOS -> {
                if (source.getEntity() == null || p.getRandom().nextInt(new int[] {12, 8, 6}[step]) != 0) break;
                Qi.send(p.serverLevel(), Qi.of(Qi.Look.INK, c.constitution().color, 1.2F), p.getX(), p.getY() + 1, p.getZ(), 14, 0.3, 0.6, 0.3, 0.03);
                return 0;
            }
            default -> { }
        }
        return amount;
    }

    /** The player has struck someone. */
    static void struck(ServerPlayer p, LivingEntity target) {
        Cultivation c = CultivationLogic.get(p);
        int step = step(c.body());
        switch (c.constitution()) {
            case SCORCHING_SUN -> target.igniteForSeconds(2 + step);
            case COLD_MOON -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30 + 15 * step, step), p);
            case HUNDRED_POISONS -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 50 + 25 * step, step / 2), p);
            default -> { }
        }
    }

    /** Once a second. */
    static void second(ServerPlayer p, Cultivation c) {
        int step = step(c.body());
        ServerLevel level = p.serverLevel();
        switch (c.constitution()) {
            case HUNDRED_POISONS -> {
                p.removeEffect(MobEffects.POISON);
                if (step > 0) p.removeEffect(MobEffects.WITHER);
            }
            case COLD_MOON -> { if (level.isNight() && level.canSeeSky(p.blockPosition())) c.setQi(c.qi() + (1 + c.maxQi() * 0.004F) * (1 + step)); }
            case EMBER_PHOENIX -> {
                if (p.getHealth() > p.getMaxHealth() * 0.35F) break;
                p.heal(p.getMaxHealth() * 0.02F * (1 + step));
                Qi.send(level, Qi.of(Qi.Look.EMBER, 0xFF8A3D, 1.4F), p.getX(), p.getY() + 0.8, p.getZ(), 10, 0.4, 0.6, 0.4, 0.03);
            }
            default -> { }
        }
    }

    /** Tells the player that their body has changed. */
    static void stirred(ServerPlayer p, int step) {
        Cultivation c = CultivationLogic.get(p);
        if (!c.constitution().isSpecial() || !c.isTested()) return;
        p.sendSystemMessage(Component.translatable("message.endlessheavens.body_step." + step, c.constitution().displayName()));
        Qi.burst(p.serverLevel(), p.getX(), p.getY(), p.getZ(), c.constitution().color, 60, 0.15);
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.LOTUS, c.constitution().color, 2, 80), p.getX(), p.getY() + 0.07, p.getZ(), 1, 0, 0, 0, 0);
    }
}
