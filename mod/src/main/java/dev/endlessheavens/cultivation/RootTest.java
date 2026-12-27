package dev.endlessheavens.cultivation;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.TestingStoneBlock;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.SectMember;
import dev.endlessheavens.sect.SectDialogues;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.technique.Technique;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Finding, testing and raising spirit roots, and what people think of them. */
public final class RootTest {
    /** Beat a sect's best disciple in spite of a waste root. */
    public static final String PROVED = "root/proved";
    /** Ticks between two runes, and how long the stone glows in all. */
    private static final int BEAT = 18, GLOW = 330;
    /** After the last rune: silence, then the light, then the body. */
    private static final int BREATH = 22, BODY = 60, WORDS = 90;
    private static final int WASH = 180;

    private RootTest() {}

    /** What the screens of everyone nearby should show. */
    private static void tell(ServerPlayer p, Network.CeremonyPayload.Stage stage, int lit) {
        Cultivation c = c(p);
        boolean known = stage == Network.CeremonyPayload.Stage.REVEAL || stage == Network.CeremonyPayload.Stage.BODY;
        Network.send(p, new Network.CeremonyPayload(stage.ordinal(), c.root().ordinal(), lit, known ? c.grade().ordinal() : -1,
                known ? c.minorRoots().stream().map(Enum::ordinal).toList() : List.of(), stage == Network.CeremonyPayload.Stage.BODY ? c.constitution().ordinal() : -1));
    }

    // --- Finding a root ---

    /** Gives a root to those who have none, and a grade to those from before there were grades. */
    static void ensure(ServerPlayer p, Cultivation c) {
        if (c.constitution == null) {
            c.constitution = Constitution.random(p.getRandom());
            c.markChanged();
            CultivationLogic.applyBonuses(p);
        }
        if (c.root() == SpiritRoot.NONE) {
            c.grade = RootGrade.random(p.getRandom());
            c.rollRoot(p.getRandom());
            CultivationLogic.applyBonuses(p);
        } else if (c.grade == null) {
            RootGrade found = RootGrade.random(p.getRandom());
            c.grade = found.ordinal() < RootGrade.BLACK.ordinal() ? RootGrade.BLACK : found; // nobody gets slower by an update
            c.markChanged();
        }
    }

    /** Teaches the techniques that open where two elements meet, and takes away those that no longer fit. */
    static void awakenFusions(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        for (Technique t : Technique.values()) {
            if (!t.isFused()) continue;
            boolean fits = c.hasElement(t.first) && c.hasElement(t.second);
            if (!fits) c.forget(t);
            else if (c.realm().ordinal() >= t.realm().ordinal() && !c.knows(t)) {
                c.learn(t);
                p.sendSystemMessage(Component.translatable("message.endlessheavens.fusion", t.first.displayName(), t.second.displayName(), t.displayName()));
            }
        }
    }

    /** What others see in this person: heaven, mutant, earth, plain, waste or proved. Empty while nobody knows. */
    public static String mood(Cultivation c) {
        if (!c.tested || c.grade == null) return "";
        if (c.grade == RootGrade.WASTE) return c.hasDiscovered(PROVED) ? "proved" : "waste";
        if (c.grade == RootGrade.HEAVEN) return "heaven";
        if (c.root().isMutant()) return "mutant";
        return c.grade == RootGrade.EARTH ? "earth" : "plain";
    }

    public static boolean isFavoured(Cultivation c) {
        String mood = mood(c);
        return mood.equals("heaven") || mood.equals("mutant");
    }

    // --- The testing stone ---

    public static void start(ServerPlayer p, BlockPos stone) {
        Cultivation c = CultivationLogic.get(p);
        BlockState state = p.level().getBlockState(stone);
        if (c.testing != null || !p.isAlive() || p.isSpectator() || !(state.getBlock() instanceof TestingStoneBlock)) return;
        if (state.getValue(TestingStoneBlock.LIT) > 0) {
            CultivationLogic.hint(p, "stone_busy");
            return;
        }
        ensure(p, c);
        c.testing = stone.immutable();
        c.testTicks = 0;
        c.crowd.clear();
        light(p.serverLevel(), stone, c.root(), 1);
        p.serverLevel().scheduleTick(stone, state.getBlock(), GLOW);
        chime(p, stone, 0);
        circle(p.serverLevel(), stone, c.root(), 0, c.grade.ordinal() * BEAT);
        tell(p, Network.CeremonyPayload.Stage.START, 1);
        CultivationLogic.hint(p, "stone_touched");
        for (Citizen onlooker : p.level().getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(16, 5, 16), e -> e.getTarget() == null)) {
            Vec3 side = onlooker.position().subtract(Vec3.atBottomCenterOf(stone)).multiply(1, 0, 1).normalize().scale(4);
            onlooker.getNavigation().moveTo(stone.getX() + 0.5 + side.x, onlooker.getY(), stone.getZ() + 0.5 + side.z, 0.9);
        }
    }

    static void tick(ServerPlayer p, Cultivation c) {
        if (c.washing > 0) wash(p, c);
        if (c.testing == null) return;
        ServerLevel level = p.serverLevel();
        BlockPos stone = c.testing;
        int last = c.grade.ordinal() * BEAT, silence = last + BREATH; // the last rune, and the moment after it
        boolean over = c.testTicks > silence;
        if (!over && (stone.distToCenterSqr(p.position()) > 49 || !level.getBlockState(stone).is(ModBlocks.TESTING_STONE.get()))) {
            if (level.getBlockState(stone).is(ModBlocks.TESTING_STONE.get())) light(level, stone, SpiritRoot.NONE, 0);
            c.testing = null;
            tell(p, Network.CeremonyPayload.Stage.END, 0);
            CultivationLogic.hint(p, "stone_left");
            return;
        }
        int t = ++c.testTicks;
        if (!over) {
            gather(p, c, stone, t);
            if (t <= last) {
                if (t % BEAT != 0) return;
                light(level, stone, c.root(), t / BEAT + 1);
                chime(p, stone, t / BEAT);
                circle(level, stone, c.root(), t / BEAT, last);
                tell(p, Network.CeremonyPayload.Stage.RUNE, t / BEAT + 1);
            } else if (t == last + 4) {
                level.playSound(null, stone, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2, 0.8F);
                tell(p, Network.CeremonyPayload.Stage.SILENCE, c.grade.ordinal() + 1);
            } else if (t == silence) {
                reveal(p, c, stone);
                c.testTicks = silence + 1;
            }
            return;
        }
        int since = t - silence;
        if (since < BODY) after(level, c, stone, since);
        if (since == BODY) revealBody(p, c);
        // Afterwards the bystanders have something to say, one after another.
        if (since % 30 != 0 || since < WORDS && (since != 30 || c.crowd.isEmpty())) return;
        if (!c.crowd.isEmpty()) {
            Component line = c.crowd.removeFirst();
            for (ServerPlayer near : level.players()) if (near.distanceToSqr(p) < 900) near.sendSystemMessage(line);
            return;
        }
        c.testing = null;
        tell(p, Network.CeremonyPayload.Stage.END, 0);
        SectMember elder = isFavoured(c) && c.standing.sect == null && c.standing.own == null ? elder(p) : null;
        if (elder != null) SectDialogues.talk(p, elder);
    }

    private static void reveal(ServerPlayer p, Cultivation c, BlockPos stone) {
        ServerLevel level = p.serverLevel();
        boolean first = !c.tested;
        c.tested = true;
        c.markChanged();
        if (first) CultivationLogic.addInsight(p, 10);
        Component result = Component.translatable("message.endlessheavens.root_tested", p.getDisplayName(), c.rootName());
        for (ServerPlayer near : level.players()) if (near.distanceToSqr(p) < 900) near.sendSystemMessage(result);
        if (!c.minorRoots().isEmpty()) p.sendSystemMessage(Component.translatable("message.endlessheavens.root_minor", names(c.minorRoots())));
        double x = stone.getX() + 0.5, y = stone.getY() + 2, z = stone.getZ() + 0.5;
        int color = c.root().color, rank = c.grade.ordinal();
        tell(p, Network.CeremonyPayload.Stage.REVEAL, rank + 1);
        Qi.far(level, Qi.of(Qi.Look.BEAM, color, new float[] {2.5F, 7, 16, 36, 120}[rank], 60 + 30 * rank), x, y - 0.3, z, 1, 0, 0, 0, 0);
        Qi.burst(level, x, y - 1, z, color, 12 + 22 * rank, 0.05 + 0.09 * rank);
        for (int i = 0; i <= rank; i++) Qi.send(level, Qi.of(Qi.Look.RING, color, 2.5F + 2.2F * i, 14 + 7 * i), x, stone.getY() + 0.1, z, 1, 0, 0, 0, 0);
        if (rank >= RootGrade.EARTH.ordinal()) Qi.far(level, Qi.of(Qi.Look.LOTUS, color, 4.5F, BODY + 10), x, stone.getY() + 0.12, z, 1, 0, 0, 0, 0);
        if (c.grade == RootGrade.HEAVEN) // a seal opens in the sky
            Qi.far(level, Qi.of(Qi.Look.SEAL, Qi.GOLD, 10, 180), x, y + 14, z, 1, 0, 0, 0, 0);
        SoundEvent sound = switch (c.grade) {
            case WASTE -> SoundEvents.FIRE_EXTINGUISH;
            case YELLOW, BLACK -> SoundEvents.AMETHYST_BLOCK_RESONATE;
            case EARTH -> SoundEvents.BELL_RESONATE;
            case HEAVEN -> SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
        };
        level.playSound(null, stone, sound, SoundSource.PLAYERS, 1.5F, 1);
        if (c.grade == RootGrade.WASTE) Qi.send(level, Qi.of(Qi.Look.INK, Qi.INK_COLOR, 1), x, y, z, 14, 0.2, 0.2, 0.2, 0.01);
        if (c.root().isMutant()) { // the stone cannot hold it
            level.playSound(null, stone, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5F, 0.5F);
            level.playSound(null, stone, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 2, 0.6F);
            Qi.send(level, Qi.of(Qi.Look.PEBBLE, 0x4A4654, 1.6F), x, y - 0.5, z, 40, 0.4, 0.8, 0.4, 0.2);
            Qi.send(level, Qi.of(Qi.Look.SPARK, color, 3), x, y, z, 24, 0.9, 1.3, 0.9, 0.05);
            p.sendSystemMessage(Component.translatable("message.endlessheavens.stone_cracks").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        }
        awakenFusions(p);
        gossip(p, c);
    }

    /** Qi winds around the stone in the colours of the root and runs from the hand into it. */
    private static void gather(ServerPlayer p, Cultivation c, BlockPos stone, int t) {
        ServerLevel level = p.serverLevel();
        Vec3 middle = Vec3.atBottomCenterOf(stone);
        Vec3 hand = p.position().add(0, 1.2, 0).lerp(middle.add(0, 1.2, 0), p.getRandom().nextDouble());
        Qi.send(level, Qi.of(Qi.Look.MOTE, c.root().color, 1.1F, 12), hand.x, hand.y, hand.z, 2, 0.06, 0.06, 0.06, 0.005);
        if (t % 2 != 0) return;
        List<SpiritRoot> all = new ArrayList<>(List.of(c.root()));
        all.addAll(c.minorRoots());
        for (int i = 0; i < all.size(); i++) { // one ribbon for each element
            double a = t * 0.21 + Math.PI * 2 * i / all.size(), up = t % 40 / 40.0;
            Qi.send(level, Qi.of(Qi.Look.WISP, all.get(i).color, i == 0 ? 1.1F : 0.7F, 18), middle.x + Math.cos(a) * (1.5 - 0.6 * up), middle.y + 0.1 + 2.4 * up, middle.z + Math.sin(a) * (1.5 - 0.6 * up), 1, 0.02, 0.02, 0.02, 0);
        }
        Qi.send(level, Qi.of(Qi.Look.GATHER, c.root().color, 1.2F), middle.x, middle.y + 1.2, middle.z, 2, 0.1, 0.4, 0.1, 3);
    }

    /** A wave over the ground for every rune, and the rune itself steps out of the stone. The seal below is drawn once: several on one spot only blur. */
    private static void circle(ServerLevel level, BlockPos stone, SpiritRoot root, int rune, int last) {
        double x = stone.getX() + 0.5, y = stone.getY(), z = stone.getZ() + 0.5;
        if (rune == 0) Qi.send(level, Qi.of(Qi.Look.SEAL, root.color, 4, last + BREATH + 6), x, y + 0.05, z, 1, 0, 0, 0, 0);
        Qi.send(level, Qi.of(Qi.Look.RING, root.color, 2.2F + 0.9F * rune), x, y + 0.15, z, 1, 0, 0, 0, 0);
        Qi.send(level, Qi.of(Qi.Look.FLARE, root.color, 0.9F + 0.2F * rune), x, y + 0.4 + 0.35 * rune, z, 1, 0, 0, 0, 0);
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * 2 * i / 5 + rune;
            Qi.fly(level, Qi.of(Qi.Look.RUNE, root.color, 1.2F, 44), x + Math.cos(a) * 0.7, y + 0.5 + 0.35 * rune, z + Math.sin(a) * 0.7, Math.cos(a) * 0.05, 0.01, Math.sin(a) * 0.05);
        }
    }

    /** The element shows itself while the light still stands. */
    private static void after(ServerLevel level, Cultivation c, BlockPos stone, int since) {
        int rank = c.grade.ordinal();
        if (rank < RootGrade.BLACK.ordinal() || since % 2 != 0) return;
        double x = stone.getX() + 0.5, y = stone.getY(), z = stone.getZ() + 0.5, a = since * 0.33;
        for (int i = 0; i < rank - 1; i++) { // coils climb up the light
            double turn = a + Math.PI * 2 * i / (rank - 1), up = since * (rank == 4 ? 0.5 : 0.22), wide = rank == 4 ? 2 : 1.2;
            Qi.far(level, Qi.of(c.root(), 2.2F), x + Math.cos(turn) * wide, y + up, z + Math.sin(turn) * wide, 2, 0.1, 0.1, 0.1, 0.01);
            Qi.far(level, Qi.of(Qi.Look.WISP, c.root().color, 2.4F, 30), x + Math.cos(turn) * wide, y + up, z + Math.sin(turn) * wide, 2, 0.08, 0.1, 0.08, 0);
        }
        if (rank >= RootGrade.EARTH.ordinal()) Qi.send(level, Qi.of(rank == 4 ? Qi.Look.PETAL : Qi.Look.MOTE, rank == 4 ? 0xFFD9E6 : c.root().color, 1.5F, 80), x, y + 7, z, rank == 4 ? 7 : 4, 5, 1, 5, 0.01);
    }

    /** Last, the stone looks at the body itself. */
    private static void revealBody(ServerPlayer p, Cultivation c) {
        ServerLevel level = p.serverLevel();
        Constitution body = c.constitution();
        tell(p, Network.CeremonyPayload.Stage.BODY, 0);
        p.sendSystemMessage(Component.translatable("message.endlessheavens.body_found", body.displayName(), body.rarityName()));
        Qi.send(level, Qi.of(Qi.Look.SEAL, body.color, 1.6F + 0.4F * body.rarity, 90), p.getX(), p.getY() + 0.06, p.getZ(), 1, 0, 0, 0, 0);
        Qi.send(level, Qi.of(Qi.Look.GATHER, body.color, 1.2F), p.getX(), p.getY() + 1, p.getZ(), 30 + 12 * body.rarity, 0.1, 0.3, 0.1, 1.6);
        level.playSound(null, p.blockPosition(), body.rarity > 2 ? SoundEvents.BEACON_POWER_SELECT : SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4F, 0.8F);
        if (body.rarity < 2) return;
        Qi.burst(level, p.getX(), p.getY(), p.getZ(), body.color, 40, 0.1 * body.rarity);
        Qi.far(level, Qi.of(Qi.Look.BEAM, body.color, 6 * body.rarity, 70), p.getX(), p.getY(), p.getZ(), 1, 0, 0, 0, 0);
        c.crowd.add(Component.translatable("dialogue.endlessheavens.crowd.body." + p.getRandom().nextInt(3), p.getDisplayName()).withStyle(ChatFormatting.GRAY));
    }

    /** The bones break and grow together stronger. */
    public static void reforge(ServerPlayer p) {
        Cultivation c = c(p);
        ensure(p, c);
        c.setConstitution(Constitution.better(c.constitution(), p.getRandom()));
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().magic(), p.getHealth() * 0.6F);
        CultivationLogic.applyBonuses(p);
        Qi.burst(p.serverLevel(), p.getX(), p.getY(), p.getZ(), c.constitution().color, 60, 0.2);
        p.sendSystemMessage(Component.translatable("message.endlessheavens.body_forged", c.constitution().displayName(), c.constitution().rarityName()));
    }

    private static void gossip(ServerPlayer p, Cultivation c) {
        String mood = mood(c);
        List<PathfinderMob> people = new ArrayList<>(p.level().getEntitiesOfClass(PathfinderMob.class, p.getBoundingBox().inflate(16, 6, 16),
                e -> (e instanceof Citizen || e instanceof SectMember) && e.getTarget() == null));
        people.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        int first = p.getRandom().nextInt(3);
        for (int i = 0; i < Math.min(3, people.size()); i++) {
            PathfinderMob who = people.get(i);
            who.getLookControl().setLookAt(p, 60, 60);
            Component name = who instanceof Citizen z ? Component.translatable("role.endlessheavens." + z.getKind().name().toLowerCase(Locale.ROOT)) : who.getName();
            c.crowd.add(Component.empty().append(name).append(": ").append(Component.translatable("dialogue.endlessheavens.crowd." + mood + "." + (first + i) % 3)).withStyle(ChatFormatting.GRAY));
        }
        SectMember elder = isFavoured(c) && c.standing.sect == null && c.standing.own == null ? elder(p) : null;
        if (elder == null) return;
        ServerLevel level = p.serverLevel();
        BlockPos spot = SectLogic.openSpot(level, p.blockPosition(), 3, p.getRandom()); // such news reaches an elder at once
        Qi.vanish(level, elder, 30);
        elder.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        elder.getNavigation().stop();
        elder.getLookControl().setLookAt(p, 60, 60);
        Qi.vanish(level, elder, 30);
        c.crowd.add(Component.translatable("message.endlessheavens.elder_comes", elder.getName()).withStyle(ChatFormatting.GOLD));
    }

    @javax.annotation.Nullable
    private static SectMember elder(ServerPlayer p) {
        return p.level().getEntitiesOfClass(SectMember.class, p.getBoundingBox().inflate(80, 40, 80),
                e -> e.getRole() == SectMember.Role.ELDER && e.getTarget() == null && c(p).standing.reputation(e.getSect()) > -30)
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
    }

    private static Cultivation c(ServerPlayer p) { return CultivationLogic.get(p); }

    public static Component names(List<SpiritRoot> roots) {
        var all = Component.empty();
        for (int i = 0; i < roots.size(); i++) all.append(i == 0 ? "" : ", ").append(roots.get(i).displayName());
        return all;
    }

    private static void light(ServerLevel level, BlockPos stone, SpiritRoot root, int runes) {
        level.setBlockAndUpdate(stone, level.getBlockState(stone).setValue(TestingStoneBlock.ELEMENT, root).setValue(TestingStoneBlock.LIT, runes));
    }

    private static void chime(ServerPlayer p, BlockPos stone, int beat) {
        p.level().playSound(null, stone, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2, 0.6F + 0.2F * beat);
        p.level().playSound(null, stone, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.2F, 0.6F + 0.2F * beat);
    }

    // --- Raising a root ---

    /** Marrow cleansing: other elements. The finest pill also lifts a poor root by one grade. */
    public static void cleanse(ServerPlayer p, boolean lift) {
        Cultivation c = c(p);
        ensure(p, c);
        if (lift && c.grade.ordinal() < RootGrade.BLACK.ordinal()) c.grade = c.grade.next();
        SpiritRoot before = c.root();
        while (c.root() == before) c.rollRoot(p.getRandom());
        CultivationLogic.applyBonuses(p);
        p.sendSystemMessage(Component.translatable("message.endlessheavens.root", c.rootName()));
        if (!c.minorRoots().isEmpty()) p.sendSystemMessage(Component.translatable("message.endlessheavens.root_minor", names(c.minorRoots())));
        awakenFusions(p);
    }

    /** Returns null if the lotus can be eaten now, otherwise the reason. */
    public static String raiseProblem(Cultivation c) {
        if (c.root() == SpiritRoot.NONE) return "lotus_no_root";
        if (c.grade == RootGrade.HEAVEN) return "lotus_heaven";
        return c.washing > 0 ? "lotus_already" : null;
    }

    /** The marrow is washed out and grows anew. Whoever survives it has a better root. */
    public static void beginWash(ServerPlayer p) {
        Cultivation c = c(p);
        ensure(p, c);
        c.washing = WASH;
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WASH, 2));
        p.sendSystemMessage(Component.translatable("message.endlessheavens.wash_begins").withStyle(ChatFormatting.RED));
    }

    private static void wash(ServerPlayer p, Cultivation c) {
        c.washing--;
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.WISP, c.root().color, 1.2F), p.getX(), p.getY() + 0.8, p.getZ(), 2, 0.35, 0.5, 0.35, 0.01);
        if (c.washing % 10 == 0) Qi.send(p.serverLevel(), Qi.of(Qi.Look.INK, 0x3A0A10, 1), p.getX(), p.getY() + 0.8, p.getZ(), 5, 0.3, 0.5, 0.3, 0.02);
        if (c.washing % 20 != 0) return;
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().magic(), p.getMaxHealth() * 0.1F);
        p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.5F, 1);
        if (!p.isAlive() || c.washing > 0) return;
        c.grade = (c.grade == null ? RootGrade.BLACK : c.grade).next();
        CultivationLogic.addDeviation(p, 25);
        CultivationLogic.applyBonuses(p);
        c.markChanged();
        Qi.burst(p.serverLevel(), p.getX(), p.getY(), p.getZ(), c.root().color, 80, 0.2);
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.LOTUS, 0xFFD9E6, 3, 100), p.getX(), p.getY() + 0.08, p.getZ(), 1, 0, 0, 0, 0);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1, 0.5F);
        p.sendSystemMessage(Component.translatable("message.endlessheavens.root_raised", c.grade.displayName()));
    }

    static void died(ServerPlayer p, Cultivation c) {
        c.testing = null;
        if (c.washing <= 0) return;
        c.washing = 0;
        p.sendSystemMessage(Component.translatable("message.endlessheavens.wash_failed").withStyle(ChatFormatting.DARK_RED));
    }
}
