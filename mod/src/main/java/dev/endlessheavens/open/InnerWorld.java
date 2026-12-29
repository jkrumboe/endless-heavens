package dev.endlessheavens.open;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Flight;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.star.StarSea;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The small worlds that World Creators carry with them. All of them lie in one dimension, far enough apart that nobody sees another one. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class InnerWorld {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, EndlessHeavens.id("inner_world"));
    public static final int APART = 2048, HEIGHT = 100, BIRTH = 10;
    /** From the middle to the edge, by size. */
    public static final int[] SIZES = {BIRTH, 24, 36, 52, 70, 92};
    public static final int LARGEST = SIZES.length - 1;
    public static final String GROWN = "world_grown";
    private static final int BOTTOM = 34, QUIET = 100;
    /** How long all worlds together may grow within one tick, in nanoseconds. */
    private static final long TIME = 5_000_000;
    /** So much grows in a tick. The server could do more, but the light on the player's side would not keep up. New land counts three times. */
    private static final int PACE = 210;
    /** What is built when a world reaches a size: a template, how deep its floor lies in it, and where it stands. */
    private record Mark(String template, int size, double turn, double out) {
        int x() { return (int) Math.round(Math.cos(turn) * out); }
        int z() { return (int) Math.round(Math.sin(turn) * out); }
    }
    private static final List<Mark> MARKS = List.of(new Mark("road_teahouse", 2, 2.4, 22), new Mark("own_garden", 3, 0.5, 34), new Mark("own_quarters", 4, 4.0, 49), new Mark("own_library", 5, 5.5, 67));

    private static final int EDGE = 3;

    private InnerWorld() {}

    public static boolean is(Level level) { return level.dimension() == KEY; }

    public static final class World {
        public final UUID owner;
        public final int slot;
        public final int[] parts;
        public String name;
        /** 0 as long as nobody has finished it. */
        public int size;
        /** How far the land reaches, and how far it is growing now. */
        int radius, goal, next;

        World(UUID owner, int slot, int[] parts, String name) {
            this.owner = owner;
            this.slot = slot;
            this.parts = parts;
            this.name = name;
        }

        public int part(WorldPart p) { return parts[p.ordinal()]; }
        /** The first block of air above the middle. */
        public BlockPos middle() { return new BlockPos(slot * APART + APART / 2, HEIGHT, row() * APART + APART / 2); }
        /** The biomes lie like the squares of a chess board with four colours, and this is the square that fits the ground. */
        int row() { return Math.floorMod(part(WorldPart.GROUND) - slot, 4); }
        public boolean isGrowing() { return goal > radius; }
        public int radius() { return radius; }
    }

    static final class Data extends SavedData {
        final Map<UUID, World> all = new HashMap<>();
        int slots;

        static Data load(CompoundTag tag, HolderLookup.Provider provider) {
            Data d = new Data();
            d.slots = tag.getInt("slots");
            for (Tag t : tag.getList("all", Tag.TAG_COMPOUND)) {
                CompoundTag one = (CompoundTag) t;
                if (one.getIntArray("parts").length != 4) continue;
                World w = new World(one.getUUID("owner"), one.getInt("slot"), one.getIntArray("parts"), one.getString("name"));
                w.size = Mth.clamp(one.getInt("size"), 0, LARGEST);
                w.radius = one.getInt("radius");
                w.goal = one.getInt("goal");
                w.next = one.getInt("next");
                d.all.put(w.owner, w);
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putInt("slots", slots);
            ListTag list = new ListTag();
            for (World w : all.values()) {
                CompoundTag one = new CompoundTag();
                one.putUUID("owner", w.owner);
                one.putInt("slot", w.slot);
                one.putIntArray("parts", w.parts);
                one.putString("name", w.name);
                one.putInt("size", w.size);
                one.putInt("radius", w.radius);
                one.putInt("goal", w.goal);
                one.putInt("next", w.next);
                list.add(one);
            }
            tag.put("all", list);
            return tag;
        }
    }

    static Data data(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load), "endlessheavens_inner_worlds"); }
    @Nullable
    public static World of(ServerPlayer p) { return data(p.server).all.get(p.getUUID()); }

    /** Whose world this is, or null. */
    @Nullable
    public static World at(ServerLevel level, double x, double z) {
        if (!is(level)) return null;
        int slot = Mth.floor(x / APART), row = Mth.floor(z / APART);
        for (World w : data(level.getServer()).all.values()) if (w.slot == slot && w.row() == row) return w;
        return null;
    }

    /** The unfinished world of somebody who is about to try. What an earlier attempt has left behind stays there, but nobody goes back to it. */
    static World begin(ServerPlayer p, int[] parts) {
        Data d = data(p.server);
        World w = new World(p.getUUID(), d.slots++, parts.clone(), p.getGameProfile().getName());
        d.all.put(w.owner, w);
        d.setDirty();
        return w;
    }

    static void finish(ServerPlayer p, World w) {
        w.size = 1;
        grow(p.serverLevel(), w, SIZES[1]);
        data(p.server).setDirty();
    }

    /** For pictures: a new world out of what has been chosen, or the same one at once in another size. Returns its middle. */
    public static BlockPos forShow(ServerPlayer p, int size) {
        World w = size == 1 ? begin(p, CultivationLogic.get(p).worldParts()) : of(p);
        ServerLevel inner = p.server.getLevel(KEY);
        for (int s = Math.max(1, w.size + (size == 1 ? 0 : 1)); s <= size; s++) {
            w.size = s;
            grow(inner, w, SIZES[s]);
            complete(inner, w);
        }
        if (!is(p.level())) enter(p, w);
        return w.middle();
    }

    // --- Land ---

    private static double height(World w, SimplexNoise noise, int dx, int dz) {
        double d = Math.sqrt(dx * dx + dz * dz), n = noise.getValue(dx * 0.028, dz * 0.028) + 0.4 * noise.getValue(dx * 0.08 + 50, dz * 0.08);
        double h = switch (w.part(WorldPart.GROUND)) {
            case WorldPart.LAKES -> 3.4 * n - 0.7;
            case WorldPart.PEAKS -> 21 * Math.pow(Math.max(0, n + 0.1), 1.5);
            case WorldPart.EMBERS -> 5 * n;
            default -> 3 * n;
        };
        double flat = HeavenMap.smooth(9, 17, d);
        for (Mark m : MARKS) flat = Math.min(flat, HeavenMap.smooth(10, 17, Math.sqrt((dx - m.x()) * (dx - m.x()) + (dz - m.z()) * (dz - m.z()))));
        return h * flat;
    }

    /** How thick the rock is, if the world reaches this far. */
    private static int depth(double d, int radius) { return d >= radius ? 0 : 2 + (int) (0.5 * radius * Math.sqrt(1 - d * d / (radius * (double) radius))); }

    private static final Map<Integer, int[]> RINGS = new HashMap<>();
    /** All columns within a radius, the inner ones first. */
    private static int[] ring(int radius) {
        return RINGS.computeIfAbsent(radius, r -> {
            List<int[]> all = new ArrayList<>();
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (x * x + z * z < r * r) all.add(new int[] {x, z});
            all.sort(Comparator.comparingInt(a -> a[0] * a[0] + a[1] * a[1]));
            return all.stream().mapToInt(a -> (a[0] + 512) << 10 | a[1] + 512).toArray();
        });
    }

    /** The world gets larger from now on, a little with every tick. */
    static void grow(ServerLevel any, World w, int radius) {
        if (radius <= Math.max(w.goal, w.radius)) return;
        if (w.isGrowing()) step(any.getServer().getLevel(KEY), w, Long.MAX_VALUE);
        w.goal = radius;
        w.next = 0;
        data(any.getServer()).setDirty();
    }

    /** For measuring: grows as it would in a real game. */
    public static void growForShow(ServerPlayer p, int size) {
        World w = of(p);
        w.size = size;
        grow(p.server.getLevel(KEY), w, SIZES[size]);
    }
    public static boolean isGrowing(ServerPlayer p) { return of(p).isGrowing(); }

    /** For births and tests: at once. */
    static void complete(ServerLevel inner, World w) { if (w.isGrowing()) step(inner, w, Long.MAX_VALUE); }

    private static void step(ServerLevel level, World w, long time) {
        long start = System.nanoTime();
        int[] all = ring(w.goal);
        SimplexNoise noise = new SimplexNoise(new LegacyRandomSource(w.slot * 7919L + 13));
        BlockPos middle = w.middle();
        RandomSource r = level.random;
        for (int done = 0; w.next < all.length && (time == Long.MAX_VALUE || done < PACE && ((w.next & 7) != 0 || System.nanoTime() - start < time)); w.next++) {
            int dx = (all[w.next] >> 10) - 512, dz = (all[w.next] & 1023) - 512;
            done += dx * dx + dz * dz < w.radius * w.radius ? 1 : 3;
            column(level, w, noise, middle, dx, dz, r);
        }
        data(level.getServer()).setDirty();
        if (w.next < all.length) return;
        int before = w.radius;
        w.radius = w.goal;
        w.next = 0;
        for (Mark m : MARKS) if (SIZES[m.size] > before && SIZES[m.size] <= w.radius) StarSea.place(level, middle.offset(m.x(), 0, m.z()), m.template, 1);
        if (before < BIRTH) heartOf(level, middle);
        if (before < SIZES[4] && w.radius >= SIZES[4]) settle(level, w);
        data(level.getServer()).setDirty();
    }

    private static void column(ServerLevel level, World w, SimplexNoise noise, BlockPos middle, int dx, int dz, RandomSource r) {
        double d = Math.sqrt(dx * dx + dz * dz), rough = 1.06 + 0.06 * noise.getValue(90 + 1.3 * dx / Math.max(1, d), 7 + 1.3 * dz / Math.max(1, d)), at = d * rough; // never less than d, or columns outside the ring would count as built
        int now = depth(at, w.goal), old = w.radius == 0 ? 0 : depth(at, w.radius);
        if (now == 0) return;
        double h = height(w, noise, dx, dz) * (1 - 0.8 * HeavenMap.smooth(0.88, 1, at / SIZES[LARGEST]));
        int ground = w.part(WorldPart.GROUND), x = middle.getX() + dx, z = middle.getZ() + dz, y = HEIGHT - 1 + (int) Math.floor(h);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
        // whatever flows is held by a bank at the edge. It sinks again when the world grows, unless somebody has built on it
        int level0 = ground == WorldPart.LAKES ? HEIGHT - 1 : HEIGHT - 3;
        boolean low = (ground == WorldPart.LAKES || ground == WorldPart.EMBERS) && y < level0;
        Block bank = ground == WorldPart.LAKES ? Blocks.SAND : Blocks.SMOOTH_BASALT;
        if (low && old > 0 && at >= w.radius - EDGE && level.getBlockState(pos.setY(level0)).is(bank) && level.isEmptyBlock(pos.setY(level0 + 1))) {
            boolean still = at >= w.goal - EDGE;
            for (int up = y + 1; !still && up <= level0; up++) level.setBlock(pos.setY(up), (ground == WorldPart.LAKES ? Blocks.WATER : Blocks.LAVA).defaultBlockState(), 2);
        }
        if (low && old == 0 && at >= w.goal - EDGE) {
            for (int up = y; up <= level0; up++) level.setBlock(pos.setY(up), (up == level0 ? bank : ground == WorldPart.LAKES ? Blocks.CALCITE : Blocks.BLACKSTONE).defaultBlockState(), 2);
        } else if (old == 0) {
            boolean wet = low && ground == WorldPart.LAKES, hot = low && !wet;
            pos.setY(y);
            BlockState top = (switch (ground) {
                case WorldPart.LAKES -> wet ? Blocks.CLAY : Blocks.GRASS_BLOCK;
                case WorldPart.PEAKS -> y > HEIGHT + 13 ? Blocks.SNOW_BLOCK : y > HEIGHT + 6 ? Blocks.STONE : Blocks.GRASS_BLOCK;
                case WorldPart.EMBERS -> hot ? Blocks.MAGMA_BLOCK : (dx * 7 + dz * 13 & 7) < 3 ? Blocks.BLACKSTONE : Blocks.BASALT;
                default -> Blocks.GRASS_BLOCK;
            }).defaultBlockState();
            level.setBlock(pos, top, 2);
            if (low) for (int up = y + 1; up <= level0; up++) level.setBlock(pos.setY(up), (wet ? Blocks.WATER : Blocks.LAVA).defaultBlockState(), 2);
            if (!wet && !hot && d > 13) plant(level, w, new BlockPos(x, y + 1, z), top, r);
        }
        for (int i = Math.max(1, old + (old > 0 ? (int) Math.max(0, h) : 0)); i < now + Math.max(0, (int) h); i++) {
            pos.set(x, y - i, z);
            if (!level.isEmptyBlock(pos)) continue;
            int luck = r.nextInt(420);
            Block b = i < 4 && ground != WorldPart.EMBERS && y < HEIGHT + 6 ? Blocks.DIRT : i > 5 && luck == 0 ? ModBlocks.STAR_IRON_ORE.get() : i > 5 && luck < 4 ? ModBlocks.SPIRIT_STONE_ORE.get()
                    : ground == WorldPart.EMBERS ? Blocks.BLACKSTONE : ground == WorldPart.LAKES ? Blocks.CALCITE : luck < 40 ? Blocks.ANDESITE : Blocks.STONE;
            level.setBlock(pos, b.defaultBlockState(), 18);
        }
    }

    private static void plant(ServerLevel level, World w, BlockPos at, BlockState top, RandomSource r) {
        boolean grass = top.is(Blocks.GRASS_BLOCK);
        for (Mark m : MARKS) if (at.distToCenterSqr(w.middle().getX() + m.x(), at.getY(), w.middle().getZ() + m.z()) < 130) return;
        int luck = r.nextInt(1000);
        if (!grass) {
            if (top.is(Blocks.BASALT) && luck < 22) for (int i = 0; i < 1 + r.nextInt(4); i++) level.setBlock(at.above(i), Blocks.BASALT.defaultBlockState(), 2);
            else if (top.is(Blocks.BLACKSTONE) && luck < 12) level.setBlock(at, ModBlocks.HERBS.get(r.nextInt(ModBlocks.HERBS.size())).get().defaultBlockState(), 2);
            return;
        }
        if (luck < 9) {
            String tree = switch (w.part(WorldPart.GROUND)) {
                case WorldPart.LAKES -> "endlessheavens:lake_willow";
                case WorldPart.PEAKS -> "minecraft:spruce";
                default -> r.nextInt(3) == 0 ? "minecraft:cherry" : "endlessheavens:heaven_tree";
            };
            level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOptional(ResourceLocation.parse(tree)).ifPresent(f -> f.place(level, level.getChunkSource().getGenerator(), r, at));
        } else if (luck < 15) level.setBlock(at, ModBlocks.HERBS.get(r.nextInt(ModBlocks.HERBS.size())).get().defaultBlockState(), 2);
        else if (luck < 170) level.setBlock(at, Blocks.SHORT_GRASS.defaultBlockState(), 2);
        else if (luck < 200) level.setBlock(at, new Block[] {Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.ALLIUM}[Math.floorMod(at.getX() / 6 + at.getZ() / 7, 4)].defaultBlockState(), 2);
    }

    /** The stone in the middle, from which everything grows. */
    private static void heartOf(ServerLevel level, BlockPos middle) {
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d < 5.3) level.setBlock(middle.offset(x, -1, z), (d > 4.3 ? Blocks.QUARTZ_BRICKS : Math.abs(d - 2.6) < 0.5 ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.POLISHED_DIORITE).defaultBlockState(), 2);
        }
        level.setBlock(middle, ModBlocks.WORLD_CRADLE.get().defaultBlockState(), 2);
    }

    /** At a certain size people are suddenly there, and say that they have always been. */
    private static void settle(ServerLevel level, World w) {
        Mark home = MARKS.get(2);
        for (int i = 0; i < 4; i++) {
            Citizen c = EndlessHeavens.CITIZEN.get().create(level);
            BlockPos at = dev.endlessheavens.sect.SectLogic.openSpot(level, w.middle().offset(home.x(), 0, home.z()), 11, level.random);
            c.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            c.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
            c.setKind(i == 3 ? Citizen.Kind.CHILD : Citizen.Kind.CITIZEN);
            c.setPersistenceRequired();
            level.addFreshEntity(c);
        }
    }

    // --- In and out ---

    private static final Map<UUID, Long> HURT = new HashMap<>();
    /** Who is a guest where. Guests that nobody has let in are sent away. */
    private static final Map<UUID, Set<Integer>> GUESTS = new HashMap<>();

    /** The key of the breakthrough, once there is nothing left to break through. */
    public static void toggle(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        if (!p.isAlive() || p.isSpectator() || c.inTribulation()) return;
        if (is(p.level())) {
            leave(p);
            return;
        }
        World w = of(p);
        if (w == null && c.hasWorldParts()) finish(p, w = begin(p, c.worldParts())); // only commands get this far without a birth
        if (w == null) {
            CultivationLogic.hint(p, "world.none");
            return;
        }
        if (dev.endlessheavens.rift.Rift.is(p.level()) || dev.endlessheavens.hidden.HiddenRealms.is(p.level())) {
            CultivationLogic.hint(p, "world.not_here");
            return;
        }
        long quiet = HURT.getOrDefault(p.getUUID(), 0L) + QUIET - p.server.overworld().getGameTime();
        if (quiet > 0 && quiet <= QUIET && !p.isCreative()) {
            CultivationLogic.hint(p, "world.fight", Mth.positiveCeilDiv((int) quiet, 20));
            return;
        }
        List<ServerPlayer> near = p.serverLevel().players().stream().filter(q -> q != p && q.isAlive() && !q.isSpectator() && q.distanceToSqr(p) < 36 && !CultivationLogic.get(q).inTribulation()).toList();
        World mine = w;
        enter(p, mine);
        for (ServerPlayer q : near) Dialogue.open(q, null, Component.translatable("dialogue.endlessheavens.world.title", mine.name), Page.of("world.invite", p.getDisplayName()).option("world.follow", g -> {
            if (!is(g.level()) && !g.isPassenger() && !CultivationLogic.get(g).inTribulation() && p.isAlive() && at(p.serverLevel(), p.getX(), p.getZ()) == mine) enter(g, mine);
            return null;
        }).leave());
    }

    static void enter(ServerPlayer p, World w) {
        ServerLevel inner = p.server.getLevel(KEY);
        if (inner == null) return;
        Cultivation c = CultivationLogic.get(p);
        if (!is(p.level())) {
            c.worldFrom = p.position();
            c.worldFromName = p.level().dimension().location().toString();
        }
        Qi.burst(p.serverLevel(), p.getX(), p.getY(), p.getZ(), 0xFFE2A0, 40, 0.12);
        if (w.radius < BIRTH) {
            grow(inner, w, BIRTH);
            complete(inner, w);
        }
        GUESTS.computeIfAbsent(p.getUUID(), u -> new HashSet<>()).add(w.slot);
        Flight.stop(p, false);
        CultivationLogic.standUp(p);
        put(p, inner, w);
        c.worldSky = w.part(WorldPart.SKY);
        c.markChanged();
        inner.playSound(null, p.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.25F, 1.5F);
        if (w.size > 0) CultivationLogic.title(p, Component.translatable("dialogue.endlessheavens.world.title", w.name), "world_inside");
    }

    private static void put(ServerPlayer p, ServerLevel inner, World w) {
        BlockPos m = w.middle();
        p.teleportTo(inner, m.getX() + 0.5, m.getY() + 0.1, m.getZ() + 3.5, 180, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }

    public static void leave(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        ServerLevel back = c.worldFrom == null || c.worldFromName.isEmpty() ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(c.worldFromName)));
        Vec3 at = c.worldFrom;
        if (back == null || is(back)) {
            back = p.server.overworld();
            at = Vec3.atBottomCenterOf(back.getSharedSpawnPos());
        }
        Flight.stop(p, false);
        CultivationLogic.standUp(p);
        p.teleportTo(back, at.x, at.y, at.z, p.getYRot(), 0);
        p.resetFallDistance();
        c.worldFrom = null;
        c.worldFromName = "";
        c.markChanged();
        back.playSound(null, p.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.25F, 1.2F);
    }

    public static void tick(ServerPlayer p, Cultivation c) {
        if (!is(p.level()) || p.isSpectator() || !p.isAlive()) return;
        ServerLevel level = p.serverLevel();
        World w = at(level, p.getX(), p.getZ());
        if (WorldBirth.isRunning(p)) return;
        boolean mine = w != null && w.owner.equals(p.getUUID()), welcome = mine || p.isCreative() || GUESTS.getOrDefault(p.getUUID(), Set.of()).contains(w == null ? -1 : w.slot);
        if (w == null || w.size == 0 || !welcome) { // the world is gone, or was never finished
            leave(p);
            return;
        }
        if (c.worldSky != w.part(WorldPart.SKY)) {
            c.worldSky = w.part(WorldPart.SKY);
            c.markChanged();
        }
        if (p.getY() < BOTTOM && !(p.isCreative() && p.getAbilities().flying)) {
            Flight.stop(p, false);
            put(p, level, w);
            CultivationLogic.hint(p, "world.fall");
        }
        if (p.tickCount % 20 != 0 || w.part(WorldPart.HEART) != WorldPart.GENTLE) return;
        if (p.getHealth() < p.getMaxHealth()) p.heal(p.getMaxHealth() * 0.02F);
        c.setDeviation(c.deviation() - 0.3F);
    }

    // --- What the heart of a world does to whoever is inside ---

    private static boolean has(Level level, double x, double z, int heart) {
        if (!(level instanceof ServerLevel s) || !is(level)) return false;
        World w = at(s, x, z);
        return w != null && w.size > 0 && w.part(WorldPart.HEART) == heart;
    }
    /** How much more the body learns here. */
    public static float training(ServerPlayer p) { return has(p.level(), p.getX(), p.getZ(), WorldPart.HEAVY) ? 2 : 1; }
    /** How much faster herbs grow old here. */
    public static double growth(ServerLevel level, BlockPos pos) { return has(level, pos.getX(), pos.getZ(), WorldPart.BRIGHT) ? 3 : 1; }
    public static float density(ServerLevel level, BlockPos pos) {
        World w = at(level, pos.getX(), pos.getZ());
        return w == null || w.size == 0 ? 1.5F : 2.4F + 0.25F * w.size + (w.part(WorldPart.HEART) == WorldPart.DEEP ? 1.5F : 0);
    }

    /** The stone in the middle: here a world is fed. */
    static void heart(ServerPlayer p) {
        World w = at(p.serverLevel(), p.getX(), p.getZ());
        if (w == null || WorldBirth.isRunning(p)) return;
        Component name = Component.translatable("dialogue.endlessheavens.world.title", w.name);
        boolean mine = w.owner.equals(p.getUUID());
        Page page;
        if (!mine) page = Page.of("world.guest", w.name);
        else if (w.size >= LARGEST) page = Page.of("world.full");
        else {
            var price = WorldPart.growth(w.size);
            page = Page.of(w.isGrowing() ? "world.growing" : "world.stone", w.size, LARGEST, WorldPart.list(p, price), Component.translatable("dialogue.endlessheavens.world.next." + (w.size + 1)));
            if (!w.isGrowing()) page.option(Component.translatable("dialogue.endlessheavens.world.feed"), WorldPart.canPay(p, price), q -> {
                feed(q);
                return null;
            });
        }
        Dialogue.open(p, null, name, page.option("world.leave", q -> {
            leave(q);
            return null;
        }).leave());
    }

    static boolean feed(ServerPlayer p) {
        World w = of(p);
        if (w == null || w.size == 0 || w.size >= LARGEST || w.isGrowing() || !WorldPart.pay(p, WorldPart.growth(w.size))) return false;
        w.size++;
        grow(p.serverLevel(), w, SIZES[w.size]);
        BlockPos m = w.middle();
        if (is(p.level())) {
            Qi.far(p.serverLevel(), Qi.of(Qi.Look.BEAM, 0xFFE2A0, 70, 120), m.getX() + 0.5, m.getY(), m.getZ() + 0.5, 1, 0, 0, 0, 0);
            p.serverLevel().playSound(null, m, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.6F, 0.6F);
        }
        p.sendSystemMessage(Component.translatable("message.endlessheavens.world.grows", w.size, LARGEST).withStyle(ChatFormatting.GOLD));
        if (w.size == LARGEST) CultivationLogic.get(p).discover(GROWN);
        return true;
    }

    // --- Events ---

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        ServerLevel inner = event.getServer().getLevel(KEY);
        if (inner == null || inner.players().isEmpty()) return; // it goes on when somebody looks
        for (World w : data(event.getServer()).all.values()) if (w.isGrowing() && inner.players().stream().anyMatch(p -> at(inner, p.getX(), p.getZ()) == w)) step(inner, w, TIME);
    }

    @SubscribeEvent
    static void onHurt(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p && event.getSource().getEntity() != null) HURT.put(p.getUUID(), p.server.overworld().getGameTime());
    }

    /** The law of the end gives back what others lose. */
    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || event.getEntity() == p) return;
        Cultivation c = CultivationLogic.get(p);
        if (c.law() == WorldPart.END) c.setQi(c.qi() + c.maxQi() * 0.1F);
    }

    @SubscribeEvent
    static void onStop(ServerStoppedEvent event) {
        HURT.clear();
        GUESTS.clear();
        WorldBirth.clear();
    }
}
