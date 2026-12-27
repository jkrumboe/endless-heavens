package dev.endlessheavens;

import com.mojang.logging.LogUtils;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.entity.MeditationSeat;
import dev.endlessheavens.entity.QiProjectile;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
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

    public static final DeferredHolder<EntityType<?>, EntityType<QiProjectile>> QI_PROJECTILE =
            ENTITIES.register("qi_projectile", () -> EntityType.Builder.<QiProjectile>of(QiProjectile::new, MobCategory.MISC)
                    .sized(0.9F, 0.5F).noSave().noSummon().clientTrackingRange(6).updateInterval(2)
                    .build("qi_projectile"));

    public static final DeferredHolder<EntityType<?>, EntityType<RogueCultivator>> ROGUE_CULTIVATOR =
            ENTITIES.register("rogue_cultivator", () -> EntityType.Builder.of(RogueCultivator::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).eyeHeight(1.74F).clientTrackingRange(8)
                    .build("rogue_cultivator"));

    public EndlessHeavens(IEventBus modBus, ModContainer container) {
        ATTACHMENTS.register(modBus);
        ENTITIES.register(modBus);
        ModItems.register(modBus);
        modBus.addListener(EndlessHeavens::registerAttributes);
        modBus.addListener(EndlessHeavens::registerSpawns);
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ROGUE_CULTIVATOR.get(), RogueCultivator.createAttributes().build());
    }

    private static void registerSpawns(RegisterSpawnPlacementsEvent event) {
        event.register(ROGUE_CULTIVATOR.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
