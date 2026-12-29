package dev.endlessheavens.dev;

import com.mojang.authlib.GameProfile;
import dev.endlessheavens.EndlessHeavens;
import net.minecraft.network.chat.Component;
import dev.endlessheavens.block.TestingStoneBlock;
import dev.endlessheavens.cultivation.RootTest;
import dev.endlessheavens.cultivation.RootGrade;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Foundation;
import dev.endlessheavens.cultivation.Manual;
import dev.endlessheavens.cultivation.Meridian;
import dev.endlessheavens.cultivation.QiDensity;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.cultivation.Stat;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.cultivation.Flight;
import dev.endlessheavens.entity.GateGuardian;
import dev.endlessheavens.cultivation.Milestones;
import dev.endlessheavens.entity.Disciple;
import dev.endlessheavens.own.Hall;
import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.own.OwnSects;
import dev.endlessheavens.own.Pupil;
import dev.endlessheavens.world.Gate;
import dev.endlessheavens.world.SpiritWorld;
import dev.endlessheavens.entity.PlayerDouble;
import dev.endlessheavens.entity.SkyDragon;
import dev.endlessheavens.cultivation.Soul;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.block.FormationBlock;
import dev.endlessheavens.block.FormationEntity;
import dev.endlessheavens.craft.Artisan;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Method;
import dev.endlessheavens.craft.Recipe;
import dev.endlessheavens.craft.Secret;
import dev.endlessheavens.craft.Workshop;
import dev.endlessheavens.craft.Minigame;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.TalismanItem;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.entity.Merchant;
import dev.endlessheavens.entity.SectMember;
import dev.endlessheavens.sect.Shop;
import dev.endlessheavens.sect.Trading;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Mission;
import dev.endlessheavens.sect.Rank;
import dev.endlessheavens.sect.Sect;
import dev.endlessheavens.sect.SectDialogues;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.sect.Standing;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import dev.endlessheavens.technique.Combat;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Run with: gradlew runGameTestServer */
@GameTestHolder(EndlessHeavens.MODID)
@PrefixGameTestTemplate(false)
public class ModTests {
    private static final String ARENA = "arena";

    /** Like GameTestHelper's mock player, except that one always claims to be in creative mode. */
    private static ServerPlayer player(GameTestHelper h, double x, double z) {
        var server = h.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-player"), false);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 pos = h.absoluteVec(new Vec3(x, 2, z));
        p.moveTo(pos.x, pos.y, pos.z, 0, 0); // yaw 0 looks towards +z
        p.setYHeadRot(0);
        p.setOnGround(true);
        CultivationLogic.get(p).setConstitution(null);
        return p;
    }

    private static void done(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    private static void near(GameTestHelper h, double actual, double expected, String what) {
        h.assertTrue(Math.abs(actual - expected) < 0.05, what + ": expected " + expected + " but was " + actual);
    }

    @GameTest(template = ARENA)
    public static void dataSurvivesSaving(GameTestHelper h) {
        Cultivation original = new Cultivation(1, 2, 77, 33);
        original.setRoot(SpiritRoot.ICE);
        original.setManual(Manual.STONE_BODY);
        original.setMeridian(Meridian.HEART, 2);
        original.foundations().add(Foundation.PERFECT);
        original.setBody(44);
        original.discover("biome/test");
        Cultivation c = Cultivation.load(original.save());
        h.assertTrue(c.save().equals(original.save()), "saving twice should give the same data");
        h.assertTrue(c.root() == SpiritRoot.ICE && c.manual() == Manual.STONE_BODY && c.meridian(Meridian.HEART) == 2
                && c.foundations().equals(List.of(Foundation.PERFECT)) && !c.discover("biome/test"), "details lost");
        h.assertTrue(c.realm() == Realm.QI_AWAKENING && c.stage() == 2, "realm or stage lost");
        near(h, c.qi(), 77, "qi");
        near(h, c.progress(), 33, "progress");

        RogueCultivator mob = h.spawnWithNoFreeWill(EndlessHeavens.ROGUE_CULTIVATOR.get(), new BlockPos(4, 2, 4));
        mob.setRealm(Realm.QI_TRANSFORMATION);
        mob.setHealth(60);
        CompoundTag tag = mob.saveWithoutId(new CompoundTag());
        RogueCultivator copy = new RogueCultivator(EndlessHeavens.ROGUE_CULTIVATOR.get(), h.getLevel());
        copy.load(tag);
        h.assertTrue(copy.getRealm() == Realm.QI_TRANSFORMATION, "enemy realm lost");
        near(h, copy.getHealth(), 60, "enemy health");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void higherRealmSuppressesDamage(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        RogueCultivator mob = h.spawnWithNoFreeWill(EndlessHeavens.ROGUE_CULTIVATOR.get(), new BlockPos(4, 2, 4));
        mob.setRealm(Realm.QI_TRANSFORMATION);
        mob.hurt(h.getLevel().damageSources().playerAttack(p), 16);
        near(h, mob.getHealth(), 110 - 1, "two realms above takes 1/16 damage");

        CultivationLogic.advance(p, Realm.QI_TRANSFORMATION, 0);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 2, 4));
        float before = p.getHealth();
        p.invulnerableTime = 0;
        for (int i = 0; i < 70; i++) p.tick(); // wear off spawn protection
        p.hurt(h.getLevel().damageSources().mobAttack(zombie), 16);
        h.assertTrue(p.getHealth() < before && before - p.getHealth() <= 1.05, "player above should barely be hurt, lost " + (before - p.getHealth()));
        done(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void meditationGivesQiAndBreaksOnDamage(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        Cultivation c = CultivationLogic.get(p);
        c.setQi(0);
        CultivationLogic.toggleMeditation(p);
        h.assertTrue(CultivationLogic.isMeditating(p), "should be sitting");
        h.onEachTick(() -> CultivationLogic.tick(p));
        h.runAfterDelay(105, () -> {
            h.assertTrue(CultivationLogic.isMeditating(p), "should still be sitting");
            h.assertTrue(c.qi() >= 15, "qi should rise, was " + c.qi());
            h.assertTrue(c.progress() >= 3, "progress should rise, was " + c.progress());
            p.hurt(h.getLevel().damageSources().generic(), 1);
            h.assertTrue(!CultivationLogic.isMeditating(p), "damage should end meditation");
            done(h, p);
        });
    }

    @GameTest(template = ARENA)
    public static void stagesAdvanceButRealmsNeedBreakthrough(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        Cultivation c = CultivationLogic.get(p);
        CultivationLogic.addProgress(p, 1000);
        h.assertTrue(c.stage() == 1 && c.progress() == 0, "should reach stage II");
        CultivationLogic.addProgress(p, 1000);
        CultivationLogic.addProgress(p, 1000);
        h.assertTrue(c.realm() == Realm.BODY_TEMPERING && c.stage() == 2 && c.isProgressFull(), "should wait at the bottleneck");
        h.assertTrue("need_body".equals(CultivationLogic.breakthroughProblem(c)), "needs body");
        c.setBody(50);
        h.assertTrue("need_insight".equals(CultivationLogic.breakthroughProblem(c)), "needs insight");
        c.setInsight(50);
        c.setQi(10);
        h.assertTrue("need_full_qi".equals(CultivationLogic.breakthroughProblem(c)), "needs qi");
        CultivationLogic.tryBreakthrough(p);
        h.assertTrue(!c.inTribulation(), "must not start without full qi");
        c.setQi(c.maxQi());
        h.assertTrue(CultivationLogic.breakthroughProblem(c) == null, "should be ready");
        done(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 300)
    public static void survivingTribulationAdvancesRealm(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        Cultivation c = atBottleneck(p);
        h.onEachTick(() -> CultivationLogic.tick(p));
        h.runAfterDelay(65, () -> { // after spawn protection
            CultivationLogic.tryBreakthrough(p);
            h.assertTrue(c.inTribulation(), "tribulation should start");
        });
        h.runAfterDelay(65 + 90, () -> h.assertTrue(p.getHealth() < p.getMaxHealth(), "lightning should hurt"));
        h.runAfterDelay(65 + 130, () -> {
            h.assertTrue(p.isAlive(), "should survive at full health");
            h.assertTrue(c.realm() == Realm.QI_AWAKENING && c.stage() == 0, "should enter Qi Awakening");
            h.assertTrue(p.getMaxHealth() > 30, "max health should grow, was " + p.getMaxHealth());
            h.assertTrue(c.foundations().size() == 1 && c.root() != SpiritRoot.NONE, "should get a foundation and a root");
            done(h, p);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 300)
    public static void dyingInTribulationCostsProgress(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        Cultivation c = atBottleneck(p);
        h.onEachTick(() -> CultivationLogic.tick(p));
        h.runAfterDelay(65, () -> {
            CultivationLogic.tryBreakthrough(p);
            p.setHealth(1);
        });
        h.runAfterDelay(65 + 60, () -> {
            h.assertTrue(!p.isAlive(), "should die");
            h.assertTrue(!c.inTribulation() && c.realm() == Realm.BODY_TEMPERING, "should stay in the first realm");
            near(h, c.progress(), c.requiredProgress() / 2, "progress");
            done(h, p);
        });
    }

    /** Sitting down must not be in the way of a breakthrough: neither the ground, nor the lightning, nor the end. */
    @GameTest(template = ARENA, timeoutTicks = 300)
    public static void breakthroughWhileMeditating(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        Cultivation c = atBottleneck(p);
        h.onEachTick(() -> CultivationLogic.tick(p));
        h.runAfterDelay(65, () -> {
            CultivationLogic.toggleMeditation(p);
            p.rideTick(); // moves the player onto the seat, which is lower than the ground
            CultivationLogic.tryBreakthrough(p);
            h.assertTrue(c.inTribulation(), "it does not begin at " + h.relativeVec(p.position()));
            h.assertTrue(CultivationLogic.isMeditating(p), "had to stand up");
        });
        h.runAfterDelay(65 + 90, () -> h.assertTrue(p.getHealth() < p.getMaxHealth() && CultivationLogic.isMeditating(p), "the lightning breaks the meditation"));
        h.runAfterDelay(65 + 130, () -> {
            h.assertTrue(c.realm() == Realm.QI_AWAKENING && CultivationLogic.isMeditating(p), "should sit in the next realm, is in " + c.realm());
            for (int i = 0; i < 25; i++) p.tick(); // the blow before still protects
            p.invulnerableTime = 0;
            p.hurt(h.getLevel().damageSources().generic(), 1);
            h.assertTrue(!CultivationLogic.isMeditating(p), "other harm still breaks it");
            done(h, p);
        });
    }

    private static Cultivation atBottleneck(ServerPlayer p) {
        CultivationLogic.advance(p, Realm.BODY_TEMPERING, 2);
        Cultivation c = CultivationLogic.get(p);
        c.setBody(c.trainingCap());
        c.setInsight(c.trainingCap());
        CultivationLogic.applyBonuses(p);
        p.setHealth(p.getMaxHealth());
        c.setProgress(c.requiredProgress());
        return c;
    }

    @GameTest(template = ARENA)
    public static void qiPalmHitsInFrontOnly(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 3.5);
        Cultivation c = CultivationLogic.get(p);
        c.setQi(Technique.QI_PALM.cost + 10);
        Zombie front = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 6));
        Zombie behind = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 1));
        Techniques.use(p, 0);
        h.assertTrue(front.getHealth() < front.getMaxHealth(), "zombie in front should be hit");
        h.assertTrue(behind.getHealth() == behind.getMaxHealth(), "zombie behind should not be hit");
        near(h, c.qi(), 10, "qi after use");
        c.setCooldown(Technique.QI_PALM, 0);
        Techniques.use(p, 0);
        near(h, c.qi(), 10, "qi must not go below the cost");
        done(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void enemyAttacksAndItsAuraSlows(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 6.5);
        RogueCultivator mob = h.spawn(EndlessHeavens.ROGUE_CULTIVATOR.get(), new BlockPos(4, 2, 3));
        mob.setRealm(Realm.QI_AWAKENING);
        boolean[] charged = {false};
        h.onEachTick(() -> {
            if (p.isAlive()) mob.setTarget(p);
            charged[0] |= mob.isCharging();
        });
        h.succeedWhen(() -> {
            h.assertTrue(charged[0], "enemy should charge its palm");
            h.assertTrue(p.getHealth() < p.getMaxHealth(), "enemy should hurt the player");
            h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "aura should slow the player");
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    @GameTest(template = ARENA)
    public static void enemySpawnsInOverworldBiomes(GameTestHelper h) {
        var plains = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        h.assertTrue(plains.getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream()
                .anyMatch(s -> s.type == EndlessHeavens.ROGUE_CULTIVATOR.get()), "missing from plains spawns");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void oldSavesStillLoad(GameTestHelper h) {
        CompoundTag old = new CompoundTag(); // exactly what version 0.1 wrote
        old.putInt("realm", 2);
        old.putInt("stage", 1);
        old.putFloat("qi", 120);
        old.putFloat("progress", 99);
        Cultivation c = Cultivation.load(old);
        h.assertTrue(c.realm() == Realm.QI_TRANSFORMATION && c.stage() == 1 && c.foundations().size() == 2, "0.1 character damaged");
        near(h, c.qi(), 120 * Realm.QI_TRANSFORMATION.worth(), "qi"); // the same share of a larger amount
        near(h, c.progress(), 99, "progress");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void meridiansCostQiAndGiveTheChosenEffect(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        Cultivation c = CultivationLogic.get(p);
        CultivationLogic.openMeridian(p, Meridian.HEART, 1);
        h.assertTrue(c.openMeridians() == 0, "locked in the first realm");
        CultivationLogic.advance(p, Realm.QI_AWAKENING, 2);
        c.setRoot(SpiritRoot.FIRE);
        c.setInsight(200);
        CultivationLogic.applyBonuses(p);
        float health = p.getMaxHealth(), qi = c.qi();
        CultivationLogic.openMeridian(p, Meridian.HEART, 1);
        h.assertTrue(c.openMeridians() == 0 && c.qi() == qi, "the ritual decides, not the button");
        dev.endlessheavens.craft.Minigame.finish(p, -1, 0);
        h.assertTrue(c.qi() == qi && c.deviation() == 0, "leaving before the start costs nothing");
        CultivationLogic.meridianOpened(p, Meridian.HEART, 1, 20, 50);
        h.assertTrue(c.meridian(Meridian.HEART) == 0 && c.qi() < qi && c.deviation() > 10 && p.getHealth() < p.getMaxHealth(), "a failed ritual hurts");
        c.setQi(c.maxQi());
        CultivationLogic.meridianOpened(p, Meridian.HEART, 1, 90, 0);
        h.assertTrue(c.meridian(Meridian.HEART) == 1 && p.getMaxHealth() > health, "heart meridian should add health");
        CultivationLogic.meridianOpened(p, Meridian.HEART, 2, 90, 0);
        h.assertTrue(c.meridian(Meridian.HEART) == 1, "the choice is permanent");
        for (Meridian m : Meridian.ALL) {
            c.setQi(c.maxQi());
            CultivationLogic.meridianOpened(p, m, 2, 70, 0);
        }
        h.assertTrue(c.openMeridians() == 12, "all twelve should be reachable within the realm, got " + c.openMeridians());
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void riskGrowsWithWhatIsMissing(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        Cultivation c = atBottleneck(p);
        h.assertTrue(CultivationLogic.breakthroughRisk(c) == 0, "well prepared, but risk " + CultivationLogic.breakthroughRisk(c));
        c.setBody(0);
        c.setInsight(0);
        c.setProgress(c.requiredProgress() * 0.7F);
        int risk = CultivationLogic.breakthroughRisk(c);
        h.assertTrue(CultivationLogic.riskLevel(risk) == 3 && CultivationLogic.breakthroughBarrier(c) == null, "unprepared should be madness, but possible: " + risk);
        CultivationLogic.tryBreakthrough(p);
        h.assertTrue(!c.inTribulation(), "the first press only warns");
        CultivationLogic.tryBreakthrough(p);
        h.assertTrue(c.inTribulation(), "the second press means it");
        CultivationLogic.failTribulation(p);
        h.assertTrue(c.progress() < c.requiredProgress() * 0.3F && c.deviation() > 15, "failing like that costs more");
        c.setProgress(c.requiredProgress() * 0.4F);
        h.assertTrue("not_ready".equals(CultivationLogic.breakthroughBarrier(c)), "too early even for madness");
        CultivationLogic.advance(p, Realm.QI_AWAKENING, 2);
        int before = CultivationLogic.meridianRisk(c);
        c.setBody(c.trainingCap());
        c.setInsight(c.trainingCap());
        c.setDeviation(0);
        h.assertTrue(before > 55 && CultivationLogic.meridianRisk(c) == 0, "insight should make meridians safe, was " + before);
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void higherRealmsCarryOldTechniques(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        Cultivation c = CultivationLogic.get(p);
        Technique t = Technique.QI_PALM;
        float cost = c.qiCost(t), damage = Techniques.playerDamage(c, t);
        c.addMastery(t, 200);
        h.assertTrue(c.qiCost(t) < cost && Techniques.playerDamage(c, t) > 1.5F * damage && c.form(t) == Technique.MAX_MASTERY, "practice should help");
        Cultivation high = new Cultivation(3, 0, 100, 0);
        h.assertTrue(high.qiCost(t) > cost && high.qiCost(t) / high.maxQi() < 0.3F * cost / c.maxQi() && high.form(t) == Technique.MAX_MASTERY - 1 && high.realmFactor(t) > 1.3, "power alone should help, but not to the last form");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void sealsCanBeSolved(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        CultivationLogic.advance(p, Realm.GOLDEN_CORE, 0);
        Cultivation c = CultivationLogic.get(p);
        for (int tier = 1; tier <= 5; tier++) {
            boolean[] broken = {false};
            dev.endlessheavens.seal.Unsealing.start(p, p.blockPosition(), tier, net.minecraft.network.chat.Component.empty(), q -> broken[0] = true);
            var rings = dev.endlessheavens.seal.Unsealing.rings(p);
            h.assertTrue(rings.turnsLeft() >= 3 && !rings.isOpen(), "tier " + tier + " should need some work, needs " + rings.turnsLeft());
            for (int i = rings.turnsLeft(); i > 0; i--) {
                c.setQi(c.maxQi());
                int turn = rings.bestTurn();
                dev.endlessheavens.seal.Unsealing.act(p, turn / 2, turn % 2 == 1 ? 1 : -1);
            }
            h.assertTrue(broken[0], "the hints should lead to the solution, tier " + tier);
        }
        p.setHealth(p.getMaxHealth());
        dev.endlessheavens.seal.Unsealing.start(p, p.blockPosition(), 3, net.minecraft.network.chat.Component.empty(), q -> { });
        for (int i = 0; i < 40; i++) {
            c.setQi(c.maxQi());
            dev.endlessheavens.seal.Unsealing.act(p, 0, i % 2 == 0 ? 1 : -1);
        }
        h.assertTrue(p.isAlive() && p.getHealth() < p.getMaxHealth(), "a seal strikes back, but does not kill");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void foundationDependsOnPreparation(GameTestHelper h) {
        Cultivation c = new Cultivation(0, 2, 100, 0);
        c.setBody(50);
        c.setInsight(50);
        h.assertTrue(Foundation.fromScore(CultivationLogic.foundationScore(c, 0.95)) == Foundation.FLAWED, "bare minimum should be flawed");
        c.setBody(100);
        c.setInsight(100);
        h.assertTrue(Foundation.fromScore(CultivationLogic.foundationScore(c, 0.3)) == Foundation.HEAVENLY, "full preparation should be heavenly");
        c.setDeviation(90);
        h.assertTrue(Foundation.fromScore(CultivationLogic.foundationScore(c, 0.3)).ordinal() < Foundation.HEAVENLY.ordinal(), "deviation should hurt");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void deviationCausesBacklash(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        for (int i = 0; i < 70; i++) p.tick();
        Cultivation c = CultivationLogic.get(p);
        c.setProgress(40);
        CultivationLogic.addDeviation(p, 100);
        h.assertTrue(c.deviation() <= 50.1 && c.qi() == 0 && c.progress() < 30 && p.getHealth() < p.getMaxHealth(), "backlash should hurt");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void spiritVeinsAreRicher(GameTestHelper h) {
        var origin = h.absolutePos(BlockPos.ZERO);
        var vein = QiDensity.nearestVein(h.getLevel(), origin);
        float at = QiDensity.at(h.getLevel(), new BlockPos(vein.x(), 64, vein.z()));
        float away = Float.MAX_VALUE; // the poorest spot nearby, because veins can lie close together
        for (int d = 40; d <= 200; d += 20) away = Math.min(away, QiDensity.at(h.getLevel(), new BlockPos(vein.x() + d, 64, vein.z())));
        h.assertTrue(at > away + 1, "vein " + at + " should beat " + away);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void manualsChangeTheirReader(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        Cultivation c = CultivationLogic.get(p);
        h.assertTrue(CultivationLogic.learnManual(p, Manual.STONE_BODY) && !CultivationLogic.learnManual(p, Manual.STONE_BODY), "learn once");
        h.assertTrue(p.getMaxHealth() > 20 && c.stat(Stat.BODY_GAIN) == 1.0, "bonuses missing");
        c.setProgress(40);
        CultivationLogic.learnManual(p, Manual.BLAZING_SUN);
        near(h, c.progress(), 20, "switching costs progress");
        done(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 160)
    public static void everyAttackTechniqueHurts(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        CultivationLogic.advance(p, Realm.QI_AWAKENING, 0);
        Cultivation c = CultivationLogic.get(p);
        c.setRoot(SpiritRoot.METAL);
        Technique[] attacks = {Technique.QI_PALM, Technique.SWORD_WAVE, Technique.DRAGON_UPPERCUT, Technique.NEEDLE_RAIN, Technique.PETAL_BLADES, Technique.LIONS_ROAR};
        Zombie[] zombie = new Zombie[1];
        for (int i = 0; i < attacks.length; i++) {
            Technique t = attacks[i];
            h.runAfterDelay(1 + i * 22, () -> {
                Vec3 pos = h.absoluteVec(new Vec3(4.5, 2, 2.5));
                p.moveTo(pos.x, pos.y, pos.z, 0, 0);
                p.setYHeadRot(0);
                zombie[0] = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 5));
                zombie[0].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(79); // below the limit for a higher realm
                zombie[0].setHealth(79);
                c.learn(t);
                if (c.slot(0) != t) c.assign(0, t);
                c.setQi(c.maxQi());
                c.setCooldown(t, 0);
                Techniques.use(p, 0);
                h.assertTrue(c.cooldown(t) > 0 && c.qi() < c.maxQi(), t + " should cost qi and time");
            });
            h.runAfterDelay(20 + i * 22, () -> {
                h.assertTrue(zombie[0].getHealth() < 79, t + " should hurt");
                h.assertTrue(c.mastery(t) > 0, t + " should gain mastery");
                zombie[0].discard();
            });
        }
        h.runAfterDelay(140, () -> done(h, p));
    }

    @GameTest(template = ARENA)
    public static void parryGuardAndDodge(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 3.5);
        for (int i = 0; i < 70; i++) p.tick();
        Cultivation c = CultivationLogic.get(p);
        c.setQi(100);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 5));
        var hit = h.getLevel().damageSources().mobAttack(zombie);
        Combat.setGuard(p, true);
        p.hurt(hit, 6);
        near(h, p.getHealth(), 20, "a perfect parry takes no damage");
        h.runAfterDelay(15, () -> {
            p.setHealth(20);
            p.invulnerableTime = 0;
            c.setQi(100);
            p.hurt(hit, 6);
            h.assertTrue(p.getHealth() < 20 && p.getHealth() > 16 && c.qi() < 100, "a late guard takes part of it, health " + p.getHealth());
            Combat.setGuard(p, false);
            p.setHealth(20);
            p.invulnerableTime = 0;
            c.learn(Technique.FLASH_STEP);
            Techniques.use(p, Technique.MOVEMENT_SLOT);
            p.hurt(hit, 6);
            near(h, p.getHealth(), 20, "flash step avoids the hit");
            done(h, p);
        });
    }

    @GameTest(template = ARENA)
    public static void techniquesAreLearnedAndAssigned(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 3.5);
        Cultivation c = CultivationLogic.get(p);
        h.assertTrue(!Techniques.learn(p, Technique.LIONS_ROAR), "needs the second realm");
        CultivationLogic.advance(p, Realm.BODY_TEMPERING, 1);
        h.assertTrue(c.slot(Technique.MOVEMENT_SLOT) == Technique.FLASH_STEP, "stage II teaches flash step");
        h.assertTrue(Techniques.learn(p, Technique.SWORD_WAVE) && !Techniques.learn(p, Technique.SWORD_WAVE), "learn once");
        c.learn(Technique.QI_PALM);
        h.assertTrue(c.slot(2) == null, "a known technique must not fill a second slot");
        c.assign(0, Technique.SWORD_WAVE);
        h.assertTrue(c.slot(0) == Technique.SWORD_WAVE && c.slot(1) == Technique.QI_PALM, "slots should trade places");
        c.assign(0, Technique.FLASH_STEP);
        h.assertTrue(c.slot(0) == Technique.SWORD_WAVE, "movement skills have their own slot");
        c.addMastery(Technique.SWORD_WAVE, 321);
        Cultivation copy = Cultivation.load(c.save());
        h.assertTrue(copy.slot(1) == Technique.QI_PALM && Technique.masteryLevel(copy.mastery(Technique.SWORD_WAVE)) == 3, "techniques must survive saving");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void scrollsAreStudied(GameTestHelper h) throws java.io.IOException {
        ServerPlayer p = player(h, 4.5, 3.5);
        Cultivation c = CultivationLogic.get(p);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        p.setItemInHand(hand, new ItemStack(net.minecraft.world.item.Items.STICK));
        dev.endlessheavens.item.ScrollItem.study(p, hand);
        h.assertTrue(p.getItemInHand(hand).getCount() == 1, "a stick teaches nothing");
        p.setItemInHand(hand, ModItems.scroll(Technique.LIONS_ROAR));
        dev.endlessheavens.item.ScrollItem.study(p, hand);
        h.assertTrue(!c.knows(Technique.LIONS_ROAR) && p.getItemInHand(hand).getCount() == 1, "the scroll must stay when the realm is too low");
        p.setItemInHand(hand, ModItems.scroll(Technique.SWORD_WAVE));
        dev.endlessheavens.item.ScrollItem.study(p, hand);
        h.assertTrue(c.knows(Technique.SWORD_WAVE) && p.getItemInHand(hand).isEmpty(), "the scroll should teach and be used up");
        // The pictures are chosen by number, so tools/sigils.py has to know the same order.
        String[] items = {"technique_scroll", "cultivation_manual"}, kinds = {"scroll_", "manual_"};
        net.minecraft.util.StringRepresentable[][] all = {Technique.values(), Manual.values()};
        for (int i = 0; i < 2; i++) try (var in = new java.io.InputStreamReader(ModTests.class.getResourceAsStream("/assets/endlessheavens/models/item/" + items[i] + ".json"))) {
            var list = com.google.gson.JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("overrides");
            h.assertTrue(list.size() == all[i].length, items[i] + " has " + list.size() + " pictures");
            for (int k = 0; k < all[i].length; k++) h.assertTrue(list.get(k).getAsJsonObject().get("model").getAsString().endsWith(kinds[i] + all[i][k].getSerializedName()), "wrong picture for " + all[i][k]);
        }
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void lightBodyIgnoresFalls(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 3.5);
        for (int i = 0; i < 70; i++) p.tick();
        p.setHealth(20);
        p.causeFallDamage(8, 1, h.getLevel().damageSources().fall());
        h.assertTrue(p.getHealth() < 20, "beginners take fall damage");
        CultivationLogic.advance(p, Realm.QI_TRANSFORMATION, 0);
        p.invulnerableTime = 0;
        p.causeFallDamage(30, 1, h.getLevel().damageSources().fall());
        near(h, p.getHealth(), p.getMaxHealth(), "light body takes none");
        done(h, p);
    }

    // --- 0.4: the Jianghu ---

    @GameTest(template = ARENA)
    public static void buildingsUseRealBlocks(GameTestHelper h) throws Exception {
        var resources = h.getLevel().getServer().getResourceManager().listResources("structure", id -> id.getNamespace().equals(EndlessHeavens.MODID) && id.getPath().endsWith(".nbt"));
        h.assertTrue(resources.size() >= 6, "buildings missing, found " + resources.size());
        for (var entry : resources.entrySet()) {
            CompoundTag tag;
            try (var in = entry.getValue().open()) { tag = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap()); }
            for (var t : tag.getList("palette", 10)) {
                CompoundTag state = (CompoundTag) t;
                ResourceLocation id = ResourceLocation.parse(state.getString("Name"));
                h.assertTrue(BuiltInRegistries.BLOCK.containsKey(id), entry.getKey() + " uses the unknown block " + id);
                var definition = BuiltInRegistries.BLOCK.get(id).getStateDefinition();
                CompoundTag props = state.getCompound("Properties");
                for (String key : props.getAllKeys()) {
                    var property = definition.getProperty(key);
                    h.assertTrue(property != null && property.getValue(props.getString(key)).isPresent(), entry.getKey() + ": " + id + " has no " + key + "=" + props.getString(key));
                }
            }
            for (var t : tag.getList("entities", 10)) {
                String id = ((CompoundTag) t).getCompound("nbt").getString("id");
                h.assertTrue(EntityType.byString(id).isPresent(), entry.getKey() + " uses the unknown creature " + id);
            }
            for (var t : tag.getList("blocks", 10)) {
                String loot = ((CompoundTag) t).getCompound("nbt").getString("LootTable");
                if (!loot.isEmpty()) h.assertTrue(lootTable(h, loot) != LootTable.EMPTY, entry.getKey() + " uses the unknown loot " + loot);
            }
        }
        h.succeed();
    }

    /** Every settlement has a plan, and every tile of the plan is there and as large as the plan says. */
    @GameTest(template = ARENA)
    public static void settlementsAreComplete(GameTestHelper h) {
        var structures = h.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        int people = 0, sites = 0;
        for (var e : structures.entrySet()) {
            if (!(e.getValue() instanceof dev.endlessheavens.world.SiteStructure s)) continue;
            sites++;
            var site = dev.endlessheavens.world.Site.get(s.site());
            int starts = s.starts(); // the game looks 8 chunks far from every start
            h.assertTrue(starts == 0 ? site.width() <= 256 && site.depth() <= 256 : site.width() / 2 <= starts * 16 + 120 && starts <= 9, s.site() + " is too large for the game");
            for (int i = 0; i < site.tileCount(); i++) {
                var template = h.getLevel().getServer().getStructureManager().get(EndlessHeavens.id("site/" + s.site() + "/" + site.tile(i)));
                h.assertTrue(template.isPresent() && template.get().getSize().getX() > 0, s.site() + " lacks the tile " + site.tile(i));
            }
        }
        h.assertTrue(sites == 35, "expected 35 settlements, found " + sites);
        h.succeed();
    }

    /** All starts of a giant city must agree on its middle, and every legend must have its texts. */
    @GameTest(template = ARENA)
    public static void giantsStandTogether(GameTestHelper h) {
        var grid = new dev.endlessheavens.world.SpreadPlacement.Grid(84, 44, 12345, 7);
        int giants = 0;
        for (int x = -250; x < 250; x++) for (int z = -250; z < 250; z++) {
            var middle = grid.middle(99, x, z);
            if (middle == null || middle.x != x || middle.z != z) continue;
            giants++;
            for (int i = -7; i <= 7; i += 7) for (int k = -7; k <= 7; k += 7) h.assertTrue(middle.equals(grid.middle(99, x + i, z + k)), "a start has lost its middle");
            h.assertTrue(grid.middle(99, x + 1, z) == null, "too many starts");
        }
        h.assertTrue(giants > 20 && giants < 60, "giants: " + giants);
        var texts = net.minecraft.locale.Language.getInstance();
        java.util.Set<String> names = new java.util.HashSet<>();
        for (int i = 0; i < 600; i++) {
            var town = new dev.endlessheavens.world.Settlement(i % 2 == 0 ? "town" : "city", i % 3 == 0, 7, i * 400, i * -272);
            names.add(town.name().getString());
            h.assertTrue(town.history().size() == 3 && town.equals(new dev.endlessheavens.world.Settlement(town.kind(), town.above(), 7, town.x(), town.z())), "history");
            for (Component c : town.history()) h.assertTrue(texts.has(((net.minecraft.network.chat.contents.TranslatableContents) c.getContents()).getKey()), "missing text " + c);
            for (String key : town.key().split("\\|")) h.assertTrue(texts.has(key), "missing name " + key);
            h.assertTrue(texts.has(((net.minecraft.network.chat.contents.TranslatableContents) town.kindName().getContents()).getKey()), "missing kind");
        }
        h.assertTrue(texts.has("guide.endlessheavens.72.text") && !texts.has("guide.endlessheavens.73.text"), "the guide has another number of pages than its screen");
        h.assertTrue(names.size() > 230, "only " + names.size() + " different names");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void livesBeginDifferently(GameTestHelper h) {
        var texts = net.minecraft.locale.Language.getInstance();
        for (dev.endlessheavens.cultivation.Birth b : dev.endlessheavens.cultivation.Birth.values()) {
            for (String part : new String[] {"", ".family", ".story", ".talk.0", ".talk.1", ".advice"}) h.assertTrue(texts.has("birth.endlessheavens." + b.id() + part), "missing text " + b.id() + part);
            ServerPlayer p = player(h, 4.5, 4.5);
            Cultivation c = CultivationLogic.get(p);
            h.assertTrue(c.isUnborn(), "new characters should be asked");
            dev.endlessheavens.cultivation.Births.begin(p, b.ordinal());
            h.assertTrue(c.birth() == b && c.realm() == b.realm && c.stage() == b.stage, b + " has the wrong realm " + c.realm());
            h.assertTrue(dev.endlessheavens.item.Purse.count(p) >= (int) (b.stones * 0.6) && dev.endlessheavens.item.Purse.count(p) <= Math.ceil(b.stones * 1.4), b + " has the wrong purse");
            for (ItemStack s : b.goods()) h.assertTrue(p.getInventory().countItem(s.getItem()) == s.getCount(), b + " lacks " + s);
            dev.endlessheavens.cultivation.Births.begin(p, 0);
            h.assertTrue(c.birth() == b, "nobody is born twice");
            h.assertTrue(Cultivation.load(c.save()).birth() == b, "the birth is lost when saving");
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void guardsProtectCitizens(GameTestHelper h) {
        var citizen = h.spawn(EndlessHeavens.CITIZEN.get(), 2, 2, 2);
        var guard = h.spawn(EndlessHeavens.CITIZEN.get(), 5, 2, 5);
        guard.setKind(dev.endlessheavens.entity.Citizen.Kind.GUARD);
        var player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        citizen.hurt(h.getLevel().damageSources().playerAttack(player), 1);
        h.assertTrue(guard.getTarget() == player, "the guard looks away");
        h.assertTrue(citizen.getTarget() == null, "citizens do not fight");
        CompoundTag tag = new CompoundTag();
        guard.addAdditionalSaveData(tag);
        citizen.readAdditionalSaveData(tag);
        h.assertTrue(citizen.getKind() == dev.endlessheavens.entity.Citizen.Kind.GUARD, "the kind is lost when saving");
        h.succeed();
    }

    private static LootTable lootTable(GameTestHelper h, String id) {
        return h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(id)));
    }

    @GameTest(template = ARENA)
    public static void chestsHoldLoot(GameTestHelper h) {
        boolean scroll = false;
        for (String name : new String[] {"shrine", "town", "smith", "herbalist", "auction", "bandit", "tomb", "battlefield", "sect_library"}) {
            LootTable table = lootTable(h, "endlessheavens:chests/" + name);
            int items = 0;
            for (int i = 0; i < 60; i++) {
                var params = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, h.absoluteVec(Vec3.ZERO)).create(LootContextParamSets.CHEST);
                for (ItemStack stack : table.getRandomItems(params)) {
                    items++;
                    if (stack.is(ModItems.TECHNIQUE_SCROLL.get())) {
                        h.assertTrue(stack.has(ModItems.TECHNIQUE.get()), name + ": a scroll without a technique");
                        scroll = true;
                    }
                    if (stack.is(ModItems.CULTIVATION_MANUAL.get())) h.assertTrue(stack.has(ModItems.MANUAL.get()), name + ": an empty manual");
                }
            }
            h.assertTrue(items >= 60, name + " is nearly empty: " + items);
        }
        h.assertTrue(scroll, "no scroll in any chest");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void worldTypeIsComplete(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        var preset = access.registryOrThrow(Registries.WORLD_PRESET).get(EndlessHeavens.id("jianghu"));
        h.assertTrue(preset != null, "world type missing");
        var biomes = preset.createWorldDimensions().overworld().getBiomeSource().possibleBiomes();
        h.assertTrue(biomes.size() == 6, "expected 6 regions, found " + biomes.size());
        for (var biome : biomes) h.assertTrue(biome.is(BiomeTags.IS_OVERWORLD), biome.getRegisteredName() + " should count as overworld");
        h.assertTrue(access.registryOrThrow(Registries.STRUCTURE).holders().filter(s -> s.key().location().getNamespace().equals(EndlessHeavens.MODID)).count() >= 5, "buildings missing");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void beastsGrowWithTheirRealm(GameTestHelper h) {
        for (SpiritBeast.Kind kind : SpiritBeast.Kind.values()) {
            SpiritBeast beast = h.spawnWithNoFreeWill(EndlessHeavens.BEASTS.get(kind).get(), new BlockPos(4, 2, 4));
            h.assertTrue(beast.kind() == kind, "wrong kind");
            beast.setRealm(Realm.BODY_TEMPERING);
            float weak = beast.getMaxHealth();
            beast.setRealm(Realm.QI_TRANSFORMATION);
            h.assertTrue(beast.getMaxHealth() > weak * 4 && beast.getHealth() == beast.getMaxHealth(), kind + " should grow stronger");
            h.assertTrue(Realm.of(beast) == Realm.QI_TRANSFORMATION, "realm not seen");
            beast.discard();
        }
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void qilinBlessesOnce(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        SpiritBeast qilin = h.spawnWithNoFreeWill(EndlessHeavens.BEASTS.get(SpiritBeast.Kind.QILIN).get(), new BlockPos(4, 2, 4));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBlocks.HERBS.getFirst().get(), 3));
        Cultivation c = CultivationLogic.get(p);
        c.setDeviation(50);
        qilin.interact(p, InteractionHand.MAIN_HAND);
        float insight = c.insight();
        h.assertTrue(insight >= 30 && c.deviation() == 0, "blessing missing, insight " + insight);
        qilin.interact(p, InteractionHand.MAIN_HAND);
        near(h, c.insight(), insight, "second blessing");
        near(h, p.getMainHandItem().getCount(), 1, "herbs left");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void spiritStonesGiveQi(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        Cultivation c = CultivationLogic.get(p);
        c.setQi(0);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SPIRIT_STONE.get(), 2));
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        near(h, c.qi(), 80, "qi");
        near(h, p.getMainHandItem().getCount(), 1, "stones left");
        c.setQi(c.maxQi());
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        near(h, p.getMainHandItem().getCount(), 1, "a full player should not waste stones");
        done(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void boarChargesAndHits(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 1.5);
        for (int i = 0; i < 70; i++) p.tick(); // wear off spawn protection
        SpiritBeast boar = h.spawn(EndlessHeavens.BEASTS.get(SpiritBeast.Kind.IRONBACK_BOAR).get(), new BlockPos(4, 2, 7));
        boar.setRealm(Realm.BODY_TEMPERING);
        boar.setTarget(p);
        float before = p.getHealth();
        h.succeedWhen(() -> {
            h.assertTrue(p.getHealth() < before, "not hit yet");
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    // --- 0.5: sects ---

    private static SectMember member(GameTestHelper h, Sect sect, SectMember.Role role, int x, int z) {
        SectMember m = h.spawn(EndlessHeavens.SECT_MEMBER.get(), new BlockPos(x, 2, z));
        m.setup(sect, role);
        return m;
    }

    /** Picks the answer with this language key. */
    private static void answer(GameTestHelper h, ServerPlayer p, String key) {
        var options = Dialogue.options(p);
        for (int i = 0; i < options.size(); i++) {
            if (options.get(i).text().getContents() instanceof TranslatableContents t && t.getKey().equals("dialogue.endlessheavens." + key)) {
                h.assertTrue(options.get(i).enabled(), "the answer " + key + " is disabled");
                Dialogue.choose(p, i);
                return;
            }
        }
        h.fail("no answer " + key + " among " + options.size());
    }

    private static SectMember rival(GameTestHelper h, ServerPlayer p) {
        var duel = SectLogic.get(p).duel;
        h.assertTrue(duel != null, "no duel running");
        return (SectMember) h.getLevel().getEntity(duel.opponent());
    }

    @GameTest(template = ARENA)
    public static void swordTrialLeadsIntoTheSect(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        SectMember elder = member(h, Sect.AZURE_CLOUD, SectMember.Role.ELDER, 4, 4);
        SectDialogues.talk(p, elder);
        answer(h, p, "option.join");
        answer(h, p, "option.accept_trial");
        SectMember rival = rival(h, p);
        rival.setHealth(6);
        rival.hurt(h.getLevel().damageSources().playerAttack(p), 100);
        h.assertTrue(rival.isAlive() && !rival.isInDuel(), "the duel should end without a death");
        var s = SectLogic.get(p);
        h.assertTrue(s.sect == Sect.AZURE_CLOUD && s.rank == Rank.SERVANT, "should have joined");
        h.assertTrue(s.reputation(Sect.AZURE_CLOUD) > 0 && s.reputation(Sect.CRIMSON_MOON) < 0, "reputation should change");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void losingADuelDoesNotKill(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        for (int i = 0; i < 70; i++) p.tick();
        SectMember host = member(h, Sect.AZURE_CLOUD, SectMember.Role.DISCIPLE, 4, 4);
        SectLogic.startDuel(p, host, Standing.Stake.TRIAL, 0);
        p.hurt(h.getLevel().damageSources().mobAttack(rival(h, p)), 500);
        h.assertTrue(p.isAlive() && SectLogic.get(p).duel == null && SectLogic.get(p).sect == null, "should have lost, but be alive");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void missionsAndRanks(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        SectMember elder = member(h, Sect.THOUSAND_SHADOWS, SectMember.Role.ELDER, 4, 4);
        SectLogic.join(p, Sect.THOUSAND_SHADOWS);
        var s = SectLogic.get(p);
        h.assertTrue(SectLogic.offers(p).size() == 3, "three missions on offer");
        SectLogic.accept(p, new Mission(Mission.Type.GATHER, ModBlocks.HERBS.getFirst().getId().toString(), 4, 45, false));
        p.getInventory().add(new ItemStack(ModBlocks.HERBS.getFirst().get(), 6));
        SectDialogues.talk(p, elder);
        answer(h, p, "option.turn_in");
        h.assertTrue(s.mission == null && s.contribution == 45 && p.getInventory().countItem(ModBlocks.HERBS.getFirst().asItem()) == 2, "reward or herbs wrong");
        answer(h, p, "option.promotion");
        h.assertTrue(s.rank == Rank.OUTER, "should be an outer disciple");
        SectDialogues.talk(p, elder);
        answer(h, p, "option.library");
        Shop.buy(p, 0, 1);
        h.assertTrue(s.contribution == 15 && p.getInventory().countItem(ModItems.TECHNIQUE_SCROLL.get()) == 1, "scroll not bought");

        SectLogic.accept(p, new Mission(Mission.Type.ROGUES, "", 1, 20, false));
        RogueCultivator rogue = h.spawnWithNoFreeWill(EndlessHeavens.ROGUE_CULTIVATOR.get(), new BlockPos(2, 2, 2));
        rogue.setHealth(1);
        rogue.hurt(h.getLevel().damageSources().playerAttack(p), 50);
        h.assertTrue(s.mission.isDone(), "the kill should count");

        Cultivation copy = Cultivation.load(CultivationLogic.get(p).save());
        h.assertTrue(copy.standing.sect == Sect.THOUSAND_SHADOWS && copy.standing.rank == Rank.OUTER && copy.standing.mission.isDone()
                && copy.standing.save().equals(s.save()), "sect data lost when saving");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void eldersCannotBeKilledAndRemember(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        SectMember elder = member(h, Sect.CRIMSON_MOON, SectMember.Role.ELDER, 4, 4);
        elder.setHome(elder.blockPosition());
        SectLogic.join(p, Sect.CRIMSON_MOON);
        elder.setNoAi(true);
        elder.setHealth(1);
        elder.hurt(h.getLevel().damageSources().playerAttack(p), 100);
        h.assertTrue(elder.isAlive() && elder.getHealth() == elder.getMaxHealth(), "the elder should retreat");
        var s = SectLogic.get(p);
        h.assertTrue(s.sect == null && s.reputation(Sect.CRIMSON_MOON) < 0, "the player should be cast out");
        done(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 400)
    public static void bloodTrialComesInWaves(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        SectLogic.startTrial(p, member(h, Sect.CRIMSON_MOON, SectMember.Role.ELDER, 4, 6));
        h.onEachTick(() -> { // the player wins every wave at once
            if (SectLogic.get(p).endurance != null) SectLogic.get(p).endurance.enemies.forEach(id -> {
                if (h.getLevel().getEntity(id) != null) h.getLevel().getEntity(id).discard();
            });
            p.setHealth(p.getMaxHealth());
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
        });
        h.succeedWhen(() -> {
            h.assertTrue(SectLogic.get(p).sect == Sect.CRIMSON_MOON, "not accepted yet, " + (SectLogic.get(p).endurance == null ? "trial is over" : "wave " + SectLogic.get(p).endurance.wave) + " tick " + p.tickCount + " alive " + p.isAlive());
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    @GameTest(template = ARENA)
    public static void sectTechniquesWork(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        CultivationLogic.advance(p, Realm.QI_AWAKENING, 0);
        Cultivation c = CultivationLogic.get(p);
        for (Technique t : new Technique[] {Technique.BLOOD_PALM, Technique.SHADOW_STEP}) {
            Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 5));
            zombie.moveTo(zombie.getX(), zombie.getY(), zombie.getZ(), 180, 0); // facing the player
            zombie.setYHeadRot(180);
            c.learn(t);
            c.assign(0, t);
            c.setQi(c.maxQi());
            p.setHealth(5);
            Techniques.use(p, 0);
            h.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), t + " did nothing");
            if (t == Technique.BLOOD_PALM) h.assertTrue(p.getHealth() > 5, "blood palm should heal");
            else h.assertTrue(p.getZ() > zombie.getZ(), "should stand behind the target");
            zombie.discard();
        }
        done(h, p);
    }

    // --- 0.6: crafting and trade ---

    @GameTest(template = ARENA)
    public static void refiningAPill(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        BlockPos at = new BlockPos(4, 2, 4);
        h.setBlock(at, ModBlocks.ALCHEMY_CAULDRON.get());
        Artisan a = CultivationLogic.get(p).artisan;
        Workshop.open(p, Craft.ALCHEMY, h.absolutePos(at));
        Workshop.make(p, Pill.HEALING.ordinal(), Method.PROPER.ordinal());
        Minigame.finish(p, 100, 0);
        h.assertValueEqual(p.getInventory().countItem(ModItems.PILLS.get(Pill.HEALING).get()), 0, "pills refined without herbs");
        Pill.HEALING.cost.get().items().forEach(s -> p.getInventory().add(s.copy()));
        Pill.NINE_TURNS.cost.get().items().forEach(s -> p.getInventory().add(s.copy()));
        Workshop.make(p, Pill.NINE_TURNS.ordinal(), Method.PROPER.ordinal());
        h.assertTrue(Pill.NINE_TURNS.cost.get().has(p), "far too hard for a beginner, nothing should be used up");
        p.getInventory().clearContent();
        Pill.HEALING.cost.get().items().forEach(s -> p.getInventory().add(s.copy()));
        Workshop.make(p, Pill.HEALING.ordinal(), Method.PROPER.ordinal());
        h.assertFalse(Pill.HEALING.cost.get().has(p), "the herbs should be used up");
        h.runAfterDelay(85, () -> {
            Minigame.finish(p, 100, 1 | 1 << 8);
            Item item = ModItems.PILLS.get(Pill.HEALING).get();
            int made = p.getInventory().countItem(item);
            h.assertTrue(made == 3 || made == 4, "heavenly pills: " + made);
            h.assertTrue(a.knows(Secret.BREATHING_FIRE) && a.hasTasted(Pill.HEALING.cost.get().items().getFirst().getItem()), "what was noticed should be remembered");
            // At night a secret is found as well, and that is enough for the first rank.
            h.assertTrue((a.skill(Craft.ALCHEMY).xp > 15 || a.skill(Craft.ALCHEMY).rank == 1) && a.made("pill/healing") == 1, "experience: " + a.skill(Craft.ALCHEMY).xp);
            Minigame.finish(p, 100, 0); // a second report must not give anything
            h.assertValueEqual(p.getInventory().countItem(item), made, "pills after a second report");
            p.setHealth(4);
            Pill.HEALING.apply(p, Quality.HEAVENLY);
            h.assertTrue(p.getHealth() > 10 && CultivationLogic.get(p).deviation() == 0, "a heavenly pill heals without poison");
            Pill.HEAVEN_WARD.apply(p, Quality.COMMON);
            h.assertTrue(CultivationLogic.get(p).ward > 0.3F && CultivationLogic.get(p).deviation() > 0, "ward and poison");
            done(h, p);
        });
    }

    /** Easy things must be easy, and hard things hard. Bots of three kinds play both games many times. */
    @GameTest(template = ARENA)
    public static void craftsAreFair(GameTestHelper h) {
        int games = 120;
        float[][][] mean = new float[3][3][9];
        for (int craft = 0; craft < 3; craft++) for (CraftBots.Skill s : CraftBots.Skill.values()) {
            StringBuilder line = new StringBuilder();
            for (int d = 0; d <= 8; d++) {
                int sum = 0, good = 0, failed = 0, ticks = 0;
                for (int i = 0; i < games; i++) {
                    var goods = Pill.values()[new int[] {1, 0, 2, 4, 6, 7, 8, 9, 9}[d]].cost.get().items();
                    int score = craft == 0 ? CraftBots.brew(goods, d, s, false, 0, i * 31L + d) : craft == 2 ? CraftBots.inscribe(dev.endlessheavens.craft.Glyph.values()[new int[] {0, 1, 4, 5, 7, 8, 10, 11, 13}[d]].figure, d, s, 0, i * 31L + d)
                            : CraftBots.smith(new int[] {2, 3, 3, 3, 2}, d, s, 0, i * 31L + d);
                    sum += score;
                    ticks += CraftBots.TICKS[0];
                    if (score >= 80) good++;
                    if (score < 35) failed++;
                }
                mean[craft][s.ordinal()][d] = (float) sum / games;
                line.append(String.format(" %d(%d%%,-%d%%,%ds)", sum / games, good * 100 / games, failed * 100 / games, ticks / games / 20));
            }
            EndlessHeavens.LOGGER.info("BALANCE {} {}:{}", Craft.values()[craft], s, line);
        }
        for (int craft = 0; craft < 3; craft++) {
            String what = Craft.values()[craft] + ": ";
            h.assertTrue(mean[craft][0][0] >= 60, what + "a beginner fails at the easiest things: " + mean[craft][0][0]);
            h.assertTrue(mean[craft][1][0] >= 82 && mean[craft][1][1] >= 78, what + "easy things are too hard: " + mean[craft][1][0] + ", " + mean[craft][1][1]);
            h.assertTrue(mean[craft][1][6] < 82 && mean[craft][1][8] < 50, what + "hard things are too easy: " + mean[craft][1][5] + ", " + mean[craft][1][8]);
            h.assertTrue(mean[craft][2][5] >= 72 && mean[craft][2][8] >= 25, what + "nobody can do hard things: " + mean[craft][2][5]);
            for (int d = 3; d <= 8; d++) h.assertTrue(mean[craft][2][d] > mean[craft][0][d] + 5, what + "skill does not matter at " + d);
        }
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void craftsAreALife(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        BlockPos at = new BlockPos(4, 2, 4);
        h.setBlock(at, ModBlocks.SPIRIT_FORGE.get());
        Cultivation c = CultivationLogic.get(p);
        Artisan a = c.artisan;
        var skill = a.skill(Craft.SMITHING);
        Recipe sword = new Recipe(Craft.SMITHING, WeaponItem.Kind.COMMON.indexOf(WeaponItem.Kind.SWORD));
        float before = c.progress();
        for (int i = 0; i < 6 && skill.rank == 0; i++) Workshop.done(p, sword, Method.PROPER, 90, 0, ItemStack.EMPTY);
        h.assertValueEqual(skill.rank, 1, "rank after a few good swords");
        h.assertTrue(c.progress() > before || c.stage() > 0, "smithing should move the cultivation forward");
        // The next rank wants a masterpiece, not only patience.
        Workshop.learn(p, Craft.SMITHING, 1000);
        h.assertValueEqual(skill.rank, 1, "rank without a masterpiece");
        Recipe saber = new Recipe(Craft.SMITHING, WeaponItem.Kind.COMMON.indexOf(WeaponItem.Kind.SABER));
        Workshop.done(p, saber, Method.PROPER, 85, 0, ItemStack.EMPTY);
        h.assertValueEqual(skill.rank, 2, "rank with a masterpiece");
        // Known things go by themselves.
        ItemStack held = p.getInventory().items.stream().filter(s -> s.is(ModItems.WEAPONS.get(WeaponItem.Kind.SWORD).get())).findFirst().orElseThrow();
        h.assertTrue("test-player".equals(held.get(ModItems.MAKER.get())), "no maker");
        p.getInventory().clearContent();
        Workshop.open(p, Craft.SMITHING, h.absolutePos(at));
        h.assertTrue(Workshop.canDoBlindly(p, sword), "should know swords by heart");
        sword.cost(p).items().forEach(s -> p.getInventory().add(s.copy()));
        Workshop.make(p, sword.id(), Method.ROUTINE.ordinal());
        h.assertValueEqual(p.getInventory().countItem(held.getItem()), 1, "swords made by routine");
        // Raising and refining what is in the hand
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        h.assertValueEqual(new Recipe(Craft.SMITHING, Recipe.UPGRADE).problem(p), "unripe", "problem of a new weapon");
        WeaponItem.feed(p, 500);
        Workshop.done(p, new Recipe(Craft.SMITHING, Recipe.UPGRADE), Method.HIRED, 70, 0, held);
        h.assertValueEqual(WeaponItem.soul(held).grade(), 1, "grade after hiring a smith");
        float work = WeaponItem.soul(held).craft();
        for (int i = 0; i < 40; i++) Workshop.done(p, new Recipe(Craft.SMITHING, Recipe.REFINE), Method.PROPER, 100, 0, held);
        near(h, WeaponItem.soul(held).craft(), Recipe.limit(p), "limit of refining, before it was " + work);
        // Orders take only what the player made, and only what is good enough.
        skill.orders.clear();
        skill.orders.add(new Artisan.Order(sword.id(), Quality.FINE.ordinal(), 1, 20, 0, false));
        p.getInventory().clearContent();
        ItemStack bought = WeaponItem.Kind.SWORD.stack();
        bought.set(ModItems.QUALITY.get(), Quality.HEAVENLY);
        p.getInventory().add(bought);
        Workshop.deliver(p, 0);
        h.assertValueEqual(dev.endlessheavens.item.Purse.count(p), 0, "stones for a bought sword");
        Workshop.done(p, sword, Method.PROPER, 85, 0, ItemStack.EMPTY);
        int left = dev.endlessheavens.item.Purse.count(p); // a stone of the materials is sometimes left over
        Workshop.deliver(p, 0);
        Workshop.deliver(p, 0);
        h.assertValueEqual(dev.endlessheavens.item.Purse.count(p) - left, 20, "stones for my own sword, paid once");
        h.assertValueEqual(p.getInventory().countItem(held.getItem()), 1, "swords left");
        // Failing teaches as well.
        for (int i = 0; i < 3; i++) Workshop.done(p, sword, Method.PROPER, 10, 0, ItemStack.EMPTY);
        h.assertTrue(a.knows(Secret.VOICE_OF_CRACKS), "three failures should teach something");
        p.setHealth(4);
        Workshop.done(p, sword, Method.PROPER, 70, 0, ItemStack.EMPTY);
        h.assertTrue(a.knows(Secret.BLOOD_OATH), "blood oath");
        ItemStack flawed = Pill.HEALING.stack(Quality.FLAWED, 1);
        flawed.set(ModItems.MAKER.get(), "test-player");
        p.setItemInHand(InteractionHand.MAIN_HAND, flawed);
        flawed.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(a.knows(Secret.BITTER_TONGUE), "bitter tongue");
        // All of it is saved.
        Artisan b = Cultivation.load(c.save()).artisan;
        h.assertTrue(b.save().equals(a.save()) && b.skill(Craft.SMITHING).rank == skill.rank && b.bits() == a.bits() && b.skill(Craft.SMITHING).orders.getFirst().done(), "crafts lost when saving: " + a.save() + " / " + b.save());
        // And the best pill of all brings its owner back once.
        Pill.NINE_TURNS.apply(p, Quality.FINE);
        p.invulnerableTime = 0;
        p.setHealth(0);
        p.die(h.getLevel().damageSources().generic()); // hurting does nothing in the first seconds of a player
        h.assertTrue(p.isAlive() && !c.returns, "nine turns should save once");
        p.invulnerableTime = 0;
        p.removeAllEffects();
        p.setHealth(0);
        p.die(h.getLevel().damageSources().generic()); // hurting does nothing in the first seconds of a player
        h.assertFalse(p.isAlive(), "but only once");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void craftTextsExist(GameTestHelper h) {
        var texts = net.minecraft.locale.Language.getInstance();
        ServerPlayer p = player(h, 4.5, 2.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, WeaponItem.Kind.SWORD.stack());
        java.util.List<net.minecraft.network.chat.Component> all = new java.util.ArrayList<>();
        for (Craft craft : Craft.values()) {
            all.add(craft.displayName());
            for (int i = 0; i <= Craft.LAST_RANK; i++) all.add(craft.rankName(i));
            for (Recipe r : Recipe.all(craft, p)) {
                all.add(r.title(p));
                all.add(r.description(p));
                h.assertTrue(r.cost(p).items().size() <= 8 && r.tier(p) >= 0 && r.tier(p) <= 5, r.key());
            }
        }
        for (Secret s : Secret.values()) all.addAll(java.util.List.of(s.displayName(), s.effect(), s.riddle()));
        for (var text : all) if (text.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t) h.assertTrue(texts.has(t.getKey()), "missing " + t.getKey());
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void everyPillWorks(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        CultivationLogic.advance(p, Realm.QI_AWAKENING, 0);
        var root = CultivationLogic.get(p).root();
        for (Pill pill : Pill.values()) for (Quality q : Quality.values()) pill.apply(p, q);
        h.assertTrue(p.isAlive() && CultivationLogic.get(p).body() > 0 && CultivationLogic.get(p).progress() > 0 && root != null, "pills had no effect");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void weaponsGrow(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        ItemStack sword = new ItemStack(ModItems.WEAPONS.get(WeaponItem.Kind.SWORD).get());
        p.setItemInHand(InteractionHand.MAIN_HAND, sword);
        double before = WeaponItem.techniqueBonus(sword);
        WeaponItem.feed(p, 500);
        h.assertTrue(WeaponItem.soul(sword).isRipe() && WeaponItem.soul(sword).level() == 3, "should be ripe at level 3, is " + WeaponItem.soul(sword).level());
        h.assertTrue(WeaponItem.techniqueBonus(sword) > before, "technique bonus should grow");
        for (int i = 0; i < 3; i++) {
            sword.set(ModItems.SOUL.get(), WeaponItem.soul(sword).upgrade(1));
            WeaponItem.feed(p, 500);
        }
        h.assertTrue(WeaponItem.soul(sword).isAwake(), "a heaven grade weapon should awaken");
        h.assertFalse(sword.isDamageableItem(), "spirit weapons never break");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
        for (int i = 0; i < 30; i++) sword.getItem().hurtEnemy(sword, zombie, p); // the spirit strikes now and then
        done(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void formationsWork(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        BlockPos at = new BlockPos(4, 2, 4);
        h.setBlock(at, ModBlocks.FORMATION_CORE.get());
        var core = (FormationEntity) h.getBlockEntity(at);
        float thin = QiDensity.at(h.getLevel(), h.absolutePos(at));
        core.addStone();
        Zombie[] zombie = new Zombie[1];
        h.runAfterDelay(45, () -> {
            h.assertTrue(QiDensity.at(h.getLevel(), h.absolutePos(at)) > thin + 0.5F, "Qi should gather");
            h.setBlock(at, h.getBlockState(at).setValue(FormationBlock.KIND, FormationBlock.Kind.KILLING));
            zombie[0] = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 2, 6));
        });
        h.runAfterDelay(130, () -> {
            h.assertTrue(!zombie[0].isAlive() || zombie[0].getHealth() < zombie[0].getMaxHealth(), "the killing formation should hurt monsters");
            h.assertTrue(p.getHealth() == p.getMaxHealth(), "but not players");
            h.assertTrue(QiDensity.at(h.getLevel(), h.absolutePos(at)) < thin + 0.1F, "Qi should be back to normal");
            done(h, p);
        });
    }

    @GameTest(template = ARENA)
    public static void tradingWithStones(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        Merchant m = h.spawn(EndlessHeavens.MERCHANT.get(), new BlockPos(4, 2, 4));
        Item stone = ModItems.SPIRIT_STONE.get();
        p.getInventory().add(new ItemStack(stone, 64));
        Trading.talk(p, m);
        ItemStack goods = Shop.goods(p).getFirst().item();
        Shop.buy(p, 0, 2);
        h.assertTrue(p.getInventory().countItem(stone) == 64 - 2 * Shop.goods(p).getFirst().price(), "wrong price");
        h.assertTrue(p.getInventory().countItem(goods.getItem()) >= goods.getCount() && p.getInventory().countItem(stone) < 64, "nothing bought");
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(ModItems.BEAST_CORE.get(), 3));
        Trading.talk(p, m);
        h.assertTrue(Shop.wanted(p).size() == 1 && Shop.wanted(p).getFirst().most() == 3, "should want the cores");
        Shop.sell(p, 0, 1);
        h.assertTrue(p.getInventory().countItem(stone) == 2 && p.getInventory().countItem(ModItems.BEAST_CORE.get()) == 2, "sale went wrong");
        h.assertFalse(m.hurt(h.getLevel().damageSources().playerAttack(p), 50), "merchants are protected");

        m.setAuctioneer(true);
        for (int lot = 0; lot < 3; lot++) {
            p.getInventory().clearContent();
            for (int i = 0; i < 10; i++) p.getInventory().add(new ItemStack(stone, 64));
            Trading.talk(p, m);
            answer(h, p, "option.next_lot");
            for (int bids = 0; bids < 200 && Dialogue.options(p).size() > 1; bids++) Dialogue.choose(p, 0);
            h.assertTrue(p.getInventory().countItem(stone) < 640 && p.getInventory().items.stream().anyMatch(s -> !s.isEmpty() && !s.is(stone)), "the lot was not won");
        }
        Trading.talk(p, m);
        h.assertTrue(Dialogue.options(p).size() == 1, "only three lots a day");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void talismansWork(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        for (TalismanItem.Kind kind : TalismanItem.Kind.values()) {
            if (kind == TalismanItem.Kind.ESCAPE) continue; // would leave the arena
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TALISMANS.get(kind).get()));
            p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            h.assertTrue(p.getMainHandItem().isEmpty(), kind + " was not used");
        }
        h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.ABSORPTION), "no shield");
        done(h, p);
    }

    // --- 0.7: Golden Core ---

    private static ServerPlayer goldenCore(GameTestHelper h, double x, double z) {
        ServerPlayer p = player(h, x, z);
        CultivationLogic.advance(p, Realm.GOLDEN_CORE, 0);
        return p;
    }

    @GameTest(template = ARENA, timeoutTicks = 400)
    public static void goldenCoreIsFormedInRhythm(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        CultivationLogic.advance(p, Realm.QI_TRANSFORMATION, 2);
        Cultivation c = CultivationLogic.get(p);
        c.setBody(c.trainingCap());
        c.setInsight(c.trainingCap());
        c.setProgress(c.requiredProgress());
        CultivationLogic.applyBonuses(p);
        c.setQi(c.maxQi());
        h.onEachTick(() -> {
            CultivationLogic.tick(p);
            p.setHealth(p.getMaxHealth());
        });
        h.runAfterDelay(65, () -> {
            CultivationLogic.tryBreakthrough(p);
            h.assertTrue(c.inTribulation(), "tribulation should start: " + CultivationLogic.breakthroughProblem(c));
        });
        h.runAfterDelay(360, () -> {
            h.assertTrue(c.realm() == Realm.GOLDEN_CORE && c.core == Quality.FLAWED, "core should be flawed until the beats are done, realm " + c.realm());
            double before = p.getMaxHealth();
            Minigame.finish(p, 100, 0);
            h.assertTrue(c.core == Quality.HEAVENLY && p.getMaxHealth() > before, "a perfect rhythm gives a heavenly core");
            h.assertTrue(Cultivation.load(c.save()).core == Quality.HEAVENLY, "core lost when saving");
            done(h, p);
        });
    }

    @GameTest(template = ARENA)
    public static void swordFlightNeedsQiAndRealm(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        Flight.toggle(p);
        h.assertFalse(CultivationLogic.get(p).flying, "too weak to fly");
        CultivationLogic.advance(p, Realm.GOLDEN_CORE, 0);
        Cultivation c = CultivationLogic.get(p);
        Flight.toggle(p);
        h.assertTrue(c.flying && p.mayFly() && p.getAbilities().flying, "should fly");
        p.tickCount = 1;
        float qi = c.qi();
        CultivationLogic.tick(p);
        h.assertTrue(c.qi() < qi, "flying should cost qi");
        c.setQi(0.1F);
        CultivationLogic.tick(p);
        h.assertTrue(!c.flying && !p.mayFly() && !p.getAbilities().flying && p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "should sink");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void herbTrialAndWar(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        SectMember elder = member(h, Sect.HUNDRED_HERBS, SectMember.Role.ELDER, 4, 4);
        SectDialogues.talk(p, elder);
        answer(h, p, "option.join");
        answer(h, p, "option.accept_trial");
        var s = SectLogic.get(p);
        h.assertTrue(s.mission != null && s.mission.trial, "no trial");
        p.getInventory().add(new ItemStack(s.mission.item(), 9));
        SectDialogues.talk(p, elder);
        answer(h, p, "option.trial_done");
        h.assertTrue(s.sect == Sect.HUNDRED_HERBS && p.getInventory().countItem(s.mission == null ? ModBlocks.HERBS.getFirst().asItem() : s.mission.item()) <= 1, "should have joined and paid");

        SectLogic.leave(p);
        SectLogic.join(p, Sect.IRON_MOUNTAIN);
        s.rank = Rank.INNER;
        h.assertTrue(SectLogic.offers(p).stream().anyMatch(m -> m.type == Mission.Type.WAR && m.target.equals("crimson_moon")), "no war mission");
        SectLogic.accept(p, new Mission(Mission.Type.WAR, "crimson_moon", 1, 50, false));
        SectMember enemy = member(h, Sect.CRIMSON_MOON, SectMember.Role.DISCIPLE, 2, 5);
        enemy.setHealth(1);
        enemy.hurt(h.getLevel().damageSources().playerAttack(p), 100);
        h.assertTrue(s.mission.isDone(), "the enemy should count");
        done(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 400)
    public static void raidersAreDrivenOff(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        SectLogic.join(p, Sect.AZURE_CLOUD);
        SectLogic.startRaid(p);
        boolean[] seen = new boolean[1];
        h.onEachTick(() -> {
            if (SectLogic.get(p).endurance != null) SectLogic.get(p).endurance.enemies.forEach(id -> {
                if (h.getLevel().getEntity(id) instanceof SectMember m) {
                    seen[0] |= m.getSect() == Sect.CRIMSON_MOON;
                    m.discard();
                }
            });
            p.setHealth(p.getMaxHealth());
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
        });
        h.succeedWhen(() -> {
            h.assertTrue(seen[0] && SectLogic.get(p).endurance == null && SectLogic.get(p).contribution == 120, "raid not won yet");
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void newTechniquesWork(GameTestHelper h) {
        ServerPlayer p = goldenCore(h, 4.5, 2.5);
        Cultivation c = CultivationLogic.get(p);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 5));
        zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        zombie.setHealth(1000);
        Technique[] all = {Technique.MOUNTAIN_CRUSH, Technique.SPRING_RAIN, Technique.SWORD_ARRAY};
        for (int i = 0; i < 3; i++) {
            c.learn(all[i]);
            c.assign(i, all[i]);
        }
        c.setQi(c.maxQi());
        Techniques.use(p, 0);
        float afterFist = zombie.getHealth();
        h.assertTrue(afterFist < 1000, "the fist did nothing");
        p.setHealth(5);
        c.setQi(c.maxQi());
        Techniques.use(p, 1);
        h.assertTrue(p.getHealth() > 10, "the rain did not heal");
        c.setQi(c.maxQi());
        Techniques.use(p, 2);
        h.runAfterDelay(60, () -> {
            h.assertTrue(zombie.getHealth() < afterFist, "the swords did not hit");
            done(h, p);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void guardianFightsInPhases(GameTestHelper h) {
        ServerPlayer weak = player(h, 1.5, 1.5);
        Gate.touch(weak);
        h.assertTrue(h.getLevel().getEntitiesOfClass(GateGuardian.class, weak.getBoundingBox().inflate(12)).isEmpty(), "the seal should ignore weak people");
        h.getLevel().getServer().getPlayerList().remove(weak);
        ServerPlayer p = goldenCore(h, 4.5, 4.5);
        GateGuardian g = h.spawn(EndlessHeavens.GATE_GUARDIAN.get(), new BlockPos(4, 2, 7));
        g.setRealm(Realm.GOLDEN_CORE);
        h.assertTrue(g.getMaxHealth() > 500, "a real boss, has " + g.getMaxHealth());
        g.setHealth(g.getMaxHealth() * 0.6F);
        h.startSequence() // the land may need a moment before anything in it moves
                .thenWaitUntil(() -> h.assertTrue(g.phase() == 2, "second phase, not " + g.phase() + " with " + g.getHealth() + " of " + g.getMaxHealth() + ", " + g.tickCount + " ticks old, at " + g.blockPosition() + ", land moves: " + h.getLevel().isPositionEntityTicking(g.blockPosition()) + ", gone: " + g.isRemoved() + ", ai: " + g.isEffectiveAi()))
                .thenExecute(() -> g.setHealth(1))
                .thenWaitUntil(() -> h.assertTrue(g.phase() == 3, "third phase"))
                .thenExecute(() -> {
                    p.setHealth(p.getMaxHealth());
                    g.setNoAi(true);
                    g.setInvulnerable(false);
                    g.hurt(h.getLevel().damageSources().playerAttack(p), 1000);
                    h.assertTrue(g.isDeadOrDying() && CultivationLogic.get(p).hasDiscovered(Gate.OPENED), "the gate should open");
                    done(h, p);
                });
    }

    // --- 0.8: the Spirit World ---

    private static void ready(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        c.setBody(c.trainingCap());
        c.setInsight(c.trainingCap());
        c.setProgress(c.requiredProgress());
        CultivationLogic.applyBonuses(p);
        c.setQi(c.maxQi());
        p.setHealth(p.getMaxHealth());
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void theMortalWorldGetsTooSmall(GameTestHelper h) {
        ServerPlayer p = goldenCore(h, 4.5, 4.5);
        Gate.touch(p);
        h.assertFalse(SpiritWorld.is(p.level()), "the guardian comes first");
        h.getLevel().getEntitiesOfClass(GateGuardian.class, p.getBoundingBox().inflate(12)).forEach(net.minecraft.world.entity.Entity::discard);
        Cultivation c = CultivationLogic.get(p);
        CultivationLogic.advance(p, Realm.GOLDEN_CORE, 2);
        ready(p);
        h.assertTrue("need_spirit_world".equals(CultivationLogic.breakthroughProblem(c)), "the Mortal World should be too small");
        done(h, p);
    }

    /** The test server has no extra dimensions, so the scripted playthrough runs this one in a real world. */
    static String spiritWorldProblem(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        CultivationLogic.advance(p, Realm.GOLDEN_CORE, 2);
        c.discover(Gate.OPENED);
        Gate.touch(p);
        if (!SpiritWorld.is(p.level()) || !c.hasDiscovered(SpiritWorld.ARRIVED)) return "did not arrive";
        BlockPos gate = SpiritWorld.gate(p.serverLevel());
        if (!p.serverLevel().getBlockState(gate.below()).isSolid()) return "no floor to stand on";
        CultivationLogic.tick(p);
        ready(p);
        if (CultivationLogic.breakthroughProblem(c) != null) return "breakthrough impossible: " + CultivationLogic.breakthroughProblem(c);
        p.teleportTo(p.getX(), 3, p.getZ());
        SpiritWorld.tick(p);
        if (p.level() != p.server.overworld() || !p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING)) return "did not fall back";
        SpiritWorld.ascend(p);
        return SpiritWorld.is(p.level()) ? "none" : "cannot return";
    }

    @GameTest(template = ARENA)
    public static void nascentSoulSurvivesDeathOnce(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        for (int i = 0; i < 70; i++) p.tick();
        CultivationLogic.advance(p, Realm.NASCENT_SOUL, 0);
        p.hurt(h.getLevel().damageSources().generic(), 100000);
        h.assertTrue(p.isAlive() && p.getHealth() > 5, "the soul should save the body");
        p.removeAllEffects();
        p.invulnerableTime = 0;
        p.hurt(h.getLevel().damageSources().generic(), 100000);
        h.assertFalse(p.isAlive(), "but only once a day");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void soulLeavesAndReturns(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        for (int i = 0; i < 70; i++) p.tick();
        CultivationLogic.advance(p, Realm.NASCENT_SOUL, 0);
        Vec3 home = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        p.moveTo(home.x, home.y, home.z);
        p.setOnGround(true);
        Soul.toggle(p);
        h.assertTrue(p.isSpectator(), "should be a soul");
        var bodies = h.getLevel().getEntitiesOfClass(PlayerDouble.class, p.getBoundingBox().inflate(2));
        h.assertTrue(bodies.size() == 1 && !bodies.getFirst().isDemon(), "no body left behind");
        h.assertTrue(Cultivation.load(CultivationLogic.get(p).save()).save().contains("bodyWorld"), "the body's place must be saved");
        p.teleportTo(home.x + 20, home.y + 10, home.z);
        float before = p.getHealth();
        bodies.getFirst().hurt(h.getLevel().damageSources().generic(), 4);
        h.assertTrue(p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL && p.position().distanceTo(home) < 1 && p.getHealth() < before && bodies.getFirst().isRemoved(), "a blow should tear the soul back");
        done(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 500)
    public static void innerDemonAndRivalStandInTheWay(GameTestHelper h) {
        ServerPlayer p = goldenCore(h, 4.5, 3.5);
        Cultivation c = CultivationLogic.get(p);
        CultivationLogic.advance(p, Realm.GOLDEN_CORE, 2);
        c.learn(Technique.SWORD_WAVE);
        ready(p);
        h.onEachTick(() -> {
            CultivationLogic.tick(p);
            p.setHealth(p.getMaxHealth());
        });
        CultivationLogic.beginTribulation(p);
        h.runAfterDelay(260, () -> {
            var demons = h.getLevel().getEntitiesOfClass(PlayerDouble.class, p.getBoundingBox().inflate(20), PlayerDouble::isDemon);
            h.assertTrue(demons.size() == 1 && c.realm() == Realm.GOLDEN_CORE && c.inTribulation(), "the demon should have come");
            demons.getFirst().setNoAi(true); // so it does not dodge
            demons.getFirst().hurt(h.getLevel().damageSources().playerAttack(p), 100000);
            h.assertTrue(c.realm() == Realm.NASCENT_SOUL && !c.inTribulation() && c.foundations().size() == 4, "should have a Nascent Soul, is " + c.realm());
            CultivationLogic.advance(p, Realm.NASCENT_SOUL, 2);
            ready(p);
            Soul.summonFoe(p, c);
            var lord = h.getLevel().getEntitiesOfClass(RogueCultivator.class, p.getBoundingBox().inflate(20)).stream().filter(r -> c.owns(r.getUUID())).findFirst().orElseThrow();
            lord.setNoAi(true);
            lord.hurt(h.getLevel().damageSources().playerAttack(p), 100000);
            h.assertTrue(c.realm() == Realm.DOMAIN_LORD && c.knows(Technique.DOMAIN), "should be a Domain Lord");
            done(h, p);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 420)
    public static void domainsAndStarsHurt(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        CultivationLogic.advance(p, Realm.DOMAIN_LORD, 0);
        Cultivation c = CultivationLogic.get(p);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 6));
        zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024);
        c.assign(0, Technique.DOMAIN);
        c.learn(Technique.STAR_FALL);
        c.assign(1, Technique.STAR_FALL);
        SpiritRoot[] roots = SpiritRoot.values();
        for (int i = 1; i < roots.length; i++) {
            SpiritRoot root = roots[i];
            h.runAfterDelay(1 + (i - 1) * 45, () -> {
                zombie.setHealth(1024);
                c.setRoot(root);
                c.setQi(c.maxQi());
                c.setCooldown(Technique.DOMAIN, 0);
                Techniques.use(p, 0);
            });
            h.runAfterDelay(43 + (i - 1) * 45, () -> {
                if (root != SpiritRoot.LIGHTNING) h.assertTrue(zombie.getHealth() < 1024, root + " domain did nothing"); // lightning strikes at random
            });
        }
        h.runAfterDelay(368, () -> {
            Techniques.clearOngoing(p);
            zombie.setHealth(1024);
            c.setQi(c.maxQi());
            Techniques.use(p, 1);
        });
        h.runAfterDelay(410, () -> {
            h.assertTrue(zombie.getHealth() < 1024, "the star missed");
            done(h, p);
        });
    }

    // --- 1.0: a sect of your own ---

    @GameTest(template = ARENA)
    public static void ownSectGrowsAndIsSaved(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        BlockPos pos = h.absolutePos(new BlockPos(4, 2, 6));
        h.assertTrue("found_realm".equals(OwnSects.problem(p, pos)), "too weak to found a sect");
        CultivationLogic.advance(p, Realm.GOLDEN_CORE, 0);
        OwnSect s = OwnSects.found(p, pos, "A Name That Is Much Too Long For Any Sect");
        h.assertTrue(s.name.length() <= OwnSect.NAME_LENGTH && CultivationLogic.get(p).standing.own != null, "name or summary wrong");
        h.assertTrue("found_member".equals(OwnSects.problem(p, pos)), "one sect is enough");
        SectLogic.join(p, Sect.AZURE_CLOUD);
        h.assertTrue(SectLogic.get(p).sect == null, "cannot serve another sect as well");
        h.assertTrue(OwnSects.homeQi(p) > 0.3F, "home should gather Qi");
        var server = p.server;
        Pupil first = OwnSects.applicant(server, s);
        h.assertTrue(OwnSects.applicant(server, s).id.equals(first.id), "the same person should wait");
        OwnSects.answer(server, s, first, true);
        h.assertTrue(s.pupils.isEmpty(), "nobody comes for free");
        s.stones = 100;
        OwnSects.answer(server, s, first, true);
        OwnSects.answer(server, s, first, true); // a second click changes nothing
        Pupil second = OwnSects.applicant(server, s);
        OwnSects.answer(server, s, second, true);
        h.assertTrue(s.pupils.size() == 2 && s.stones == 100 - OwnSects.price(first) - OwnSects.price(second), "wrong price or number");
        h.assertTrue(OwnSects.applicant(server, s) == null, "two people a day at level 1");
        first.job = Pupil.Job.MINE;
        s.halls.add(Hall.TRAINING);
        int stones = s.stones;
        for (int day = 0; day < 40; day++) OwnSects.work(server, s);
        h.assertTrue(s.stones > stones + 40 && second.realm.ordinal() >= 2 && s.fame > 0, "forty days of work should show");
        for (int day = 0; day < 400; day++) OwnSects.work(server, s);
        h.assertTrue(second.realm == Realm.GOLDEN_CORE, "nobody passes their master, but is " + second.realm);
        OwnSects.addFame(server, s, 1000);
        h.assertTrue(s.level() == 5 && s.nextFame() == 0 && s.capacity() == 10, "level 5 expected");
        OwnSects.dissolve(h.getLevel(), s);
        h.assertTrue(OwnSects.of(p) == null && CultivationLogic.get(p).standing.own == null, "should be gone");
        done(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void disciplesServeAndRecover(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        CultivationLogic.advance(p, Realm.GOLDEN_CORE, 0);
        OwnSect s = OwnSects.found(p, h.absolutePos(new BlockPos(4, 2, 6)), null);
        s.stones = 50;
        OwnSects.answer(p.server, s, OwnSects.applicant(p.server, s), true);
        Pupil pupil = s.pupils.getFirst();
        pupil.job = Pupil.Job.GUARD;
        OwnSects.tick(p.server, s);
        OwnSects.tick(p.server, s);
        var list = h.getLevel().getEntitiesOfClass(Disciple.class, p.getBoundingBox().inflate(8), d -> pupil.id.equals(d.pupilId()));
        h.assertTrue(list.size() == 1, "one disciple expected, found " + list.size());
        Disciple d = list.getFirst();
        h.assertFalse(d.hurt(h.getLevel().damageSources().playerAttack(p), 5), "the master cannot hurt them");
        h.assertFalse(Techniques.canHit(p, d), "techniques pass by");
        d.setTarget(p);
        h.assertTrue(d.getTarget() == null, "no attack on the master");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 2, 4));
        dev.endlessheavens.own.OwnSectDialogues.talk(p, d);
        h.assertTrue(Dialogue.options(p).size() >= 6, "teach, four jobs, dismiss and leave");
        h.runAfterDelay(100, () -> {
            h.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "a guard should fight monsters");
            d.invulnerableTime = 0;
            d.hurt(h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
            h.assertTrue(pupil.body == null && s.pupils.contains(pupil), "wounded, not lost");
            OwnSects.tick(p.server, s);
            h.assertTrue(pupil.body == null, "needs rest first");
            pupil.hurtUntil = 0;
            OwnSects.tick(p.server, s);
            h.assertTrue(pupil.body != null, "should be back");
            OwnSects.dissolve(h.getLevel(), s);
        });
        h.runAfterDelay(150, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(Disciple.class, p.getBoundingBox().inflate(8), x -> pupil.id.equals(x.pupilId()) && x.isAlive()).isEmpty(), "disciples leave a dissolved sect");
            done(h, p);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 400)
    public static void ownSectIsDefended(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        CultivationLogic.advance(p, Realm.QI_TRANSFORMATION, 0);
        OwnSect s = OwnSects.found(p, h.absolutePos(new BlockPos(4, 2, 6)), null);
        s.stones = 40;
        OwnSects.startRaid(p, s);
        OwnSects.raidOver(p, false);
        h.assertTrue(s.stones == 30, "a lost raid costs a quarter");
        h.onEachTick(() -> {
            if (SectLogic.get(p).endurance != null) SectLogic.get(p).endurance.enemies.forEach(id -> { if (h.getLevel().getEntity(id) instanceof SectMember m) m.discard(); });
            p.setHealth(p.getMaxHealth());
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
        });
        h.succeedWhen(() -> {
            h.assertTrue(SectLogic.get(p).endurance == null && s.fame == 40 && s.stones == 38, "raid not won yet");
            OwnSects.dissolve(h.getLevel(), s);
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    @GameTest(template = ARENA)
    public static void milestonesAreAwarded(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        for (String name : Milestones.ALL.keySet()) h.assertTrue(p.server.getAdvancements().get(EndlessHeavens.id("path/" + name)) != null, "no advancement " + name);
        CultivationLogic.advance(p, Realm.GOLDEN_CORE, 0);
        p.tickCount = 100;
        CultivationLogic.tick(p);
        h.assertTrue(p.getAdvancements().getOrStartProgress(p.server.getAdvancements().get(EndlessHeavens.id("path/golden_core"))).isDone(), "not awarded");
        h.assertFalse(p.getAdvancements().getOrStartProgress(p.server.getAdvancements().get(EndlessHeavens.id("path/domain_lord"))).isDone(), "too early");
        done(h, p);
    }

    // --- 1.2: spirit roots ---

    @GameTest(template = ARENA)
    public static void rootsHaveGradesAndElements(GameTestHelper h) {
        Cultivation c = new Cultivation(1, 0, 10, 0);
        near(h, c.stat(Stat.CULTIVATION), 0, "no root, no bonus");
        c.setRoots(SpiritRoot.WATER, List.of(SpiritRoot.WOOD, SpiritRoot.FIRE));
        c.setGrade(RootGrade.WASTE);
        c.setTested(true);
        near(h, c.stat(Stat.CULTIVATION), -0.4, "a waste root with three elements is slow");
        near(h, c.stat(Stat.HEALTH), 0.06, "further elements count half");
        Cultivation copy = Cultivation.load(c.save());
        h.assertTrue(copy.root() == SpiritRoot.WATER && copy.minorRoots().equals(c.minorRoots()) && copy.grade() == RootGrade.WASTE && copy.isTested(), "roots must survive saving");
        var old = c.save();
        old.remove("grade"); old.remove("tested"); old.remove("minorRoots");
        copy = Cultivation.load(old);
        h.assertTrue(copy.root() == SpiritRoot.WATER && !copy.isTested() && copy.stat(Stat.CULTIVATION) >= 0, "a character from 1.1 must not become slower");
        c.setRoot(SpiritRoot.ICE);
        c.setGrade(RootGrade.HEAVEN);
        near(h, c.stat(Stat.CULTIVATION), 0.5, "a pure heaven root is fast");
        ServerPlayer p = player(h, 4.5, 3.5);
        int waste = 0, pure = 0;
        for (int i = 0; i < 300; i++) {
            p.setData(EndlessHeavens.CULTIVATION, new Cultivation());
            CultivationLogic.advance(p, Realm.QI_AWAKENING, 0);
            Cultivation x = CultivationLogic.get(p);
            h.assertTrue(x.root() != SpiritRoot.NONE && !x.minorRoots().contains(x.root()), "every root needs one main element");
            h.assertTrue(!x.root().isMutant() || x.minorRoots().isEmpty() && x.grade().ordinal() >= RootGrade.BLACK.ordinal(), "a mutated root is pure and never poor");
            for (Technique t : Technique.values()) if (t.isFused()) h.assertTrue(x.knows(t) == (x.hasElement(t.first) && x.hasElement(t.second)), t + " must follow the elements");
            if (x.grade() == RootGrade.WASTE) waste++;
            if (x.minorRoots().isEmpty()) pure++;
        }
        h.assertTrue(waste > 15 && waste < 80 && pure > 40 && pure < 130, "odd luck: waste " + waste + ", pure " + pure);
        done(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 400)
    public static void testingStoneShowsTheRoot(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        Cultivation c = CultivationLogic.get(p);
        BlockPos stone = new BlockPos(4, 2, 4);
        h.setBlock(stone, ModBlocks.TESTING_STONE.get());
        h.setBlock(stone.above(), ModBlocks.TESTING_STONE.get().defaultBlockState().setValue(TestingStoneBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        c.setRoot(SpiritRoot.SHADOW);
        c.setGrade(RootGrade.EARTH);
        h.onEachTick(() -> CultivationLogic.tick(p));
        RootTest.start(p, h.absolutePos(stone));
        h.assertTrue(!c.isTested() && h.getBlockState(stone).getValue(TestingStoneBlock.LIT) == 1, "one rune at first");
        h.runAfterDelay(90, () -> {
            h.assertTrue(c.isTested() && RootTest.mood(c).equals("mutant"), "should be tested");
            h.assertTrue(h.getBlockState(stone).getValue(TestingStoneBlock.LIT) == 4 && h.getBlockState(stone).getValue(TestingStoneBlock.ELEMENT) == SpiritRoot.SHADOW, "four runes for an Earth root");
        });
        h.runAfterDelay(345, () -> {
            h.assertTrue(h.getBlockState(stone).getValue(TestingStoneBlock.LIT) == 0, "the glow should fade");
            h.setBlock(stone, net.minecraft.world.level.block.Blocks.AIR);
            h.assertTrue(h.getBlockState(stone.above()).isAir(), "the halves belong together");
            done(h, p);
        });
    }

    @GameTest(template = ARENA)
    public static void wasteRootsMustProveThemselves(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        SectMember elder = member(h, Sect.AZURE_CLOUD, SectMember.Role.ELDER, 4, 4);
        Cultivation c = CultivationLogic.get(p);
        c.setRoot(SpiritRoot.FIRE);
        c.setGrade(RootGrade.WASTE);
        c.setTested(true);
        SectDialogues.talk(p, elder);
        h.assertTrue(Dialogue.options(p).stream().noneMatch(o -> o.enabled() && o.text().getString().contains("join")), "nobody takes a waste root");
        answer(h, p, "option.challenge_best");
        SectMember rival = rival(h, p);
        rival.setHealth(6);
        rival.hurt(h.getLevel().damageSources().playerAttack(p), 100);
        h.assertTrue(c.hasDiscovered(RootTest.PROVED) && SectLogic.get(p).sect == Sect.AZURE_CLOUD && RootTest.mood(c).equals("proved"), "should be respected now");
        done(h, p);
    }

    @GameTest(template = ARENA)
    public static void heavenRootsAreWelcome(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        SectMember elder = member(h, Sect.CRIMSON_MOON, SectMember.Role.ELDER, 4, 4), above = member(h, Sect.NINE_HEAVENS, SectMember.Role.ELDER, 6, 4);
        Cultivation c = CultivationLogic.get(p);
        c.setRoot(SpiritRoot.WOOD);
        c.setGrade(RootGrade.HEAVEN);
        c.setTested(true);
        SectDialogues.talk(p, above);
        String welcome = Component.translatable("dialogue.endlessheavens.option.join_favoured").getString();
        h.assertTrue(Dialogue.options(p).stream().noneMatch(o -> o.text().getString().equals(welcome)), "above the gate a Heaven root is nothing special");
        SectDialogues.talk(p, elder);
        answer(h, p, "option.join_favoured");
        h.assertTrue(SectLogic.get(p).sect == Sect.CRIMSON_MOON && SectLogic.get(p).rank == Rank.OUTER && SectLogic.get(p).duel == null, "should be an outer disciple without a trial");
        done(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 500)
    public static void theLotusRaisesARoot(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 3.5), weak = player(h, 2.5, 3.5);
        for (int i = 0; i < 70; i++) { p.tick(); weak.tick(); }
        for (ServerPlayer x : List.of(p, weak)) {
            CultivationLogic.get(x).setRoot(SpiritRoot.METAL);
            CultivationLogic.get(x).setGrade(RootGrade.WASTE);
            x.setHealth(x.getMaxHealth());
        }
        weak.setHealth(8);
        h.assertTrue("lotus_no_root".equals(RootTest.raiseProblem(new Cultivation())), "needs a root");
        RootTest.beginWash(p);
        RootTest.beginWash(weak);
        h.assertTrue("lotus_already".equals(RootTest.raiseProblem(CultivationLogic.get(p))), "one at a time");
        h.onEachTick(() -> { CultivationLogic.tick(p); CultivationLogic.tick(weak); });
        h.runAfterDelay(200, () -> {
            h.assertTrue(p.isAlive() && p.getHealth() < 0.35F * p.getMaxHealth(), "it must hurt, but a healthy body survives, health " + p.getHealth());
            h.assertTrue(CultivationLogic.get(p).grade() == RootGrade.YELLOW, "one grade higher");
            h.assertTrue(!weak.isAlive() && CultivationLogic.get(weak).grade() == RootGrade.WASTE, "the weak do not survive it");
            CultivationLogic.get(p).setGrade(RootGrade.WASTE);
            Pill.MARROW_CLEANSING.apply(p, Quality.COMMON);
            h.assertTrue(CultivationLogic.get(p).grade() == RootGrade.WASTE || CultivationLogic.get(p).root().isMutant(), "a common pill does not raise");
            CultivationLogic.get(p).setGrade(RootGrade.YELLOW);
            Pill.MARROW_CLEANSING.apply(p, Quality.HEAVENLY);
            h.assertTrue(CultivationLogic.get(p).grade() == RootGrade.BLACK, "a heavenly pill lifts poor roots");
            weak.server.getPlayerList().remove(weak);
            done(h, p);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void fusedTechniquesWork(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        Cultivation c = CultivationLogic.get(p);
        c.setRoots(SpiritRoot.METAL, List.of(SpiritRoot.FIRE, SpiritRoot.WATER, SpiritRoot.WOOD, SpiritRoot.EARTH));
        CultivationLogic.advance(p, Realm.QI_AWAKENING, 0);
        h.assertTrue(!Techniques.learn(p, Technique.WILDFIRE), "no scroll teaches it");
        Technique[] all = {Technique.WILDFIRE, Technique.MAGMA_BURST, Technique.MIRROR_BLADES, Technique.VERDANT_TIDE, Technique.GOLDEN_BELL};
        Zombie[] zombie = new Zombie[1];
        for (int i = 0; i < all.length; i++) {
            Technique t = all[i];
            h.runAfterDelay(1 + i * 24, () -> {
                Vec3 pos = h.absoluteVec(new Vec3(4.5, 2, 2.5));
                p.moveTo(pos.x, pos.y, pos.z, 0, 0);
                p.setYHeadRot(0);
                zombie[0] = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 5));
                zombie[0].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(79);
                zombie[0].setHealth(79);
                h.assertTrue(c.knows(t), t + " should have opened by itself");
                if (c.slot(0) != t) c.assign(0, t);
                c.setQi(c.maxQi());
                Techniques.use(p, 0);
                h.assertTrue(c.cooldown(t) > 0, t + " was not used");
            });
            h.runAfterDelay(22 + i * 24, () -> {
                Techniques.clearOngoing(p);
                h.assertTrue(t == Technique.GOLDEN_BELL ? p.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE) : zombie[0].getHealth() < 79, t + " did nothing");
                zombie[0].discard();
            });
        }
        h.runAfterDelay(130, () -> done(h, p));
    }

    /** Every fifth sword falls on the target: four of twenty, the others by chance. Under a roof too. */
    @GameTest(template = ARENA, timeoutTicks = 120)
    public static void swordRainHitsWhoStandsStill(GameTestHelper h) { swordRain(h, 0); }

    /** In a tunnel two blocks high and in a room three blocks high. */
    @GameTest(template = ARENA, timeoutTicks = 120)
    public static void swordRainHitsInTunnels(GameTestHelper h) { swordRain(h, 4); }
    @GameTest(template = ARENA, timeoutTicks = 120)
    public static void swordRainHitsInRooms(GameTestHelper h) { swordRain(h, 5); }

    /** What looks for its enemy itself takes the one that is being fought, not whoever stands around, and does not throw them out of reach. */
    @GameTest(template = ARENA, batch = "techniques", timeoutTicks = 200)
    public static void techniquesStayWithTheirEnemy(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5);
        CultivationLogic.advance(p, Realm.QI_AWAKENING, 0);
        var foe = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(7, 2, 7));
        var near = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 2, 1));
        var cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 2, 7));
        for (net.minecraft.world.entity.LivingEntity e : java.util.List.of(foe, near, cow)) {
            e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            e.setHealth(1000);
        }
        p.setYHeadRot(180); // looks away from it
        p.setLastHurtMob(foe);
        h.assertTrue(Techniques.enemyFor(p, 22) == foe, "means " + Techniques.enemyFor(p, 22));
        p.setLastHurtMob(null);
        cow.setHealth(1000);
        h.assertTrue(Techniques.enemyFor(p, 22) != cow, "means a cow");
        p.setLastHurtMob(foe);
        Vec3 before = foe.position();
        for (int i = 0; i < 10; i++) Techniques.hit(new Techniques.Cast(p, Technique.QI_PALM, 2, SpiritRoot.METAL, 0), foe);
        h.runAfterDelay(20, () -> {
            h.assertTrue(foe.getHealth() < 1000 && foe.position().distanceTo(before) < 1.5, "thrown " + foe.position().distanceTo(before) + " blocks");
            h.assertTrue(near.getHealth() == 1000 && cow.getHealth() == 1000, "somebody else was hit");
            Techniques.cast(new Techniques.Cast(p, Technique.NINE_SUNS, 1, SpiritRoot.METAL, 0));
        });
        float[] left = {0};
        h.runAfterDelay(30, () -> left[0] = foe.getHealth());
        h.runAfterDelay(140, () -> {
            float lost = left[0] - foe.getHealth(), others = Math.max(1000 - near.getHealth(), 1000 - cow.getHealth());
            h.assertTrue(lost > 0 && lost > others * 2, "the enemy lost " + lost + ", somebody else " + others);
            Techniques.clearOngoing(p);
            done(h, p);
        });
    }

    private static void swordRain(GameTestHelper h, int roof) {
        if (roof > 0) for (int x = 2; x < 7; x++) for (int z = 2; z < 7; z++) h.setBlock(new BlockPos(x, roof, z), net.minecraft.world.level.block.Blocks.STONE);
        ServerPlayer p = player(h, 4.5, 2.5);
        CultivationLogic.advance(p, Realm.QI_AWAKENING, 0);
        var husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 2, 4)); // does not burn in the sun
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        husk.setHealth(1000);
        p.setYHeadRot(0);
        Techniques.cast(new Techniques.Cast(p, Technique.SWORD_RAIN, 2, SpiritRoot.METAL, 0));
        float[] last = {1000};
        int[] hits = {0};
        h.onEachTick(() -> {
            if (husk.getHealth() < last[0]) hits[0]++;
            last[0] = husk.getHealth();
        });
        h.runAfterDelay(70, () -> {
            h.assertTrue(hits[0] >= 3, "only " + hits[0] + " swords have hit"); // four, but two may hit in the same moment
            done(h, p);
        });
    }

    /** Every technique can be used, by people and by others, and does something. In a batch of its own, because some of them reach far. */
    @GameTest(template = ARENA, batch = "techniques", timeoutTicks = 6000)
    public static void everyTechniqueDoesSomething(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        Cultivation c = CultivationLogic.get(p);
        CultivationLogic.advance(p, Realm.QI_AWAKENING, 0);
        c.setRoot(SpiritRoot.LIGHTNING); // no fire that burns on, no healing
        int at = 5;
        for (Technique t : Technique.values()) {
            if (t.isMovement()) continue;
            Zombie[] zombie = new Zombie[1];
            h.runAfterDelay(at, () -> {
                Techniques.clearOngoing(p);
                p.removeAllEffects();
                Vec3 pos = h.absoluteVec(new Vec3(4.5, 2, 2.5));
                p.moveTo(pos.x, pos.y, pos.z, 0, 0);
                p.setYHeadRot(0);
                p.setOnGround(true);
                c.setQi(0);
                p.setHealth(4);
                zombie[0] = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
                zombie[0].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
                zombie[0].setHealth(1000);
                Techniques.cast(new Techniques.Cast(p, t, 2, SpiritRoot.LIGHTNING, 0));
            });
            int last = switch (t) { case AZURE_DRAGON, DOMAIN -> 90; case NINE_SUNS -> 105; case TURTLE_BREATH, STAR_FALL, WORLD_TURNING, VOID_SWALLOW, SWORD_ARRAY, SWORD_RAIN -> 62; default -> 32; };
            h.runAfterDelay(at + last, () -> {
                boolean helps = !p.getActiveEffects().isEmpty() || c.qi() > 5 || p.getHealth() > 5, slows = zombie[0].hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
                h.assertTrue(t.damage > 0 ? zombie[0].getHealth() < 1000 : helps || slows, t + " did nothing");
                h.assertTrue(net.minecraft.locale.Language.getInstance().has("technique.endlessheavens." + t.getSerializedName() + ".text"), t + " has no text");
                zombie[0].discard();
                Techniques.clearOngoing(p);
            });
            at += last + 2;
        }
        h.runAfterDelay(at + 5, () -> done(h, p));
    }

    /** What comes flying goes back to its owner. */
    @GameTest(template = ARENA, batch = "techniques", timeoutTicks = 100)
    public static void cloudHandsTurnArrows(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        Techniques.cast(new Techniques.Cast(p, Technique.CLOUD_HANDS, 1, SpiritRoot.WATER, 0));
        Zombie archer = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 7));
        var arrow = new net.minecraft.world.entity.projectile.Arrow(h.getLevel(), archer, new ItemStack(net.minecraft.world.item.Items.ARROW), null);
        arrow.setPos(p.getX(), p.getY() + 1.2, p.getZ() + 3.4);
        arrow.setDeltaMovement(0, 0, -0.6);
        h.getLevel().addFreshEntity(arrow);
        h.runAfterDelay(4, () -> {
            h.assertTrue(arrow.getDeltaMovement().z > 0 && arrow.getOwner() == p, "the arrow flies on");
            h.assertTrue(p.getHealth() == p.getMaxHealth(), "it has hit");
            archer.discard();
            arrow.discard();
            Techniques.clearOngoing(p);
            done(h, p);
        });
    }

    /** What a pill says is what it does, for every quality. */
    @GameTest(template = ARENA)
    public static void pillsSayWhatTheyDo(GameTestHelper h) {
        h.assertTrue(Pill.QI_GATHERING.description(Quality.COMMON).getString().contains(Cultivation.count(400)) && Pill.QI_GATHERING.description(Quality.HEAVENLY).getString().contains(Cultivation.count(30000)), "the Qi Gathering Pill lies: " + Pill.QI_GATHERING.description(Quality.HEAVENLY).getString());
        for (Pill pill : Pill.values()) for (Quality q : Quality.values()) h.assertTrue(!pill.description(q).getString().contains("%") || pill.description(q).getString().matches(".*\\d%.*"), pill + " has a gap in its text: " + pill.description(q).getString());
        h.succeed();
    }

    /** A constitution shows at the stone, grows with the body and survives saving. */
    @GameTest(template = ARENA)
    public static void constitutionsGrow(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        Cultivation c = CultivationLogic.get(p);
        for (var kind : dev.endlessheavens.cultivation.Constitution.values()) {
            c.setConstitution(kind);
            if (kind.isSpecial()) h.assertTrue(kind.bonuses.length > 0, kind + " does nothing");
            for (var bonus : kind.bonuses) h.assertTrue(Math.abs(bonus.amount()) > 0, kind + " has an empty bonus");
        }
        c.setConstitution(dev.endlessheavens.cultivation.Constitution.IRON_BONES);
        var bonus = c.constitution().bonuses[0];
        double weak = dev.endlessheavens.cultivation.Constitution.share(0), strong = dev.endlessheavens.cultivation.Constitution.share(1e6F);
        h.assertTrue(strong > weak && weak > 0, "a stronger body should wake more of it");
        Cultivation copy = Cultivation.load(c.save());
        h.assertTrue(copy.constitution() == c.constitution(), "the constitution is lost when saving");
        h.assertTrue(bonus != null, "no bonus");
        done(h, p);
    }

    /** Treasures: a sect sells to its own people for contribution, a city to everybody. */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void pedestalsSellTreasures(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        BlockPos a = new BlockPos(3, 2, 4), b = new BlockPos(5, 2, 4);
        for (BlockPos pos : List.of(a, b)) h.setBlock(pos, dev.endlessheavens.block.FurnitureBlocks.PEDESTAL.get());
        dev.endlessheavens.block.PedestalEntity city = h.getBlockEntity(a), sect = h.getBlockEntity(b);
        city.sell(2, null);
        sect.sell(1, Sect.AZURE_CLOUD);
        h.runAfterDelay(60, () -> {
            h.assertTrue(!city.item().isEmpty() && !sect.item().isEmpty() && city.price() > 0 && sect.price() > 0, "the pedestals stay empty");
            Trading.openTreasure(p, sect);
            h.assertTrue(Shop.goods(p).getFirst().most() == 0, "strangers cannot buy from a sect");
            ItemStack wanted = city.item().copy();
            Trading.openTreasure(p, city);
            Shop.buy(p, 0, 1);
            h.assertTrue(!city.item().isEmpty(), "bought without a single stone");
            for (int left = city.price(); left > 0; left -= 64) p.getInventory().add(new ItemStack(ModItems.SPIRIT_STONE.get(), Math.min(64, left)));
            Trading.openTreasure(p, city);
            Shop.buy(p, 0, 1);
            h.assertTrue(city.item().isEmpty() && p.getInventory().countItem(wanted.getItem()) >= 1 && dev.endlessheavens.item.Purse.count(p) == 0, "the treasure was not sold properly");
            done(h, p);
        });
    }

    /** Whoever kneels on a cushion meditates, whoever sits on a chair just sits. */
    @GameTest(template = ARENA)
    public static void seatsKnowTheirUse(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        for (String name : List.of("red_cushion", "official_chair", "dragon_throne", "long_bench")) {
            BlockPos pos = new BlockPos(4, 2, 4);
            h.setBlock(pos, BuiltInRegistries.BLOCK.get(EndlessHeavens.id(name)));
            h.useBlock(pos, p);
            h.assertTrue(p.isPassenger(), "nobody sits on " + name);
            h.assertTrue(CultivationLogic.isMeditating(p) == name.endsWith("cushion"), name + " is used the wrong way");
            var seat = p.getVehicle();
            p.stopRiding();
            seat.discard();
        }
        done(h, p);
    }

    /** Sites are turned towards their gate: whatever looks somewhere has to turn with them. */
    @GameTest(template = ARENA)
    public static void everythingTurnsWithItsBuilding(GameTestHelper h) {
        var wrong = new java.util.ArrayList<String>();
        for (var block : BuiltInRegistries.BLOCK) {
            if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(EndlessHeavens.MODID)) continue;
            for (var property : block.defaultBlockState().getProperties()) {
                if (!(property instanceof net.minecraft.world.level.block.state.properties.DirectionProperty facing) || !facing.getPossibleValues().contains(net.minecraft.core.Direction.EAST)) continue;
                var turned = block.defaultBlockState().setValue(facing, net.minecraft.core.Direction.NORTH).rotate(h.getLevel(), h.absolutePos(BlockPos.ZERO), net.minecraft.world.level.block.Rotation.CLOCKWISE_90);
                if (turned.getValue(facing) != net.minecraft.core.Direction.EAST) wrong.add(BuiltInRegistries.BLOCK.getKey(block).getPath());
            }
        }
        h.assertTrue(wrong.isEmpty(), "these do not turn: " + wrong);
        h.succeed();
    }

    // --- Arrays, seals, teleportation, cracks ---

    private static final BlockPos PLATE = new BlockPos(4, 2, 4);

    /** Lays an array the way a player does, and feeds it. */
    private static dev.endlessheavens.array.ArrayEntity lay(GameTestHelper h, ServerPlayer p, dev.endlessheavens.array.ArrayKind kind, Quality q, BlockPos at, int stones) {
        ItemStack stack = q.on(kind.stack());
        BlockPos ground = h.absolutePos(at.below());
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.upFromBottomCenterOf(ground, 1), net.minecraft.core.Direction.UP, ground, false);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        stack.useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
        h.assertTrue(h.getLevel().getBlockEntity(h.absolutePos(at)) instanceof dev.endlessheavens.array.ArrayEntity, kind + " cannot be laid");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stones == 0 ? ItemStack.EMPTY : new ItemStack(ModItems.SPIRIT_STONE.get(), stones));
        for (int i = 0; i < stones; i++) h.useBlock(at, p);
        h.assertTrue(p.getMainHandItem().isEmpty(), kind + " leaves stones: " + p.getMainHandItem());
        return (dev.endlessheavens.array.ArrayEntity) h.getLevel().getBlockEntity(h.absolutePos(at));
    }

    /** Figures are drawn with one brush: no line twice, and nothing in the way of a line. */
    @GameTest(template = ARENA)
    public static void figuresCanBeDrawn(GameTestHelper h) {
        for (var glyph : dev.endlessheavens.craft.Glyph.values()) {
            int[] f = glyph.figure;
            var lines = new java.util.HashSet<String>();
            for (int i = 1; i < f.length; i++) {
                h.assertTrue(lines.add(Math.min(f[i], f[i - 1]) + "-" + Math.max(f[i], f[i - 1])), glyph + " draws a line twice");
                for (int n : f) if (n != f[i] && n != f[i - 1]) h.assertTrue(dev.endlessheavens.craft.Inscribing.distance(dev.endlessheavens.craft.Inscribing.nodeX(n), dev.endlessheavens.craft.Inscribing.nodeY(n), f[i - 1], f[i]) > 0.09F, glyph + " runs over a point: " + n);
            }
            h.assertTrue(!glyph.stack(1).isEmpty() && !glyph.cost.get().items().isEmpty(), glyph + " is made of nothing");
        }
        h.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 200, batch = "arrayswork")
    public static void arraysWork(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        var array = lay(h, p, dev.endlessheavens.array.ArrayKind.BINDING, Quality.FINE, PLATE, 2);
        h.assertTrue(array.stonesLeft() == 2 && array.quality() == Quality.FINE, "fed with 2 but holds " + array.stonesLeft());
        var enemy = h.spawn(EntityType.HUSK, new BlockPos(6, 2, 5));
        h.runAfterDelay(45, () -> {
            h.assertTrue(h.getBlockState(PLATE).getValue(dev.endlessheavens.array.ArrayBlock.LIT), "it does not run");
            h.assertTrue(enemy.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "the enemy walks as it likes");
            h.assertFalse(p.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "the array binds its own master");
            h.useBlock(PLATE, p); // off
            var drops = h.getBlockState(PLATE).getDrops(new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel()).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, p.position())
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, ItemStack.EMPTY).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY, array));
            h.assertTrue(Quality.of(drops.getFirst()) == Quality.FINE && drops.size() == 2, "the plate loses its quality or its stones: " + drops);
        });
        h.runAfterDelay(100, () -> {
            h.assertFalse(h.getBlockState(PLATE).getValue(dev.endlessheavens.array.ArrayBlock.LIT), "it cannot be switched off");
            enemy.discard();
            done(h, p);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 200, batch = "arrayshealandkill")
    public static void arraysHealAndKill(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        CultivationLogic.advance(p, Realm.GOLDEN_CORE, 0);
        p.setHealth(4);
        lay(h, p, dev.endlessheavens.array.ArrayKind.HEALING, Quality.COMMON, PLATE, 1);
        lay(h, p, dev.endlessheavens.array.ArrayKind.KILLING, Quality.HEAVENLY, new BlockPos(2, 2, 4), 1);
        float food = p.getHealth();
        var enemy = h.spawn(EntityType.HUSK, new BlockPos(6, 2, 6));
        h.runAfterDelay(90, () -> {
            h.assertTrue(p.getHealth() > food + 1, "nobody is healed: " + p.getHealth());
            h.assertTrue(!enemy.isAlive() || enemy.getHealth() < enemy.getMaxHealth(), "nobody is hurt");
            enemy.discard();
            done(h, p);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 200, batch = "barriershold")
    public static void barriersHold(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5), stranger = player(h, 5.5, 5.5);
        lay(h, p, dev.endlessheavens.array.ArrayKind.BARRIER, Quality.COMMON, PLATE, 1);
        BlockPos wall = new BlockPos(3, 2, 6);
        h.setBlock(wall, net.minecraft.world.level.block.Blocks.DIRT);
        Vec3 out = h.absoluteVec(new Vec3(4.5, 40, 4.5));
        var arrow = new net.minecraft.world.entity.projectile.Arrow(EntityType.ARROW, h.getLevel());
        h.runAfterDelay(25, () -> {
            h.assertFalse(stranger.gameMode.destroyBlock(h.absolutePos(wall)), "a stranger digs inside a barrier");
            h.assertTrue(p.gameMode.destroyBlock(h.absolutePos(wall)), "the barrier stops its own master");
            arrow.moveTo(out);
            arrow.setDeltaMovement(0, -2, 0);
            h.getLevel().addFreshEntity(arrow);
        });
        h.runAfterDelay(70, () -> {
            h.assertTrue(arrow.isRemoved(), "an arrow flies through at " + arrow.position());
            h.getLevel().getServer().getPlayerList().remove(stranger);
            done(h, p);
        });
    }

    @GameTest(template = ARENA)
    public static void chestsCanBeSealed(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5), thief = player(h, 3.5, 2.5);
        h.setBlock(PLATE, dev.endlessheavens.block.FurnitureBlocks.CHESTS.getFirst().get());
        ItemStack script = Quality.FINE.on(new ItemStack(ModItems.SEALING_SCRIPT.get()));
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, script);
        BlockPos at = h.absolutePos(PLATE);
        script.onItemUseFirst(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(at.getCenter(), net.minecraft.core.Direction.UP, at, false)));
        var chest = (dev.endlessheavens.block.TreasureChestBlock.Entity) h.getLevel().getBlockEntity(at);
        h.assertTrue(chest.seal() == 3 && script.isEmpty(), "sealed with " + chest.seal());
        h.useBlock(PLATE, thief);
        h.assertTrue(thief.containerMenu == thief.inventoryMenu, "a thief opens it");
        h.assertTrue(h.getBlockState(PLATE).getDestroyProgress(thief, h.getLevel(), at) == 0, "a thief smashes it");
        h.useBlock(PLATE, p);
        h.assertTrue(p.containerMenu != p.inventoryMenu, "the owner cannot open it");
        p.closeContainer();
        h.getLevel().getServer().getPlayerList().remove(thief);
        done(h, p);
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void arraysCarryPeople(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        BlockPos from = new BlockPos(2, 2, 2), to = new BlockPos(6, 2, 6);
        lay(h, p, dev.endlessheavens.array.ArrayKind.TELEPORT, Quality.COMMON, to, 0);
        lay(h, p, dev.endlessheavens.array.ArrayKind.TELEPORT, Quality.COMMON, from, 0);
        p.getInventory().add(new ItemStack(ModItems.SPIRIT_STONE.get(), 5));
        h.runAfterDelay(5, () -> {
            p.teleportTo(h.absoluteVec(new Vec3(2.5, 2.13, 2.5)).x, h.absoluteVec(new Vec3(2.5, 2.13, 2.5)).y, h.absoluteVec(new Vec3(2.5, 2.13, 2.5)).z);
            h.assertTrue(dev.endlessheavens.array.Portals.known(p, h.absolutePos(from)).size() == 1, "it knows " + dev.endlessheavens.array.Portals.known(p, h.absolutePos(from)).size() + " places");
            h.useBlock(from, p);
            h.assertTrue(dev.endlessheavens.map.WorldMap.ways(p).size() == 1, "the map shows " + dev.endlessheavens.map.WorldMap.ways(p).size() + " ways");
            dev.endlessheavens.map.WorldMap.travel(p, dev.endlessheavens.map.WorldMap.ways(p).getFirst());
        });
        h.runAfterDelay(80, () -> {
            h.assertTrue(p.position().distanceTo(h.absoluteVec(new Vec3(6.5, 2.13, 6.5))) < 1.5, "not there but at " + h.relativeVec(p.position()));
            h.assertTrue(dev.endlessheavens.item.Purse.count(p) == 4, "paid with " + dev.endlessheavens.item.Purse.count(p) + " left");
            h.destroyBlock(to);
            h.assertTrue(dev.endlessheavens.array.Portals.known(p, h.absolutePos(from)).isEmpty(), "a broken array is still known");
            h.destroyBlock(from);
            done(h, p);
        });
    }

    /** Quality has to be worth something, wherever it is written on. */
    @GameTest(template = ARENA)
    public static void qualityMatters(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 2.5);
        double[] damage = new double[4];
        for (Quality q : Quality.values()) {
            ItemStack sword = q.on(WeaponItem.Kind.SWORD.stack());
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);
            damage[q.ordinal()] = WeaponItem.Kind.SWORD.stack().isEmpty() ? 0 : sword.getAttributeModifiers().compute(1, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            for (var pill : Pill.values()) h.assertFalse(pill.stack(q, 1).getHoverName().getString().isEmpty(), "no name");
        }
        h.assertTrue(damage[0] < damage[1] && damage[1] < damage[2] && damage[2] < damage[3], "swords are all the same: " + java.util.Arrays.toString(damage));
        done(h, p);
    }

    /** Armor grows like weapons do, a whole set does more, and the forge can work on it. */
    @GameTest(template = ARENA)
    public static void spiritArmor(GameTestHelper h) {
        ServerPlayer p = player(h, 4, 4);
        var cloud = dev.endlessheavens.craft.RobeItem.Piece.COMMON.stream().filter(q -> q.set() == dev.endlessheavens.craft.RobeItem.Set.CLOUD).toList();
        double before = dev.endlessheavens.craft.RobeItem.techniqueBonus(p);
        for (var q : cloud) p.setItemSlot(q.type().getSlot(), q.stack());
        h.assertTrue(dev.endlessheavens.craft.RobeItem.wearsAll(p, dev.endlessheavens.craft.RobeItem.Set.CLOUD), "four pieces should be a set");
        h.assertTrue(dev.endlessheavens.craft.RobeItem.techniqueBonus(p) > before + 0.1, "the set should help techniques");
        h.assertValueEqual(dev.endlessheavens.craft.RobeItem.halo(p), 0, "halo of new clothes");
        WeaponItem.feed(p, 1000);
        ItemStack robe = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
        h.assertTrue(WeaponItem.soul(robe).isRipe(), "worn armor should learn from victories");
        for (ItemStack s : p.getArmorSlots()) {
            h.assertTrue(!s.isDamageableItem(), "spirit armor should not wear out");
            s.set(ModItems.SOUL.get(), new dev.endlessheavens.craft.WeaponSoul(3, 0, 8));
        }
        h.assertTrue(dev.endlessheavens.craft.RobeItem.halo(p) != 0, "a whole set of the highest grade should shine");
        // However good it is, armor stays within what the game can count.
        double most = 0;
        for (var q : dev.endlessheavens.craft.RobeItem.Piece.COMMON) if (q.set() == dev.endlessheavens.craft.RobeItem.Set.MOUNTAIN) {
            ItemStack s = Quality.HEAVENLY.on(q.stack());
            double plain = q.stack().getAttributeModifiers().compute(0, q.type().getSlot());
            s.set(ModItems.SOUL.get(), new dev.endlessheavens.craft.WeaponSoul(3, 5000, 8));
            var sum = new double[1];
            s.forEachModifier(q.type().getSlot(), (a, m) -> { if (a.is(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR)) sum[0] += m.amount(); });
            h.assertTrue(plain > 0 && sum[0] > 0, "no protection from " + q.id());
            most += sum[0];
        }
        h.assertTrue(most > 24 && most < 33, "the best armor protects with " + most);
        // The forge
        Recipe first = new Recipe(Craft.SMITHING, Recipe.WEAPONS);
        h.assertValueEqual(first.key(), "robe/cloud_helmet", "first recipe after the weapons");
        h.assertValueEqual(Recipe.all(Craft.SMITHING, p).size(), Recipe.WEAPONS + 12, "recipes of a smith");
        Workshop.done(p, first, Method.PROPER, 95, 0, ItemStack.EMPTY);
        h.assertTrue(p.getInventory().contains(s -> s.is(ModItems.ROBES.get(cloud.get(0)).get()) && Quality.of(s) == Quality.HEAVENLY && s.has(ModItems.MAKER.get())), "no crown was made");
        ItemStack held = cloud.get(1).stack();
        held.set(ModItems.SOUL.get(), new dev.endlessheavens.craft.WeaponSoul(0, 1000, 0));
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        h.assertTrue(first.shape(p).length > 0 && new Recipe(Craft.SMITHING, Recipe.UPGRADE).shape(p).length > 0, "nothing to strike");
        Workshop.done(p, new Recipe(Craft.SMITHING, Recipe.UPGRADE), Method.HIRED, 70, 0, held);
        h.assertValueEqual(WeaponItem.soul(held).grade(), 1, "grade of a raised robe");
        for (var sect : dev.endlessheavens.sect.Sect.values()) h.assertTrue(dev.endlessheavens.craft.RobeItem.Piece.of(sect).stack().getItem() instanceof dev.endlessheavens.craft.Forged f && f.isTreasure(), "no treasure for " + sect);
        h.succeed();
    }

    /** Blows against a whole set: scales cut back, the mountain takes less. */
    @GameTest(template = ARENA)
    public static void armorSets(GameTestHelper h) {
        float[] lost = new float[2];
        for (int i = 0; i < 2; i++) {
            var husk = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new BlockPos(2 + 3 * i, 2, 4));
            var other = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new BlockPos(2 + 3 * i, 2, 6));
            var set = i == 0 ? dev.endlessheavens.craft.RobeItem.Set.TIDE : dev.endlessheavens.craft.RobeItem.Set.MOUNTAIN;
            for (var q : dev.endlessheavens.craft.RobeItem.Piece.COMMON) if (q.set() == set) husk.setItemSlot(q.type().getSlot(), q.stack());
            float before = other.getHealth(), own = husk.getHealth();
            husk.hurt(h.getLevel().damageSources().mobAttack(other), 10);
            lost[i] = own - husk.getHealth();
            h.assertTrue(lost[i] > 0, "nothing hurts " + set);
            h.assertTrue(i == 0 == other.getHealth() < before, "thorns of " + set);
        }
        h.succeed();
    }
}
