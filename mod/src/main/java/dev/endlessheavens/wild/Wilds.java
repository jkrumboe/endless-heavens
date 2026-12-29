package dev.endlessheavens.wild;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.entity.SpiritBeast.Kind;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.world.Settlement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Who lives where. Beasts come into sight near players, in old land as well as in new, and leave when nobody looks. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Wilds {
    private static final int MOST = 8;
    /** Peaceful ones and their usual number, by region. */
    private static final Map<String, List<Kind>> STARS = Map.of(
            "star_harbour", List.of(Kind.VOID_RAY),
            "star_verdant", List.of(Kind.STAR_DEER, Kind.VOID_RAY, Kind.MOON_HARE, Kind.CLOUD_CRANE),
            "star_ember", List.of(Kind.IRONBACK_BOAR, Kind.ASTRAL_LION, Kind.VOID_RAY),
            "star_frost", List.of(Kind.FROST_WOLF, Kind.VOID_RAY),
            "star_iron", List.of(Kind.ASTRAL_LION, Kind.VOID_RAY, Kind.IRONBACK_BOAR),
            "star_broken", List.of(Kind.VOID_RAY, Kind.VOID_RAY, Kind.ASTRAL_LION),
            "star_void", List.of());
    private static final Map<String, List<Kind>> HEAVEN = Map.of(
            "heaven_city", List.of(Kind.CLOUD_KUN),
            "heaven_life", List.of(Kind.STAR_DEER, Kind.MOON_HARE, Kind.CLOUD_KUN, Kind.CLOUD_CRANE),
            "heaven_calm", List.of(Kind.MIRROR_TORTOISE, Kind.CLOUD_CRANE, Kind.CLOUD_KUN),
            "heaven_force", List.of(Kind.ASTRAL_LION, Kind.VOID_RAY),
            "heaven_end", List.of(Kind.VOID_RAY, Kind.ASTRAL_LION, Kind.CLOUD_KUN),
            "heaven_sea", List.of(Kind.CLOUD_KUN));
    private static final Map<String, List<Kind>> PEACE = Map.of(
            "cloud_pillars", List.of(Kind.CLOUD_CRANE, Kind.STAR_DEER, Kind.CLOUD_CRANE, Kind.FROST_WOLF),
            "bamboo_sea", List.of(Kind.MOON_HARE, Kind.CLOUD_CRANE, Kind.MOON_HARE, Kind.STAR_DEER),
            "plum_valley", List.of(Kind.STAR_DEER, Kind.MOON_HARE, Kind.STAR_DEER, Kind.CLOUD_CRANE),
            "jade_lakes", List.of(Kind.MIRROR_TORTOISE, Kind.CLOUD_CRANE, Kind.MIRROR_TORTOISE, Kind.STAR_DEER),
            "ashen_wasteland", List.of(Kind.MARSH_SERPENT, Kind.IRONBACK_BOAR),
            "blood_marsh", List.of(Kind.MARSH_SERPENT, Kind.MARSH_SERPENT, Kind.MIRROR_TORTOISE),
            "heavenly_plains", List.of(Kind.STAR_DEER, Kind.CLOUD_CRANE, Kind.MOON_HARE),
            "maple_sea", List.of(Kind.STAR_DEER, Kind.MOON_HARE),
            "star_forest", List.of(Kind.MOON_HARE, Kind.STAR_DEER),
            "thunder_peaks", List.of(Kind.CLOUD_CRANE, Kind.FROST_WOLF));

    private Wilds() {}

    private static String region(Holder<Biome> biome) {
        return biome.unwrapKey().filter(k -> k.location().getNamespace().equals(EndlessHeavens.MODID)).map(k -> k.location().getPath()).orElse("");
    }

    /** Who may be met at this place. */
    public static List<Kind> living(ServerLevel level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        List<Kind> own = PEACE.get(region(biome));
        if (own == null) own = STARS.get(region(biome));
        if (own == null) own = HEAVEN.get(region(biome));
        if (own != null) return own;
        if (biome.is(Tags.Biomes.IS_SWAMP)) return List.of(Kind.MARSH_SERPENT, Kind.MIRROR_TORTOISE);
        if (biome.is(BiomeTags.IS_RIVER) || biome.is(BiomeTags.IS_BEACH)) return List.of(Kind.MIRROR_TORTOISE, Kind.CLOUD_CRANE);
        if (biome.is(Tags.Biomes.IS_SNOWY)) return List.of(Kind.FROST_WOLF, Kind.MOON_HARE);
        if (biome.is(BiomeTags.IS_MOUNTAIN)) return List.of(Kind.CLOUD_CRANE, Kind.FROST_WOLF, Kind.STAR_DEER);
        if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA)) return List.of(Kind.STAR_DEER, Kind.MOON_HARE, Kind.STAR_DEER);
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(Tags.Biomes.IS_DESERT)) return List.of();
        return biome.is(BiomeTags.IS_OVERWORLD) ? List.of(Kind.STAR_DEER, Kind.MOON_HARE) : List.of();
    }

    /** Whose nest lies here. Always the same at the same place. */
    public static Kind guardian(ServerLevel level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        boolean other = (Mth.getSeed(pos) >> 11 & 1) == 0;
        return switch (region(biome)) {
            case "star_harbour", "star_verdant", "star_ember", "star_iron", "star_broken" -> Kind.ASTRAL_LION;
            case "heaven_life", "heaven_calm" -> other ? Kind.MIST_TIGER : Kind.CLOUD_CRANE;
            case "heaven_force", "heaven_end", "heaven_city" -> Kind.ASTRAL_LION;
            case "star_frost" -> Kind.FROST_WOLF;
            case "cloud_pillars", "thunder_peaks" -> other ? Kind.FROST_WOLF : Kind.CLOUD_CRANE;
            case "bamboo_sea", "star_forest" -> other ? Kind.MIST_TIGER : Kind.CLOUD_CRANE;
            case "blood_marsh" -> Kind.MARSH_SERPENT;
            case "ashen_wasteland" -> other ? Kind.MARSH_SERPENT : Kind.IRONBACK_BOAR;
            case "jade_lakes" -> other ? Kind.CLOUD_CRANE : Kind.IRONBACK_BOAR;
            case "plum_valley", "maple_sea", "heavenly_plains" -> other ? Kind.MIST_TIGER : Kind.IRONBACK_BOAR;
            default -> biome.is(Tags.Biomes.IS_SWAMP) ? Kind.MARSH_SERPENT : biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(Tags.Biomes.IS_SNOWY) ? Kind.FROST_WOLF : other ? Kind.MIST_TIGER : Kind.IRONBACK_BOAR;
        };
    }

    /** Usual size of a group. */
    private static int group(Kind kind, RandomSource r) {
        return switch (kind) {
            case STAR_DEER -> 4 + r.nextInt(3);
            case FROST_WOLF -> 2 + r.nextInt(3);
            case CLOUD_CRANE, MOON_HARE -> 1 + r.nextInt(3);
            default -> 1;
        };
    }

    public static SpiritBeast create(ServerLevel level, Kind kind, Realm realm, BlockPos at) {
        SpiritBeast b = EndlessHeavens.BEASTS.get(kind).get().create(level);
        b.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        b.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        b.setRealm(realm);
        return b;
    }

    /** Whether things may happen by themselves around this player. */
    static boolean isWild(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        return p.isAlive() && !p.isSpectator() && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) && level.dimensionType().hasSkyLight()
                && !dev.endlessheavens.rift.Rift.is(level) && !dev.endlessheavens.open.InnerWorld.is(level) && !dev.endlessheavens.hidden.HiddenRealms.is(level) && !level.dimensionType().hasCeiling();
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 200 != 123 || !isWild(p)) return;
        double often = Config.BEASTS.get();
        if (often <= 0 || p.getRandom().nextDouble() * 4 > often || CityLogic.here(p) != Spot.NOWHERE) return;
        if (p.serverLevel().getEntitiesOfClass(SpiritBeast.class, p.getBoundingBox().inflate(110), b -> b.master() == null).size() >= MOST) return;
        arrive(p);
    }

    /** A group comes into sight. Returns it, or an empty list if there was no good place. */
    public static List<SpiritBeast> arrive(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        RandomSource r = level.random;
        for (int i = 0; i < 10; i++) {
            double a = r.nextDouble() * Math.PI * 2, far = 36 + r.nextInt(26);
            BlockPos at = p.blockPosition().offset((int) (Math.cos(a) * far), 0, (int) (Math.sin(a) * far));
            if (!level.isLoaded(at)) continue;
            at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
            if (Math.abs(at.getY() - p.getY()) > 30 || !level.isPositionEntityTicking(at) || Settlement.at(level, at) != null) continue;
            List<Kind> all = living(level, at);
            if (all.isEmpty()) return List.of();
            Kind kind = all.get(r.nextInt(all.size()));
            if (!level.getFluidState(at.below()).isEmpty() && kind != Kind.MIRROR_TORTOISE && kind != Kind.CLOUD_KUN) continue;
            Vec3 way = Vec3.atCenterOf(at).subtract(p.position()).normalize();
            if (i < 7 && level.players().stream().anyMatch(o -> o.getLookAngle().dot(way) > 0.6)) continue;
            return group(level, kind, at, group(kind, r));
        }
        return List.of();
    }

    public static List<SpiritBeast> group(ServerLevel level, Kind kind, BlockPos at, int count) {
        List<SpiritBeast> all = new ArrayList<>();
        Realm realm = Realm.inTheWild(level, at);
        for (int n = 0; n < count; n++) {
            BlockPos here = n == 0 ? at : near(level, at, 5);
            if (here == null) continue;
            SpiritBeast b = create(level, kind, n == 0 ? realm : Realm.byIndex(Math.max(0, realm.ordinal() - level.random.nextInt(2))), here);
            if (level.addFreshEntity(b)) all.add(b);
        }
        return all;
    }

    /** A place on the ground, not far from this one. */
    @Nullable
    static BlockPos near(ServerLevel level, BlockPos at, int radius) {
        for (int i = 0; i < 8; i++) {
            BlockPos q = at.offset(level.random.nextInt(2 * radius + 1) - radius, 0, level.random.nextInt(2 * radius + 1) - radius);
            if (!level.isLoaded(q)) continue;
            q = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q);
            if (Math.abs(q.getY() - at.getY()) < 7 && level.getFluidState(q.below()).isEmpty()) return q;
        }
        return null;
    }

}
