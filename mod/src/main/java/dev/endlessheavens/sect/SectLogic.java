package dev.endlessheavens.sect;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.craft.Cost;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.RootTest;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.entity.SectMember;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.own.OwnSects;
import dev.endlessheavens.technique.Technique;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The rules of sect life. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class SectLogic {
    private static final int DISCIPLES = 7;
    public static final int TOURNAMENT_ROUNDS = 3, TOURNAMENT_PAUSE_DAYS = 3;

    private SectLogic() {}

    public static Standing get(ServerPlayer p) { return CultivationLogic.get(p).standing; }
    private static void changed(ServerPlayer p) { CultivationLogic.get(p).markChanged(); }
    private static void say(ServerPlayer p, String key, Object... args) { p.sendSystemMessage(Component.translatable("message.endlessheavens." + key, args)); }
    public static long day(ServerPlayer p) { return p.serverLevel().getGameTime() / 24000; }

    // --- Membership ---

    public static void join(ServerPlayer p, Sect sect) {
        if (OwnSects.of(p) != null) return;
        Standing s = get(p);
        Sect before = s.sect;
        Rank rank = before == null || before == sect ? Rank.SERVANT : rankAfterMove(s, sect);
        if (before != null && before != sect) {
            SectSeats.giveUp(p.server, before, p.getUUID());
            // Whoever is called to a higher sect makes the old one proud, whoever runs to the enemy does not
            s.addReputation(before, before.isEnemyOf(sect) ? -60 : sect.isAbove() && !before.isAbove() ? 15 : -10);
            say(p, "sect_moved", before.displayName());
        }
        s.sect = sect;
        s.rank = rank;
        s.order = null;
        s.contribution = s.earned = rank.contribution;
        s.mission = null;
        s.tracked = null;
        s.addReputation(sect, 25);
        for (Sect other : Sect.values()) if (sect.isEnemyOf(other)) s.addReputation(other, -30);
        CultivationLogic.addInsight(p, 10);
        say(p, "sect_joined", sect.displayName());
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1F, 0.7F);
        changed(p);
    }

    /** Where somebody begins who comes from another sect. What they have done counts, but not all of it. */
    public static Rank rankAfterMove(Standing s, Sect to) {
        if (s.sect == null || s.sect.isEnemyOf(to)) return Rank.SERVANT;
        return Rank.values()[net.minecraft.util.Mth.clamp(s.rank.ordinal() - (to.isAbove() && !s.sect.isAbove() ? 2 : 1), 0, Rank.CORE.ordinal())];
    }

    /** A sect above the gate takes those who were somebody below without a trial. */
    public static boolean isRecommended(Standing s, Sect to) { return s.sect != null && !s.sect.isAbove() && to.isAbove() && s.rank.ordinal() >= Rank.INNER.ordinal(); }

    // --- The seat of the sect ---

    public static void takeSeat(ServerPlayer p) {
        Standing s = get(p);
        String old = SectSeats.leader(p.server, s.sect);
        SectSeats.take(p.server, s.sect, p.getUUID(), p.getGameProfile().getName());
        s.rank = Rank.LEADER;
        CultivationLogic.get(p).discover("sect_leader");
        CultivationLogic.addInsight(p, 40);
        give(p, new ItemStack(ModItems.MIDDLE_STONE.get(), 12));
        p.server.getPlayerList().broadcastSystemMessage(Component.translatable("message.endlessheavens." + (old == null ? "seat_taken" : "seat_taken_from"), p.getDisplayName(), s.sect.displayName(), old == null ? "" : old).withStyle(ChatFormatting.GOLD), false);
        dev.endlessheavens.city.News.add(p.server, "seat", p.getDisplayName(), s.sect.displayName());
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1, 0.8F);
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.BEAM, s.sect.color, 20, 80), p.getX(), p.getY(), p.getZ(), 1, 0, 0, 0, 0);
        changed(p);
    }

    /** Whether the sect has finished what its leader told it to do. */
    public static boolean orderDone(ServerPlayer p) { return get(p).order != null && get(p).orderDay < day(p); }

    public static void giveOrder(ServerPlayer p, Standing.Order order) {
        Standing s = get(p);
        if (s.rank != Rank.LEADER || s.order != null) return;
        s.order = order;
        s.orderDay = day(p);
        say(p, "order_given");
        changed(p);
    }

    public static void collectOrder(ServerPlayer p) {
        if (!orderDone(p)) return;
        Standing s = get(p);
        Cultivation c = CultivationLogic.get(p);
        switch (s.order) {
            case TRADE -> give(p, new ItemStack(ModItems.MIDDLE_STONE.get(), 3 + c.realm().ordinal()));
            case GATHER -> {
                for (int i = 0; i < 3; i++) give(p, new ItemStack(ModBlocks.HERBS.get(p.getRandom().nextInt(6)).get(), 2 + p.getRandom().nextInt(3)));
                give(p, dev.endlessheavens.item.BeastCore.of(dev.endlessheavens.cultivation.SpiritRoot.values()[1 + p.getRandom().nextInt(5)], s.sect.isAbove() ? Realm.NASCENT_SOUL : Realm.QI_TRANSFORMATION, false, 2));
            }
            case TRAIN -> {
                CultivationLogic.addProgress(p, c.requiredProgress() * 0.05F); // teaching is learning twice
                CultivationLogic.addInsight(p, 15);
            }
        }
        s.order = null;
        s.addReputation(s.sect, 5);
        changed(p);
    }

    /** For those whom every sect wants: no trial, no broom. */
    public static void joinFavoured(ServerPlayer p, Sect sect) {
        join(p, sect);
        Standing s = get(p);
        if (s.sect != sect) return;
        s.rank = Rank.OUTER;
        s.contribution = s.earned = Rank.OUTER.contribution;
        changed(p);
    }

    public static void leave(ServerPlayer p) {
        Standing s = get(p);
        if (s.sect == null) return;
        say(p, "sect_left", s.sect.displayName());
        s.addReputation(s.sect, -40);
        SectSeats.giveUp(p.server, s.sect, p.getUUID());
        s.order = null;
        s.sect = null;
        s.rank = Rank.SERVANT;
        s.contribution = s.earned = 0;
        s.mission = null;
        changed(p);
    }

    public static void addContribution(ServerPlayer p, int amount) {
        Standing s = get(p);
        if (s.sect == null) return;
        s.contribution += amount;
        s.earned += amount;
        s.addReputation(s.sect, 2);
        p.displayClientMessage(Component.translatable("message.endlessheavens.contribution", amount).withStyle(ChatFormatting.GOLD), true);
        changed(p);
    }

    /** What is still missing for the next rank, or null. */
    @Nullable
    public static String promotionProblem(ServerPlayer p) {
        Standing s = get(p);
        if (s.rank.isLast()) return "highest";
        if (s.earned < s.rank.next().contribution) return "contribution";
        if (CultivationLogic.get(p).realm().ordinal() < s.rank.next().realm(s.sect).ordinal()) return "realm";
        return null;
    }

    public static void promote(ServerPlayer p) {
        Standing s = get(p);
        s.rank = s.rank.next();
        say(p, "promoted", s.rank.displayName());
        give(p, new ItemStack(ModItems.SPIRIT_STONE.get(), 4 * s.rank.ordinal()));
        CultivationLogic.addInsight(p, 10);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1F);
        changed(p);
    }

    public static boolean buy(ServerPlayer p, Sect.Lesson lesson) {
        Standing s = get(p);
        if (s.rank.ordinal() < lesson.rank() || s.contribution < lesson.cost()) return false;
        s.contribution -= lesson.cost();
        give(p, lesson.asItem());
        changed(p);
        return true;
    }

    public static void collectStipend(ServerPlayer p) {
        Standing s = get(p);
        s.lastStipend = day(p);
        give(p, new ItemStack(ModItems.SPIRIT_STONE.get(), 1 + 2 * s.rank.ordinal()));
        changed(p);
    }

    public static void give(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    // --- Missions ---

    public static List<Mission> offers(ServerPlayer p) {
        Standing s = get(p);
        long seed = p.getUUID().getLeastSignificantBits() ^ day(p) * 7919L ^ s.missionsDone * 104729L;
        return Mission.offers(RandomSource.create(seed), CultivationLogic.get(p).realm().ordinal(), s.rank.ordinal() >= Rank.INNER.ordinal() ? enemy(p) : null);
    }

    /** A sect the player's own one is at war with, or null. The same one all day. */
    @Nullable
    static Sect enemy(ServerPlayer p) {
        Sect own = get(p).sect;
        if (own == null || !own.isAtWar()) return null;
        return own.isRighteous() ? Sect.CRIMSON_MOON : day(p) % 2 == 0 ? Sect.AZURE_CLOUD : Sect.IRON_MOUNTAIN;
    }

    public static void accept(ServerPlayer p, Mission m) {
        Standing s = get(p);
        s.mission = m;
        s.hunted = null;
        if (m.type == Mission.Type.HUNT) {
            double angle = p.getRandom().nextDouble() * Math.PI * 2, distance = 110 + p.getRandom().nextInt(90);
            m.place = p.blockPosition().offset((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance));
            track(p, m.place, "track.endlessheavens.hunt");
        } else if (m.type == Mission.Type.WAR) {
            home(p, Sect.byName(m.target));
        }
        changed(p);
    }

    public static void abandon(ServerPlayer p) {
        Standing s = get(p);
        if (s.mission != null && s.mission.type == Mission.Type.HUNT) s.tracked = null;
        s.mission = null;
        changed(p);
    }

    /** Items the player carries for a gathering mission count as progress. */
    public static void updateGathering(ServerPlayer p) {
        Mission m = get(p).mission;
        if (m == null || m.type != Mission.Type.GATHER) return;
        int carried = Math.min(m.amount, p.getInventory().countItem(m.item()));
        if (carried != m.progress) {
            m.progress = carried;
            changed(p);
        }
    }

    public static void turnIn(ServerPlayer p) {
        Standing s = get(p);
        Mission m = s.mission;
        updateGathering(p);
        if (m == null || !m.isDone()) return;
        if (m.type == Mission.Type.GATHER) Cost.take(p, m.item(), m.amount);
        s.mission = null;
        s.missionsDone++;
        addContribution(p, m.reward);
        CultivationLogic.addProgress(p, 10 + 10 * CultivationLogic.get(p).realm().ordinal());
        CultivationLogic.addInsight(p, 4);
    }

    private static void countKill(ServerPlayer p, LivingEntity victim) {
        Standing s = get(p);
        Mission m = s.mission;
        if (m == null || m.isDone()) return;
        boolean counts = switch (m.type) {
            case ROGUES -> victim instanceof RogueCultivator;
            case BEASTS -> victim instanceof SpiritBeast b && (m.target.isEmpty() || b.kind().id().equals(m.target));
            case HUNT -> victim.getUUID().equals(s.hunted);
            case WAR -> victim instanceof SectMember e && e.getSect().getSerializedName().equals(m.target);
            case GATHER -> false;
        };
        if (!counts) return;
        m.progress++;
        if (m.type == Mission.Type.HUNT || m.type == Mission.Type.WAR && m.isDone()) s.tracked = null;
        p.displayClientMessage(m.describe(true), true);
        if (m.isDone()) {
            say(p, "mission_done");
            if (s.sect != null) home(p, s.sect);
        }
        changed(p);
    }

    /** The wanted cultivator appears when the player comes close to the marked place. */
    private static void tickHunt(ServerPlayer p, Standing s) {
        Mission m = s.mission;
        if (m == null || m.type != Mission.Type.HUNT || m.isDone() || m.place == null) return;
        double dx = p.getX() - m.place.getX(), dz = p.getZ() - m.place.getZ();
        if (dx * dx + dz * dz > 40 * 40 || !p.serverLevel().isLoaded(m.place)) return;
        if (s.hunted != null && p.serverLevel().getEntity(s.hunted) != null) return;
        int realm = CultivationLogic.get(p).realm().ordinal() + (s.rank.ordinal() >= 2 ? 1 : 0);
        RogueCultivator target = spawn(EndlessHeavens.ROGUE_CULTIVATOR.get(), p.serverLevel(), ground(p.serverLevel(), m.place), Realm.byIndex(realm));
        if (target == null) return;
        target.setCustomName(Component.translatable("entity.endlessheavens.wanted"));
        target.setPersistenceRequired();
        target.setTarget(p);
        s.hunted = target.getUUID();
        say(p, "hunt_found");
    }

    // --- Finding places ---

    public static void track(ServerPlayer p, @Nullable BlockPos pos, String name) {
        Standing s = get(p);
        s.tracked = pos;
        s.trackedName = name;
        changed(p);
    }

    /** Points the HUD to the nearest home of a sect. Returns false if there is none in this world. */
    public static boolean home(ServerPlayer p, Sect sect) {
        return find(p, sect.home(), "sect.endlessheavens." + sect.getSerializedName());
    }

    /** Points the HUD to the nearest place of this kind. */
    public static boolean find(ServerPlayer p, ResourceKey<Structure> place, String name) {
        ServerLevel level = p.serverLevel();
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(place);
        if (structure.isEmpty()) return false;
        var found = !level.getServer().getWorldData().worldGenOptions().generateStructures() ? null : level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure.get()), p.blockPosition(), 10, false);
        if (found == null) return false;
        track(p, found.getFirst().offset(8, 0, 8), name);
        return true;
    }

    // --- Trials ---

    public static void startTrial(ServerPlayer p, SectMember elder) {
        switch (elder.getSect().trial) {
            case DUEL -> startDuel(p, elder, Standing.Stake.TRIAL, 0);
            case HUNT -> {
                trialMission(p, elder, new Mission(Mission.Type.HUNT, "", 1, 0, true));
                say(p, "trial_hunt");
            }
            case ENDURE -> {
                get(p).endurance = new Standing.Endurance(p.blockPosition(), null);
                say(p, "trial_endure");
            }
            case GATHER -> {
                trialMission(p, elder, new Mission(Mission.Type.GATHER, ModBlocks.HERBS.get(p.getRandom().nextInt(3)).getId().toString(), 8, 0, true));
                say(p, "trial_gather");
            }
        }
    }

    private static void trialMission(ServerPlayer p, SectMember elder, Mission m) {
        m.sect = elder.getSect().getSerializedName();
        accept(p, m);
    }

    /** The task of a trial is done: hand things over and join. */
    public static void finishTrial(ServerPlayer p, Sect sect) {
        updateGathering(p);
        Mission m = get(p).mission;
        if (m == null || !m.trial || !m.isDone()) return;
        if (m.type == Mission.Type.GATHER) Cost.take(p, m.item(), m.amount);
        join(p, sect);
    }

    /** The enemy attacks the sect. Defending it together brings honour. */
    public static void startRaid(ServerPlayer p) {
        Sect enemy = enemy(p);
        if (enemy == null) return;
        get(p).lastRaid = day(p);
        startRaid(p, enemy);
    }

    public static void startRaid(ServerPlayer p, Sect enemy) {
        get(p).endurance = new Standing.Endurance(p.blockPosition(), enemy);
        say(p, "raid", enemy.displayName());
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 60F, 1F);
        changed(p);
    }

    private static List<UUID> raiders(ServerPlayer p, Standing.Endurance e) {
        ServerLevel level = p.serverLevel();
        int realm = CultivationLogic.get(p).realm().ordinal();
        List<UUID> enemies = new ArrayList<>();
        for (int i = 0; i < 3 + e.wave; i++) {
            SectMember raider = EndlessHeavens.SECT_MEMBER.get().create(level);
            raider.setup(e.raiders, SectMember.Role.DISCIPLE);
            BlockPos pos = openSpot(level, p.blockPosition(), 9, level.random);
            raider.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            raider.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
            raider.setRealm(Realm.byIndex(i < e.wave ? realm : realm - 1));
            raider.startRaid(p);
            level.addFreshEntity(raider);
            Qi.vanish(level, raider, 18);
            enemies.add(raider.getUUID());
        }
        return enemies;
    }

    private static void tickEndurance(ServerPlayer p, Standing s) {
        Standing.Endurance e = s.endurance;
        if (e == null) return;
        ServerLevel level = p.serverLevel();
        if (p.blockPosition().distSqr(e.centre) > 40 * 40) {
            endRaid(p, s, e);
            return;
        }
        if (e.enemies.stream().anyMatch(id -> level.getEntity(id) instanceof LivingEntity l && l.isAlive())) return;
        if (e.wait-- > 0) return;
        if (e.wave == 3) {
            s.endurance = null;
            if (e.raiders == null) join(p, Sect.CRIMSON_MOON);
            else if (s.own != null) OwnSects.raidOver(p, true);
            else {
                say(p, "raid_won");
                addContribution(p, 120);
                s.addReputation(s.sect == null ? Sect.AZURE_CLOUD : s.sect, 10);
                CultivationLogic.addInsight(p, 10);
            }
            return;
        }
        if (e.raiders != null) {
            e.enemies = raiders(p, e);
            nextWave(p, e);
            return;
        }
        int realm = CultivationLogic.get(p).realm().ordinal();
        List<UUID> enemies = new ArrayList<>();
        for (int i = 0; i < 2 + (e.wave == 1 ? 1 : 0) - (e.wave == 2 ? 1 : 0); i++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2;
            BlockPos pos = p.blockPosition().offset((int) (Math.cos(a) * 7), 1, (int) (Math.sin(a) * 7));
            Mob mob = e.wave < 2 && realm == 0 ? spawn(EntityType.ZOMBIE, level, pos, null)
                    : spawn(EndlessHeavens.ROGUE_CULTIVATOR.get(), level, pos, Realm.byIndex(e.wave < 2 ? realm - 1 : realm));
            if (mob == null) continue;
            if (!(mob instanceof RogueCultivator)) { // no burning in daylight
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                mob.setDropChance(EquipmentSlot.HEAD, 0);
            }
            mob.setTarget(p);
            enemies.add(mob.getUUID());
        }
        e.enemies = enemies;
        nextWave(p, e);
    }

    /** The player fled or fell. */
    private static void endRaid(ServerPlayer p, Standing s, Standing.Endurance e) {
        s.endurance = null;
        for (UUID id : e.enemies) if (p.serverLevel().getEntity(id) instanceof SectMember raider) raider.endDuel();
        if (e.raiders != null && s.own != null) OwnSects.raidOver(p, false);
        else say(p, "trial_failed");
    }

    private static void nextWave(ServerPlayer p, Standing.Endurance e) {
        e.wave++;
        e.wait = 3;
        p.displayClientMessage(Component.translatable("message.endlessheavens.wave", e.wave, 3).withStyle(ChatFormatting.RED), true);
    }

    // --- Duels ---

    public static void startDuel(ServerPlayer p, SectMember host, Standing.Stake stake, int round) {
        ServerLevel level = p.serverLevel();
        SectMember rival = EndlessHeavens.SECT_MEMBER.get().create(level);
        if (rival == null) return;
        rival.setup(host.getSect(), stake == Standing.Stake.SEAT ? SectMember.Role.MASTER : SectMember.Role.DISCIPLE);
        BlockPos pos = openSpot(level, p.blockPosition(), 4, p.getRandom());
        rival.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p.getYRot() + 180, 0);
        rival.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        int realm = CultivationLogic.get(p).realm().ordinal();
        rival.setRealm(Realm.byIndex(stake == Standing.Stake.TOURNAMENT ? realm - 1 + Math.min(round, 1) : realm));
        if (stake == Standing.Stake.SEAT) {
            rival.setCustomName(host.getName());
            rival.setRealm(Realm.byIndex(Math.max(realm, Rank.LEADER.realm(host.getSect()).ordinal())));
        }
        if (stake == Standing.Stake.PROVE) { // the best the sect has to offer
            rival.setCustomName(Component.translatable("role.endlessheavens.best_disciple", rival.getName()));
            var health = rival.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
            health.setBaseValue(health.getBaseValue() * 1.4);
            rival.setHealth(rival.getMaxHealth());
        }
        rival.setHome(pos);
        level.addFreshEntity(rival);
        rival.startDuel(p);
        get(p).duel = new Standing.Duel(rival.getUUID(), host.getSect(), stake, round);
        say(p, "duel_start", rival.getName());
        level.playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1F, 1.2F);
    }

    private static void finishDuel(ServerPlayer p, SectMember rival, boolean won) {
        Standing s = get(p);
        Standing.Duel duel = s.duel;
        s.duel = null;
        rival.endDuel();
        if (duel == null) return;
        say(p, won ? "duel_won" : "duel_lost", rival.getName());
        CultivationLogic.addBody(p, 4);
        CultivationLogic.addInsight(p, won ? 4 : 2);
        if (!won) {
            p.setHealth(Math.max(p.getHealth(), p.getMaxHealth() * 0.4F));
            if (duel.stake() == Standing.Stake.TOURNAMENT && duel.round() > 0) addContribution(p, 25 * duel.round());
            return;
        }
        switch (duel.stake()) {
            case TRIAL -> join(p, duel.sect());
            case PROVE -> {
                if (CultivationLogic.get(p).discover(RootTest.PROVED)) CultivationLogic.addInsight(p, 20);
                say(p, "proved");
                if (s.sect == null) join(p, duel.sect());
            }
            case PROMOTION -> promote(p);
            case SEAT -> { if (s.sect == duel.sect() && s.rank == Rank.ELDER) takeSeat(p); }
            case SPAR -> { }
            case TOURNAMENT -> {
                if (duel.round() + 1 < TOURNAMENT_ROUNDS) {
                    p.heal(p.getMaxHealth() * 0.6F);
                    say(p, "tournament_next", duel.round() + 2, TOURNAMENT_ROUNDS);
                    startDuel(p, rival, Standing.Stake.TOURNAMENT, duel.round() + 1);
                } else {
                    winTournament(p, duel.sect());
                }
            }
        }
    }

    private static void winTournament(ServerPlayer p, Sect sect) {
        addContribution(p, 120);
        CultivationLogic.addInsight(p, 15);
        give(p, new ItemStack(ModItems.SPIRIT_STONE.get(), 8));
        Cultivation c = CultivationLogic.get(p);
        List<Technique> unknown = new ArrayList<>();
        for (Sect.Lesson l : sect.library) if (l.technique() != null && !c.knows(l.technique()) && c.realm().ordinal() >= l.technique().realm().ordinal()) unknown.add(l.technique());
        if (!unknown.isEmpty()) give(p, ModItems.scroll(unknown.get(p.getRandom().nextInt(unknown.size()))));
        p.server.getPlayerList().broadcastSystemMessage(Component.translatable("message.endlessheavens.tournament_won", p.getDisplayName(), sect.displayName()).withStyle(ChatFormatting.GOLD), false);
    }

    // --- Events ---

    @SubscribeEvent
    static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        Entity attacker = event.getSource().getEntity();
        // Duels stop before anyone dies.
        if (victim instanceof SectMember rival && attacker instanceof ServerPlayer p && rival.isDuelling(p)
                && rival.getHealth() - event.getNewDamage() <= rival.getMaxHealth() * 0.2F) {
            event.setNewDamage(0);
            finishDuel(p, rival, true);
        } else if (victim instanceof ServerPlayer p && attacker instanceof SectMember rival && rival.isDuelling(p)
                && p.getHealth() - event.getNewDamage() <= p.getMaxHealth() * 0.2F) {
            event.setNewDamage(0);
            finishDuel(p, rival, false);
        }
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof ServerPlayer p) {
            Standing s = get(p);
            if (s.endurance != null) endRaid(p, s, s.endurance);
            else if (s.duel != null) say(p, "trial_failed");
            if (s.duel != null && p.serverLevel().getEntity(s.duel.opponent()) instanceof SectMember rival) rival.endDuel();
            s.endurance = null;
            s.duel = null;
        } else if (event.getSource().getEntity() instanceof ServerPlayer killer) {
            countKill(killer, victim);
            if (victim instanceof RogueCultivator && killer.getRandom().nextInt(3) == 0) get(killer).addReputation(Sect.AZURE_CLOUD, 1);
        }
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0 || !p.isAlive()) return;
        Standing s = get(p);
        if (!s.hasLetter && CultivationLogic.get(p).level() >= 1) {
            s.hasLetter = true;
            give(p, new ItemStack(ModItems.SECT_LETTER.get()));
            say(p, "letter");
            changed(p);
        }
        if (s.rank == Rank.LEADER && s.sect != null && !SectSeats.holds(p.server, s.sect, p.getUUID())) {
            say(p, "seat_lost", s.sect.displayName(), String.valueOf(SectSeats.leader(p.server, s.sect)));
            s.rank = Rank.ELDER;
            changed(p);
        }
        updateGathering(p);
        tickHunt(p, s);
        tickEndurance(p, s);
        if (s.duel != null && !(p.serverLevel().getEntity(s.duel.opponent()) instanceof SectMember rival && rival.isDuelling(p) && rival.distanceToSqr(p) < 40 * 40)) {
            if (p.serverLevel().getEntity(s.duel.opponent()) instanceof SectMember rival) rival.endDuel();
            s.duel = null;
            say(p, "trial_failed");
        }
        if (s.tracked != null && s.mission == null && p.blockPosition().atY(0).distSqr(s.tracked.atY(0)) < 30 * 30) {
            s.tracked = null; // arrived
            changed(p);
        }
    }

    public static void onMemberHurt(ServerPlayer p, SectMember member) {
        if (member.getTarget() == p && p.getRandom().nextInt(4) != 0) return; // a fair fight costs less
        get(p).addReputation(member.getSect(), -4);
        changed(p);
    }

    public static void onMemberKilled(ServerPlayer p, SectMember member) {
        Standing s = get(p);
        if (member.getRole() != SectMember.Role.DISCIPLE) countKill(p, member); // they do not die, but it counts
        s.addReputation(member.getSect(), -25);
        for (Sect other : Sect.values()) if (other.isEnemyOf(member.getSect())) s.addReputation(other, 8);
        if (s.sect == member.getSect()) {
            say(p, "expelled", s.sect.displayName());
            leave(p);
        } else if (s.sect != null && s.sect.isEnemyOf(member.getSect())) {
            addContribution(p, 10);
        }
        changed(p);
    }

    public static void replaceFallenDisciples(ServerLevel level, SectMember leader) {
        AABB area = leader.getBoundingBox().inflate(50, 30, 50);
        long disciples = level.getEntitiesOfClass(SectMember.class, area, m -> m.getSect() == leader.getSect() && m.getRole() == SectMember.Role.DISCIPLE).size();
        if (disciples >= DISCIPLES || leader.home() == null || leader.getRole() != SectMember.Role.ELDER) return;
        SectMember recruit = EndlessHeavens.SECT_MEMBER.get().create(level);
        recruit.setup(leader.getSect(), SectMember.Role.DISCIPLE);
        BlockPos pos = openSpot(level, leader.home(), 6, level.random);
        recruit.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        recruit.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        level.addFreshEntity(recruit);
    }

    // --- Helpers ---

    private static BlockPos ground(ServerLevel level, BlockPos pos) { return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos); }

    /** A free place to stand near here, or the place itself. */
    public static BlockPos openSpot(ServerLevel level, BlockPos near, int distance, RandomSource random) {
        for (int tries = 0; tries < 40; tries++) {
            double a = random.nextDouble() * Math.PI * 2;
            BlockPos flat = near.offset((int) Math.round(Math.cos(a) * distance), 0, (int) Math.round(Math.sin(a) * distance));
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos pos = flat.above(dy);
                if (level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)
                        && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) return pos;
            }
        }
        return near;
    }

    @Nullable
    private static <T extends Mob> T spawn(EntityType<T> type, ServerLevel level, BlockPos near, @Nullable Realm realm) {
        T mob = type.create(level);
        if (mob == null) return null;
        BlockPos pos = openSpot(level, near, 1, level.random);
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        if (realm != null && mob instanceof RogueCultivator r) r.setRealm(realm);
        level.addFreshEntity(mob);
        Qi.vanish(level, mob, 18);
        return mob;
    }
}
