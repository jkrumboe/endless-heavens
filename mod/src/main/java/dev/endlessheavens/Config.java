package dev.endlessheavens;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Balance values, editable per world in serverconfig/endlessheavens-server.toml. */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue CULTIVATION_SPEED = BUILDER
            .comment("How fast cultivation progress is gained. 2.0 is twice as fast.")
            .defineInRange("cultivationSpeed", 1.0, 0.01, 1000.0);
    public static final ModConfigSpec.DoubleValue WEAKER_DAMAGE_FACTOR = BUILDER
            .comment("Damage dealt to someone one realm above you is multiplied by this, once per realm of difference.")
            .defineInRange("weakerDamageFactor", 0.25, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue STRONGER_DAMAGE_BONUS = BUILDER
            .comment("Extra damage dealt to someone below you, per realm of difference. 0.5 means +50%.")
            .defineInRange("strongerDamageBonus", 0.5, 0.0, 10.0);
    public static final ModConfigSpec.DoubleValue TRIBULATION_DAMAGE = BUILDER
            .comment("Base damage of each tribulation lightning strike (2 = one heart).")
            .defineInRange("tribulationDamage", 5.0, 0.0, 1000.0);
    public static final ModConfigSpec.BooleanValue POWERFUL_MOBS_HAVE_REALMS = BUILDER
            .comment("Whether very tough mobs (80+ and 150+ max health) count as higher realms.")
            .define("powerfulMobsHaveRealms", true);

    public static final ModConfigSpec.DoubleValue SPACE_CRACKS = BUILDER
            .comment("How often space tears open near cultivators from Qi Transformation on. 2.0 is twice as often, 0 never.")
            .defineInRange("spaceCracks", 1.0, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue SECRET_REALMS = BUILDER
            .comment("Days between two secret realms, on average. 0: none will ever open.")
            .defineInRange("secretRealms", 3.0, 0.0, 1000.0);

    public enum BirthMode { CHOOSE, RANDOM, OFF }
    public static final ModConfigSpec.EnumValue<BirthMode> BIRTH = BUILDER
            .comment("How new characters are born. RANDOM: heaven decides, CHOOSE: the player picks a life, OFF: everybody begins at the world's spawn with nothing.")
            .defineEnum("birth", BirthMode.RANDOM);
    public static final ModConfigSpec.BooleanValue STORY = BUILDER
            .comment("Whether the story is told: chapters, events in the cities, and enemies who remember.")
            .define("story", true);

    static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {}
}
