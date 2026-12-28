package dev.endlessheavens.board;

import dev.endlessheavens.block.FurnitureBlocks;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.SectMember;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** One table: who sits at it, what has been played, and what it is about. The server decides everything. */
public class BoardEntity extends BlockEntity {
    public static final int RESIGN = -1, CLOSE = -2;
    private static final int[] STAKES = {0, 5, 25};
    /** Nobody waits longer than this for a move. */
    private static final int PATIENCE = 6000;
    private static final int GAMES_PER_DAY = 3;
    /** Which table somebody looks at. */
    private static final Map<ServerPlayer, BlockPos> LOOKING = new WeakHashMap<>();

    /** Null: the seat is free, or somebody from around here sits there (level 0 to 2), or both are true before a game. */
    private final UUID[] seats = new UUID[2];
    private final String[] names = {"", ""};
    private int skill = -1, stake, lastMove;
    private boolean running, waiting, turned;
    @Nullable private UUID guest;
    private final List<Integer> played = new ArrayList<>();
    private Position position;
    private Component note = Component.empty();
    /** Who has won, once it is over. */
    private int result = -1;
    private long thinkingSince;
    @Nullable private CompletableFuture<Integer> thought;

    public BoardEntity(BlockPos pos, BlockState state) {
        super(FurnitureBlocks.BOARD_ENTITY.get(), pos, state);
        position = game().start();
    }

    public BoardBlock.Game game() { return getBlockState().getBlock() instanceof BoardBlock b ? b.game : BoardBlock.Game.GO; }
    public Position position() { return position; }
    public boolean isRunning() { return running; }
    public int result() { return result; }
    private int side(Player p) { return p.getUUID().equals(seats[0]) ? 0 : p.getUUID().equals(seats[1]) ? 1 : -1; }

    // --- Before the game ---

    void use(ServerPlayer p) {
        if (running) {
            show(p);
            return;
        }
        Component title = getBlockState().getBlock().getName();
        if (waiting && side(p) < 0) {
            Page page = new Page(text("invited", names[0].isEmpty() ? names[1] : names[0], stake));
            page.option(text("join"), Purse.count(p) >= stake, q -> {
                join(q);
                return null;
            });
            Dialogue.open(p, null, title, page.leave());
            return;
        }
        if (waiting) {
            waiting = false;
            clear();
        }
        Dialogue.open(p, null, title, choices(p));
    }

    private Page choices(ServerPlayer p) {
        Page page = new Page(text("ask." + game().id()));
        CultivatorMob near = neighbour(p);
        if (near != null) page.option(text("with", near.getDisplayName(), text("level." + skill(near))), true, q -> stakes(q, near));
        page.option(text("wait"), true, q -> bets(q, n -> {
            clear();
            stake = n;
            waiting = true;
            seat(q);
            q.displayClientMessage(text("waiting"), true);
        }));
        for (int i = 0; i < 3; i++) {
            int l = i;
            page.option(text("practice", text("level." + i)), true, q -> {
                begin(q, text("master." + l), l, 0, null);
                return null;
            });
        }
        return page.option(text("rules"), true, q -> new Page(text("rules." + game().id())).option(text("back"), true, this::choices).leave()).leave();
    }

    private Page stakes(ServerPlayer p, CultivatorMob near) {
        return bets(p, n -> {
            if (near.isAlive()) begin(p, near.getDisplayName(), skill(near), n, near.getUUID());
        });
    }

    private Page bets(ServerPlayer p, java.util.function.IntConsumer then) {
        Page page = new Page(text("stake"));
        for (int n : STAKES) page.option(n == 0 ? text("honour") : text("stones", n), Purse.count(p) >= n, q -> {
            then.accept(n);
            return null;
        });
        return page.leave();
    }

    /** Somebody with time to play. Children, guards and those with other things on their mind do not count. */
    @Nullable
    private CultivatorMob neighbour(ServerPlayer p) {
        return level.getEntitiesOfClass(CultivatorMob.class, new AABB(worldPosition).inflate(10, 4, 10), m -> m.isAlive() && m.getTarget() == null
                        && (m instanceof SectMember || m instanceof Citizen c && (c.getKind() == Citizen.Kind.CITIZEN || c.getKind() == Citizen.Kind.MONK || c.getKind() == Citizen.Kind.LORD || c.getKind() == Citizen.Kind.FAMILY)))
                .stream().min(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(worldPosition.getCenter()))).orElse(null);
    }

    static int skill(CultivatorMob m) {
        if (m instanceof SectMember s) return s.getRole().ordinal();
        if (m instanceof Citizen c && c.getKind() != Citizen.Kind.CITIZEN) return c.getKind() == Citizen.Kind.FAMILY ? 0 : 2;
        return Math.floorMod(m.getUUID().hashCode(), 10) < 5 ? 0 : 1;
    }

    private void seat(ServerPlayer p) {
        int s = seats[0] == null ? 0 : 1;
        seats[s] = p.getUUID();
        names[s] = p.getGameProfile().getName();
    }

    private void join(ServerPlayer q) {
        ServerPlayer host = seats[0] == null ? null : level.getServer().getPlayerList().getPlayer(seats[0]);
        if (!waiting || host == null || host.level() != level || host.distanceToSqr(worldPosition.getCenter()) > 400 || Purse.count(host) < stake || Purse.count(q) < stake) {
            waiting = false;
            clear();
            q.displayClientMessage(text("gone"), true);
            return;
        }
        waiting = false;
        seat(q);
        skill = -1;
        Purse.take(host, stake);
        Purse.take(q, stake);
        start();
        show(host);
    }

    /** Against somebody who is not a player. Who starts is left to chance. */
    public void begin(ServerPlayer p, Component other, int strength, int bet, @Nullable UUID who) {
        if (running || !Purse.take(p, bet)) return;
        clear();
        int s = p.getRandom().nextInt(2);
        seats[s] = p.getUUID();
        names[s] = p.getGameProfile().getName();
        names[1 - s] = other.getString();
        opponent = other;
        skill = strength;
        stake = bet;
        guest = who;
        start();
    }

    /** The name in every reader's own language. */
    @Nullable private Component opponent;

    private void clear() {
        seats[0] = seats[1] = null;
        names[0] = names[1] = "";
        skill = -1;
        stake = 0;
        guest = null;
        opponent = null;
        thought = null;
        result = -1;
        note = Component.empty();
    }

    private void start() {
        running = true;
        result = -1;
        note = Component.empty();
        played.clear();
        position = game().start();
        lastMove = 0;
        for (UUID id : seats) if (id != null && level.getPlayerByUUID(id) instanceof ServerPlayer p) show(p);
        changed();
    }

    // --- The game ---

    public static void act(ServerPlayer p, int move) {
        BlockPos at = LOOKING.get(p);
        if (at == null) return;
        if (move == CLOSE) {
            LOOKING.remove(p);
            return;
        }
        if (!p.level().isLoaded(at) || p.distanceToSqr(at.getCenter()) > 144 || !(p.level().getBlockEntity(at) instanceof BoardEntity e)) return;
        int side = e.side(p);
        if (!e.running || side < 0) return;
        if (move == RESIGN) e.end(1 - side, text("resigned", e.name(side)));
        else if (e.position.turn == side && e.position.allows(move)) e.play(move);
    }

    private void play(int move) {
        position = position.play(move);
        played.add(move);
        lastMove = 0;
        thought = null;
        level.playSound(null, worldPosition, game() == BoardBlock.Game.GO && move != Go.PASS ? SoundEvents.STONE_BUTTON_CLICK_ON : SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8F, game() == BoardBlock.Game.GO ? 1.7F : 1.5F);
        int w = position.winner();
        if (w >= 0) end(w, position instanceof Go g ? points(g) : w == Position.DRAW ? text("draw") : text("mate"));
        else changed();
    }

    private static Component points(Go g) {
        float[] s = g.score();
        return text("points", String.format(java.util.Locale.ROOT, "%.0f", s[0]), String.format(java.util.Locale.ROOT, "%.1f", s[1]));
    }

    private void end(int winner, Component why) {
        running = false;
        result = winner;
        note = why;
        for (int s = 0; s < 2; s++) {
            if (seats[s] == null || !(level.getPlayerByUUID(seats[s]) instanceof ServerPlayer p)) continue;
            if (winner == Position.DRAW) Purse.give(p, stake);
            else if (winner == s) {
                Purse.give(p, 2 * stake);
                if (played.size() >= 6) reward(p);
                level.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6F, 1.2F);
                Qi.burst((ServerLevel) level, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, Qi.GOLD, 20, 0.06);
            }
        }
        changed();
    }

    /** Whoever wins has understood something, but only so much on one day. */
    private void reward(ServerPlayer p) {
        CompoundTag kept = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        long day = level.getDayTime() / 24000;
        int won = kept.getLong("boardDay") == day ? kept.getInt("boardWins") : 0;
        kept.putLong("boardDay", day);
        kept.putInt("boardWins", won + 1);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        if (won >= GAMES_PER_DAY) return;
        int insight = skill < 0 ? 8 : new int[] {3, 8, 20}[skill];
        CultivationLogic.addInsight(p, insight);
        note = Component.empty().append(note).append(" ").append(text("insight", insight));
    }

    void breakUp() {
        if (!running || level.isClientSide) return;
        for (UUID id : seats) if (id != null && level.getPlayerByUUID(id) instanceof ServerPlayer p) Purse.give(p, stake);
        running = false;
    }

    void tick() {
        ServerLevel l = (ServerLevel) level;
        if (!turned) { // tables of older worlds stand the wrong way round
            turned = true;
            BlockState right = BoardBlock.towardsSeats(getBlockState(), l, worldPosition);
            if (right != getBlockState()) l.setBlockAndUpdate(worldPosition, right);
        }
        if (waiting && l.getGameTime() % 40 == 0 && (l.getPlayerByUUID(seats[0]) == null || l.getPlayerByUUID(seats[0]).distanceToSqr(worldPosition.getCenter()) > 400)) {
            waiting = false;
            clear();
        }
        if (!running) return;
        if (++lastMove > PATIENCE) {
            end(1 - position.turn, text("tired", name(position.turn)));
            return;
        }
        if (guest != null && l.getGameTime() % 20 == 0 && l.getEntity(guest) instanceof CultivatorMob m) {
            if (m.distanceToSqr(worldPosition.getCenter()) > 5) m.getNavigation().moveTo(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5, 1);
            else m.getNavigation().stop();
            m.getLookControl().setLookAt(worldPosition.getCenter());
        }
        if (skill < 0 || seats[position.turn] != null) return;
        if (thought == null) {
            Position now = position;
            int strength = skill;
            long seed = l.random.nextLong();
            thinkingSince = l.getGameTime() + 14 + l.random.nextInt(16);
            thought = CompletableFuture.supplyAsync(() -> think(now, strength, seed), Util.backgroundExecutor());
        } else if (l.getGameTime() >= thinkingSince && thought.isDone()) {
            int move = thought.isCompletedExceptionally() ? position.moves().getFirst() : thought.join();
            thought = null;
            play(position.allows(move) ? move : position.moves().getFirst());
        }
    }

    public static int think(Position p, int level, long seed) {
        var random = new java.util.SplittableRandom(seed);
        level = Mth.clamp(level, 0, 2);
        return p instanceof Go g ? g.think(level, random) : ((Chess) p).think(level, random);
    }

    // --- What others see ---

    private static Component text(String key, Object... args) { return Component.translatable("screen.endlessheavens.board." + key, args); }
    private Component name(int s) { return seats[s] == null && opponent != null ? opponent : Component.literal(names[s]); }

    private void show(ServerPlayer p) {
        LOOKING.put(p, worldPosition);
        send(p);
    }

    private void send(ServerPlayer p) {
        Network.send(p, new Network.BoardPayload(worldPosition, game().ordinal(), side(p), List.copyOf(played), name(0), name(1), stake, running ? -1 : result, note));
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide) return;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        LOOKING.forEach((p, at) -> {
            if (at.equals(worldPosition) && p.level() == level) send(p);
        });
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        for (int s = 0; s < 2; s++) {
            if (seats[s] != null) tag.putUUID("seat" + s, seats[s]);
            tag.putString("name" + s, names[s]);
        }
        tag.putInt("level", skill);
        tag.putInt("stake", stake);
        tag.putBoolean("running", running);
        tag.putInt("result", result);
        if (guest != null) tag.putUUID("guest", guest);
        tag.putIntArray("moves", played);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int s = 0; s < 2; s++) {
            seats[s] = tag.hasUUID("seat" + s) ? tag.getUUID("seat" + s) : null;
            names[s] = tag.getString("name" + s);
        }
        skill = tag.contains("level") ? tag.getInt("level") : -1;
        stake = tag.getInt("stake");
        running = tag.getBoolean("running");
        result = tag.contains("result") ? tag.getInt("result") : -1;
        guest = tag.hasUUID("guest") ? tag.getUUID("guest") : null;
        played.clear();
        position = game().start();
        for (int m : tag.getIntArray("moves")) {
            if (!position.moves().contains(m)) break;
            position = position.play(m);
            played.add(m);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
