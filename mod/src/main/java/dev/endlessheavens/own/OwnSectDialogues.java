package dev.endlessheavens.own;

import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.entity.Disciple;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.craft.Cost;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** The pages of the sect banner and of disciples. */
public final class OwnSectDialogues {
    private static final int PER_PAGE = 6;

    private OwnSectDialogues() {}

    private static Component text(String key, Object... args) { return Component.translatable("dialogue.endlessheavens.own." + key, args); }
    private static Page page(String key, Object... args) { return new Page(text(key, args)); }
    private static boolean leads(ServerPlayer p, OwnSect s) { return s.leader.equals(p.getUUID()); }
    /** The sect may have ended, or the player left it, while the page was open. */
    private static boolean gone(ServerPlayer p, OwnSect s) { return OwnSects.of(p) != s; }

    public static void banner(ServerPlayer p, BlockPos pos) {
        OwnSect s = OwnSects.at(p.serverLevel(), pos);
        if (s == null) return;
        Dialogue.open(p, null, s.displayName(), s.members.containsKey(p.getUUID()) ? start(p, s) : page("visitor", s.displayName(), s.members.get(s.leader), s.level()).leave());
    }

    @Nullable
    private static Page start(ServerPlayer p, OwnSect s) {
        if (gone(p, s)) return null;
        Page page = page("start", s.level(), s.fame, s.nextFame() == 0 ? "-" : s.nextFame(), s.pupils.size(), s.capacity(), s.stones, s.herbs);
        page.option(text("disciples"), !s.pupils.isEmpty(), q -> disciples(q, s, 0));
        if (leads(p, s)) {
            page.option(text("recruit"), true, q -> recruit(q, s));
            page.option(text("halls"), true, q -> halls(q, s));
        }
        page.option(text("storehouse"), true, q -> storehouse(q, s));
        if (s.halls.contains(Hall.LIBRARY)) page.option(text(OwnSects.studied(p, s) ? "studied" : "study"), !OwnSects.studied(p, s), q -> {
            OwnSects.study(q, s);
            return start(q, s);
        });
        page.option(text("horn"), OwnSects.canRaid(p, s), q -> {
            if (!gone(q, s) && OwnSects.canRaid(q, s)) OwnSects.startRaid(q, s);
            return null;
        });
        if (leads(p, s)) page.option(text("more"), true, q -> more(q, s));
        else page.option(text("quit"), true, q -> {
            OwnSects.leave(q);
            return null;
        });
        return page.leave();
    }

    private static Page back(Page page, OwnSect s) { return page.option("option.back", q -> start(q, s)); }

    // --- Disciples ---

    private static Page disciples(ServerPlayer p, OwnSect s, int from) {
        Page page = page("disciples.text");
        for (int i = from; i < Math.min(s.pupils.size(), from + PER_PAGE); i++) {
            Pupil pupil = s.pupils.get(i);
            page.option(text("disciple", pupil.name, pupil.realm.displayName(), pupil.job.displayName()), true, q -> disciple(q, s, pupil, true));
        }
        if (s.pupils.size() > PER_PAGE) page.option(text("next"), true, q -> disciples(q, s, from + PER_PAGE < s.pupils.size() ? from + PER_PAGE : 0));
        return back(page, s);
    }

    public static void talk(ServerPlayer p, Disciple d) {
        OwnSect s = OwnSects.byId(p.server, d.sectId());
        Pupil pupil = s == null ? null : s.pupil(d.pupilId());
        if (pupil == null) return;
        Dialogue.open(p, d, d.getName(), s.members.containsKey(p.getUUID()) ? disciple(p, s, pupil, false) : page("pupil.stranger", s.displayName()).leave());
    }

    @Nullable
    private static Page disciple(ServerPlayer p, OwnSect s, Pupil pupil, boolean list) {
        if (gone(p, s) || s.pupil(pupil.id) == null) return null;
        long now = p.server.overworld().getGameTime();
        Page page = now < pupil.hurtUntil ? page("pupil.hurt", pupil.name, (pupil.hurtUntil - now) / 1200 + 1)
                : page("pupil", pupil.realm.displayName(), (int) pupil.xp, pupil.realm.isLast() ? "-" : pupil.needed(), pupil.talentName(), pupil.job.displayName());
        boolean taught = pupil.lastTaught == OwnSects.day(p.server);
        page.option(text(taught ? "taught" : "teach"), !taught, q -> {
            if (!gone(q, s) && !OwnSects.teach(q, s, pupil)) q.displayClientMessage(Component.translatable("message.endlessheavens.not_enough_qi"), true);
            return disciple(q, s, pupil, list);
        });
        if (leads(p, s)) {
            for (Pupil.Job job : Pupil.Job.values()) {
                if (job == pupil.job) continue;
                page.option(text("job", job.displayName(), Component.translatable("job.endlessheavens." + job.name().toLowerCase(java.util.Locale.ROOT) + ".text")), job != Pupil.Job.FOLLOW || OwnSects.canFollow(s), q -> {
                    if (gone(q, s) || job == Pupil.Job.FOLLOW && !OwnSects.canFollow(s)) return null;
                    pupil.job = job;
                    OwnSects.changed(q.server, s);
                    return disciple(q, s, pupil, list);
                });
            }
            page.option(text("dismiss"), true, q -> page("dismiss.sure", pupil.name).option(text("dismiss.yes"), true, r -> {
                if (gone(r, s)) return null;
                s.pupils.remove(pupil);
                OwnSects.changed(r.server, s);
                return list ? start(r, s) : null;
            }).option("option.back", r -> disciple(r, s, pupil, list)));
        }
        return list ? page.option("option.back", q -> disciples(q, s, 0)) : page.leave();
    }

    private static Page recruit(ServerPlayer p, OwnSect s) {
        Pupil a = OwnSects.applicant(p.server, s);
        if (a == null) return back(page("recruit.none"), s);
        int price = OwnSects.price(a);
        boolean room = s.pupils.size() < s.capacity();
        return back(page("recruit.text", a.name, a.talentName()).option(room ? text("recruit.yes", price) : text("recruit.full"), room && s.stones >= price, q -> {
            if (!gone(q, s)) OwnSects.answer(q.server, s, a, true);
            return recruit(q, s);
        }).option(text("recruit.no"), true, q -> {
            if (!gone(q, s)) OwnSects.answer(q.server, s, a, false);
            return recruit(q, s);
        }), s);
    }

    // --- Halls and stores ---

    private static Page halls(ServerPlayer p, OwnSect s) {
        Page page = page("halls.text", s.stones);
        for (Hall hall : Hall.values()) {
            ItemStack plan = new ItemStack(ModItems.BLUEPRINTS.get(hall).get());
            boolean built = s.halls.contains(hall);
            page.option(built ? text("hall.built", hall.displayName()) : s.level() < hall.level ? text("hall.level", hall.displayName(), hall.level) : text("hall.buy", hall.displayName(), hall.cost),
                    !built && s.level() >= hall.level && s.stones >= hall.cost, plan, q -> {
                if (gone(q, s) || s.stones < hall.cost || s.halls.contains(hall)) return null;
                s.stones -= hall.cost;
                SectLogic.give(q, plan.copy());
                OwnSects.changed(q.server, s);
                return back(page("hall.bought", hall.displayName()), s);
            });
        }
        return back(page, s);
    }

    private static Page storehouse(ServerPlayer p, OwnSect s) {
        Page page = page("storehouse.text", s.stones, s.herbs);
        int carried = p.getInventory().countItem(ModItems.SPIRIT_STONE.get());
        for (int amount : new int[] {5, 64}) page.option(text("deposit", Math.min(amount, Math.max(carried, 1))), carried >= (amount == 5 ? 5 : 1), q -> {
            int give = Math.min(amount, q.getInventory().countItem(ModItems.SPIRIT_STONE.get()));
            if (gone(q, s)) return null;
            Cost.take(q, ModItems.SPIRIT_STONE.get(), give);
            s.stones += give;
            OwnSects.changed(q.server, s);
            return storehouse(q, s);
        });
        if (leads(p, s)) page.option(text("withdraw", Math.min(16, s.stones)), s.stones > 0, q -> {
            int take = Math.min(16, s.stones);
            if (gone(q, s) || take == 0) return null;
            s.stones -= take;
            SectLogic.give(q, new ItemStack(ModItems.SPIRIT_STONE.get(), take));
            OwnSects.changed(q.server, s);
            return storehouse(q, s);
        });
        page.option(text("herbs", Math.min(8, s.herbs)), s.herbs > 0, q -> {
            int take = Math.min(8, s.herbs);
            if (gone(q, s)) return null;
            s.herbs -= take;
            for (int i = 0; i < take; i++) SectLogic.give(q, new ItemStack(ModBlocks.HERBS.get(q.getRandom().nextInt(ModBlocks.HERBS.size())).get()));
            OwnSects.changed(q.server, s);
            return storehouse(q, s);
        });
        return back(page, s);
    }

    // --- Members and the end ---

    private static Page more(ServerPlayer p, OwnSect s) {
        Page page = page("more.text", String.join(", ", s.members.values()));
        List<ServerPlayer> guests = p.serverLevel().getPlayers(q -> q != p && q.distanceToSqr(p) < 12 * 12 && OwnSects.of(q) == null && SectLogic.get(q).sect == null);
        for (ServerPlayer guest : guests.subList(0, Math.min(4, guests.size()))) {
            page.option(text("invite", guest.getDisplayName()), true, q -> {
                Dialogue.open(guest, null, s.displayName(), page("invited", q.getDisplayName(), s.displayName()).option(text("invited.yes"), true, g -> {
                    OwnSects.join(g, s);
                    return null;
                }).option(text("invited.no"), true, g -> null));
                return page("invite.sent", guest.getDisplayName()).leave();
            });
        }
        for (var member : List.copyOf(s.members.entrySet())) {
            UUID id = member.getKey();
            if (!id.equals(s.leader) && s.members.size() <= 6) page.option(text("expel", member.getValue()), true, q -> {
                if (gone(q, s) || !leads(q, s)) return null;
                ServerPlayer online = q.server.getPlayerList().getPlayer(id);
                if (online != null) OwnSects.leave(online);
                else s.members.remove(id);
                OwnSects.changed(q.server, s);
                return more(q, s);
            });
        }
        page.option(text("robes"), true, q -> {
            s.color = (s.color + 1) % OwnSect.COLORS.length;
            OwnSects.changed(q.server, s);
            return page("robes.changed", s.displayName()).option(text("robes"), true, r -> { s.color = (s.color + 1) % OwnSect.COLORS.length; OwnSects.changed(r.server, s); return more(r, s); }).option("option.back", r -> start(r, s));
        });
        page.option(text("dissolve"), true, q -> page("dissolve.sure", s.displayName()).option(text("dissolve.yes"), true, r -> {
            if (gone(r, s) || !leads(r, s)) return null;
            ServerLevel level = r.server.getLevel(s.world);
            OwnSects.dissolve(level, s);
            level.removeBlock(s.centre, false);
            SectLogic.give(r, new ItemStack(ModBlocks.SECT_BANNER.get()));
            return null;
        }).option("option.back", r -> start(r, s)));
        return back(page, s);
    }
}
