package dev.endlessheavens.story;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.city.CityLife;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.city.Festivals;
import dev.endlessheavens.clan.Clan;
import dev.endlessheavens.clan.ClanMember;
import dev.endlessheavens.craft.Cost;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.sect.Trading;
import dev.endlessheavens.story.Saga.Power;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.world.Settlement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Tells the story: decides when something happens, brings in whoever is needed, and remembers the outcome. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class StoryLogic {
    /** Everybody who is only here because of the story. They are not kept when the world is saved. */
    public static final String TAG = "endlessheavens.story";
    /** Those who attack a city, so that its guards defend it. */
    public static final String RAIDER = "endlessheavens.raider";
    private static final int PATIENCE = 200, RECENT = 7, FIGHT_TIME = 300;

    private StoryLogic() {}

    public static long now(ServerPlayer p) { return p.server.overworld().getGameTime(); }
    private static Saga saga(ServerPlayer p) { return CultivationLogic.get(p).saga; }
    private static int day(ServerPlayer p) { return (int) ((now(p) - saga(p).begun) / Act.DAY) + 1; }
    private static String world(ServerPlayer p) { return p.level().dimension().location().toString(); }

    public static Spot spot(ServerPlayer p) {
        Spot pretended = CityLogic.PRETEND.get(p);
        if (pretended != null) return pretended;
        Settlement here = Settlement.at(p.serverLevel(), p.blockPosition());
        return here == null ? Spot.NOWHERE : Spot.of(here, world(p), p.getBlockY());
    }

    /** Some scenes also speak of whoever lost an auction to the player, and of what it was about. */
    private static MutableComponent text(String key, ServerPlayer p, Spot spot, @Nullable Clan clan) {
        if (clan != null) return affair(key, p.getDisplayName(), spot.displayName(), clan);
        CityLife.Grudge g = CultivationLogic.get(p).city.grudge;
        if (g == null) return Component.translatable(key, p.getDisplayName(), spot.displayName(), "", "");
        return Component.translatable(key, p.getDisplayName(), spot.displayName(), Trading.bidder(g.who()), ItemStack.parseOptional(p.registryAccess(), g.lot()).getHoverName());
    }

    /** 3 the heir, 4 the family, 5 the family it hates, 6 the heir of that one. */
    public static MutableComponent affair(String key, Component player, Component place, Clan clan) { return Component.translatable(key, player, place, clan.heir(), clan.displayName(), clan.rival().displayName(), clan.rival().heir()); }

    // --- Every second ---

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 7) tick(p);
    }

    public static void tick(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        if (!Config.STORY.get() || !p.isAlive() || p.isSpectator() || c.isUnborn()) return;
        Saga s = c.saga;
        long now = now(p);
        if (s.fate < 0) {
            s.fate = p.getRandom().nextInt(1 << 20);
            s.begun = now;
            s.nextMain = now + 1400;
            s.nextEvent = now + 4200;
            c.markChanged();
        }
        if (s.fight != null) {
            tickFight(p, s, s.fight);
            return;
        }
        if (!s.unfinished.isEmpty()) { // the game was closed: whoever runs away has lost
            String[] what = s.unfinished.split(":");
            s.coming.add(new Saga.Coming(what[0], what[1], now, s.unfinishedAt, s.unfinishedWith));
            s.unfinished = "";
        }
        tickTasks(p, s, now);
        if (s.fight != null) return;
        tickActor(p, s);
        boolean calm = s.actor == null && isCalm(p, c);
        for (Saga.Coming next : List.copyOf(s.coming)) {
            if (now < next.due() || s.fight != null) continue;
            Scene scene = Scenes.get(next.scene());
            if (scene == null) s.coming.remove(next);
            else if (!next.result().isEmpty()) {
                s.coming.remove(next);
                settle(new Act(p, scene, next.spot(), next.clan()), next.result());
            } else if (calm && s.actor == null) {
                Spot here = spot(p);
                if (here == Spot.NOWHERE) continue;
                s.coming.remove(next);
                Act a = new Act(p, scene, here, next.clan());
                if (scene.when.test(a)) stage(a);
            }
            c.markChanged();
        }
        Spot here = spot(p);
        if (here != Spot.NOWHERE) mourn(p, s, here);
        Scene main = nextMain(p, s);
        String goal = goal(p, s, main, here);
        if (!goal.equals(s.goal)) {
            s.goal = goal;
            c.markChanged();
        }
        if (!calm || s.actor != null || s.fight != null || here == Spot.NOWHERE) return;
        if (goal.equals("goal.wait") && now >= s.nextMain) stage(new Act(p, main, here));
        else if (now >= s.nextEvent) event(p, s, here);
    }

    private static boolean isCalm(ServerPlayer p, Cultivation c) {
        return !CultivationLogic.isMeditating(p) && !c.inTribulation() && c.standing.duel == null && c.standing.endurance == null && !p.isPassenger() && !Festivals.isBusy(p) && p.getHealth() > p.getMaxHealth() * 0.4F && !inDanger(p);
    }

    private static boolean inDanger(ServerPlayer p) { return p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 120; }

    // --- What happens next ---

    /** The next chapter whose conditions are met, or null at the end. */
    @Nullable
    static Scene nextMain(ServerPlayer p, Saga s) {
        for (Scene scene : Scenes.MAIN) if (!scene.called && !s.isDone(scene.id) && scene.when.test(new Act(p, scene, Spot.NOWHERE))) return scene;
        return null;
    }

    private static boolean isBusy(Saga s) {
        return s.tasks.stream().anyMatch(t -> isMain(t.scene)) || s.coming.stream().anyMatch(c -> isMain(c.scene()));
    }
    private static boolean isMain(String scene) { return Scenes.get(scene) != null && Scenes.get(scene).isMain(); }

    private static String goal(ServerPlayer p, Saga s, @Nullable Scene main, Spot here) {
        if (isBusy(s)) return s.tasks.stream().anyMatch(t -> isMain(t.scene)) ? "goal.task" : "goal.storm";
        if (main == null) return "goal.end";
        if (CultivationLogic.get(p).realm().ordinal() < main.realm.ordinal()) return "goal.realm." + main.realm.ordinal();
        return here == Spot.NOWHERE ? "goal.town" : "goal.wait";
    }

    /** Something happens in the street. */
    static boolean event(ServerPlayer p, Saga s, Spot here) {
        List<Scene> open = new ArrayList<>();
        int all = 0;
        for (Scene scene : Scenes.CITY) {
            if (scene.called || s.recent.contains(scene.id) || !scene.repeats && s.isDone(scene.id) || !scene.when.test(new Act(p, scene, here))) continue;
            open.add(scene);
            all += scene.weight;
        }
        s.nextEvent = now(p) + 2400;
        if (all == 0) return false;
        int n = p.getRandom().nextInt(all);
        for (Scene scene : open) if ((n -= scene.weight) < 0) {
            stage(new Act(p, scene, here));
            return true;
        }
        return false;
    }

    private static void remember(Saga s, Scene scene) {
        s.recent.remove(scene.id);
        s.recent.add(scene.id);
        while (s.recent.size() > RECENT) s.recent.removeFirst();
    }

    /** Asking around makes things happen sooner. */
    public static Page news(ServerPlayer p) {
        Saga s = saga(p);
        if (!Config.STORY.get() || s.fate < 0 || s.actor != null || s.fight != null || now(p) < s.nextEvent - 5000) {
            Component heard = dev.endlessheavens.city.News.rumour(p);
            return heard != null ? Page.of("road.news", heard).leave() : Page.of("news.none." + p.getRandom().nextInt(3)).leave();
        }
        s.nextEvent = now(p) + 60;
        return Page.of("news.some." + p.getRandom().nextInt(3)).leave();
    }

    // --- Actors ---

    /** Somebody comes, or it happens at once. */
    static void stage(Act a) {
        Saga s = a.saga;
        s.stage = a.spot;
        s.nextEvent = Math.max(s.nextEvent, now(a.p) + 2400);
        if (a.scene.sudden != null) {
            s.marks.add("done/" + a.scene.id);
            remember(s, a.scene);
            a.p.sendSystemMessage(text(a.scene.key("text"), a.p, a.spot, a.clan).withStyle(ChatFormatting.RED));
            a.scene.sudden.accept(a);
            CultivationLogic.get(a.p).markChanged();
            return;
        }
        ServerLevel level = a.p.serverLevel();
        Citizen actor = EndlessHeavens.CITIZEN.get().create(level);
        BlockPos pos = SectLogic.openSpot(level, a.p.blockPosition(), 11, a.p.getRandom());
        actor.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        actor.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        actor.play(a.scene.look(a.clan), a.scene.speaker(a.clan), a.p);
        actor.addTag(TAG);
        level.addFreshEntity(actor);
        s.actor = actor.getUUID();
        s.playing = a.scene;
        s.with = a.clan;
        s.patience = PATIENCE;
        a.p.sendSystemMessage(Component.translatable("saga.endlessheavens.approach", a.scene.speaker(a.clan).copy().withStyle(ChatFormatting.GOLD)).withStyle(ChatFormatting.GRAY));
        level.playSound(null, a.p.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.7F, 0.8F);
    }

    private static void tickActor(ServerPlayer p, Saga s) {
        if (s.actor == null) return;
        boolean here = p.serverLevel().getEntity(s.actor) instanceof Citizen a && a.isAlive() && a.distanceToSqr(p) < 70 * 70;
        if (here && s.patience-- > 0) return;
        Scene scene = s.playing;
        Clan clan = s.with;
        dismiss(p, s, true);
        if (scene == null) return;
        s.nextMain = Math.max(s.nextMain, now(p) + 1200);
        if (!scene.results.containsKey("ignored")) return; // they will try again
        settle(new Act(p, scene, s.stage, clan), "ignored");
    }

    private static void dismiss(ServerPlayer p, Saga s, boolean atOnce) {
        if (s.actor != null && p.serverLevel().getEntity(s.actor) instanceof Citizen a) {
            if (atOnce) {
                Qi.vanish(p.serverLevel(), a, 18);
                a.discard();
            } else a.leave();
        }
        s.actor = null;
        s.playing = null;
    }

    /** The player speaks to somebody who came because of the story. */
    @Nullable
    public static Page talk(ServerPlayer p, Citizen actor) {
        Saga s = saga(p);
        if (s.playing == null || !actor.getUUID().equals(s.actor)) return Page.of("actor.other").leave();
        s.patience = Math.max(s.patience, 60);
        return page(new Act(p, s.playing, s.stage, s.with));
    }

    /** A scene that begins inside another conversation. */
    public static Page open(ServerPlayer p, String scene) { return page(new Act(p, Scenes.get(scene), spot(p))); }
    public static Page open(ServerPlayer p, String scene, Clan clan) { return page(new Act(p, Scenes.get(scene), spot(p), clan)); }
    /** Nothing else is going on with this player. */
    /** In the middle of a scene or a duel. */
    public static boolean isBusy(ServerPlayer p) { return saga(p).fight != null || saga(p).actor != null; }
    public static boolean isFree(ServerPlayer p) { return saga(p).fate >= 0 && saga(p).fight == null && saga(p).actor == null; }
    /** Somebody of a family comes right now. */
    public static void visit(ServerPlayer p, String scene, Clan clan) { stage(new Act(p, Scenes.get(scene), spot(p), clan)); }
    public static boolean canOpen(ServerPlayer p, String scene) { return Config.STORY.get() && saga(p).fate >= 0 && saga(p).fight == null && !saga(p).recent.contains(scene); }

    private static Page page(Act a) {
        String variant = a.scene.variant == null ? "" : a.scene.variant.apply(a);
        Page page = new Page(text(a.scene.key("text") + (variant.isEmpty() ? "" : "." + variant), a.p, a.spot, a.clan));
        for (Scene.Choice choice : a.scene.choices) {
            if (!choice.shown().test(a)) continue;
            MutableComponent label = Component.translatable(a.scene.key("opt." + choice.id()));
            for (Scene.Need need : choice.needs()) label.append(" (").append(need.label()).append(")");
            page.option(label, choice.needs().stream().allMatch(n -> n.met().test(a)), p -> choose(a, choice));
        }
        return page;
    }

    @Nullable
    private static Page choose(Act a, Scene.Choice choice) {
        if (a.saga.fight != null) return null;
        if (!choice.needs().stream().allMatch(n -> n.met().test(a))) return page(a);
        Page page = resolve(a, choice.id());
        if (a.scene == a.saga.playing) dismiss(a.p, a.saga, false);
        return page;
    }

    // --- Results ---

    /** Carries out a result and returns what the player reads, or null if there is no time for reading. */
    @Nullable
    static Page resolve(Act a, String result) {
        Saga s = a.saga;
        s.marks.add("done/" + a.scene.id);
        remember(s, a.scene);
        long now = now(a.p);
        s.nextMain = Math.max(s.nextMain, now + 3000);
        s.nextEvent = Math.max(s.nextEvent, now + 6000 + a.p.getRandom().nextInt(6000));
        String last = result;
        a.instead = result;
        for (int i = 0; a.instead != null && i < 5; i++) {
            last = a.instead;
            a.instead = null;
            s.marks.add(a.scene.id + "." + last);
            var effect = a.scene.results.get(last);
            if (effect == null) EndlessHeavens.LOGGER.error("The story has no result {} in {}", last, a.scene.id);
            else effect.accept(a);
        }
        s.write(a.scene.key(last), a.spot, day(a.p), a.clan);
        CultivationLogic.get(a.p).markChanged();
        MutableComponent text = text(a.scene.key(last), a.p, a.spot, a.clan);
        if (s.fight == null) return new Page(text).leave();
        a.p.sendSystemMessage(text.withStyle(ChatFormatting.GOLD));
        return null;
    }

    /** Something that began earlier comes to an end, wherever the player is. */
    static void settle(Act a, String result) {
        Page page = resolve(a, result);
        if (page == null) return;
        if (inDanger(a.p)) {
            a.p.sendSystemMessage(text(a.saga.log.getLast().key(), a.p, a.spot, a.clan).withStyle(ChatFormatting.GOLD));
            return;
        }
        if (a.p.containerMenu != a.p.inventoryMenu) a.p.closeContainer();
        Dialogue.open(a.p, null, a.scene.speaker(a.clan), page);
    }

    // --- Tasks ---

    private static void tickTasks(ServerPlayer p, Saga s, long now) {
        for (Task t : List.copyOf(s.tasks)) {
            if (s.fight != null || !s.tasks.contains(t)) return;
            Scene scene = Scenes.get(t.scene);
            if (scene == null) {
                s.tasks.remove(t);
                continue;
            }
            int before = t.progress;
            if (t.kind == Task.Kind.GATHER) t.progress = Math.min(t.amount, p.getInventory().countItem(t.item()));
            else if (t.kind == Task.Kind.SECT) t.progress = SectLogic.get(p).sect != null || SectLogic.get(p).own != null ? 1 : 0;
            if (t.progress != before) CultivationLogic.get(p).markChanged();
            if (t.isDone() && (t.kind != Task.Kind.GATHER || t.spot.name().isEmpty() || t.spot.contains(p.blockPosition(), world(p), 0))) {
                s.tasks.remove(t);
                if (t.kind == Task.Kind.GATHER && !p.isCreative()) Cost.take(p, t.item(), t.amount);
                p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.2F);
                settle(new Act(p, scene, t.spot), t.done);
            } else if (t.deadline > 0 && now >= t.deadline) {
                s.tasks.remove(t);
                s.marks.remove("prepared");
                if (t.progress * 2 >= t.amount) s.marks.add("prepared"); // half the work was not for nothing
                dev.endlessheavens.heart.Hearts.broke(p);
                if (!t.failed.isEmpty()) settle(new Act(p, scene, t.spot), t.failed);
            } else {
                if (t.deadline > 0 && !t.warned && t.deadline - now < 6000) {
                    t.warned = true;
                    p.sendSystemMessage(Component.translatable("saga.endlessheavens.hurry", t.describe(), t.minutes(now)).withStyle(ChatFormatting.RED));
                }
                if (t.place != null && !t.isDone()) tickDen(p, t);
            }
        }
    }

    /** Close to the marked place, those the player is looking for come out. */
    private static void tickDen(ServerPlayer p, Task t) {
        double dx = p.getX() - t.place.getX(), dz = p.getZ() - t.place.getZ();
        if (dx * dx + dz * dz > 32 * 32 || !t.spot.name().isEmpty() && !t.spot.world().equals(world(p))) return;
        ServerLevel level = p.serverLevel();
        if (t.spawned.stream().anyMatch(id -> level.getEntity(id) instanceof LivingEntity e && e.isAlive())) return;
        List<UUID> spawned = new ArrayList<>();
        for (int i = 0; i < Math.min(t.amount - t.progress, 3); i++) {
            Mob foe = foe(level, t.kind, Realm.byIndex(Realm.of(p).ordinal() - (i == 0 ? 0 : 1)), SectLogic.openSpot(level, p.blockPosition(), 13, p.getRandom()));
            foe.setTarget(p);
            spawned.add(foe.getUUID());
        }
        t.spawned = spawned;
    }

    public static Mob foe(ServerLevel level, Task.Kind kind, Realm realm, BlockPos pos) {
        CultivatorMob foe;
        if (kind == Task.Kind.BEASTS) {
            var kinds = List.of(SpiritBeast.Kind.SPIRIT_FOX, SpiritBeast.Kind.IRONBACK_BOAR, SpiritBeast.Kind.IRONBACK_BOAR, SpiritBeast.Kind.MIST_TIGER);
            foe = EndlessHeavens.BEASTS.get(kinds.get(level.random.nextInt(kinds.size()))).get().create(level);
        } else foe = EndlessHeavens.ROGUE_CULTIVATOR.get().create(level);
        foe.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        foe.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        foe.setRealm(realm);
        if (foe instanceof RogueCultivator r) r.play(kind == Task.Kind.COURT ? "court_agent" : "", kind == Task.Kind.COURT ? Component.translatable("entity.endlessheavens.court_agent") : null, null, false);
        foe.addTag(TAG);
        foe.setPersistenceRequired();
        level.addFreshEntity(foe);
        Qi.vanish(level, foe, 18);
        return foe;
    }

    public static boolean counts(Task.Kind kind, LivingEntity victim) {
        return switch (kind) {
            case BEASTS -> victim instanceof SpiritBeast b && b.kind() != SpiritBeast.Kind.QILIN;
            case BANDITS -> victim instanceof RogueCultivator r && !r.look().equals("court_agent") && !r.isDuel() && !r.getTags().contains(dev.endlessheavens.road.Travellers.INNOCENT);
            case COURT -> victim instanceof RogueCultivator r && r.look().equals("court_agent");
            default -> false;
        };
    }

    // --- Fights ---

    static void duel(Act a, String look, Component name, int stronger, float health, String win, String lose, boolean yields) {
        ServerLevel level = a.p.serverLevel();
        LivingEntity actor = a.actor();
        boolean same = actor instanceof Citizen c && c.skin().equals(look) && a.saga.playing == a.scene;
        BlockPos pos = same ? actor.blockPosition() : SectLogic.openSpot(level, a.p.blockPosition(), 5, a.p.getRandom());
        if (same) {
            actor.discard();
            a.saga.actor = null;
            a.saga.playing = null;
        }
        RogueCultivator foe = EndlessHeavens.ROGUE_CULTIVATOR.get().create(level);
        foe.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, a.p.getYRot() + 180, 0);
        foe.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        foe.setRealm(Realm.byIndex(a.realm() + stronger));
        foe.play(look, name, a.p.getUUID(), yields);
        var max = foe.getAttribute(Attributes.MAX_HEALTH);
        max.setBaseValue(max.getBaseValue() * health);
        foe.setHealth(foe.getMaxHealth());
        foe.addTag(TAG);
        foe.setPersistenceRequired();
        level.addFreshEntity(foe);
        foe.setTarget(a.p);
        a.saga.fight = new Saga.Fight(a.scene, a.spot, a.clan, a.p.blockPosition(), win, lose, null, 1, 1);
        a.saga.fight.foes = List.of(foe.getUUID());
        level.playSound(null, a.p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1F, 1.2F);
    }

    static void assault(Act a, Task.Kind who, int waves, float strength, String win, String lose) {
        a.saga.fight = new Saga.Fight(a.scene, a.spot, a.clan, a.p.blockPosition(), win, lose, who, waves, strength);
        a.p.serverLevel().playSound(null, a.p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 60F, 1F);
        if (a.clan == null) CultivationLogic.title(a.p, a.spot.displayName(), "under_attack");
    }

    private static void tickFight(ServerPlayer p, Saga s, Saga.Fight f) {
        ServerLevel level = p.serverLevel();
        int leash = f.attackers == null ? 56 : 90;
        if (!f.spot.name().isEmpty() && !f.spot.world().equals(world(p)) || p.blockPosition().distSqr(f.centre) > leash * leash) {
            end(p, s, f, false);
            return;
        }
        List<Mob> alive = f.foes.stream().map(level::getEntity).filter(e -> e instanceof Mob m && m.isAlive()).map(e -> (Mob) e).toList();
        for (int i = 0; i < alive.size(); i++) {
            Mob foe = alive.get(i);
            if (foe.getTarget() != null && foe.getTarget().isAlive()) continue;
            LivingEntity prey = f.attackers == null || i % 2 == 0 ? p : level.getEntitiesOfClass(Citizen.class, foe.getBoundingBox().inflate(20), c -> c.isAlive() && !c.isInvulnerable()).stream().min(Comparator.comparingDouble(foe::distanceToSqr)).map(c -> (LivingEntity) c).orElse(p);
            foe.setTarget(prey);
        }
        if (++f.time > FIGHT_TIME) { // whoever is still hiding has given up
            end(p, s, f, true);
            return;
        }
        if (!alive.isEmpty() || f.wait-- > 0) return;
        if (f.wave >= f.waves || f.attackers == null) {
            end(p, s, f, true);
            return;
        }
        f.wave++;
        f.wait = 3;
        List<UUID> foes = new ArrayList<>();
        for (int i = 0, n = Math.max(1, Math.round((2 + f.wave) * f.strength)); i < n; i++) {
            Mob foe = foe(level, f.attackers, Realm.byIndex(Realm.of(p).ordinal() - (i < f.wave - 1 ? 0 : 1)), SectLogic.openSpot(level, p.blockPosition(), 14, p.getRandom()));
            if (f.clan == null) foe.addTag(RAIDER);
            else if (foe instanceof RogueCultivator r) { // hired by an heir, so it stays between them and the player
                r.play(ClanMember.skin(f.clan, ClanMember.Role.DISCIPLE, i), ClanMember.title(f.clan, ClanMember.Role.DISCIPLE), p.getUUID(), false);
                r.setItemSlot(EquipmentSlot.MAINHAND, f.clan.arms(ClanMember.Role.DISCIPLE));
            }
            foes.add(foe.getUUID());
        }
        f.foes = foes;
        p.displayClientMessage(Component.translatable("message.endlessheavens.wave", f.wave, f.waves).withStyle(ChatFormatting.RED), true);
    }

    /** The fight is over, one way or the other. */
    private static void end(ServerPlayer p, Saga s, Saga.Fight f, boolean won) {
        s.fight = null;
        for (UUID id : f.foes) if (p.serverLevel().getEntity(id) instanceof Mob foe && foe.isAlive()) {
            Qi.vanish(p.serverLevel(), foe, 18);
            foe.discard();
        }
        if (won) {
            CultivationLogic.addBody(p, 4);
            CultivationLogic.addInsight(p, 4);
        }
        p.setLastHurtByMob(null);
        settle(new Act(p, f.scene, f.spot, f.clan), won ? f.win : f.lose);
    }

    @SubscribeEvent
    static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        var attacker = event.getSource().getEntity();
        ServerPlayer p = victim instanceof ServerPlayer v ? v : attacker instanceof ServerPlayer h ? h : null;
        RogueCultivator foe = victim instanceof RogueCultivator v ? v : attacker instanceof RogueCultivator h ? h : null;
        if (p == null || foe == null || !foe.yieldsTo(p)) return;
        Saga s = saga(p);
        if (s.fight == null || !s.fight.foes.contains(foe.getUUID()) || victim.getHealth() - event.getNewDamage() > victim.getMaxHealth() * 0.2F) return;
        event.setNewDamage(0);
        Saga.Fight f = s.fight;
        if (victim == p) p.setHealth(Math.max(p.getHealth(), p.getMaxHealth() * 0.4F));
        p.server.tell(new net.minecraft.server.TickTask(p.server.getTickCount(), () -> { if (s.fight == f) end(p, s, f, victim != p); })); // not in the middle of a blow
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof ServerPlayer p) {
            Saga s = saga(p);
            if (s.fight == null) return;
            Saga.Fight f = s.fight;
            s.fight = null;
            for (UUID id : f.foes) if (p.serverLevel().getEntity(id) instanceof Mob foe) foe.discard();
            s.coming.add(new Saga.Coming(f.scene.id, f.lose, now(p) + 40, f.spot, f.clan));
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer p)) return;
        Saga s = saga(p);
        if (s.fate < 0) return;
        for (Task t : s.tasks) if (!t.isDone() && counts(t.kind, victim)) {
            t.progress++;
            p.displayClientMessage(t.describe(), true);
            CultivationLogic.get(p).markChanged();
            break;
        }
        if (victim instanceof Citizen && !p.isCreative()) { // the city does not forget
            s.addRenown(-12);
            s.addGrudge(Power.LAW, 12);
            s.nextEvent = Math.min(s.nextEvent, now(p) + 600);
            p.sendSystemMessage(Component.translatable("saga.endlessheavens.murder").withStyle(ChatFormatting.RED));
            CultivationLogic.get(p).markChanged();
        }
    }

    /** Actors and opponents of a story that is not being told any more stay away. */
    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().getTags().contains(TAG)) event.setCanceled(true);
    }

    // --- Cities remember ---

    /** Coming back to a place that nobody defended. */
    private static void mourn(ServerPlayer p, Saga s, Spot here) {
        if (!s.has("fell/" + here.id()) || !s.marks.add("seen/" + here.id())) return;
        for (Citizen c : p.serverLevel().getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(72, 40, 72), c -> c.getKind() == Citizen.Kind.CITIZEN || c.getKind() == Citizen.Kind.GUARD)) {
            if (!c.getTags().contains(TAG) && c.getRandom().nextInt(3) == 0) c.discard();
        }
        p.sendSystemMessage(text("saga.endlessheavens.mourning", p, here, null).withStyle(ChatFormatting.GRAY));
        CultivationLogic.get(p).markChanged();
    }

    /** What people in this place think of the player, as part of a language key, or null. */
    @Nullable
    public static String fame(ServerPlayer p) {
        Saga s = saga(p);
        Spot here = spot(p);
        if (here != Spot.NOWHERE && s.has("fell/" + here.id())) return "fell";
        if (here != Spot.NOWHERE && s.has("saved/" + here.id())) return "saved";
        return s.renown >= 25 ? "loved" : s.renown <= -25 ? "feared" : null;
    }

    // --- For commands and tests ---

    /** Starts a scene right away. */
    public static boolean play(ServerPlayer p, String id) {
        Scene scene = Scenes.get(id);
        if (scene == null) return false;
        Saga s = saga(p);
        if (s.fate < 0) tick(p);
        dismiss(p, s, true);
        stage(new Act(p, scene, spot(p)));
        return true;
    }

    /** Something that will catch up with the player later. */
    public static void plan(ServerPlayer p, String scene, double days) { saga(p).coming.add(new Saga.Coming(scene, "", now(p) + (long) (days * Act.DAY), spot(p), null)); }
    /** Whether a scene of this kind is still to come, or going on. */
    public static boolean awaits(ServerPlayer p, String prefix) {
        Saga s = saga(p);
        return s.coming.stream().anyMatch(c -> c.scene().startsWith(prefix)) || s.playing != null && s.playing.id.startsWith(prefix) || s.fight != null && s.fight.scene.id.startsWith(prefix);
    }

    /** Everything that waits for a certain time happens now. */
    public static void hurry(ServerPlayer p) {
        Saga s = saga(p);
        s.nextMain = s.nextEvent = now(p);
        s.coming.replaceAll(c -> new Saga.Coming(c.scene(), c.result(), now(p), c.spot(), c.clan()));
    }
}
