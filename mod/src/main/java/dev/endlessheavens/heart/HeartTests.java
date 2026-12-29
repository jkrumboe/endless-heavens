package dev.endlessheavens.heart;

import com.mojang.authlib.GameProfile;
import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.HerbBlock;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.city.Jobs;
import dev.endlessheavens.city.Ranking;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Minigame;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.PlayerDouble;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.road.Traveller;
import dev.endlessheavens.road.Travellers;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Masters, intents, what does not rest, and the guilds. */
@GameTestHolder(EndlessHeavens.MODID)
@PrefixGameTestTemplate(false)
public class HeartTests {
    private static final String ARENA = "arena";

    private static ServerPlayer player(GameTestHelper h, Realm realm) {
        var server = h.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "heart-player"), false);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 pos = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        p.moveTo(pos.x, pos.y, pos.z, 0, 0);
        p.setOnGround(true);
        p.tickCount = 1000;
        p.getInventory().clearContent();
        Cultivation c = CultivationLogic.get(p);
        c.set(realm, 0);
        c.saga.fate = 1;
        return p;
    }
    /** Not further, or the neighbours lose theirs. */
    private static void clear(GameTestHelper h, ServerPlayer p) { h.getLevel().getEntitiesOfClass(CultivatorMob.class, p.getBoundingBox().inflate(6)).forEach(net.minecraft.world.entity.Entity::discard); }
    private static void bye(GameTestHelper h, ServerPlayer p) {
        clear(h, p);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
    private static void choose(GameTestHelper h, ServerPlayer p, String part) {
        readable(h, p);
        var all = Dialogue.options(p);
        for (int i = 0; i < all.size(); i++) if (all.get(i).enabled() && all.get(i).text().getString().contains(part)) {
            Dialogue.choose(p, i);
            return;
        }
        h.fail("no answer \"" + part + "\" in " + all.stream().map(o -> o.text().getString() + (o.enabled() ? "" : " (off)")).toList() + " to " + Dialogue.text(p).getString());
    }
    private static void readable(GameTestHelper h, ServerPlayer p) {
        String text = Dialogue.text(p).getString();
        h.assertTrue(!text.isEmpty() && !text.contains("endlessheavens.") && !text.contains("%s"), "no text: " + text);
        for (var o : Dialogue.options(p)) h.assertTrue(!o.text().getString().contains("endlessheavens."), "no text: " + o.text().getString());
    }
    private static void seconds(ServerPlayer p, int n) {
        for (int i = 0; i < n; i++) {
            p.tickCount += 20;
            Hearts.second(p, CultivationLogic.get(p));
        }
    }
    private static Traveller visit(ServerPlayer p, int who) {
        Traveller t = Masters.appear(p, who);
        Travellers.talk(p, t);
        return t;
    }

    @GameTest(template = ARENA)
    public static void patienceIsWhatAMasterLooksFor(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.BODY_TEMPERING);
        Heart heart = Hearts.of(p);
        Traveller t = Travellers.master(h.getLevel(), Masters.beside(p, 3), 4);
        Travellers.talk(p, t);
        choose(h, p, "Let me learn");
        h.assertTrue(Dialogue.options(p).size() == 1, "takes beginners");
        CultivationLogic.get(p).set(Realm.QI_AWAKENING, 0);
        for (boolean patient : new boolean[] {false, true}) {
            t.served.clear();
            Travellers.talk(p, t);
            choose(h, p, "Let me learn");
            choose(h, p, "sit down");
            CultivationLogic.toggleMeditation(p);
            h.assertTrue(CultivationLogic.isMeditating(p), "cannot sit down");
            seconds(p, 20);
            if (patient) {
                seconds(p, 20);
                choose(h, p, "Bow three times");
            } else {
                CultivationLogic.toggleMeditation(p);
                p.setOnGround(true);
                seconds(p, 1);
                h.assertTrue(heart.tester == -1 && !t.isNewTo(p), "getting up does not matter");
            }
            h.assertTrue(heart.hasMaster() == patient, "patient " + patient + ", master " + heart.master);
        }
        h.assertTrue(heart.master == 4 && p.getInventory().countItem(ModItems.JADE_SLIP.get()) == 1, "no slip");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void kindnessIsNoticed(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_AWAKENING);
        Heart heart = Hearts.of(p);
        Masters.judged(p, false);
        h.assertTrue(heart.offer < 0 && Masters.seeks(p), "the unkind are chosen");
        Masters.judged(p, true);
        h.assertTrue(heart.offer >= 0 && !Masters.seeks(p), "nobody comes");
        seconds(p, 1);
        h.assertTrue(heart.body == null, "comes at once");
        heart.offerAt = 0;
        seconds(p, 1);
        choose(h, p, "my own way");
        h.assertTrue(!heart.hasMaster() && Masters.seeks(p), "no is not accepted");
        bye(h, p);
    }

    /** Nobody has to guess that a lesson is over: the master comes and says so. */
    @GameTest(template = ARENA)
    public static void theMasterComesWhenALessonIsDone(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.GOLDEN_CORE);
        Heart heart = CultivationLogic.get(p).heart;
        Masters.accept(p, 7);
        visit(p, 7);
        choose(h, p, "What do I learn next");
        while (heart.lesson() != Lesson.HEIGHT && heart.lesson < Lesson.values().length) heart.lesson++;
        heart.progress = 0;
        Dialogue.choose(p, Dialogue.options(p).size() - 1);
        Masters.leave(p, heart);
        for (int i = 0; i < Lesson.HEIGHT.amount; i++) Masters.count(p, heart, Lesson.HEIGHT);
        h.assertTrue(heart.isLessonDone() && heart.body == null, "not done");
        p.setOnGround(true);
        seconds(p, 12);
        h.assertTrue(heart.body != null && Dialogue.isOpen(p), "nobody comes");
        h.assertTrue(!Dialogue.options(p).isEmpty(), "and has nothing to say");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void nineLessonsMakeADisciple(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.GOLDEN_CORE);
        Cultivation c = CultivationLogic.get(p);
        Heart heart = c.heart;
        for (int m = 0; m < Ranking.MASTERS; m++) h.assertTrue(new java.util.HashSet<>(Lesson.path(m)).size() == Lesson.values().length && Lesson.path(m).equals(Lesson.path(m)), "path of " + m);
        c.learn(Technique.SWORD_WAVE);
        Masters.accept(p, 7);
        visit(p, 7);
        choose(h, p, "What do I learn next");
        for (int n = 0; n < Lesson.values().length; n++) {
            Lesson l = heart.lesson();
            if (l == Lesson.ONE_TECHNIQUE) choose(h, p, "Sword Wave");
            readable(h, p);
            h.assertTrue(heart.progress == 0, l + " has not begun: " + heart.progress);
            Traveller t = visit(p, 7);
            readable(h, p);
            h.assertTrue(Dialogue.options(p).stream().noneMatch(o -> o.text().getString().contains("What did you see")), l + " is done before it began");
            switch (l) {
                case STILLNESS -> {
                    p.setOnGround(true);
                    CultivationLogic.toggleMeditation(p);
                    seconds(p, 50);
                    CultivationLogic.toggleMeditation(p);
                    seconds(p, 1);
                    h.assertTrue(heart.progress == 0, "getting up is free");
                    p.setOnGround(true);
                    CultivationLogic.toggleMeditation(p);
                    seconds(p, l.amount);
                    CultivationLogic.toggleMeditation(p);
                    seconds(p, 3);
                }
                case EMPTY_HAND -> { for (int i = 0; i < l.amount; i++) Masters.parried(p); }
                case RESTRAINT -> {
                    seconds(p, 100);
                    Masters.killed(p, heart);
                    h.assertTrue(heart.progress == 0, "killing is free");
                    seconds(p, l.amount);
                }
                case ONE_TECHNIQUE -> {
                    Masters.hit(p, Technique.QI_PALM);
                    h.assertTrue(heart.progress == 0, "the wrong technique counts");
                    for (int i = 0; i < l.amount; i++) Masters.hit(p, Technique.SWORD_WAVE);
                }
                case HEIGHT -> { for (int i = 0; i < l.amount; i++) Masters.count(p, heart, l); }
                case SERVICE -> { for (int i = 0; i < l.amount; i++) Hearts.deed(p); }
                default -> { }
            }
            if (l == Lesson.PATIENCE) p.getInventory().add(HerbBlock.aged(new ItemStack(ModBlocks.HERBS.get(0).get()), 1));
            if (heart.lesson() == l && heart.body == null) visit(p, 7);
            Travellers.talk(p, heart.body);
            if (l == Lesson.PATIENCE) choose(h, p, "Hand over");
            else if (l == Lesson.QUESTION) {
                choose(h, p, "thought about it");
                choose(h, p, "I answer");
                h.assertTrue(Dialogue.text(p).getString().contains("clear night"), "the wrong hint");
                choose(h, p, "Bow");
            } else if (l == Lesson.SPAR) Dialogue.open(p, null, l.displayName(), Masters.finish(p));
            else choose(h, p, "What did you see");
            readable(h, p);
            h.assertTrue(heart.lesson == n + 1, l + " is not finished");
            if (heart.lesson() != null) choose(h, p, "What do I learn next");
        }
        h.assertTrue(heart.graduated && heart.isTaught() && c.hasDiscovered("taught") && heart.trust > 60 && heart.danger > 0, "not a disciple");
        Heart copy = Heart.load(heart.save());
        h.assertTrue(copy.save().equals(heart.save()), "is not saved: " + heart.save() + " " + copy.save());
        // They stand between the player and the first bolt
        Masters.tribulation(p, heart);
        h.assertTrue(Masters.bolt(p, heart) < 0.5F && Masters.bolt(p, heart) == 1, "the bolt");
        for (Page2 q : Page2.values()) q.open(p);
        bye(h, p);
    }
    private enum Page2 {
        TAUGHT, PART;
        void open(ServerPlayer p) {
            visit(p, 7);
            if (this == PART) {
                var all = Dialogue.options(p);
                Dialogue.choose(p, all.size() - 2);
                Dialogue.choose(p, 0);
                if (Hearts.of(p).hasMaster()) throw new IllegalStateException("cannot leave");
            }
        }
    }

    @GameTest(template = ARENA)
    public static void disappointmentPasses(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_TRANSFORMATION);
        Heart heart = Hearts.of(p);
        Masters.accept(p, 2);
        Hearts.broke(p);
        h.assertTrue(heart.amends == 0, "one broken promise is too much");
        Hearts.blood(p);
        h.assertTrue(heart.amends > 0 && heart.trust < 20 && heart.blood == 1 && heart.broken == 1, "nobody minds");
        visit(p, 2);
        readable(h, p);
        h.assertTrue(Dialogue.options(p).size() == 2, "still teaches");
        for (int i = 0; i < 3; i++) Hearts.deed(p);
        h.assertTrue(heart.amends == 0 && heart.trust >= 40, "is never forgiven");
        visit(p, 2);
        choose(h, p, "What do I learn next");
        Traveller t = heart.body;
        Hearts.of(p).body = t;
        h.assertTrue(Masters.struck(p, t) && t.isRemoved() && heart.master == 2, "can be beaten");
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void masterCanBeSaved(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_TRANSFORMATION);
        var here = new net.minecraft.world.level.ChunkPos(p.blockPosition()); // the enemies may come from the next chunk
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) h.getLevel().setChunkForced(here.x + x, here.z + z, true);
        h.runAfterDelay(30, () -> masterCanBeSaved(h, p));
    }
    private static void masterCanBeSaved(GameTestHelper h, ServerPlayer p) {
        Heart heart = Hearts.of(p);
        Masters.accept(p, 5);
        Dialogue.open(p, null, Component.literal("slip"), Masters.slip(p));
        choose(h, p, "Please come");
        readable(h, p);
        heart.danger = 1;
        for (boolean dies : new boolean[] {true, false}) {
            heart.danger = 1;
            Dialogue.open(p, null, Component.literal("slip"), Masters.slip(p));
            choose(h, p, "I am coming");
            h.assertTrue(heart.trouble != null && heart.trouble.foes.size() == 2, "nobody is there");
            List<UUID> first = List.copyOf(heart.trouble.foes);
            if (dies) {
                Masters.fell(p, heart);
                h.assertTrue(heart.trouble == null && heart.trust == 50 && heart.danger > 1 && first.stream().noneMatch(id -> h.getLevel().getEntity(id) instanceof Mob m && !m.isRemoved()), "death costs more than it should");
                continue;
            }
            for (int wave = 0; wave < 3; wave++) {
                for (UUID id : List.copyOf(heart.trouble.foes)) ((Mob) h.getLevel().getEntity(id)).hurt(p.damageSources().playerAttack(p), 1000000);
                seconds(p, 1);
            }
            h.assertTrue(heart.repaid && heart.trouble == null && heart.trust >= 75, "not saved: " + heart.trouble);
            readable(h, p);
        }
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void placesHaveSomethingToSay(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_AWAKENING);
        Cultivation c = CultivationLogic.get(p);
        Heart heart = c.heart;
        for (Intent wanted : List.of(Intent.FLAME, Intent.RIVER, Intent.LEAF)) {
            Block block = switch (wanted) { case FLAME -> Blocks.CAMPFIRE; case RIVER -> Blocks.WATER; default -> Blocks.CHERRY_LEAVES; };
            for (int i = 0; i < (wanted == Intent.FLAME ? 1 : 16); i++) {
                BlockPos at = new BlockPos(1 + i % 8, wanted == Intent.LEAF ? 5 : wanted == Intent.RIVER ? 1 : 2, i < 8 ? 1 : 2);
                h.setBlock(at, block.defaultBlockState());
            }
            p.setOnGround(true);
            CultivationLogic.toggleMeditation(p);
            h.assertTrue(CultivationLogic.isMeditating(p) && Intents.at(p) == wanted, "here is " + Intents.at(p) + ", not " + wanted);
            if (wanted == Intent.FLAME) {
                seconds(p, 70);
                h.assertTrue(heart.intent == null && Dialogue.options(p).isEmpty(), "too early");
                c.set(Realm.QI_TRANSFORMATION, 0);
                h.assertTrue("mastery".equals(Intents.problem(c)), "" + Intents.problem(c));
                for (Technique t : List.of(Technique.QI_PALM, Technique.SWORD_WAVE)) {
                    c.learn(t);
                    c.addMastery(t, 100000);
                }
                h.assertTrue("insight".equals(Intents.problem(c)), "" + Intents.problem(c));
                c.setInsight(250);
            }
            seconds(p, 70);
            choose(h, p, "Let it in");
            readable(h, p);
            h.assertTrue(heart.intent == wanted && (wanted == Intent.FLAME ? heart.depth == 0 : heart.depth > 10 && heart.depth < 50), wanted + " is " + heart.intent + " " + heart.depth);
            float before = heart.depth = 100;
            seconds(p, 30);
            h.assertTrue(heart.depth > before, "does not grow at home");
            CultivationLogic.toggleMeditation(p);
            for (int x = 1; x < 9; x++) for (int z = 1; z < 3; z++) for (int y : new int[] {2, 5}) h.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
            for (int x = 1; x < 9; x++) for (int z = 1; z < 3; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE.defaultBlockState());
        }
        bye(h, p);
    }

    private static Mob dummy(GameTestHelper h, double x, double z) {
        Mob m = EntityType.HUSK.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(x, 2, z));
        m.moveTo(at.x, at.y, at.z, 180, 0);
        m.setNoAi(true);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        m.setHealth(1000);
        h.getLevel().addFreshEntity(m);
        return m;
    }
    private static float lost(LivingEntity e) { return e.getMaxHealth() - e.getHealth(); }

    @GameTest(template = ARENA)
    public static void intentsChangeWhatTechniquesDo(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_TRANSFORMATION);
        Cultivation c = CultivationLogic.get(p);
        Heart heart = c.heart;
        for (Technique t : List.of(Technique.QI_PALM, Technique.SWORD_WAVE)) c.learn(t);
        c.assign(0, Technique.QI_PALM);
        c.assign(1, Technique.SWORD_WAVE);
        Techniques.Cast cast = new Techniques.Cast(p, Technique.QI_PALM, 10, SpiritRoot.NONE, 0);
        float plain = 0;
        for (int i = -1; i < Intent.values().length; i++) {
            Mob a = dummy(h, 4.5, 6.5), b = dummy(h, 5.5, 7.5);
            heart.intent = i < 0 ? null : Intent.values()[i];
            heart.depth = 100;
            heart.last = null;
            heart.stillSince = 0;
            heart.stood = p.position();
            c.setQi(c.maxQi());
            for (Technique t : Technique.values()) c.setCooldown(t, 0);
            Intents.Flow flow = Intents.flow(p, c, Technique.QI_PALM);
            Intents.cast(p, c, Technique.QI_PALM, flow);
            Techniques.hit(cast, a);
            float first = lost(a), other = lost(b);
            switch (heart.intent) {
                case null -> {
                    plain = first;
                    h.assertTrue(first > 0 && other == 0, "without an intent: " + first + ", " + other);
                }
                case MOUNTAIN -> h.assertTrue(other > 0 && first == plain, "the ground does not carry it on");
                case RIVER -> {
                    h.assertTrue(other == 0 && flow.cost() == 1, "flows from the beginning");
                    Intents.Flow second = Intents.flow(p, c, Technique.SWORD_WAVE), same = Intents.flow(p, c, Technique.QI_PALM);
                    h.assertTrue(second.cost() < 1 && second.cooldown() < 1 && same.cost() == 1, "does not flow");
                    Intents.cast(p, c, Technique.SWORD_WAVE, second);
                    Techniques.hit(cast, a);
                    h.assertTrue(lost(b) > 0, "does not flow on");
                }
                case LEAF -> {
                    float health = p.getHealth();
                    p.invulnerableTime = 0;
                    p.hurt(p.damageSources().mobAttack(a), 5);
                    h.assertTrue(p.getHealth() == health, "can be caught");
                }
                case EDGE -> {
                    h.assertTrue(first > plain * 1.4F, "the first cut is dull: " + first + " " + plain);
                    a.setHealth(500);
                    Techniques.hit(cast, a);
                    h.assertTrue(500 - a.getHealth() < first, "every cut is the first");
                }
                case FLAME -> {
                    Techniques.hit(cast, a);
                    h.assertTrue(lost(b) == 0, "bursts too early");
                    Techniques.hit(cast, a);
                    h.assertTrue(lost(b) > 0 && lost(a) > 3 * plain, "does not burst");
                }
                case MOON -> {
                    Intents.parried(p);
                    c.setQi(0);
                    Techniques.use(p, 0);
                    h.assertTrue(c.cooldown(Technique.QI_PALM) > 0 && c.cooldown(Technique.QI_PALM) <= Technique.QI_PALM.cooldown / 2, "is not free");
                    c.setCooldown(Technique.QI_PALM, 0);
                    Techniques.use(p, 0);
                    h.assertTrue(c.cooldown(Technique.QI_PALM) == 0, "is free for ever");
                }
            }
            a.discard();
            b.discard();
        }
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void whatWasDoneSpeaksUntilItRests(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_AWAKENING);
        Cultivation c = CultivationLogic.get(p);
        h.assertTrue(!Demons.begin(p, c), "a clean heart is not left alone");
        c.heart.broken = 1;
        h.assertTrue(Memory.awake(c).isEmpty(), "one mishap is enough");
        for (Memory m : Memory.values()) h.assertTrue(Component.translatable("entity.endlessheavens.demon." + m.id()).getString().indexOf('.') < 0 && Language.getInstance().has("dialogue.endlessheavens.demon." + m.id()), "no text for " + m);
        // It is carried
        c.heart.blood = 1;
        c.set(Realm.QI_AWAKENING, 2);
        c.setQi(c.maxQi());
        h.assertTrue(Demons.begin(p, c) && c.inTribulation() && c.heart.facing == Memory.BLOOD, "says nothing");
        choose(h, p, "I carry it");
        h.assertTrue(c.realm() == Realm.QI_TRANSFORMATION && c.deviation() > 0 && Memory.awake(c).isEmpty() && !c.inTribulation(), "does not rest: " + c.realm());
        // It is denied, and comes back
        c.heart.blood = 2;
        c.set(Realm.QI_TRANSFORMATION, 2);
        h.assertTrue(Demons.begin(p, c), "a new crime is not noticed");
        choose(h, p, "not me");
        demon(h, p, c).hurt(p.damageSources().playerAttack(p), 1000000);
        h.assertTrue(c.realm() == Realm.GOLDEN_CORE && Memory.awake(c).contains(Memory.BLOOD), "denial works");
        // It is beaten in the open, and is the only demon of this step
        c.set(Realm.GOLDEN_CORE, 2);
        h.assertTrue(Demons.begin(p, c), "has forgotten");
        c.heart.wait = 3;
        choose(h, p, "had reasons");
        demon(h, p, c).hurt(p.damageSources().playerAttack(p), 1000000);
        h.assertTrue(c.realm() == Realm.NASCENT_SOUL && Memory.awake(c).isEmpty(), "does not rest after a fight");
        // Silence is an answer
        c.saga.marks.add("betrayed");
        h.assertTrue(Demons.begin(p, c), "betrayal is forgotten");
        c.heart.wait = 1;
        Demons.tick(p, c);
        h.assertTrue(c.heart.fighting == Memory.BETRAYED && c.heart.denied, "silence is golden");
        CultivationLogic.failTribulation(p);
        h.assertTrue(!c.inTribulation() && c.heart.fighting == null, "goes on for ever");
        h.assertTrue(Demons.strength(3, 4, false) < 0.6 && Demons.strength(3, 0, true) > 1.1 && Demons.strength(1, 4, false) > 0.3, "strength");
        h.assertTrue(Heart.load(c.heart.save()).laid.equals(c.heart.laid), "peace is not saved");
        bye(h, p);
    }
    @GameTest(template = ARENA)
    public static void whoWantsPeaceHasIt(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_TRANSFORMATION);
        Cultivation c = CultivationLogic.get(p);
        c.heart.blood = 1;
        Traveller t = Travellers.master(h.getLevel(), Masters.beside(p, 3), 4);
        Config.MASTERS.set(false);
        Config.INNER_DEMONS.set(false);
        try {
            Travellers.talk(p, t);
            h.assertTrue(Dialogue.options(p).stream().noneMatch(o -> o.text().getString().contains("Let me learn")), "still takes disciples");
            h.assertTrue(!Masters.seeks(p), "still looks for disciples");
            h.assertTrue(!Demons.begin(p, c) && !c.inTribulation(), "still remembers");
        } finally {
            Config.MASTERS.set(true);
            Config.INNER_DEMONS.set(true);
        }
        h.assertTrue(Masters.seeks(p) && Demons.begin(p, c), "cannot be turned on again");
        CultivationLogic.failTribulation(p);
        bye(h, p);
    }
    private static PlayerDouble demon(GameTestHelper h, ServerPlayer p, Cultivation c) {
        PlayerDouble d = h.getLevel().getEntitiesOfClass(PlayerDouble.class, p.getBoundingBox().inflate(20), x -> x.isDemon() && c.owns(x.getUUID())).stream().findFirst().orElse(null);
        h.assertTrue(d != null, "no demon");
        d.setNoAi(true);
        return d;
    }

    @GameTest(template = ARENA)
    public static void guildsConfirmWhatHandsCan(GameTestHelper h) {
        var texts = Language.getInstance();
        for (Craft craft : Craft.values()) for (int q = 0; q < Exams.QUESTIONS; q++) for (int a = 0; a < Exams.ANSWERS; a++) h.assertTrue(texts.has("dialogue.endlessheavens.exam." + craft.id() + "." + q + "." + a), "no answer " + craft + q + a);
        ServerPlayer p = player(h, Realm.QI_TRANSFORMATION);
        Cultivation c = CultivationLogic.get(p);
        for (int radius : new int[] {53, 105}) {
            Spot town = new Spot("city.endlessheavens.legend.0.end.0|city.endlessheavens.name.0", p.blockPosition(), radius, p.level().dimension().location().toString());
            CityLogic.PRETEND.put(p, town);
            Dialogue.open(p, null, Component.literal("board"), Jobs.board(p, town));
            boolean guild = Dialogue.options(p).stream().anyMatch(o -> o.text().getString().contains("Exams of the guilds"));
            h.assertTrue(guild == (radius > 100), "guild in a town of " + radius + ": " + guild);
        }
        choose(h, p, "Exams of the guilds");
        h.assertTrue(Dialogue.options(p).stream().filter(o -> o.enabled()).count() == 2, "beginners are examined");
        Purse.give(p, 400);
        for (Craft craft : Craft.values()) {
            c.artisan.skill(craft).rank = 3;
            Spot town = CityLogic.PRETEND.get(p);
            Dialogue.open(p, null, Component.literal("board"), Jobs.board(p, town));
            choose(h, p, "Exams of the guilds");
            int before = Purse.count(p);
            choose(h, p, craft.displayName().getString());
            h.assertTrue(Purse.count(p) == before - Exams.fee(3) && Dialogue.options(p).size() == Exams.ANSWERS, "the fee");
            readable(h, p);
            Dialogue.choose(p, 0);
            choose(h, p, "Roll up");
            Minigame.finish(p, 100, 0); // nobody is that fast
            readable(h, p);
            h.assertTrue(c.heart.badge(craft) == 0, craft + " can be cheated");
            Dialogue.open(p, null, Component.literal("board"), Exams.page(p, q -> null));
            h.assertTrue(Dialogue.options(p).get(craft.ordinal()).text().getString().contains("tomorrow") && !Dialogue.options(p).get(craft.ordinal()).enabled(), "twice a day");
            h.assertTrue(Exams.piece(p, craft, 3, p.getRandom()).tier(p) <= 3, "too hard");
            Exams.judge(p, craft, 3, Exams.needed(3) - 5, false);
            h.assertTrue(c.heart.badge(craft) == 0, "too easy");
            Exams.judge(p, craft, 3, Exams.needed(3) - 5, true);
            readable(h, p);
            h.assertTrue(c.heart.badge(craft) == 3 && p.getInventory().countItem(ModItems.BADGES.get(craft).get()) == 1, "no badge");
        }
        h.assertTrue(Exams.discount(p) == 6 && Heart.load(c.heart.save()).badge(Craft.ARRAYS) == 3, "nobody knows it");
        CityLogic.PRETEND.remove(p);
        bye(h, p);
    }

    @GameTest(template = ARENA)
    public static void sparringIsNoBattleForTheRanking(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_AWAKENING);
        Heart heart = Hearts.of(p);
        int place = Ranking.place(h.getLevel().getServer(), 3), renown = CultivationLogic.get(p).saga.renown;
        Masters.accept(p, 3);
        heart.lesson = Lesson.values().length;
        visit(p, 3);
        choose(h, p, "Cross blades");
        RogueCultivator foe = h.getLevel().getEntitiesOfClass(RogueCultivator.class, p.getBoundingBox().inflate(12), r -> r.yieldsTo(p)).getFirst();
        h.assertTrue(foe.getRealm() == Realm.QI_AWAKENING, "does not hold back");
        foe.setNoAi(true);
        foe.invulnerableTime = 0;
        foe.hurt(p.damageSources().playerAttack(p), 1000000);
        h.runAfterDelay(3, () -> {
            h.assertTrue(heart.body != null && heart.body.isAlive() && heart.hasMaster(), "is gone after the fight");
            h.assertTrue(Ranking.place(h.getLevel().getServer(), 3) == place && CultivationLogic.get(p).saga.renown == renown, "it was only practice");
            readable(h, p);
            bye(h, p);
        });
    }
}
