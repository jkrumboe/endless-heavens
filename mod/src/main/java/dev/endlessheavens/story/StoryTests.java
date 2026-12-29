package dev.endlessheavens.story;

import com.mojang.authlib.GameProfile;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.clan.Clan;
import dev.endlessheavens.clan.ClanLife.Mood;
import dev.endlessheavens.clan.ClanLogic;
import dev.endlessheavens.cultivation.Birth;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.story.Saga.Power;
import dev.endlessheavens.story.Saga.Spot;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Plays the story many times over, along every path. Run with: gradlew runGameTestServer */
@GameTestHolder(EndlessHeavens.MODID)
@PrefixGameTestTemplate(false)
public class StoryTests {
    private static final String ARENA = "arena";

    private static ServerPlayer player(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "story-player"), false);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 pos = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        p.moveTo(pos.x, pos.y, pos.z, 0, 0);
        return p;
    }

    /** A town that exists only on paper, around the player or far away. */
    private static Spot town(ServerPlayer p, boolean here) {
        return new Spot("city.endlessheavens.legend.0.end.0|city.endlessheavens.name.0", here ? p.blockPosition() : p.blockPosition().offset(5000, 0, 5000), 53, p.level().dimension().location().toString());
    }

    private static Saga fresh(ServerPlayer p, int fate) {
        Cultivation c = CultivationLogic.get(p);
        c.saga = new Saga();
        c.birth = "";
        c.saga.fate = fate;
        return c.saga;
    }

    private static void clear(ServerPlayer p) {
        Saga s = CultivationLogic.get(p).saga;
        if (s.fight != null) s.fight.foes.forEach(id -> { if (p.serverLevel().getEntity(id) != null) p.serverLevel().getEntity(id).discard(); });
        s.fight = null;
        p.getInventory().clearContent();
        p.setHealth(p.getMaxHealth());
    }

    @GameTest(template = ARENA)
    public static void storyTextsAreThere(GameTestHelper h) {
        var texts = Language.getInstance();
        for (Scene s : Scenes.all()) {
            h.assertTrue(texts.has(s.key("who")), "nobody says " + s.id);
            h.assertTrue(s.variant != null || texts.has(s.key("text")), "no text for " + s.id);
            for (String c : s.choiceIds()) h.assertTrue(texts.has(s.key("opt." + c)), "no answer " + s.id + "." + c);
            for (String c : s.choiceIds()) h.assertTrue(!texts.getOrDefault(s.key("opt." + c)).contains("%"), "a gap in the answer " + s.id + "." + c);
            for (String r : s.resultIds()) h.assertTrue(texts.has(s.key(r)), "no result " + s.id + "." + r);
            h.assertTrue(s.choices.size() <= 6, s.id + " has too many answers");
        }
        h.succeed();
    }

    /** Every result of every scene, here and far away, before and after its fight. */
    @GameTest(template = ARENA)
    public static void everyResultWorks(GameTestHelper h) {
        ServerPlayer p = player(h);
        for (Scene s : Scenes.all()) for (boolean here : new boolean[] {true, false}) for (String r : s.resultIds()) {
            Saga saga = fresh(p, 0);
            Act a = new Act(p, s, town(p, here), s.clan == null ? null : dev.endlessheavens.clan.Clan.YE);
            StoryLogic.resolve(a, r);
            h.assertTrue(saga.isDone(s.id) || r.equals("lose") && s.id.equals("regent"), s.id + "." + r + " leaves no trace");
            h.assertTrue(!saga.log.isEmpty(), s.id + "." + r + " is not in the chronicle");
            if (saga.fight != null) for (String next : new String[] {saga.fight.win, saga.fight.lose}) h.assertTrue(s.results.containsKey(next), s.id + "." + r + " leads to the unknown result " + next);
            for (Task t : saga.tasks) {
                h.assertTrue(s.results.containsKey(t.done) && (t.failed.isEmpty() ? t.deadline == 0 : s.results.containsKey(t.failed)), s.id + "." + r + " gives a task without an end");
                h.assertTrue(t.item.isEmpty() || t.item() != net.minecraft.world.item.Items.AIR, "unknown item " + t.item);
            }
            for (Saga.Coming c : saga.coming) h.assertTrue(Scenes.get(c.scene()) != null && (c.result().isEmpty() || Scenes.get(c.scene()).results.containsKey(c.result())), s.id + "." + r + " waits for nothing");
            CompoundTag saved = saga.save();
            h.assertTrue(Saga.load(saved).save().equals(saved), "the story is lost when saving after " + s.id + "." + r);
            clear(p);
        }
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Four hundred lives with random answers: each must reach an end, and they must not all be alike. */
    @GameTest(template = ARENA, timeoutTicks = 1200)
    public static void everyLifeReachesAnEnd(GameTestHelper h) {
        ServerPlayer p = player(h);
        var texts = Language.getInstance();
        RandomSource random = RandomSource.create(7);
        Set<String> ends = new HashSet<>(), lives = new HashSet<>(), seen = new HashSet<>();
        for (int life = 0; life < 400; life++) {
            Cultivation c = new Cultivation();
            p.setData(EndlessHeavens.CULTIVATION, c);
            Saga s = fresh(p, life);
            c.set(Realm.GOLDEN_CORE, 0);
            c.setInsight(random.nextInt(300));
            StringBuilder path = new StringBuilder();
            int steps = 0;
            while (steps++ < 90) {
                Scene next = StoryLogic.nextMain(p, s);
                if (next == null) break;
                p.getInventory().clearContent();
                if (random.nextBoolean()) p.getInventory().add(new ItemStack(ModItems.SPIRIT_STONE.get(), 64));
                Act a = new Act(p, next, town(p, random.nextBoolean()));
                String variant = next.variant == null ? "" : next.variant.apply(a);
                h.assertTrue(texts.has(next.key("text") + (variant.isEmpty() ? "" : "." + variant)), "no text " + next.id + "." + variant);
                List<Scene.Choice> open = next.choices.stream().filter(o -> o.shown().test(a) && o.needs().stream().allMatch(n -> n.met().test(a))).toList();
                h.assertTrue(open.size() >= 2, next.id + " offers no real choice");
                Scene.Choice choice = open.get(random.nextInt(open.size()));
                StoryLogic.resolve(a, choice.id());
                for (int i = 0; i < 12 && (s.fight != null || !s.tasks.isEmpty() || !s.coming.isEmpty()); i++) { // whatever follows from it
                    String result;
                    Spot spot;
                    Scene scene;
                    if (s.fight != null) {
                        result = random.nextInt(3) > 0 ? s.fight.win : s.fight.lose;
                        spot = s.fight.spot;
                        scene = s.fight.scene;
                        s.fight.foes.forEach(id -> { if (p.serverLevel().getEntity(id) != null) p.serverLevel().getEntity(id).discard(); });
                        s.fight = null;
                    } else if (!s.tasks.isEmpty()) {
                        Task t = s.tasks.removeFirst();
                        result = t.failed.isEmpty() || random.nextInt(3) > 0 ? t.done : t.failed;
                        spot = t.spot;
                        scene = Scenes.get(t.scene);
                    } else {
                        Saga.Coming coming = s.coming.removeFirst();
                        result = coming.result();
                        spot = coming.spot();
                        scene = Scenes.get(coming.scene());
                    }
                    if (!result.isEmpty()) StoryLogic.resolve(new Act(p, scene, spot), result);
                }
                h.assertTrue(s.fight == null && s.tasks.isEmpty() && s.coming.isEmpty(), next.id + "." + choice.id() + " never ends");
                seen.add(next.id);
                path.append(s.log.getLast().key().substring(20)).append(' ');
            }
            String end = s.marks.stream().filter(m -> m.startsWith("end/")).findFirst().orElse("");
            h.assertTrue(!end.isEmpty(), "a life without an end: " + path);
            h.assertTrue(texts.has("saga.endlessheavens.end." + end.substring(4)), "the end has no name: " + end);
            ends.add(end);
            lives.add(path.toString());
        }
        EndlessHeavens.LOGGER.info("400 lives: {} different ones, ends {}", lives.size(), ends);
        h.assertTrue(ends.size() == 7, "some ends are never reached: " + ends);
        h.assertTrue(lives.size() > 380, "too many lives are alike: " + lives.size());
        h.assertTrue(seen.size() == Scenes.MAIN.size(), "some chapters are never told: " + seen);
        clear(p);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void actorsSpeakAndDuelsEndInTime(GameTestHelper h) {
        ServerPlayer p = player(h);
        Saga s = fresh(p, 0);
        StoryLogic.stage(new Act(p, Scenes.get("bully"), town(p, true)));
        for (int i = 0; i < 20 && p.serverLevel().getEntity(s.actor) == null; i++) StoryLogic.stage(new Act(p, Scenes.get("bully"), town(p, true))); // the place is random, and the land around a test is not always loaded
        Citizen actor = (Citizen) p.serverLevel().getEntity(s.actor);
        h.assertTrue(actor != null && actor.skin().equals("citizen_6") && actor.getKind() == Citizen.Kind.ACTOR, "nobody came");
        actor.moveTo(p.position());
        actor.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(Dialogue.options(p).size() == 4, "the noodle seller says nothing");
        h.assertTrue(!Dialogue.options(p).get(1).enabled(), "nobody pays with empty pockets");
        Dialogue.choose(p, 0);
        h.assertTrue(s.fight != null && s.actor == null, "no fight");
        RogueCultivator foe = (RogueCultivator) p.serverLevel().getEntity(s.fight.foes.getFirst());
        h.assertTrue(foe.isDuel() && foe.yieldsTo(p) && foe.skin().equals("house_guard"), "the wrong opponent");
        CompoundTag open = s.save();
        h.assertTrue(Saga.load(open).unfinished.equals("bully:lose"), "leaving in the middle of a fight should count as losing it");
        foe.setHealth(foe.getMaxHealth() * 0.25F);
        for (int i = 0; i < 20 && s.fight != null && foe.getHealth() > foe.getMaxHealth() * 0.21F; i++) {
            foe.invulnerableTime = 0;
            foe.hurt(p.damageSources().playerAttack(p), 50);
            if (foe.getHealth() <= 0) break;
        }
        h.assertTrue(foe.getHealth() > 0, "duels should not kill");
        h.runAfterDelay(3, () -> {
            h.assertTrue(s.fight == null && s.has("bully.win") && s.renown == 10 && s.grudge(Power.HOUSE) == 8, "winning changes nothing");
            h.assertTrue(foe.isRemoved(), "the opponent stays");
            h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }

    /** The same storm: prevented by hunting, or not. */
    @GameTest(template = ARENA)
    public static void stormsCanBePrevented(GameTestHelper h) {
        ServerPlayer p = player(h);
        Spot far = town(p, false);
        Saga s = fresh(p, 0);
        StoryLogic.resolve(new Act(p, Scenes.get("tide"), far), "hunt");
        Task hunt = s.tasks.getFirst();
        h.assertTrue(hunt.kind == Task.Kind.BEASTS && hunt.amount == 8 && hunt.place != null && hunt.minutes(StoryLogic.now(p)) == 40, "the wrong hunt");
        for (int i = 0; i < 8; i++) {
            var fox = h.spawn(EndlessHeavens.BEASTS.get(dev.endlessheavens.entity.SpiritBeast.Kind.SPIRIT_FOX).get(), new BlockPos(2, 2, 2));
            fox.die(p.damageSources().playerAttack(p));
            fox.discard();
        }
        h.assertTrue(hunt.isDone(), "kills do not count: " + hunt.progress);
        StoryLogic.tick(p);
        h.assertTrue(s.tasks.isEmpty() && s.has("storm_averted") && s.has("saved/" + far.id()) && s.renown == 15, "the tide came anyway: " + s.tasks.size() + " " + s.marks + " " + s.renown + " unborn " + CultivationLogic.get(p).isUnborn() + " alive " + p.isAlive());

        s = fresh(p, 0);
        StoryLogic.resolve(new Act(p, Scenes.get("tide"), far), "leave");
        h.assertTrue(s.coming.size() == 1, "nothing is coming");
        StoryLogic.hurry(p);
        StoryLogic.tick(p);
        h.assertTrue(s.has("storm_fell") && s.has("fell/" + far.id()) && s.renown < 0, "nobody was there, and still nothing happened");

        s = fresh(p, 0);
        StoryLogic.resolve(new Act(p, Scenes.get("tide"), town(p, true)), "leave");
        StoryLogic.hurry(p);
        StoryLogic.tick(p);
        h.assertTrue(s.fight != null && s.fight.attackers == Task.Kind.BEASTS && !s.has("storm_fell"), "whoever is there should be able to fight");
        clear(p);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Few are born above, and everybody belongs somewhere. */
    @GameTest(template = ARENA)
    public static void heavenIsNotGenerous(GameTestHelper h) {
        RandomSource random = RandomSource.create(3);
        int above = 0, poor = 0;
        Set<Birth> all = new HashSet<>();
        for (int i = 0; i < 20000; i++) {
            Birth b = Birth.random(random);
            all.add(b);
            if (b.above) above++;
            if (b.wealth == Birth.Wealth.POOR) poor++;
        }
        h.assertTrue(all.size() == Birth.values().length, "some lives are never lived");
        h.assertTrue(above > 1100 && above < 1800, "born above: " + above + " of 20000");
        h.assertTrue(poor > 9000, "too few are born poor: " + poor);
        h.succeed();
    }

    private StoryTests() {}

    /** Hundreds of quarrels with random answers. Friendship, peace and enmity must all be possible, and nothing may lead nowhere. */
    @GameTest(template = ARENA, timeoutTicks = 1200)
    public static void quarrelsFindAnEnd(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.getRandom().setSeed(11); // the rarest end is seen about 15 times, but not always
        var texts = Language.getInstance();
        RandomSource r = RandomSource.create(11);
        Map<Mood, Integer> ends = new HashMap<>();
        Set<String> seen = new HashSet<>();
        for (int life = 0; life < 300; life++) {
            p.setData(EndlessHeavens.CULTIVATION, new Cultivation());
            Cultivation c = CultivationLogic.get(p);
            c.birth = "";
            c.set(Realm.GOLDEN_CORE, 0);
            c.setInsight(r.nextInt(120));
            Clan clan = Clan.byIndex(life);
            Spot here = town(p, true);
            Scene scene = Scenes.get("heir_meet");
            for (int step = 0; step < 60 && scene != null; step++) {
                Saga s = c.saga;
                s.fight = null;
                s.tasks.clear();
                s.coming.clear();
                p.getInventory().clearContent();
                p.setHealth(p.getMaxHealth());
                if (r.nextBoolean()) dev.endlessheavens.item.Purse.give(p, 80);
                if (r.nextInt(3) == 0) for (var pill : new dev.endlessheavens.craft.Pill[] {dev.endlessheavens.craft.Pill.HEALING, dev.endlessheavens.craft.Pill.CLEAR_MIND}) p.getInventory().add(pill.stack(dev.endlessheavens.craft.Quality.FINE, 1));
                seen.add(scene.id);
                Act a = new Act(p, scene, here, clan);
                h.assertTrue(!StoryLogic.affair(scene.key("text"), p.getDisplayName(), here.displayName(), clan).getString().contains("%"), scene.id + " has a gap");
                String result;
                if (scene.choices.isEmpty()) result = r.nextBoolean() ? "win" : "lose";
                else {
                    List<Scene.Choice> open = scene.choices.stream().filter(o -> o.shown().test(a) && o.needs().stream().allMatch(n -> n.met().test(a))).toList();
                    h.assertTrue(!open.isEmpty(), scene.id + " leaves no choice");
                    result = open.get(r.nextInt(open.size())).id();
                }
                StoryLogic.resolve(a, result);
                if (s.fight != null) {
                    h.assertTrue(s.fight.clan == clan || s.fight.clan == clan.rival(), "a stranger fights");
                    String then = r.nextBoolean() ? s.fight.win : s.fight.lose;
                    for (UUID id : s.fight.foes) if (p.serverLevel().getEntity(id) != null) p.serverLevel().getEntity(id).discard();
                    s.fight = null;
                    StoryLogic.resolve(new Act(p, scene, here, clan), then);
                }
                Saga.Coming next = s.coming.stream().filter(x -> x.clan() == clan).findFirst().orElse(null);
                scene = next == null ? null : Scenes.get(next.scene());
                // What nobody has asked for comes again by itself
                if (scene == null && ClanLogic.bond(p, clan).mood == Mood.RIVAL) scene = Scenes.get("heir_rematch");
            }
            ends.merge(ClanLogic.bond(p, clan).mood, 1, Integer::sum);
        }
        EndlessHeavens.LOGGER.info("300 quarrels end like this: {}", ends);
        for (Mood m : new Mood[] {Mood.FRIEND, Mood.PEACE, Mood.ENEMY}) h.assertTrue(ends.getOrDefault(m, 0) >= 8, m + " is out of reach: " + ends);
        h.assertTrue(ends.getOrDefault(Mood.RIVAL, 0) < 60 && !ends.containsKey(Mood.UNKNOWN), "quarrels without an end: " + ends);
        for (String id : List.of("heir_meet", "heir_gloat", "heir_rematch", "heir_guards", "heir_father", "heir_pill", "heir_mercy", "heir_tea")) h.assertTrue(seen.contains(id), "never seen: " + id);
        h.assertTrue(texts.has("saga.endlessheavens.realm_rival.text.friend"), "a friend says nothing");
        clear(p);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
}
