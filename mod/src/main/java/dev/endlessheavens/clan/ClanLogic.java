package dev.endlessheavens.clan;

import dev.endlessheavens.Config;
import dev.endlessheavens.array.ArrayKind;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.city.Job;
import dev.endlessheavens.city.Jobs;
import dev.endlessheavens.clan.ClanLife.Bond;
import dev.endlessheavens.clan.ClanLife.Mood;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.TalismanItem;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.craft.WeaponSoul;
import dev.endlessheavens.craft.Workshop;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.hidden.HiddenRealms;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.sect.Trading.Offer;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.story.StoryLogic;
import dev.endlessheavens.technique.Technique;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** What the great families think of somebody, and what they do for those they like. */
public final class ClanLogic {
    /** What can be done once a day, one bit each. The wares of the store come after these. */
    static final int GIFT = 0, COMMISSION = 1, LESSON = 2, SPAR = 3, STIPEND = 4, INCENSE = 5, WARE = 6;

    private ClanLogic() {}

    public static ClanLife life(ServerPlayer p) { return CultivationLogic.get(p).clans; }
    public static Bond bond(ServerPlayer p, Clan clan) { return life(p).bond(clan); }
    private static void changed(ServerPlayer p) { CultivationLogic.get(p).markChanged(); }
    public static Component tierName(int tier) { return Component.translatable("clan.endlessheavens.tier." + tier); }
    /** Everything costs more for those who have more. */
    private static int priced(ServerPlayer p, int stones) { return Math.round(stones * (1 + 0.5F * Realm.of(p).ordinal())); }

    private static boolean isDone(ServerPlayer p, Clan clan, int what) {
        Bond b = bond(p, clan);
        return b.day == CityLogic.day(p) && (b.done & 1 << what) != 0;
    }
    private static void mark(ServerPlayer p, Clan clan, int what) {
        Bond b = bond(p, clan);
        if (b.day != CityLogic.day(p)) {
            b.day = CityLogic.day(p);
            b.done = 0;
        }
        b.done |= 1 << what;
        changed(p);
    }

    // --- Face ---

    /** Whoever does much for one family is noticed by the one that hates it. */
    public static void addFace(ServerPlayer p, Clan clan, int amount) {
        change(p, clan, amount);
        if (amount >= 6 && bond(p, clan).tier() >= 2) change(p, clan.rival(), -amount / 3);
    }

    private static void change(ServerPlayer p, Clan clan, int amount) {
        if (amount == 0) return;
        Bond b = bond(p, clan);
        int before = b.tier();
        b.face = Math.clamp(b.face + amount, ClanLife.LOWEST, ClanLife.HIGHEST);
        changed(p);
        int now = b.tier();
        if (now == before) return;
        p.sendSystemMessage(Component.translatable(now > before ? "message.endlessheavens.clan_up" : "message.endlessheavens.clan_down", clan.displayName(), tierName(now)).withStyle(now > before ? ChatFormatting.GOLD : ChatFormatting.RED));
        while (b.best < now) reward(p, clan, ++b.best);
    }

    /** A family shows whom it has come to value. */
    private static void reward(ServerPlayer p, Clan clan, int tier) {
        int stones = priced(p, new int[] {5, 20, 45, 120}[tier - 1]);
        ItemStack gift = switch (tier) {
            case 1 -> Pill.HEALING.stack(Quality.FINE, 2);
            case 2 -> specialty(clan);
            case 3 -> ModItems.scroll(clan == Clan.YE || clan == Clan.GUAN ? Technique.SWORD_RAIN : Technique.PETAL_BLADES);
            default -> heirloom(clan);
        };
        p.sendSystemMessage(Component.translatable("message.endlessheavens.clan_gift." + tier, clan.displayName(), stones, Component.empty().append(gift.getCount() > 1 ? gift.getCount() + " \u00d7 " : "").append(gift.getHoverName())).withStyle(ChatFormatting.YELLOW));
        Purse.give(p, stones);
        SectLogic.give(p, gift);
        if (tier == 2) CultivationLogic.get(p).discover("clan_friend");
        if (tier == 4) CultivationLogic.get(p).discover("clan_kin");
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6F, 1);
    }

    /** The best that the hands of this family make. */
    static ItemStack specialty(Clan clan) {
        return switch (clan) {
            case SHEN -> Pill.MARROW_CLEANSING.stack(Quality.FINE, 1);
            case DU -> Pill.BONE_FORGING.stack(Quality.FINE, 1);
            case GUAN -> forged(WeaponItem.Kind.SABER, 1, 12);
            case YE -> ModItems.scroll(Technique.SWORD_WAVE);
            case JIN -> new ItemStack(ModItems.MIDDLE_STONE.get(), 6);
            case LU -> Quality.FINE.on(ArrayKind.TELEPORT.stack());
        };
    }

    /** A weapon that has been in the family for longer than the family likes to say. */
    public static ItemStack heirloom(Clan clan) {
        ItemStack s = forged(clan.weapon, 3, 40);
        s.set(ModItems.QUALITY.get(), Quality.HEAVENLY);
        s.set(DataComponents.CUSTOM_NAME, Component.translatable("clan.endlessheavens." + clan.id() + ".heirloom").withStyle(x -> x.withItalic(false).withColor(clan.color)));
        return s;
    }
    private static ItemStack forged(WeaponItem.Kind kind, int grade, int growth) {
        ItemStack s = kind.stack();
        s.set(ModItems.SOUL.get(), new WeaponSoul(grade, growth, 1));
        return s;
    }

    /** Somebody has raised a hand against the family. */
    static void struck(ServerPlayer p, ClanMember m) { change(p, m.clan(), -3); }
    static void fallen(ServerPlayer p, ClanMember m) {
        change(p, m.clan(), m.role() == ClanMember.Role.DISCIPLE ? -25 : -45);
        change(p, m.clan().rival(), 4);
        CityLogic.addRepute(p, CityLogic.here(p), -15);
        if (m.role() == ClanMember.Role.HEIR) bond(p, m.clan()).mood = Mood.ENEMY;
        p.sendSystemMessage(Component.translatable("message.endlessheavens.clan_struck", m.clan().displayName()).withStyle(ChatFormatting.RED));
    }

    /** Called by the job itself. */
    public static void commissionDone(ServerPlayer p, Clan clan) { addFace(p, clan, 10); }

    // --- Heirs ---

    /** They train as well. Nobody meets the same heir twice. */
    public static Realm heirRealm(ServerPlayer p, Clan clan, int more) {
        Bond b = bond(p, clan);
        b.power = Math.max(b.power, Realm.of(p).ordinal());
        return Realm.byIndex(Math.min(Realm.of(p).ordinal() + 1, b.power + more));
    }

    // --- Talking ---

    public static Page talk(ServerPlayer p, ClanMember m) {
        Clan clan = m.clan();
        Bond b = bond(p, clan);
        int tier = b.tier();
        if (tier < 0) return hostile(p, clan, m.role());
        return switch (m.role()) {
            case PATRIARCH -> patriarch(p, clan);
            case STEWARD -> steward(p, clan);
            case HEIR -> heir(p, clan);
            case DISCIPLE -> disciple(p, clan, m.getRandom().nextInt(4));
        };
    }

    /** Whoever has insulted a family can still pay, bow, or leave. */
    private static Page hostile(ServerPlayer p, Clan clan, ClanMember.Role role) {
        Page page = Page.of(role == ClanMember.Role.HEIR ? "clan.hostile_heir" : "clan.hostile", clan.displayName());
        if (role == ClanMember.Role.DISCIPLE || role == ClanMember.Role.HEIR) return page.leave();
        int fine = priced(p, 25);
        return page.option(Component.translatable("dialogue.endlessheavens.option.clan_atone", fine), Purse.count(p) >= fine, q -> {
            if (!Purse.take(q, fine)) return null;
            Bond b = bond(q, clan);
            change(q, clan, -b.face);
            return Page.of("clan.atoned", clan.displayName()).leave();
        }).leave();
    }

    private static Page patriarch(ServerPlayer p, Clan clan) {
        Bond b = bond(p, clan);
        int tier = b.tier();
        Page page = Page.of("clan.patriarch." + tier, p.getDisplayName(), clan.displayName(), clan.heir());
        if (b.face == 0 && b.best == 0) page.option("option.clan_greet", q -> {
            addFace(q, clan, 5);
            return Page.of("clan.greeted", clan.displayName(), clan.lore()).option("option.back", x -> patriarch(x, clan)).leave();
        });
        int gift = priced(p, 10);
        if (!isDone(p, clan, GIFT) && b.face > 0) page.option(Component.translatable("dialogue.endlessheavens.option.clan_gift", gift), Purse.count(p) >= gift, q -> {
            if (isDone(q, clan, GIFT) || !Purse.take(q, gift)) return null;
            mark(q, clan, GIFT);
            addFace(q, clan, 5);
            return Page.of("clan.gift", clan.displayName()).option("option.back", x -> patriarch(x, clan)).leave();
        });
        if (tier >= 1 && !isDone(p, clan, LESSON)) {
            int fee = tier >= 3 ? 0 : priced(p, 8);
            page.option(Component.translatable("dialogue.endlessheavens.option.clan_lesson." + clan.id(), fee), Purse.count(p) >= fee, q -> lesson(q, clan, fee));
        }
        if (tier >= 3 && !isDone(p, clan, STIPEND)) page.option("option.clan_stipend", q -> {
            if (isDone(q, clan, STIPEND)) return null;
            mark(q, clan, STIPEND);
            int stones = priced(q, clan == Clan.JIN ? 24 : 14) * (bond(q, clan).tier() - 2);
            Purse.give(q, stones);
            return Page.of("clan.stipend", stones).option("option.back", x -> patriarch(x, clan)).leave();
        });
        if (b.mood == Mood.ENEMY) {
            int price = priced(p, 40);
            page.option(Component.translatable("dialogue.endlessheavens.option.clan_peace", clan.heir(), price), tier >= 1 && Purse.count(p) >= price, q -> {
                if (!Purse.take(q, price)) return null;
                bond(q, clan).mood = Mood.PEACE;
                changed(q);
                return Page.of("clan.peace", clan.heir()).leave();
            });
        }
        return page.option("option.clan_lore", q -> new Page(clan.lore()).option("option.back", x -> patriarch(x, clan)).leave()).leave();
    }

    /** What nobody outside of the family is taught. */
    private static Page lesson(ServerPlayer p, Clan clan, int fee) {
        if (isDone(p, clan, LESSON) || fee > 0 && !Purse.take(p, fee)) return null;
        mark(p, clan, LESSON);
        int tier = bond(p, clan).tier();
        var c = CultivationLogic.get(p);
        switch (clan) {
            case SHEN -> { Workshop.learn(p, Craft.ALCHEMY, 6 + 5 * tier); c.setDeviation(c.deviation() - 25); }
            case DU -> { CultivationLogic.addBody(p, 7 + 4 * tier); CultivationLogic.addDeviation(p, 3); }
            case GUAN -> Workshop.learn(p, Craft.SMITHING, 6 + 5 * tier);
            case YE -> Arrays.stream(Technique.values()).filter(c::knows).filter(t -> t != Technique.QI_PALM && !t.isMovement()).min(java.util.Comparator.comparingDouble(c::mastery)).ifPresentOrElse(t -> c.addMastery(t, 8 + 6 * tier), () -> c.addMastery(Technique.QI_PALM, 8 + 6 * tier));
            case JIN -> CityLogic.addRepute(p, CityLogic.here(p), 2 + tier);
            case LU -> Workshop.learn(p, Craft.ARRAYS, 6 + 5 * tier);
        }
        CultivationLogic.addInsight(p, 4 + 2 * tier);
        changed(p);
        return Page.of("clan.lesson." + clan.id()).option("option.back", x -> patriarch(x, clan)).leave();
    }

    public static Page steward(ServerPlayer p, Clan clan) {
        Bond b = bond(p, clan);
        Spot here = CityLogic.here(p);
        Page page = Page.of("clan.steward." + Math.min(2, b.tier()), clan.displayName(), clan.craft());
        if (here != Spot.NOWHERE) Jobs.handIn(p, here, page);
        if (here != Spot.NOWHERE && !isDone(p, clan, COMMISSION) && life(p).bond(clan).tier() >= 0) page.option("option.clan_work", q -> commission(q, clan, here));
        if (b.tier() >= 1) page.option("option.clan_store", q -> store(q, clan));
        else page.option("option.clan_store_closed", q -> Page.of("clan.store_closed", tierName(1)).option("option.back", x -> steward(x, clan)).leave());
        if (b.tier() >= 2) page.option("option.clan_realm", q -> HiddenRealms.rumour(q).option("option.back", x -> steward(x, clan)).leave());
        return page.leave();
    }

    /** Work that a family does not want to see on the notice board. */
    private static Page commission(ServerPlayer p, Clan clan, Spot here) {
        RandomSource r = RandomSource.create(CityLogic.day(p) * 7919L ^ here.centre().asLong() ^ clan.ordinal() * 31L);
        Job.Type type = r.nextInt(3) == 0 ? (r.nextBoolean() ? Job.Type.BEASTS : Job.Type.BANDITS) : clan.work;
        Job j = Jobs.make(p, here, type, r);
        j.clan = clan.ordinal();
        return new Page(Component.empty().append(Component.translatable("dialogue.endlessheavens.clan.work." + clan.id())).append("\n\n").append(j.describe())
                .append(Component.translatable("job.endlessheavens.pays", j.reward).withStyle(ChatFormatting.GOLD))).option(Component.translatable("dialogue.endlessheavens.option.take_job"), true, new ItemStack(j.icon()), q -> {
            if (isDone(q, clan, COMMISSION)) return null;
            if (CultivationLogic.get(q).city.jobs.size() >= Jobs.MOST) return Page.of("job.too_many", Jobs.MOST).leave();
            mark(q, clan, COMMISSION);
            return Jobs.accept(q, j);
        }).option("option.back", q -> steward(q, clan));
    }

    // --- The store ---

    /** Three things a day, from what this family is known for. The third one is only for friends. */
    static List<Offer> wares(ServerPlayer p, Clan clan) {
        RandomSource r = RandomSource.create(CityLogic.day(p) * 104729L ^ clan.ordinal() * 7L ^ p.getUUID().getLeastSignificantBits());
        List<Offer> plain = new ArrayList<>(), rare = new ArrayList<>();
        switch (clan) {
            case SHEN -> {
                plain.addAll(List.of(new Offer(Pill.HEALING.stack(Quality.FINE, 4), 10), new Offer(Pill.CLEAR_MIND.stack(Quality.FINE, 3), 14), new Offer(Pill.QI_GATHERING.stack(Quality.FINE, 4), 9), new Offer(Pill.HEAVEN_WARD.stack(Quality.FINE, 1), 20)));
                rare.addAll(List.of(new Offer(Pill.MARROW_CLEANSING.stack(Quality.FINE, 1), 70), new Offer(Pill.SPIRIT_ASCENT.stack(Quality.HEAVENLY, 1), 48)));
            }
            case DU -> {
                plain.addAll(List.of(new Offer(Pill.BODY_TEMPERING.stack(Quality.FINE, 3), 15), new Offer(Pill.RAGING_BLOOD.stack(Quality.FINE, 2), 16), new Offer(new ItemStack(ModItems.BEAST_CORE.get(), 4), 14), new Offer(new ItemStack(ModBlocks.HERBS.get(4).get(), 5), 8)));
                rare.addAll(List.of(new Offer(Pill.BONE_FORGING.stack(Quality.FINE, 1), 75), new Offer(forged(WeaponItem.Kind.DAGGER, 1, 20), 45)));
            }
            case GUAN -> {
                for (WeaponItem.Kind k : new WeaponItem.Kind[] {WeaponItem.Kind.SWORD, WeaponItem.Kind.SABER, WeaponItem.Kind.SPEAR, WeaponItem.Kind.GLAIVE}) plain.add(new Offer(forged(k, 0, 10), 22));
                plain.add(new Offer(dev.endlessheavens.craft.RobeItem.found(r, 0, 10), 20));
                rare.add(new Offer(dev.endlessheavens.craft.RobeItem.found(r, 2, 30), 70));
                rare.addAll(List.of(new Offer(forged(WeaponItem.Kind.HAMMER, 2, 30), 80), new Offer(forged(WeaponItem.Kind.SWORD, 2, 30), 80)));
            }
            case YE -> {
                plain.addAll(List.of(new Offer(ModItems.scroll(Technique.SWORD_WAVE), 18), new Offer(ModItems.scroll(Technique.NEEDLE_RAIN), 20), new Offer(new ItemStack(ModItems.IRON_JIAN.get()), 8), new Offer(Pill.RAGING_BLOOD.stack(Quality.COMMON, 2), 12)));
                rare.addAll(List.of(new Offer(ModItems.scroll(Technique.SWORD_RAIN), 85), new Offer(ModItems.scroll(Technique.SWORD_ARRAY), 95)));
            }
            case JIN -> {
                plain.addAll(List.of(new Offer(new ItemStack(ModItems.BEAST_CORE.get(), 5), 15), new Offer(Pill.HEAVEN_WARD.stack(Quality.COMMON, 1), 13), new Offer(new ItemStack(net.minecraft.world.item.Items.DIAMOND, 2), 14), new Offer(new ItemStack(ModItems.SKY_LANTERN.get(), 6), 4)));
                rare.addAll(List.of(new Offer(new ItemStack(ModItems.VOID_SHARD.get(), 3), 55), new Offer(new ItemStack(ModBlocks.FORMATION_CORE.get()), 32), new Offer(dev.endlessheavens.sect.Trading.treasure(r, 1, null).item(), 50)));
            }
            case LU -> {
                for (TalismanItem.Kind k : TalismanItem.Kind.values()) plain.add(new Offer(Quality.FINE.on(new ItemStack(ModItems.TALISMANS.get(k).get(), 2)), 14));
                rare.addAll(List.of(new Offer(Quality.FINE.on(ArrayKind.GATHERING.stack()), 40), new Offer(Quality.FINE.on(ArrayKind.TELEPORT.stack()), 60), new Offer(new ItemStack(ModItems.SEALING_SCRIPT.get(), 3), 22)));
            }
        }
        List<Offer> today = new ArrayList<>();
        for (int i = 0; i < 2; i++) today.add(plain.remove(r.nextInt(plain.size())));
        today.add(rare.get(r.nextInt(rare.size())));
        return today;
    }

    private static Page store(ServerPlayer p, Clan clan) {
        List<Offer> wares = wares(p, clan);
        int tier = bond(p, clan).tier();
        Page page = Page.of("clan.store", clan.displayName(), Purse.count(p));
        for (int i = 0; i < wares.size(); i++) {
            if (isDone(p, clan, WARE + i)) continue;
            int n = i;
            Offer o = wares.get(i);
            int price = Math.max(1, o.price() * (100 - 6 * (tier - 1)) / 100);
            boolean allowed = i < 2 || tier >= 2;
            Component name = Component.empty().append(o.item().getCount() > 1 ? o.item().getCount() + " \u00d7 " : "").append(o.item().getHoverName());
            page.option(allowed ? Component.translatable("dialogue.endlessheavens.option.clan_buy", name, price) : Component.translatable("dialogue.endlessheavens.option.clan_later", name, tierName(2)), allowed && Purse.count(p) >= price, o.item(), q -> {
                if (isDone(q, clan, WARE + n) || !Purse.take(q, price)) return null;
                mark(q, clan, WARE + n);
                SectLogic.give(q, o.item().copy());
                q.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1);
                return store(q, clan);
            });
        }
        return page.option("option.back", q -> steward(q, clan)).leave();
    }

    // --- The young ones ---

    private static Page heir(ServerPlayer p, Clan clan) {
        Bond b = bond(p, clan);
        String mood = b.mood.name().toLowerCase(java.util.Locale.ROOT);
        if (b.mood == Mood.RIVAL) mood += b.wins > b.losses ? ".beaten" : b.losses > b.wins ? ".proud" : ".even";
        Page page = Page.of("clan.heir." + mood, p.getDisplayName(), clan.displayName(), clan.rival().displayName());
        // Nobody has to wait in the street for the first quarrel
        if (Config.STORY.get() && b.mood == Mood.UNKNOWN && !life(p).hasRival() && StoryLogic.isFree(p)) page.option("option.clan_provoke", q -> StoryLogic.open(q, "heir_meet", clan));
        return page.leave();
    }

    private static Page disciple(ServerPlayer p, Clan clan, int line) {
        Page page = Page.of("clan.disciple." + line, clan.displayName(), clan.heir(), clan.rival().displayName());
        if (Config.STORY.get() && !isDone(p, clan, SPAR) && StoryLogic.isFree(p)) page.option("option.clan_spar", q -> {
            mark(q, clan, SPAR);
            return StoryLogic.open(q, "clan_spar", clan);
        });
        return page.leave();
    }

    /** The tablets of those who came before. */
    static Page tablet(ServerPlayer p, Clan clan) {
        Page page = new Page(Component.empty().append(clan.displayName().withStyle(ChatFormatting.BOLD)).append("\n\n").append(clan.lore()));
        if (bond(p, clan).tier() >= 0 && !isDone(p, clan, INCENSE)) page.option("option.clan_incense", q -> {
            if (isDone(q, clan, INCENSE)) return null;
            mark(q, clan, INCENSE);
            addFace(q, clan, 2);
            CultivationLogic.addInsight(q, 2);
            return Page.of("clan.incense").leave();
        });
        return page.leave();
    }

    // --- In the street ---

    /** What the people of a town say about the family that lives there. */
    public static Page gossip(ServerPlayer p, Spot here) {
        Clan clan = Clan.of(here);
        if (clan == null) return Page.of("clan.none").leave();
        Page page = Page.of("clan.gossip", here.displayName(), clan.displayName(), clan.craft(), clan.heir(), clan.rival().displayName());
        ClanSeat seat = ClanSeat.near(p.serverLevel(), p.blockPosition(), 200, clan);
        if (seat != null) return page.option("option.clan_way", q -> {
            SectLogic.track(q, seat.getBlockPos(), "clan.endlessheavens.manor." + clan.id());
            return Page.of("clan.way").leave();
        }).leave();
        // Older towns were built before the families came. Their people come to the player instead.
        return page.option("option.clan_send", q -> {
            if (q.serverLevel().getEntitiesOfClass(ClanMember.class, q.getBoundingBox().inflate(40)).isEmpty()) ClanMember.visitor(q.serverLevel(), clan, SectLogic.openSpot(q.serverLevel(), q.blockPosition(), 6, q.getRandom()));
            return Page.of("clan.sent").leave();
        }).leave();
    }

    /** What a tier is worth, for the screen. */
    public static int next(int face) { return face < 0 ? 0 : Arrays.stream(ClanLife.STEPS).filter(s -> s > face).findFirst().orElse(ClanLife.HIGHEST); }
}
