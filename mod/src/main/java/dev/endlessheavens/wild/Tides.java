package dev.endlessheavens.wild;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.city.News;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.entity.SpiritBeast.Kind;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.road.MilestoneBlock;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.story.StoryLogic;
import dev.endlessheavens.world.Settlement;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Now and then the beasts of a region run in one direction. There is time to get ready, or to get out of the way. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Tides {
    /** Ticks between the first sign and the first beast. */
    public static final int WARNING = 1400;
    private static final int WAVES = 3, REACH = 90, PATIENCE = 1500;
    private static final List<Kind> RUNNERS = List.of(Kind.IRONBACK_BOAR, Kind.MIST_TIGER, Kind.FROST_WOLF, Kind.MARSH_SERPENT, Kind.SPIRIT_FOX, Kind.IRONBACK_BOAR);

    public static final class Tide {
        final ServerLevel level;
        final BlockPos centre;
        /** Where they come from. */
        final Vec3 from;
        /** The place that is in their way, or NOWHERE. */
        final Spot town;
        final int realm;
        public int timer = WARNING, wave;
        final List<SpiritBeast> beasts = new ArrayList<>();

        Tide(ServerLevel level, BlockPos centre, Vec3 from, Spot town, int realm) {
            this.level = level;
            this.centre = centre;
            this.from = from;
            this.town = town;
            this.realm = realm;
        }
        List<ServerPlayer> players() { return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.blockPosition().distSqr(centre) < REACH * REACH).toList(); }
        public int left() { return (int) beasts.stream().filter(SpiritBeast::isAlive).count(); }
    }
    private static final List<Tide> ALL = new ArrayList<>();

    private Tides() {}

    public static boolean isRunning(Tide t) { return ALL.contains(t); }
    @Nullable
    public static Tide near(ServerPlayer p) {
        for (Tide t : ALL) if (t.level == p.level() && t.centre.distSqr(p.blockPosition()) < 250 * 250) return t;
        return null;
    }

    @SubscribeEvent
    static void onPlayer(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 1200 != 911 || !Wilds.isWild(p) || p.isCreative()) return;
        double days = Config.BEAST_TIDES.get();
        long today = CityLogic.day(p);
        var c = CultivationLogic.get(p);
        if (days <= 0 || c.realm() == Realm.BODY_TEMPERING || c.herd.tideDay >= 0 && today - c.herd.tideDay < 2 || p.getRandom().nextDouble() * days * 20 > 1) return;
        if (!StoryLogic.isFree(p) || c.inTribulation() || c.standing.duel != null || c.standing.endurance != null || !p.serverLevel().canSeeSky(p.blockPosition().above(2)) || near(p) != null) return;
        start(p);
    }

    /** The first sign. */
    public static Tide start(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        double a = p.getRandom().nextDouble() * Math.PI * 2;
        Spot town = CityLogic.here(p);
        if (town == Spot.NOWHERE) {
            Settlement near = Settlement.at(level, p.blockPosition());
            if (near != null) town = Spot.of(near, level.dimension().location().toString(), p.getBlockY());
        }
        Tide t = new Tide(level, p.blockPosition(), new Vec3(Math.cos(a), 0, Math.sin(a)), town, Realm.of(p).ordinal());
        ALL.add(t);
        for (ServerPlayer o : t.players()) {
            CultivationLogic.get(o).herd.tideDay = CityLogic.day(o);
            o.sendSystemMessage(Component.translatable(town == Spot.NOWHERE ? "message.endlessheavens.tide_warning" : "message.endlessheavens.tide_warning_town", MilestoneBlock.compass(t.from), town.displayName()).withStyle(ChatFormatting.RED));
            CultivationLogic.title(o, Component.translatable("message.endlessheavens.tide"), "tide_sub");
            if (town != Spot.NOWHERE) o.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1, 0.7F);
        }
        if (town != Spot.NOWHERE) dev.endlessheavens.city.Hours.wake(level, t.centre, 60, 1200, null);
        return t;
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) { if (!ALL.isEmpty()) for (Tide t : List.copyOf(ALL)) if (!tick(t)) ALL.remove(t); }
    @SubscribeEvent
    static void onStop(ServerStoppedEvent event) { ALL.clear(); }

    private static boolean tick(Tide t) {
        t.timer--;
        if (t.wave == 0) {
            if (t.timer % 100 == 0) rumble(t);
            if (t.timer % 100 == 50 && t.players().isEmpty()) return end(t, false);
            if (t.timer == 400) for (ServerPlayer p : t.players()) CultivationLogic.hint(p, "tide_near");
            if (t.timer <= 0) wave(t);
            return true;
        }
        if (t.timer % 20 != 0) return true;
        List<ServerPlayer> players = t.players();
        if (players.isEmpty()) return end(t, false);
        for (SpiritBeast b : t.beasts) {
            if (!b.isAlive() || b.isBeaten() || b.master() != null) continue;
            if (b.getTarget() == null || !b.getTarget().isAlive()) b.setTarget(players.stream().filter(p -> !p.isCreative()).min(java.util.Comparator.comparingDouble(b::distanceToSqr)).orElse(null));
        }
        t.beasts.removeIf(b -> b.isRemoved() || !b.isAlive() || b.isBeaten() || b.master() != null);
        if (t.beasts.size() > (t.wave < WAVES ? 1 : 0) && t.timer > 0) return true;
        if (t.wave < WAVES) {
            wave(t);
            return true;
        }
        return end(t, t.beasts.isEmpty());
    }

    private static void rumble(Tide t) {
        float near = 1 - t.timer / (float) WARNING;
        for (ServerPlayer p : t.players()) {
            Vec3 at = p.position().add(t.from.scale(18));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.RAVAGER_STEP), SoundSource.HOSTILE, at.x, at.y, at.z, 1 + 2 * near, 0.5F, t.level.random.nextLong()));
            Vec3 far = p.position().add(t.from.scale(44));
            int y = t.level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) far.x, (int) far.z);
            Qi.far(t.level, Qi.of(Qi.Look.MIST, 0xB89A70, 3, 90), far.x, y + 2, far.z, 10 + (int) (24 * near), 9, 2, 9, 0.03);
        }
    }

    private static void wave(Tide t) {
        t.wave++;
        t.timer = PATIENCE;
        List<ServerPlayer> players = t.players();
        int count = 2 + t.wave + 2 * Math.max(0, players.size() - 1);
        for (int i = 0; i < count; i++) {
            BlockPos at = place(t);
            if (at == null) continue;
            boolean leader = t.wave == WAVES && i == 0;
            int realm = leader ? t.realm : Math.max(0, t.realm - (t.level.random.nextInt(3) == 0 ? 0 : 1));
            SpiritBeast b = Wilds.create(t.level, RUNNERS.get(t.level.random.nextInt(RUNNERS.size())), Realm.byIndex(realm), at);
            b.addTag(StoryLogic.TAG);
            b.setPersistenceRequired();
            b.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(80);
            if (leader) {
                b.setCustomName(Component.translatable("entity.endlessheavens.tide_leader", b.getType().getDescription()));
                b.getAttribute(Attributes.MAX_HEALTH).setBaseValue(b.getMaxHealth() * 1.6);
                b.setHealth(b.getMaxHealth());
            }
            if (!t.level.addFreshEntity(b)) continue;
            t.beasts.add(b);
            if (!players.isEmpty()) b.setTarget(players.get(t.level.random.nextInt(players.size())));
        }
        for (ServerPlayer p : players) {
            CultivationLogic.hint(p, "tide_wave." + t.wave);
            p.playNotifySound(SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1, 0.8F + 0.1F * t.wave);
        }
    }

    /** Outside of walls, on the side they come from. */
    @Nullable
    private static BlockPos place(Tide t) {
        for (int i = 0; i < 24; i++) {
            Vec3 way = t.from.yRot((t.level.random.nextFloat() - 0.5F) * 1.3F).scale(26 + i * 2 + t.level.random.nextInt(8));
            BlockPos at = t.centre.offset((int) way.x, 0, (int) way.z);
            if (!t.level.isLoaded(at)) continue;
            at = t.level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
            if (t.level.isPositionEntityTicking(at) && t.level.getFluidState(at.below()).isEmpty() && Math.abs(at.getY() - t.centre.getY()) < 26 && Settlement.at(t.level, at) == null) return at;
        }
        return null;
    }

    private static boolean end(Tide t, boolean won) {
        for (SpiritBeast b : t.beasts) if (b.isAlive() && b.master() == null) {
            Qi.vanish(t.level, b, 16);
            b.discard();
        }
        List<ServerPlayer> players = t.players();
        Component place = t.town == Spot.NOWHERE ? Component.translatable("news.endlessheavens.the_wild") : t.town.displayName();
        if (!won) {
            for (ServerPlayer p : players) p.sendSystemMessage(Component.translatable("message.endlessheavens.tide_passed").withStyle(ChatFormatting.GRAY));
            News.add(t.level.getServer(), "tide_passed", place);
            return false;
        }
        for (ServerPlayer p : players) {
            var c = CultivationLogic.get(p);
            int realm = Realm.of(p).ordinal(), stones = 8 + 8 * realm;
            Purse.give(p, stones);
            SectLogic.give(p, dev.endlessheavens.item.BeastCore.of(dev.endlessheavens.cultivation.SpiritRoot.values()[1 + p.getRandom().nextInt(5)], dev.endlessheavens.cultivation.Realm.byIndex(realm), false, 2 + realm));
            CultivationLogic.addInsight(p, 12 + 4 * realm);
            c.saga.addRenown(3);
            c.discover("tide");
            if (t.town != Spot.NOWHERE) CityLogic.addRepute(p, t.town, 12);
            c.markChanged();
            p.sendSystemMessage(Component.translatable(t.town == Spot.NOWHERE ? "message.endlessheavens.tide_won" : "message.endlessheavens.tide_won_town", stones, t.town.displayName()).withStyle(ChatFormatting.GOLD));
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1);
        }
        if (!players.isEmpty()) News.add(t.level.getServer(), "tide_won", players.getFirst().getDisplayName(), place);
        return false;
    }
}
