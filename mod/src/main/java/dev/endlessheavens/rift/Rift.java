package dev.endlessheavens.rift;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Flight;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.SpiritWorld;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** The space between the worlds. Every crack leads to broken land of its own, and none of it holds for long. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Rift {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, EndlessHeavens.id("void_rift"));
    /** Whoever is weaker than this is torn apart by the crack. */
    public static final Realm SAFE = Realm.QI_TRANSFORMATION;
    public static final String ENTERED = "rift_entered", LEFT = "rift_left";
    /** Ten minutes, then the land falls apart. */
    public static final int LASTS = 12000;
    private static final int BOTTOM = 40;
    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

    private Rift() {}

    public static boolean is(Level level) { return level.dimension() == KEY; }

    private static class Count extends SavedData {
        int made;

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putInt("made", made);
            return tag;
        }

        static Count load(CompoundTag tag, HolderLookup.Provider provider) {
            Count c = new Count();
            c.made = tag.getInt("made");
            return c;
        }
    }

    /** Through a crack. Everybody who uses the same one arrives in the same place. */
    public static void enter(ServerPlayer p, @Nullable SpaceCrack crack) {
        ServerLevel rift = p.server.getLevel(KEY);
        if (rift == null || is(p.level())) return;
        if (Realm.of(p).ordinal() < SAFE.ordinal()) {
            p.hurt(p.damageSources().magic(), p.getMaxHealth() * 0.35F);
            if (crack != null) {
                Vec3 away = p.position().subtract(crack.position()).multiply(1, 0, 1).normalize();
                p.setDeltaMovement(away.x * 1.4, 0.5, away.z * 1.4);
                p.hurtMarked = true;
            }
            CultivationLogic.hint(p, "crack_rejects", SAFE.displayName());
            return;
        }
        Count count = rift.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Count::new, Count::load), "endlessheavens_rifts");
        int place = crack != null && crack.pocket >= 0 ? crack.pocket : count.made++;
        count.setDirty();
        BlockPos at = Pocket.middle(place);
        if (crack == null || crack.pocket < 0) Pocket.build(rift, at, Realm.of(p));
        if (crack != null) crack.pocket = place;
        Cultivation c = CultivationLogic.get(p);
        Flight.stop(p, false);
        c.riftFrom = p.position();
        c.riftWorld = p.level().dimension().location().toString();
        c.riftEnds = rift.getGameTime() + LASTS;
        CultivationLogic.standUp(p);
        p.teleportTo(rift, at.getX() + 0.5 + rift.random.nextInt(3) - 1, at.getY() + 1.1, at.getZ() + 0.5 + rift.random.nextInt(3) - 1, p.getYRot(), 0);
        p.resetFallDistance();
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 50, 0, true, false));
        rift.playSound(null, p.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.5F, 0.6F);
        CultivationLogic.title(p, Component.translatable("place.endlessheavens.void_rift"), "rift");
        if (c.discover(ENTERED)) {
            CultivationLogic.addInsight(p, 40);
            for (int i = 0; i < 3; i++) p.sendSystemMessage(Component.translatable("message.endlessheavens.rift." + i).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        }
        c.markChanged();
    }

    private static ServerLevel origin(ServerPlayer p, Cultivation c) {
        ServerLevel back = c.riftWorld.isEmpty() ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(c.riftWorld)));
        return back == null || back.dimension() == KEY ? p.server.overworld() : back;
    }

    /** Out again, to where the crack was. Whoever is thrown out pays for it. */
    public static void leave(ServerPlayer p, boolean thrown) {
        Cultivation c = CultivationLogic.get(p);
        boolean small = dev.endlessheavens.hidden.SmallWorlds.isIn(p);
        ServerLevel back = origin(p, c);
        Vec3 at = c.riftFrom == null ? Vec3.atBottomCenterOf(back.getSharedSpawnPos()) : c.riftFrom;
        Flight.stop(p, false);
        // Not into the crack again, it may still be there
        for (int i = 0; i < 16; i++) {
            Vec3 aside = at.add(back.random.nextInt(9) - 4, 0, back.random.nextInt(9) - 4);
            if (aside.distanceTo(at) < 3.5) continue;
            BlockPos ground = BlockPos.containing(aside);
            back.getChunk(ground);
            if (back.noCollision(p.getType().getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(ground))) && back.getBlockState(ground.below()).isSolid()) {
                at = Vec3.atBottomCenterOf(ground);
                break;
            }
        }
        c.riftFrom = null;
        c.riftWorld = "";
        c.riftEnds = 0;
        p.teleportTo(back, at.x, at.y, at.z, p.getYRot(), 0);
        p.resetFallDistance();
        back.playSound(null, p.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.4F, 1.3F);
        if (small) p.sendSystemMessage(Component.translatable("message.endlessheavens.small_out").withStyle(ChatFormatting.LIGHT_PURPLE));
        else if (thrown) {
            p.setHealth(Math.max(1, p.getHealth() - p.getMaxHealth() * 0.4F));
            CultivationLogic.addDeviation(p, 8);
            p.sendSystemMessage(Component.translatable("message.endlessheavens.rift.thrown").withStyle(ChatFormatting.RED));
        } else {
            c.discover(LEFT);
            CultivationLogic.addInsight(p, 12);
            p.sendSystemMessage(Component.translatable("message.endlessheavens.rift.out").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        c.markChanged();
    }

    private static void hide(ServerPlayer p) {
        ServerBossEvent bar = BARS.remove(p.getUUID());
        if (bar != null) bar.removeAllPlayers();
    }

    /** Every tick for every player. */
    public static void tick(ServerPlayer p, Cultivation c) {
        if (!is(p.level())) {
            if (!BARS.isEmpty()) hide(p);
            if (p.tickCount % 400 == 0) maybe(p);
            return;
        }
        if (p.isSpectator()) return;
        if (c.riftEnds == 0) c.riftEnds = p.level().getGameTime() + LASTS; // came here some other way
        long left = c.riftEnds - p.level().getGameTime();
        if (left <= 0 || p.getY() < BOTTOM) {
            leave(p, true);
            return;
        }
        if (p.tickCount % 20 == 0) Pocket.hidden(p);
        if (p.tickCount % 10 == 0) {
            ServerBossEvent bar = BARS.computeIfAbsent(p.getUUID(), u -> new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10));
            bar.addPlayer(p);
            bar.setProgress(Mth.clamp((float) left / LASTS, 0, 1));
            bar.setName(Component.translatable("message.endlessheavens.rift.time", left / 1200, String.format("%02d", left / 20 % 60)));
            bar.setColor(left < 1200 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);
        }
        if (left < 1200 && left % 100 == 0) p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 1.2F, 0.7F);
        if (left == 1200) CultivationLogic.hint(p, "rift_ends");
    }

    /** Space does not tear for everybody. It is drawn to those who bend it. */
    private static void maybe(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        double often = Config.SPACE_CRACKS.get() * (SpiritWorld.is(level) ? 1 / 70.0 : level.dimension() == Level.OVERWORLD ? 1 / 240.0 : 0);
        if (Realm.of(p).ordinal() < SAFE.ordinal() || p.isCreative() || p.isSpectator() || level.random.nextDouble() >= often) return;
        for (int i = 0; i < 8; i++) {
            double a = level.random.nextDouble() * Math.PI * 2, far = 14 + level.random.nextInt(14);
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition().offset((int) (Math.cos(a) * far), 0, (int) (Math.sin(a) * far)));
            if (Math.abs(at.getY() - p.getY()) > 12 || !level.getFluidState(at.below()).isEmpty() || Settlement.at(level, at) != null) continue;
            SpaceCrack.open(level, Vec3.atBottomCenterOf(at).add(0, 0.5, 0), 2400, 1 + 0.25F * level.random.nextFloat(), SpaceCrack.Kind.NATURAL);
            CultivationLogic.hint(p, "crack_opens");
            return;
        }
    }

    /** Nobody could ever fetch what is lost here, so it falls out where the crack was. */
    @SubscribeEvent
    static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !is(p.level()) && !dev.endlessheavens.hidden.SmallWorlds.isIn(p)) return;
        Cultivation c = CultivationLogic.get(p);
        ServerLevel back = origin(p, c);
        Vec3 at = c.riftFrom == null ? Vec3.atBottomCenterOf(back.getSharedSpawnPos()) : c.riftFrom;
        back.getChunk(BlockPos.containing(at));
        for (ItemEntity e : event.getDrops()) {
            ItemEntity there = new ItemEntity(back, at.x, at.y + 0.5, at.z, e.getItem().copy());
            there.setDefaultPickUpDelay();
            back.addFreshEntity(there);
        }
        event.setCanceled(true);
        p.sendSystemMessage(Component.translatable("message.endlessheavens.rift.lost", (int) at.x, (int) at.y, (int) at.z).withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || is(p.level())) return;
        Cultivation c = CultivationLogic.get(p);
        c.riftFrom = null;
        c.riftWorld = "";
        c.riftEnds = 0;
    }

    @SubscribeEvent
    static void onQuit(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) hide(p);
    }
}
