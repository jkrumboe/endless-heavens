package dev.endlessheavens.hidden;

import static dev.endlessheavens.clan.ClanTests.*;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.Dialogue;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The secret realms, from the first light of the gate to the last grain of sand. Only one can be open, so all of it is one test. */
@GameTestHolder(EndlessHeavens.MODID)
@PrefixGameTestTemplate(false)
public class HiddenTests {
    @GameTest(template = "arena")
    public static void questionsHaveAnswers(GameTestHelper h) {
        var texts = Language.getInstance();
        for (int q = 0; q < Trials.QUESTIONS; q++) {
            h.assertTrue(texts.has("dialogue.endlessheavens.trial.question." + q), "question " + q);
            for (int a = 0; a < 3; a++) h.assertTrue(texts.has("dialogue.endlessheavens.trial.question." + q + "." + a), "answer " + q + "." + a);
        }
        for (HiddenKind k : HiddenKind.values()) h.assertTrue(texts.has(k.key()) && texts.has(k.key() + ".text"), "no text for " + k);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void treasuresFromAnotherSky(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_TRANSFORMATION);
        Cultivation c = CultivationLogic.get(p);
        c.setDeviation(40);
        for (var item : List.of(ModItems.MOON_DEW.get(), ModItems.STAR_MARROW.get())) {
            float before = c.insight() + c.body();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 5));
            item.use(p.level(), p, InteractionHand.MAIN_HAND);
            h.assertTrue(c.insight() + c.body() > before + 10 && p.getMainHandItem().getCount() == 4, item + " does nothing");
            for (int i = 0; i < 9; i++) item.use(p.level(), p, InteractionHand.MAIN_HAND);
            h.assertTrue(!p.getMainHandItem().isEmpty(), item + " is wasted on those who are full");
        }
        h.assertTrue(c.deviation() == 0, "the dew clears nothing");
        bye(h, p);
    }

    // The test server has no other dimensions. A picture run plays this in a real world: gradlew runClientShots -Ponly=skies

    private record Due(int tick, Runnable what) {}
    private static final List<Due> DUE = new ArrayList<>();
    public static boolean finished;

    private static void after(ServerPlayer p, int ticks, Runnable what) { DUE.add(new Due(p.server.getTickCount() + ticks, what)); }
    public static void begin(ServerPlayer p) {
        CultivationLogic.get(p).set(Realm.QI_TRANSFORMATION, 0);
        CultivationLogic.get(p).saga = new dev.endlessheavens.story.Saga();
        realm(p, p.serverLevel(), p.position(), 0);
    }
    /** Runs whatever is due. */
    public static void go(ServerPlayer p) {
        for (Due d : List.copyOf(DUE)) if (d.tick <= p.server.getTickCount() && DUE.remove(d)) d.what.run();
    }

    private static BlockPos stone(ServerLevel l, BlockPos middle, String id) {
        BlockState want = dev.endlessheavens.block.DecoBlocks.ALL.get(id).get().defaultBlockState();
        for (BlockPos q : BlockPos.betweenClosed(middle.offset(-70, -20, -70), middle.offset(70, 40, 70))) if (l.getBlockState(q).is(want.getBlock())) return q.immutable();
        return null;
    }

    /** One realm after the other. */
    private static void realm(ServerPlayer p, ServerLevel home, Vec3 start, int n) {
        var server = p.server;
        HiddenRealms.Data d = HiddenRealms.data(server);
        if (n == HiddenKind.values().length) {
            check(CultivationLogic.get(p).hasDiscovered("hidden_all"), "all four are done, and nobody noticed");
            DUE.clear();
            finished = true;
            return;
        }
        HiddenKind kind = HiddenKind.values()[n];
        CultivationLogic.get(p).set(Realm.QI_TRANSFORMATION, 0);
        HiddenRealms.open(p, kind, false);
        check(d.active && d.kind() == kind && !d.isOpen(server.overworld().getGameTime()), kind + " was not announced");
        HiddenRealms.enter(p);
        check(p.level() == home, "through a sealed gate");
        HiddenRealms.open(p, kind, true);
        check(d.kind() == kind && d.built < 0, kind + " is not finished");
        CultivationLogic.get(p).set(Realm.BODY_TEMPERING, 0);
        HiddenRealms.enter(p);
        CultivationLogic.get(p).set(Realm.QI_TRANSFORMATION, 0);
        d.tier = 0;
        HiddenRealms.enter(p);
        check(p.level() == home, "too weak or too strong, and still inside");
        d.tier = Realm.QI_TRANSFORMATION.ordinal();
        HiddenRealms.enter(p);
        check(HiddenRealms.is(p.level()), "the gate does nothing");
        ServerLevel in = p.serverLevel();
        BlockPos arrival = HiddenRealms.arrival(d.number), middle = d.middle();
        check(in.noCollision(p) && !in.getBlockState(p.blockPosition().below()).getCollisionShape(in, p.blockPosition().below()).isEmpty(), kind + ": no ground at the gate");
        check(in.getBiome(middle).unwrapKey().orElseThrow().location().getPath().equals("hidden_" + kind.id()), kind + " has the air of " + in.getBiome(middle).unwrapKey());
        List<BlockPos> stones = new ArrayList<>();
        for (Trials.Kind t : Trials.Kind.values()) {
            BlockPos at = stone(in, middle, "trial_stone_" + t.id());
            check(at != null, kind + " has no trial of " + t);
            stones.add(at);
        }
        BlockPos heart = stone(in, middle, "realm_heart");
        check(heart != null, kind + " has no heart");
        CompoundTag saved = d.save(new CompoundTag(), in.registryAccess());
        check(HiddenRealms.Data.load(saved, in.registryAccess()).save(new CompoundTag(), in.registryAccess()).equals(saved), "forgotten when saving");
        // The heart stays closed
        Trials.open(p, Component.empty(), Trials.heart(p));
        legible(p);
        check(HiddenRealms.visit(p).count() == 0 && Dialogue.options(p).size() == 1, "the heart is open for everybody");
        // Questions: once wrong, once right
        for (boolean right : new boolean[] {false, true}) {
            Trials.open(p, Component.empty(), Trials.stone(p, stones.get(1), Trials.Kind.HEART));
            answer(p, "trial_begin");
            for (int i = 0; i < Trials.ASKED; i++) {
                List<Dialogue.Option> all = Dialogue.options(p);
                check(all.size() == 3, "not a question: " + Dialogue.text(p).getString());
                for (int k = 0; k < 3; k++) if (((TranslatableContents) all.get(k).text().getContents()).getKey().endsWith(".0") == right) {
                    Dialogue.choose(p, k);
                    break;
                }
                legible(p);
            }
            check(HiddenRealms.visit(p).count() == (right ? 1 : 0), "the stone cannot tell the difference");
            if (!right) {
                Trials.open(p, Component.empty(), Trials.stone(p, stones.get(1), Trials.Kind.HEART));
                check(find(p, "trial_begin") < 0, "no rest after a wrong answer");
                Trials.clear();
            }
        }
        HiddenRealms.visit(p).with = null;
        // Strength: every wave falls as soon as it has come
        p.setInvulnerable(true);
        BlockPos s = stones.get(0);
        p.teleportTo(s.getX() + 0.5, s.getY() + 1, s.getZ() + 2.5);
        Trials.begin(p, s, Trials.Kind.STRENGTH);
        for (int t = 0; t < 12; t++) after(p, 11 + t * 11, () -> in.getEntitiesOfClass(Mob.class, new AABB(s).inflate(20), m -> m.getTags().contains(dev.endlessheavens.story.StoryLogic.TAG)).forEach(m -> { check(m.getY() > middle.getY() - 20, "a guardian fell"); m.discard(); }));
        after(p, 150, () -> {
            check(HiddenRealms.visit(p).count() == 2, kind + ": three waves, and no thanks");
            // Body
            BlockPos b = stones.get(2);
            p.teleportTo(b.getX() + 0.5, b.getY() + 1, b.getZ() + 2.5);
            Trials.begin(p, b, Trials.Kind.BODY);
            float body = CultivationLogic.get(p).body();
            Trials.open(p, Component.empty(), Trials.heart(p));
            int few = Dialogue.options(p).size();
            if (n > 0) HiddenRealms.rivalKey(p); // an heir can stand in for a trial
            after(p, n > 0 ? 5 : Trials.BODY_TIME + 20, () -> {
                check(HiddenRealms.visit(p).count() == 3 && (n > 0 || CultivationLogic.get(p).body() > body), kind + ": the light has not made anybody stronger");
                HiddenRealms.visit(p).with = null;
                Trials.clear();
                Trials.open(p, Component.empty(), Trials.heart(p));
                legible(p);
                check(Dialogue.options(p).size() == few + 1, "the third trial is worth nothing");
                ItemStack best = Dialogue.options(p).getFirst().icon();
                p.getInventory().clearContent();
                Dialogue.choose(p, 0);
                check(p.getInventory().contains(x -> x.is(best.getItem())), "the treasure is gone");
                Trials.open(p, Component.empty(), Trials.heart(p));
                check(Dialogue.options(p).size() == 1, "a second treasure");
                // Falling, then the last grain of sand
                p.teleportTo(middle.getX() + 0.5, 30, middle.getZ() + 0.5);
                after(p, 3, () -> {
                    check(p.position().distanceTo(Vec3.atBottomCenterOf(arrival)) < 4, "fell out of the world: " + p.position());
                    d.closes = server.overworld().getGameTime();
                    after(p, 25, () -> {
                        check(p.level() == home && !d.active, kind + " does not close");
                        check(d.next > server.overworld().getGameTime(), "there is no next one");
                        p.teleportTo(start.x, start.y, start.z);
                        realm(p, home, start, n + 1);
                    });
                });
            });
        });
    }
}
