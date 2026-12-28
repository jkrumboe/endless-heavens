package dev.endlessheavens.board;

import com.mojang.authlib.GameProfile;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ChimeBlock;
import dev.endlessheavens.block.DecoBlocks;
import dev.endlessheavens.block.FurnitureBlocks;
import dev.endlessheavens.block.TrapBlock;
import dev.endlessheavens.block.TreasureChestBlock;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.entity.BoneCultivator;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.RiverBoat;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Games, bells, traps, boats, chests and money. Run with: gradlew runGameTestServer */
@GameTestHolder(EndlessHeavens.MODID)
@PrefixGameTestTemplate(false)
public class PastimeTests {
    private static final String ARENA = "arena";

    private static ServerPlayer player(GameTestHelper h, String name) {
        var server = h.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 pos = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        p.moveTo(pos.x, pos.y, pos.z, 0, 0);
        p.getInventory().clearContent();
        CultivationLogic.get(p).setConstitution(null);
        return p;
    }

    /** Whoever sits down at a board has their pieces in front of them. */
    @GameTest(template = ARENA)
    public static void boardsFaceTheCushions(GameTestHelper h) {
        BlockPos at = new BlockPos(6, 2, 4);
        for (String name : new String[] {"chess_table", "go_table"}) for (Direction side : new Direction[] {Direction.WEST, Direction.NORTH}) {
            h.setBlock(at, DecoBlocks.ALL.get(name).get());
            for (Direction d : new Direction[] {side, side.getOpposite()}) h.setBlock(at.relative(d), DecoBlocks.ALL.get("red_cushion").get().defaultBlockState().setValue(dev.endlessheavens.block.OrnamentBlock.FACING, d.getOpposite()));
            Direction board = h.getBlockState(at).getValue(dev.endlessheavens.block.OrnamentBlock.FACING);
            h.assertTrue(board.getAxis() == side.getAxis(), name + " looks " + board + " and people sit " + side);
            for (Direction d : new Direction[] {side, side.getOpposite()}) h.setBlock(at.relative(d), net.minecraft.world.level.block.Blocks.AIR);
        }
        h.succeed();
    }

    private static BoardEntity table(GameTestHelper h, String name) {
        h.setBlock(new BlockPos(6, 2, 4), DecoBlocks.ALL.get(name).get());
        return (BoardEntity) h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(6, 2, 4)));
    }

    private static long count(Chess at, int depth) {
        if (depth == 0) return 1;
        long n = 0;
        for (int m : at.moves()) n += count(at.play(m), depth - 1);
        return n;
    }

    /** Compared with the numbers every chess program knows. */
    @GameTest(template = ARENA)
    public static void chessKnowsItsRules(GameTestHelper h) {
        h.assertValueEqual(count(new Chess(), 1), 20L, "first moves");
        h.assertValueEqual(count(new Chess(), 3), 8902L, "positions after three moves");
        Chess hard = Chess.of("r...k..r/p.ppqpb./bn..pnp./...PN.../.p..P.../..N..Q.p/PPPBBPPP/R...K..R", 0, 15);
        h.assertValueEqual(count(hard, 1), 48L, "moves in the hard position");
        h.assertValueEqual(count(hard, 2), 2039L, "two moves in the hard position");
        h.assertValueEqual(count(hard, 3), 97862L, "three moves in the hard position");
        Chess ends = Chess.of("......../..p...../...p..../KP.....r/.R...p.k/......../....P.P./........", 0, 0);
        h.assertValueEqual(count(ends, 4), 43238L, "positions with few pieces");
        Chess mate = Chess.of("rnb.kbnr/pppp.ppp/......../....p.../.....PPq/......../PPPPP..P/RNBQKBNR", 0, 15);
        h.assertValueEqual(mate.winner(), 1, "the winner of the fool's mate");
        h.assertValueEqual(Chess.of("k......./..Q...../.K....../......../......../......../......../........", 1, 0).winner(), Position.DRAW, "stalemate");
        Position back = new Chess();
        for (int i = 0; i < 2; i++) for (int m : new int[] {62 + 64 * 45, 6 + 64 * 21, 45 + 64 * 62, 21 + 64 * 6}) back = back.play(m);
        h.assertValueEqual(back.winner(), Position.DRAW, "the same position for the third time");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void goKnowsItsRules(GameTestHelper h) {
        Position g = new Go();
        for (int m : new int[] {1, 0, 9}) g = g.play(m);
        h.assertTrue(g.cells[0] == 0 && ((Go) g).taken[0] == 1, "a stone without air in the corner stays");
        h.assertFalse(g.allows(0), "white may kill itself");
        // A ko in the middle: black takes one stone, white may not take back at once
        g = new Go();
        for (int m : new int[] {31, 32, 39, 42, 49, 50, 41, 40}) g = g.play(m);
        h.assertTrue(g.cells[41] == 0 && g.cells[40] == 2, "the ko stone was not taken");
        h.assertFalse(g.allows(41), "the ko may be taken back at once");
        h.assertTrue(g.play(0).play(80).allows(41), "the ko stays closed forever");
        // Two walls: black has three columns, white the rest; a lone white stone inside is dead
        g = new Go();
        for (int y = 0; y < 9; y++) g = g.play(y * 9 + 2).play(y * 9 + 3);
        g = g.play(Go.PASS).play(36).play(Go.PASS).play(Go.PASS);
        float[] score = ((Go) g).score();
        h.assertTrue(score[0] == 27 && score[1] == 54 + Go.KOMI, "wrong score: " + score[0] + " to " + score[1]);
        h.assertValueEqual(g.winner(), 1, "winner");
        h.succeed();
    }

    private static int match(Position p, int first, int second, SplittableRandom random, int most) {
        for (int i = 0; i < most && p.winner() < 0; i++) {
            int m = BoardEntity.think(p, p.turn == 0 ? first : second, random.nextLong());
            if (!p.allows(m)) throw new IllegalStateException("not allowed: " + m);
            p = p.play(m);
        }
        return p.winner();
    }

    /** The better ones win, and nobody plays what is not allowed. */
    @GameTest(template = ARENA, timeoutTicks = 100000) // the matches run beside the server, whose ticks can be very short
    public static void opponentsAreOfDifferentStrength(GameTestHelper h) {
        int n = 6;
        List<CompletableFuture<Integer>> all = new ArrayList<>();
        for (int k = 0; k < 2 * n; k++) {
            int i = k;
            all.add(CompletableFuture.supplyAsync(() -> match(i < n ? new Chess() : new Go(), i % 2, 1 - i % 2, new SplittableRandom(i), i < n ? 120 : 300), Util.backgroundExecutor()));
        }
        // The master sees a mate in two
        Position p = Chess.of(".......k/......../......../......../......../......../R......./.R....K.", 0, 0);
        for (int i = 0; i < 3 && p.winner() < 0; i++) p = p.play(BoardEntity.think(p, 2, i));
        h.assertValueEqual(p.winner(), 0, "the master misses a mate");
        h.succeedWhen(() -> {
            h.assertTrue(all.stream().allMatch(CompletableFuture::isDone), "still playing");
            int[] points = new int[2];
            for (int i = 0; i < 2 * n; i++) points[i / n] += all.get(i).join() == 1 - i % 2 ? 2 : all.get(i).join() == Position.DRAW || all.get(i).join() < 0 ? 1 : 0;
            EndlessHeavens.LOGGER.info("BALANCE skilled against beginner: chess {} of {}, go {} of {}", points[0], 2 * n, points[1], 2 * n);
            h.assertTrue(points[0] >= 8 && points[1] >= 8, "practice does not help: " + points[0] + ", " + points[1]);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 3000)
    public static void somebodyFromHerePlaysForStones(GameTestHelper h) {
        ServerPlayer p = player(h, "player");
        h.spawn(EndlessHeavens.CITIZEN.get(), new BlockPos(3, 2, 3));
        BoardEntity e = table(h, "chess_table");
        Purse.give(p, 10);
        e.use(p);
        var options = Dialogue.options(p);
        h.assertValueEqual(options.size(), 7, "choices at the table");
        Dialogue.choose(p, 0);
        h.assertTrue(!Dialogue.options(p).get(2).enabled(), "stakes that nobody can pay");
        Dialogue.choose(p, 1);
        h.assertTrue(e.isRunning() && Purse.count(p) == 5, "the game did not begin, or the stake was not paid");
        h.onEachTick(() -> {
            if (!e.isRunning()) return;
            int side = p.getGameProfile().getName().equals(e.saveWithoutMetadata(h.getLevel().registryAccess()).getString("name0")) ? 0 : 1;
            if (e.position().turn == side) BoardEntity.act(p, BoardEntity.think(e.position(), 2, h.getTick()) );
        });
        h.succeedWhen(() -> {
            h.assertFalse(e.isRunning(), "still playing");
            int have = Purse.count(p);
            h.assertTrue(have == (e.result() == Position.DRAW ? 10 : have > 5 ? 15 : 5), "wrong pay: " + have);
        });
    }

    @GameTest(template = ARENA)
    public static void twoPlayersPlayEachOther(GameTestHelper h) {
        ServerPlayer a = player(h, "first"), b = player(h, "second");
        BoardEntity e = table(h, "go_table");
        Purse.give(a, 5);
        Purse.give(b, 5);
        e.use(a);
        Dialogue.choose(a, 0); // nobody else is here: wait for a player
        Dialogue.choose(a, 1);
        e.use(b);
        Dialogue.choose(b, 0);
        h.assertTrue(e.isRunning() && Purse.count(a) == 0 && Purse.count(b) == 0, "the game did not begin");
        BoardEntity.act(b, 40);
        h.assertValueEqual((int) e.position().cells[40], 0, "a stone out of turn");
        BoardEntity.act(a, 40);
        BoardEntity.act(b, 40);
        BoardEntity.act(b, 41);
        h.assertTrue(e.position().cells[40] == 1 && e.position().cells[41] == 2, "the stones do not lie where they were put");
        var tag = e.saveWithoutMetadata(h.getLevel().registryAccess());
        BoardEntity again = new BoardEntity(e.getBlockPos(), e.getBlockState());
        again.loadWithComponents(tag, h.getLevel().registryAccess());
        h.assertTrue(again.isRunning() && again.position().cells[41] == 2, "a game is forgotten when the world is saved");
        BoardEntity.act(a, BoardEntity.RESIGN);
        h.assertTrue(!e.isRunning() && Purse.count(b) == 10 && Purse.count(a) == 0, "the winner was not paid");
        // A broken table gives everything back
        e.use(b);
        Dialogue.choose(b, 0);
        Dialogue.choose(b, 1);
        Purse.give(a, 5);
        e.use(a);
        Dialogue.choose(a, 0);
        h.assertTrue(e.isRunning() && Purse.count(b) == 5, "the second game did not begin");
        h.destroyBlock(new BlockPos(6, 2, 4));
        h.assertTrue(Purse.count(b) == 10 && Purse.count(a) == 5, "a broken table swallowed the stakes");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void purseGivesChange(GameTestHelper h) {
        ServerPlayer p = player(h, "player");
        p.getInventory().add(new ItemStack(ModItems.HIGH_STONE.get()));
        p.getInventory().add(new ItemStack(ModItems.SPIRIT_STONE.get(), 5));
        h.assertValueEqual(Purse.count(p), 105, "worth of a purse");
        h.assertFalse(Purse.take(p, 106), "paid too much");
        for (int left = 105, i = 1; left > 0; i++) {
            int n = Math.min(left, 3 * i);
            h.assertTrue(Purse.take(p, n), "could not pay " + n);
            left -= n;
            h.assertValueEqual(Purse.count(p), left, "what is left");
        }
        Purse.give(p, 12345);
        h.assertValueEqual(Purse.count(p), 12345, "a fortune");
        // Ten become one, and one becomes ten
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SPIRIT_STONE.get(), 10));
        p.setShiftKeyDown(true);
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getInventory().countItem(ModItems.MIDDLE_STONE.get()) == 1 && p.getInventory().countItem(ModItems.SPIRIT_STONE.get()) == 0, "ten stones do not become one");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MIDDLE_STONE.get()));
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getInventory().countItem(ModItems.SPIRIT_STONE.get()) == 10, "a stone does not split");
        h.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void bellsAndGongsRing(GameTestHelper h) {
        ServerPlayer p = player(h, "player");
        var c = CultivationLogic.get(p);
        c.setDeviation(20);
        BlockPos at = h.absolutePos(new BlockPos(6, 2, 4));
        for (String n : new String[] {"bronze_bell", "bronze_gong", "war_drum"}) {
            h.setBlock(new BlockPos(6, 2, 4), DecoBlocks.ALL.get(n).get());
            Zombie z = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(2, 2, 2));
            h.useBlock(new BlockPos(6, 2, 4), p);
            if (n.equals("bronze_bell")) h.assertTrue(c.deviation() < 17, "the bell does not calm: " + c.deviation());
            if (n.equals("bronze_gong")) h.assertTrue(z.hasEffect(MobEffects.GLOWING), "the gong hides enemies");
            if (n.equals("war_drum")) h.assertTrue(p.hasEffect(MobEffects.DAMAGE_BOOST), "the drum gives no strength");
            z.discard();
        }
        h.assertTrue(h.getLevel().getBlockEntity(at) instanceof ChimeBlock.Entity, "the drum has no memory");
        h.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 300)
    public static void trapsClickBeforeTheyBite(GameTestHelper h) {
        ServerPlayer p = player(h, "player");
        BlockPos at = new BlockPos(4, 1, 4);
        BlockState trap = DecoBlocks.ALL.get("spikes_trap").get().defaultBlockState();
        h.setBlock(at, trap);
        float full = p.getHealth();
        p.setShiftKeyDown(true);
        trap.getBlock().stepOn(h.getLevel(), h.absolutePos(at), trap, p);
        h.assertFalse(h.getLevel().getBlockTicks().hasScheduledTick(h.absolutePos(at), trap.getBlock()), "a trap goes off although somebody sneaks");
        p.setShiftKeyDown(false);
        trap.getBlock().stepOn(h.getLevel(), h.absolutePos(at), trap, p);
        Zombie z = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(4, 2, 4));
        z.setNoAi(true);
        h.assertTrue(p.getHealth() == full, "the trap bites without a warning");
        h.runAfterDelay(TrapBlock.DELAY + 2, () -> {
            h.assertTrue(z.getHealth() < z.getMaxHealth(), "the spikes do not hurt");
            h.assertBlockProperty(at, TrapBlock.SPRUNG, true);
            int[] seen = {0};
            for (TrapBlock.Kind k : TrapBlock.Kind.values()) {
                BlockState s = DecoBlocks.ALL.get(k.name().toLowerCase(java.util.Locale.ROOT) + "_trap").get().defaultBlockState();
                h.setBlock(at, s);
                h.getLevel().getBlockState(h.absolutePos(at)).tick(h.getLevel(), h.absolutePos(at), h.getLevel().random);
                seen[0]++;
            }
            h.assertTrue(h.getBlockState(at).isAir(), "the floor holds");
            h.assertTrue(!h.getEntities(EndlessHeavens.BONE_CULTIVATOR.get()).isEmpty(), "nobody rises from the grave");
            h.getEntities(EndlessHeavens.BONE_CULTIVATOR.get()).forEach(BoneCultivator::discard);
            z.discard();
            h.setBlock(at, Blocks.STONE);
            h.succeed();
        });
    }

    @GameTest(template = ARENA)
    public static void chestsStandAloneAndHoldThings(GameTestHelper h) {
        for (var b : FurnitureBlocks.CHESTS) {
            BlockPos at = new BlockPos(2 + b.get().kind.ordinal(), 2, 2);
            h.setBlock(at, b.get());
            var e = (TreasureChestBlock.Entity) h.getLevel().getBlockEntity(h.absolutePos(at));
            e.setItem(26, new ItemStack(ModItems.BEAST_CORE.get(), 3));
            h.assertBlockProperty(at, net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.SINGLE);
            h.assertTrue(e.kind() == b.get().kind && e.countItem(ModItems.BEAST_CORE.get()) == 3, "a chest is not a chest");
        }
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void boatsCarryPeople(GameTestHelper h) {
        RiverBoat sampan = h.spawn(EndlessHeavens.SAMPAN.get(), new BlockPos(4, 2, 4)), dragon = h.spawn(EndlessHeavens.DRAGON_BOAT.get(), new BlockPos(6, 2, 6));
        for (int i = 0; i < 4; i++) h.assertTrue(player(h, "rower" + i).startRiding(sampan), "no seat for number " + i);
        h.assertFalse(player(h, "late").startRiding(sampan), "five in a sampan");
        for (int i = 0; i < 6; i++) h.assertTrue(player(h, "racer" + i).startRiding(dragon), "no seat in the dragon boat for number " + i);
        h.assertTrue(sampan.getDropItem() == ModItems.SAMPAN.get() && dragon.getDropItem() == ModItems.DRAGON_BOAT.get(), "the wrong boat comes back");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void pastimeTextsExist(GameTestHelper h) {
        Language texts = Language.getInstance();
        for (var b : DecoBlocks.ALL.values()) h.assertTrue(texts.has(b.get().getDescriptionId()), "no name for " + b.getId());
        for (var i : ModItems.ITEMS.getEntries()) h.assertTrue(texts.has(i.get().getDescriptionId()), "no name for " + i.getId());
        for (String k : "title.go title.chess jade red taken pass resign sure leave your_turn check thinking watching passed you_won you_lost won drawn pot points mate draw resigned tired insight ask.go ask.chess with level.0 level.1 level.2 wait practice rules back master.0 master.1 master.2 stake honour stones waiting invited join gone rules.go rules.chess".split(" "))
            h.assertTrue(texts.has("screen.endlessheavens.board." + k), "no text for " + k);
        for (String k : "fuse_ten bell drum gong trap_disarmed trap_slipped".split(" ")) h.assertTrue(texts.has("message.endlessheavens." + k), "no text for " + k);
        h.assertTrue(Component.translatable("entity.endlessheavens.bone_cultivator").getString().length() < 30, "no name for the bones");
        h.succeed();
    }
}
