package dev.endlessheavens.hidden;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.HerbBlock;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.city.News;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.SpiritWorld;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Places that somebody has hidden behind an array. Where they are follows from the seed of the world.
 * The weak only stumble into them, equals feel that something is wrong with the air, and whoever stands above the maker of the array simply sees it.
 */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class HiddenPlaces {
    /** One place in every square of this many blocks. */
    private static final int CELL = 512, NEAR = 100;
    public static final String FOUND = "treasure_found";

    private HiddenPlaces() {}

    public record Spot(String key, Veil.Kind kind, SmallWorlds.Kind land, int tier, int x, int z) {}

    /** The treasures that somebody has already taken. */
    private static final class Taken extends SavedData {
        final Set<String> keys = new HashSet<>();
        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            ListTag list = new ListTag();
            keys.forEach(k -> list.add(StringTag.valueOf(k)));
            tag.put("keys", list);
            return tag;
        }
        static Taken load(CompoundTag tag, HolderLookup.Provider provider) {
            Taken t = new Taken();
            tag.getList("keys", Tag.TAG_STRING).forEach(k -> t.keys.add(k.getAsString()));
            return t;
        }
    }
    private static Taken taken(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Taken::new, Taken::load), "endlessheavens_taken"); }

    private static long mix(long h) {
        h = (h ^ h >>> 33) * 0xff51afd7ed558ccdL;
        h = (h ^ h >>> 33) * 0xc4ceb9fe1a85ec53L;
        return h ^ h >>> 33;
    }

    /** What is hidden in this square, or null. */
    @Nullable
    public static Spot in(ServerLevel level, int cx, int cz) {
        boolean above = SpiritWorld.is(level);
        if (!above && level.dimension() != Level.OVERWORLD) return null;
        long h = mix(level.getSeed() ^ cx * 341873128712L ^ cz * 132897987541L ^ (above ? 0x7A11L : 0x3C5BL)), g = mix(h);
        if (Math.floorMod(h, 1000L) >= 800 * Config.HIDDEN_PLACES.get()) return null;
        int what = (int) Math.floorMod(h >>> 12, 100L), tier = (above ? 3 : 1) + (what % 10 < 5 ? 0 : 1);
        Veil.Kind kind = what < 50 ? Veil.Kind.TREASURE : Veil.Kind.WORLD;
        int land = (int) Math.floorMod(h >>> 24, 3L) + (what >= 80 ? 3 : 0);
        if (what >= 80) tier = above ? 4 : 2; // the beast itself stands one realm higher
        return new Spot("veil/" + (above ? "s" : "m") + "/" + cx + "/" + cz, kind, SmallWorlds.Kind.byIndex(land), tier,
                cx * CELL + 40 + (int) Math.floorMod(g, CELL - 80L), cz * CELL + 40 + (int) Math.floorMod(g >>> 20, CELL - 80L));
    }

    /** The nearest place where a divine beast sleeps, for those who ask around. */
    @Nullable
    public static Spot lair(ServerPlayer p) {
        Spot best = null;
        double least = Double.MAX_VALUE;
        int cx = Math.floorDiv(p.getBlockX(), CELL), cz = Math.floorDiv(p.getBlockZ(), CELL);
        for (int x = cx - 6; x <= cx + 6; x++) for (int z = cz - 6; z <= cz + 6; z++) {
            Spot s = in(p.serverLevel(), x, z);
            if (s == null || s.kind != Veil.Kind.WORLD || s.land.beast == null) continue;
            double d = p.distanceToSqr(s.x, p.getY(), s.z);
            if (d < least) { least = d; best = s; }
        }
        return best;
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 13 || !p.isAlive() || p.isSpectator() || Config.HIDDEN_PLACES.get() <= 0) return;
        ServerLevel level = p.serverLevel();
        int cx = Math.floorDiv(p.getBlockX() - CELL / 2, CELL), cz = Math.floorDiv(p.getBlockZ() - CELL / 2, CELL);
        for (int x = cx; x <= cx + 1; x++) for (int z = cz; z <= cz + 1; z++) {
            Spot s = in(level, x, z);
            if (s == null || taken(p.server).keys.contains(s.key)) continue;
            double dx = s.x - p.getX(), dz = s.z - p.getZ();
            if (dx * dx + dz * dz > NEAR * NEAR || !level.isPositionEntityTicking(new BlockPos(s.x, 64, s.z))) continue;
            Veil v = veil(level, s);
            if (v != null) feel(p, v);
        }
    }

    /** The array has to stand there as long as somebody is near. */
    @Nullable
    public static Veil veil(ServerLevel level, Spot s) {
        for (Veil v : level.getEntitiesOfClass(Veil.class, new AABB(s.x - 40, level.getMinBuildHeight(), s.z - 40, s.x + 40, level.getMaxBuildHeight(), s.z + 40))) if (v.key().equals(s.key)) return v;
        BlockPos at = place(level, s);
        return at == null ? null : Veil.raise(level, at, s.key, s.kind, s.land, s.tier, false);
    }

    /** Always the same spot in the same land, or null if there is no room for it. */
    @Nullable
    private static BlockPos place(ServerLevel level, Spot s) {
        for (int i = 0; i < 9; i++) {
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(s.x + i % 3 * 12 - 12, 0, s.z + i / 3 * 12 - 12));
            if (level.isLoaded(at) && isGood(level, at)) return at;
        }
        return null;
    }

    private static boolean isGood(ServerLevel level, BlockPos at) {
        if (at.getY() < level.getMinBuildHeight() + 10 || level.structureManager().getStructureWithPieceAt(at, Settlement.PLACES).isValid()) return false;
        for (int x = -4; x <= 4; x += 4) for (int z = -4; z <= 4; z += 4) {
            BlockPos q = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.offset(x, 0, z));
            BlockState ground = level.getBlockState(q.below());
            if (Math.abs(q.getY() - at.getY()) > 3 || !level.getFluidState(q.below()).isEmpty()) return false;
            if (!(ground.is(BlockTags.DIRT) || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(BlockTags.SAND) || ground.is(BlockTags.TERRACOTTA) || ground.is(Blocks.GRAVEL) || ground.is(BlockTags.SNOW))) return false; // somebody has built here
        }
        return true;
    }

    /** Who notices it, and how. */
    static void feel(ServerPlayer p, Veil v) {
        Cultivation c = CultivationLogic.get(p);
        if (c.hasDiscovered(v.key())) return;
        int above = Realm.of(p).ordinal() - v.tier();
        double far = Math.sqrt(p.distanceToSqr(v));
        if (above > 0) found(p, v, "veil_sensed");
        else if (above == 0) {
            if (far < 12) found(p, v, "veil_felt");
            else if (far < 48 && c.discover("near/" + v.key())) CultivationLogic.hint(p, "veil_near");
        } else if (far < 10 && p.getRandom().nextFloat() < (far < 3 ? 0.3F : 0.03F)) found(p, v, "veil_luck"); // nobody can look for luck
    }

    private static void found(ServerPlayer p, Veil v, String how) {
        Cultivation c = CultivationLogic.get(p);
        c.discover(v.key());
        CultivationLogic.addInsight(p, 5);
        p.sendSystemMessage(Component.translatable("message.endlessheavens." + how, dev.endlessheavens.road.MilestoneBlock.compass(v.position().subtract(p.position())), Math.round(p.distanceTo(v))).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.AMBIENT, 1, 0.7F);
        if (c.standing.tracked == null) SectLogic.track(p, v.blockPosition(), "track.endlessheavens.veil");
        c.markChanged();
    }

    // --- Behind it ---

    static void open(ServerPlayer p, Veil v) {
        if (v.kind() == Veil.Kind.WORLD) {
            if (v.blockPosition().equals(CultivationLogic.get(p).standing.tracked)) SectLogic.track(p, null, "");
            SmallWorlds.enter(p, v.key(), v.land(), v.tier());
            return;
        }
        if (!taken(p.server).keys.add(v.key())) return;
        taken(p.server).setDirty();
        court(p.serverLevel(), v.blockPosition(), v.tier());
        v.discard();
        Cultivation c = CultivationLogic.get(p);
        c.discover(FOUND);
        CultivationLogic.addInsight(p, 10);
        p.sendSystemMessage(Component.translatable("message.endlessheavens.veil_opens").withStyle(ChatFormatting.GOLD));
        News.add(p.server, "hidden_found", p.getDisplayName(), v.getBlockX() / 100 * 100, v.getBlockZ() / 100 * 100);
    }

    /** The array falls, and what it has hidden for a thousand years stands in the light again. */
    static void court(ServerLevel level, BlockPos at, int tier) {
        var r = level.random;
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 4.6) continue;
            BlockPos q = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.offset(x, 0, z));
            if (Math.abs(q.getY() - at.getY()) > 3 || !level.getFluidState(q.below()).isEmpty() || !level.getBlockState(q).canBeReplaced()) continue;
            if (x == 0 && z == 0) {
                level.setBlockAndUpdate(q.below(), dev.endlessheavens.block.DecoBlocks.ALL.get("white_marble").get().defaultBlockState());
                SmallWorlds.chest(level, q, "jade", "chests/hidden", tier, r);
            } else if (d > 3.4 && Math.abs(x) == Math.abs(z)) {
                for (int y = 0; y < 3; y++) if (level.getBlockState(q.above(y)).canBeReplaced()) level.setBlockAndUpdate(q.above(y), y == 2 ? Blocks.LANTERN.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState());
            } else if (d < 1.6) level.setBlockAndUpdate(q.below(), dev.endlessheavens.block.DecoBlocks.ALL.get("white_marble").get().defaultBlockState());
            else if (r.nextInt(3) == 0) {
                level.setBlockAndUpdate(q.below(), Blocks.MOSS_BLOCK.defaultBlockState());
                level.setBlockAndUpdate(q, ModBlocks.HERBS.get(r.nextInt(ModBlocks.HERBS.size())).get().defaultBlockState().setValue(HerbBlock.AGE, 1 + r.nextInt(3)));
            }
        }
        Qi.far(level, Qi.of(Qi.Look.BEAM, 0xFFD872, 14, 70), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 1, 0, 0, 0, 0);
        Qi.send(level, Qi.of(Qi.Look.RUNE, 0xFFD872, 1.3F, 60), at.getX() + 0.5, at.getY() + 1.4, at.getZ() + 0.5, 24, 2, 1, 2, 0.02);
        level.playSound(null, at, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 2, 1.4F);
    }
}
