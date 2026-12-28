package dev.endlessheavens.heart;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.network.chat.Component;

/** What a master teaches. The first and the last ones are always the same, the order of the others depends on the master. */
public enum Lesson {
    /** Seconds of sitting without getting up once. */ STILLNESS(120),
    /** Perfect parries. */ EMPTY_HAND(6),
    /** Seconds without taking a life. */ RESTRAINT(480),
    /** Hits with one single technique. */ ONE_TECHNIQUE(30),
    /** Seconds of sitting above everything around. */ HEIGHT(45),
    /** Good deeds. */ SERVICE(2),
    /** A herb that somebody has waited for. */ PATIENCE(1),
    /** Against the master. */ SPAR(1),
    /** A question without a wrong answer. */ QUESTION(1);

    public final int amount;

    Lesson(int amount) { this.amount = amount; }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Component displayName() { return Component.translatable("lesson.endlessheavens." + id()); }

    /** In which order this master teaches. */
    public static List<Lesson> path(int master) {
        List<Lesson> middle = new ArrayList<>(List.of(EMPTY_HAND, RESTRAINT, ONE_TECHNIQUE, HEIGHT, SERVICE, PATIENCE));
        java.util.Collections.shuffle(middle, new Random(master * 7919L + 13));
        middle.addFirst(STILLNESS);
        middle.addAll(List.of(SPAR, QUESTION));
        return middle;
    }
}
