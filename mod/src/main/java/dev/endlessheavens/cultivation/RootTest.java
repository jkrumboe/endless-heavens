package dev.endlessheavens.cultivation;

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
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
    private static final int BEAT = 14, GLOW = 240;
    private static final int WASH = 180;

    private RootTest() {}

    // --- Finding a root ---

    /** Gives a root to those who have none, and a grade to those from before there were grades. */
    static void ensure(ServerPlayer p, Cultivation c) {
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
        boolean over = c.testTicks > (c.grade.ordinal() + 1) * BEAT;
        if (!over && (stone.distToCenterSqr(p.position()) > 49 || !level.getBlockState(stone).is(ModBlocks.TESTING_STONE.get()))) {
            if (level.getBlockState(stone).is(ModBlocks.TESTING_STONE.get())) light(level, stone, SpiritRoot.NONE, 0);
            c.testing = null;
            CultivationLogic.hint(p, "stone_left");
            return;
        }
        int beat = ++c.testTicks / BEAT;
        if (!over) {
            Vec3 hand = p.position().add(0, 1.2, 0), middle = Vec3.atBottomCenterOf(stone).add(0, 1.2, 0);
            Vec3 at = hand.lerp(middle, p.getRandom().nextDouble());
            level.sendParticles(dust(c.root(), 1), at.x, at.y, at.z, 3, 0.1, 0.1, 0.1, 0);
            if (c.testTicks % BEAT != 0) return;
            if (beat <= c.grade.ordinal()) {
                light(level, stone, c.root(), beat + 1);
                chime(p, stone, beat);
            } else {
                reveal(p, c, stone);
                c.testTicks = (c.grade.ordinal() + 1) * BEAT + 1;
            }
            return;
        }
        // Afterwards the bystanders have something to say, one after another.
        int since = c.testTicks - (c.grade.ordinal() + 1) * BEAT;
        if (since % 30 != 0) return;
        if (!c.crowd.isEmpty()) {
            Component line = c.crowd.removeFirst();
            for (ServerPlayer near : level.players()) if (near.distanceToSqr(p) < 900) near.sendSystemMessage(line);
            return;
        }
        c.testing = null;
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
        int height = new int[] {0, 2, 5, 12, 40}[c.grade.ordinal()];
        for (int i = 0; i < height * 2; i++) {
            far(level, dust(c.root(), 2.5F), x, y + i * 0.5, z, 4, 0.25, 0.2, 0.25, 0);
            if (c.grade == RootGrade.HEAVEN) far(level, ParticleTypes.END_ROD, x, y + i * 0.5, z, 2, 0.15, 0.2, 0.15, 0.02);
        }
        SoundEvent sound = switch (c.grade) {
            case WASTE -> SoundEvents.FIRE_EXTINGUISH;
            case YELLOW, BLACK -> SoundEvents.AMETHYST_BLOCK_RESONATE;
            case EARTH -> SoundEvents.BELL_RESONATE;
            case HEAVEN -> SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
        };
        level.playSound(null, stone, sound, SoundSource.PLAYERS, 1.5F, 1);
        if (c.grade == RootGrade.WASTE) level.sendParticles(ParticleTypes.SMOKE, x, y, z, 20, 0.2, 0.2, 0.2, 0.01);
        if (c.root().isMutant()) { // the stone cannot hold it
            level.playSound(null, stone, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5F, 0.5F);
            level.playSound(null, stone, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 2, 0.6F);
            level.sendParticles(ParticleTypes.CRIT, x, y - 0.5, z, 50, 0.4, 0.8, 0.4, 0.3);
            p.sendSystemMessage(Component.translatable("message.endlessheavens.stone_cracks").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        }
        awakenFusions(p);
        gossip(p, c);
    }

    /** Seen from farther away than usual. */
    private static void far(ServerLevel level, ParticleOptions what, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        for (ServerPlayer viewer : level.players()) level.sendParticles(viewer, what, true, x, y, z, count, dx, dy, dz, speed);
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
        level.sendParticles(ParticleTypes.CLOUD, elder.getX(), elder.getY() + 1, elder.getZ(), 30, 0.3, 0.7, 0.3, 0.05);
        elder.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        elder.getNavigation().stop();
        elder.getLookControl().setLookAt(p, 60, 60);
        level.sendParticles(ParticleTypes.CLOUD, elder.getX(), elder.getY() + 1, elder.getZ(), 30, 0.3, 0.7, 0.3, 0.05);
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

    private static DustParticleOptions dust(SpiritRoot root, float size) { return new DustParticleOptions(Vec3.fromRGB24(root.color).toVector3f(), size); }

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
        p.serverLevel().sendParticles(dust(c.root(), 1.4F), p.getX(), p.getY() + 1, p.getZ(), 2, 0.4, 0.7, 0.4, 0);
        if (c.washing % 20 != 0) return;
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().magic(), p.getMaxHealth() * 0.1F);
        p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.5F, 1);
        if (!p.isAlive() || c.washing > 0) return;
        c.grade = (c.grade == null ? RootGrade.BLACK : c.grade).next();
        CultivationLogic.addDeviation(p, 25);
        CultivationLogic.applyBonuses(p);
        c.markChanged();
        p.serverLevel().sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 80, 0.4, 0.8, 0.4, 0.2);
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
