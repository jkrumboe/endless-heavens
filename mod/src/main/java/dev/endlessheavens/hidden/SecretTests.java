package dev.endlessheavens.hidden;

import static dev.endlessheavens.clan.ClanTests.*;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.TreasureChestBlock;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.QiDensity;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.Soul;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.entity.DivineBeast;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.item.BeastCore;
import dev.endlessheavens.item.DivineTrophy;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.Rank;
import dev.endlessheavens.sect.Sect;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.sect.SectSeats;
import dev.endlessheavens.sect.Standing;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Cores, divine beasts, hidden places, other sects and the amounts of Qi. */
@GameTestHolder(EndlessHeavens.MODID)
@PrefixGameTestTemplate(false)
public class SecretTests {
    @GameTest(template = "arena")
    public static void everyCoreIsDifferent(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.GOLDEN_CORE);
        Cultivation c = CultivationLogic.get(p);
        Set<Integer> looks = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (SpiritRoot e : SpiritRoot.values()) {
            ItemStack core = BeastCore.of(e, Realm.GOLDEN_CORE, false, 1);
            looks.add(BeastCore.look(core));
            names.add(core.getHoverName().getString());
        }
        ItemStack divine = BeastCore.of(SpiritRoot.FIRE, Realm.GOLDEN_CORE, true, 1);
        looks.add(BeastCore.look(divine));
        names.add(divine.getHoverName().getString());
        check(looks.size() == SpiritRoot.values().length + 1 && names.size() == looks.size() && names.stream().noneMatch(n -> n.contains("endlessheavens")), "cores that cannot be told apart: " + names);
        check(BeastCore.price(BeastCore.of(SpiritRoot.FIRE, Realm.GOLDEN_CORE, false, 1)) > BeastCore.price(BeastCore.of(SpiritRoot.FIRE, Realm.BODY_TEMPERING, false, 1)), "an old core costs no more than a young one");
        float[] gained = new float[2], harmed = new float[2];
        for (int i = 0; i < 2; i++) {
            c.set(Realm.GOLDEN_CORE, 0);
            c.setRoot(i == 0 ? SpiritRoot.FIRE : SpiritRoot.WATER);
            c.setQi(0);
            c.setDeviation(0);
            float before = c.progress();
            p.setItemInHand(InteractionHand.MAIN_HAND, BeastCore.of(SpiritRoot.FIRE, Realm.GOLDEN_CORE, false, 2));
            p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
            check(c.qi() > 0 && p.getMainHandItem().getCount() == 1, "the core gives nothing");
            check(p.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE), "fire leaves no gift");
            gained[i] = c.progress() - before;
            harmed[i] = c.deviation();
        }
        check(gained[0] > gained[1] && harmed[0] == 0 && harmed[1] > 0, "the own element is no better: " + gained[0] + " " + gained[1] + " " + harmed[0] + " " + harmed[1]);
        ItemStack old = new ItemStack(ModItems.BEAST_CORE.get()); // from a chest of an older world
        check(BeastCore.look(old) == 0 && !old.getHoverName().getString().contains("endlessheavens"), "old cores have lost their name");
        bye(h, p);
    }

    @GameTest(template = "arena")
    public static void trophiesBlessOnce(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.GOLDEN_CORE);
        Cultivation c = CultivationLogic.get(p);
        check(DivineTrophy.ALL.size() == 3, "three beasts, " + DivineTrophy.ALL.size() + " trophies");
        for (DivineTrophy t : DivineTrophy.ALL) {
            double before = c.stat(t.bonus.stat());
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(t, 2));
            for (int i = 0; i < 2; i++) p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
            check(Math.abs(c.stat(t.bonus.stat()) - before - t.bonus.amount()) < 1e-6, t + " blesses " + (c.stat(t.bonus.stat()) - before));
            check(Math.abs(Cultivation.load(c.save()).stat(t.bonus.stat()) - c.stat(t.bonus.stat())) < 1e-6, t + " is forgotten");
        }
        bye(h, p);
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void divineBeastsFightTheirOwnWay(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.GOLDEN_CORE);
        ServerLevel level = h.getLevel();
        for (SpiritBeast.Kind kind : SpiritBeast.Kind.values()) {
            if (!kind.isDivine()) continue;
            DivineBeast b = (DivineBeast) EndlessHeavens.BEASTS.get(kind).get().create(level);
            Vec3 at = h.absoluteVec(new Vec3(6, 2, 6));
            b.moveTo(at.x, at.y, at.z, 0, 0);
            b.setRealm(Realm.GOLDEN_CORE);
            level.addFreshEntity(b);
            check(!b.isAwake() && !b.canYield(), kind + " is awake or can be tamed");
            float full = b.getMaxHealth();
            check(full > 600, kind + " has only " + full + " health");
            b.hurt(p.damageSources().playerAttack(p), 1);
            check(b.isAwake(), kind + " sleeps through a blow");
            hit(b, p, full * 0.55F);
            switch (kind) {
                case BLACK_TORTOISE -> {
                    check(b.isSafe(), "the tortoise stays outside");
                    float before = b.getHealth();
                    hit(b, p, 100);
                    check(before - b.getHealth() < 30 && before > b.getHealth(), "the shell lets everything through: " + (before - b.getHealth()));
                }
                case WHITE_TIGER -> check(b.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED), "wounds do not make the tiger wild");
                default -> {
                    hit(b, p, full * 3);
                    check(b.isAlive() && b.isSafe() && b.getHealth() > full * 0.3F, "no phoenix rises");
                    hit(b, p, full * 3);
                    check(b.isAlive(), "the ashes can be killed");
                }
            }
            while (b.isSafe()) b.customServerAiStep();
            for (int i = 0; i < 6 && b.isAlive(); i++) { hit(b, p, full * 9); while (b.isSafe()) b.customServerAiStep(); }
            check(!b.isAlive(), kind + " cannot be defeated");
            List<ItemStack> loot = level.getEntitiesOfClass(ItemEntity.class, b.getBoundingBox().inflate(4)).stream().map(ItemEntity::getItem).toList();
            check(loot.stream().anyMatch(s -> s.getItem() instanceof DivineTrophy t && t.beast == kind), kind + " leaves no trophy");
            check(loot.stream().anyMatch(s -> BeastCore.core(s) != null && BeastCore.core(s).divine()), kind + " leaves no divine core");
            level.getEntitiesOfClass(ItemEntity.class, b.getBoundingBox().inflate(6)).forEach(net.minecraft.world.entity.Entity::discard);
            b.discard();
        }
        check(CultivationLogic.get(p).hasDiscovered("divine_beast"), "nobody writes it down");
        bye(h, p);
    }
    private static void hit(DivineBeast b, ServerPlayer p, float amount) {
        b.invulnerableTime = 0;
        b.hurt(p.damageSources().playerAttack(p), amount * b.toughness()); // some have more health than Minecraft allows
    }

    @GameTest(template = "arena")
    public static void theWeakSeeNothing(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = player(h, Realm.BODY_TEMPERING);
        Cultivation c = CultivationLogic.get(p);
        Veil v = Veil.raise(level, h.absolutePos(new BlockPos(6, 2, 6)), "veil/test", Veil.Kind.TREASURE, SmallWorlds.Kind.PEACH, 2, false);
        v.moveTo(v.getX() + 30, v.getY(), v.getZ());
        for (int i = 0; i < 100; i++) HiddenPlaces.feel(p, v);
        check(!c.hasDiscovered("veil/test") && v.visibleTo(p) == 0, "somebody weak sees it from afar");
        c.set(Realm.QI_TRANSFORMATION, 0);
        HiddenPlaces.feel(p, v);
        check(!c.hasDiscovered("veil/test") && c.hasDiscovered("near/veil/test"), "an equal should only feel that something is wrong");
        c.set(Realm.GOLDEN_CORE, 0);
        check(v.visibleTo(p) > 0.3F, "an array this weak still hides from them");
        HiddenPlaces.feel(p, v);
        check(c.hasDiscovered("veil/test") && v.visibleTo(p) == 1, "the strong do not sense it");
        v.moveTo(p.getX(), p.getY(), p.getZ());
        c.set(Realm.BODY_TEMPERING, 0);
        Veil other = Veil.raise(level, p.blockPosition(), "veil/luck", Veil.Kind.TREASURE, SmallWorlds.Kind.PEACH, 3, false);
        for (int i = 0; i < 200; i++) HiddenPlaces.feel(p, other);
        check(c.hasDiscovered("veil/luck"), "no luck in two hundred tries");
        v.discard();
        other.discard();
        c.standing.tracked = null;
        bye(h, p);
    }

    @GameTest(template = "arena")
    public static void aHiddenTreasureStandsInTheLight(GameTestHelper h) {
        BlockPos at = h.getLevel().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, h.absolutePos(new BlockPos(5, 2, 5)));
        HiddenPlaces.court(h.getLevel(), at, 2);
        check(BlockPos.betweenClosedStream(at.offset(-1, -3, -1), at.offset(1, 4, 1)).anyMatch(q -> h.getLevel().getBlockEntity(q) instanceof TreasureChestBlock.Entity), "there is no treasure");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void theWorldHidesEnough(GameTestHelper h) {
        int treasures = 0, worlds = 0, lairs = 0, none = 0;
        for (int x = 0; x < 40; x++) for (int z = 0; z < 40; z++) {
            HiddenPlaces.Spot s = HiddenPlaces.in(h.getLevel(), x, z);
            check(java.util.Objects.equals(s, HiddenPlaces.in(h.getLevel(), x, z)), "the place moves");
            if (s == null) none++;
            else if (s.kind() == Veil.Kind.TREASURE) treasures++;
            else if (s.land().beast != null) lairs++;
            else worlds++;
            if (s != null) check(Math.floorDiv(s.x(), 512) == x && Math.floorDiv(s.z(), 512) == z && s.tier() >= 1 && s.tier() <= 2, "not where it belongs: " + s);
        }
        check(treasures > 450 && worlds > 250 && lairs > 150 && none > 200, treasures + " treasures, " + worlds + " worlds, " + lairs + " lairs, " + none + " empty");
        h.succeed();
    }

    // --- Sects ---

    @GameTest(template = "arena")
    public static void whoeverGoesStartsAgainFurtherDown(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.DOMAIN_LORD);
        Standing s = CultivationLogic.get(p).standing;
        Sect below = Sect.AZURE_CLOUD, above = java.util.Arrays.stream(Sect.values()).filter(Sect::isAbove).findFirst().orElseThrow();
        SectLogic.join(p, below);
        s.rank = Rank.ELDER;
        s.earned = s.contribution = Rank.LEADER.contribution;
        check(SectLogic.promotionProblem(p) == null, "an Elder who has done everything may not ask: " + SectLogic.promotionProblem(p));
        SectLogic.takeSeat(p);
        check(s.rank == Rank.LEADER && p.getGameProfile().getName().equals(SectSeats.leader(p.server, below)), "the seat is empty");
        SectLogic.giveOrder(p, Standing.Order.GATHER);
        check(s.order == Standing.Order.GATHER && !SectLogic.orderDone(p), "the order is done before it begins");
        Cultivation copy = Cultivation.load(CultivationLogic.get(p).save());
        check(copy.standing.order == Standing.Order.GATHER && copy.standing.rank == Rank.LEADER, "the order is forgotten");
        s.orderDay--;
        SectLogic.collectOrder(p);
        check(s.order == null && !p.getInventory().isEmpty(), "they bring nothing");
        check(SectLogic.isRecommended(s, above), "the leader of a sect needs a trial");
        SectLogic.join(p, above);
        check(s.sect == above && s.rank == Rank.CORE, "arrived as " + s.rank);
        check(SectSeats.leader(p.server, below) == null, "somebody who is gone still leads");
        SectLogic.join(p, java.util.Arrays.stream(Sect.values()).filter(o -> above.isEnemyOf(o)).findFirst().orElse(below));
        check(s.rank == Rank.SERVANT || !above.isEnemyOf(s.sect), "enemies are welcomed with a rank");
        bye(h, p);
    }

    // --- Qi, hunger and the demon ---

    @GameTest(template = "arena")
    public static void everyRealmHoldsMore(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.BODY_TEMPERING);
        Cultivation c = CultivationLogic.get(p);
        float last = 0, seconds = 0;
        for (Realm r : Realm.values()) {
            c.set(r, 0);
            check(c.maxQi() >= last * 2.4F, r + " holds only " + c.maxQi() + " after " + last);
            last = c.maxQi();
            float flight = 3 * 20 * 60; // a minute on the sword
            if (r.atLeast(Realm.DOMAIN_LORD)) check(flight < c.maxQi() * 0.5F, r + " cannot stay in the air");
            float fits = c.maxQi() / (r.flow() * QiDensity.felt(p.level(), 1, r));
            check(fits > 8 && (fits < 400 || r.atLeast(Realm.SAINT)), r + " fills up in " + fits + " s");
        }
        check(QiDensity.felt(p.level(), 2, Realm.BODY_TEMPERING) > QiDensity.felt(p.level(), 2, Realm.SAINT), "a valley of the lower world is as dense for a Saint");
        check(Realm.BODY_TEMPERING.sparedHunger() == 0 && Realm.SAINT.sparedHunger() == 1, "hunger does not change");
        bye(h, p);
    }

    @GameTest(template = "arena")
    public static void theDemonPushesNobodyIntoTheGround(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.GOLDEN_CORE);
        ServerLevel level = h.getLevel();
        BlockPos feet = p.blockPosition();
        for (BlockPos q : BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 1, 1))) if (!q.equals(feet) && !q.equals(feet.above())) level.setBlockAndUpdate(q, Blocks.STONE.defaultBlockState()); // no room at all
        double y = p.getY();
        Soul.summonFoe(p, CultivationLogic.get(p));
        check(Math.abs(p.getY() - y) < 0.6 && level.noBlockCollision(p, p.getBoundingBox().deflate(0.01)), "sunk from " + y + " to " + p.getY());
        var foe = level.getEntitiesOfClass(dev.endlessheavens.entity.PlayerDouble.class, p.getBoundingBox().inflate(12)).stream().findFirst().orElse(null);
        check(foe != null && level.noBlockCollision(foe, foe.getBoundingBox().deflate(0.01)), "the demon stands in the wall");
        foe.discard();
        bye(h, p);
    }

    /** No two cracks lead to the same place, and about every third one hides a world. */
    @GameTest(template = "arena")
    public static void everyRiftIsDifferent(GameTestHelper h) {
        java.util.Set<Integer> first = new java.util.HashSet<>();
        int gates = 0;
        for (int i = 0; i < 300; i++) {
            BlockPos at = new BlockPos(i * 1024, 100, 0);
            first.add(net.minecraft.util.RandomSource.create(dev.endlessheavens.rift.Pocket.seed(h.getLevel().getSeed(), at)).nextInt());
            if (dev.endlessheavens.rift.Pocket.gate(h.getLevel().getSeed(), at) != null) gates++;
        }
        check(first.size() > 290, "only " + first.size() + " different rifts of 300");
        check(gates > 60 && gates < 145, gates + " hidden worlds in 300 rifts");
        h.succeed();
    }
}
