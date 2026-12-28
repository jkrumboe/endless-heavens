package dev.endlessheavens.array;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.item.ModItems;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/** What an array does as long as it has Qi. */
public enum ArrayKind implements StringRepresentable {
    GATHERING(8, 600, Qi.JADE), WARDING(12, 600, Qi.GOLD), HEALING(6, 240, 0x8CF08C), CONCEALING(8, 400, 0xB4C8F0), BINDING(9, 300, 0xC070FF),
    KILLING(10, 300, Qi.BLOOD), BARRIER(9, 300, 0x66CCFF),
    /** These two do nothing by themselves. Somebody has to use them, and pays each time. */
    TELEPORT(2.7F, 0, 0xA898FF), VOID(2.7F, 0, 0x8A48FF);

    public final float radius;
    /** How long one spirit stone lasts. */
    public final int seconds;
    public final int color;

    ArrayKind(float radius, int seconds, int color) {
        this.radius = radius;
        this.seconds = seconds;
        this.color = color;
    }

    public boolean burnsStones() { return seconds > 0; }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    @Override
    public String getSerializedName() { return id(); }
    public Component displayName() { return Component.translatable("item.endlessheavens." + id() + "_array"); }
    public ItemStack stack() { return new ItemStack(ModItems.ARRAYS.get(this).get()); }
}
