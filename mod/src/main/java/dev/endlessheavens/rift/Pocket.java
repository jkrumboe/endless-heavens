package dev.endlessheavens.rift;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.TreasureChestBlock;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.BoneCultivator;
import dev.endlessheavens.entity.CultivatorMob;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Builds one piece of broken land: some shards that float in nothing, stepping stones between them, and a way out at the far end. */
public final class Pocket {
    private static final int APART = 1024, HEIGHT = 100;
    /** What a shard was, before the world it belonged to broke. */
    private enum Shard { ARRIVAL, GARDEN, RUIN, CRYSTALS, EXIT }

    private final ServerLevel level;
    private final RandomSource random;
    private final Realm realm;

    private Pocket(ServerLevel level, BlockPos at, Realm realm) {
        this.level = level;
        this.realm = realm;
        random = RandomSource.create(seed(level.getSeed(), at));
    }

    /** Where people arrive, on the ground. */
    static BlockPos middle(int number) { return new BlockPos(number % 2000 * APART, HEIGHT, number / 2000 * APART); }

    /** The rifts lie so far apart that the plain numbers of their places would all look the same to the dice. */
    public static long seed(long world, BlockPos at) { return world ^ net.minecraft.world.level.levelgen.RandomSupport.mixStafford13(at.asLong()); }

    /** In every third rift somebody has hidden a whole world, where nobody looks. Where its array stands, or null. */
    @org.jetbrains.annotations.Nullable
    public static BlockPos gate(long world, BlockPos at) {
        RandomSource r = RandomSource.create(seed(world, at) + 1);
        if (dev.endlessheavens.Config.HIDDEN_PLACES.get() <= 0 || r.nextInt(3) > 0) return null;
        double turn = r.nextDouble() * Math.PI * 2;
        return at.offset((int) Math.round(Math.cos(turn) * 5), 1, (int) Math.round(Math.sin(turn) * 5));
    }

    /** The array is never saved. It comes as soon as the place around somebody is there. */
    static void hidden(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos at = new BlockPos(Math.round((float) p.getX() / APART) * APART, HEIGHT, Math.round((float) p.getZ() / APART) * APART), gate = gate(level.getSeed(), at);
        if (gate == null || !level.isPositionEntityTicking(gate)) return;
        String key = "rift/" + at.getX() + "/" + at.getZ();
        for (var v : level.getEntitiesOfClass(dev.endlessheavens.hidden.Veil.class, new net.minecraft.world.phys.AABB(gate).inflate(8))) if (v.key().equals(key)) return;
        RandomSource r = RandomSource.create(seed(level.getSeed(), at) + 2);
        int land = r.nextInt(3) + (r.nextInt(4) == 0 ? 3 : 0);
        dev.endlessheavens.hidden.Veil.raise(level, gate, key, dev.endlessheavens.hidden.Veil.Kind.WORLD, dev.endlessheavens.hidden.SmallWorlds.Kind.byIndex(land), Mth.clamp(Realm.of(p).ordinal() - 1, 1, 5), false);
    }

    static void build(ServerLevel level, BlockPos at, Realm realm) { new Pocket(level, at, realm).build(at); }

    private void build(BlockPos at) {
        shard(at, 8, Shard.ARRIVAL);
        double a = random.nextDouble() * Math.PI * 2;
        List<Shard> kinds = new ArrayList<>(List.of(Shard.GARDEN, Shard.RUIN, Shard.CRYSTALS));
        if (random.nextBoolean()) kinds.add(random.nextBoolean() ? Shard.RUIN : Shard.GARDEN);
        BlockPos exitFrom = at;
        double most = 0;
        for (int i = 0; i < kinds.size(); i++) {
            double turn = a + Math.PI * 2 * i / kinds.size() + random.nextDouble() * 0.4, far = 27 + random.nextInt(7);
            int size = kinds.get(i) == Shard.RUIN ? 11 : 8 + random.nextInt(3);
            BlockPos next = at.offset((int) (Math.cos(turn) * far), random.nextInt(9) - 3, (int) (Math.sin(turn) * far));
            steps(at, next, 7, size - 1);
            shard(next, size, kinds.get(i));
            if (kinds.get(i) == Shard.RUIN && most == 0) { // the way out lies behind the ruin
                exitFrom = next;
                most = turn;
            }
        }
        BlockPos exit = exitFrom.offset((int) (Math.cos(most) * 25), 4 + random.nextInt(4), (int) (Math.sin(most) * 25));
        steps(exitFrom, exit, 10, 5);
        shard(exit, 6, Shard.EXIT);
        BlockPos gate = gate(level.getSeed(), at);
        if (gate != null) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = -1; y < 3; y++) set(gate.offset(x, y, z), (y < 0 ? ModBlocks.VOID_ROCK.get() : Blocks.AIR).defaultBlockState());
        for (int i = 0; i < 26; i++) { // crumbs all around, only to look at
            double turn = random.nextDouble() * Math.PI * 2, far = 20 + random.nextInt(50);
            lump(at.offset((int) (Math.cos(turn) * far), random.nextInt(44) - 14, (int) (Math.sin(turn) * far)), 1 + random.nextFloat() * 2.2F);
        }
    }

    private void set(BlockPos pos, BlockState state) { level.setBlock(pos, state, Block.UPDATE_CLIENTS); }
    private BlockState rock() {
        int r = random.nextInt(100);
        return r < 3 ? (realm.ordinal() >= Realm.NASCENT_SOUL.ordinal() ? ModBlocks.RADIANT_ORE.get() : ModBlocks.DEEPSLATE_SPIRIT_STONE_ORE.get()).defaultBlockState() : r < 14 ? Blocks.OBSIDIAN.defaultBlockState() : ModBlocks.VOID_ROCK.get().defaultBlockState();
    }

    private void lump(BlockPos at, float r) {
        int n = Mth.ceil(r);
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-n, -n, -n), at.offset(n, n, n))) if (p.distSqr(at) <= r * r && level.isEmptyBlock(p)) set(p.immutable(), rock());
    }

    /** Small stones that one can walk and jump over. No gap is wider than two blocks, no step higher than one. */
    private void steps(BlockPos a, BlockPos b, int from, int to) {
        double dx = b.getX() - a.getX(), dz = b.getZ() - a.getZ(), length = Math.sqrt(dx * dx + dz * dz);
        double sway = random.nextDouble() * Math.PI * 2;
        int y = a.getY();
        for (double d = from; d < length - to + 2; d += 4) {
            double t = d / length, side = Math.sin(d * 0.35 + sway) * 1.3;
            int goal = (int) Math.round(Mth.lerp(Mth.clamp((d - from) / (length - to - from), 0, 1), a.getY(), b.getY()));
            y += Mth.clamp(goal - y, -1, 1);
            BlockPos m = new BlockPos((int) Math.round(a.getX() + dx * t - dz / length * side), y, (int) Math.round(a.getZ() + dz * t + dx / length * side));
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                if (Math.abs(x) + Math.abs(z) == 2 && random.nextInt(3) == 0) continue;
                set(m.offset(x, 0, z), ModBlocks.VOID_ROCK.get().defaultBlockState());
                if (x == 0 && z == 0 || random.nextInt(3) == 0) set(m.offset(x, -1, z), rock());
            }
        }
    }

    private void shard(BlockPos at, int r, Shard kind) {
        boolean green = kind == Shard.GARDEN;
        float[] edge = new float[12];
        for (int i = 0; i < 12; i++) edge[i] = r * (0.82F + 0.3F * random.nextFloat());
        List<BlockPos> ground = new ArrayList<>();
        for (int x = -r - 2; x <= r + 2; x++) for (int z = -r - 2; z <= r + 2; z++) {
            double turn = (Math.atan2(z, x) / (Math.PI * 2) + 1) * 12;
            float out = Mth.lerp((float) (turn - Math.floor(turn)), edge[(int) turn % 12], edge[((int) turn + 1) % 12]), d = Mth.sqrt(x * x + z * z);
            if (d > out) continue;
            int deep = 2 + Math.round((1 - d / out) * r * 1.1F + random.nextFloat() * 1.6F);
            for (int y = 0; y < deep; y++) set(at.offset(x, -y, z), green && y < 3 ? (y == 0 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState() : rock());
            if (d < out - 1) ground.add(at.offset(x, 1, z));
        }
        switch (kind) {
            case ARRIVAL -> crystals(ground, at, 5);
            case CRYSTALS -> {
                crystals(ground, at, 16);
                for (int i = 0; i < 3; i++) lump(ground.get(random.nextInt(ground.size())), 1.5F);
                if (random.nextInt(3) == 0) chest(at.above(), "bronze");
            }
            case GARDEN -> garden(ground);
            case RUIN -> ruin(at, r);
            case EXIT -> SpaceCrack.open(level, Vec3.atBottomCenterOf(at.above()).add(0, 0.3, 0), -1, 1.2F, SpaceCrack.Kind.EXIT);
        }
    }

    private void crystals(List<BlockPos> ground, BlockPos middle, int count) {
        for (int i = 0; i < count; i++) {
            BlockPos p = ground.get(random.nextInt(ground.size()));
            if (level.isEmptyBlock(p) && p.distSqr(middle.above()) > 5) set(p, ModBlocks.VOID_CRYSTAL.get().defaultBlockState());
        }
    }

    /** Somebody has grown herbs here, long ago. Nobody has picked them since. */
    private void garden(List<BlockPos> ground) {
        for (BlockPos p : ground) {
            int roll = random.nextInt(100);
            if (roll < 22) set(p, ModBlocks.HERBS.get(Math.min(5, (int) (Math.sqrt(random.nextFloat()) * 6))).get().defaultBlockState());
            else if (roll < 45) set(p, Blocks.SHORT_GRASS.defaultBlockState());
        }
        BlockPos tree = ground.get(random.nextInt(ground.size()));
        for (int y = 0; y < 5; y++) set(tree.above(y), Blocks.CHERRY_LOG.defaultBlockState());
        for (BlockPos p : BlockPos.betweenClosed(tree.offset(-3, 3, -3), tree.offset(3, 6, 3)))
            if (p.distSqr(tree.above(4)) < 9.5 - random.nextInt(3) && level.isEmptyBlock(p)) set(p.immutable(), Blocks.CHERRY_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
    }

    /** A hall that was torn in two, with those who kept it. */
    private void ruin(BlockPos at, int r) {
        BlockState wall = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), cracked = Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), pillar = Blocks.POLISHED_BASALT.defaultBlockState();
        for (int x = -6; x <= 6; x++) for (int z = -5; z <= 5; z++) {
            if (random.nextInt(9) > 0) set(at.offset(x, 0, z), random.nextInt(4) == 0 ? cracked : wall);
            boolean side = Math.abs(x) == 6 || z == -5, post = Math.abs(x) % 3 == 0 && Math.abs(z) == 5 || Math.abs(x) == 6 && Math.abs(z) == 1;
            int high = post ? 3 + random.nextInt(4) : side && random.nextInt(4) > 0 ? 1 + random.nextInt(3) : 0;
            for (int y = 1; y <= high; y++) set(at.offset(x, y, z), post ? pillar : random.nextInt(3) == 0 ? cracked : wall);
            if (post && random.nextInt(3) == 0) set(at.offset(x, high + 1, z), Blocks.SOUL_LANTERN.defaultBlockState());
        }
        chest(at.offset(0, 1, -4), "jade");
        if (random.nextBoolean()) chest(at.offset(3, 1, -4), "bronze");
        int guards = 2 + random.nextInt(2);
        for (int i = 0; i < guards; i++) guard(EndlessHeavens.BONE_CULTIVATOR.get(), at.offset(random.nextInt(9) - 4, 1, random.nextInt(6) - 1), Realm.byIndex(realm.ordinal() - 1));
        guard(random.nextInt(3) == 0 ? EndlessHeavens.ROGUE_CULTIVATOR.get() : EndlessHeavens.BONE_CULTIVATOR.get(), at.offset(0, 1, -2), realm);
    }

    private void guard(EntityType<? extends CultivatorMob> type, BlockPos at, Realm realm) {
        CultivatorMob m = type.create(level);
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null);
        m.setRealm(realm);
        m.setPersistenceRequired();
        level.addFreshEntity(m);
        if (m instanceof BoneCultivator b) b.rise();
    }

    private void chest(BlockPos at, String kind) {
        set(at, BuiltInRegistries.BLOCK.get(EndlessHeavens.id(kind + "_chest")).defaultBlockState().setValue(TreasureChestBlock.FACING, Direction.SOUTH));
        if (!(level.getBlockEntity(at) instanceof TreasureChestBlock.Entity e)) return;
        e.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, EndlessHeavens.id("chests/rift")), random.nextLong());
        e.setSeal(Mth.clamp(realm.ordinal() - (kind.equals("jade") ? 0 : 1), 1, 4));
    }
}
