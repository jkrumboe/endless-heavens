package dev.endlessheavens.hidden;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.HerbBlock;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.TreasureChestBlock;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Flight;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.BoneCultivator;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.DivineBeast;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.rift.Rift;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Small worlds that somebody folded away long ago. They stay where they are, and whoever has found one can come back. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class SmallWorlds {
    /** biome: 0 garden, 1 swords, 2 moon, 3 star, see the secret realms. */
    public enum Kind {
        PEACH(0, 0xFFB7D0, null), LAKE(2, 0xA8D8FF, null), RUINS(1, 0xE0A070, null),
        TIGER(2, 0xF4F6FF, SpiritBeast.Kind.WHITE_TIGER), BIRD(3, 0xFF6A3A, SpiritBeast.Kind.VERMILION_BIRD), TORTOISE(0, 0x5AA0C8, SpiritBeast.Kind.BLACK_TORTOISE);

        final int biome;
        public final int color;
        /** The divine beast that sleeps here, or null. */
        @Nullable public final SpiritBeast.Kind beast;

        Kind(int biome, int color, @Nullable SpiritBeast.Kind beast) {
            this.biome = biome;
            this.color = color;
            this.beast = beast;
        }
        public String key() { return "world.endlessheavens.small." + name().toLowerCase(Locale.ROOT); }
        public Component displayName() { return Component.translatable(key()).withColor(color); }
        public static Kind byIndex(int i) { return values()[Mth.clamp(i, 0, values().length - 1)]; }
    }

    private static final int APART = 1024, FIRST = -20, HEIGHT = 100, BOTTOM = 50, R = 38, REST = 24000 * 14;
    public static final String ENTERED = "small_world";

    private SmallWorlds() {}

    /** Whether this is one of them. The secret realms lie in the same dimension, far away. */
    public static boolean isIn(Level level, double z) { return HiddenRealms.is(level) && z < -4096; }
    public static boolean isIn(Entity e) { return isIn(e.level(), e.getZ()); }

    private static final class World {
        int number, tier;
        Kind kind = Kind.PEACH;
        boolean built, alive;
        long slain;

        /** The biomes of the dimension lie in squares, so each world goes where its own one is. */
        BlockPos middle() { return new BlockPos(number * APART + APART / 2, HEIGHT, (FIRST + Math.floorMod(kind.biome - number, 4)) * APART + APART / 2); }
        BlockPos arrival() { return middle().offset(0, 1, R - 9); }
    }

    private static final class Data extends SavedData {
        final Map<String, World> all = new HashMap<>();

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            all.forEach((key, w) -> {
                CompoundTag t = new CompoundTag();
                t.putInt("number", w.number);
                t.putInt("tier", w.tier);
                t.putString("kind", w.kind.name());
                t.putBoolean("built", w.built);
                t.putBoolean("alive", w.alive);
                t.putLong("slain", w.slain);
                tag.put(key, t);
            });
            return tag;
        }
        static Data load(CompoundTag tag, HolderLookup.Provider provider) {
            Data d = new Data();
            for (String key : tag.getAllKeys()) {
                CompoundTag t = tag.getCompound(key);
                World w = new World();
                w.number = t.getInt("number");
                w.tier = t.getInt("tier");
                for (Kind k : Kind.values()) if (k.name().equals(t.getString("kind"))) w.kind = k;
                w.built = t.getBoolean("built");
                w.alive = t.getBoolean("alive");
                w.slain = t.getLong("slain");
                d.all.put(key, w);
            }
            return d;
        }
    }
    private static Data data(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load), "endlessheavens_small_worlds"); }

    @Nullable
    private static World at(ServerLevel level, double x) {
        int n = Mth.floor(x / APART);
        for (World w : data(level.getServer()).all.values()) if (w.number == n) return w;
        return null;
    }

    // --- Coming and going ---

    /** Through a hidden entrance. The first visitor of a world is why it is there. */
    public static void enter(ServerPlayer p, String key, Kind kind, int tier) {
        ServerLevel level = p.server.getLevel(HiddenRealms.KEY);
        if (level == null || isIn(p)) return;
        Data d = data(p.server);
        World w = d.all.get(key);
        if (w == null) {
            w = new World();
            w.number = d.all.values().stream().mapToInt(o -> o.number + 1).max().orElse(0);
            w.kind = kind;
            w.tier = tier;
            d.all.put(key, w);
        }
        if (!w.built) {
            new Land(level, w).build();
            w.built = true;
        }
        BlockPos at = w.arrival();
        long now = p.server.overworld().getGameTime();
        if (w.kind.beast != null && !w.alive && (w.slain == 0 || now > w.slain + REST)) {
            beast(level, w);
            w.alive = true;
        }
        d.setDirty();
        Cultivation c = CultivationLogic.get(p);
        Flight.stop(p, false);
        CultivationLogic.standUp(p);
        if (!Rift.is(p.level())) { // whoever comes through a rift goes back to where the rift was
            c.riftFrom = p.position();
            c.riftWorld = p.level().dimension().location().toString();
        }
        c.riftEnds = 0;
        p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
        p.resetFallDistance();
        level.playSound(null, at, SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.35F, 1.5F);
        CultivationLogic.title(p, w.kind.displayName(), "small_world");
        p.sendSystemMessage(Component.translatable(w.kind.key() + ".text").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        if (c.discover(ENTERED)) CultivationLogic.addInsight(p, 25);
        if (c.discover("small/" + w.kind.name())) CultivationLogic.addInsight(p, 10);
        c.markChanged();
    }

    static void leave(ServerPlayer p) { Rift.leave(p, false); }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !isIn(p) || p.isSpectator() || !p.isAlive()) return;
        World w = at(p.serverLevel(), p.getX());
        if (w == null) return;
        BlockPos at = w.arrival(), middle = w.middle();
        if (p.getY() < BOTTOM || Math.abs(p.getX() - middle.getX()) > 300 || Math.abs(p.getZ() - middle.getZ()) > 300) { // the world is folded: whoever falls out of it falls back in
            Flight.stop(p, false);
            p.teleportTo(p.serverLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
            p.resetFallDistance();
        }
        if (p.tickCount % 20 == 7 && p.serverLevel().getEntitiesOfClass(Veil.class, new AABB(at).inflate(6), Veil::isExit).isEmpty()) Veil.raise(p.serverLevel(), at.south(4), "", Veil.Kind.WORLD, w.kind, 0, true);
    }

    // --- Those who live there ---

    private static void beast(ServerLevel level, World w) {
        SpiritBeast b = EndlessHeavens.BEASTS.get(w.kind.beast).get().create(level);
        BlockPos m = w.middle();
        b.moveTo(m.getX() + 0.5, m.getY() + 1, m.getZ() + 0.5, 0, 0);
        b.setPersistenceRequired();
        b.setRealm(Realm.byIndex(w.tier + 1));
        level.addFreshEntity(b);
    }

    /** A divine beast has fallen. What it slept on belongs to whoever is still standing. */
    public static void slain(ServerLevel level, DivineBeast beast) {
        if (!isIn(beast)) return;
        World w = at(level, beast.getX());
        if (w == null) return;
        w.alive = false;
        w.slain = level.getServer().overworld().getGameTime();
        data(level.getServer()).setDirty();
        BlockPos m = w.middle().above();
        chest(level, m, "jade", "chests/divine", 0, level.random);
        chest(level, m.west(3), "bronze", "chests/hidden", 0, level.random);
        chest(level, m.east(3), "bronze", "chests/hidden", 0, level.random);
    }

    static void chest(ServerLevel level, BlockPos at, String kind, String loot, int seal, RandomSource random) {
        level.setBlock(at, BuiltInRegistries.BLOCK.get(EndlessHeavens.id(kind + "_chest")).defaultBlockState().setValue(TreasureChestBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(at) instanceof TreasureChestBlock.Entity e)) return;
        e.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, EndlessHeavens.id(loot)), random.nextLong());
        if (seal > 0) e.setSeal(Mth.clamp(seal, 1, 4));
    }

    // --- The land ---

    /** An island with hills around it, so that it feels like a valley and nobody sees how small it is. */
    private static final class Land {
        final ServerLevel level;
        final World w;
        final BlockPos m;
        final RandomSource r;
        final int[] height = new int[(2 * R + 1) * (2 * R + 1)];

        Land(ServerLevel level, World w) {
            this.level = level;
            this.w = w;
            m = w.middle();
            r = RandomSource.create(level.getSeed() ^ w.number * 7919L);
        }

        void set(BlockPos p, BlockState s) { level.setBlock(p, s, Block.UPDATE_CLIENTS); }
        void set(BlockPos p, Block b) { set(p, b.defaultBlockState()); }
        /** The first free block above the ground, or null outside. */
        @Nullable BlockPos top(int x, int z) {
            if (Math.abs(x) > R || Math.abs(z) > R) return null;
            int h = height[(x + R) * (2 * R + 1) + z + R];
            return h == Integer.MIN_VALUE ? null : m.offset(x, h + 1, z);
        }
        Block ground(int depth, double d) {
            return switch (w.kind) {
                case PEACH -> depth == 0 ? Blocks.GRASS_BLOCK : depth < 4 ? Blocks.DIRT : Blocks.STONE;
                case LAKE -> depth == 0 ? Blocks.GRASS_BLOCK : depth < 4 ? Blocks.DIRT : Blocks.CALCITE;
                case RUINS -> depth == 0 ? r.nextInt(5) == 0 ? Blocks.COARSE_DIRT : Blocks.RED_SAND : depth < 3 ? Blocks.RED_SANDSTONE : Blocks.TERRACOTTA;
                case TIGER -> depth == 0 ? Blocks.SNOW_BLOCK : depth < 3 ? Blocks.CALCITE : Blocks.DIORITE;
                case BIRD -> depth == 0 ? r.nextInt(14) == 0 ? Blocks.MAGMA_BLOCK : r.nextInt(3) == 0 ? Blocks.BASALT : Blocks.BLACKSTONE : Blocks.BLACKSTONE;
                case TORTOISE -> depth == 0 ? r.nextInt(3) == 0 ? Blocks.MOSS_BLOCK : Blocks.MUD : depth < 3 ? Blocks.PACKED_MUD : Blocks.DARK_PRISMARINE;
            };
        }

        void build() {
            double[] wave = new double[6];
            for (int i = 0; i < 6; i++) wave[i] = r.nextDouble() * Math.PI * 2;
            boolean wet = w.kind == Kind.LAKE || w.kind == Kind.TORTOISE;
            for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
                double d = Math.sqrt(x * x + z * z), a = Math.atan2(z, x), edge = R - 3 + 1.6 * Math.sin(3 * a + wave[0]) + 1.2 * Math.sin(7 * a + wave[1]);
                int i = (x + R) * (2 * R + 1) + z + R;
                height[i] = Integer.MIN_VALUE;
                if (d > edge) continue;
                double steep = w.kind == Kind.TIGER || w.kind == Kind.BIRD ? 13 : 7, rim = Mth.clamp((d - 20) / (R - 23), 0, 1);
                double hill = steep * rim * rim * (0.65 + 0.35 * Math.sin(5 * a + wave[2]) + 0.25 * Math.sin(9 * a + wave[3]));
                if (z > 0) hill *= Mth.clamp((Math.abs(x) - 4) / 5.0, 0, 1); // the way in stays open
                int h = (int) Math.round(hill);
                boolean pool = wet && d > 7 && d < (w.kind == Kind.LAKE ? 19 : 16);
                if (pool) h = w.kind == Kind.LAKE ? -3 : -1;
                height[i] = h;
                int deep = (int) (5 + (1 - d / edge) * 13 + r.nextInt(2));
                for (int y = 0; y < deep + Math.max(0, h); y++) set(m.offset(x, h - y, z), pool && y == 0 ? w.kind == Kind.LAKE ? Blocks.SAND : Blocks.DARK_PRISMARINE : ground(y, d));
                if (pool) for (int y = h + 1; y <= 0; y++) set(m.offset(x, y, z), Blocks.WATER);
            }
            // A path from the entrance to the middle
            for (int z = R - 7; z > 8; z--) for (int x = -1; x <= 1; x++) {
                BlockPos t = top(x, z);
                if (t == null) continue;
                if (wet && z < 20 && Math.abs(z) > 6) { if (z % 3 != 0) set(m.offset(x, 0, z), Blocks.SMOOTH_QUARTZ); }
                else if (r.nextInt(5) > 0) set(t.below(), w.kind == Kind.BIRD ? Blocks.POLISHED_BLACKSTONE_BRICKS : w.kind == Kind.RUINS ? Blocks.CUT_RED_SANDSTONE : Blocks.STONE_BRICKS);
            }
            switch (w.kind) {
                case PEACH -> peach();
                case LAKE -> lake();
                case RUINS -> ruins();
                default -> lair();
            }
            for (int i = 0; i < 9; i++) { // what everybody comes for
                BlockPos t = somewhere(10, 30);
                if (t != null) set(t.below(), w.tier >= 3 ? ModBlocks.RADIANT_ORE.get() : ModBlocks.SPIRIT_STONE_ORE.get());
            }
        }

        @Nullable BlockPos somewhere(int from, int to) {
            for (int i = 0; i < 12; i++) {
                double a = r.nextDouble() * Math.PI * 2, d = from + r.nextInt(to - from);
                int x = (int) (Math.cos(a) * d), z = (int) (Math.sin(a) * d);
                BlockPos t = top(x, z);
                if (t != null && Math.abs(x) > 3 && level.isEmptyBlock(t) && level.getBlockState(t.below()).isSolid()) return t;
            }
            return null;
        }

        void tree(BlockPos t, Block log, Block leaves, int high) {
            for (int y = 0; y < high; y++) set(t.above(y), log);
            for (BlockPos p : BlockPos.betweenClosed(t.offset(-3, high - 2, -3), t.offset(3, high + 2, 3)))
                if (p.distSqr(t.above(high)) < 10 - r.nextInt(4) && level.isEmptyBlock(p)) set(p.immutable(), leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        }
        void herbs(int count, int age) {
            for (int i = 0; i < count; i++) {
                BlockPos t = somewhere(6, 28);
                if (t != null && level.getBlockState(t.below()).is(net.minecraft.tags.BlockTags.DIRT)) set(t, ModBlocks.HERBS.get(r.nextInt(ModBlocks.HERBS.size())).get().defaultBlockState().setValue(HerbBlock.AGE, r.nextInt(age + 1)));
            }
        }
        /** Four pillars, a roof with bent corners, and something underneath. */
        void pavilion(BlockPos at) {
            Block wood = Blocks.DARK_OAK_PLANKS, roof = Blocks.DARK_PRISMARINE;
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                set(at.offset(x, 0, z), Math.abs(x) == 3 || Math.abs(z) == 3 ? Blocks.STONE_BRICKS : wood);
                for (int y = 1; y < 8; y++) set(at.offset(x, y, z), Blocks.AIR);
                if (Math.abs(x) == 2 && Math.abs(z) == 2) for (int y = 1; y < 5; y++) set(at.offset(x, y, z), Blocks.STRIPPED_MANGROVE_LOG);
            }
            for (int k = 0; k < 4; k++) for (int x = k - 3; x <= 3 - k; x++) for (int z = k - 3; z <= 3 - k; z++) if (k == 3 || Math.abs(x) == 3 - k || Math.abs(z) == 3 - k || k == 0) set(at.offset(x, 5 + k, z), k == 3 ? Blocks.GOLD_BLOCK : roof);
            for (int x = -3; x <= 3; x += 6) for (int z = -3; z <= 3; z += 6) {
                set(at.offset(x, 6, z), Blocks.DARK_PRISMARINE_SLAB);
                set(at.offset(x, 4, z), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
            }
        }
        void live(SpiritBeast.Kind kind, int count, int realm) {
            for (int i = 0; i < count; i++) {
                BlockPos t = somewhere(8, 24);
                if (t != null) spawn(EndlessHeavens.BEASTS.get(kind).get(), t, realm);
            }
        }
        void spawn(EntityType<? extends CultivatorMob> type, BlockPos at, int realm) {
            CultivatorMob e = type.create(level);
            e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360, 0);
            e.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null);
            e.setRealm(Realm.byIndex(realm));
            e.setPersistenceRequired();
            level.addFreshEntity(e);
            if (e instanceof BoneCultivator b) b.rise();
        }

        void peach() {
            for (int i = 0; i < 20; i++) {
                BlockPos t = somewhere(9, 32);
                if (t != null) tree(t, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 4 + r.nextInt(3));
            }
            for (int i = 0; i < 170; i++) {
                BlockPos t = somewhere(5, 33);
                if (t != null && level.getBlockState(t.below()).is(Blocks.GRASS_BLOCK)) set(t, r.nextInt(3) == 0 ? Blocks.PINK_PETALS : r.nextInt(4) == 0 ? Blocks.AZURE_BLUET : Blocks.SHORT_GRASS);
            }
            herbs(34, 3);
            pavilion(m);
            chest(level, m.offset(0, 1, -1), "jade", "chests/hidden", w.tier, r);
            live(SpiritBeast.Kind.MOON_HARE, 3, 1);
            live(SpiritBeast.Kind.STAR_DEER, 2, w.tier);
        }

        void lake() {
            for (int i = 0; i < 12; i++) {
                BlockPos t = somewhere(22, 33);
                if (t == null) continue;
                for (BlockPos q : BlockPos.betweenClosed(t.offset(-1, 0, -1), t.offset(1, 0, 1))) if (r.nextBoolean() && level.isEmptyBlock(q) && level.getBlockState(q.below()).is(net.minecraft.tags.BlockTags.DIRT)) for (int y = 0; y < 5 + r.nextInt(5); y++) set(q.above(y), Blocks.BAMBOO);
            }
            for (int i = 0; i < 26; i++) {
                double a = r.nextDouble() * Math.PI * 2, d = 9 + r.nextInt(9);
                BlockPos q = m.offset((int) (Math.cos(a) * d), 1, (int) (Math.sin(a) * d));
                if (Math.abs(q.getX() - m.getX()) > 1 && level.getBlockState(q.below()).is(Blocks.WATER)) set(q, Blocks.LILY_PAD);
            }
            herbs(18, 2);
            pavilion(m);
            chest(level, m.offset(0, 1, -1), "jade", "chests/hidden", w.tier, r);
            spawn(EndlessHeavens.BEASTS.get(SpiritBeast.Kind.MIRROR_TORTOISE).get(), m.offset(12, 1, 0), w.tier);
            live(SpiritBeast.Kind.CLOUD_CRANE, 2, w.tier);
        }

        void ruins() {
            for (int i = 0; i < 12; i++) { // a ring of pillars, half of them broken
                double a = Math.PI * 2 * i / 12;
                BlockPos t = top((int) Math.round(Math.cos(a) * 14), (int) Math.round(Math.sin(a) * 14));
                if (t == null || Math.abs(t.getX() - m.getX()) < 3 && t.getZ() > m.getZ()) continue;
                int high = 2 + r.nextInt(6);
                for (int y = 0; y < high; y++) set(t.above(y), y == 0 ? Blocks.CHISELED_RED_SANDSTONE : Blocks.CUT_RED_SANDSTONE);
                if (high > 5) set(t.above(high), Blocks.SOUL_LANTERN);
            }
            for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) if (x * x + z * z < 70 && r.nextInt(6) > 0) set(m.offset(x, 0, z), x * x + z * z > 54 ? Blocks.GILDED_BLACKSTONE : (x + z) % 2 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES);
            for (int y = 1; y < 11; y++) for (int x = -1; x <= 1; x++) if (x == 0 || y < 9) set(m.offset(x, y, 0), y > 8 ? Blocks.GOLD_BLOCK : x == 0 ? Blocks.IRON_BLOCK : Blocks.POLISHED_DEEPSLATE); // a sword as large as a house
            for (int x = -3; x <= 3; x++) set(m.offset(x, 8, 0), Blocks.GOLD_BLOCK);
            chest(level, m.offset(0, 1, -7), "jade", "chests/hidden", w.tier, r);
            chest(level, m.offset(-9, 1, 3), "bronze", "chests/rift", Math.max(1, w.tier - 1), r);
            for (int i = 0; i < 3; i++) spawn(EndlessHeavens.BONE_CULTIVATOR.get(), m.offset(i * 4 - 4, 1, -4), i == 1 ? w.tier : Math.max(0, w.tier - 1));
        }

        /** A wide floor to fight on, and what a beast has gathered in a thousand years around it. */
        void lair() {
            Block column = w.kind == Kind.TIGER ? Blocks.QUARTZ_PILLAR : w.kind == Kind.BIRD ? Blocks.POLISHED_BASALT : Blocks.PRISMARINE_BRICKS, light = w.kind == Kind.BIRD ? Blocks.SHROOMLIGHT : Blocks.SEA_LANTERN;
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * 2 * (i + 0.5) / 8;
                BlockPos t = top((int) Math.round(Math.cos(a) * 20), (int) Math.round(Math.sin(a) * 20));
                if (t == null) continue;
                for (int y = 0; y < 7; y++) set(t.above(y), column);
                set(t.above(7), light);
            }
            for (int i = 0; i < 26; i++) { // sharp rocks on the hills
                BlockPos t = somewhere(24, 33);
                if (t == null) continue;
                int high = 2 + r.nextInt(6);
                for (int y = 0; y < high; y++) set(t.above(y), w.kind == Kind.TIGER ? y > high - 2 ? Blocks.SNOW_BLOCK : Blocks.CALCITE : w.kind == Kind.BIRD ? y > high - 2 ? Blocks.MAGMA_BLOCK : Blocks.BASALT : Blocks.MOSSY_COBBLESTONE);
            }
            Block[] hoard = {Blocks.GOLD_BLOCK, Blocks.RAW_GOLD_BLOCK, Blocks.AMETHYST_BLOCK, ModBlocks.RADIANT_ORE.get()};
            for (int i = 0; i < 14; i++) {
                double a = Math.PI + r.nextDouble() * Math.PI;
                BlockPos t = top((int) (Math.cos(a) * 22), (int) (Math.sin(a) * 22));
                if (t != null && level.isEmptyBlock(t)) set(t, hoard[r.nextInt(hoard.length)]);
            }
            if (w.kind == Kind.BIRD) for (int i = 0; i < 5; i++) { // pools of fire at the foot of the hills
                BlockPos t = somewhere(21, 25);
                if (t != null) for (BlockPos q : BlockPos.betweenClosed(t.offset(-1, -1, -1), t.offset(1, -1, 1))) if (level.getBlockState(q.below()).isSolid() && level.isEmptyBlock(q.above()) && walled(q)) set(q.immutable(), Blocks.LAVA);
            }
            if (w.kind == Kind.TORTOISE) for (int i = 0; i < 10; i++) {
                BlockPos t = somewhere(20, 32);
                if (t != null) tree(t, Blocks.MANGROVE_LOG, Blocks.MANGROVE_LEAVES, 4 + r.nextInt(3));
            }
        }
        boolean walled(BlockPos q) {
            for (Direction d : Direction.Plane.HORIZONTAL) if (level.isEmptyBlock(q.relative(d))) return false;
            return true;
        }
    }
}
