package dev.endlessheavens;

import com.mojang.logging.LogUtils;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.entity.MeditationSeat;
import dev.endlessheavens.entity.QiProjectile;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.block.FormationEntity;
import dev.endlessheavens.entity.GateGuardian;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.PlayerDouble;
import dev.endlessheavens.entity.SkyDragon;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.Disciple;
import dev.endlessheavens.entity.Merchant;
import dev.endlessheavens.entity.SectMember;
import net.minecraft.world.level.block.entity.BlockEntityType;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.world.PlaceStructure;
import dev.endlessheavens.world.SiteStructure;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;

@Mod(EndlessHeavens.MODID)
public class EndlessHeavens {
    public static final String MODID = "endlessheavens";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);

    /** Saved with every player and kept after death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Cultivation>> CULTIVATION =
            ATTACHMENTS.register("cultivation", () -> AttachmentType.builder(() -> new Cultivation())
                    .serialize(Cultivation.SERIALIZER).copyOnDeath().build());

    public static final DeferredHolder<EntityType<?>, EntityType<MeditationSeat>> MEDITATION_SEAT =
            ENTITIES.register("meditation_seat", () -> EntityType.Builder.<MeditationSeat>of(MeditationSeat::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).passengerAttachments(Vec3.ZERO).noSave().noSummon().fireImmune()
                    .build("meditation_seat"));

    /** The same, but on a chair: only resting. */
    public static final DeferredHolder<EntityType<?>, EntityType<MeditationSeat>> CHAIR_SEAT =
            ENTITIES.register("chair_seat", () -> EntityType.Builder.<MeditationSeat>of(MeditationSeat::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).passengerAttachments(Vec3.ZERO).noSave().noSummon().fireImmune()
                    .build("chair_seat"));

    public static final DeferredHolder<EntityType<?>, EntityType<QiProjectile>> QI_PROJECTILE =
            ENTITIES.register("qi_projectile", () -> EntityType.Builder.<QiProjectile>of(QiProjectile::new, MobCategory.MISC)
                    .sized(0.9F, 0.5F).noSave().noSummon().clientTrackingRange(6).updateInterval(2)
                    .build("qi_projectile"));

    public static final DeferredHolder<EntityType<?>, EntityType<RogueCultivator>> ROGUE_CULTIVATOR =
            ENTITIES.register("rogue_cultivator", () -> EntityType.Builder.of(RogueCultivator::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).eyeHeight(1.74F).clientTrackingRange(8)
                    .build("rogue_cultivator"));

    public static final DeferredHolder<EntityType<?>, EntityType<dev.endlessheavens.entity.BoneCultivator>> BONE_CULTIVATOR =
            ENTITIES.register("bone_cultivator", () -> EntityType.Builder.of(dev.endlessheavens.entity.BoneCultivator::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).eyeHeight(1.74F).clientTrackingRange(8).build("bone_cultivator"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.endlessheavens.entity.RiverBoat>> SAMPAN = boat("sampan", 1.7F), DRAGON_BOAT = boat("dragon_boat", 1.6F);

    private static DeferredHolder<EntityType<?>, EntityType<dev.endlessheavens.entity.RiverBoat>> boat(String name, float width) {
        return ENTITIES.register(name, () -> EntityType.Builder.<dev.endlessheavens.entity.RiverBoat>of(dev.endlessheavens.entity.RiverBoat::new, MobCategory.MISC)
                .sized(width, 0.6F).eyeHeight(0.6F).clientTrackingRange(10).build(name));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<dev.endlessheavens.rift.SpaceCrack>> SPACE_CRACK =
            ENTITIES.register("space_crack", () -> EntityType.Builder.<dev.endlessheavens.rift.SpaceCrack>of(dev.endlessheavens.rift.SpaceCrack::new, MobCategory.MISC)
                    .sized(1.1F, 2.6F).fireImmune().clientTrackingRange(10).updateInterval(4).build("space_crack"));

    public static final DeferredHolder<EntityType<?>, EntityType<dev.endlessheavens.city.SkyLantern>> SKY_LANTERN =
            ENTITIES.register("sky_lantern", () -> EntityType.Builder.<dev.endlessheavens.city.SkyLantern>of(dev.endlessheavens.city.SkyLantern::new, MobCategory.MISC)
                    .sized(0.6F, 0.9F).noSave().clientTrackingRange(12).updateInterval(10).build("sky_lantern"));

    /** Never saved: see Travellers and Caravans. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.endlessheavens.road.Traveller>> TRAVELLER =
            ENTITIES.register("traveller", () -> EntityType.Builder.of(dev.endlessheavens.road.Traveller::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).eyeHeight(1.74F).noSave().clientTrackingRange(8).build("traveller"));
    /** People of the great families. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.endlessheavens.clan.ClanMember>> CLAN_MEMBER =
            ENTITIES.register("clan_member", () -> EntityType.Builder.of(dev.endlessheavens.clan.ClanMember::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).eyeHeight(1.74F).clientTrackingRange(8).build("clan_member"));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.endlessheavens.hidden.RealmGate>> REALM_GATE =
            ENTITIES.register("realm_gate", () -> EntityType.Builder.<dev.endlessheavens.hidden.RealmGate>of(dev.endlessheavens.hidden.RealmGate::new, MobCategory.MISC)
                    .sized(3.4F, 4.4F).fireImmune().clientTrackingRange(16).updateInterval(20).build("realm_gate"));

    /** An array that hides something. It only exists while somebody is near. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.endlessheavens.hidden.Veil>> VEIL =
            ENTITIES.register("veil", () -> EntityType.Builder.<dev.endlessheavens.hidden.Veil>of(dev.endlessheavens.hidden.Veil::new, MobCategory.MISC)
                    .sized(2.2F, 3).fireImmune().noSave().clientTrackingRange(8).updateInterval(20).build("veil"));

    private static final DeferredRegister<net.minecraft.world.level.levelgen.feature.Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MODID);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, dev.endlessheavens.road.RoadFeature> ROADS = FEATURES.register("roads", dev.endlessheavens.road.RoadFeature::new);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, dev.endlessheavens.wild.NestFeature> NESTS = FEATURES.register("nest", dev.endlessheavens.wild.NestFeature::new);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, dev.endlessheavens.star.StarFeature> STAR_THINGS = FEATURES.register("star_things", dev.endlessheavens.star.StarFeature::new);
    private static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.DensityFunction>> DENSITIES = DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, MODID);
    static {
        DENSITIES.register("stars", () -> dev.endlessheavens.star.StarDensity.DATA);
        DENSITIES.register("heaven", () -> dev.endlessheavens.open.HeavenDensity.DATA);
        FEATURES.register("heaven_things", dev.endlessheavens.open.HeavenFeature::new);
    }
    /** Never saved: whoever leaves the game on board wakes up at a dock. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.endlessheavens.star.StarShip>> STAR_SHIP =
            ENTITIES.register("star_ship", () -> EntityType.Builder.<dev.endlessheavens.star.StarShip>of(dev.endlessheavens.star.StarShip::new, MobCategory.MISC)
                    .sized(3, 1.4F).noSave().fireImmune().clientTrackingRange(16).updateInterval(1).build("star_ship"));
    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MODID);
    private static final DeferredRegister<net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<?>> PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, MODID);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<?>, net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<dev.endlessheavens.world.SpreadPlacement>> SPREAD =
            PLACEMENTS.register("spread", () -> () -> dev.endlessheavens.world.SpreadPlacement.CODEC);
    public static final DeferredHolder<StructureType<?>, StructureType<PlaceStructure>> PLACE_STRUCTURE = STRUCTURES.register("place", () -> () -> PlaceStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PLACE_PIECE = PIECES.register("place", () -> PlaceStructure.Piece::new);
    public static final DeferredHolder<StructureType<?>, StructureType<SiteStructure>> SITE_STRUCTURE = STRUCTURES.register("site", () -> () -> SiteStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> SITE_LAND = PIECES.register("site_land", () -> SiteStructure.Land::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> SITE_TILE = PIECES.register("site_tile", () -> SiteStructure.Tile::new);

    public static final DeferredHolder<EntityType<?>, EntityType<Citizen>> CITIZEN =
            ENTITIES.register("citizen", () -> EntityType.Builder.of(Citizen::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).eyeHeight(1.74F).clientTrackingRange(6).build("citizen"));

    public static final DeferredHolder<EntityType<?>, EntityType<SectMember>> SECT_MEMBER =
            ENTITIES.register("sect_member", () -> EntityType.Builder.of(SectMember::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).eyeHeight(1.74F).clientTrackingRange(8).build("sect_member"));

    public static final DeferredHolder<EntityType<?>, EntityType<Merchant>> MERCHANT =
            ENTITIES.register("merchant", () -> EntityType.Builder.of(Merchant::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).eyeHeight(1.74F).clientTrackingRange(8).build("merchant"));
    public static final DeferredHolder<EntityType<?>, EntityType<GateGuardian>> GATE_GUARDIAN =
            ENTITIES.register("gate_guardian", () -> EntityType.Builder.of(GateGuardian::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).eyeHeight(1.74F).fireImmune().clientTrackingRange(10).build("gate_guardian"));
    public static final DeferredHolder<EntityType<?>, EntityType<PlayerDouble>> PLAYER_DOUBLE =
            ENTITIES.register("player_double", () -> EntityType.Builder.of(PlayerDouble::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F).eyeHeight(1.62F).noSave().clientTrackingRange(10).build("player_double"));
    public static final DeferredHolder<EntityType<?>, EntityType<SkyDragon>> SKY_DRAGON =
            ENTITIES.register("sky_dragon", () -> EntityType.Builder.of(SkyDragon::new, MobCategory.MISC)
                    .sized(2.6F, 2.4F).fireImmune().clientTrackingRange(16).updateInterval(1).build("sky_dragon"));
    public static final DeferredHolder<EntityType<?>, EntityType<Disciple>> DISCIPLE =
            ENTITIES.register("disciple", () -> EntityType.Builder.of(Disciple::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).eyeHeight(1.74F).clientTrackingRange(8).build("disciple"));
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FormationEntity>> FORMATION =
            BLOCK_ENTITIES.register("formation", () -> BlockEntityType.Builder.of(FormationEntity::new, ModBlocks.FORMATION_CORE.get()).build(null));

    public static final Map<SpiritBeast.Kind, DeferredHolder<EntityType<?>, EntityType<SpiritBeast>>> BEASTS = new EnumMap<>(SpiritBeast.Kind.class);

    static {
        beast(SpiritBeast.Kind.SPIRIT_FOX, MobCategory.CREATURE, 0.7F, 0.8F);
        beast(SpiritBeast.Kind.MIST_TIGER, MobCategory.MONSTER, 1.2F, 1.3F);
        beast(SpiritBeast.Kind.IRONBACK_BOAR, MobCategory.CREATURE, 1.2F, 1.3F);
        beast(SpiritBeast.Kind.QILIN, MobCategory.CREATURE, 1.1F, 1.8F);
        beast(SpiritBeast.Kind.MIRROR_TORTOISE, MobCategory.CREATURE, 1.4F, 1F);
        beast(SpiritBeast.Kind.CLOUD_CRANE, MobCategory.CREATURE, 0.8F, 1.6F);
        beast(SpiritBeast.Kind.STAR_DEER, MobCategory.CREATURE, 0.9F, 1.6F);
        beast(SpiritBeast.Kind.MOON_HARE, MobCategory.CREATURE, 0.5F, 0.6F);
        beast(SpiritBeast.Kind.FROST_WOLF, MobCategory.CREATURE, 0.9F, 1.2F);
        beast(SpiritBeast.Kind.MARSH_SERPENT, MobCategory.CREATURE, 1.1F, 0.9F);
        beast(SpiritBeast.Kind.VOID_RAY, MobCategory.CREATURE, 1.4F, 0.7F);
        beast(SpiritBeast.Kind.ASTRAL_LION, MobCategory.CREATURE, 1.3F, 1.5F);
        beast(SpiritBeast.Kind.CLOUD_KUN, MobCategory.CREATURE, 4.6F, 3.4F);
        beast(SpiritBeast.Kind.VERMILION_BIRD, MobCategory.MISC, 1.7F, 2.5F);
        beast(SpiritBeast.Kind.WHITE_TIGER, MobCategory.MISC, 1.9F, 2.1F);
        beast(SpiritBeast.Kind.BLACK_TORTOISE, MobCategory.MISC, 2.3F, 1.8F);
    }

    private static void beast(SpiritBeast.Kind kind, MobCategory category, float width, float height) {
        BEASTS.put(kind, ENTITIES.register(kind.id(), () -> EntityType.Builder.<SpiritBeast>of(kind.isDivine() ? dev.endlessheavens.entity.DivineBeast::new : SpiritBeast::new, category).sized(width, height)
                .clientTrackingRange(8).build(kind.id())));
    }

    public EndlessHeavens(IEventBus modBus, ModContainer container) {
        ATTACHMENTS.register(modBus);
        ENTITIES.register(modBus);
        dev.endlessheavens.effect.Qi.TYPES.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        FEATURES.register(modBus);
        DENSITIES.register(modBus);
        STRUCTURES.register(modBus);
        dev.endlessheavens.craft.FoundQuality.MODIFIERS.register(modBus);
        PLACEMENTS.register(modBus);
        PIECES.register(modBus);
        dev.endlessheavens.block.DecoBlocks.init();
        ModBlocks.BLOCKS.register(modBus);
        ModItems.register(modBus);
        modBus.addListener(EndlessHeavens::registerAttributes);
        modBus.addListener(EndlessHeavens::registerSpawns);
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ROGUE_CULTIVATOR.get(), RogueCultivator.createAttributes().build());
        event.put(BONE_CULTIVATOR.get(), dev.endlessheavens.entity.BoneCultivator.createAttributes().build());
        event.put(GATE_GUARDIAN.get(), GateGuardian.createAttributes().build());
        event.put(PLAYER_DOUBLE.get(), CultivatorMob.createAttributes().build());
        event.put(SKY_DRAGON.get(), SkyDragon.createAttributes().build());
        event.put(MERCHANT.get(), Merchant.createAttributes().build());
        event.put(TRAVELLER.get(), dev.endlessheavens.road.Traveller.createAttributes().build());
        event.put(CITIZEN.get(), Citizen.createAttributes().build());
        event.put(DISCIPLE.get(), Disciple.createAttributes().build());
        event.put(CLAN_MEMBER.get(), SectMember.createAttributes().build());
        event.put(SECT_MEMBER.get(), SectMember.createAttributes().build());
        BEASTS.values().forEach(type -> event.put(type.get(), SpiritBeast.createAttributes().build()));
    }

    private static void registerSpawns(RegisterSpawnPlacementsEvent event) {
        event.register(ROGUE_CULTIVATOR.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getDifficulty() != Difficulty.PEACEFUL && Monster.isDarkEnoughToSpawn(level, pos, random)
                        && Mob.checkMobSpawnRules(type, level, reason, pos, random), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        BEASTS.values().forEach(type -> event.register(type.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SpiritBeast::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }
}
