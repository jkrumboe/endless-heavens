package dev.endlessheavens.sect;

import com.mojang.serialization.Codec;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Manual;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.technique.Technique;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.Structure;

/** The great powers. Add new ones at the end. */
public enum Sect implements StringRepresentable {
    AZURE_CLOUD(0x6FB7F0, Trial.DUEL, new Lesson(Technique.SWORD_WAVE, 0, 30), new Lesson(Technique.FINGER_RAY, 0, 30), new Lesson(Manual.FLOWING_RIVER, 1, 60), new Lesson(Technique.DRAGON_UPPERCUT, 1, 80),
            new Lesson(Technique.CLOUD_HANDS, 1, 90), new Lesson(Technique.SWORD_RAIN, 2, 180), new Lesson(Technique.CRANE_DIVE, 2, 170), new Lesson(Manual.CLOUD_SWORD, 3, 350), new Lesson(Technique.SWORD_ARRAY, 4, 600), new Lesson(Technique.HEAVEN_SEVERING, 4, 1200)),
    THOUSAND_SHADOWS(0xA98BE0, Trial.HUNT, new Lesson(Technique.NEEDLE_RAIN, 0, 30), new Lesson(Technique.GALE_KICK, 0, 30), new Lesson(Manual.FLOWING_RIVER, 1, 60), new Lesson(Technique.PETAL_BLADES, 1, 90),
            new Lesson(Technique.SOUL_CHIME, 1, 110), new Lesson(Technique.SHADOW_STEP, 2, 180), new Lesson(Technique.SPIRIT_CHAINS, 2, 160), new Lesson(Manual.FORMLESS_SHADOW, 3, 350), new Lesson(Technique.VOID_SWALLOW, 4, 700)),
    CRIMSON_MOON(0xE0484E, Trial.ENDURE, new Lesson(Technique.IRON_BODY, 0, 30), new Lesson(Manual.CRIMSON_BATTLE, 0, 40), new Lesson(Technique.LIONS_ROAR, 1, 80), new Lesson(Technique.TIGER_CLAWS, 1, 80),
            new Lesson(Technique.BLOOD_PALM, 2, 150), new Lesson(Manual.CRIMSON_MOON, 2, 280), new Lesson(Technique.PHOENIX_FLIGHT, 3, 320), new Lesson(Technique.WHITE_TIGER, 4, 650)),
    IRON_MOUNTAIN(0xC2C6D0, Trial.DUEL, new Lesson(Technique.IRON_BODY, 0, 30), new Lesson(Technique.STONE_SPIKES, 0, 35), new Lesson(Manual.STONE_BODY, 1, 60), new Lesson(Technique.DRAGON_UPPERCUT, 1, 80),
            new Lesson(Technique.THOUSAND_FISTS, 1, 90), new Lesson(Technique.MOUNTAIN_CRUSH, 2, 160), new Lesson(Technique.THUNDER_DRUM, 3, 300), new Lesson(Manual.MOUNTAIN_HEART, 3, 350), new Lesson(Technique.MOUNTAIN_SEAL, 4, 900)),
    HUNDRED_HERBS(0x86C96B, Trial.GATHER, new Lesson(Manual.FLOWING_RIVER, 0, 40), new Lesson(Technique.TURTLE_BREATH, 0, 30), new Lesson(Technique.PETAL_BLADES, 1, 80),
            new Lesson(Technique.SPRING_RAIN, 1, 100), new Lesson(Technique.FROZEN_MOON, 1, 110), new Lesson(Technique.WHIRLWIND, 2, 160), new Lesson(Technique.BLACK_TORTOISE, 3, 300), new Lesson(Manual.HUNDRED_HERBS, 3, 320)),
    /** The great power of the Spirit World. */
    NINE_HEAVENS(0xFFE08A, Trial.DUEL, new Lesson(Technique.SWORD_RAIN, 0, 60), new Lesson(Technique.SWORD_ARRAY, 1, 160), new Lesson(Technique.SPRING_RAIN, 1, 120),
            new Lesson(Technique.HEAVEN_PALM, 1, 200), new Lesson(Technique.STAR_FALL, 2, 260), new Lesson(Technique.AZURE_DRAGON, 2, 320), new Lesson(Manual.NINE_HEAVENS, 3, 600), new Lesson(Technique.HEAVEN_SEVERING, 3, 800), new Lesson(Technique.STILL_WORLD, 4, 900), new Lesson(Technique.NINE_SUNS, 4, 1200));

    /** How someone proves they are worthy of joining. */
    public enum Trial { DUEL, HUNT, ENDURE, GATHER }

    /** Something the library teaches, for contribution and only from a certain rank on. */
    public record Lesson(@Nullable Technique technique, @Nullable Manual manual, int rank, int cost) {
        Lesson(Technique t, int rank, int cost) { this(t, null, rank, cost); }
        Lesson(Manual m, int rank, int cost) { this(null, m, rank, cost); }
        public Component displayName() { return technique != null ? technique.displayName() : manual.displayName(); }
        public ItemStack asItem() { return technique != null ? ModItems.scroll(technique) : ModItems.manual(manual); }
    }

    public static final Codec<Sect> CODEC = StringRepresentable.fromEnum(Sect::values);
    public final int color;
    public final Trial trial;
    public final List<Lesson> library;

    Sect(int color, Trial trial, Lesson... library) {
        this.color = color;
        this.trial = trial;
        this.library = List.of(library);
    }

    @Override
    public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    public MutableComponent displayName() { return Component.translatable("sect.endlessheavens." + getSerializedName()).withColor(color); }
    public ResourceKey<Structure> home() { return ResourceKey.create(Registries.STRUCTURE, EndlessHeavens.id(getSerializedName())); }

    /** Righteous and demonic sects attack each other's disciples on sight. */
    public boolean isEnemyOf(@Nullable Sect other) {
        return other != null && (this == CRIMSON_MOON && other.isRighteous() || isRighteous() && other == CRIMSON_MOON);
    }

    public boolean isAbove() { return this == NINE_HEAVENS; }
    public boolean isRighteous() { return this == AZURE_CLOUD || this == IRON_MOUNTAIN; }
    /** Takes part in the war between the righteous and the cult. */
    public boolean isAtWar() { return isRighteous() || this == CRIMSON_MOON; }

    @Nullable
    public static Sect byName(String name) {
        for (Sect s : values()) if (s.getSerializedName().equals(name)) return s;
        return null;
    }
}
