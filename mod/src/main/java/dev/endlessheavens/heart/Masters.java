package dev.endlessheavens.heart;

import dev.endlessheavens.Config;
import dev.endlessheavens.block.HerbBlock;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.city.News;
import dev.endlessheavens.city.Ranking;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.road.Traveller;
import dev.endlessheavens.road.Travellers;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.sect.Trading;
import dev.endlessheavens.story.StoryLogic;
import dev.endlessheavens.story.Task;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One of the great cultivators takes somebody on. Not because they are strong: they would never notice such a small difference. */
public final class Masters {
    public static final int LOYAL = 60, AMENDS = 3;
    private static final int LOW = 20, VISIT = 90, TEST = 40, DAY = 24000, AGAIN = 600;
    /** After this many lessons, somebody finds the master. */
    private static final int BEFORE_DANGER = 4;

    private Masters() {}

    private static MutableComponent text(String key, Object... args) { return Component.translatable("message.endlessheavens." + key, args); }
    private static void say(ServerPlayer p, ChatFormatting color, String key, Object... args) { p.sendSystemMessage(text(key, args).withStyle(color)); }
    private static long now(ServerPlayer p) { return StoryLogic.now(p); }

    // --- Finding one ---

    /** Somebody could still take this player on. */
    public static boolean seeks(ServerPlayer p) {
        Heart h = Hearts.of(p);
        return Config.MASTERS.get() && !h.hasMaster() && h.offer < 0 && Realm.of(p).ordinal() >= Realm.QI_AWAKENING.ordinal();
    }

    /** Somebody unknown has seen what the player did. If it was good, they come back without the disguise. */
    public static void judged(ServerPlayer p, boolean good) {
        Heart h = Hearts.of(p);
        if (!good || !seeks(p)) return;
        h.offer = p.getRandom().nextInt(Ranking.MASTERS);
        h.offerAt = now(p) + 1200 + p.getRandom().nextInt(2400);
    }

    /** What a great cultivator says to somebody who asks to be taught. */
    public static void options(ServerPlayer p, Traveller t, Page page) {
        if (!Config.MASTERS.get() || Hearts.of(p).hasMaster()) return;
        page.option("option.be_disciple", q -> {
            if (Realm.of(q).ordinal() < Realm.QI_AWAKENING.ordinal()) return Page.of("master.too_early").leave();
            if (CultivationLogic.get(q).saga.renown <= -20) return Page.of("master.bad_name").leave();
            return Page.of("master.sit").option("option.sit_and_wait", x -> {
                Heart h = Hearts.of(x);
                h.tester = t.number;
                h.testing = TEST;
                h.grace = 25;
                h.seated = false;
                h.body = t;
                h.stays = VISIT;
                CultivationLogic.hint(x, "master_sit", Component.keybind("key.endlessheavens.meditate"));
                return null;
            }).leave();
        });
    }

    private static void test(ServerPlayer p, Heart h, boolean sits) {
        Traveller t = h.body;
        if (t == null || t.isRemoved()) {
            h.tester = -1;
            return;
        }
        h.stays = VISIT;
        t.getLookControl().setLookAt(p);
        if (sits && t.distanceTo(p) < 16) {
            h.seated = true;
            h.testing--;
            if (h.testing == 28 || h.testing == 14) {
                p.sendSystemMessage(text("master_tempts." + (h.testing == 28 ? 0 : 1), Ranking.name(h.tester)).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
                p.playNotifySound(h.testing == 28 ? SoundEvents.CHAIN_FALL : SoundEvents.WOLF_GROWL, SoundSource.NEUTRAL, 1, 1);
            }
            if (h.testing > 0) return;
            int who = h.tester;
            h.tester = -1;
            Dialogue.open(p, t, t.getDisplayName(), offer("master.patient", who));
        } else if (h.seated || --h.grace <= 0) {
            t.refuse(p);
            h.tester = -1;
            p.sendSystemMessage(text("master_impatient", Ranking.name(t.number)).withStyle(ChatFormatting.GRAY));
        }
    }

    private static Page offer(String key, int who) {
        return Page.of(key).option("option.accept_master", q -> {
            accept(q, who);
            return Page.of("master.accepted").leave();
        }).option("option.decline_master", q -> {
            Hearts.of(q).offer = -1;
            return Page.of("master.declined").leave();
        });
    }

    public static void accept(ServerPlayer p, int who) {
        Heart h = Hearts.of(p);
        h.master = who;
        h.trust = 50;
        h.lesson = 0;
        h.progress = -1;
        h.studied = null;
        h.amends = 0;
        h.repaid = false;
        h.danger = 0;
        h.offer = -1;
        SectLogic.give(p, new ItemStack(ModItems.JADE_SLIP.get()));
        CultivationLogic.get(p).discover("disciple");
        CultivationLogic.title(p, Ranking.name(who), "new_master");
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 0.9F);
        News.add(p.server, "disciple", p.getDisplayName(), Ranking.name(who));
        CultivationLogic.get(p).markChanged();
    }

    // --- Coming and going ---

    /** A free place on the ground, about this far away, preferably in front of the player. */
    static BlockPos beside(ServerPlayer p, double far) {
        ServerLevel level = p.serverLevel();
        double front = Math.toRadians(p.getYRot() + 90);
        for (int i = 0; i < 40; i++) {
            double a = front + (p.getRandom().nextDouble() - 0.5) * (0.6 + i * 0.16), r = far * (1 - 0.018 * i);
            for (int dy : new int[] {0, 1, -1, 2, -2, 3, -3}) {
                BlockPos at = BlockPos.containing(p.getX() + Math.cos(a) * r, p.getY() + dy, p.getZ() + Math.sin(a) * r);
                if (level.isLoaded(at) && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP) && level.getFluidState(at).isEmpty()
                        && level.noCollision(AABB.ofSize(Vec3.atBottomCenterOf(at).add(0, 1.05, 0), 0.7, 1.9, 0.7))) return at;
            }
        }
        return p.blockPosition();
    }

    /** Steps out of nowhere, as only the great ones can. */
    public static Traveller appear(ServerPlayer p, int who) {
        Heart h = Hearts.of(p);
        if (h.body != null && !h.body.isRemoved()) h.body.discard();
        ServerLevel level = p.serverLevel();
        Traveller t = Travellers.master(level, beside(p, 3.5), who);
        t.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
        t.setYBodyRot(t.getYRot());
        t.setYHeadRot(t.getYRot());
        Qi.vanish(level, t, 24);
        Qi.send(level, Qi.of(Qi.Look.SEAL, Qi.GOLD, 2, 40), t.getX(), t.getY() + 0.06, t.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, t.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.4F, 0.7F);
        h.body = t;
        h.stays = VISIT;
        return t;
    }

    /** After a fight the master stands there again. */
    public static void returned(ServerPlayer p, Traveller t) {
        Heart h = Hearts.of(p);
        if (h.master != t.number) return;
        h.body = t;
        h.stays = VISIT;
    }

    static void leave(ServerPlayer p, Heart h) {
        if (h.trouble != null) end(p, h);
        if (h.body != null && !h.body.isRemoved()) {
            Qi.vanish(h.body.serverLevel(), h.body, 18);
            h.body.discard();
        }
        h.body = null;
    }

    /** Somebody raises a hand against their own master. Returns whether it was them. */
    public static boolean struck(ServerPlayer p, Traveller t) {
        Heart h = Hearts.of(p);
        if (t.number != h.master) return false;
        if (h.trouble != null) return true; // it happens, with so many swords in the air
        leave(p, h);
        trust(p, h, -20);
        say(p, ChatFormatting.RED, "struck_master");
        return true;
    }

    // --- Every second ---

    static void second(ServerPlayer p, Cultivation c, boolean sits) {
        Heart h = c.heart;
        if (h.tester >= 0) test(p, h, sits);
        if (h.trouble != null) {
            fight(p, h, h.trouble);
            return;
        }
        if (h.body != null && sits && h.body.number == h.master && h.body.distanceTo(p) < 24) h.stays = Math.max(h.stays, 30); // nobody walks out on somebody who sits as they were told
        if (h.body != null && (h.body.isRemoved() || --h.stays <= 0 && !h.body.isBusy())) {
            if (h.body.number == h.offer) h.offer = -1; // no answer is one too
            else if (h.body.number == h.master && h.progress >= 0 && !h.isTaught()) say(p, ChatFormatting.GRAY, "master_goes", h.body.getDisplayName());
            leave(p, h);
        }
        if (!Config.MASTERS.get()) return;
        boolean calm = !sits && !p.isPassenger() && p.onGround() && !c.inTribulation() && StoryLogic.isFree(p) && !Travellers.isInDuel(p) && c.standing.duel == null && p.tickCount - p.getLastHurtByMobTimestamp() > 160;
        if (h.offer >= 0 && h.body == null && calm && now(p) >= h.offerAt) {
            if (h.hasMaster()) h.offer = -1;
            else {
                Traveller t = appear(p, h.offer);
                Dialogue.open(p, t, t.getDisplayName(), offer("master.offer", h.offer));
            }
        }
        if (!h.hasMaster()) return;
        if (h.learns(Lesson.STILLNESS) && h.progress < Lesson.STILLNESS.amount) {
            if (sits) count(p, h, Lesson.STILLNESS);
            else if (h.progress > 0) again(p, c, "lesson_stood_up");
        }
        if (h.learns(Lesson.RESTRAINT)) count(p, h, Lesson.RESTRAINT);
        if (h.learns(Lesson.HEIGHT) && sits) {
            if (isHigh(p)) count(p, h, Lesson.HEIGHT);
            else if (p.tickCount % 200 == 0) CultivationLogic.hint(p, "not_high");
        }
        danger(p, c, h, calm);
        report(p, h, (sits || p.onGround()) && !p.isPassenger() && !c.inTribulation() && !StoryLogic.isBusy(p) && !Travellers.isInDuel(p) && c.standing.duel == null && p.tickCount - p.getLastHurtByMobTimestamp() > 160);
    }

    /** A lesson that is done does not wait for the slip: the master comes and says so. Whoever sends them away has peace for a while. */
    private static void report(ServerPlayer p, Heart h, boolean free) {
        if (!h.isLessonDone() || h.amends > 0 || h.tester >= 0 || isCalling(p, h) || --h.report > 0 || !free || p.containerMenu != p.inventoryMenu || Dialogue.isOpen(p)) return;
        h.report = AGAIN;
        Traveller t = h.body != null && !h.body.isRemoved() && h.body.number == h.master && h.body.level() == p.level() && h.body.distanceTo(p) < 12 ? h.body : appear(p, h.master);
        h.stays = VISIT;
        t.getLookControl().setLookAt(p);
        Dialogue.open(p, t, t.getDisplayName(), page(p, t));
    }

    /** Nothing around is higher than this place, and the land falls away on most sides. */
    static boolean isHigh(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos at = p.blockPosition();
        if (!level.canSeeSky(at.above())) return false;
        int lower = 0;
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            int r = i % 2 == 0 ? 24 : 40, x = at.getX() + (int) (Math.cos(a) * r), z = at.getZ() + (int) (Math.sin(a) * r);
            if (!level.isLoaded(new BlockPos(x, at.getY(), z))) return false;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (y > at.getY() + 2) return false;
            if (y < at.getY() - 6) lower++;
        }
        return lower >= 10;
    }

    // --- Lessons ---

    private static void again(ServerPlayer p, Cultivation c, String why) {
        c.heart.progress = 0;
        CultivationLogic.hint(p, why);
        c.markChanged();
    }

    static void count(ServerPlayer p, Heart h, Lesson l) {
        if (!h.learns(l) || h.progress >= l.amount) return;
        h.progress++;
        boolean slow = l == Lesson.RESTRAINT || l == Lesson.STILLNESS || l == Lesson.HEIGHT; // seconds
        if (!slow || h.progress % 5 == 0) CultivationLogic.get(p).markChanged();
        if (h.progress >= l.amount) {
            h.report = 4;
            say(p, ChatFormatting.GOLD, "lesson_ready", l.displayName());
            CultivationLogic.title(p, l.displayName(), "lesson_done");
            p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
            CultivationLogic.get(p).markChanged();
        } else if (!slow) CultivationLogic.hint(p, "lesson_step", l.displayName(), h.progress, l.amount);
    }

    public static void parried(ServerPlayer p) { count(p, Hearts.of(p), Lesson.EMPTY_HAND); }
    static void hit(ServerPlayer p, Technique t) {
        Heart h = Hearts.of(p);
        if (h.studied == t) count(p, h, Lesson.ONE_TECHNIQUE);
    }
    static void killed(ServerPlayer p, Heart h) {
        if (h.learns(Lesson.RESTRAINT) && h.progress > 0 && h.progress < Lesson.RESTRAINT.amount) again(p, CultivationLogic.get(p), "lesson_killed");
    }

    static void deed(ServerPlayer p, Heart h) {
        if (!h.hasMaster()) return;
        count(p, h, Lesson.SERVICE);
        if (h.amends > 0) {
            if (--h.amends == 0) {
                h.trust = Math.max(h.trust, 40);
                say(p, ChatFormatting.GOLD, "master_forgives");
            }
        } else trust(p, h, 1);
    }

    static void trust(ServerPlayer p, Heart h, int amount) {
        if (!h.hasMaster()) return;
        h.trust = Math.clamp(h.trust + amount, 0, 100);
        CultivationLogic.get(p).markChanged();
        if (h.trust >= LOW || h.amends > 0) return;
        h.amends = AMENDS;
        say(p, ChatFormatting.RED, "master_disappointed");
    }

    /** What is there to say between a master and their disciple. Null for everybody else. */
    @Nullable
    public static Page page(ServerPlayer p, Traveller t) {
        Heart h = Hearts.of(p);
        if (h.tester == t.number) return Page.of("master.sit_first").leave();
        if (t.number == h.offer && !h.hasMaster()) return offer("master.offer", h.offer);
        if (t.number != h.master) return null;
        if (h.trouble != null) return Page.of("master.fighting").leave();
        if (h.amends > 0) return Page.of("master.disappointed", h.amends).option("option.part_master", Masters::part).leave();
        Lesson l = h.lesson();
        Page page;
        if (l == null) page = Page.of("master.taught." + h.master % 3);
        else if (h.progress < 0) page = Page.of("master.ready." + h.lesson % 3).option("option.next_lesson", q -> explain(q, l));
        else if (h.progress >= l.amount) page = Page.of("master.sees").option("option.report", Masters::finish);
        else {
            page = Page.of("master.running", Component.translatable("lesson.endlessheavens." + l.id() + ".goal", l.amount, h.studied == null ? "" : h.studied.displayName()), h.progress, l.amount);
            switch (l) {
                case PATIENCE -> page.option(Component.translatable("dialogue.endlessheavens.option.give_herb"), herb(p) != null, q -> {
                    ItemStack s = herb(q);
                    if (s == null || !q.isAlive()) return null;
                    s.shrink(1);
                    return finish(q);
                });
                case SPAR -> page.option("option.spar_master", q -> spar(q, t, Masters::finish));
                case QUESTION -> page.option("option.answer", q -> question());
                default -> { }
            }
        }
        if (t.isNewTo(p)) page.option("option.ask_advice", q -> {
            if (!t.isNewTo(q)) return null;
            t.refuse(q);
            CultivationLogic.addInsight(q, 6 + 2 * Realm.of(q).ordinal());
            return Page.of("master.advice." + q.getRandom().nextInt(4)).leave();
        });
        if (l == null) page.option("option.spar_master", q -> spar(q, t, x -> Page.of("master.sparred").leave()));
        return page.option("option.part_master", Masters::part).leave();
    }

    @Nullable
    private static ItemStack herb(ServerPlayer p) {
        ItemStack best = null;
        for (ItemStack s : p.getInventory().items) if (HerbBlock.isHerb(s) && HerbBlock.age(s) >= 1 && (best == null || HerbBlock.age(s) < HerbBlock.age(best))) best = s;
        return best;
    }

    /** The master holds back, down to the strength of the disciple. */
    @Nullable
    private static Page spar(ServerPlayer p, Traveller t, java.util.function.Function<ServerPlayer, Page> then) {
        t.setRealm(Realm.of(p));
        return Travellers.duel(p, t, 0, (q, won) -> then.apply(q));
    }

    private static Page explain(ServerPlayer p, Lesson l) {
        Heart h = Hearts.of(p);
        if (h.lesson() != l || h.progress >= 0) return null;
        Page page = Page.of("lesson." + l.id());
        if (l == Lesson.ONE_TECHNIQUE) {
            Cultivation c = CultivationLogic.get(p);
            int n = 0;
            for (Technique t : Technique.values()) if (c.knows(t) && t.damage > 0 && t != Technique.DOMAIN && n++ < 8) page.option(t.displayName(), true, q -> {
                Hearts.of(q).studied = t;
                begin(q);
                return Page.of("lesson.one_technique.chosen", t.displayName(), l.amount).leave();
            });
            return page;
        }
        begin(p);
        return page.leave();
    }
    private static void begin(ServerPlayer p) {
        Hearts.of(p).progress = 0;
        CultivationLogic.get(p).markChanged();
    }

    private static Page question() {
        Page page = Page.of("lesson.question.ask");
        for (Intent i : Intent.values()) page.option("option.fight_for." + i.id(), q -> Page.of("lesson.question." + i.id()).option("option.go_on", Masters::finish));
        return page;
    }

    /** The lesson is done. */
    static Page finish(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        Heart h = c.heart;
        Lesson l = h.lesson();
        if (l == null) return null;
        int step = c.realm().ordinal() + 1;
        CultivationLogic.addInsight(p, 8 * step);
        switch (l) {
            case STILLNESS -> c.setDeviation(c.deviation() - 25);
            case HEIGHT, RESTRAINT -> CultivationLogic.addProgress(p, c.requiredProgress() * 0.06F);
            case EMPTY_HAND, SPAR -> CultivationLogic.addBody(p, 6 * step);
            case ONE_TECHNIQUE -> { if (h.studied != null) Techniques.gainMastery(p, h.studied, 25); }
            case SERVICE -> c.saga.addRenown(2);
            case PATIENCE -> SectLogic.give(p, dev.endlessheavens.craft.Pill.CLEAR_MIND.stack(dev.endlessheavens.craft.Quality.HEAVENLY, 2));
            default -> { }
        }
        h.lesson++;
        h.progress = -1;
        trust(p, h, 6);
        if (h.lesson == BEFORE_DANGER) h.danger = now(p) + DAY + p.getRandom().nextInt(DAY);
        c.markChanged();
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.5F, 1.2F);
        if (h.lesson() != null) return Page.of("lesson." + l.id() + ".done").option("option.next_lesson", q -> explain(q, Hearts.of(q).lesson())).leave();
        h.graduated = true;
        c.discover("taught");
        SectLogic.give(p, Trading.treasure(p.getRandom(), c.realm().ordinal() >= Realm.GOLDEN_CORE.ordinal() ? 2 : 1, null).item());
        News.add(p.server, "taught", Ranking.name(h.master), p.getDisplayName());
        return Page.of("master.farewell").leave();
    }

    private static Page part(ServerPlayer p) {
        return Page.of("master.part").option("option.part_yes", q -> {
            Heart h = Hearts.of(q);
            Traveller t = h.body;
            h.master = -1;
            h.danger = 0;
            h.amends = 0;
            h.stays = t == null ? 0 : 4;
            CultivationLogic.get(q).markChanged();
            return Page.of("master.parted").leave();
        }).option("option.stay_disciple", q -> null);
    }

    // --- The jade slip ---

    public static Page slip(ServerPlayer p) {
        Heart h = Hearts.of(p);
        if (!h.hasMaster() || !Config.MASTERS.get()) return Page.of("slip.cold").leave();
        if (h.trouble != null) return Page.of("master.fighting").leave();
        if (isCalling(p, h)) return Page.of("slip.danger", Ranking.name(h.master)).option("option.rescue", q -> {
            rescue(q);
            return null;
        }).option("option.not_now", q -> null);
        Lesson l = h.lesson();
        Page page = h.amends > 0 ? Page.of("slip.amends", h.amends) : l == null ? Page.of("slip.taught", Ranking.name(h.master)) : h.progress < 0 ? Page.of("slip.waits", Ranking.name(h.master))
                : Page.of(h.isLessonDone() ? "slip.done" : "slip.lesson", l.displayName(), Component.translatable("lesson.endlessheavens." + l.id() + ".goal", l.amount, h.studied == null ? "" : h.studied.displayName()), h.progress, l.amount);
        return page.option("option.call_master", q -> {
            Cultivation c = CultivationLogic.get(q);
            if (c.inTribulation() || StoryLogic.isBusy(q) || Travellers.isInDuel(q) || h.tester >= 0) return Page.of("slip.busy").leave();
            Traveller t = appear(q, h.master);
            Dialogue.open(q, t, t.getDisplayName(), page(q, t));
            return null;
        }).leave();
    }

    // --- When the master needs help ---

    private static boolean isCalling(ServerPlayer p, Heart h) { return h.danger > 0 && now(p) >= h.danger; }

    private static void danger(ServerPlayer p, Cultivation c, Heart h, boolean calm) {
        if (!isCalling(p, h)) return;
        if (now(p) > h.danger + 2 * DAY) { // nobody came
            h.danger = 0;
            trust(p, h, -15);
            h.broken++;
            say(p, ChatFormatting.GRAY, "master_alone");
        } else if (!h.warned || p.tickCount % 6000 < 20) {
            if (!calm) return;
            h.warned = true;
            say(p, ChatFormatting.RED, "slip_burns");
            p.playNotifySound(SoundEvents.BELL_RESONATE, SoundSource.NEUTRAL, 1, 0.7F);
        }
    }

    static void rescue(ServerPlayer p) {
        Heart h = Hearts.of(p);
        if (h.trouble != null || !isCalling(p, h) || CultivationLogic.get(p).inTribulation() || !StoryLogic.isFree(p)) return;
        Traveller t = appear(p, h.master);
        t.setHealth(t.getMaxHealth() * 0.25F);
        h.trouble = new Heart.Trouble();
        h.trouble.place = p.blockPosition();
        say(p, ChatFormatting.RED, "master_hunted", t.getDisplayName());
        wave(p, h.trouble);
    }

    private static void wave(ServerPlayer p, Heart.Trouble f) {
        f.wave++;
        f.foes.clear();
        for (int i = 0; i < 1 + f.wave; i++) {
            Mob foe = StoryLogic.foe(p.serverLevel(), Task.Kind.COURT, Realm.of(p), beside(p, 9 + i));
            foe.setTarget(p);
            f.foes.add(foe.getUUID());
        }
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.8F, 1.3F);
    }

    private static void fight(ServerPlayer p, Heart h, Heart.Trouble f) {
        h.stays = VISIT;
        boolean gone = !p.blockPosition().closerThan(f.place, 80) || h.body == null || h.body.level() != p.level();
        if (gone || ++f.time > 300) {
            end(p, h);
            h.danger = 0;
            trust(p, h, -10);
            h.broken++;
            say(p, ChatFormatting.GRAY, "master_alone");
            return;
        }
        for (UUID id : java.util.List.copyOf(f.foes)) if (!(p.serverLevel().getEntity(id) instanceof Mob m) || !m.isAlive()) f.foes.remove(id);
            else if (m.getTarget() == null) m.setTarget(p);
        if (!f.foes.isEmpty()) return;
        if (f.wave < 3) {
            wave(p, f);
            return;
        }
        h.trouble = null;
        h.danger = 0;
        h.repaid = true;
        h.trust = Math.min(100, h.trust + 25);
        Hearts.deed(p);
        Cultivation c = CultivationLogic.get(p);
        c.discover("master_saved");
        CultivationLogic.addInsight(p, 20 + 10 * c.realm().ordinal());
        h.body.heal(h.body.getMaxHealth());
        Dialogue.open(p, h.body, h.body.getDisplayName(), Page.of("master.saved").leave());
    }

    private static void end(ServerPlayer p, Heart h) {
        for (UUID id : h.trouble.foes) if (p.serverLevel().getEntity(id) instanceof Mob m) m.discard();
        h.trouble = null;
    }

    /** The player has died. Nobody blames them for that, and the master is not lost. */
    static void fell(ServerPlayer p, Heart h) {
        h.tester = -1;
        if (h.trouble == null) return;
        leave(p, h);
        h.danger = now(p) + DAY / 2;
        h.warned = false;
        say(p, ChatFormatting.GRAY, "master_escaped");
    }

    // --- Breakthroughs ---

    public static void tribulation(ServerPlayer p, Heart h) { h.shielded = Config.MASTERS.get() && h.hasMaster() && h.trust >= LOYAL && h.amends == 0; }

    /** The first bolt is for the master. Returns how much of it is left for the player. */
    public static float bolt(ServerPlayer p, Heart h) {
        if (!h.shielded) return 1;
        h.shielded = false;
        Traveller t = appear(p, h.master);
        h.stays = 12;
        ServerLevel level = p.serverLevel();
        Qi.send(level, Qi.of(Qi.Look.BEAM, Qi.GOLD, 9, 24), t.getX(), t.getY(), t.getZ(), 1, 0, 0, 0, 0);
        Qi.send(level, Qi.of(Qi.Look.TRIGRAMS, Qi.GOLD, 3, 40), p.getX(), p.getY() + 2.6, p.getZ(), 1, 0, 0, 0, 0);
        p.sendSystemMessage(text("master_shields", t.getDisplayName()).withStyle(ChatFormatting.GOLD));
        return 0.1F;
    }
}
