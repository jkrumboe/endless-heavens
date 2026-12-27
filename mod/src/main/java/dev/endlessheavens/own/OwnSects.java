package dev.endlessheavens.own;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.Disciple;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.Sect;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.sect.Standing;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** All sects founded by players, and the rules for running one. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class OwnSects extends SavedData {
    private static final int DISTANCE = 100, RAID_DAYS = 3, MAX_FOLLOWERS = 2;
    private static final SavedData.Factory<OwnSects> FACTORY = new SavedData.Factory<>(OwnSects::new, OwnSects::load, null);

    private final List<OwnSect> all = new ArrayList<>();

    public static OwnSects get(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "endlessheavens_sects"); }

    private static OwnSects load(CompoundTag tag, HolderLookup.Provider registries) {
        OwnSects data = new OwnSects();
        for (Tag t : tag.getList("sects", Tag.TAG_COMPOUND)) data.all.add(OwnSect.load((CompoundTag) t));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        all.forEach(s -> list.add(s.save()));
        tag.put("sects", list);
        return tag;
    }

    // --- Looking things up ---

    @Nullable
    public static OwnSect of(ServerPlayer p) {
        for (OwnSect s : get(p.server).all) if (s.members.containsKey(p.getUUID())) return s;
        return null;
    }

    @Nullable
    public static OwnSect byId(MinecraftServer server, @Nullable UUID id) {
        for (OwnSect s : get(server).all) if (s.id.equals(id)) return s;
        return null;
    }

    @Nullable
    public static OwnSect at(ServerLevel level, BlockPos banner) {
        for (OwnSect s : get(level.getServer()).all) if (s.world == level.dimension() && s.centre.equals(banner)) return s;
        return null;
    }

    public static boolean together(Player a, Player b) {
        if (!(a instanceof ServerPlayer p) || !(b instanceof ServerPlayer q)) return false;
        OwnSect s = of(p);
        return s != null && s.members.containsKey(q.getUUID());
    }

    /** Extra Qi density for members on their own ground. */
    public static float homeQi(ServerPlayer p) {
        OwnSect s = of(p);
        return s == null || !s.covers(p.level(), p.blockPosition(), 0) ? 0 : 0.3F + 0.06F * s.level() + (s.halls.contains(Hall.POOL) ? 0.5F : 0);
    }

    public static long day(MinecraftServer server) { return server.overworld().getGameTime() / 24000; }

    /** Saves and shows the change to every member who is online. */
    public static void changed(MinecraftServer server, OwnSect s) {
        get(server).setDirty();
        for (UUID id : s.members.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) refresh(p);
        }
    }

    private static void refresh(ServerPlayer p) {
        OwnSect s = of(p);
        Cultivation c = CultivationLogic.get(p);
        CompoundTag now = s == null ? null : s.summary(p.getUUID());
        if (java.util.Objects.equals(now, c.standing.own)) return;
        c.standing.own = now;
        c.markChanged();
    }

    static void tell(MinecraftServer server, OwnSect s, String key, Object... args) {
        for (UUID id : s.members.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) p.sendSystemMessage(Component.translatable("message.endlessheavens." + key, args).withStyle(ChatFormatting.GOLD));
        }
    }

    // --- Founding and ending ---

    /** Why this player cannot raise a banner here, or null. */
    @Nullable
    public static String problem(ServerPlayer p, BlockPos pos) {
        if (CultivationLogic.get(p).realm().ordinal() < Realm.QI_TRANSFORMATION.ordinal()) return "found_realm";
        if (CultivationLogic.get(p).standing.sect != null || of(p) != null) return "found_member";
        for (OwnSect s : get(p.server).all) if (s.covers(p.level(), pos, DISTANCE - OwnSect.RADIUS)) return "found_near";
        return null;
    }

    public static OwnSect found(ServerPlayer p, BlockPos pos, @Nullable String name) {
        OwnSect s = new OwnSect(UUID.randomUUID(), clean(name == null ? p.getGameProfile().getName() + "'s Sect" : name), p.getUUID(), p.level().dimension(), pos.immutable());
        s.members.put(p.getUUID(), p.getGameProfile().getName());
        s.leaderRealm = CultivationLogic.get(p).realm();
        s.lastDay = s.lastRaid = day(p.server);
        get(p.server).all.add(s);
        Standing standing = CultivationLogic.get(p).standing;
        if (standing.mission != null && standing.mission.trial) standing.mission = null;
        changed(p.server, s);
        CultivationLogic.addInsight(p, 20);
        p.server.getPlayerList().broadcastSystemMessage(Component.translatable("message.endlessheavens.founded", p.getDisplayName(), s.displayName()).withStyle(ChatFormatting.GOLD), false);
        p.serverLevel().playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1F, 0.8F);
        Qi.burst(p.serverLevel(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Qi.GOLD, 80, 0.2);
        Qi.far(p.serverLevel(), Qi.of(Qi.Look.BEAM, Qi.GOLD, 40, 100), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1, 0, 0, 0, 0);
        return s;
    }

    public static String clean(String name) {
        String s = name.strip();
        return s.length() > OwnSect.NAME_LENGTH ? s.substring(0, OwnSect.NAME_LENGTH) : s;
    }

    /** The banner is gone, so the sect is too. The disciples leave by themselves. */
    public static void dissolve(ServerLevel level, OwnSect s) {
        if (!get(level.getServer()).all.remove(s)) return;
        tell(level.getServer(), s, "dissolved", s.displayName());
        changed(level.getServer(), s);
        if (s.stones > 0) for (int left = s.stones; left > 0; left -= 64)
            net.minecraft.world.level.block.Block.popResource(level, s.centre, new ItemStack(ModItems.SPIRIT_STONE.get(), Math.min(64, left)));
    }

    public static void join(ServerPlayer p, OwnSect s) {
        if (of(p) != null || SectLogic.get(p).sect != null || byId(p.server, s.id) == null) return;
        s.members.put(p.getUUID(), p.getGameProfile().getName());
        tell(p.server, s, "member_joined", p.getDisplayName(), s.displayName());
        changed(p.server, s);
    }

    public static void leave(ServerPlayer p) {
        OwnSect s = of(p);
        if (s == null || s.leader.equals(p.getUUID())) return;
        tell(p.server, s, "member_left", p.getDisplayName(), s.displayName());
        s.members.remove(p.getUUID());
        changed(p.server, s);
        refresh(p);
    }

    // --- Growing ---

    public static void addFame(MinecraftServer server, OwnSect s, int amount) {
        int before = s.level();
        s.fame += amount;
        if (s.level() > before) tell(server, s, "sect_level", s.displayName(), s.level(), s.capacity());
        changed(server, s);
    }

    /** The next person at the door, always the same until answered. Null when nobody else comes today. */
    @Nullable
    public static Pupil applicant(MinecraftServer server, OwnSect s) {
        long day = day(server);
        if (s.recruitDay != day) {
            s.recruitDay = day;
            s.interviews = 0;
            get(server).setDirty();
        }
        return s.interviews > s.level() ? null : Pupil.random(RandomSource.create(s.id.getLeastSignificantBits() ^ day * 7919L ^ s.interviews * 104729L));
    }

    public static void answer(MinecraftServer server, OwnSect s, Pupil applicant, boolean accept) {
        Pupil now = applicant(server, s);
        if (now == null || !now.id.equals(applicant.id)) return; // someone else answered already
        int price = price(applicant);
        if (accept && (s.stones < price || s.pupils.size() >= s.capacity())) return;
        s.interviews++;
        if (accept) {
            s.stones -= price;
            s.pupils.add(applicant);
        }
        changed(server, s);
    }

    public static int price(Pupil p) { return 3 * p.talent; }

    private static void learn(MinecraftServer server, OwnSect s, Pupil p, float amount) {
        if (!p.learn(amount, s.leaderRealm)) return;
        tell(server, s, "pupil_breakthrough", p.name, p.realm.displayName());
        addFame(server, s, 10 * p.realm.ordinal());
    }

    public static boolean teach(ServerPlayer teacher, OwnSect s, Pupil p) {
        long day = day(teacher.server);
        Cultivation c = CultivationLogic.get(teacher);
        if (p.lastTaught == day || c.qi() < 40) return false;
        p.lastTaught = day;
        c.setQi(c.qi() - 40);
        CultivationLogic.addInsight(teacher, 2);
        learn(teacher.server, s, p, 5 + 4 * p.talent);
        changed(teacher.server, s);
        return true;
    }

    public static boolean canFollow(OwnSect s) { return s.pupils.stream().filter(p -> p.job == Pupil.Job.FOLLOW).count() < MAX_FOLLOWERS; }

    public static boolean study(ServerPlayer p, OwnSect s) {
        long day = day(p.server);
        if (!s.halls.contains(Hall.LIBRARY) || s.studied.getOrDefault(p.getUUID(), -1L) == day) return false;
        s.studied.put(p.getUUID(), day);
        CultivationLogic.addInsight(p, 8 + 4 * CultivationLogic.get(p).realm().ordinal());
        get(p.server).setDirty();
        return true;
    }

    static boolean studied(ServerPlayer p, OwnSect s) { return s.studied.getOrDefault(p.getUUID(), -1L) == day(p.server); }

    /** One day of work for everybody. */
    public static void work(MinecraftServer server, OwnSect s) {
        int stones = 0, herbs = s.halls.contains(Hall.GARDEN) ? 4 : 0;
        for (Pupil p : List.copyOf(s.pupils)) {
            float xp = 2 * p.talent;
            switch (p.job) {
                case TRAIN -> xp = 6 * p.talent * (s.halls.contains(Hall.TRAINING) ? 1.5F : 1);
                case MINE -> stones += 1 + p.realm.ordinal();
                case GATHER -> herbs += 2 + p.realm.ordinal();
                case GUARD, FOLLOW -> xp = 3 * p.talent;
            }
            learn(server, s, p, xp);
        }
        s.stones += stones;
        s.herbs += herbs;
        if (stones + herbs > 0) tell(server, s, "day_report", s.displayName(), stones, herbs);
        changed(server, s);
    }

    /** Carried home after losing a fight. */
    public static void wounded(ServerLevel level, OwnSect s, Pupil p) {
        p.body = null;
        p.hurtUntil = level.getServer().overworld().getGameTime() + 12000;
        tell(level.getServer(), s, "pupil_hurt", p.name);
        changed(level.getServer(), s);
    }

    // --- Raids ---

    /** Called by the rules for raids when the attack is over. */
    public static void raidOver(ServerPlayer p, boolean won) {
        OwnSect s = of(p);
        if (s == null) return;
        if (won) {
            s.stones += 6 + 2 * s.level();
            for (Pupil pupil : s.pupils) if (pupil.job == Pupil.Job.GUARD) learn(p.server, s, pupil, 6 * pupil.talent);
            tell(p.server, s, "own_raid_won", 6 + 2 * s.level());
            addFame(p.server, s, 40);
        } else {
            int lost = s.stones / 4;
            s.stones -= lost;
            tell(p.server, s, "own_raid_lost", lost);
            changed(p.server, s);
        }
    }

    static boolean canRaid(ServerPlayer p, OwnSect s) {
        return day(p.server) - s.lastRaid >= 1 && SectLogic.get(p).endurance == null && s.covers(p.level(), p.blockPosition(), 0) && p.level().getDifficulty() != Difficulty.PEACEFUL;
    }

    public static void startRaid(ServerPlayer p, OwnSect s) {
        s.lastRaid = day(p.server);
        Sect enemy = Sect.CRIMSON_MOON;
        for (Sect other : Sect.values()) if (!other.isAbove() && SectLogic.get(p).reputation(other) < Math.min(-20, SectLogic.get(p).reputation(enemy))) enemy = other;
        get(p.server).setDirty();
        SectLogic.startRaid(p, enemy);
    }

    // --- Every five seconds ---

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 100 == 0) for (OwnSect s : List.copyOf(get(server).all)) tick(server, s);
    }

    public static void tick(MinecraftServer server, OwnSect s) {
        ServerPlayer leader = server.getPlayerList().getPlayer(s.leader);
        if (leader != null && CultivationLogic.get(leader).realm() != s.leaderRealm) {
            s.leaderRealm = CultivationLogic.get(leader).realm();
            get(server).setDirty();
        }
        boolean anyone = s.members.keySet().stream().anyMatch(id -> server.getPlayerList().getPlayer(id) != null);
        long day = day(server);
        if (!anyone) {
            s.lastDay = day; // nothing happens while everyone is away
            return;
        }
        if (day > s.lastDay) {
            s.lastDay = day;
            work(server, s);
        }
        ServerLevel level = server.getLevel(s.world);
        if (level == null) return;
        ServerPlayer near = null;
        for (UUID id : s.members.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null && p.isAlive() && !p.isSpectator() && s.covers(p.level(), p.blockPosition(), 0)) near = p;
        }
        for (Pupil p : s.pupils) appear(level, s, p, leader, near != null);
        if (near != null && s.pupils.size() >= 3 && day - s.lastRaid >= RAID_DAYS && canRaid(near, s)) startRaid(near, s);
    }

    /** Brings a disciple who is missing back: to their master when following, otherwise to the banner. */
    private static void appear(ServerLevel home, OwnSect s, Pupil p, @Nullable ServerPlayer leader, boolean someoneHome) {
        if (home.getServer().overworld().getGameTime() < p.hurtUntil) return;
        boolean follows = p.job == Pupil.Job.FOLLOW && leader != null && leader.isAlive() && !leader.isSpectator();
        if (!follows && !someoneHome) return;
        ServerLevel level = follows ? leader.serverLevel() : home;
        if (p.body != null && level.getEntity(p.body) instanceof Disciple d && d.isAlive()) return;
        Disciple d = EndlessHeavens.DISCIPLE.get().create(level);
        BlockPos pos = SectLogic.openSpot(level, follows ? leader.blockPosition() : s.centre, 3, level.random);
        d.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        d.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        d.represent(s, p);
        p.body = d.getUUID();
        level.addFreshEntity(d);
        Qi.vanish(level, d, 15);
        get(level.getServer()).setDirty();
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) refresh(p);
    }
}
