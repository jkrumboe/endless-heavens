package dev.endlessheavens.technique;

import com.mojang.serialization.Codec;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.effect.Qi;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/** Every technique a player can learn. What they do is in {@link Techniques}. */
public enum Technique implements StringRepresentable {
    QI_PALM(25, 30, 0, 5),
    FLASH_STEP(15, 40, 0, 0),
    SWORD_WAVE(30, 50, 0, 6),
    IRON_BODY(40, 400, 0, 0),
    DRAGON_UPPERCUT(35, 100, 1, 9),
    NEEDLE_RAIN(40, 110, 1, 3),
    PETAL_BLADES(60, 260, 1, 3.5),
    LIONS_ROAR(50, 300, 1, 4),
    SWORD_RAIN(70, 260, 1, 5),
    SHADOW_STEP(35, 140, 1, 9),
    BLOOD_PALM(35, 80, 1, 8),
    MOUNTAIN_CRUSH(45, 160, 1, 10),
    SPRING_RAIN(60, 360, 1, 0),
    SWORD_ARRAY(120, 500, 3, 5),
    STAR_FALL(110, 600, 3, 15),
    DOMAIN(250, 1500, 5, 4),
    // Each of these opens by itself in a root that holds both elements.
    WILDFIRE(55, 260, 1, 2.6, SpiritRoot.WOOD, SpiritRoot.FIRE),
    MAGMA_BURST(55, 180, 1, 11, SpiritRoot.FIRE, SpiritRoot.EARTH),
    GOLDEN_BELL(60, 420, 1, 0, SpiritRoot.EARTH, SpiritRoot.METAL),
    MIRROR_BLADES(50, 140, 1, 5, SpiritRoot.METAL, SpiritRoot.WATER),
    VERDANT_TIDE(60, 240, 1, 6, SpiritRoot.WATER, SpiritRoot.WOOD);

    public static final Codec<Technique> CODEC = StringRepresentable.fromEnum(Technique::values);
    /** Slots 0 to 3 are for techniques, 4 is the movement skill. */
    public static final int SLOTS = 5, MOVEMENT_SLOT = 4;

    public final float cost;
    public final int cooldown;
    private final int realm;
    /** Damage before the user's level is added. */
    public final double damage;

    /** The two elements that open it, or null for techniques that are taught. */
    @Nullable public final SpiritRoot first, second;

    Technique(float cost, int cooldown, int realm, double damage) { this(cost, cooldown, realm, damage, null, null); }

    Technique(float cost, int cooldown, int realm, double damage, @Nullable SpiritRoot first, @Nullable SpiritRoot second) {
        this.first = first;
        this.second = second;
        this.cost = cost;
        this.cooldown = cooldown;
        this.realm = realm;
        this.damage = damage;
    }

    public boolean isFused() { return first != null; }
    public boolean isMovement() { return this == FLASH_STEP; }
    public Realm realm() { return Realm.byIndex(realm); }
    @Override
    public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    public Component displayName() { return Component.translatable("technique.endlessheavens." + getSerializedName()); }
    public Component description() { return Component.translatable("technique.endlessheavens." + getSerializedName() + ".text"); }
    public ResourceLocation icon() { return EndlessHeavens.id("textures/gui/technique/" + getSerializedName() + ".png"); }

    /** Its own formation circle, white. */
    public ResourceLocation seal() { return EndlessHeavens.id("textures/particle/sigil_" + ordinal() + ".png"); }

    /** The colour of its light, or that of the user's element if it has none of its own. */
    public int light(SpiritRoot element) {
        return switch (this) {
            case IRON_BODY -> 0xF0DEB0;
            case DRAGON_UPPERCUT, LIONS_ROAR, GOLDEN_BELL -> Qi.GOLD;
            case PETAL_BLADES -> 0xFFA8CC;
            case SHADOW_STEP -> 0xB48CFF;
            case BLOOD_PALM -> 0xFF3444;
            case MOUNTAIN_CRUSH -> 0xE8B468;
            case SPRING_RAIN -> 0x9BE28A;
            case STAR_FALL -> 0xFF9A4A;
            case WILDFIRE -> 0xFF8A3D;
            case MAGMA_BURST -> 0xFF6A2A;
            case MIRROR_BLADES -> 0x8FD0FF;
            case VERDANT_TIDE -> 0x7FE8B4;
            default -> Qi.color(element);
        };
    }

    public int light() { return light(SpiritRoot.NONE); }

    @Nullable
    public static Technique byName(String name) {
        for (Technique t : values()) if (t.getSerializedName().equals(name)) return t;
        return null;
    }

    // --- Mastery ---

    private static final int[] MASTERY = {0, 40, 130, 320};
    public static final int MAX_MASTERY = MASTERY.length - 1;

    /** 0 beginner, 1 skilled, 2 perfected, 3 one with it. */
    public static int masteryLevel(float experience) {
        int level = 0;
        while (level < MAX_MASTERY && experience >= MASTERY[level + 1]) level++;
        return level;
    }

    /** Progress towards the next mastery level, 0 to 1. */
    public static float masteryProgress(float experience) {
        int level = masteryLevel(experience);
        return level == MAX_MASTERY ? 1 : (experience - MASTERY[level]) / (MASTERY[level + 1] - MASTERY[level]);
    }
}
