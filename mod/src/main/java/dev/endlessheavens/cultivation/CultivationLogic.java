package dev.endlessheavens.cultivation;

import java.util.List;
import java.util.Arrays;
import javax.annotation.Nullable;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.craft.Minigame;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.SpiritWorld;
import dev.endlessheavens.entity.MeditationSeat;
import dev.endlessheavens.own.OwnSects;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;

/** Server-side rules: gaining Qi, meditating, training, advancing and tribulations. */
public final class CultivationLogic {
    private static final int STRIKE_INTERVAL = 40;
    public static final float DANGEROUS_DEVIATION = 60;

    private static final TagKey<Structure> PLACES = TagKey.create(Registries.STRUCTURE, EndlessHeavens.id("places"));

    private CultivationLogic() {}

    public static Cultivation get(ServerPlayer player) {
        return player.getData(EndlessHeavens.CULTIVATION);
    }

    public static void tick(ServerPlayer player) {
        Cultivation c = get(player);
        c.tickCooldowns();
        if (!player.isAlive()) {
            RootTest.died(player, c);
            return;
        }
        RootTest.tick(player, c);
        if (!player.isAlive()) return;
        if (c.inTribulation()) tickTribulation(player, c);
        Flight.tick(player, c);
        Soul.tick(player, c);
        Presence.tick(player, c);
        SpiritWorld.tick(player);
        dev.endlessheavens.rift.Rift.tick(player, c);
        dev.endlessheavens.star.StarSea.tick(player, c);
        dev.endlessheavens.open.OpenHeaven.tick(player, c);
        dev.endlessheavens.open.InnerWorld.tick(player, c);
        boolean stars = dev.endlessheavens.star.StarSea.is(player.level()), heaven = dev.endlessheavens.open.OpenHeaven.is(player.level()), above = stars || heaven || SpiritWorld.is(player.level());
        if (c.above != above || c.amongStars != stars || c.inHeaven != heaven) {
            c.above = above;
            c.inHeaven = heaven;
            c.amongStars = stars;
            if (stars) c.starSeed = dev.endlessheavens.star.StarSea.map(player.serverLevel()).seed();
            c.markChanged();
        }
        fast(player, c);
        if (player.tickCount % 20 != 0) return;

        float density = QiDensity.at(player.serverLevel(), player.blockPosition()) + (c.atHome ? 0.6F : 0) + OwnSects.homeQi(player) + dev.endlessheavens.wild.Veins.homeQi(player);
        density = QiDensity.felt(player.level(), density, c.realm());
        if (Math.abs(density - c.density) > 0.02F) {
            c.density = density;
            c.markChanged();
        }
        float regen = (float) (1 + c.stat(Stat.QI_REGEN));
        if (isMeditating(player)) {
            c.setQi(c.qi() + c.realm().flow() * density * regen);
            addProgress(player, (float) (density * Math.max(0.1, 1 + c.stat(Stat.CULTIVATION))));
            addInsight(player, 0.05F);
            if (player.serverLevel().getBiome(player.blockPosition()).is(QiDensity.CORRUPTED)) {
                addDeviation(player, 0.8F);
                if (player.tickCount % 200 == 0) hint(player, "corrupted");
            } else {
                c.setDeviation(c.deviation() - 0.4F);
            }
            showMeditation(player, c, density);
            dev.endlessheavens.wild.Baths.second(player, c);
        } else {
            if (c.bodyPlace == null) c.setQi(c.qi() + c.breath(density) * regen);
        }
        dev.endlessheavens.heart.Hearts.second(player, c);
        tickDeviation(player, c);
        Constitution.second(player, c);
        if (player.tickCount % 100 == 0) {
            Milestones.check(player, c);
            discoverBiome(player, c);
            discoverPlace(player, c);
        }
        if (c.realm() != Realm.BODY_TEMPERING) showNearbyVein(player);
    }

    /** The higher somebody stands, the less they need to eat. What they do not need is given back as soon as it is spent. */
    private static void fast(ServerPlayer player, Cultivation c) {
        var food = player.getFoodData();
        float now = food.getExhaustionLevel(), spent = now - c.hunger;
        if (spent < -0.001F) spent += 4; // a whole portion was used up
        if (spent > 0 && c.realm().sparedHunger() > 0) {
            now = Math.max(0, now - spent * c.realm().sparedHunger());
            food.setExhaustion(now);
        }
        c.hunger = now;
        // Domain Lords and above are fed by their Qi
        if (c.realm().atLeast(Realm.DOMAIN_LORD) && player.tickCount % 60 == 0 && food.getFoodLevel() < 20 && c.qi() > c.realm().flow()) {
            food.setFoodLevel(food.getFoodLevel() + 1);
            c.setQi(c.qi() - c.realm().flow() * 0.5F);
        }
    }

    /** The height of the ground below somebody. Who sits is lower than that. */
    private static double groundOf(ServerPlayer player) { return isMeditating(player) ? player.getVehicle().getY() : player.getY(); }

    /** Whether nothing is between a player and the sky, also when they sit. */
    private static boolean isUnderSky(ServerPlayer player) { return player.serverLevel().canSeeSky(BlockPos.containing(player.getX(), groundOf(player) + 0.5, player.getZ())); }

    /**
     * Qi from all around flows into the body. What it writes on the ground grows with the realm: nothing at first, then a circle,
     * the eight trigrams, characters, and at last a lotus. Every step is explained once.
     */
    private static void showMeditation(ServerPlayer player, Cultivation c, float density) {
        ServerLevel level = player.serverLevel();
        int color = c.root() == SpiritRoot.NONE ? Qi.JADE : c.root().color, realm = c.realm().ordinal();
        double x = player.getX(), y = groundOf(player), z = player.getZ();
        if (c.discover("breath/" + realm)) player.sendSystemMessage(Component.translatable("message.endlessheavens.breath." + realm).withStyle(ChatFormatting.ITALIC, ChatFormatting.AQUA));
        if (c.isLastStage() && c.isProgressFull() && !c.inTribulation() && breakthroughBarrier(c) == null && player.tickCount % 160 == 0)
            hint(player, "bottleneck_seated", Component.keybind("key.endlessheavens.breakthrough"));
        Qi.Look trace = Qi.trace(c.realm());
        if (trace == null) { // only the breath can be seen, and a little of what it draws in
            Qi.send(level, Qi.of(Qi.Look.MIST, Qi.PALE, 0.5F), x, y + 0.95, z, 1, 0.12, 0.05, 0.12, 0.01);
            Qi.send(level, Qi.of(Qi.Look.GATHER, color, 0.8F), x, y + 0.7, z, 2 + Math.round(2 * density) + c.stage(), 0.1, 0.2, 0.1, 1.5);
            return;
        }
        Qi.send(level, Qi.of(trace, color, 1.1F + 0.25F * realm + 0.1F * c.stage(), 30), x, y + 0.09, z, 1, 0, 0, 0, 0);
        Qi.send(level, Qi.of(Qi.Look.GATHER, color, 1), x, y + 0.7, z, Math.round(8 * density) + 2 * realm, 0.1, 0.2, 0.1, 1.8);
        for (SpiritRoot minor : c.minorRoots()) Qi.send(level, Qi.of(Qi.Look.GATHER, minor.color, 0.8F), x, y + 0.7, z, 1, 0.1, 0.2, 0.1, 1.8);
        if (realm >= Realm.GOLDEN_CORE.ordinal() && player.tickCount % 60 == 0) Qi.send(level, Qi.of(Qi.Look.RUNE, color, 0.9F), x, y + 0.5, z, 1 + realm, 0.7, 0.3, 0.7, 0.01);
        if (realm >= Realm.NASCENT_SOUL.ordinal() && player.tickCount % 80 == 0) Qi.send(level, Qi.of(Qi.Look.LOTUS, color, 0.9F, 70), x, y + 0.12, z, 1, 0, 0, 0, 0);
    }

    private static void discoverBiome(ServerPlayer player, Cultivation c) {
        player.serverLevel().getBiome(player.blockPosition()).unwrapKey().ifPresent(key -> {
            if (c.discover("biome/" + key.location())) {
                addInsight(player, 5);
                player.displayClientMessage(Component.translatable("message.endlessheavens.discovery"), true);
                if (key.location().getNamespace().equals(EndlessHeavens.MODID) && !dev.endlessheavens.hidden.HiddenRealms.is(player.level()) && !dev.endlessheavens.open.InnerWorld.is(player.level()) && !dev.endlessheavens.open.OpenHeaven.is(player.level()) && !dev.endlessheavens.star.StarSea.is(player.level())) title(player, Component.translatable(key.location().toLanguageKey("biome")), "new_region");
            }
        });
    }

    /** Finding towns, tombs and other places gives insight. The first of each kind counts most. */
    private static void discoverPlace(ServerPlayer player, Cultivation c) {
        StructureStart start = player.serverLevel().structureManager().getStructureWithPieceAt(player.blockPosition(), PLACES);
        c.atHome = false;
        Settlement town = Settlement.of(player.serverLevel(), start);
        if (town != null) { // every one has a name of its own
            dev.endlessheavens.array.Portals.raise(player.serverLevel(), start);
            boolean known = !c.discover("place/" + town.kind() + "/" + town.x() + "/" + town.z());
            if (!known) {
                addInsight(player, c.discover("place/" + town.kind()) ? 15 : 5);
                title(player, town.name(), "new_place");
                player.sendSystemMessage(Component.empty().append(town.name().withStyle(ChatFormatting.GOLD)).append(Component.literal(". ").append(town.line()).withStyle(ChatFormatting.GRAY)));
            } else if (!town.equals(c.lastTown)) player.displayClientMessage(Component.translatable("city.endlessheavens.entered", town.name()).withStyle(ChatFormatting.GOLD), true);
        }
        c.lastTown = town;
        if (town != null || !start.isValid()) return;
        if (dev.endlessheavens.array.Portals.sectOf(start) != null) dev.endlessheavens.array.Portals.raise(player.serverLevel(), start);
        ResourceLocation id = player.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(start.getStructure());
        c.atHome = id != null && c.standing.sect != null && id.getPath().equals(c.standing.sect.getSerializedName());
        if (id == null || !c.discover("place/" + id.getPath() + "/" + start.getChunkPos().x + "/" + start.getChunkPos().z)) return;
        addInsight(player, c.discover("place/" + id.getPath()) ? 15 : 5);
        title(player, Component.translatable(id.toLanguageKey("place")), "new_place");
    }

    public static void title(ServerPlayer player, Component title, String subtitle) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 20));
        if (title.getString().length() > 15) { // too wide for a title on small windows
            player.connection.send(new ClientboundSetSubtitleTextPacket(title.copy().withStyle(ChatFormatting.GOLD)));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(" ")));
            hint(player, subtitle);
            return;
        }
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("message.endlessheavens." + subtitle).withStyle(ChatFormatting.GRAY)));
        player.connection.send(new ClientboundSetTitleTextPacket(title.copy().withStyle(ChatFormatting.GOLD)));
    }

    /** Qi Sight: cultivators of the second realm see a pillar of light over spirit veins. */
    private static void showNearbyVein(ServerPlayer player) {
        QiDensity.Vein vein = QiDensity.nearestVein(player.serverLevel(), player.blockPosition());
        if (vein == null || player.distanceToSqr(vein.x(), player.getY(), vein.z()) > 64 * 64) return;
        BlockPos pos = new BlockPos(vein.x(), 0, vein.z());
        if (!player.serverLevel().isLoaded(pos)) return;
        int ground = player.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, vein.x(), vein.z());
        if (ground < player.serverLevel().getMinBuildHeight() + 5) return; // nothing but clouds
        player.serverLevel().sendParticles(player, Qi.of(Qi.Look.BEAM, Qi.JADE, 10 + 4 * vein.grade(), 40), true, vein.x() + 0.5, ground, vein.z() + 0.5, 1, 0, 0, 0, 0);
        player.serverLevel().sendParticles(player, Qi.of(Qi.Look.WISP, Qi.JADE, 1.3F), true, vein.x() + 0.5, ground + 0.5, vein.z() + 0.5, 4 * vein.grade(), 1.2, 0.4, 1.2, 0.01);
    }

    // --- Meditation ---

    public static boolean isMeditating(ServerPlayer player) {
        return player.getVehicle() instanceof MeditationSeat seat && seat.getType() == EndlessHeavens.MEDITATION_SEAT.get();
    }

    /**
     * Gets a player off whatever they sit on. Who sits is lower than the ground, and inside of a player's own tick the game puts them back to where
     * they were at its beginning. Without telling the connection as well they would end up in the floor.
     */
    public static void standUp(ServerPlayer player) {
        if (!player.isPassenger()) return;
        player.stopRiding();
        if (player.connection == null) return;
        player.connection.resetPosition();
        unstick(player);
    }

    /** Nobody stays inside of a block: lifts a player to the next free place above, at most three blocks. */
    public static void unstick(ServerPlayer player) {
        if (player.noPhysics || player.isSpectator() || player.isPassenger() || player.isSleeping()) return;
        var box = player.getBoundingBox().deflate(0.01);
        if (player.serverLevel().noBlockCollision(player, box)) return;
        for (double up = 0.0625; up <= 3; up += 0.0625) {
            if (!player.serverLevel().noBlockCollision(player, box.move(0, up, 0))) continue;
            player.teleportTo(player.getX(), player.getY() + up, player.getZ());
            if (player.connection != null) player.connection.resetPosition();
            return;
        }
    }

    public static void toggleMeditation(ServerPlayer player) {
        if (isMeditating(player)) {
            standUp(player);
            return;
        }
        if (!player.isAlive() || player.isSpectator()) return;
        if (!player.onGround() || player.isPassenger() || player.isInWater() || get(player).inTribulation()) {
            hint(player, "cannot_meditate");
            return;
        }
        MeditationSeat seat = new MeditationSeat(EndlessHeavens.MEDITATION_SEAT.get(), player.serverLevel());
        seat.setPos(player.position());
        seat.setYRot(player.getYRot());
        player.serverLevel().addFreshEntity(seat);
        player.startRiding(seat, true);
        dev.endlessheavens.craft.Workshop.meditated(player);
    }

    // --- Training the three pillars ---

    public static void addBody(ServerPlayer player, float amount) {
        Cultivation c = get(player);
        int before = (int) c.body() / 20, step = Constitution.step(c.body());
        c.setBody(c.body() + amount * (float) (1 + c.stat(Stat.BODY_GAIN)) * speed() * dev.endlessheavens.star.StarSea.training(player) * dev.endlessheavens.open.InnerWorld.training(player));
        if ((int) c.body() / 20 != before) applyBonuses(player);
        if (Constitution.step(c.body()) > step) Constitution.stirred(player, Constitution.step(c.body()));
    }

    public static void addInsight(ServerPlayer player, float amount) {
        Cultivation c = get(player);
        c.setInsight(c.insight() + amount * (float) (1 + c.stat(Stat.INSIGHT_GAIN)) * speed());
    }

    private static float speed() { return Config.CULTIVATION_SPEED.get().floatValue(); }

    public static void addProgress(ServerPlayer player, float amount) {
        Cultivation c = get(player);
        if (c.isProgressFull() || c.inTribulation()) return;
        c.setProgress(c.progress() + amount * speed());
        if (!c.isProgressFull()) return;

        if (!c.isLastStage()) {
            advance(player, c.realm(), c.stage() + 1);
        } else if (!c.realm().isLast()) {
            player.sendSystemMessage(Component.translatable("message.endlessheavens.bottleneck",
                    Component.keybind("key.endlessheavens.breakthrough"), Component.keybind("key.endlessheavens.screen")).withStyle(ChatFormatting.GOLD));
        } else {
            player.sendSystemMessage(Component.translatable("message.endlessheavens.world_limit")
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        }
    }

    // --- Risk: 0 for the well prepared, 100 for madness ---

    public static int riskLevel(int risk) { return risk <= 10 ? 0 : risk < 30 ? 1 : risk < 55 ? 2 : 3; }
    public static Component riskName(int risk) { return Component.translatable("risk.endlessheavens." + riskLevel(risk)); }

    /** Opening a channel is dangerous for those who do not understand it, whose Qi is wild or whose body is weak. */
    public static int meridianRisk(Cultivation c) {
        float insight = c.insight() / c.insightForNextMeridian(), body = c.body() / c.trainingNeeded();
        return Math.round(Mth.clamp((insight < 1 ? 85 * (1 - insight) : -20 * Math.min(1, insight - 1)) + 0.4F * c.deviation() + 20 * Math.max(0, 1 - body), 0, 100));
    }

    /** What makes a breakthrough dangerous, in this order. */
    public static final String[] RISKS = {"progress", "body", "insight", "meridians", "qi", "deviation"};
    /** From this part of the last stage on, somebody may try. */
    public static final float EARLIEST = 0.6F;

    public static float[] breakthroughRisks(Cultivation c) {
        float needed = c.trainingNeeded();
        return new float[] {35 * Mth.clamp((1 - c.progress() / c.requiredProgress()) / (1 - EARLIEST), 0, 1), 25 * Math.max(0, 1 - c.body() / needed), 25 * Math.max(0, 1 - c.insight() / needed),
                c.realm() == Realm.QI_AWAKENING ? 35 * (1 - (float) c.openMeridians() / Meridian.ALL.length) : 0, 15 * Math.max(0, 1 - c.qi() / c.maxQi()), 20 * c.deviation() / 100};
    }

    public static int breakthroughRisk(Cultivation c) {
        float sum = 0;
        for (float r : breakthroughRisks(c)) sum += r;
        return Math.round(Math.min(100, sum));
    }

    // --- Meridians ---

    /** Begins the ritual. Whether the channel opens is decided there. */
    public static void openMeridian(ServerPlayer player, Meridian meridian, int choice) {
        Cultivation c = get(player);
        if (choice < 1 || choice > 2 || c.meridian(meridian) != 0 || c.inTribulation()) return;
        if (c.realm() == Realm.BODY_TEMPERING) hint(player, "meridian_realm");
        else if (c.qi() < c.qiCostOfNextMeridian()) hint(player, "not_enough_qi");
        else {
            int risk = meridianRisk(c);
            Minigame.start(player, 200, true, (p, score, extra) -> meridianOpened(p, meridian, choice, score, risk));
            Network.send(player, new Network.MeridianPayload(meridian.ordinal(), choice, risk));
        }
    }

    /** score runs from 0 to 100. */
    public static void meridianOpened(ServerPlayer player, Meridian meridian, int choice, int score, int risk) {
        Cultivation c = get(player);
        if (c.meridian(meridian) != 0) return;
        ServerLevel level = player.serverLevel();
        c.setQi(c.qi() - c.qiCostOfNextMeridian());
        if (score < 40) {
            float harm = Math.min(player.getHealth() - 1, player.getMaxHealth() * (0.15F + 0.0045F * risk));
            if (harm > 0) player.setHealth(player.getHealth() - harm);
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200 + 8 * risk));
            level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1F, 0.6F);
            Qi.burst(level, player.getX(), player.getY(), player.getZ(), Qi.BLOOD, 25, 0.05);
            player.sendSystemMessage(Component.translatable("message.endlessheavens.meridian_failed", meridian.gateName()).withStyle(ChatFormatting.RED));
            addDeviation(player, 8 + 0.3F * risk);
            return;
        }
        boolean clean = score >= 85;
        c.setMeridian(meridian, choice);
        applyBonuses(player);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1F, 1.2F);
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.7F, 1.4F);
        Qi.burst(level, player.getX(), player.getY(), player.getZ(), Qi.color(c.root()), clean ? 45 : 25, 0.05);
        Qi.send(level, Qi.of(Qi.Look.RUNE, clean ? Qi.GOLD : Qi.color(c.root()), 1.2F, 40), player.getX(), player.getY() + 1.2, player.getZ(), 12, 0.6, 0.6, 0.6, 0.03);
        player.sendSystemMessage(Component.translatable("message.endlessheavens.meridian_opened", meridian.gateName(), c.openMeridians(), Meridian.ALL.length).withStyle(ChatFormatting.AQUA));
        player.sendSystemMessage(meridian.after().copy().withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        if (clean) {
            c.setDeviation(c.deviation() - 5);
            addInsight(player, 8);
            hint(player, "meridian_clean");
        } else if (score < 60) addDeviation(player, 3 + 0.1F * risk);
    }

    /** Changing the main art unsettles your Qi, unless you were still on the basics. */
    public static boolean learnManual(ServerPlayer player, Manual manual) {
        Cultivation c = get(player);
        if (c.manual() == manual) {
            hint(player, "manual_known");
            return false;
        }
        if (c.manual() != Manual.BREATHING_BASICS) {
            c.setProgress(c.progress() / 2);
            addDeviation(player, 15);
        }
        c.setManual(manual);
        if (c.discover("manual/" + manual.getSerializedName())) addInsight(player, 10);
        applyBonuses(player);
        player.sendSystemMessage(Component.translatable("message.endlessheavens.manual_learned", manual.displayName()));
        return true;
    }

    // --- Qi deviation ---

    public static void addDeviation(ServerPlayer player, float amount) {
        Cultivation c = get(player);
        c.setDeviation(c.deviation() + amount * (float) Math.max(0.1, 1 - c.stat(Stat.CALM)));
        if (c.deviation() < 100) return;
        c.setDeviation(50);
        c.setProgress(c.progress() * 0.6F);
        c.setQi(0);
        player.hurt(player.damageSources().magic(), player.getMaxHealth() * 0.4F);
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1200));
        player.sendSystemMessage(Component.translatable("message.endlessheavens.backlash").withStyle(ChatFormatting.DARK_RED));
    }

    private static void tickDeviation(ServerPlayer player, Cultivation c) {
        if (player.tickCount % 40 == 0) c.setDeviation(c.deviation() - 0.05F);
        if (c.deviation() >= DANGEROUS_DEVIATION && player.getRandom().nextInt(45) == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120));
            hint(player, "deviation_warning");
        }
    }

    // --- Advancing ---

    public static void advance(ServerPlayer player, Realm realm, int stage) {
        Cultivation c = get(player);
        boolean newRealm = realm != c.realm();
        float before = c.maxQi();
        c.set(realm, stage);
        CultivationEvents.showRealm(player);
        if (realm != Realm.BODY_TEMPERING && c.root() == SpiritRoot.NONE) {
            RootTest.ensure(player, c);
            player.sendSystemMessage(Component.translatable("message.endlessheavens.root", c.root().displayName()));
        }
        RootTest.awakenFusions(player);
        if (c.level() >= 1 && !c.knows(Technique.FLASH_STEP)) Techniques.learn(player, Technique.FLASH_STEP);
        while (c.foundations().size() < realm.ordinal()) c.foundations().add(Foundation.SOLID); // only commands skip breakthroughs
        if (realm.ordinal() >= Realm.GOLDEN_CORE.ordinal() && c.core == null) c.core = Quality.COMMON;
        if (realm.atLeast(Realm.DOMAIN_LORD) && !c.knows(Technique.DOMAIN)) Techniques.learn(player, Technique.DOMAIN);
        c.setQi(c.maxQi());
        applyBonuses(player);
        player.setHealth(player.getMaxHealth());
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1F, newRealm ? 0.5F : 0.8F);
        Qi.burst(level, player.getX(), player.getY(), player.getZ(), c.realm().color, newRealm ? 110 : 30, newRealm ? 0.25 : 0.08);
        if (newRealm) {
            Qi.far(level, Qi.of(Qi.Look.BEAM, c.realm().color, 60, 90), player.getX(), player.getY(), player.getZ(), 1, 0, 0, 0, 0);
            double ground = groundOf(player);
            if (Qi.trace(c.realm()) != null) Qi.send(level, Qi.of(Qi.trace(c.realm()), c.realm().color, 5, 100), player.getX(), ground + 0.08, player.getZ(), 1, 0, 0, 0, 0);
            Qi.send(level, Qi.of(Qi.Look.LOTUS, c.realm().color, 3, 100), player.getX(), ground + 0.1, player.getZ(), 1, 0, 0, 0, 0);
            Qi.send(level, Qi.of(Qi.Look.RUNE, c.realm().color, 1.4F, 70), player.getX(), player.getY() + 1.2, player.getZ(), 16, 1.6, 0.8, 1.6, 0.01);
        }
        player.sendSystemMessage(Component.translatable("message.endlessheavens.advanced", c.title()));
        if (newRealm && c.maxQi() > before) player.sendSystemMessage(Component.translatable("message.endlessheavens.storage", Cultivation.count(before), Cultivation.count(c.maxQi())).withStyle(ChatFormatting.AQUA));
        if (newRealm && c.level() > 0) dev.endlessheavens.city.News.add(player.server, "advanced", player.getDisplayName(), c.realm().displayName());
        if (newRealm) player.sendSystemMessage(Component.translatable("message.endlessheavens.realm." + realm.ordinal()).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
    }

    public static void applyBonuses(ServerPlayer player) {
        Cultivation c = get(player);
        int realm = c.realm().ordinal();
        double foundation = c.foundationBonus();
        bonus(player, Attributes.MAX_HEALTH, "cultivation", 2 * c.level() + 4 * realm + Math.floor(c.body() / 20), Operation.ADD_VALUE);
        bonus(player, Attributes.MAX_HEALTH, "arts", c.stat(Stat.HEALTH) + foundation, Operation.ADD_MULTIPLIED_TOTAL);
        bonus(player, Attributes.ATTACK_DAMAGE, "cultivation", 0.5 * c.level() + realm, Operation.ADD_VALUE);
        bonus(player, Attributes.ATTACK_DAMAGE, "arts", c.stat(Stat.ATTACK) + foundation, Operation.ADD_MULTIPLIED_TOTAL);
        bonus(player, Attributes.MOVEMENT_SPEED, "cultivation", 0.015 * c.level() + c.stat(Stat.SPEED), Operation.ADD_MULTIPLIED_BASE);
        bonus(player, Attributes.ARMOR, "cultivation", (2 + 2 * realm) * c.stat(Stat.ARMOR) * 5, Operation.ADD_VALUE);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static void bonus(ServerPlayer player, Holder<Attribute> attribute, String id, double amount, Operation op) {
        var instance = player.getAttribute(attribute);
        if (instance != null) {
            // Saved with the player, so health above 20 survives a relog.
            instance.addOrReplacePermanentModifier(new AttributeModifier(EndlessHeavens.id(id), amount, op));
        }
    }

    // --- Tribulation: survive the lightning to enter the next realm ---

    /** The reason a breakthrough cannot start yet, or null. Also used by the screen. */
    public static String breakthroughProblem(Cultivation c) {
        if (c.realm().isLast()) return c.isLastStage() && c.isProgressFull() ? "world_limit" : "not_ready";
        if (!c.isLastStage() || !c.isProgressFull()) return "not_ready";
        if (c.realm() == Realm.DOMAIN_LORD && !c.amongStars) return "need_star_sea";
        if (c.realm() == Realm.SAINT) {
            String missing = worldProblem(c);
            if (missing != null) return missing;
        }
        if (c.realm().ordinal() >= Realm.GOLDEN_CORE.ordinal() && !c.above) return "need_spirit_world";
        if (c.body() < c.trainingNeeded()) return "need_body";
        if (c.insight() < c.trainingNeeded()) return "need_insight";
        if (c.realm() == Realm.QI_AWAKENING && c.openMeridians() < Meridian.ALL.length) return "need_meridians";
        if (c.qi() < c.maxQi()) return "need_full_qi";
        return null;
    }

    /** What no amount of courage gets around, or null. */
    @Nullable
    public static String breakthroughBarrier(Cultivation c) {
        if (!c.isLastStage() || c.progress() < c.requiredProgress() * EARLIEST) return "not_ready";
        if (c.realm().isLast()) return "world_limit";
        if (c.realm() == Realm.DOMAIN_LORD && !c.amongStars) return "need_star_sea";
        if (c.realm() == Realm.SAINT) return worldProblem(c);
        return c.realm().ordinal() >= Realm.GOLDEN_CORE.ordinal() && !c.above ? "need_spirit_world" : null;
    }

    /** Nobody makes a world out of nothing, and nobody makes one inside another. */
    @Nullable
    private static String worldProblem(Cultivation c) { return !c.inHeaven ? "need_open_heaven" : !c.hasWorldParts() ? "need_world_parts" : null; }

    public static void tryBreakthrough(ServerPlayer player) { tryBreakthrough(player, false); }

    /** sure: the danger has been shown and accepted. Otherwise a second press within ten seconds accepts it. */
    public static void tryBreakthrough(ServerPlayer player, boolean sure) {
        Cultivation c = get(player);
        if (!player.isAlive() || player.isSpectator() || c.inTribulation()) return;
        if (c.realm().isLast()) { // there is nothing left to break through, and somewhere of one's own to go
            dev.endlessheavens.open.InnerWorld.toggle(player);
            return;
        }
        String problem = breakthroughBarrier(c);
        if (problem == null && !isUnderSky(player)) problem = "need_sky";
        if (problem != null) {
            hint(player, problem);
            return;
        }
        int risk = breakthroughRisk(c);
        long now = player.serverLevel().getGameTime();
        if (!sure && riskLevel(risk) > 0 && (now > c.warnedUntil || c.warnedUntil > now + 200)) {
            c.warnedUntil = now + 200;
            hint(player, "breakthrough_risk." + riskLevel(risk), risk);
            return;
        }
        c.warnedUntil = 0;
        beginTribulation(player);
    }

    /** Whoever sits may stay seated: a calm mind takes some of the force out of the lightning. */
    public static void beginTribulation(ServerPlayer player) {
        Cultivation c = get(player);
        if (isMeditating(player) && c.realm() != Realm.SAINT) hint(player, "tribulation_seated");
        c.breakRisk = breakthroughRisk(c);
        c.strikesLeft = 3 + c.realm().ordinal() + c.breakRisk / 20 + (c.deviation() >= DANGEROUS_DEVIATION ? 2 : 0);
        c.strikeTimer = STRIKE_INTERVAL;
        c.tribulationDamage = 0;
        c.marks = new double[0][];
        dev.endlessheavens.heart.Masters.tribulation(player, c.heart);
        if (c.realm() == Realm.SAINT) { // no lightning: the world itself resists
            dev.endlessheavens.open.WorldBirth.begin(player, c);
            return;
        }
        player.sendSystemMessage(Component.translatable("message.endlessheavens.tribulation", c.strikesLeft)
                .withStyle(ChatFormatting.RED));
        if (c.realm() == Realm.DOMAIN_LORD) player.sendSystemMessage(Component.translatable("message.endlessheavens.tribulation_area").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 2F, 0.5F);
    }

    /** Where the next wave will strike, for StarStorm. */
    public static double[][] marks(Cultivation c) { return c.marks; }
    public static int strikes(Cultivation c) { return c.strikesLeft; }
    public static void marks(Cultivation c, double[][] marks) { c.marks = marks; }

    /** How much less the lightning hurts somebody who endures it in meditation. */
    public static final float CALM_MIND = 0.15F;

    private static void tickTribulation(ServerPlayer player, Cultivation c) {
        if (c.foe != null) {
            Soul.tickFoe(player, c);
            return;
        }
        if (c.heart.facing != null) {
            dev.endlessheavens.heart.Demons.tick(player, c);
            return;
        }
        if (c.realm() == Realm.SAINT) {
            if (dev.endlessheavens.open.WorldBirth.tick(player, c, force(c) * 1.3F) && !dev.endlessheavens.heart.Demons.begin(player, c)) afterStorm(player);
            return;
        }
        c.strikeTimer--;
        if (c.realm() == Realm.DOMAIN_LORD && c.strikeTimer == dev.endlessheavens.star.StarStorm.WARNING) dev.endlessheavens.star.StarStorm.mark(player, c);
        if (c.strikeTimer > 0) return;
        c.strikeTimer = STRIKE_INTERVAL;
        ServerLevel level = player.serverLevel();
        float before = player.getHealth(), force = force(c);
        boolean hit = true;
        if (c.realm() == Realm.DOMAIN_LORD) hit = dev.endlessheavens.star.StarStorm.strike(player, c, force);
        else thunder(level, player.position());
        if (hit) player.hurt(level.damageSources().lightningBolt(), dev.endlessheavens.heart.Masters.bolt(player, c.heart) * force * (1 - c.ward) * (isMeditating(player) ? 1 - CALM_MIND : 1));
        c.tribulationDamage += Math.max(0, before - player.getHealth());
        // Death is handled by failTribulation, which has already ended it.
        if (player.isAlive() && c.inTribulation() && --c.strikesLeft == 0 && !dev.endlessheavens.heart.Demons.begin(player, c)) afterStorm(player);
    }

    private static float force(Cultivation c) { return (Config.TRIBULATION_DAMAGE.get().floatValue() + 2 * c.realm().ordinal()) * (1 + 0.012F * c.breakRisk); }
    /** For births of worlds. Returns how many waves are left, or -1 if this was the last. The tribulation ends with it. */
    public static int nextWave(Cultivation c) {
        c.strikesLeft--;
        return c.strikesLeft <= 0 ? -1 : c.strikesLeft;
    }
    public static void addTribulationDamage(Cultivation c, float amount) { c.tribulationDamage += Math.max(0, amount); }

    /** A bolt that does no harm by itself and sets nothing on fire. */
    public static void thunder(ServerLevel level, net.minecraft.world.phys.Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(at);
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
    }

    /** The lightning is over, and whatever spoke after it is silent. */
    public static void afterStorm(ServerPlayer player) {
        Cultivation c = get(player);
        if (c.realm().atLeast(Realm.GOLDEN_CORE) && !c.realm().atLeast(Realm.DOMAIN_LORD)) { // later the sky itself is the rival, and then one's own world
            if (isMeditating(player)) standUp(player); // this one has to be fought
            Soul.summonFoe(player, c);
        }
        else completeBreakthrough(player, c);
    }

    /** The inner demon or the rival has fallen. */
    static void foeDefeated(ServerPlayer player) {
        get(player).foe = null;
        if (dev.endlessheavens.heart.Demons.won(player, get(player))) completeBreakthrough(player, get(player));
        else afterStorm(player);
    }

    private static void completeBreakthrough(ServerPlayer player, Cultivation c) {
        Foundation foundation = Foundation.fromScore(foundationScore(c, c.tribulationDamage / player.getMaxHealth()) - 0.6 * c.breakRisk);
        c.foundations().add(foundation);
        c.ward = 0;
        advance(player, Realm.byIndex(c.realm().ordinal() + 1), 0);
        addInsight(player, 15);
        player.sendSystemMessage(Component.translatable("message.endlessheavens.foundation", foundation.displayName()));
        if (c.realm() == Realm.GOLDEN_CORE) formCore(player, c);
        else tellRealm(player);
    }

    /** What the new realm is, and how things work from here on. */
    public static void tellRealm(ServerPlayer player) {
        Realm realm = get(player).realm();
        String key = "lore.endlessheavens.realm." + realm.ordinal();
        if (realm.ordinal() > 0) Network.send(player, new Network.StoryPayload(realm.displayName(), Component.translatable(key), List.of(Component.translatable(key + ".text"))));
    }

    /** Five beats of the heart decide what the core becomes. Someone who does not take part gets a flawed one. */
    private static void formCore(ServerPlayer player, Cultivation c) {
        c.core = Quality.FLAWED;
        Minigame.start(player, 2, Component.translatable("screen.endlessheavens.form_core"), (p, score) -> {
            Quality quality = Quality.of(score);
            get(p).core = quality == null ? Quality.FLAWED : quality;
            applyBonuses(p);
            get(p).setQi(get(p).maxQi());
            p.sendSystemMessage(Component.translatable("message.endlessheavens.core", get(p).core.displayName()).withStyle(ChatFormatting.GOLD));
            tellRealm(p);
        });
    }

    /** 0 to about 110. Training beyond the minimum, a clean tribulation and a calm mind all count. */
    public static double foundationScore(Cultivation c, double healthLost) {
        double body = Mth.clamp(c.body() / c.trainingNeeded() - 1, 0, 1);
        double insight = Mth.clamp(c.insight() / c.trainingNeeded() - 1, 0, 1);
        return 25 * body + 25 * insight + 30 * (1 - Mth.clamp(healthLost, 0, 1)) + 20 * (1 - c.deviation() / 100) + c.manual().foundation;
    }

    public static void failTribulation(ServerPlayer player) {
        Cultivation c = get(player);
        if (!c.inTribulation()) return;
        c.strikesLeft = 0;
        c.foe = null;
        dev.endlessheavens.heart.Demons.failed(c);
        c.ward = 0;
        int risk = c.breakRisk;
        c.setProgress(c.progress() * (0.5F - 0.003F * risk));
        player.sendSystemMessage(Component.translatable("message.endlessheavens.tribulation_failed", Math.round(50 + 0.3F * risk)).withStyle(ChatFormatting.RED));
        c.setDeviation(Math.min(90, c.deviation() + 0.3F * risk));
        if (riskLevel(risk) < 3) return;
        // Who forces it unprepared may lose what was already open
        List<Meridian> open = Arrays.stream(Meridian.ALL).filter(m -> c.meridian(m) != 0).toList();
        if (open.isEmpty()) return;
        Meridian lost = open.get(player.getRandom().nextInt(open.size()));
        c.setMeridian(lost, 0);
        applyBonuses(player);
        player.sendSystemMessage(Component.translatable("message.endlessheavens.meridian_lost", lost.displayName()).withStyle(ChatFormatting.DARK_RED));
    }

    public static void hint(ServerPlayer player, String key, Object... values) {
        player.displayClientMessage(Component.translatable("message.endlessheavens." + key, values), true);
    }

    // --- Realm suppression ---

    public static float suppressedDamage(Realm attacker, Realm target, float amount) {
        int above = target.ordinal() - attacker.ordinal();
        if (above > 0) return amount * (float) Math.pow(Config.WEAKER_DAMAGE_FACTOR.get(), above);
        return amount * (1 - above * Config.STRONGER_DAMAGE_BONUS.get().floatValue());
    }
}
