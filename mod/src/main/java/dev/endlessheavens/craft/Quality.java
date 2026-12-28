package dev.endlessheavens.craft;

import com.mojang.serialization.Codec;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** How well something was made. */
public enum Quality implements StringRepresentable {
    FLAWED(0.6F, 1.6F, 0x9A927F), COMMON(1, 1, 0xE9E1CF), FINE(1.4F, 0.6F, 0x7FD07F), HEAVENLY(2, 0, 0xFFD65C);

    public static final Codec<Quality> CODEC = StringRepresentable.fromEnum(Quality::values);
    public final float strength;
    /** How much of a pill's poison is left. */
    public final float poison;
    public final int color;

    Quality(float strength, float poison, int color) {
        this.strength = strength;
        this.poison = poison;
        this.color = color;
    }

    public static Quality of(net.minecraft.world.item.ItemStack stack) { return stack.getOrDefault(dev.endlessheavens.item.ModItems.QUALITY.get(), COMMON); }

    public net.minecraft.world.item.ItemStack on(net.minecraft.world.item.ItemStack stack) {
        stack.set(dev.endlessheavens.item.ModItems.QUALITY.get(), this);
        return stack;
    }

    /** What a weapon gains from it. Less than a pill does, because a weapon grows by itself. */
    public float edge() { return switch (this) { case FLAWED -> 0.88F; case COMMON -> 1; case FINE -> 1.12F; case HEAVENLY -> 1.25F; }; }

    /** Things that somebody found, and nobody signed. */
    public static Quality found(net.minecraft.util.RandomSource random) {
        int roll = random.nextInt(100);
        return roll < 22 ? FLAWED : roll < 76 ? COMMON : roll < 95 ? FINE : HEAVENLY;
    }

    /** For the pictures of items, see tools/quality.py. */
    public float picture() { return switch (this) { case COMMON -> 0; case FLAWED -> 0.1F; case FINE -> 0.2F; case HEAVENLY -> 0.3F; }; }

    /** The name of something in the colour of its quality. Ordinary things stay white. */
    public Component paint(Component name) { return this == COMMON ? name : name.copy().withColor(color); }
    public Component line() { return Component.translatable("tooltip.endlessheavens.quality", displayName()).withStyle(net.minecraft.ChatFormatting.GRAY); }

    /** From a score of 0 to 100. Null means it failed. */
    @Nullable
    public static Quality of(int score) { return score < 35 ? null : score < 60 ? FLAWED : score < 80 ? COMMON : score < 93 ? FINE : HEAVENLY; }

    @Override
    public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    public Component displayName() { return Component.translatable("quality.endlessheavens." + getSerializedName()).withColor(color); }
}
