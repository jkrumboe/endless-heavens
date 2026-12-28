package dev.endlessheavens.hidden;

import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.craft.WeaponSoul;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.technique.Technique;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The three trials of a secret realm, and what lies in its heart. */
public final class Trials {
    public enum Kind {
        /** Guardians, in waves. */ STRENGTH(0xFF7A5A),
        /** Questions without a sword in them. */ HEART(0x9FD0FF),
        /** Light falls from the sky. */ BODY(0xFFD65C);
        public final int color;
        Kind(int color) { this.color = color; }
        public String id() { return name().toLowerCase(Locale.ROOT); }
        public Component displayName() { return Component.translatable("hidden.endlessheavens.trial." + id()); }
    }

    static final int WAVES = 3, BODY_TIME = 560, QUESTIONS = 9, ASKED = 3;
    private static final int REST = 600;
    private static final double RING = 9;

    /** Something that is going on at one of the stones. */
    private static final class Run {
        final ServerLevel level;
        final BlockPos pos;
        final Kind kind;
        final UUID leader;
        int wave, time;
        List<UUID> foes = List.of();
        final List<Vec3> marks = new ArrayList<>();
        final List<Integer> due = new ArrayList<>();

        Run(ServerPlayer p, BlockPos pos, Kind kind) {
            level = p.serverLevel();
            this.pos = pos;
            this.kind = kind;
            leader = p.getUUID();
        }

        List<ServerPlayer> players() { return level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(Vec3.atCenterOf(pos)) < 24 * 24); }
    }

    private static final Map<BlockPos, Run> RUNS = new HashMap<>();
    /** When somebody may try to answer again. */
    private static final Map<UUID, Long> TIRED = new HashMap<>();

    private Trials() {}

    static void clear() {
        for (Run r : List.copyOf(RUNS.values())) end(r);
        TIRED.clear();
    }
    static void forget(ServerPlayer p) { for (Run r : List.copyOf(RUNS.values())) if (r.leader.equals(p.getUUID()) && r.players().stream().allMatch(q -> q == p)) end(r); }
    static boolean isRunning(BlockPos pos) { return RUNS.containsKey(pos); }

    private static void end(Run r) {
        RUNS.remove(r.pos);
        for (UUID id : r.foes) if (r.level.getEntity(id) instanceof Mob m && m.isAlive()) {
            Qi.vanish(r.level, m, 12);
            m.discard();
        }
    }

    // --- The stones ---

    public static Page stone(ServerPlayer p, BlockPos pos, Kind kind) {
        if (!HiddenRealms.is(p.level())) return Page.of("trial.silent").leave();
        if ((HiddenRealms.keys(p) & 1 << kind.ordinal()) != 0) return Page.of("trial.done").leave();
        if (isRunning(pos)) return Page.of("trial.running").leave();
        Page page = Page.of("trial." + kind.id());
        if (kind == Kind.HEART && TIRED.getOrDefault(p.getUUID(), 0L) > p.serverLevel().getGameTime()) return Page.of("trial.tired").leave();
        return page.option("option.trial_begin", q -> {
            if (kind == Kind.HEART) return ask(q, q.getRandom().nextInt(QUESTIONS), 0, 0);
            begin(q, pos, kind);
            return null;
        }).option("option.trial_later", q -> null);
    }

    public static void begin(ServerPlayer p, BlockPos pos, Kind kind) {
        RUNS.put(pos, new Run(p, pos, kind));
        p.serverLevel().playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2, 0.6F);
        CultivationLogic.title(p, kind.displayName(), "trial_" + kind.id());
    }

    /** Three questions out of nine. The answers stand in a different order every time, and one of three is worth something. */
    private static Page ask(ServerPlayer p, int question, int number, int right) {
        Page page = Page.of("trial.question." + question);
        int first = p.getRandom().nextInt(3);
        for (int i = 0; i < 3; i++) {
            int answer = (first + i) % 3;
            page.option("trial.question." + question + "." + answer, q -> {
                int now = right + (answer == 0 ? 1 : 0);
                if (number + 1 < ASKED) return ask(q, (question + 2 + q.getRandom().nextInt(3)) % QUESTIONS, number + 1, now);
                if (now >= 2) {
                    HiddenRealms.key(q, Kind.HEART);
                    CultivationLogic.addInsight(q, 6);
                    return Page.of("trial.heart_passed").leave();
                }
                TIRED.put(q.getUUID(), q.serverLevel().getGameTime() + REST);
                CultivationLogic.addDeviation(q, 5);
                return Page.of("trial.heart_failed").leave();
            });
        }
        return page;
    }

    // --- What happens around them ---

    static void tick(MinecraftServer server) {
        if (RUNS.isEmpty()) return;
        for (Run r : List.copyOf(RUNS.values())) {
            r.time++;
            List<ServerPlayer> players = r.players();
            if (players.isEmpty()) end(r);
            else if (r.kind == Kind.STRENGTH) waves(r, players);
            else light(r, players);
        }
    }

    private static void waves(Run r, List<ServerPlayer> players) {
        if (r.time % 10 != 0) return;
        List<Mob> alive = r.foes.stream().map(r.level::getEntity).filter(e -> e instanceof Mob m && m.isAlive()).map(e -> (Mob) e).toList();
        for (Mob m : alive) {
            if (m.getTarget() == null || !m.getTarget().isAlive()) m.setTarget(players.get(r.level.random.nextInt(players.size())));
            if (m.blockPosition().distSqr(r.pos) > 26 * 26) m.teleportTo(r.pos.getX() + 0.5, r.pos.getY() + 1, r.pos.getZ() + 2.5); // it guards this place, not the abyss
        }
        if (!alive.isEmpty()) return;
        if (r.wave == WAVES) {
            passed(r, players);
            return;
        }
        r.wave++;
        Realm tier = HiddenRealms.tier(r.level);
        List<UUID> foes = new ArrayList<>();
        for (int i = 0, n = 1 + r.wave + players.size() - 1; i < n; i++) {
            boolean strong = i == 0 && r.wave == WAVES;
            foes.add(HiddenRealms.kind(r.level).guardian(r.level, SectLogic.openSpot(r.level, r.pos.above(), 6, r.level.random), Realm.byIndex(tier.ordinal() - (strong ? 0 : 1)), i).getUUID());
        }
        r.foes = foes;
        for (ServerPlayer p : players) p.displayClientMessage(Component.translatable("message.endlessheavens.wave", r.wave, WAVES).withStyle(ChatFormatting.RED), true);
    }

    /** Circles of light on the ground. A moment later, whoever still stands in one regrets it. */
    private static void light(Run r, List<ServerPlayer> players) {
        Vec3 middle = Vec3.atBottomCenterOf(r.pos);
        for (ServerPlayer p : players) {
            double d = p.position().subtract(middle).horizontalDistance();
            if (d > RING + 6) continue; // only looking
            if (d > RING && r.time > 40) { // a wall that can be felt
                Vec3 back = middle.subtract(p.position()).multiply(1, 0, 1).normalize();
                p.setDeltaMovement(back.x * 0.55, 0.12, back.z * 0.55);
                p.hurtMarked = true;
            }
        }
        if (r.time % 8 == 0) for (int i = 0; i < 28; i++) {
            double a = Math.PI * 2 * i / 28;
            Qi.send(r.level, Qi.of(Qi.Look.MOTE, Kind.BODY.color, 0.9F, 14), middle.x + Math.cos(a) * RING, middle.y + 0.2, middle.z + Math.sin(a) * RING, 1, 0, 0, 0, 0);
        }
        int pace = Math.max(9, 24 - r.time / 40);
        if (r.time > 40 && r.time < BODY_TIME - 40 && r.time % pace == 0) for (ServerPlayer p : players) {
            aim(r, p.position().add(p.getDeltaMovement().multiply(6, 0, 6)));
            aim(r, middle.add(r.level.random.nextGaussian() * 4, 0, r.level.random.nextGaussian() * 4));
        }
        for (int i = r.marks.size() - 1; i >= 0; i--) {
            Vec3 at = r.marks.get(i);
            int left = r.due.get(i) - r.time;
            if (left > 0) {
                if (left == 21) Qi.send(r.level, Qi.of(Qi.Look.SEAL, 0xFFE08A, 1.9F, 24), at.x, at.y + 0.08, at.z, 1, 0, 0, 0, 0);
                if (left % 7 == 0) Qi.send(r.level, Qi.of(Qi.Look.GATHER, 0xFFF0B0, 1), at.x, at.y + 0.3, at.z, 3, 0.9, 0.3, 0.9, 0.2);
                continue;
            }
            r.marks.remove(i);
            r.due.remove(i);
            Qi.send(r.level, Qi.of(Qi.Look.FLARE, Kind.BODY.color, 2.6F), at.x, at.y + 0.8, at.z, 2, 0.1, 0.4, 0.1, 0);
            for (int k = 0; k < 9; k++) Qi.send(r.level, Qi.of(Qi.Look.SPARK, 0xFFF8D8, 1.4F), at.x, at.y + k, at.z, 3, 0.15, 0.4, 0.15, 0.02);
            r.level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_RETURN, SoundSource.BLOCKS, 1.2F, 0.7F);
            for (ServerPlayer p : players) if (p.position().subtract(at).horizontalDistance() < 1.9 && Math.abs(p.getY() - at.y) < 3) {
                Cultivation c = CultivationLogic.get(p);
                // A trained body takes less than half of it
                float share = 0.2F * (1 - 0.55F * Math.min(1, c.body() / Math.max(1, c.trainingCap())));
                p.invulnerableTime = 0;
                p.hurt(p.damageSources().magic(), p.getMaxHealth() * share);
                CultivationLogic.addBody(p, 1);
            }
        }
        if (r.time % 20 == 0) for (ServerPlayer p : players) p.displayClientMessage(Component.translatable("message.endlessheavens.trial_time", Math.max(0, (BODY_TIME - r.time) / 20)).withStyle(ChatFormatting.GOLD), true);
        if (r.time >= BODY_TIME) passed(r, players);
    }

    private static void aim(Run r, Vec3 at) {
        Vec3 middle = Vec3.atBottomCenterOf(r.pos), way = at.subtract(middle).multiply(1, 0, 1);
        if (way.length() > RING) way = way.normalize().scale(RING);
        r.marks.add(middle.add(way));
        r.due.add(r.time + 22);
    }

    private static void passed(Run r, List<ServerPlayer> players) {
        end(r);
        r.level.playSound(null, r.pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 2, 1.2F);
        for (ServerPlayer p : players) {
            HiddenRealms.key(p, r.kind);
            if (r.kind == Kind.BODY) CultivationLogic.addBody(p, 8);
        }
    }

    // --- The heart ---

    public static Page heart(ServerPlayer p) {
        if (!HiddenRealms.is(p.level())) return Page.of("trial.silent").leave();
        HiddenRealms.Visit v = HiddenRealms.visit(p);
        if (v.heart) return Page.of("hidden.heart_empty").leave();
        if (v.count() < 2) return Page.of("hidden.heart_closed", v.count()).leave();
        Page page = Page.of(v.count() == 3 ? "hidden.heart_all" : "hidden.heart_open");
        for (ItemStack s : treasures(p, v.count() == 3)) page.option(Component.empty().append(s.getCount() > 1 ? s.getCount() + " \u00d7 " : "").append(s.getHoverName()), true, s, q -> take(q, s));
        return page.option("option.trial_later", q -> null);
    }

    /** Always the same for one player and one realm, or everybody would look twice. */
    static List<ItemStack> treasures(ServerPlayer p, boolean all) {
        HiddenRealms.Data d = HiddenRealms.data(p.server);
        RandomSource r = RandomSource.create(d.number * 7919L ^ p.getUUID().getLeastSignificantBits());
        List<ItemStack> list = new ArrayList<>();
        list.add(d.kind().treasure(r));
        Cultivation c = CultivationLogic.get(p);
        List<Technique> open = Stream.of(Technique.values()).filter(t -> !t.isFused() && !c.knows(t) && t.realm().ordinal() <= c.realm().ordinal() + 1 && t.realm().ordinal() >= 1).toList();
        if (!open.isEmpty() && r.nextBoolean()) list.add(ModItems.scroll(open.get(r.nextInt(open.size()))));
        else {
            ItemStack weapon = r.nextInt(3) == 0 ? dev.endlessheavens.craft.RobeItem.found(r, 1, 0) : WeaponItem.Kind.COMMON.get(r.nextInt(WeaponItem.Kind.COMMON.size())).stack();
            weapon.set(ModItems.SOUL.get(), new WeaponSoul(Math.min(WeaponSoul.LAST_GRADE, 1 + d.tier / 2), 20 + 10 * d.tier, 1));
            weapon.set(ModItems.QUALITY.get(), Quality.HEAVENLY);
            list.add(weapon);
        }
        list.add(new ItemStack(d.tier >= 4 ? ModItems.HIGH_STONE.get() : ModItems.MIDDLE_STONE.get(), d.tier >= 4 ? 1 + d.tier : 8 + 6 * d.tier));
        // Whoever passed every trial may also change what they were born with
        if (all && d.kind() != HiddenKind.GARDEN) list.add(new ItemStack(ModItems.SOUL_LOTUS.get()));
        if (all && d.kind() == HiddenKind.GARDEN) list.add(new ItemStack(ModItems.STAR_MARROW.get()));
        return list;
    }

    @Nullable
    private static Page take(ServerPlayer p, ItemStack what) {
        HiddenRealms.Visit v = HiddenRealms.visit(p);
        if (v.heart || v.count() < 2) return null;
        v.heart = true;
        HiddenRealms.data(p.server).setDirty();
        SectLogic.give(p, what.copy());
        CultivationLogic.addInsight(p, 15);
        if (v.count() == 3) {
            SectLogic.give(p, Pill.SPIRIT_ASCENT.stack(Quality.HEAVENLY, 1));
            Purse.give(p, 20 * (1 + HiddenRealms.tier(p.serverLevel()).ordinal()));
        }
        Cultivation c = CultivationLogic.get(p);
        c.discover(HiddenRealms.HEART);
        dev.endlessheavens.city.News.add(p.server, "realm_heart", p.getDisplayName(), what.getHoverName());
        c.discover("hidden_heart/" + HiddenRealms.kind(p.serverLevel()).id());
        if (Stream.of(HiddenKind.values()).allMatch(k -> c.hasDiscovered("hidden_heart/" + k.id()))) c.discover("hidden_all");
        c.markChanged();
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1);
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.FLARE, HiddenRealms.kind(p.serverLevel()).color, 3), p.getX(), p.getY() + 1.2, p.getZ(), 6, 0.6, 0.6, 0.6, 0.02);
        return Page.of("hidden.heart_taken").leave();
    }

    static void open(ServerPlayer p, Component name, Page page) { Dialogue.open(p, null, name, page); }
}
