package dev.endlessheavens.cultivation;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.sect.Rank;
import dev.endlessheavens.world.Gate;
import dev.endlessheavens.world.SpiritWorld;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/** Advancements that depend on cultivation. The pictures and texts are made by tools/own.py. */
public final class Milestones {
    /** Set when the sky dragon falls. */
    public static final String DRAGON = "dragon";
    public static final Map<String, Predicate<Cultivation>> ALL = new LinkedHashMap<>();

    static {
        ALL.put("first_breath", c -> c.progress() > 0 || c.level() > 0);
        ALL.put("qi_awakening", c -> c.realm().ordinal() >= 1);
        ALL.put("meridians", c -> c.openMeridians() == Meridian.ALL.length);
        ALL.put("qi_transformation", c -> c.realm().ordinal() >= 2);
        ALL.put("golden_core", c -> c.realm().ordinal() >= 3);
        ALL.put("heavenly_foundation", c -> c.foundations().contains(Foundation.HEAVENLY));
        ALL.put("gate", c -> c.hasDiscovered(Gate.OPENED));
        ALL.put("spirit_world", c -> c.hasDiscovered(SpiritWorld.ARRIVED));
        ALL.put("nascent_soul", c -> c.realm().ordinal() >= 4);
        ALL.put("domain_lord", c -> c.realm().ordinal() >= 5);
        ALL.put("saint", c -> c.realm().atLeast(Realm.SAINT));
        ALL.put("world_creator", c -> c.realm().atLeast(Realm.WORLD_CREATOR));
        ALL.put("open_heaven", c -> c.hasDiscovered(dev.endlessheavens.open.OpenHeaven.ARRIVED));
        ALL.put("all_laws", c -> c.hasDiscovered(dev.endlessheavens.open.OpenHeaven.ALL_LAWS));
        ALL.put("world_grown", c -> c.hasDiscovered(dev.endlessheavens.open.InnerWorld.GROWN));
        ALL.put("star_sea", c -> c.hasDiscovered(dev.endlessheavens.star.StarSea.ARRIVED));
        ALL.put("star_kinds", c -> c.hasDiscovered(dev.endlessheavens.star.StarSea.ALL_KINDS));
        ALL.put("array", c -> c.hasDiscovered("array_made"));
        ALL.put("portal", c -> c.hasDiscovered("portal_used"));
        ALL.put("rift", c -> c.hasDiscovered(dev.endlessheavens.rift.Rift.LEFT));
        ALL.put("city_job", c -> c.hasDiscovered("city_job"));
        ALL.put("festival", c -> c.hasDiscovered("festival"));
        ALL.put("own_house", c -> c.hasDiscovered("own_house"));
        ALL.put("honoured", c -> c.hasDiscovered("honoured"));
        for (String s : new String[] {"disciple", "taught", "master_saved", "intent", "intent_deep", "demon_laid", "badge", "badge_best", "companion", "ride", "companion_grown", "old_herbs", "vein", "tide", "bath", "clan_friend", "clan_kin", "heir_beaten", "heir_friend", dev.endlessheavens.hidden.HiddenRealms.ENTERED, dev.endlessheavens.hidden.HiddenRealms.HEART, "hidden_all", "traveller", "fireside", "road_duel", "escort", "met_master", "among_the_ten"}) ALL.put(s, c -> c.hasDiscovered(s));
        ALL.put("dragon", c -> c.hasDiscovered(DRAGON));
        ALL.put("tested", Cultivation::isTested);
        ALL.put("heaven_root", c -> c.isTested() && c.grade() == RootGrade.HEAVEN);
        ALL.put("constitution", c -> c.isTested() && c.constitution().isSpecial() && Constitution.step(c.body()) > 0);
        ALL.put("proved", c -> c.hasDiscovered(RootTest.PROVED));
        ALL.put("sect", c -> c.standing.sect != null);
        ALL.put("core_disciple", c -> c.standing.sect != null && c.standing.rank.ordinal() >= Rank.CORE.ordinal());
        for (String s : new String[] {"sect_leader", "treasure_found", "small_world", "divine_beast"}) ALL.put(s, c -> c.hasDiscovered(s));
        ALL.put("own_sect", c -> c.standing.own != null);
        ALL.put("great_sect", c -> c.standing.own != null && c.standing.own.getInt("level") >= OwnSect.MAX_LEVEL);
    }

    private Milestones() {}

    static void check(ServerPlayer p, Cultivation c) {
        ALL.forEach((name, reached) -> {
            if (!reached.test(c)) return;
            AdvancementHolder advancement = p.server.getAdvancements().get(EndlessHeavens.id("path/" + name));
            if (advancement != null && !p.getAdvancements().getOrStartProgress(advancement).isDone()) p.getAdvancements().award(advancement, "reached");
        });
    }
}
