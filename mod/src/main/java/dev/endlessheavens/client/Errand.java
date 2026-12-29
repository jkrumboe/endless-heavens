package dev.endlessheavens.client;

import dev.endlessheavens.city.Job;
import dev.endlessheavens.city.Ranking;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.heart.Heart;
import dev.endlessheavens.heart.Lesson;
import dev.endlessheavens.heart.Masters;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.Mission;
import dev.endlessheavens.sect.Sect;
import dev.endlessheavens.sect.Standing;
import dev.endlessheavens.story.Task;
import dev.endlessheavens.world.Settlement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Everything somebody has asked of the player, no matter who it was, in one form.
 * from: who asked. hint: what to do now. minutes: how long there is still time, or -1. target and place: where to go, or null.
 */
public record Errand(Component from, Component title, Component hint, ItemStack icon, int have, int amount, int minutes, int soon, @Nullable BlockPos target, @Nullable Component place) {
    public boolean isDone() { return have >= amount; }
    public float share() { return Math.min(1, (float) have / amount); }
    public boolean isLate() { return !isDone() && minutes >= 0 && minutes < soon; }

    private static Component text(String key, Object... args) { return Component.translatable("errand.endlessheavens." + key, args); }

    public static List<Errand> all(Cultivation c, long now) {
        List<Errand> all = new ArrayList<>();
        lesson(c.heart, all);
        Standing s = c.standing;
        if (s.mission != null) {
            Mission m = s.mission;
            Sect asked = m.trial ? Sect.byName(m.sect) : s.sect;
            Component who = asked == null ? text("sect") : asked.displayName();
            ItemStack icon = m.type == Mission.Type.GATHER ? new ItemStack(m.item()) : new ItemStack(m.type == Mission.Type.BEASTS ? ModItems.BEAST_CORE.get() : ModItems.IRON_JIAN.get());
            all.add(new Errand(who, m.what(), m.isDone() ? text("done.sect", who) : m.type == Mission.Type.HUNT ? text("go") : text("on"), icon, m.progress, m.amount, -1, 0,
                    s.tracked, s.tracked == null ? null : Settlement.named(s.trackedName)));
        }
        for (Task t : c.saga.tasks) {
            ItemStack icon = t.kind == Task.Kind.GATHER ? new ItemStack(t.item()) : new ItemStack(t.kind == Task.Kind.SECT ? Items.PAPER : ModItems.IRON_JIAN.get());
            all.add(new Errand(text("story"), t.what(), t.isDone() && t.kind == Task.Kind.GATHER ? text("done.bring", t.spot.displayName()) : text("on"), icon, t.progress, t.amount, t.minutes(now), 6,
                    t.target(), t.target() == null ? null : t.place == null ? t.spot.displayName() : Component.translatable("task.endlessheavens.place")));
        }
        for (Job j : c.city.jobs) {
            boolean home = j.isDone() || j.type == Job.Type.CHILD && j.found;
            all.add(new Errand(j.town.displayName(), j.what(), j.isDone() ? text("done.bring", j.town.displayName()) : text("on"), new ItemStack(j.icon()), j.progress, j.amount, j.minutes(now), 2,
                    j.target(), j.target() == null ? null : Component.translatable("job.endlessheavens.place." + (home ? "home" : j.type.name().toLowerCase(Locale.ROOT)))));
        }
        return all;
    }

    private static void lesson(Heart h, List<Errand> all) {
        if (!h.hasMaster()) return;
        Component who = Ranking.name(h.master);
        ItemStack slip = new ItemStack(ModItems.JADE_SLIP.get());
        Lesson l = h.lesson();
        if (h.amends > 0) all.add(new Errand(who, text("amends"), text("amends.hint"), slip, Math.max(0, Masters.AMENDS - h.amends), Masters.AMENDS, -1, 0, null, null));
        if (l == null) return;
        Component title = text("lesson", l.displayName());
        if (h.progress < 0) all.add(new Errand(who, title, text("lesson.begin"), slip, 0, l.amount, -1, 0, null, null));
        else all.add(new Errand(who, title, h.isLessonDone() ? text("lesson.done") : Component.translatable("lesson.endlessheavens." + l.id() + ".goal", l.amount, h.studied == null ? "" : h.studied.displayName()),
                slip, h.progress, l.amount, -1, 0, null, null));
    }
}
