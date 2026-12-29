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
    VERDANT_TIDE(60, 240, 1, 6, SpiritRoot.WATER, SpiritRoot.WOOD),
    // 3.4, see Arts. Add new ones at the end: pictures and messages count them.
    GALE_KICK(20, 45, 0, 6),
    STONE_SPIKES(30, 90, 0, 7),
    FINGER_RAY(20, 60, 0, 6),
    TURTLE_BREATH(5, 900, 0, 0),
    TIGER_CLAWS(35, 90, 1, 3.4),
    CLOUD_HANDS(40, 220, 1, 3),
    FROZEN_MOON(50, 240, 1, 6),
    THOUSAND_FISTS(45, 140, 1, 1.6),
    SPIRIT_CHAINS(45, 260, 1, 4),
    WHIRLWIND(50, 240, 1, 1.8),
    CRANE_DIVE(40, 160, 1, 10),
    SOUL_CHIME(45, 300, 1, 3),
    PHOENIX_FLIGHT(80, 320, 2, 12),
    BLACK_TORTOISE(80, 600, 2, 0),
    THUNDER_DRUM(75, 320, 2, 5),
    HEAVEN_PALM(90, 360, 2, 14),
    VOID_SWALLOW(110, 480, 3, 15),
    WHITE_TIGER(100, 380, 3, 14),
    AZURE_DRAGON(130, 560, 3, 6),
    MOUNTAIN_SEAL(120, 460, 4, 16),
    STILL_WORLD(150, 1000, 4, 0),
    HEAVEN_SEVERING(180, 700, 5, 22),
    NINE_SUNS(220, 900, 6, 4),
    WORLD_TURNING(280, 1200, 7, 26),
    STEAM_BURST(55, 200, 1, 8, SpiritRoot.FIRE, SpiritRoot.WATER),
    MOLTEN_BLADE(55, 180, 1, 10, SpiritRoot.METAL, SpiritRoot.FIRE),
    THORN_GARDEN(55, 260, 1, 2.2, SpiritRoot.WOOD, SpiritRoot.METAL),
    ANCIENT_ROOTS(60, 280, 1, 7, SpiritRoot.WOOD, SpiritRoot.EARTH),
    SWALLOWING_MIRE(55, 280, 1, 1.8, SpiritRoot.EARTH, SpiritRoot.WATER);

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
    /** Works from a distance. Opponents who copy a technique ask for this. */
    public boolean isFar() {
        return switch (this) {
            case SWORD_WAVE, SWORD_RAIN, STAR_FALL, NEEDLE_RAIN, SWORD_ARRAY, SHADOW_STEP, STONE_SPIKES, FINGER_RAY, SPIRIT_CHAINS, WHIRLWIND, CRANE_DIVE, PHOENIX_FLIGHT, HEAVEN_PALM, VOID_SWALLOW, WHITE_TIGER,
                    AZURE_DRAGON, MOUNTAIN_SEAL, HEAVEN_SEVERING, NINE_SUNS, WILDFIRE, MAGMA_BURST, THORN_GARDEN, ANCIENT_ROOTS, SWALLOWING_MIRE -> true;
            default -> false;
        };
    }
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
            case GALE_KICK -> 0xBFEAFF;
            case STONE_SPIKES -> 0xE6C48C;
            case TURTLE_BREATH -> 0x7FDCC0;
            case TIGER_CLAWS -> 0xFFB84A;
            case CLOUD_HANDS -> 0xD6E8FF;
            case FROZEN_MOON -> 0xA8E0FF;
            case SOUL_CHIME -> 0xC8A8FF;
            case PHOENIX_FLIGHT -> 0xFF7A3A;
            case BLACK_TORTOISE -> 0x6FB4D8;
            case THUNDER_DRUM -> 0xF5E663;
            case HEAVEN_PALM -> Qi.GOLD;
            case VOID_SWALLOW -> 0x9A6CFF;
            case WHITE_TIGER -> 0xE8F0FF;
            case AZURE_DRAGON -> 0x4FA8FF;
            case MOUNTAIN_SEAL -> 0x8FE0B0;
            case STILL_WORLD -> 0xBFE8FF;
            case NINE_SUNS -> 0xFFC050;
            case WORLD_TURNING -> 0xC8E89A;
            case STEAM_BURST -> 0xDCEEF4;
            case MOLTEN_BLADE -> 0xFF6A2A;
            case THORN_GARDEN -> 0xC0D8A8;
            case ANCIENT_ROOTS -> 0xA8D070;
            case SWALLOWING_MIRE -> 0xC09A68;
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

    private static final int[] MASTERY = {0, 20, 60, 140};
    public static final int MAX_MASTERY = MASTERY.length - 1;

    /** 0 beginner, 1 skilled, 2 perfected, 3 one with it. */
    public static int masteryLevel(float experience) {
        int level = 0;
        while (level < MAX_MASTERY && experience >= MASTERY[level + 1]) level++;
        return level;
    }

    /** How often it still has to hit until the next mastery level, about. */
    public static int usesLeft(float experience) {
        int level = masteryLevel(experience);
        return level == MAX_MASTERY ? 0 : (int) Math.ceil(MASTERY[level + 1] - experience);
    }

    /** Progress towards the next mastery level, 0 to 1. */
    public static float masteryProgress(float experience) {
        int level = masteryLevel(experience);
        return level == MAX_MASTERY ? 1 : (experience - MASTERY[level]) / (MASTERY[level + 1] - MASTERY[level]);
    }
}
