package dev.endlessheavens.craft;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;

/** Things no master explains. Whoever does the right thing at the right time understands them, and from then on the work is easier. */
public enum Secret {
    // The first four of each craft are noticed while playing, in the order of their bits.
    BREATHING_FIRE(Craft.ALCHEMY), YIN_AND_YANG(Craft.ALCHEMY), WILD_FLAME(Craft.ALCHEMY), ONE_BREATH(Craft.ALCHEMY),
    BITTER_TONGUE(Craft.ALCHEMY), MOON_DEW(Craft.ALCHEMY), READING_ASHES(Craft.ALCHEMY), HEART_OF_THE_CAULDRON(Craft.ALCHEMY),
    COLOUR_OF_HEAT(Craft.SMITHING), SINGING_METAL(Craft.SMITHING), FOLDED_STEEL(Craft.SMITHING), WHAT_WATER_KNOWS(Craft.SMITHING),
    THUNDER_HAMMER(Craft.SMITHING), VOICE_OF_CRACKS(Craft.SMITHING), BLOOD_OATH(Craft.SMITHING), OLD_MASTERS(Craft.SMITHING),
    STEADY_BRUSH(Craft.ARRAYS), ONE_STROKE(Craft.ARRAYS), MEMORY_OF_LINES(Craft.ARRAYS), RIDING_THE_WAVE(Craft.ARRAYS),
    STARLIGHT(Craft.ARRAYS), DRAGON_VEIN(Craft.ARRAYS), BROKEN_LINES(Craft.ARRAYS), KEY_AND_LOCK(Craft.ARRAYS);

    public final Craft craft;

    Secret(Craft craft) { this.craft = craft; }

    public static List<Secret> of(Craft craft) { return Stream.of(values()).filter(s -> s.craft == craft).toList(); }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    private Component text(String what) { return Component.translatable("secret.endlessheavens." + id() + what); }
    public Component displayName() { return text(""); }
    /** What it does, for those who know it. */
    public Component effect() { return text(".effect"); }
    /** A riddle for those who do not. */
    public Component riddle() { return text(".riddle"); }
}
