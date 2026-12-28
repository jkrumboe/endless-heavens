package dev.endlessheavens.craft;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;

/** What a spirit weapon has become: its grade from the forge, and what it has learned in battle. */
public record WeaponSoul(int grade, float growth, float craft) {
    public static final WeaponSoul NEW = new WeaponSoul(0, 0, 0);
    public static final Codec<WeaponSoul> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("grade").forGetter(WeaponSoul::grade),
            Codec.FLOAT.fieldOf("growth").forGetter(WeaponSoul::growth), Codec.FLOAT.fieldOf("craft").forGetter(WeaponSoul::craft)).apply(i, WeaponSoul::new));
    public static final int LAST_GRADE = 3;
    /** Needs iron from the stars. */
    public static final int STAR_GRADE = 4;
    public static final int[] COLORS = {0xE9E1CF, 0x6FD0E8, 0xD8A04A, 0xFFD65C, 0x9DB4FF};

    /** Every level takes longer than the one before: 10, 30, 60, 100... */
    public int level() { return Math.min(highestLevel(), (int) ((Math.sqrt(1 + growth * 0.8) - 1) / 2)); }
    public int highestLevel() { return 3 * (grade + 1); }
    public boolean isRipe() { return level() >= highestLevel(); }
    /** The weapon has woken up and fights on its own. */
    public boolean isAwake() { return grade >= LAST_GRADE && level() >= 10; }

    public WeaponSoul grow(float amount) { return isRipe() ? this : new WeaponSoul(grade, growth + amount, craft); }
    public WeaponSoul upgrade(float craft) { return new WeaponSoul(Math.min(STAR_GRADE, grade + 1), growth, this.craft + craft); }
    public double damage() { return 2.5 * grade + 0.5 * level() + craft; }
    public double techniqueBonus() { return 0.05 * (grade + 1) + 0.01 * level(); }
    public Component gradeName() { return Component.translatable("grade.endlessheavens.weapon." + grade).withColor(COLORS[grade]); }
}
