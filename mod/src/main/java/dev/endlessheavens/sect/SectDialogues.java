package dev.endlessheavens.sect;

import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.RootTest;
import dev.endlessheavens.entity.SectMember;
import dev.endlessheavens.world.Gate;
import dev.endlessheavens.world.SpiritWorld;
import dev.endlessheavens.sect.Dialogue.Page;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** What the people of the sects say. */
public final class SectDialogues {
    private static final int CHATTER = 4;

    private SectDialogues() {}

    private static Component text(String key, Object... args) { return Component.translatable("dialogue.endlessheavens." + key, args); }

    public static void talk(ServerPlayer p, SectMember npc) {
        Component name = Component.empty().append(npc.getName()).append(", ").append(npc.getRole().displayName());
        Dialogue.open(p, npc, name, start(p, npc));
    }

    private static Page start(ServerPlayer p, SectMember npc) {
        Standing s = SectLogic.get(p);
        Sect sect = npc.getSect();
        if (s.reputation(sect) <= -30) return Page.of("unwelcome").leave();
        return switch (npc.getRole()) {
            case DISCIPLE -> disciple(p, npc, s);
            case ELDER -> s.sect == sect ? member(p, npc, s) : stranger(p, npc, s);
            case MASTER -> master(p, npc, s);
        };
    }

    // --- Disciples ---

    private static Page disciple(ServerPlayer p, SectMember npc, Standing s) {
        String mood = RootTest.mood(CultivationLogic.get(p));
        boolean gossip = !mood.isEmpty() && !mood.equals("plain") && p.getRandom().nextInt(3) == 0;
        Page page = gossip ? Page.of("root.disciple." + mood + "." + p.getRandom().nextInt(2))
                : Page.of(npc.getSect().getSerializedName() + ".chat." + Math.floorMod(npc.getUUID().hashCode() + p.tickCount / 600, CHATTER));
        if (s.duel == null && s.endurance == null) page.option("option.spar", q -> {
            SectLogic.startDuel(q, npc, Standing.Stake.SPAR, 0);
            return null;
        });
        return page.leave();
    }

    // --- Elders and strangers ---

    private static Page stranger(ServerPlayer p, SectMember npc, Standing s) {
        Sect sect = npc.getSect();
        String mood = RootTest.mood(CultivationLogic.get(p));
        boolean free = s.sect == null && s.own == null;
        // Above the sealed gate nobody is impressed by a good root.
        boolean favoured = free && !sect.isAbove() && RootTest.isFavoured(CultivationLogic.get(p)), scorned = free && mood.equals("waste");
        Page page = favoured || scorned || free && mood.equals("proved") || free && mood.equals("earth") && !sect.isAbove()
                ? Page.of("root.elder." + mood, sect.displayName()) : Page.of(sect.getSerializedName() + ".greeting", sect.displayName());
        page.option("option.about", q -> Page.of(sect.getSerializedName() + ".about").option("option.back", r -> start(r, npc)).leave());
        if (s.mission != null && s.mission.trial && s.mission.sect.equals(sect.getSerializedName())) {
            SectLogic.updateGathering(p);
            page.option(s.mission.isDone() ? text("option.trial_done") : text("option.trial_waiting", s.mission.describe(true)), s.mission.isDone(), q -> {
                SectLogic.finishTrial(q, sect);
                return start(q, npc);
            });
        } else if (s.own != null) {
            page.option(text("option.own_sect"), false, q -> null);
        } else if (scorned) {
            page.option(text("option.join_scorned"), false, q -> null);
            challenge(page, npc, s);
        } else if (favoured) {
            page.option("option.join_favoured", q -> {
                SectLogic.joinFavoured(q, sect);
                return start(q, npc);
            });
        } else if (s.sect == null) {
            page.option("option.join", q -> Page.of(sect.getSerializedName() + ".trial").option("option.accept_trial", r -> {
                SectLogic.startTrial(r, npc);
                return null;
            }).option("option.back", r -> start(r, npc)));
        } else {
            page.option(text("option.other_sect", s.sect.displayName()), false, q -> null);
        }
        return page.leave();
    }

    /** A duel that makes everybody forget a waste root. */
    private static void challenge(Page page, SectMember npc, Standing s) {
        page.option(text("option.challenge_best"), s.duel == null, q -> {
            SectLogic.startDuel(q, npc, Standing.Stake.PROVE, 0);
            return null;
        });
    }

    // --- Elders and their own disciples ---

    private static Page member(ServerPlayer p, SectMember npc, Standing s) {
        boolean scorned = RootTest.mood(CultivationLogic.get(p)).equals("waste");
        Page page = Page.of(scorned ? "root.elder.member_waste" : "elder.member", s.rank.displayName(), s.contribution);
        if (scorned) challenge(page, npc, s);
        SectLogic.updateGathering(p);
        if (s.mission == null) page.option("option.mission", q -> missions(q, npc));
        else if (s.mission.isDone()) page.option(text("option.turn_in", s.mission.reward), true, q -> {
            SectLogic.turnIn(q);
            return start(q, npc);
        });
        else page.option(text("option.abandon", s.mission.describe(true)), true, q -> {
            SectLogic.abandon(q);
            return start(q, npc);
        });
        page.option("option.library", q -> library(q, npc));
        page.option("option.pill_hall", q -> pillHall(q, npc));
        String problem = SectLogic.promotionProblem(p);
        if (!"highest".equals(problem)) {
            Rank next = s.rank.next();
            Component label = problem == null ? text("option.promotion", next.displayName())
                    : problem.equals("contribution") ? text("option.promotion_contribution", next.displayName(), s.earned, next.contribution)
                    : text("option.promotion_realm", next.displayName(), next.realm().displayName());
            page.option(label, problem == null, q -> {
                if (SectLogic.promotionProblem(q) != null) return null;
                if (s.rank == Rank.SERVANT) {
                    SectLogic.promote(q);
                    return start(q, npc);
                }
                SectLogic.startDuel(q, npc, Standing.Stake.PROMOTION, 0);
                return null;
            });
        }
        if (s.rank.ordinal() >= Rank.INNER.ordinal() && SectLogic.enemy(p) != null && s.endurance == null && SectLogic.day(p) - s.lastRaid >= 2) {
            page.option("option.raid", q -> {
                SectLogic.startRaid(q);
                return null;
            });
        }
        boolean stipend = s.lastStipend < SectLogic.day(p);
        page.option(text(stipend ? "option.stipend" : "option.stipend_taken"), stipend, q -> {
            SectLogic.collectStipend(q);
            return start(q, npc);
        });
        page.option("option.quit", q -> Page.of("elder.quit").option("option.quit_yes", r -> {
            SectLogic.leave(r);
            return null;
        }).option("option.back", r -> start(r, npc)));
        return page.leave();
    }

    private static Page missions(ServerPlayer p, SectMember npc) {
        Page page = Page.of("elder.missions");
        for (Mission m : SectLogic.offers(p)) {
            page.option(text("option.mission_reward", m.describe(false), m.reward), true, q -> {
                SectLogic.accept(q, m);
                return Page.of(m.type == Mission.Type.HUNT ? "elder.hunt" : "elder.accepted").leave();
            });
        }
        return page.option("option.back", q -> start(q, npc));
    }

    private static Page library(ServerPlayer p, SectMember npc) {
        Standing s = SectLogic.get(p);
        Page page = Page.of("elder.library", s.contribution);
        for (Sect.Lesson l : npc.getSect().library) {
            boolean known = l.technique() != null ? CultivationLogic.get(p).knows(l.technique()) : CultivationLogic.get(p).manual() == l.manual();
            boolean ranked = s.rank.ordinal() >= l.rank();
            Component label = known ? text("option.known", l.displayName()) : ranked ? text("option.buy", l.displayName(), l.cost())
                    : text("option.locked", l.displayName(), Rank.values()[l.rank()].displayName());
            page.option(label, !known && ranked && s.contribution >= l.cost(), l.asItem(), q -> {
                SectLogic.buy(q, l);
                return library(q, npc);
            });
        }
        return page.option("option.back", q -> start(q, npc));
    }

    private static Page pillHall(ServerPlayer p, SectMember npc) {
        Standing s = SectLogic.get(p);
        Page page = Page.of("elder.pill_hall", s.contribution);
        Pill[] pills = {Pill.HEALING, Pill.QI_GATHERING, Pill.CLEAR_MIND, Pill.BODY_TEMPERING, Pill.HEAVEN_WARD};
        int[] prices = {12, 12, 15, 20, 45};
        for (int i = 0; i < pills.length; i++) {
            ItemStack stack = pills[i].stack(s.rank == Rank.CORE ? Quality.FINE : Quality.COMMON, 1);
            int price = prices[i];
            page.option(text("option.buy", stack.getHoverName(), price), s.contribution >= price, stack, q -> {
                if (s.contribution >= price) {
                    s.contribution -= price;
                    CultivationLogic.get(q).markChanged();
                    SectLogic.give(q, stack.copy());
                }
                return pillHall(q, npc);
            });
        }
        return page.option("option.back", q -> start(q, npc));
    }

    // --- The sect master ---

    private static Page master(ServerPlayer p, SectMember npc, Standing s) {
        Sect sect = npc.getSect();
        if (s.sect != sect) return Page.of("master.stranger").leave();
        if (s.rank == Rank.SERVANT) return Page.of("master.servant").leave();
        Page page = Page.of(sect.getSerializedName() + ".master");
        long days = s.lastTournament + SectLogic.TOURNAMENT_PAUSE_DAYS - SectLogic.day(p);
        page.option(days <= 0 ? text("option.tournament") : text("option.tournament_wait", days), days <= 0 && s.duel == null, q -> {
            s.lastTournament = SectLogic.day(q);
            SectLogic.startDuel(q, npc, Standing.Stake.TOURNAMENT, 0);
            return null;
        });
        if (s.rank.ordinal() >= Rank.INNER.ordinal()) page.option("option.advice", q -> {
            String problem = CultivationLogic.breakthroughProblem(CultivationLogic.get(q));
            return new Page(Component.translatable("message.endlessheavens." + (problem == null ? "ready" : problem))).option("option.back", r -> start(r, npc)).leave();
        });
        if (CultivationLogic.get(p).realm().ordinal() >= Realm.GOLDEN_CORE.ordinal() && !SpiritWorld.is(p.level())) page.option("option.gate", q -> Page.of(Gate.track(q) ? "master.gate" : "letter.nothing").leave());
        return page.leave();
    }

    // --- The letter that points the way ---

    public static void letter(ServerPlayer p) {
        Page page = Page.of(SpiritWorld.is(p.level()) ? "letter.above" : "letter");
        boolean above = SpiritWorld.is(p.level());
        for (Sect sect : Sect.values()) {
            if (sect.isAbove() != above) continue;
            page.option(text("option.seek", sect.displayName(), text(sect.getSerializedName() + ".style")), true, q -> {
                if (SectLogic.home(q, sect)) return Page.of("letter.tracking", sect.displayName()).leave();
                return Page.of("letter.nothing").option("option.back", r -> { letter(r); return null; }).leave();
            });
        }
        String city = above ? "sky_city" : "great_city";
        page.option("option.ask_city", q -> SectLogic.find(q, net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, dev.endlessheavens.EndlessHeavens.id(city)), "place.endlessheavens." + city)
                ? Page.of("letter.tracking", Component.translatable("place.endlessheavens." + city)).leave() : Page.of("letter.nothing").leave());
        if (!above && CultivationLogic.get(p).realm().ordinal() >= Realm.GOLDEN_CORE.ordinal()) page.option("option.seek_gate", q -> Page.of(Gate.track(q) ? "letter.gate" : "letter.nothing").leave());
        if (SectLogic.get(p).tracked != null) page.option("option.stop_tracking", q -> {
            SectLogic.track(q, null, "");
            return null;
        });
        Dialogue.open(p, null, Component.translatable("item.endlessheavens.sect_letter"), page.leave());
    }
}
