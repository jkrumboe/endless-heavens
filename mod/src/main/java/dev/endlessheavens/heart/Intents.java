package dev.endlessheavens.heart;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.technique.Combat;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import dev.endlessheavens.city.Hours;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Where an intent is found, and what it makes of the techniques of its owner. */
public final class Intents {
    public static final Realm EARLIEST = Realm.QI_TRANSFORMATION;
    public static final int INSIGHT = 180;
    private static final int LISTEN = 30, FLOW = 100, MOON = 120;
    /** Embers on somebody: how many, and until when they glow. */
    private record Embers(int count, long until) {}
    private static final Map<LivingEntity, Embers> EMBERS = new WeakHashMap<>();
    /** The force that goes on to others does not go on from there. */
    private static boolean echo;

    private Intents() {}

    // --- Finding one ---

    /** What there is still missing, as part of a language key, or null. */
    @Nullable
    public static String problem(Cultivation c) {
        if (c.realm().ordinal() < EARLIEST.ordinal()) return "realm";
        int perfect = 0;
        for (Technique t : Technique.values()) if (c.knows(t) && Technique.masteryLevel(c.mastery(t)) >= Technique.MAX_MASTERY) perfect++;
        if (perfect < (c.heart.graduated ? 1 : 2)) return c.heart.graduated ? "mastery_taught" : "mastery";
        return c.insight() < INSIGHT && c.heart.intent == null ? "insight" : null;
    }

    /** What this place would tell somebody who sits here for long enough. */
    @Nullable
    static Intent at(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos at = p.blockPosition();
        int water = 0, leaves = 0;
        boolean fire = false;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-5, -2, -5), at.offset(5, 4, 5))) {
            BlockState s = level.getBlockState(q);
            if (s.isAir()) continue;
            if (s.is(BlockTags.LEAVES)) leaves++;
            else if (q.getY() <= at.getY() && s.getFluidState().is(FluidTags.WATER)) water++;
            else if (s.is(Blocks.LAVA) || s.is(BlockTags.FIRE) || CampfireBlock.isLitCampfire(s)) fire |= q.closerThan(at, 4.5);
        }
        boolean sky = level.canSeeSky(at.above()), rain = level.isRaining() && sky;
        if (rain && (p.getMainHandItem().is(ItemTags.SWORDS) || p.getMainHandItem().has(ModItems.SOUL.get()))) return Intent.EDGE;
        if (fire) return Intent.FLAME;
        if (at.getY() > level.getSeaLevel() + 30 && Masters.isHigh(p)) return Intent.MOUNTAIN;
        if (water >= 14) return Intent.RIVER;
        if (leaves >= 14) return Intent.LEAF;
        return sky && !rain && Hours.isDark(level) ? Intent.MOON : null;
    }

    static void second(ServerPlayer p, Cultivation c, boolean sits) {
        Heart h = c.heart;
        if (!sits || c.inTribulation() || h.tester >= 0) {
            h.listening = 0;
            h.heard = null;
            return;
        }
        if (c.realm().ordinal() < EARLIEST.ordinal() || p.tickCount % 60 >= 20 && h.heard == null) return;
        if (p.tickCount % 60 < 20) {
            Intent here = at(p);
            if (here != h.heard) h.listening = 0;
            h.heard = here;
        }
        if (h.heard == null) return;
        h.listening++;
        Intent here = h.heard;
        if (h.intent == here) { // comes home
            if (h.depth < 1000) deepen(p, c, 0.25F);
            return;
        }
        if (h.refused.contains(here)) return;
        String problem = problem(c);
        if (h.listening == 6) p.sendSystemMessage(Component.translatable("message.endlessheavens.intent_near." + here.id()).withStyle(ChatFormatting.ITALIC, ChatFormatting.AQUA));
        if (problem != null) {
            if (h.listening == 14) p.sendSystemMessage(Component.translatable("message.endlessheavens.intent_missing." + problem, INSIGHT).withStyle(ChatFormatting.GRAY));
            return;
        }
        if (h.listening % 2 == 0) Qi.send(p.serverLevel(), Qi.of(Qi.Look.GATHER, here.color, 1.1F), p.getX(), p.getY() + 0.9, p.getZ(), 4 + h.listening / 3, 0.2, 0.3, 0.2, 2.2);
        if (h.listening < LISTEN) return;
        h.listening = 0;
        Page page = Page.of("intent." + here.id());
        if (h.intent != null) page = Page.of("intent.change", here.displayName(), h.intent.displayName());
        Dialogue.open(p, null, here.displayName(), page.option("option.take_intent", q -> {
            take(q, here);
            return new Page(Component.translatable("dialogue.endlessheavens.intent.taken", here.displayName(), here.effect())).leave();
        }).option("option.leave_intent", q -> {
            Hearts.of(q).refused.add(here); // until the next time they play
            return null;
        }));
    }

    public static void take(ServerPlayer p, Intent intent) {
        Cultivation c = CultivationLogic.get(p);
        Heart h = c.heart;
        h.depth = h.intent == null ? 0 : h.depth * 0.4F;
        h.intent = intent;
        c.discover("intent");
        c.markChanged();
        ServerLevel level = p.serverLevel();
        CultivationLogic.title(p, intent.displayName(), "intent_found");
        Qi.burst(level, p.getX(), p.getY(), p.getZ(), intent.color, 50, 0.2);
        Qi.send(level, Qi.of(Qi.Look.LOTUS, intent.color, 2.4F), p.getX(), p.getY() + 0.1, p.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1, 1.4F);
    }

    static void deepen(ServerPlayer p, Cultivation c, float amount) {
        Heart h = c.heart;
        int before = Intent.step(h.depth);
        h.depth += amount;
        int after = Intent.step(h.depth);
        if (after == before) return;
        if (after == Intent.DEEPEST) c.discover("intent_deep");
        CultivationLogic.addInsight(p, 10 * after);
        p.sendSystemMessage(Component.translatable("message.endlessheavens.intent_deeper", h.intent.displayName(), Intent.stepName(after)));
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 0.8F);
        c.markChanged();
    }

    // --- In a fight ---

    /** How an intent bends a technique before it is thrown. */
    public record Flow(float cost, float cooldown, float damage) { static final Flow NONE = new Flow(1, 1, 1); }

    /** Looks at the situation. Nothing is used up yet, because the Qi may not be enough. */
    public static Flow flow(ServerPlayer p, Cultivation c, Technique t) {
        Heart h = c.heart;
        if (h.intent == null) return Flow.NONE;
        long now = p.serverLevel().getGameTime();
        int step = Intent.step(h.depth);
        return switch (h.intent) {
            case RIVER -> h.last != null && h.last != t && now - h.lastCast < FLOW ? new Flow(0.75F, 0.95F - 0.1F * step, 1) : Flow.NONE;
            case MOON -> now < h.moonUntil ? new Flow(0, 0.5F, 1.1F + 0.15F * step) : Flow.NONE;
            default -> Flow.NONE;
        };
    }

    /** The technique is thrown now. */
    public static void cast(ServerPlayer p, Cultivation c, Technique t, Flow flow) {
        Heart h = c.heart;
        long now = p.serverLevel().getGameTime();
        h.last = t;
        h.lastCast = now;
        h.echoes = 0;
        h.rooted = false;
        if (h.intent == null) return;
        int step = Intent.step(h.depth);
        boolean works = flow != Flow.NONE;
        switch (h.intent) {
            case MOUNTAIN -> {
                h.rooted = p.onGround() && now - h.stillSince >= 20 && p.position().distanceToSqr(h.stood) < 0.1;
                if (h.rooted) {
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30 + 10 * step, step == Intent.DEEPEST ? 1 : 0, false, false, true));
                    h.echoes = 1;
                    works = true;
                }
            }
            case RIVER -> { if (works) h.echoes = step == Intent.DEEPEST ? 2 : 1; }
            case LEAF -> {
                Combat.startDodge(p, 3 + 3 * step);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30 + 10 * step, step - 1, false, false, true));
                if (!p.onGround()) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false, false));
                Qi.send(p.serverLevel(), Qi.of(Qi.Look.LEAF, h.intent.color, 1.2F), p.getX(), p.getY() + 1, p.getZ(), 8, 0.4, 0.5, 0.4, 0.05);
                works = true;
            }
            case MOON -> { if (works) h.moonUntil = 0; }
            case EDGE, FLAME -> works = t.damage > 0;
        }
        if (!works) return;
        if (h.intent != Intent.LEAF) Qi.send(p.serverLevel(), Qi.of(Qi.Look.CIRCLE, h.intent.color, 1.3F, 14), p.getX(), p.getY() + 0.08, p.getZ(), 1, 0, 0, 0, 0);
        deepen(p, c, 1);
    }

    /** What the first cut takes with it. */
    public static float sharpen(ServerPlayer p, LivingEntity target) {
        Heart h = Hearts.of(p);
        return !echo && h.intent == Intent.EDGE && target.getHealth() >= target.getMaxHealth() * 0.9F ? 1.15F + 0.15F * Intent.step(h.depth) : 1;
    }

    /** A technique has struck somebody. */
    public static void hit(ServerPlayer p, Techniques.Cast cast, LivingEntity target, float damage) {
        if (echo) return;
        Masters.hit(p, cast.technique());
        Heart h = Hearts.of(p);
        if (h.intent == null) return;
        ServerLevel level = p.serverLevel();
        int step = Intent.step(h.depth), color = h.intent.color;
        echo = true;
        try {
            switch (h.intent) {
                case MOUNTAIN -> {
                    if (!h.rooted || h.echoes-- <= 0) return;
                    Qi.send(level, Qi.of(Qi.Look.CRACK, color, 2.4F, 40), target.getX(), target.getY() + 0.06, target.getZ(), 1, 0, 0, 0, 0);
                    Qi.send(level, Qi.of(Qi.Look.PEBBLE, color, 1.2F), target.getX(), target.getY() + 0.3, target.getZ(), 16, 0.8, 0.1, 0.8, 0.12);
                    level.playSound(null, target.blockPosition(), SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 0.7F, 0.8F);
                    for (LivingEntity t : around(p, target.position(), 3.5)) if (t != target && strike(p, t, damage * (0.15F + 0.12F * step))) {
                        t.setDeltaMovement(t.getDeltaMovement().add(0, 0.35, 0));
                        t.hurtMarked = true;
                    }
                }
                case RIVER -> {
                    if (h.echoes <= 0) return;
                    LivingEntity next = null;
                    for (LivingEntity t : around(p, target.position(), 6)) if (t != target && (next == null || t.distanceToSqr(target) < next.distanceToSqr(target))) next = t;
                    if (next == null) return;
                    h.echoes--;
                    Vec3 from = target.getBoundingBox().getCenter(), way = next.getBoundingBox().getCenter().subtract(from);
                    for (int i = 0; i < 8; i++) Qi.fly(level, Qi.of(Qi.Look.WISP, color, 1, 12), from.x + way.x * i / 8, from.y + way.y * i / 8, from.z + way.z * i / 8, way.x * 0.03, 0.02, way.z * 0.03);
                    strike(p, next, damage * (0.3F + 0.1F * step));
                }
                case EDGE -> {
                    target.invulnerableTime = 0;
                    target.hurt(level.damageSources().indirectMagic(p, p), damage * (0.06F + 0.06F * step)); // armour does not help against this
                    Qi.send(level, Qi.of(Qi.Look.SLASH, color, 0.9F, 6), target.getX(), target.getY(0.6), target.getZ(), 1, 0.1, 0.1, 0.1, 0);
                }
                case FLAME -> {
                    Embers e = EMBERS.get(target);
                    int n = e == null || level.getGameTime() > e.until ? 1 : e.count + 1;
                    Qi.send(level, Qi.of(Qi.Look.EMBER, color, 0.8F), target.getX(), target.getY(0.7), target.getZ(), 3 * n, 0.25, 0.3, 0.25, 0.02);
                    if (n < 3) {
                        EMBERS.put(target, new Embers(n, level.getGameTime() + 160));
                        return;
                    }
                    EMBERS.remove(target);
                    Qi.send(level, Qi.of(Qi.Look.FLARE, color, 2.4F), target.getX(), target.getY(0.5), target.getZ(), 1, 0, 0, 0, 0);
                    Qi.send(level, Qi.of(Qi.Look.RING, color, 3.4F, 12), target.getX(), target.getY() + 0.08, target.getZ(), 1, 0, 0, 0, 0);
                    level.playSound(null, target.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 0.8F);
                    for (LivingEntity t : around(p, target.position(), 3)) if (strike(p, t, damage * (0.35F + 0.2F * step))) t.igniteForSeconds(3);
                }
                default -> { }
            }
        } finally {
            echo = false;
        }
    }

    /** A blow was turned away at the last moment. */
    public static void parried(ServerPlayer p) {
        Heart h = Hearts.of(p);
        if (h.intent != Intent.MOON) return;
        h.moonUntil = p.serverLevel().getGameTime() + MOON;
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.RING, h.intent.color, 1.8F, 20), p.getX(), p.getY() + 0.1, p.getZ(), 1, 0, 0, 0, 0);
    }

    private static java.util.List<LivingEntity> around(ServerPlayer p, Vec3 at, double range) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, net.minecraft.world.phys.AABB.ofSize(at, range * 2, 5, range * 2), t -> Techniques.canHit(p, t) && Techniques.isFoe(p, t) && t.position().distanceTo(at) <= range + 1);
    }

    private static boolean strike(ServerPlayer p, LivingEntity target, float damage) {
        target.invulnerableTime = 0;
        return target.hurt(p.damageSources().playerAttack(p), damage);
    }
}
