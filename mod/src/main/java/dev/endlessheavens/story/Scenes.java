package dev.endlessheavens.story;

import static dev.endlessheavens.clan.ClanMember.Role.DISCIPLE;
import static dev.endlessheavens.clan.ClanMember.Role.HEIR;
import static dev.endlessheavens.clan.ClanMember.Role.PATRIARCH;
import static dev.endlessheavens.clan.ClanMember.Role.STEWARD;
import static dev.endlessheavens.story.Saga.Power.COURT;
import static dev.endlessheavens.story.Saga.Power.HOUSE;
import static dev.endlessheavens.story.Saga.Power.LAW;

import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.clan.Clan;
import dev.endlessheavens.clan.ClanLife.Mood;
import dev.endlessheavens.clan.ClanLogic;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.cultivation.Birth;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.RootGrade;
import dev.endlessheavens.hidden.HiddenRealms;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.technique.Technique;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Every scene of the story and what each answer leads to. The backbone is always the same: a jade lantern, a disaster, a second half, a night of red lanterns and
 * whoever stands at the end of it. What the player did before, and "fate", decide which way it takes. All texts are in tools/saga.py.
 */
public final class Scenes {
    private static final Map<String, Scene> ALL = new LinkedHashMap<>();
    /** In the order in which they are told. */
    static final List<Scene> MAIN = new ArrayList<>();
    static final List<Scene> CITY = new ArrayList<>();
    /** How many ways each of the two forks of fate has. */
    public static final int WAYS = 3;

    private Scenes() {}

    @Nullable public static Scene get(String id) { return ALL.get(id); }
    public static java.util.Collection<String> ids() { return ALL.keySet(); }
    public static java.util.Collection<Scene> all() { return ALL.values(); }

    private static Scene add(List<Scene> to, String id, String look) {
        Scene s = new Scene(id, look);
        ALL.put(id, s);
        to.add(s);
        return s;
    }
    private static Scene main(int chapter, Realm realm, String id, String look) { return add(MAIN, id, look).chapter(chapter, realm); }
    private static Scene city(String id, String look) { return add(CITY, id, look); }

    // --- What answers ask for ---

    private static Component label(String key, Object... args) { return Component.translatable("saga.endlessheavens.need." + key, args); }
    private static Scene.Need stones(int n) { return item(ModItems.SPIRIT_STONE.get(), n); }
    private static Scene.Need item(Item item, int n) { return new Scene.Need(a -> a.carries(item, n), label("item", n, item.getDescription())); }
    private static Scene.Need pill(Pill pill, int n) { return item(ModItems.PILLS.get(pill).get(), n); }
    private static Scene.Need insight(int n) { return new Scene.Need(a -> a.cultivation().insight() >= n, label("insight", n)); }
    private static Scene.Need renown(int n) { return new Scene.Need(a -> a.saga.renown >= n, label("renown", n)); }

    private static ItemStack pills(Pill pill, int n) { return new ItemStack(ModItems.PILLS.get(pill).get(), n); }
    private static Item herb(int i) { return ModBlocks.HERBS.get(i).get().asItem(); }
    private static ItemStack weapon(Act a) {
        WeaponItem.Kind[] kinds = {WeaponItem.Kind.SWORD, WeaponItem.Kind.SABER, WeaponItem.Kind.SPEAR, WeaponItem.Kind.DAGGER, WeaponItem.Kind.FAN, WeaponItem.Kind.STAFF};
        return new ItemStack(ModItems.WEAPONS.get(kinds[a.p.getRandom().nextInt(kinds.length)]).get());
    }
    /** The scroll of a technique the player could use but does not know, or stones. */
    private static void scroll(Act a) {
        List<Technique> open = Stream.of(Technique.values()).filter(t -> !t.isFused() && !a.cultivation().knows(t) && t.realm().ordinal() <= a.realm()).toList();
        if (open.isEmpty()) a.earn(25);
        else a.give(ModItems.scroll(open.get(a.p.getRandom().nextInt(open.size()))));
    }

    // --- Conditions ---

    private static boolean serves(Act a) { return a.has("court") || a.has("servant"); }
    private static boolean kind(Act a) { return a.has("mercy") && !a.has("taken"); }
    private static int way(Act a, int fork) { return Math.floorMod(fork == 0 ? a.saga.fate : a.saga.fate / WAYS, WAYS); }
    @Nullable private static Birth.Wealth purse(Act a) { return a.cultivation().birth() == null ? null : a.cultivation().birth().wealth; }

    static {
        main();
        storms();
        second();
        end();
        city();
        consequences();
        rivals();
        heirs();
    }

    // --- The main story, first part ---

    private static void main() {
        main(1, Realm.BODY_TEMPERING, "stranger", "stranger")
                .choice("hide", a -> { a.mark("mercy"); a.renown(3); a.insight(5); })
                .choice("heal", a -> { a.take(ModItems.PILLS.get(Pill.HEALING).get(), 1); a.mark("mercy"); a.mark("mentor"); a.insight(12); a.progress(15); }, pill(Pill.HEALING, 1))
                .choice("betray", a -> { a.mark("betrayed"); a.earn(20); a.renown(-8); a.grudge(COURT, -10); })
                .choice("take", a -> { a.mark("cold"); a.insight(3); });
        main(2, Realm.BODY_TEMPERING, "searchers", "court_agent").when(a -> a.has("mercy"))
                .choice("lie", a -> a.mark("unseen"), insight(15))
                .choice("fight", a -> { a.grudge(COURT, 10); a.duel("court_agent", 0, 1, "win", "lose", false); })
                .choice("ask", a -> { a.mark("clue"); a.insight(8); a.grudge(COURT, 5); })
                .choice("tell", a -> { a.mark("taken"); a.mark("betrayed"); a.earn(15); a.renown(-10); a.grudge(COURT, -15); })
                .result("win", a -> { a.renown(5); a.mark("blood"); a.earn(8); })
                .result("lose", a -> { a.mark("taken"); a.insight(3); });
        main(2, Realm.BODY_TEMPERING, "payment", "court_agent").when(a -> !a.has("mercy"))
                .choice("deceive", a -> { a.stones(-6); a.mark("unseen"); a.grudge(COURT, 5); }, stones(6))
                .choice("fight", a -> { a.grudge(COURT, 12); a.duel("court_agent", 0, 1, "win", "lose", false); })
                .choice("serve", a -> { a.mark("servant"); a.grudge(COURT, -25); a.renown(-6); a.insight(10); a.give(pills(Pill.QI_GATHERING, 3)); })
                .result("win", a -> { a.mark("blood"); a.earn(8); a.renown(4); })
                .result("lose", a -> { a.grudge(COURT, -5); a.insight(3); });
        main(3, Realm.BODY_TEMPERING, "young_master", "young_master").variant(a -> purse(a) == Birth.Wealth.POOR ? "poor" : purse(a) == Birth.Wealth.RICH ? "rich" : "")
                .choice("bow", a -> { a.grudge(HOUSE, -10); a.renown(-4); })
                .choice("duel", a -> a.duel("young_master", 0, "win", "lose"))
                .choice("wit", a -> { a.renown(6); a.grudge(HOUSE, 5); a.mark("witty"); a.insight(5); }, insight(30))
                .choice("sell", a -> { a.mark("sold"); a.earn(35); a.grudge(HOUSE, -15); })
                .result("win", a -> { a.mark("rival"); a.renown(10); a.grudge(HOUSE, 18); a.earn(5); })
                .result("lose", a -> { a.mark("humbled"); a.grudge(HOUSE, -5); a.body(8); });
        main(4, Realm.BODY_TEMPERING, "road", "storyteller")
                .choice("sect", a -> {
                    if (a.cultivation().standing.sect != null || a.cultivation().standing.own != null) a.result("sect_done");
                    else a.task(Task.Kind.SECT, 1, 4, "sect_done", "sect_late");
                })
                .choice("alone", a -> a.task(Task.Kind.BANDITS, 4, 0, "alone_done", ""))
                .choice("house", a -> a.grudge(HOUSE) <= 0, a -> a.task(Task.Kind.BANDITS, 4, 0, "house_done", ""))
                .choice("court", Scenes::serves, a -> a.bring(herb(0), 10, 0, "court_done", ""))
                .result("sect_done", a -> { a.mark("path_sect"); a.insight(12); a.give(pills(Pill.QI_GATHERING, 3)); })
                .result("sect_late", a -> { a.mark("path_alone"); a.insight(8); a.body(8); })
                .result("alone_done", a -> { a.mark("path_alone"); a.renown(8); a.earn(12); scroll(a); })
                .result("house_done", a -> { a.mark("path_house"); a.grudge(HOUSE, -25); a.earn(25); a.give(weapon(a)); })
                .result("court_done", a -> { a.mark("court"); a.grudge(COURT, -20); a.insight(15); scroll(a); });
    }

    /** Whatever the city goes through, this is how it can end. */
    private static Scene outcomes(Scene s) {
        return s.result("averted", a -> { a.mark("storm_averted"); a.saved(); a.renown(15); a.earn(20); a.insight(15); a.grudge(LAW, -15); })
                .result("held", a -> { a.mark("storm_held"); a.saved(); a.renown(12); a.earn(15); a.body(15); a.grudge(LAW, -10); })
                .result("fell", a -> { a.mark("storm_fell"); a.fell(); a.renown(-6); a.insight(5); });
    }

    /** Nobody stopped it. If the player is there, the city can still be defended. */
    private static void strike(Act a, Task.Kind who, float strength) {
        if (a.has("prepared")) strength *= 0.6F;
        a.unmark("prepared");
        if (a.isHere()) a.assault(who, 3, strength, "held", "fell");
        else a.result("fell");
    }

    // --- The disaster: one of three ---

    private static void storms() {
        outcomes(main(5, Realm.QI_AWAKENING, "tide", "city_guard").when(a -> way(a, 0) == 0)).variant(a -> a.has("foreseen") ? "foreseen" : "")
                .choice("hunt", a -> a.task(Task.Kind.BEASTS, a.has("foreseen") ? 5 : 8, 2, "averted", "strike"))
                .choice("walls", a -> a.bring(Items.IRON_INGOT, 16, 1, "walls_done", "strike"))
                .choice("whistle", Scenes::serves, a -> { a.mark("whistled"); a.grudge(COURT, 5); a.result("averted"); })
                .choice("leave", a -> a.strikes(1.2))
                .result("walls_done", a -> { a.mark("walls"); a.renown(5); a.strikes(0.15); })
                .result("strike", a -> strike(a, Task.Kind.BEASTS, a.has("walls") ? 0.5F : 1));
        outcomes(main(5, Realm.QI_AWAKENING, "army", "city_guard").when(a -> way(a, 0) == 1)).variant(a -> a.has("foreseen") ? "foreseen" : "")
                .choice("hunt", a -> a.task(Task.Kind.BANDITS, a.has("foreseen") ? 4 : 6, 2, "averted", "strike"))
                .choice("chief", a -> a.duel("bandit_chief", 0, 1.6F, "averted", "chief_lost", true))
                .choice("pay", a -> { a.stones(-25); a.renown(-2); a.mark("paid_bandits"); a.result("averted_paid"); }, stones(25))
                .choice("leave", a -> a.strikes(1.2))
                .result("averted_paid", a -> { a.mark("storm_averted"); a.saved(); a.renown(4); a.insight(5); })
                .result("chief_lost", a -> { a.body(6); a.strikes(0.15); })
                .result("strike", a -> strike(a, Task.Kind.BANDITS, 1));
        outcomes(main(5, Realm.QI_AWAKENING, "plague", "healer_woman").when(a -> way(a, 0) == 2)).variant(a -> a.has("foreseen") ? "foreseen" : "")
                .choice("herbs", a -> a.bring(herb(3), a.has("foreseen") ? 8 : 14, 2, "averted", "strike"))
                .choice("source", a -> a.task(Task.Kind.COURT, 4, 1.5, "source_done", "strike"))
                .choice("pills", a -> { a.take(ModItems.PILLS.get(Pill.HEALING).get(), 4); a.result("averted"); }, pill(Pill.HEALING, 4))
                .choice("leave", a -> a.strikes(1.2))
                .result("source_done", a -> { a.mark("clue"); a.grudge(COURT, 15); a.result("averted"); })
                .result("strike", a -> { if (a.has("prepared")) a.result("held"); else a.result("fell"); a.unmark("prepared"); });
        main(6, Realm.QI_AWAKENING, "ashes", "elder").variant(a -> a.has("storm_fell") ? "fell" : a.has("storm_held") ? "held" : "averted")
                .choice("help", a -> { a.stones(-12); a.renown(12); a.insight(10); }, stones(12))
                .choice("tracks", a -> { a.mark("clue"); a.insight(12); a.grudge(COURT, 5); })
                .choice("reward", a -> !a.has("storm_fell"), a -> { a.earn(20); a.renown(-4); })
                .choice("bury", a -> a.has("storm_fell"), a -> { a.renown(6); a.insight(15); a.cultivation().setDeviation(0); });
    }

    // --- The second half of the lantern: one of three ways to get it ---

    private static Scene halves(Scene s) {
        return s.result("lost", a -> { a.mark("half_lost"); a.insight(5); }).choice("let_go", a -> { a.mark("half_lost"); a.insight(8); });
    }

    private static void won(Act a) { a.mark("half_won"); a.insight(12); }

    private static void second() {
        halves(main(7, Realm.QI_AWAKENING, "auction", "merchant").when(a -> way(a, 1) == 0)
                .choice("bid", a -> { a.stones(-40); a.renown(3); won(a); }, stones(40))
                .choice("steal", a -> { a.grudge(LAW, 20); a.renown(-8); a.duel("house_guard", 0, 1.2F, "stolen", "lost", true); })
                .choice("favour", a -> { a.renown(-5); won(a); }, renown(25))
                .choice("house", a -> a.has("path_house"), a -> { a.mark("debt"); won(a); }))
                .result("stolen", a -> { a.mark("thief"); won(a); });
        halves(main(7, Realm.QI_AWAKENING, "tomb", "pedlar").when(a -> way(a, 1) == 1)
                .choice("enter", a -> a.task(Task.Kind.COURT, 4, 2, "tomb_done", "lost"))
                .choice("riddle", a -> { a.insight(10); won(a); }, insight(110))
                .choice("report", a -> { a.grudge(LAW, -10); a.renown(5); a.result("lost"); }))
                .result("tomb_done", a -> { a.earn(20); a.grudge(COURT, 10); won(a); });
        halves(main(7, Realm.QI_AWAKENING, "prize", "herald").when(a -> way(a, 1) == 2)
                .choice("compete", a -> a.duel("challenger", 0, "round", "lost"))
                .choice("needle", a -> { a.mark("shame"); a.renown(-8); a.duel("challenger", -1, 0.6F, "prize_won", "lost", true); })
                .choice("withdraw", a -> a.saga.renown >= 25, a -> { a.renown(-4); won(a); }))
                .result("round", a -> { a.p.heal(a.p.getMaxHealth() * 0.6F); a.duel("young_master", 0, 1.3F, "prize_won", "lost", true); })
                .result("prize_won", a -> { if (!a.has("shame")) { a.renown(10); a.grudge(HOUSE, 8); } a.earn(15); won(a); });
        main(8, Realm.QI_AWAKENING, "truth", "storyteller").variant(a -> a.has("half_won") && !a.has("sold") ? kind(a) ? "whole_kind" : "whole" : kind(a) ? "broken_kind" : "broken")
                .choice("lord", a -> a.grudge(LAW) < 30, a -> { a.mark("ally_lord"); a.grudge(LAW, -10); a.renown(4); })
                .choice("house", a -> a.grudge(HOUSE) <= 10, a -> { a.mark("ally_house"); a.grudge(HOUSE, -10); a.earn(10); })
                .choice("secret", a -> { a.mark("alone"); a.insight(20); })
                .choice("sell", a -> serves(a) || a.has("betrayed"), a -> { a.mark("traitor"); a.earn(60); a.renown(-15); a.grudge(COURT, -30); });
        Scene night = main(9, Realm.QI_TRANSFORMATION, "lanterns", "lamplighter_woman").variant(a -> a.has("traitor") ? "traitor" : "")
                .choice("hunt", a -> a.task(Task.Kind.COURT, a.has("clue") ? 5 : 7, 2, "averted", "strike"))
                .choice("ambush", a -> a.has("ally_lord") || a.has("ally_house"), a -> { a.mark("ambush"); a.result("strike"); })
                .choice("evacuate", a -> { a.mark("evacuated"); a.renown(5); a.strikes(0.8); }, renown(20))
                .choice("signal", a -> a.has("traitor"), a -> { a.earn(50); a.renown(-25); a.grudge(COURT, -20); a.result("fell"); })
                .choice("wait", a -> a.strikes(0.8));
        night.result("strike", a -> strike(a, Task.Kind.COURT, a.has("ambush") ? 0.5F : 1))
                .result("averted", a -> { a.mark("night_averted"); a.saved(); a.renown(18); a.earn(30); a.insight(25); a.grudge(COURT, 20); })
                .result("held", a -> { a.mark("night_held"); a.saved(); a.renown(15); a.earn(25); a.body(25); a.grudge(COURT, 20); })
                .result("fell", a -> {
                    if (a.has("evacuated")) { a.result("empty"); return; }
                    a.mark("night_fell");
                    a.fell();
                    if (!a.has("traitor")) a.renown(-8);
                })
                .result("empty", a -> { a.mark("night_empty"); a.renown(8); a.insight(20); });
    }

    // --- The end, or one of them ---

    private static void end() {
        main(10, Realm.GOLDEN_CORE, "regent", "regent").variant(a -> a.has("taken") ? "taken" : a.has("mentor") ? "mentor" : "")
                .choice("fight", a -> a.duel("regent", 0, a.has("mentor") && !a.has("taken") || a.has("ally_lord") || a.has("ally_house") ? 1.6F : 2.2F, "win", "lose", false))
                .choice("talk", a -> !a.has("traitor"), a -> { a.mark("end/peace"); a.renown(30); a.insight(60); a.give(ModItems.manual(dev.endlessheavens.cultivation.Manual.FLOWING_RIVER)); }, insight(260))
                .choice("give_light", a -> { a.mark("end/flame"); a.renown(40); a.cultivation().setQi(0); a.cultivation().setProgress(0); a.insight(80); a.give(new ItemStack(ModItems.SOUL_LOTUS.get())); })
                .choice("join", a -> serves(a) || a.has("traitor") || a.saga.renown <= -20, a -> { a.mark("end/hollow"); a.renown(-40); a.grudge(COURT, -60); a.earn(80); a.give(weapon(a)); })
                .result("win", a -> { a.mark("regent_fell"); a.renown(15); a.earn(40); a.insight(30); a.grudge(COURT, 30); })
                .result("lose", a -> { a.unmark("done/regent"); a.saga.nextMain = StoryLogic.now(a.p) + Act.DAY / 2; a.body(15); });
        main(11, Realm.GOLDEN_CORE, "lamp", "storyteller").when(a -> a.has("regent_fell")).variant(a -> kind(a) ? "kind" : "")
                .choice("light", a -> { a.mark("end/keeper"); a.renown(40); a.insight(50); a.give(new ItemStack(ModItems.SOUL_LOTUS.get())); })
                .choice("drink", a -> { a.mark("end/tyrant"); a.renown(-40); a.progress(400); a.insight(80); a.cultivation().setDeviation(50); })
                .choice("free", a -> { a.mark("end/free"); a.renown(10); a.insight(100); a.give(pills(Pill.SPIRIT_ASCENT, 5)); })
                .choice("hand_on", a -> { a.mark("end/wanderer"); a.renown(25); a.earn(60); a.grudge(HOUSE, -30); a.grudge(LAW, -30); });
    }

    // --- Things that happen in a street ---

    private static void city() {
        city("bully", "citizen_6").weight(6)
                .choice("step_in", a -> { a.grudge(HOUSE, 8); a.duel("house_guard", 0, "win", "lose"); })
                .choice("pay", a -> { a.stones(-4); a.renown(4); }, stones(4))
                .choice("laugh", a -> { a.renown(-6); a.grudge(HOUSE, -8); a.earn(4); })
                .choice("walk", a -> a.renown(-2))
                .result("win", a -> { a.renown(10); a.give(new ItemStack(Items.COOKED_BEEF, 8)); a.later("noodles", 0.4); })
                .result("lose", a -> { a.renown(4); a.body(6); });
        city("noodles", "citizen_6").called()
                .choice("eat", a -> { a.p.heal(20); a.p.getFoodData().eat(20, 1); a.insight(8); a.renown(2); })
                .choice("warn", a -> { a.mark("warned"); a.insight(4); });
        city("beggar", "beggar").weight(6)
                .choice("give", a -> { a.stones(-3); a.mark("beggar_kind"); a.renown(2); a.later("beggar_back", 0.7); }, stones(3))
                .choice("bread", a -> { a.take(Items.BREAD, 1); a.mark("beggar_kind"); a.later("beggar_back", 0.7); }, item(Items.BREAD, 1))
                .choice("pass", a -> { })
                .choice("mock", a -> { a.renown(-4); a.cultivation().setDeviation(a.cultivation().deviation() + 15); });
        city("beggar_back", "beggar").called()
                .choice("learn", a -> { scroll(a); a.insight(10); })
                .choice("future", a -> { a.mark("foreseen"); a.insight(10); })
                .choice("nothing", a -> { a.insight(30); a.progress(25); a.cultivation().setDeviation(0); });
        // Whoever these three are, they are not what they look like
        city("bowl", "beggar").weight(7).repeats().when(a -> dev.endlessheavens.heart.Masters.seeks(a.p))
                .choice("wipe", a -> { a.renown(1); a.judged(true); })
                .choice("coin", a -> { a.stones(-2); }, stones(2))
                .choice("kick", a -> { a.renown(-3); });
        city("purse", "pedlar").weight(7).repeats().when(a -> dev.endlessheavens.heart.Masters.seeks(a.p))
                .choice("return", a -> { a.renown(1); a.judged(true); })
                .choice("share", a -> { a.earn(2); })
                .choice("keep", a -> { a.earn(5); a.renown(-2); });
        city("steps", "monk").weight(7).repeats().when(a -> dev.endlessheavens.heart.Masters.seeks(a.p))
                .choice("sweep", a -> { a.insight(6); a.judged(true); })
                .choice("show", a -> { a.insight(2); })
                .choice("hurry", a -> { });
        city("curio", "merchant").repeats()
                .choice("buy", a -> { a.stones(-12); a.result(a.chance(0.4) ? "treasure" : a.chance(0.5) ? "junk" : "cursed"); }, stones(12))
                .choice("look", a -> { a.stones(-12); a.result("treasure"); }, insight(80), stones(12))
                .choice("refuse", a -> { })
                .result("treasure", a -> { if (a.chance(0.5)) a.give(weapon(a)); else scroll(a); a.insight(5); })
                .result("junk", a -> a.give(new ItemStack(Items.FLOWER_POT)))
                .result("cursed", a -> { a.cultivation().setDeviation(a.cultivation().deviation() + 20); a.insight(15); a.give(new ItemStack(ModItems.BEAST_CORE.get(), 2)); });
        city("engagement", "steward").weight(9).when(a -> a.cultivation().isTested() && a.cultivation().grade().ordinal() <= RootGrade.YELLOW.ordinal())
                .choice("promise", a -> { a.renown(6); a.insight(8); a.grudge(HOUSE, 6); a.later("promise", 3); })
                .choice("tear", a -> { a.renown(4); a.grudge(HOUSE, 14); })
                .choice("money", a -> { a.earn(30); a.renown(-5); })
                .choice("smile", a -> { a.insight(15); a.grudge(HOUSE, -3); });
        city("promise", "young_master").called()
                .choice("duel", a -> a.duel("young_master", 0, 1.3F, "win", "lose", true))
                .choice("forgive", a -> { a.renown(8); a.insight(25); a.grudge(HOUSE, -15); })
                .result("win", a -> { a.renown(15); a.earn(25); a.insight(15); a.grudge(HOUSE, 5); })
                .result("lose", a -> { a.renown(-3); a.body(12); });
        city("proposal", "steward").weight(9).when(a -> a.cultivation().isTested() && a.cultivation().grade().ordinal() >= RootGrade.EARTH.ordinal())
                .choice("accept", a -> { a.mark("engaged"); a.grudge(HOUSE, -30); a.earn(40); a.renown(2); })
                .choice("polite", a -> a.insight(8), insight(20))
                .choice("refuse", a -> { a.grudge(HOUSE, 15); a.renown(6); });
        city("thief", "city_guard").weight(3)
                .choice("pay", a -> { a.stones(-10); a.renown(-3); }, stones(10))
                .choice("prove", a -> { a.renown(5); a.insight(6); }, insight(35))
                .choice("hunt", a -> a.task(Task.Kind.BANDITS, 2, 1, "caught", "late"))
                .choice("resist", a -> { a.grudge(LAW, 18); a.duel("city_guard", 0, "win", "lose"); })
                .result("caught", a -> { a.renown(8); a.earn(12); a.grudge(LAW, -8); })
                .result("late", a -> { a.renown(-6); a.grudge(LAW, 12); })
                .result("win", a -> { a.renown(-4); a.body(5); })
                .result("lose", a -> { a.stones(-Math.min(12, dev.endlessheavens.item.Purse.count(a.p))); a.grudge(LAW, -15); });
        city("child", "citizen_woman_4").weight(5)
                .choice("herbs", a -> a.bring(herb(3), 6, 1, "healed", "late"))
                .choice("pill", a -> { a.take(ModItems.PILLS.get(Pill.HEALING).get(), 1); a.result("healed"); }, pill(Pill.HEALING, 1))
                .choice("cannot", a -> a.insight(2))
                .result("healed", a -> { a.renown(12); a.insight(12); a.give(new ItemStack(Items.GOLDEN_CARROT, 6)); })
                .result("late", a -> { a.renown(-4); a.insight(8); a.cultivation().setDeviation(a.cultivation().deviation() + 12); });
        city("extort", "innkeeper_woman").repeats().weight(3)
                .choice("drive", a -> a.task(Task.Kind.BANDITS, 4, 1, "driven", "strike"))
                .choice("pay", a -> { a.stones(-15); a.renown(3); }, stones(15))
                .choice("leave", a -> a.strikes(0.6))
                .result("strike", a -> { if (a.isHere()) a.assault(Task.Kind.BANDITS, 2, 0.8F, "held", "burned"); else a.result("burned"); })
                .result("driven", a -> { a.renown(9); a.earn(18); a.grudge(LAW, -6); })
                .result("held", a -> { a.renown(9); a.earn(12); a.body(8); a.grudge(LAW, -6); })
                .result("burned", a -> { a.renown(-5); a.insight(4); });
        city("riddle", "monk").repeats().weight(3)
                .choice("river", a -> a.insight(18))
                .choice("boat", a -> a.body(15))
                .choice("silence", a -> { a.cultivation().setDeviation(0); a.progress(15); });
        city("map", "pedlar").repeats().weight(3)
                .choice("buy", a -> { a.stones(-8); a.task(Task.Kind.BANDITS, 2, 2, "treasure", "late"); }, stones(8))
                .choice("follow", a -> { a.insight(6); if (a.chance(0.5)) a.result("trap"); else a.task(Task.Kind.BANDITS, 3, 2, "treasure", "late"); })
                .choice("refuse", a -> { })
                .result("trap", a -> a.assault(Task.Kind.BANDITS, 1, 0.7F, "trap_won", "trap_lost"))
                .result("trap_won", a -> { a.earn(12); a.renown(3); })
                .result("trap_lost", a -> { a.stones(-Math.min(10, dev.endlessheavens.item.Purse.count(a.p))); a.insight(6); })
                .result("treasure", a -> { a.earn(20); if (a.chance(0.5)) scroll(a); else a.give(weapon(a)); })
                .result("late", a -> a.insight(3));
        city("challenger", "challenger").repeats().when(a -> a.saga.renown >= 12 || a.realm() >= 1)
                .choice("duel", a -> a.duel("challenger", 0, "win", "lose"))
                .choice("tea", a -> { a.insight(14); a.renown(1); })
                .choice("decline", a -> a.renown(-4))
                .result("win", a -> { a.renown(8); a.earn(8); a.insight(5); })
                .result("lose", a -> { a.renown(-2); a.body(10); });
        city("festival", "citizen_woman_8").repeats().weight(3)
                .choice("strength", a -> { a.body(12); a.stones(-1); }, stones(1))
                .choice("peace", a -> { a.cultivation().setDeviation(0); a.insight(6); a.stones(-1); }, stones(1))
                .choice("others", a -> { a.renown(5); a.stones(-1); }, stones(1))
                .choice("nothing", a -> { });
        city("orphan", "orphan")
                .choice("let_go", a -> { a.mark("orphan"); a.renown(3); })
                .choice("feed", a -> { a.stones(-3); a.mark("orphan"); a.renown(5); a.insight(5); }, stones(3))
                .choice("guards", a -> { a.grudge(LAW, -10); a.renown(-4); });
        city("banquet", "steward").when(a -> a.saga.renown >= 20)
                .choice("drink", a -> { if (a.grudge(HOUSE) >= 15 || a.grudge(COURT) >= 15) a.result("poison"); else a.result("honour"); })
                .choice("switch", a -> { a.renown(10); a.insight(15); a.grudge(LAW, -15); a.grudge(HOUSE, 5); }, insight(60))
                .choice("refuse", a -> { a.grudge(LAW, 8); a.insight(3); })
                .result("honour", a -> { a.earn(25); a.grudge(LAW, -15); a.renown(5); })
                .result("poison", a -> { a.p.setHealth(Math.max(2, a.p.getHealth() * 0.4F)); a.cultivation().setDeviation(a.cultivation().deviation() + 25); a.mark("poisoned"); a.body(15); });
        city("fortune", "fortune_teller_woman").weight(5).when(a -> !a.has("storm_averted") && !a.has("storm_held") && !a.has("storm_fell") && !a.has("foreseen"))
                .variant(a -> way(a, 0) == 0 ? "tide" : way(a, 0) == 1 ? "army" : "plague")
                .choice("believe", a -> { a.stones(-2); a.mark("foreseen"); a.insight(6); }, stones(2))
                .choice("doubt", a -> a.insight(2));
        city("audience", "city_lord").called().repeats()
                .choice("service", a -> a.task(Task.Kind.BEASTS, 5, 2, "service_done", "service_late"))
                .choice("gift", a -> { a.stones(-15); a.grudge(LAW, -20); a.renown(3); }, stones(15))
                .choice("tribute", a -> { if (a.realm() >= 2 || a.saga.renown <= -30) { a.earn(35); a.grudge(LAW, 25); a.renown(-10); } else a.result("laughed"); })
                .choice("bow_out", a -> { })
                .result("laughed", a -> { a.grudge(LAW, 8); a.renown(-5); })
                .result("service_done", a -> { a.earn(30); a.grudge(LAW, -15); a.renown(8); })
                .result("service_late", a -> { a.grudge(LAW, 8); a.renown(-3); });
    }

    // --- Those who do not forget ---

    /** Whoever lost an auction to the player and did not take it well. */
    private static void rivals() {
        city("rival", "challenger").called().repeats()
                .choice("sell", Act::hasLot, a -> { a.giveLot(); a.stones(a.lotPrice()); a.renown(-1); })
                .choice("fight", a -> a.duel("challenger", 0, 1.2F, "win", "lose", true))
                .choice("face", a -> { a.insight(4); a.later("rival_tea", 1); }, insight(20))
                .choice("guards", a -> a.standing() >= 2, a -> { a.repute(1); a.later("rival_knives", 1); })
                .result("win", a -> { a.renown(6); a.earn(6); a.later(a.chance(0.5) ? "rival_brother" : "rival_tea", 1.5); })
                .result("lose", a -> { a.stones(-Math.max(3, a.lotPrice() / 4)); a.body(6); })
                .result("ignored", a -> a.later("rival_knives", 0.6));
        city("rival_offer", "pedlar").called().repeats()
                .choice("sell", Act::hasLot, a -> { a.giveLot(); a.stones(Math.round(a.lotPrice() * 1.4F)); a.repute(2); })
                .choice("talk", a -> { a.insight(6); a.later("rival_tea", 1); }, insight(25))
                .choice("refuse", a -> { if (a.chance(0.6)) a.later("rival_knives", 0.7); })
                .result("ignored", a -> a.later("rival_knives", 0.7));
        city("rival_knives", "bandit_chief").called().repeats().sudden(a -> a.assault(Task.Kind.BANDITS, a.lotPrice() > 80 ? 2 : 1, 0.7F, "win", "lose"))
                .result("win", a -> { a.renown(6); a.earn(10); a.later("rival_tea", 1); })
                .result("lose", a -> { a.stones(-Math.max(5, a.lotPrice() / 3)); a.body(6); });
        city("rival_brother", "house_guard").called().repeats()
                .choice("fight", a -> a.duel("house_guard", 1, 1, "win", "lose", true))
                .choice("explain", a -> { a.insight(6); a.renown(3); }, renown(10))
                .choice("gift", a -> { a.stones(-12); a.later("rival_tea", 1); }, stones(12))
                .result("win", a -> { a.renown(12); a.earn(18); a.give(weapon(a)); })
                .result("lose", a -> { a.body(12); a.insight(6); })
                .result("ignored", a -> a.renown(-3));
        city("rival_tea", "innkeeper_woman").called().repeats()
                .choice("accept", a -> { a.p.heal(20); a.repute(6); a.renown(3); a.insight(8); a.give(pills(Pill.SPIRIT_ASCENT, 1)); })
                .choice("decline", a -> { a.renown(-1); a.insight(2); });
    }

    private static void consequences() {
        city("steward", "steward").repeats().weight(14).when(a -> a.grudge(HOUSE) >= 20 && a.grudge(HOUSE) < 45)
                .choice("pay", a -> { a.stones(-20); a.grudge(HOUSE, -35); }, stones(20))
                .choice("duel", a -> a.duel("house_guard", 0, 1.4F, "win", "lose", true))
                .choice("apologise", a -> { a.renown(-10); a.grudge(HOUSE, -25); })
                .choice("refuse", a -> { a.renown(3); a.grudge(HOUSE, 15); })
                .result("ignored", a -> a.grudge(HOUSE, 12))
                .result("win", a -> { a.renown(8); a.grudge(HOUSE, -20); })
                .result("lose", a -> { a.grudge(HOUSE, -20); a.body(8); });
        city("knife", "orphan").repeats().weight(20).when(a -> hunted(a) && (a.has("orphan") || a.has("warned")))
                .choice("trap", a -> { calmDown(a, 15); a.assault(Task.Kind.COURT, 1, 0.4F, "win", "lose"); })
                .choice("hide", a -> { a.renown(-2); calmDown(a, 10); })
                .choice("talk", a -> { a.stones(-20); calmDown(a, 45); }, stones(20))
                .result("ignored", a -> { if (a.isHere()) a.assault(Task.Kind.COURT, 1, 0.8F, "win", "lose"); })
                .result("win", a -> { a.renown(6); a.earn(12); calmDown(a, 25); })
                .result("lose", a -> { calmDown(a, 30); a.renown(-3); });
        city("assassins", "").repeats().weight(16).when(a -> hunted(a) && !a.has("orphan") && !a.has("warned"))
                .sudden(a -> a.assault(Task.Kind.COURT, 1, 1, "win", "lose"))
                .result("win", a -> { a.renown(6); a.earn(12); calmDown(a, 25); })
                .result("lose", a -> { calmDown(a, 30); a.renown(-3); });
        city("arrest", "city_guard").repeats().weight(14).when(a -> a.grudge(LAW) >= 20)
                .choice("pay", a -> { a.stones(-20); a.grudge(LAW, -40); }, stones(20))
                .choice("labour", a -> a.bring(Items.IRON_INGOT, 12, 1.5, "labour_done", "labour_late"))
                .choice("resist", a -> { a.renown(-6); a.duel("city_guard", 0, 1.4F, "win", "lose", true); })
                .result("ignored", a -> a.grudge(LAW, 10))
                .result("labour_done", a -> { a.grudge(LAW, -45); a.renown(3); a.body(10); })
                .result("labour_late", a -> { a.grudge(LAW, 15); a.renown(-5); })
                .result("win", a -> { a.grudge(LAW, 5); a.renown(-4); })
                .result("lose", a -> { a.grudge(LAW, -45); a.stones(-Math.min(20, dev.endlessheavens.item.Purse.count(a.p))); });
    }

    // --- The heirs of the great families ---

    @Nullable private static Clan local(ServerPlayer p, Saga.Spot spot) { return Clan.of(spot); }
    /** Somebody who feels that way about the player. If there are several, they take turns. */
    private static java.util.function.BiFunction<ServerPlayer, Saga.Spot, Clan> who(Mood mood) {
        return (p, spot) -> {
            List<Clan> all = ClanLogic.life(p).bonds.entrySet().stream().filter(e -> e.getValue().mood == mood).map(Map.Entry::getKey).toList();
            return all.isEmpty() ? null : all.get((int) (StoryLogic.now(p) / 12000 % all.size()));
        };
    }
    private static boolean feels(Act a, Mood mood) { return a.clan != null && a.mood() == mood; }
    /** An heir has one quarrel after the other, but never two at once. */
    private static boolean quarrels(Act a) { return feels(a, Mood.RIVAL) && !StoryLogic.awaits(a.p, "heir"); }

    private static void won(Act a, int renown) {
        a.bond().wins++;
        a.renown(renown);
        a.cultivation().discover("heir_beaten");
        if (a.clan != null) dev.endlessheavens.city.News.add(a.p.server, "heir", a.p.getDisplayName(), a.clan.heir());
    }
    private static void lost(Act a) {
        a.bond().losses++;
        a.body(8);
        a.insight(3);
    }
    /** After a victory the family gets involved, sooner or later. */
    private static void next(Act a) {
        int wins = a.bond().wins;
        if (wins >= 3) a.later("heir_pill", 1.5);
        else if (wins == 2) a.later("heir_father", 1);
        else a.later(a.chance(0.5) ? "heir_guards" : "heir_rematch", 1.2);
    }

    /**
     * One young master or mistress after the other finds the player unbearable. It always begins in the street and usually ends with a pill that nobody should swallow,
     * and with the question what kind of person the player is.
     */
    private static void heirs() {
        city("clan_invite", "").clan(STEWARD, Scenes::local).weight(9).repeats().when(a -> a.clan != null && a.bond().best == 0 && a.bond().face == 0)
                .choice("accept", a -> { a.face(8); a.insight(2); a.guide(); })
                .choice("why", a -> { a.insight(5); a.face(3); a.guide(); })
                .choice("decline", a -> a.face(-2));
        city("heir_meet", "").clan(HEIR, Scenes::local).weight(9).repeats().when(a -> feels(a, Mood.UNKNOWN) && !ClanLogic.life(a.p).hasRival())
                .choice("bow", a -> { a.mood(Mood.PEACE); a.respect(1); a.renown(-2); a.face(3); })
                .choice("praise", a -> { a.mood(Mood.PEACE); a.respect(2); a.face(4); a.later("heir_tea", 1.5); }, insight(20))
                .choice("mock", a -> { a.mood(Mood.RIVAL); a.renown(4); a.respect(-1); a.later("heir_guards", 0.8); })
                .choice("duel", a -> { a.mood(Mood.RIVAL); a.clash(a.clan, HEIR, 0, 1, "win", "lose"); })
                .result("ignored", a -> { a.mood(Mood.RIVAL); a.later("heir_rematch", 1); })
                .result("win", a -> { won(a, 8); a.earn(6); next(a); })
                .result("lose", a -> { lost(a); a.later("heir_gloat", 0.8); });
        city("heir_gloat", "").clan(HEIR, who(Mood.RIVAL)).called().repeats().when(a -> feels(a, Mood.RIVAL))
                .choice("swallow", a -> { a.insight(8); a.body(4); a.later("heir_rematch", 1.5); })
                .choice("laugh", a -> { a.respect(1); a.renown(3); a.later("heir_rematch", 1.5); }, insight(25))
                .choice("again", a -> a.clash(a.clan, HEIR, 0, 1, "win", "lose"))
                .result("ignored", a -> { a.renown(-2); a.later("heir_rematch", 1); })
                .result("win", a -> { won(a, 10); next(a); })
                .result("lose", a -> { lost(a); a.later("heir_rematch", 2); });
        city("heir_rematch", "").clan(HEIR, who(Mood.RIVAL)).weight(12).repeats().when(Scenes::quarrels)
                .choice("stake", a -> { a.stones(-15); a.mark("stake"); a.clash(a.clan, HEIR, 0, 1.15F, "win", "lose"); }, stones(15))
                .choice("plain", a -> a.clash(a.clan, HEIR, 0, 1.15F, "win", "lose"))
                .choice("tea", a -> a.bond().respect > 0, a -> { a.respect(1); a.mood(Mood.PEACE); a.insight(6); a.later("heir_tea", 1); })
                .choice("refuse", a -> { a.renown(-3); a.later("heir_guards", 0.8); })
                .result("ignored", a -> a.later("heir_guards", 0.8))
                .result("win", a -> { won(a, 8); if (a.has("stake")) a.stones(40); a.unmark("stake"); next(a); })
                .result("lose", a -> { lost(a); a.unmark("stake"); a.later("heir_gloat", 1); });
        city("heir_guards", "").clan(DISCIPLE, who(Mood.RIVAL)).called().repeats().when(a -> feels(a, Mood.RIVAL)).sudden(a -> a.assault(Task.Kind.BANDITS, 1, 0.7F, "win", "lose"))
                .result("win", a -> { a.renown(5); a.earn(8); a.bond().wins++; next(a); })
                .result("lose", a -> { a.stones(-10); a.body(6); a.later("heir_gloat", 0.8); });
        city("heir_father", "").clan(PATRIARCH, who(Mood.RIVAL)).called().repeats().when(a -> feels(a, Mood.RIVAL))
                .choice("truth", a -> { a.face(10); a.respect(1); a.later("heir_pill", 2); }, insight(35))
                .choice("sorry", a -> { a.stones(-20); a.face(5); a.mood(Mood.PEACE); a.renown(-2); }, stones(20))
                .choice("test", a -> a.clash(a.clan, PATRIARCH, 1, 0.8F, "win", "lose"))
                .choice("insult", a -> { a.face(-20); a.renown(4); a.later("heir_pill", 1); })
                .result("ignored", a -> { a.face(-10); a.later("heir_pill", 1); })
                .result("win", a -> { a.face(15); a.renown(15); a.insight(15); a.later("heir_pill", 2); })
                .result("lose", a -> { a.face(8); a.body(12); a.insight(8); a.later("heir_pill", 2); });
        city("heir_pill", "").clan(HEIR, who(Mood.RIVAL)).called().repeats().when(a -> feels(a, Mood.RIVAL))
                .choice("fight", a -> a.clash(a.clan, HEIR, 1, 1, "win", "lose"))
                .choice("needle", a -> { a.mood(Mood.FRIEND); a.respect(3); a.face(25); a.renown(6); friend(a); }, pill(Pill.CLEAR_MIND, 1))
                .choice("talk", a -> a.bond().respect >= 1, a -> { a.mood(Mood.FRIEND); a.respect(2); a.face(15); a.insight(12); friend(a); }, insight(50))
                .choice("run", a -> { a.renown(-6); a.later("heir_gloat", 1); })
                .result("ignored", a -> { a.renown(-4); a.later("heir_gloat", 1); })
                .result("win", a -> { won(a, 12); a.earn(12); a.later("heir_mercy", 0.02); })
                .result("lose", a -> { lost(a); a.later("heir_gloat", 1); });
        city("heir_mercy", "").clan(HEIR, who(Mood.RIVAL)).called().repeats().when(a -> feels(a, Mood.RIVAL))
                .choice("heal", a -> { a.mood(Mood.FRIEND); a.respect(3); a.face(20); a.renown(6); friend(a); }, pill(Pill.HEALING, 1))
                .choice("hand", a -> { a.mood(Mood.PEACE); a.respect(2); a.face(8); a.renown(4); a.later("heir_tea", 2); })
                .choice("ransom", a -> { a.mood(Mood.PEACE); a.earn(35); a.face(-10); })
                .choice("shame", a -> { a.mood(Mood.ENEMY); a.renown(5); a.face(-30); a.feud(10); a.insight(3); })
                .result("ignored", a -> { a.mood(Mood.PEACE); a.face(-3); });
        city("heir_tea", "").clan(HEIR, who(Mood.PEACE)).called().repeats().when(a -> feels(a, Mood.PEACE))
                .choice("drink", a -> { a.respect(1); a.face(6); a.p.heal(20); a.insight(6); if (a.bond().respect >= 3) { a.mood(Mood.FRIEND); friend(a); } else a.later("heir_tea", 3); })
                .choice("spar", a -> a.clash(a.clan, HEIR, 0, 1, "win", "lose"))
                .choice("decline", a -> a.respect(-1))
                .result("win", a -> { won(a, 5); a.respect(2); a.mood(Mood.FRIEND); a.face(6); friend(a); })
                .result("lose", a -> { lost(a); a.respect(2); a.mood(Mood.FRIEND); a.face(8); friend(a); });
        city("heir_friend", "").clan(HEIR, who(Mood.FRIEND)).weight(4).repeats().when(a -> feels(a, Mood.FRIEND))
                .choice("train", a -> { a.body(12); a.progress(12); java.util.Arrays.stream(dev.endlessheavens.technique.Technique.values()).filter(t -> a.cultivation().knows(t)).filter(t -> a.cultivation().mastery(t) > 0).findFirst().ifPresent(t -> a.cultivation().addMastery(t, 12)); })
                .choice("gift", a -> { a.give(a.chance(0.5) ? pills(Pill.HEAVEN_WARD, 1) : pills(Pill.SPIRIT_ASCENT, 1)); a.earn(5); })
                .choice("help", a -> { a.stones(-12); a.face(10); a.renown(3); }, stones(12))
                .result("ignored", a -> a.respect(-1));
        city("heir_enemy", "").clan(DISCIPLE, who(Mood.ENEMY)).weight(5).repeats().when(a -> feels(a, Mood.ENEMY)).sudden(a -> a.assault(Task.Kind.BANDITS, 2, 0.7F, "win", "lose"))
                .result("win", a -> { a.renown(6); a.earn(14); a.insight(4); })
                .result("lose", a -> { a.stones(-20); a.body(6); });
        city("clan_feud", "").clan(DISCIPLE, Scenes::local).weight(4).repeats().when(a -> a.clan != null && a.bond().tier() >= 0)
                .choice("side", a -> a.clash(a.clan.rival(), DISCIPLE, 0, 1.2F, "win", "lose"))
                .choice("other", a -> { a.feud(10); a.face(-10); a.insight(3); })
                .choice("mediate", a -> { a.face(5); a.feud(5); a.renown(8); a.insight(8); }, insight(40))
                .choice("walk", a -> a.renown(-2))
                .result("win", a -> { a.face(12); a.feud(-10); a.renown(4); a.earn(8); })
                .result("lose", a -> { a.face(6); a.feud(-4); a.body(8); });
        city("clan_spar", "").clan(DISCIPLE, Scenes::local).called().repeats()
                .choice("friendly", a -> a.clash(a.clan, DISCIPLE, 0, 0.8F, "win", "lose"))
                .choice("best", a -> a.clash(a.clan, HEIR, 0, 1.1F, "win_best", "lose_best"))
                .choice("later", a -> { })
                .result("win", a -> { a.face(6); a.body(5); })
                .result("lose", a -> { a.face(2); a.body(8); })
                .result("win_best", a -> { a.face(12); a.renown(4); a.body(8); a.respect(1); })
                .result("lose_best", a -> { a.face(4); a.body(12); a.insight(4); });
        // In a secret realm, see HiddenRealms
        city("realm_rival", "").clan(HEIR, Scenes::local).called().repeats().variant(a -> a.mood() == Mood.FRIEND ? "friend" : "")
                .choice("share", a -> a.mood() == Mood.FRIEND, a -> { HiddenRealms.rivalKey(a.p); a.respect(1); })
                .choice("fight", a -> a.mood() != Mood.FRIEND, a -> a.clash(a.clan, HEIR, 0, 1, "win", "lose"))
                .choice("trade", a -> a.mood() != Mood.FRIEND, a -> { a.stones(-25); HiddenRealms.rivalKey(a.p); a.respect(1); }, stones(25))
                .choice("part", a -> { a.insight(3); })
                .result("win", a -> { won(a, 6); HiddenRealms.rivalKey(a.p); if (a.mood() == Mood.UNKNOWN && !ClanLogic.life(a.p).hasRival()) { a.mood(Mood.RIVAL); a.later("heir_rematch", 2); } })
                .result("lose", a -> { lost(a); a.stones(-10); });
    }
    private static void friend(Act a) { a.cultivation().discover("heir_friend"); }

    private static boolean hunted(Act a) { return a.grudge(HOUSE) >= 45 || a.grudge(COURT) >= 40; }
    private static void calmDown(Act a, int by) { a.grudge(a.grudge(HOUSE) >= 45 ? HOUSE : COURT, -by); }
}
