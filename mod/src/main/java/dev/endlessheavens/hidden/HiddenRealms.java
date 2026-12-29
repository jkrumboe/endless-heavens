package dev.endlessheavens.hidden;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.clan.Clan;
import dev.endlessheavens.clan.ClanLife;
import dev.endlessheavens.clan.ClanLogic;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Flight;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.story.StoryLogic;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.SpiritWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Every few days a secret realm touches the world somewhere. Its gate can be seen from far away, opens for a short time, and then it is gone for good. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class HiddenRealms {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, EndlessHeavens.id("secret_realm"));
    /** Ten minutes to get there, and a quarter of an hour inside. */
    public static final int WARNING = 12000, OPEN = 18000;
    public static final String ENTERED = "hidden_entered", HEART = "hidden_heart";
    private static final int APART = 1024, HEIGHT = 100, BOTTOM = 40;
    /** Where people arrive, from the middle of the realm. The ground there is always level. */
    private static final int SOUTH = 54;
    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

    private HiddenRealms() {}

    public static boolean is(Level level) { return level.dimension() == KEY; }

    // --- What is remembered ---

    /** What one player has done in the realm that is open now. */
    static final class Visit {
        /** One bit for every trial. */
        int keys;
        boolean heart, rival;
        /** Not saved: who is on the way. */
        @Nullable Clan with;
        long due;

        int count() { return Integer.bitCount(keys); }
    }

    static final class Data extends SavedData {
        /** How many there have been. The present one has this number. */
        int number;
        /** Whether one is announced or open. */
        boolean active;
        BlockPos place = BlockPos.ZERO;
        String world = "";
        long opens, closes, next;
        int tier, built;
        final Map<UUID, Visit> visits = new HashMap<>();

        HiddenKind kind() { return HiddenKind.byIndex(number); }
        BlockPos middle() { return HiddenRealms.middle(number); }
        boolean isOpen(long now) { return active && now >= opens && now < closes; }
        Visit visit(ServerPlayer p) { return visits.computeIfAbsent(p.getUUID(), u -> new Visit()); }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putInt("number", number);
            tag.putBoolean("active", active);
            tag.putLong("place", place.asLong());
            tag.putString("world", world);
            tag.putLong("opens", opens);
            tag.putLong("closes", closes);
            tag.putLong("next", next);
            tag.putInt("tier", tier);
            tag.putInt("built", built);
            CompoundTag all = new CompoundTag();
            visits.forEach((id, v) -> all.putInt(id.toString(), v.keys | (v.heart ? 16 : 0) | (v.rival ? 32 : 0)));
            tag.put("visits", all);
            return tag;
        }

        static Data load(CompoundTag tag, HolderLookup.Provider provider) {
            Data d = new Data();
            d.number = tag.getInt("number");
            d.active = tag.getBoolean("active");
            d.place = BlockPos.of(tag.getLong("place"));
            d.world = tag.getString("world");
            d.opens = tag.getLong("opens");
            d.closes = tag.getLong("closes");
            d.next = tag.getLong("next");
            d.tier = tag.getInt("tier");
            d.built = tag.getInt("built");
            CompoundTag all = tag.getCompound("visits");
            for (String id : all.getAllKeys()) {
                Visit v = new Visit();
                int bits = all.getInt(id);
                v.keys = bits & 7;
                v.heart = (bits & 16) != 0;
                v.rival = (bits & 32) != 0;
                d.visits.put(UUID.fromString(id), v);
            }
            return d;
        }
    }

    public static int number(MinecraftServer server) { return data(server).number; }
    static Data data(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load), "endlessheavens_hidden"); }
    private static long now(MinecraftServer server) { return server.overworld().getGameTime(); }

    /** Every realm lies in a square of its own, whose biome fits its kind. */
    public static BlockPos middle(int number) { return new BlockPos(number * APART + APART / 2, HEIGHT, APART / 2); }
    static BlockPos arrival(int number) { return middle(number).offset(0, 1, SOUTH); }

    @Nullable
    private static ServerLevel outside(MinecraftServer server, Data d) {
        return d.world.isEmpty() ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(d.world)));
    }

    // --- Coming and going ---

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        Trials.tick(server);
        Data d = data(server);
        if (d.active) build(server, d, 1);
        if (server.getTickCount() % 20 != 11) return;
        long now = now(server);
        if (!d.active) {
            double days = Config.SECRET_REALMS.get();
            if (days <= 0) return;
            if (d.next == 0) {
                d.next = now + (long) (24000 * days * (0.35 + 0.3 * server.overworld().random.nextDouble()));
                d.setDirty();
            } else if (now >= d.next) choose(server, d);
            return;
        }
        ServerLevel out = outside(server, d);
        if (out == null || now >= d.closes) {
            close(server, d);
            return;
        }
        if (now >= d.opens && now < d.opens + 20) {
            tell(server, d, "hidden_open", ChatFormatting.LIGHT_PURPLE);
            out.playSound(null, d.place, SoundEvents.END_PORTAL_SPAWN, SoundSource.AMBIENT, 4, 1.2F);
        }
        // Somebody is near: the gate has to stand there
        if (out.getNearestPlayer(d.place.getX(), d.place.getY(), d.place.getZ(), 140, false) != null && out.isPositionEntityTicking(d.place)) gate(out, d.place, d, false);
        ServerLevel inside = server.getLevel(KEY);
        if (inside != null && d.built < 0 && !inside.players().isEmpty()) gate(inside, arrival(d.number).south(3), d, true);
    }

    private static void gate(ServerLevel level, BlockPos at, Data d, boolean exit) {
        List<RealmGate> there = level.getEntitiesOfClass(RealmGate.class, new AABB(at).inflate(6, 40, 6));
        RealmGate gate = there.stream().filter(g -> g.number() == d.number).findFirst().orElse(null);
        if (gate == null) gate = RealmGate.raise(level, at, d.number, exit);
        long now = now(level.getServer());
        gate.set(exit || now >= d.opens, (int) ((now < d.opens ? d.opens : d.closes) - now) / 20);
    }

    static boolean isCurrent(MinecraftServer server, int number) {
        Data d = data(server);
        return d.active && d.number == number;
    }

    /** Looks for a free piece of land not too far from somebody. */
    private static void choose(MinecraftServer server, Data d) {
        List<ServerPlayer> all = server.getPlayerList().getPlayers().stream().filter(p -> p.isAlive() && !p.isSpectator() && Realm.of(p).ordinal() >= 1 && (p.level().dimension() == Level.OVERWORLD || SpiritWorld.is(p.level()))).toList();
        if (all.isEmpty()) return;
        ServerPlayer p = all.get(server.overworld().random.nextInt(all.size()));
        ServerLevel level = p.serverLevel();
        double a = level.random.nextDouble() * Math.PI * 2, far = 100 + level.random.nextInt(70);
        BlockPos there = p.blockPosition().offset((int) (Math.cos(a) * far), 0, (int) (Math.sin(a) * far));
        if (!level.hasChunkAt(there)) return; // the next try is only a second away
        there = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, there);
        if (!isGood(level, there)) return;
        begin(level, there, Realm.of(p), d.number + 1);
    }

    private static boolean isGood(ServerLevel level, BlockPos at) {
        if (at.getY() < level.getMinBuildHeight() + 10 || Settlement.at(level, at) != null) return false;
        for (int x = -3; x <= 3; x += 3) for (int z = -3; z <= 3; z += 3) {
            BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.offset(x, 0, z));
            if (Math.abs(p.getY() - at.getY()) > 2 || !level.getFluidState(p.below()).isEmpty()) return false;
        }
        return true;
    }

    /** A gate appears. The land behind it is made while people are on their way. */
    public static void begin(ServerLevel level, BlockPos at, Realm tier, int number) {
        MinecraftServer server = level.getServer();
        Data d = data(server);
        if (d.active) close(server, d);
        long now = now(server);
        d.number = Math.max(d.number + 1, number);
        d.active = true;
        d.place = at;
        dev.endlessheavens.city.News.add(server, "realm_opens", d.kind().displayName(), at.getX() / 100 * 100, at.getZ() / 100 * 100);
        d.world = level.dimension().location().toString();
        d.opens = now + WARNING;
        d.closes = d.opens + OPEN;
        d.tier = Mth.clamp(tier.ordinal(), 1, 5);
        d.built = 0;
        d.visits.clear();
        d.setDirty();
        tell(server, d, "hidden_soon", ChatFormatting.LIGHT_PURPLE);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.playNotifySound(SoundEvents.PORTAL_TRIGGER, SoundSource.AMBIENT, 0.35F, 1.6F);
            if (p.level() == level && SectLogic.get(p).tracked == null && allowed(p, d)) guide(p, d);
        }
    }

    /** For commands and tests: a realm of this kind, open at once. */
    public static void open(ServerPlayer p, HiddenKind kind, boolean atOnce) {
        Data d = data(p.server);
        int number = d.number + 1;
        while (HiddenKind.byIndex(number) != kind) number++;
        BlockPos at = SectLogic.openSpot(p.serverLevel(), p.blockPosition(), 9, p.getRandom());
        begin(p.serverLevel(), at, Realm.of(p), number);
        if (!atOnce) return;
        build(p.server, d, Integer.MAX_VALUE);
        d.opens = now(p.server);
        d.closes = d.opens + OPEN;
        gate(p.serverLevel(), at, d, false);
    }

    private static boolean allowed(ServerPlayer p, Data d) { return Realm.of(p).ordinal() >= 1 && Realm.of(p).ordinal() <= d.tier + 1; }
    private static void guide(ServerPlayer p, Data d) { SectLogic.track(p, d.place, d.kind().key()); }

    private static void tell(MinecraftServer server, Data d, String key, ChatFormatting color) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (allowed(p, d)) p.sendSystemMessage(Component.translatable("message.endlessheavens." + key, d.kind().displayName().copy().withColor(d.kind().color), where(d), minutes(server, d)).withStyle(color));
    }
    private static MutableComponent where(Data d) { return Component.translatable("message.endlessheavens.hidden_where", d.place.getX(), d.place.getZ(), Component.translatable("world.endlessheavens." + (d.world.equals(Level.OVERWORLD.location().toString()) ? "mortal" : "spirit"))); }
    private static int minutes(MinecraftServer server, Data d) {
        long now = now(server);
        return (int) Mth.clamp(((now < d.opens ? d.opens : d.closes) - now + 1199) / 1200, 0, 99);
    }

    private static void close(MinecraftServer server, Data d) {
        ServerLevel inside = server.getLevel(KEY);
        if (inside != null) for (ServerPlayer p : List.copyOf(inside.players())) if (!SmallWorlds.isIn(p)) leave(p, true);
        if (inside != null) Builder.release(inside, d.number);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (d.place.equals(SectLogic.get(p).tracked)) SectLogic.track(p, null, "");
        if (d.opens <= now(server)) tell(server, d, "hidden_closed", ChatFormatting.GRAY);
        Trials.clear();
        d.active = false;
        d.next = now(server) + (long) (24000 * Math.max(0.5, Config.SECRET_REALMS.get()) * (0.75 + 0.5 * server.overworld().random.nextDouble()));
        d.setDirty();
    }

    private static void build(MinecraftServer server, Data d, int steps) {
        ServerLevel inside = server.getLevel(KEY);
        if (d.built < 0 || inside == null) return;
        for (int i = 0; i < steps && d.built >= 0; i++) d.built = Builder.step(inside, d.kind(), d.middle(), Realm.byIndex(d.tier), d.built);
        d.setDirty();
    }

    // --- Through the gate ---

    public static void enter(ServerPlayer p) {
        Data d = data(p.server);
        ServerLevel inside = p.server.getLevel(KEY);
        if (inside == null || !d.active || is(p.level())) return;
        if (!d.isOpen(now(p.server))) {
            CultivationLogic.hint(p, "hidden_sealed", minutes(p.server, d));
            return;
        }
        if (!allowed(p, d)) {
            CultivationLogic.hint(p, Realm.of(p).ordinal() < 1 ? "hidden_weak" : "hidden_strong", Realm.byIndex(Realm.of(p).ordinal() < 1 ? 1 : d.tier + 1).displayName());
            return;
        }
        build(p.server, d, Integer.MAX_VALUE);
        Flight.stop(p, false);
        CultivationLogic.standUp(p);
        BlockPos at = arrival(d.number);
        p.teleportTo(inside, at.getX() + 0.5 + inside.random.nextInt(3) - 1, at.getY(), at.getZ() + 0.5, 180, 0);
        p.resetFallDistance();
        inside.playSound(null, p.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.35F, 1.4F);
        CultivationLogic.title(p, d.kind().displayName(), "hidden");
        Cultivation c = CultivationLogic.get(p);
        if (d.place.equals(c.standing.tracked)) SectLogic.track(p, null, "");
        if (c.discover(ENTERED)) {
            CultivationLogic.addInsight(p, 20);
            for (int i = 0; i < 3; i++) p.sendSystemMessage(Component.translatable("message.endlessheavens.hidden_first." + i).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        }
        if (c.discover("hidden/" + d.kind().id())) CultivationLogic.addInsight(p, 10);
        p.sendSystemMessage(Component.translatable(d.kind().key() + ".text").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        d.visit(p);
        d.setDirty();
    }

    /** Out again, next to the gate. */
    static void leave(ServerPlayer p, boolean late) {
        Data d = data(p.server);
        ServerLevel back = outside(p.server, d);
        Vec3 at;
        if (back == null) {
            back = p.server.overworld();
            at = Vec3.atBottomCenterOf(back.getSharedSpawnPos());
        } else {
            back.getChunk(d.place);
            at = Vec3.atBottomCenterOf(SectLogic.openSpot(back, d.place, 4, back.random));
        }
        Trials.forget(p);
        Flight.stop(p, false);
        CultivationLogic.standUp(p);
        p.teleportTo(back, at.x, at.y, at.z, p.getYRot(), 0);
        p.resetFallDistance();
        back.playSound(null, p.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.3F, 1.2F);
        if (late) p.sendSystemMessage(Component.translatable("message.endlessheavens.hidden_out").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    // --- Inside ---

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (!is(p.level()) || SmallWorlds.isIn(p)) {
            if (!BARS.isEmpty()) hide(p);
            return;
        }
        if (p.isSpectator() || !p.isAlive()) return;
        Data d = data(p.server);
        BlockPos middle = d.middle();
        if (!d.active || Math.abs(p.getX() - middle.getX()) > APART / 2.0) { // the realm closed while the player was away
            leave(p, true);
            return;
        }
        if (p.getY() < BOTTOM) { // nobody is lost here, but the fall is remembered
            BlockPos at = arrival(d.number);
            Flight.stop(p, false);
            p.teleportTo(p.serverLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
            p.resetFallDistance();
            p.setHealth(Math.max(1, p.getHealth() - p.getMaxHealth() * 0.25F));
            CultivationLogic.hint(p, "hidden_fall");
        }
        if (p.tickCount % 10 != 0) return;
        long left = d.closes - now(p.server);
        Visit v = d.visit(p);
        if (v.with != null && p.level().getGameTime() >= v.due && StoryLogic.isFree(p)) {
            StoryLogic.visit(p, "realm_rival", v.with);
            v.with = null;
        }
        ServerBossEvent bar = BARS.computeIfAbsent(p.getUUID(), u -> new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10));
        bar.addPlayer(p);
        bar.setProgress(Mth.clamp((float) left / OPEN, 0, 1));
        bar.setColor(left < 1800 ? BossEvent.BossBarColor.RED : d.kind() == HiddenKind.GARDEN ? BossEvent.BossBarColor.GREEN : d.kind() == HiddenKind.MOON ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.YELLOW);
        MutableComponent keys = Component.empty();
        for (Trials.Kind k : Trials.Kind.values()) keys.append(Component.literal(" \u25c6").withColor((v.keys & 1 << k.ordinal()) != 0 ? k.color : 0x555555));
        bar.setName(Component.translatable("message.endlessheavens.hidden_time", left / 1200, String.format("%02d", left / 20 % 60)).append(v.heart ? Component.literal(" \u2714").withStyle(ChatFormatting.GOLD) : keys));
        if (left < 1200 && left % 100 < 10) p.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 0.6F, 0.6F);
        if (left / 10 == 180) CultivationLogic.hint(p, "hidden_ends");
    }

    private static void hide(ServerPlayer p) {
        ServerBossEvent bar = BARS.remove(p.getUUID());
        if (bar != null) bar.removeAllPlayers();
    }

    // --- Trials and the heart ---

    static HiddenKind kind(ServerLevel level) { return data(level.getServer()).kind(); }
    static Realm tier(ServerLevel level) { return Realm.byIndex(data(level.getServer()).tier); }
    static Visit visit(ServerPlayer p) { return data(p.server).visit(p); }
    public static int keys(ServerPlayer p) { return visit(p).keys; }

    /** A trial is passed. */
    static void key(ServerPlayer p, Trials.Kind trial) {
        Data d = data(p.server);
        Visit v = d.visit(p);
        if ((v.keys & 1 << trial.ordinal()) != 0) return;
        v.keys |= 1 << trial.ordinal();
        d.setDirty();
        p.sendSystemMessage(Component.translatable("message.endlessheavens.hidden_key", trial.displayName(), v.count()).withStyle(ChatFormatting.GOLD));
        if (v.count() == 2) p.sendSystemMessage(Component.translatable("message.endlessheavens.hidden_two").withStyle(ChatFormatting.YELLOW));
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.4F);
        CultivationLogic.addInsight(p, 5);
        if (!v.rival && Config.STORY.get() && StoryLogic.isFree(p)) {
            v.rival = true;
            v.with = rival(p);
            v.due = p.level().getGameTime() + 80;
        }
    }

    /** Heirs do not miss a day like this. Those who know the player come first. */
    @Nullable
    private static Clan rival(ServerPlayer p) {
        List<Clan> known = new ArrayList<>();
        ClanLogic.life(p).bonds.forEach((c, b) -> { if (b.mood != ClanLife.Mood.UNKNOWN && b.mood != ClanLife.Mood.PEACE) known.add(c); });
        RandomSource r = p.getRandom();
        return known.isEmpty() ? r.nextInt(3) == 0 ? null : Clan.byIndex(r.nextInt(6)) : known.get(r.nextInt(known.size()));
    }

    /** The heir hands over what they have found: the key of a trial that the player has not passed. */
    public static void rivalKey(ServerPlayer p) {
        if (!is(p.level())) return;
        for (Trials.Kind k : Trials.Kind.values()) if ((keys(p) & 1 << k.ordinal()) == 0) {
            key(p, k);
            return;
        }
    }

    // --- What people know ---

    public static Page rumour(ServerPlayer p) {
        Data d = data(p.server);
        long now = now(p.server);
        if (d.active) {
            Page page = Page.of(d.isOpen(now) ? "hidden.now" : "hidden.soon", d.kind().displayName(), where(d), minutes(p.server, d), Realm.byIndex(Math.min(5, d.tier + 1)).displayName());
            if (outside(p.server, d) == p.level()) guide(p, d);
            return page;
        }
        if (Config.SECRET_REALMS.get() <= 0 || d.next == 0) return Page.of("hidden.never");
        return Page.of("hidden.days", HiddenKind.byIndex(d.number + 1).displayName(), String.format(java.util.Locale.ROOT, "%.1f", Math.max(0.1, (d.next - now) / 24000.0)));
    }

    // --- Losing ---

    /** Nobody can come back for what lies here, so it falls out in front of the gate. */
    @SubscribeEvent
    static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !is(p.level()) || SmallWorlds.isIn(p)) return;
        Data d = data(p.server);
        ServerLevel back = outside(p.server, d);
        if (back == null) return;
        back.getChunk(d.place);
        for (ItemEntity e : event.getDrops()) {
            ItemEntity there = new ItemEntity(back, d.place.getX() + 0.5, d.place.getY() + 0.6, d.place.getZ() + 2.5, e.getItem().copy());
            there.setDefaultPickUpDelay();
            back.addFreshEntity(there);
        }
        event.setCanceled(true);
        p.sendSystemMessage(Component.translatable("message.endlessheavens.hidden_lost", d.place.getX(), d.place.getY(), d.place.getZ()).withStyle(ChatFormatting.GRAY));
        Trials.forget(p);
    }

    @SubscribeEvent
    static void onQuit(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        hide(p);
        Trials.forget(p);
    }

    @SubscribeEvent
    static void onStop(ServerStoppedEvent event) {
        BARS.clear();
        Trials.clear();
    }
}
