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

    public static final ModConfigSpec.IntValue BROKEN_ARRAYS = BUILDER
            .comment("How many percent of the teleportation arrays of towns and cities are broken until somebody mends them. 0: none.")
            .defineInRange("brokenArrays", 18, 0, 100);

    public static final ModConfigSpec.DoubleValue HIDDEN_PLACES = BUILDER
            .comment("How many hidden treasures, small worlds and lairs of divine beasts there are. 0: none.")
            .defineInRange("hiddenPlaces", 1.0, 0.0, 1.25);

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

    public static final ModConfigSpec.BooleanValue DAYS_AND_NIGHTS = BUILDER
            .comment("Whether the people of towns have a day of their own: work, the inn in the evening, and a bed at night. false: they walk about all the time, and shops never close.")
            .define("daysAndNights", true);
    public static final ModConfigSpec.DoubleValue NIGHT_THIEVES = BUILDER
            .comment("How often somebody reaches for a purse in the streets of a town at night. 2.0 is twice as often, 0 never.")
            .defineInRange("nightThieves", 1.0, 0.0, 100.0);
    public static final ModConfigSpec.DoubleValue TRAVELLERS = BUILDER
            .comment("How many people are on the way outside of towns. 2.0 is twice as many, 0 nobody.")
            .defineInRange("travellers", 1.0, 0.0, 10.0);
    public static final ModConfigSpec.BooleanValue ROADS = BUILDER
            .comment("Whether new land gets roads between its settlements. Land that is already there never changes.")
            .define("roads", true);
    public static final ModConfigSpec.DoubleValue CARAVANS = BUILDER
            .comment("How many caravans travel between the towns. 2.0 is twice as many, 0 none.")
            .defineInRange("caravans", 1.0, 0.0, 10.0);
    public static final ModConfigSpec.BooleanValue NEWS = BUILDER
            .comment("Whether people tell what happens in the world, and whether its great cultivators rise and fall.")
            .define("news", true);

    public static final ModConfigSpec.DoubleValue BEASTS = BUILDER
            .comment("How many spirit beasts roam the open land, besides those that live there anyway. 2.0 is twice as many, 0 none.")
            .defineInRange("beasts", 1.0, 0.0, 10.0);
    public static final ModConfigSpec.DoubleValue BEAST_TIDES = BUILDER
            .comment("Days between two beast tides for one player, on average. 0: there are none.")
            .defineInRange("beastTides", 10.0, 0.0, 1000.0);
    public static final ModConfigSpec.DoubleValue HERB_GROWTH = BUILDER
            .comment("How fast planted herbs grow old. 2.0 is twice as fast, 0 never.")
            .defineInRange("herbGrowth", 1.0, 0.0, 1000.0);
    public static final ModConfigSpec.BooleanValue VEIN_OWNERS = BUILDER
            .comment("Whether strong spirit veins belong to somebody. false: everybody may sit everywhere.")
            .define("veinOwners", true);

    public static final ModConfigSpec.BooleanValue MASTERS = BUILDER
            .comment("Whether great cultivators take on disciples, and get into danger. false: those who already have a master keep them, but nothing more happens.")
            .define("masters", true);
    public static final ModConfigSpec.BooleanValue INNER_DEMONS = BUILDER
            .comment("Whether what the player has done comes back during breakthroughs.")
            .define("innerDemons", true);
    public static final ModConfigSpec.DoubleValue KNOCKBACK = BUILDER
            .comment("How far hits push in fights with techniques, relics, cultivators and spirit beasts. 1 is as much as usual in the game.")
            .defineInRange("knockback", 0.4, 0.0, 2.0);

    static final ModConfigSpec SPEC = BUILDER.build();

    private static final ModConfigSpec.Builder CLIENT_BUILDER = new ModConfigSpec.Builder();
    /** Only what one player sees, so everybody has their own. */
    public static final ModConfigSpec.DoubleValue PARTICLES = CLIENT_BUILDER
            .comment("How much of the loose Qi in the air is shown. 1.0 all of it, 0 none. Signs that matter in a fight are always shown.")
            .defineInRange("particles", 1.0, 0.0, 1.0);
    private static final ModConfigSpec.BooleanValue TITLE_SCREEN = CLIENT_BUILDER
            .comment("Whether the title screen shows the world of this mod. Off: Minecraft's own title screen, or that of another mod.")
            .define("titleScreen", true);
    public static final ModConfigSpec.BooleanValue TASK_LIST = CLIENT_BUILDER
            .comment("Whether the tasks somebody has given you are shown at the side of the screen, with how far they are.")
            .define("taskList", true);
    static final ModConfigSpec CLIENT_SPEC = CLIENT_BUILDER.build();

    /** Also asked before the settings are read. */
    public static boolean titleScreen() { return CLIENT_SPEC.isLoaded() && TITLE_SCREEN.get(); }

    private Config() {}
}
