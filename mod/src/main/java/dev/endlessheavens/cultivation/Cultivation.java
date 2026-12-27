package dev.endlessheavens.cultivation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** One player's cultivation. Rules for changing it live in {@link CultivationLogic}. */
public class Cultivation {
    public static final Codec<Cultivation> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("realm", 0).forGetter(c -> c.realm.ordinal()),
            Codec.INT.optionalFieldOf("stage", 0).forGetter(c -> c.stage),
            Codec.FLOAT.optionalFieldOf("qi", 0F).forGetter(c -> c.qi),
            Codec.FLOAT.optionalFieldOf("progress", 0F).forGetter(c -> c.progress)
    ).apply(i, Cultivation::new));

    /** Seconds of meditation needed to finish each stage. */
    private static final int[] REQUIRED = {60, 90, 120, 180, 240, 300, 360, 420, 480};

    private Realm realm;
    private int stage;
    private float qi;
    private float progress;

    // Not saved: these reset on death and when leaving the world.
    int strikesLeft;
    int strikeTimer;
    boolean changed = true;
    public int techniqueCooldown;

    public Cultivation() {
        this(0, 0, 50F, 0F);
    }

    public Cultivation(int realm, int stage, float qi, float progress) {
        set(Realm.byIndex(realm), stage);
        setQi(qi);
        setProgress(progress);
    }

    public Realm realm() { return realm; }
    public int stage() { return stage; }
    public float qi() { return qi; }
    public float progress() { return progress; }

    /** 0 to 8, counting every stage of every realm. */
    public int level() { return realm.ordinal() * Realm.STAGES + stage; }
    public float maxQi() { return 100 + 20 * level() + 40 * realm.ordinal(); }
    public float requiredProgress() { return REQUIRED[level()]; }
    public boolean isProgressFull() { return progress >= requiredProgress(); }
    public boolean isLastStage() { return stage == Realm.STAGES - 1; }
    public boolean inTribulation() { return strikesLeft > 0; }

    public void set(Realm realm, int stage) {
        this.realm = realm;
        this.stage = Mth.clamp(stage, 0, Realm.STAGES - 1);
        this.progress = 0;
        this.changed = true;
    }

    public void setQi(float value) {
        float clamped = Mth.clamp(value, 0, maxQi());
        if (clamped != qi) {
            qi = clamped;
            changed = true;
        }
    }

    public void setProgress(float value) {
        float clamped = Mth.clamp(value, 0, requiredProgress());
        if (clamped != progress) {
            progress = clamped;
            changed = true;
        }
    }

    public Component title() {
        return Component.translatable("stage.endlessheavens." + stage, realm.displayName()).withColor(realm.color);
    }
}
