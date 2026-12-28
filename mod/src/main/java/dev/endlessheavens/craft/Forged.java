package dev.endlessheavens.craft;

import dev.endlessheavens.item.ModItems;
import net.minecraft.world.item.ItemStack;

/** Something from a spirit forge: a weapon or a piece of armor. It never breaks, and it grows with its owner. */
public interface Forged {
    /** One of a kind, and not for a smith to make. */
    boolean isTreasure();
    /** The colour of what shines around a treasure. */
    int color();
    /** How often every part has to be worked. */
    int[] shape();
    /** What makes it special, for the page of the forge. */
    String about();

    static WeaponSoul soul(ItemStack stack) { return stack.getOrDefault(ModItems.SOUL.get(), WeaponSoul.NEW); }
}
