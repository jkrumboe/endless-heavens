package dev.endlessheavens.craft;

import java.util.Locale;

/** How somebody goes about it. The first three are played, the others are not. */
public enum Method {
    /** Easy, but nothing outstanding comes of it. */ GENTLE(-1.6F, 79, 0.6F),
    PROPER(0, 100, 1),
    /** Wild and hard. Better results, more of them, and more to learn. */ DARING(1.5F, 100, 1.7F),
    /** What the hands know by heart. */ ROUTINE(0, 70, 0.3F),
    /** Somebody else does it, for money. */ HIRED(0, 70, 0);

    public final float harder;
    public final int best;
    public final float teaches;

    Method(float harder, int best, float teaches) {
        this.harder = harder;
        this.best = best;
        this.teaches = teaches;
    }

    public boolean isPlayed() { return ordinal() <= DARING.ordinal(); }
    public String id() { return name().toLowerCase(Locale.ROOT); }
}
