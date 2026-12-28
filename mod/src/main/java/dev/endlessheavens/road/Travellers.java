package dev.endlessheavens.road;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.city.Hours;
import dev.endlessheavens.city.News;
import dev.endlessheavens.city.Ranking;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.craft.TalismanItem;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.sect.Shop;
import dev.endlessheavens.sect.Trading;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.story.StoryLogic;
import dev.endlessheavens.world.Settlement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** People on the way: where they come from, what they want, and what they have to say. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Travellers {
    /** Killing one of these is no good deed. */
    public static final String INNOCENT = "endlessheavens.innocent";
    private static final int MOST = 3, RIDDLES = 6;

    /** A friendly fight on the road. rank: the place of a great cultivator, or -1. */
    private record Duel(UUID player, String look, Component name, int stake, int master, BlockPos place, long until, Realm realm, Traveller.Kind kind, @Nullable BlockPos post, @Nullable Outcome then) {}
    /** What comes of a duel that was about something. */
    public interface Outcome { @Nullable Page after(ServerPlayer p, boolean won); }
    private static final Map<UUID, Duel> DUELS = new HashMap<>();

    private Travellers() {}

    private static void say(ServerPlayer p, ChatFormatting color, String key, Object... args) { p.sendSystemMessage(Component.translatable("message.endlessheavens." + key, args).withStyle(color)); }
    private static int stones(ServerPlayer p, float amount) { return Math.max(1, Math.round(amount * (1 + 0.5F * Realm.of(p).ordinal()))); }
    private static void insight(ServerPlayer p, float amount) { CultivationLogic.addInsight(p, amount + Realm.of(p).ordinal()); }

    // --- Who comes along ---

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 100 != 61 || !p.isAlive() || p.isSpectator()) return;
        ServerLevel level = p.serverLevel();
        DUELS.entrySet().removeIf(e -> {
            if (!e.getValue().player.equals(p.getUUID())) return false;
            boolean here = level.getEntity(e.getKey()) instanceof RogueCultivator r && r.isAlive() && r.distanceToSqr(p) < 50 * 50;
            if (here && level.getGameTime() < e.getValue().until) return false;
            if (level.getEntity(e.getKey()) instanceof RogueCultivator r) {
                Qi.vanish(level, r, 18);
                r.discard();
            }
            return true;
        });
        double often = Config.TRAVELLERS.get();
        if (often <= 0 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) || !level.dimensionType().hasSkyLight() || !level.dimensionType().natural() || !level.canSeeSky(p.blockPosition().above(2))) return;
        if (!inTheOpen(p)) return;
        boolean road = !Roads.near(level, p.blockPosition(), 40).isEmpty();
        if (road && Config.NEWS.get()) greet(p);
        if (level.random.nextDouble() * (road ? 6 : 16) > often) return;
        if (level.getEntitiesOfClass(Traveller.class, p.getBoundingBox().inflate(100), t -> !t.kind().isCaravan() && t.kind() != Traveller.Kind.KEEPER).size() >= MOST) return;
        arrive(p);
    }

    /** On some days one of the ten rests at a tea house. Everybody meets them only once a day. */
    private static void greet(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        for (Roads.Way w : Roads.near(level, p.blockPosition(), 40)) for (Roads.Stop s : w.stops()) {
            if (s.kind() != Roads.StopKind.TEAHOUSE || !w.whole || s.pos().distSqr(p.blockPosition()) > 64 * 64 || s.pos().distSqr(p.blockPosition()) < 18 * 18) continue;
            int who = Ranking.guest(p.server, s.pos().hashCode());
            long day = CityLogic.day(p);
            MET.removeIf(m -> m.day != day);
            if (who < 0 || !MET.add(new Met(p.getUUID(), who, day))) continue;
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(w.at(s.at()).lerp(Vec3.atCenterOf(s.pos()), 0.45)));
            if (!level.isPositionEntityTicking(at)) {
                MET.remove(new Met(p.getUUID(), who, day));
                continue;
            }
            if (level.getEntitiesOfClass(Traveller.class, p.getBoundingBox().inflate(100), t -> t.kind() == Traveller.Kind.MASTER).isEmpty()) master(level, at, who);
        }
    }
    private record Met(UUID player, int master, long day) {}
    private static final java.util.Set<Met> MET = new java.util.HashSet<>();

    /** Neither in a town nor right in front of one. */
    private static boolean inTheOpen(ServerPlayer p) {
        if (CityLogic.here(p) != Spot.NOWHERE) return false;
        ServerLevel level = p.serverLevel();
        return Settlement.at(level, level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, p.blockPosition())) == null;
    }

    /** Somebody comes into sight. Null if there was no good place. */
    @Nullable
    public static Traveller arrive(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        RandomSource r = level.random;
        List<Roads.Way> ways = Roads.near(level, p.blockPosition(), 48).stream().filter(w -> w.whole).toList();
        for (int i = 0; i < 12; i++) {
            Roads.Way way = ways.isEmpty() ? null : ways.get(r.nextInt(ways.size()));
            BlockPos at;
            int point = 0;
            if (way != null) {
                int near = way.nearest(p.getX(), p.getZ());
                point = near + (r.nextBoolean() ? 1 : -1) * (13 + r.nextInt(8));
                if (point < 6 || point > way.size() - 7) continue;
                at = BlockPos.containing(way.at(point)).above();
            } else {
                double a = r.nextDouble() * Math.PI * 2, far = 38 + r.nextInt(22);
                at = p.blockPosition().offset((int) (Math.cos(a) * far), 0, (int) (Math.sin(a) * far));
            }
            if (!level.isLoaded(at)) continue;
            at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
            if (Math.abs(at.getY() - p.getY()) > 24 || !level.getFluidState(at.below()).isEmpty() || !level.isPositionEntityTicking(at)) continue;
            Vec3 there = Vec3.atBottomCenterOf(at);
            boolean seen = false;
            for (ServerPlayer o : level.players()) seen |= o.getLookAngle().dot(there.subtract(o.position()).normalize()) > 0.5 && o.distanceToSqr(there) < 90 * 90 && i < 8;
            if (seen) continue;
            if (r.nextInt(7) == 0 && Hours.isDark(level)) { // somebody who is only looking for trouble
                rogue(level, "", null, null, false, Realm.inTheWild(level, at), at);
                return null;
            }
            Traveller t = create(level, at, r.nextInt(100), Realm.inTheWild(level, at));
            if (way != null) t.follow(way, point, point > way.nearest(p.getX(), p.getZ()) ? -1 : 1);
            t.head(p.position().subtract(there).yRot((r.nextFloat() - 0.5F) * 0.5F));
            if (Hours.time(level) > 14500 && Hours.time(level) < 21500 && r.nextInt(3) != 0) t.camp();
            return t;
        }
        return null;
    }

    /** dice: 0 to 99, who it is. */
    public static Traveller create(ServerLevel level, BlockPos at, int dice, Realm realm) {
        RandomSource r = level.random;
        Traveller t = EndlessHeavens.TRAVELLER.get().create(level);
        t.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360, 0);
        t.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        t.setRealm(realm);
        if (dice < 26) t.set(Traveller.Kind.WANDERER, Traveller.Temper.FRIENDLY, pick(r, "stranger", "family_clan_woman", "disciple_2", "disciple_woman_3", "family_scribe"), null);
        else if (dice < 40) t.set(Traveller.Kind.WANDERER, Traveller.Temper.PROUD, pick(r, "challenger", "young_master", "family_heir", "disciple_woman_1"), null);
        else if (dice < 52) t.set(Traveller.Kind.WANDERER, Traveller.Temper.GREEDY, pick(r, "rogue_cultivator", "family_beggar", "bandit_chief"), null);
        else if (dice < 68) t.set(Traveller.Kind.TRADER, Traveller.Temper.FRIENDLY, pick(r, "pedlar", "family_merchant"), null);
        else if (dice < 80) t.set(Traveller.Kind.MONK, Traveller.Temper.FRIENDLY, "monk", null);
        else if (dice < 90) t.set(Traveller.Kind.HEALER, Traveller.Temper.FRIENDLY, pick(r, "healer_woman", "family_healer_woman"), null);
        else t.set(Traveller.Kind.HERMIT, Traveller.Temper.FRIENDLY, pick(r, "elder", "fortune_teller_woman"), null);
        if (t.kind() == Traveller.Kind.WANDERER) t.hold(EquipmentSlot.MAINHAND, new ItemStack(ModItems.IRON_JIAN.get()));
        else if (t.kind() == Traveller.Kind.HERMIT || t.kind() == Traveller.Kind.MONK) t.hold(EquipmentSlot.MAINHAND, new ItemStack(Items.BAMBOO));
        level.addFreshEntity(t);
        return t;
    }
    private static String pick(RandomSource r, String... all) { return all[r.nextInt(all.length)]; }

    // --- Those who want something ---

    /** Once a second for everybody on the way. Greedy ones choose somebody and name their price. */
    static void watch(Traveller t) {
        if (t.temper != Traveller.Temper.GREEDY || t.kind() != Traveller.Kind.WANDERER) return;
        ServerLevel level = (ServerLevel) t.level();
        if (t.mark == null) {
            if (t.resting() != dev.endlessheavens.entity.CultivatorMob.Rest.NONE || !t.served.isEmpty()) return;
            if (!(level.getNearestPlayer(t, 11) instanceof ServerPlayer p) || p.isCreative() || p.isSpectator() || !t.hasLineOfSight(p) || StoryLogic.isBusy(p) || Purse.count(p) < 4) return;
            t.mark = p;
            t.patience = level.getGameTime() + 500;
            t.getNavigation().moveTo(p, 1);
            say(p, ChatFormatting.RED, "toll", t.getDisplayName(), toll(p));
            level.playSound(null, t.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.HOSTILE, 1, 0.8F);
            return;
        }
        ServerPlayer p = t.mark;
        if (p.isRemoved() || p.level() != level || !p.isAlive() || p.distanceToSqr(t) > 40 * 40) {
            t.mark = null;
            t.served.add(p.getUUID());
            return;
        }
        t.getLookControl().setLookAt(p);
        if (p.distanceToSqr(t) > 9) t.getNavigation().moveTo(p, 1);
        if (level.getGameTime() > t.patience) fight(p, t, false);
    }
    private static int toll(ServerPlayer p) { return Mth.clamp(Purse.count(p) / 6, 4, 80); }

    // --- Talking ---

    public static void talk(ServerPlayer p, Traveller t) {
        Page page = switch (t.kind()) {
            case LEADER, GUARD -> dev.endlessheavens.city.Caravans.talk(p, t);
            case MASTER -> master(p, t);
            case KEEPER -> dev.endlessheavens.wild.Veins.talk(p, t);
            default -> page(p, t);
        };
        Dialogue.open(p, t, t.getDisplayName(), page);
    }

    private static boolean once(ServerPlayer p, Traveller t) { return !t.served.contains(p.getUUID()); }

    private static Page page(ServerPlayer p, Traveller t) {
        CultivationLogic.get(p).discover("traveller");
        int line = Math.floorMod(t.getUUID().hashCode(), 4);
        boolean camp = t.resting() == dev.endlessheavens.entity.CultivatorMob.Rest.CAMP;
        if (t.kind() == Traveller.Kind.WANDERER && t.temper == Traveller.Temper.GREEDY && once(p, t) && Purse.count(p) >= 4) return greedy(p, t);
        String who = t.kind() == Traveller.Kind.WANDERER ? t.temper == Traveller.Temper.PROUD ? "proud" : "friendly" : t.kind().name().toLowerCase(java.util.Locale.ROOT);
        Page page = Page.of(camp && t.temper == Traveller.Temper.FRIENDLY ? "road.camp." + line % 3 : "road." + who + "." + line % 3);
        if (camp && t.temper == Traveller.Temper.FRIENDLY && once(p, t)) page.option("option.sit_down", q -> {
            if (!once(q, t)) return null;
            t.served.add(q.getUUID());
            insight(q, 6);
            CultivationLogic.get(q).discover("fireside");
            q.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 0.8F);
            return Page.of("road.fire." + q.getRandom().nextInt(6)).leave();
        });
        switch (t.kind()) {
            case TRADER -> page.option("option.look_at_goods", q -> {
                Shop.open(q, new Shop.Counter(t, t.getDisplayName(), Component.translatable("dialogue.endlessheavens.road.trader.shop"), Shop.Currency.STONES, x -> goods(x, t), null, null));
                return null;
            });
            case MONK -> page.option(Component.translatable("dialogue.endlessheavens.option.alms", 3), once(p, t) && Purse.count(p) >= 3, q -> {
                if (!once(q, t) || !Purse.take(q, 3)) return null;
                t.served.add(q.getUUID());
                var c = CultivationLogic.get(q);
                c.setDeviation(Math.max(0, c.deviation() - 15));
                c.saga.addRenown(1);
                dev.endlessheavens.heart.Hearts.deed(q);
                insight(q, 2);
                return Page.of("road.monk.thanks").leave();
            });
            case HEALER -> page.option(Component.translatable("dialogue.endlessheavens.option.heal", stones(p, 4)), p.getHealth() < p.getMaxHealth() && Purse.count(p) >= stones(p, 4), q -> {
                if (!Purse.take(q, stones(q, 4))) return null;
                q.heal(q.getMaxHealth());
                q.removeEffect(MobEffects.POISON);
                q.removeEffect(MobEffects.WITHER);
                q.removeEffect(MobEffects.WEAKNESS);
                q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200));
                Qi.send(q.serverLevel(), Qi.of(Qi.Look.MOTE, Qi.JADE, 0.8F, 30), q.getX(), q.getY() + 1, q.getZ(), 24, 0.4, 0.7, 0.4, 0.02);
                return Page.of("road.healer.done").leave();
            });
            case HERMIT -> { if (once(p, t)) page.option("option.riddle", q -> riddle(q, t)); }
            default -> {
                if (once(p, t)) page.option(t.temper == Traveller.Temper.PROUD ? "option.duel_proud" : "option.duel_friendly", q -> once(q, t) ? duel(q, t, t.temper == Traveller.Temper.PROUD ? stones(q, 8) : 0) : null);
                if (t.temper == Traveller.Temper.FRIENDLY && once(p, t) && t.way() != null && (t.getUUID().hashCode() >> 4) % 2 == 0) page.option("option.help_way", q -> lost(q, t));
            }
        }
        if (t.temper != Traveller.Temper.PROUD) {
            page.option("option.where", q -> where(q).option("option.back", x -> page(x, t)).leave());
            page.option("option.rumour", q -> rumour(q).option("option.back", x -> page(x, t)).leave());
        }
        return page.leave();
    }

    private static Page rumour(ServerPlayer p) {
        Component heard = News.rumour(p);
        return heard == null ? Page.of("road.no_news") : Page.of("road.news", heard);
    }

    /** Where this road leads, or where there is one. */
    private static Page where(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        List<Roads.Way> ways = Roads.near(level, p.blockPosition(), 400);
        Roads.Way w = null;
        for (Roads.Way o : ways) if (o.whole && (w == null || o.distance(p.getX(), p.getZ()) < w.distance(p.getX(), p.getZ()))) w = o;
        if (w == null) return Page.of("road.wild");
        int i = w.nearest(p.getX(), p.getZ());
        Vec3 to = w.at(i).subtract(p.position());
        if (to.horizontalDistance() < 20) return Page.of("road.this", compass(w, i, -1), w.a.town().name(), compass(w, i, 1), w.b.town().name());
        return Page.of("road.there", MilestoneBlock.compass(to), Math.max(10, Math.round((float) to.horizontalDistance() / 10) * 10), w.a.town().name(), w.b.town().name());
    }
    private static Component compass(Roads.Way w, int i, int step) {
        Vec3 way = w.at(i + 14 * step).subtract(w.at(i));
        return MilestoneBlock.compass(way.horizontalDistanceSqr() < 1 ? Vec3.atCenterOf((step > 0 ? w.b : w.a).centre()).subtract(w.at(i)) : way);
    }

    /** Somebody has lost their way. Whoever reads milestones can help. */
    private static Page lost(ServerPlayer p, Traveller t) {
        Roads.Way w = t.way();
        if (w == null) return null;
        boolean first = p.getRandom().nextBoolean();
        int i = w.nearest(t.getX(), t.getZ());
        Vec3 right = Vec3.atCenterOf((first ? w.a : w.b).centre()).subtract(t.position()).multiply(1, 0, 1);
        Page page = Page.of("road.lost", (first ? w.a : w.b).town().name());
        List<Integer> turns = new ArrayList<>(List.of(0, 2, 3));
        java.util.Collections.shuffle(turns, new java.util.Random(p.getRandom().nextLong()));
        for (int k : turns) {
            boolean good = k == 0;
            page.option(MilestoneBlock.compass(right.yRot((float) (k * Math.PI / 2 + (k == 2 ? 0 : 0)))), true, q -> {
                if (!once(q, t)) return null;
                t.served.add(q.getUUID());
                if (!good) return Page.of("road.lost.wrong").leave();
                t.follow(w, i, first ? -1 : 1);
                CultivationLogic.get(q).saga.addRenown(1);
                dev.endlessheavens.heart.Hearts.deed(q);
                insight(q, 3);
                int thanks = stones(q, 3);
                Purse.give(q, thanks);
                return Page.of("road.lost.right", thanks).leave();
            });
        }
        return page;
    }

    private static Page riddle(ServerPlayer p, Traveller t) {
        int n = Math.floorMod(t.getUUID().hashCode() >> 5, RIDDLES);
        Page page = Page.of("riddle." + n);
        List<Integer> answers = new ArrayList<>(List.of(0, 1, 2));
        java.util.Collections.shuffle(answers, new java.util.Random(t.getUUID().hashCode()));
        for (int a : answers) page.option("riddle." + n + "." + a, q -> {
            if (!once(q, t)) return null;
            t.served.add(q.getUUID());
            if (a != 0) return Page.of("riddle.wrong").leave();
            insight(q, 8);
            q.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1, 1);
            if (q.getRandom().nextInt(3) == 0) SectLogic.give(q, Pill.CLEAR_MIND.stack(Quality.FINE, 1));
            return Page.of("riddle.right").leave();
        });
        return page;
    }

    /** What a pedlar carries: little, but of the kind that no shop has on every day. */
    private static List<Shop.Ware> goods(ServerPlayer p, Traveller t) {
        RandomSource r = RandomSource.create(t.getUUID().getLeastSignificantBits());
        float dear = 1 + 0.15F * r.nextFloat();
        List<Shop.Ware> all = new ArrayList<>();
        all.add(Shop.ware(new ItemStack(ModBlocks.HERBS.get(r.nextInt(ModBlocks.HERBS.size())).get(), 6), 3, 4));
        all.add(Shop.ware(new ItemStack(ModItems.MOONCAKE.get(), 2), 1, 8));
        all.add(Shop.ware(new ItemStack(ModItems.SKY_LANTERN.get(), 2), 2, 6));
        all.add(Shop.ware(Quality.FINE.on(new ItemStack(ModItems.TALISMANS.get(TalismanItem.Kind.values()[r.nextInt(TalismanItem.Kind.values().length)]).get(), 2)), Math.round(7 * dear), 2));
        all.add(Shop.ware(Pill.values()[r.nextInt(4)].stack(Quality.FINE, 1), Math.round(8 * dear), 2));
        var rare = Trading.treasure(r, r.nextInt(4) == 0 ? 1 : 0, null);
        all.add(Shop.ware(rare.item(), Math.max(1, Math.round(rare.price() * 0.8F)), 1));
        // What was bought is gone
        List<Shop.Ware> left = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            int n = i, sold = t.sold[i];
            Shop.Ware w = all.get(i);
            left.add(new Shop.Ware(w.item(), w.price(), Math.max(0, w.most() - sold), w.note(), (q, count) -> {
                t.sold[n] += count;
                w.action().accept(q, count);
            }));
        }
        return left;
    }

    private static Page greedy(ServerPlayer p, Traveller t) {
        int toll = toll(p);
        return Page.of("road.greedy", toll).option(Component.translatable("dialogue.endlessheavens.option.pay_toll", toll), Purse.count(p) >= toll, q -> {
            if (!Purse.take(q, toll)) return null;
            t.served.add(q.getUUID());
            t.mark = null;
            return Page.of("road.greedy.paid").leave();
        }).option("option.scare", q -> {
            if (Realm.of(q).ordinal() > t.getRealm().ordinal() || q.getRandom().nextInt(100) < 15 + CultivationLogic.get(q).saga.renown / 2) {
                t.served.add(q.getUUID());
                t.mark = null;
                t.head(t.position().subtract(q.position()));
                return Page.of("road.greedy.scared").leave();
            }
            q.server.tell(new TickTask(q.server.getTickCount(), () -> fight(q, t, false)));
            return Page.of("road.greedy.laughs").leave();
        }).option("option.fight_it_out", q -> {
            q.server.tell(new TickTask(q.server.getTickCount(), () -> fight(q, t, false)));
            return null;
        });
    }

    // --- Fighting ---

    private static RogueCultivator rogue(ServerLevel level, String look, @Nullable Component name, @Nullable UUID rival, boolean yields, Realm realm, BlockPos at) {
        RogueCultivator foe = EndlessHeavens.ROGUE_CULTIVATOR.get().create(level);
        foe.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        foe.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        foe.setRealm(realm);
        foe.play(look, name, rival, yields);
        level.addFreshEntity(foe);
        return foe;
    }

    /** No more talking. innocent: the player began it. */
    static void fight(ServerPlayer p, Traveller t, boolean innocent) {
        if (t.isRemoved() || t.kind() == Traveller.Kind.MASTER && dev.endlessheavens.heart.Masters.struck(p, t)) return;
        ServerLevel level = p.serverLevel();
        boolean greedy = t.temper == Traveller.Temper.GREEDY;
        float health = t.getHealth() / t.getMaxHealth();
        RogueCultivator foe = rogue(level, t.skin(), t.getCustomName(), greedy ? null : p.getUUID(), false, t.getRealm(), t.blockPosition());
        foe.moveTo(t.getX(), t.getY(), t.getZ(), t.getYRot(), 0);
        foe.setHealth(Math.max(1, foe.getMaxHealth() * health));
        foe.setItemSlot(EquipmentSlot.MAINHAND, t.getMainHandItem().copy());
        foe.setDropChance(EquipmentSlot.MAINHAND, 0);
        foe.addTag(StoryLogic.TAG);
        t.discard();
        foe.setTarget(p);
        if (!innocent || greedy) return;
        foe.addTag(INNOCENT);
        CultivationLogic.get(p).saga.addRenown(-4);
        CultivationLogic.get(p).markChanged();
        say(p, ChatFormatting.RED, "struck_traveller");
    }

    /** To the point where one of the two has had enough. stake: spirit stones. */
    @Nullable
    static Page duel(ServerPlayer p, Traveller t, int stake) { return duel(p, t, stake, null); }
    public static boolean isInDuel(ServerPlayer p) { return DUELS.values().stream().anyMatch(d -> d.player.equals(p.getUUID())); }
    @Nullable
    public static Page duel(ServerPlayer p, Traveller t, int stake, @Nullable Outcome then) {
        if (StoryLogic.isBusy(p) || isInDuel(p)) return Page.of("road.duel.busy").leave();
        ServerLevel level = p.serverLevel();
        RogueCultivator foe = rogue(level, t.skin(), t.getCustomName(), p.getUUID(), true, t.getRealm(), t.blockPosition());
        foe.setItemSlot(EquipmentSlot.MAINHAND, t.getMainHandItem().copy());
        foe.setDropChance(EquipmentSlot.MAINHAND, 0);
        foe.addTag(StoryLogic.TAG);
        foe.setPersistenceRequired();
        DUELS.put(foe.getUUID(), new Duel(p.getUUID(), t.skin(), t.getCustomName(), stake, t.kind() == Traveller.Kind.MASTER ? t.number : -1, t.blockPosition(), level.getGameTime() + 4800, t.getRealm(), t.kind(), t.post, then));
        t.discard();
        foe.setTarget(p);
        level.playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1F, 1.3F);
        return null;
    }

    @SubscribeEvent
    static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        var attacker = event.getSource().getEntity();
        ServerPlayer p = victim instanceof ServerPlayer v ? v : attacker instanceof ServerPlayer h ? h : null;
        RogueCultivator foe = victim instanceof RogueCultivator v ? v : attacker instanceof RogueCultivator h ? h : null;
        if (p == null || foe == null) return;
        Duel d = DUELS.get(foe.getUUID());
        if (d == null || !d.player.equals(p.getUUID()) || victim.getHealth() - event.getNewDamage() > victim.getMaxHealth() * 0.2F) return;
        event.setNewDamage(0);
        if (victim == p) p.setHealth(Math.max(p.getHealth(), p.getMaxHealth() * 0.4F));
        boolean won = victim != p;
        p.server.tell(new TickTask(p.server.getTickCount(), () -> { if (DUELS.remove(foe.getUUID(), d)) end(p, foe, d, won); }));
    }

    private static void end(ServerPlayer p, RogueCultivator foe, Duel d, boolean won) {
        ServerLevel level = p.serverLevel();
        Traveller t = EndlessHeavens.TRAVELLER.get().create(level);
        t.moveTo(foe.getX(), foe.getY(), foe.getZ(), foe.getYRot(), 0);
        t.setRealm(d.realm);
        t.set(d.then != null ? d.kind : d.master >= 0 ? Traveller.Kind.MASTER : Traveller.Kind.WANDERER, d.stake > 0 ? Traveller.Temper.PROUD : Traveller.Temper.FRIENDLY, d.look, d.name);
        t.hold(EquipmentSlot.MAINHAND, foe.getMainHandItem().copy());
        t.number = d.master;
        t.post = d.then != null && won ? null : d.post; // whoever loses their vein walks away
        t.served.add(p.getUUID());
        foe.discard();
        level.addFreshEntity(t);
        t.listen(p);
        p.playNotifySound(won ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.7F, 1);
        var c = CultivationLogic.get(p);
        insight(p, won ? 6 : 3); // one learns from both
        String kind = d.master >= 0 ? "master" : d.stake > 0 ? "proud" : "friendly";
        int paid = d.stake;
        if (won) {
            if (d.then == null || d.master < 0) c.saga.addRenown(d.master >= 0 ? 6 : 1);
            c.discover("road_duel");
            if (paid > 0) Purse.give(p, paid);
            if (d.master >= 0 && d.then == null) Ranking.beaten(p, d.master);
        } else if (paid > 0) {
            paid = Math.min(paid, Purse.count(p));
            if (paid > 0) Purse.take(p, paid);
        }
        c.markChanged();
        if (d.master >= 0) dev.endlessheavens.heart.Masters.returned(p, t);
        if (d.then != null) {
            Page page = d.then.after(p, won);
            if (page != null) Dialogue.open(p, t, t.getDisplayName(), page);
            return;
        }
        Dialogue.open(p, t, t.getDisplayName(), Page.of("road.duel." + kind + (won ? ".won" : ".lost"), paid).leave());
    }

    // --- The great ones ---

    /** One of the ten, who happens to be here. */
    public static Traveller master(ServerLevel level, BlockPos at, int who) {
        Traveller t = EndlessHeavens.TRAVELLER.get().create(level);
        t.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        t.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        t.setRealm(Ranking.realm(level.getServer(), who));
        t.set(Traveller.Kind.MASTER, Traveller.Temper.FRIENDLY, Ranking.look(who), Ranking.name(who));
        t.number = who;
        t.hold(EquipmentSlot.MAINHAND, new ItemStack(ModItems.IRON_JIAN.get()));
        level.addFreshEntity(t);
        return t;
    }

    private static Page master(ServerPlayer p, Traveller t) {
        CultivationLogic.get(p).discover("met_master");
        Page own = dev.endlessheavens.heart.Masters.page(p, t);
        if (own != null) return own;
        int place = Ranking.place(p.server, t.number);
        Page page = Page.of("master." + t.number % 4, place < 0 ? 10 : place + 1);
        if (once(p, t)) {
            page.option("option.ask_advice", q -> {
                if (!once(q, t)) return null;
                t.served.add(q.getUUID());
                insight(q, 10);
                return Page.of("master.advice." + q.getRandom().nextInt(4)).leave();
            });
            page.option("option.challenge_master", q -> once(q, t) ? duel(q, t, 0) : null);
            dev.endlessheavens.heart.Masters.options(p, t, page);
        }
        return page.leave();
    }
}
