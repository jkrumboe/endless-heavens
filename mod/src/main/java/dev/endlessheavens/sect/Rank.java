package dev.endlessheavens.sect;

import dev.endlessheavens.cultivation.Realm;
import java.util.Locale;
import net.minecraft.network.chat.Component;

public enum Rank {
    SERVANT(0, 0), OUTER(40, 0), INNER(200, 1), CORE(600, 2), ELDER(1500, 3);

    /** Contribution earned in total, spent or not. */
    public final int contribution;
    private final int realm;

    Rank(int contribution, int realm) {
        this.contribution = contribution;
        this.realm = realm;
    }

    public Realm realm() { return Realm.byIndex(realm); }
    public boolean isLast() { return ordinal() == values().length - 1; }
    public Rank next() { return isLast() ? this : values()[ordinal() + 1]; }
    public Component displayName() { return Component.translatable("rank.endlessheavens." + name().toLowerCase(Locale.ROOT)); }
}
