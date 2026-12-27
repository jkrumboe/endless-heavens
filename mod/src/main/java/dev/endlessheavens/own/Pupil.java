package dev.endlessheavens.own;

import dev.endlessheavens.cultivation.Realm;
import java.util.Locale;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** A disciple of a player's sect. This record decides everything; the person walking around only shows it. */
public final class Pupil {
    public enum Job {
        TRAIN, GUARD, MINE, GATHER, FOLLOW;
        public Component displayName() { return Component.translatable("job.endlessheavens." + name().toLowerCase(Locale.ROOT)); }
    }

    private static final String[] FAMILY = {"Lin", "Zhao", "Bai", "Shen", "Mo", "Gu", "Ye", "Xu", "Han", "Jiang", "Luo", "Qin", "Su", "Wei", "Tang", "Yun"};
    private static final String[] GIVEN = {"Feng", "Yue", "Hao", "Xue", "Chen", "Lan", "Ruo", "Tian", "Mei", "Shan", "Jun", "Qing", "Zhen", "An", "Rong", "Lei", "Hua", "Yi", "Ning", "Bao"};
    /** Experience needed to leave each realm. */
    private static final int[] NEEDED = {20, 60, 140, 300, 600};

    public final UUID id;
    public final String name;
    /** 1 ordinary, 2 gifted, 3 a genius. */
    public final int talent;
    public Realm realm = Realm.BODY_TEMPERING;
    public float xp;
    public Job job = Job.TRAIN;
    public long lastTaught = -1;
    /** Recovering from a defeat until this game time. */
    public long hurtUntil;
    /** The entity that stands for this disciple right now. Any other one disappears. */
    @Nullable public UUID body;

    Pupil(UUID id, String name, int talent) {
        this.id = id;
        this.name = name;
        this.talent = talent;
    }

    static Pupil random(RandomSource r) {
        int roll = r.nextInt(10);
        return new Pupil(new UUID(r.nextLong(), r.nextLong()), FAMILY[r.nextInt(FAMILY.length)] + " " + GIVEN[r.nextInt(GIVEN.length)], roll < 6 ? 1 : roll < 9 ? 2 : 3);
    }

    public Component talentName() { return Component.translatable("talent.endlessheavens." + talent); }
    public int needed() { return realm.isLast() ? Integer.MAX_VALUE : NEEDED[realm.ordinal()]; }

    /** Returns true after a breakthrough. Nobody outgrows their master. */
    boolean learn(float amount, Realm limit) {
        if (realm.ordinal() >= limit.ordinal()) {
            xp = Math.min(xp + amount, needed());
            return false;
        }
        xp += amount;
        if (xp < needed()) return false;
        xp -= needed();
        realm = Realm.byIndex(realm.ordinal() + 1);
        return true;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", id);
        tag.putString("name", name);
        tag.putInt("talent", talent);
        tag.putInt("realm", realm.ordinal());
        tag.putFloat("xp", xp);
        tag.putInt("job", job.ordinal());
        tag.putLong("lastTaught", lastTaught);
        tag.putLong("hurtUntil", hurtUntil);
        if (body != null) tag.putUUID("body", body);
        return tag;
    }

    static Pupil load(CompoundTag tag) {
        Pupil p = new Pupil(tag.getUUID("id"), tag.getString("name"), tag.getInt("talent"));
        p.realm = Realm.byIndex(tag.getInt("realm"));
        p.xp = tag.getFloat("xp");
        p.job = Job.values()[Mth.clamp(tag.getInt("job"), 0, Job.values().length - 1)];
        p.lastTaught = tag.getLong("lastTaught");
        p.hurtUntil = tag.getLong("hurtUntil");
        if (tag.hasUUID("body")) p.body = tag.getUUID("body");
        return p;
    }
}
