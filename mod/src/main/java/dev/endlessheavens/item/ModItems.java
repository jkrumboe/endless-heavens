package dev.endlessheavens.item;

import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.SwordItem;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.array.ArrayItem;
import dev.endlessheavens.array.ArrayKind;
import dev.endlessheavens.array.SealScriptItem;
import dev.endlessheavens.block.DecoBlocks;
import dev.endlessheavens.cultivation.Manual;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.own.BlueprintItem;
import dev.endlessheavens.own.Hall;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.PillItem;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.TalismanItem;
import dev.endlessheavens.craft.RobeItem;
import dev.endlessheavens.craft.WeaponItem;
import net.minecraft.world.item.ArmorItem;
import dev.endlessheavens.craft.WeaponSoul;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndlessHeavens.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, EndlessHeavens.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EndlessHeavens.MODID);

    /** Which cultivation art a manual teaches. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Manual>> MANUAL =
            COMPONENTS.registerComponentType("manual", b -> b.persistent(Manual.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(Manual.CODEC)));

    /** Which technique a scroll teaches. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Technique>> TECHNIQUE =
            COMPONENTS.registerComponentType("technique", b -> b.persistent(Technique.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(Technique.CODEC)));

    public static final DeferredItem<ScrollItem> TECHNIQUE_SCROLL = ITEMS.registerItem("technique_scroll", ScrollItem::new,
            new Item.Properties().stacksTo(1));
    public static final DeferredItem<ManualItem> CULTIVATION_MANUAL = ITEMS.registerItem("cultivation_manual", ManualItem::new,
            new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> ROGUE_CULTIVATOR_EGG = ITEMS.register("rogue_cultivator_spawn_egg",
            () -> new DeferredSpawnEggItem(EndlessHeavens.ROGUE_CULTIVATOR, 0x2B2B3A, 0x4FD8E8, new Item.Properties()));
    public static final DeferredItem<Item> BONE_CULTIVATOR_EGG = ITEMS.register("bone_cultivator_spawn_egg",
            () -> new DeferredSpawnEggItem(EndlessHeavens.BONE_CULTIVATOR, 0xE4D8BE, 0x4C4454, new Item.Properties()));

    public static final DeferredItem<QiItem> SPIRIT_STONE = ITEMS.registerItem("spirit_stone", p -> new StoneItem(p, 0, 80, 0)),
            MIDDLE_STONE = ITEMS.registerItem("middle_spirit_stone", p -> new StoneItem(p, 1, 900, 6)),
            HIGH_STONE = ITEMS.registerItem("high_spirit_stone", p -> new StoneItem(p, 2, 10000, 80), new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)),
            SUPREME_STONE = ITEMS.registerItem("supreme_spirit_stone", p -> new StoneItem(p, 3, 120000, 1000), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC));
    public static final DeferredItem<RiverBoatItem> SAMPAN = ITEMS.registerItem("sampan", p -> new RiverBoatItem(p, EndlessHeavens.SAMPAN), new Item.Properties().stacksTo(1)),
            DRAGON_BOAT = ITEMS.registerItem("dragon_boat", p -> new RiverBoatItem(p, EndlessHeavens.DRAGON_BOAT), new Item.Properties().stacksTo(1));
    public static final DeferredItem<BeastCore> BEAST_CORE = ITEMS.registerItem("beast_core", BeastCore::new);
    /** From the divine beasts. */
    public static final Map<SpiritBeast.Kind, DeferredItem<DivineTrophy>> TROPHIES = new EnumMap<>(SpiritBeast.Kind.class);
    static {
        trophy("vermilion_feather", SpiritBeast.Kind.VERMILION_BIRD, dev.endlessheavens.cultivation.Stat.QI_REGEN.of(0.15));
        trophy("white_tiger_fang", SpiritBeast.Kind.WHITE_TIGER, dev.endlessheavens.cultivation.Stat.ATTACK.of(0.08));
        trophy("black_tortoise_scale", SpiritBeast.Kind.BLACK_TORTOISE, dev.endlessheavens.cultivation.Stat.HEALTH.of(0.1));
    }
    private static void trophy(String name, SpiritBeast.Kind beast, dev.endlessheavens.cultivation.Stat.Bonus bonus) { TROPHIES.put(beast, ITEMS.registerItem(name, p -> new DivineTrophy(p, beast, bonus), new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC))); }
    public static final DeferredItem<SoulLotusItem> SOUL_LOTUS = ITEMS.registerItem("soul_lotus", SoulLotusItem::new, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC));
    /** Half of it is with the master. */
    public static final DeferredItem<dev.endlessheavens.heart.SlipItem> JADE_SLIP = ITEMS.registerItem("jade_slip", dev.endlessheavens.heart.SlipItem::new, new Item.Properties().stacksTo(1));
    /** From the guilds, for those who have passed. */
    public static final java.util.Map<dev.endlessheavens.craft.Craft, DeferredItem<Item>> BADGES = new java.util.EnumMap<>(dev.endlessheavens.craft.Craft.class);
    static { for (var craft : dev.endlessheavens.craft.Craft.values()) BADGES.put(craft, ITEMS.registerItem(craft.id() + "_badge", dev.endlessheavens.heart.BadgeItem::new, new Item.Properties().stacksTo(1))); }
    /** From the hearts of secret realms. */
    public static final DeferredItem<dev.endlessheavens.hidden.RealmTreasure> MOON_DEW = ITEMS.registerItem("moon_dew", p -> new dev.endlessheavens.hidden.RealmTreasure(p, true), new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)),
            STAR_MARROW = ITEMS.registerItem("star_marrow", p -> new dev.endlessheavens.hidden.RealmTreasure(p, false), new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC));
    public static final DeferredItem<SectLetterItem> SECT_LETTER = ITEMS.registerItem("sect_letter", SectLetterItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Quality>> QUALITY =
            COMPONENTS.registerComponentType("quality", b -> b.persistent(Quality.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(Quality.CODEC)));
    /** What a beast core comes from. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BeastCore.Core>> CORE =
            COMPONENTS.registerComponentType("beast_core", b -> b.persistent(BeastCore.Core.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(BeastCore.Core.CODEC)));
    /** The name of the player who made it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MAKER =
            COMPONENTS.registerComponentType("maker", b -> b.persistent(com.mojang.serialization.Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<WeaponSoul>> SOUL =
            COMPONENTS.registerComponentType("weapon_soul", b -> b.persistent(WeaponSoul.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(WeaponSoul.CODEC)));
    public static final DeferredItem<HandbookItem> HANDBOOK = ITEMS.registerItem("handbook", HandbookItem::new, new Item.Properties().stacksTo(1));
    public static final Map<Hall, DeferredItem<BlueprintItem>> BLUEPRINTS = new EnumMap<>(Hall.class);
    public static final Map<Pill, DeferredItem<PillItem>> PILLS = new EnumMap<>(Pill.class);
    public static final Map<TalismanItem.Kind, DeferredItem<TalismanItem>> TALISMANS = new EnumMap<>(TalismanItem.Kind.class);
    public static final Map<ArrayKind, DeferredItem<ArrayItem>> ARRAYS = new EnumMap<>(ArrayKind.class);
    public static final DeferredItem<SealScriptItem> SEALING_SCRIPT = ITEMS.registerItem("sealing_script", SealScriptItem::new, new Item.Properties().stacksTo(16));
    /** Somebody is waiting for it. */
    public static final DeferredItem<Item> PARCEL = ITEMS.registerItem("parcel", Item::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> MOONCAKE = ITEMS.registerItem("mooncake", Item::new, new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(5).saturationModifier(0.8F).alwaysEdible().build()));
    public static final DeferredItem<dev.endlessheavens.city.SkyLantern.LanternItem> SKY_LANTERN = ITEMS.registerItem("sky_lantern", dev.endlessheavens.city.SkyLantern.LanternItem::new);
    /** Torn out of the space between the worlds. */
    public static final DeferredItem<Item> VOID_SHARD = ITEMS.registerItem("void_shard", Item::new, new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON));
    /** Space that has grown solid. Everything that holds or crosses space is made with it. */
    public static final DeferredItem<Item> SPATIAL_STONE = ITEMS.registerItem("spatial_stone", Item::new, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));
    public static final DeferredItem<SpatialTalismanItem> SPATIAL_TALISMAN = ITEMS.registerItem("spatial_talisman", SpatialTalismanItem::new, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RingItem.Contents>> RING =
            COMPONENTS.registerComponentType("ring", b -> b.persistent(RingItem.Contents.CODEC).networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(RingItem.Contents.CODEC)));
    public static final Map<RingItem.Rank, DeferredItem<RingItem>> RINGS = new EnumMap<>(RingItem.Rank.class);
    static {
        for (RingItem.Rank r : RingItem.Rank.values()) RINGS.put(r, ITEMS.registerItem(r.id(), p -> new RingItem(p, r), new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.values()[r.ordinal()])));
    }
    /** From the stars: for ships, and for weapons that have outgrown heaven. */
    public static final DeferredItem<Item> STAR_IRON = ITEMS.registerItem("star_iron", Item::new, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)),
            VOID_PEARL = ITEMS.registerItem("void_pearl", Item::new, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));
    public static final DeferredItem<dev.endlessheavens.star.StarShipItem> STAR_SHIP = ITEMS.registerItem("star_ship", dev.endlessheavens.star.StarShipItem::new, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC));
    public static final Map<WeaponItem.Kind, DeferredItem<WeaponItem>> WEAPONS = new EnumMap<>(WeaponItem.Kind.class);
    public static final Map<RobeItem.Piece, DeferredItem<RobeItem>> ROBES = new java.util.LinkedHashMap<>();
    /** What the guards of towns wear. */
    public static final Map<ArmorItem.Type, DeferredItem<ArmorItem>> GUARD = new EnumMap<>(ArmorItem.Type.class);
    /** What people without a spirit weapon fight with. */
    public static final DeferredItem<SwordItem> IRON_JIAN = iron("iron_jian", 3, -2.4F), IRON_DAO = iron("iron_dao", 4, -2.6F), IRON_QIANG = iron("iron_qiang", 4.5F, -2.8F);
    /** Calls the beasts that have chosen its owner. */
    public static final DeferredItem<dev.endlessheavens.wild.WhistleItem> BEAST_WHISTLE = ITEMS.registerItem("beast_whistle", dev.endlessheavens.wild.WhistleItem::new, new Item.Properties().stacksTo(1));
    public static final TagKey<Item> HERBS = TagKey.create(Registries.ITEM, EndlessHeavens.id("herbs"));

    static {
        for (Hall hall : Hall.values()) BLUEPRINTS.put(hall, ITEMS.registerItem("blueprint_" + hall.id(), p -> new BlueprintItem(p, hall)));
        for (Pill pill : Pill.values()) PILLS.put(pill, ITEMS.registerItem(pill.item(), p -> new PillItem(p, pill), new Item.Properties().stacksTo(16)));
        for (TalismanItem.Kind kind : TalismanItem.Kind.values()) TALISMANS.put(kind, ITEMS.registerItem(kind.id(), p -> new TalismanItem(p, kind), new Item.Properties().stacksTo(16)));
        for (WeaponItem.Kind kind : WeaponItem.Kind.values()) WEAPONS.put(kind, ITEMS.registerItem(kind.id(), p -> new WeaponItem(p, kind)));
        for (RobeItem.Piece piece : RobeItem.Piece.EVERY) ROBES.put(piece, ITEMS.registerItem(piece.id(), p -> new RobeItem(p, piece)));
        for (ArmorItem.Type t : ArmorItem.Type.values()) if (t != ArmorItem.Type.BODY) GUARD.put(t, ITEMS.registerItem("iron_guard_" + t.getName(), p -> new ArmorItem(RobeItem.IRON, t, p.durability(t.getDurability(15)))));
        for (ArrayKind kind : ArrayKind.values()) ARRAYS.put(kind, ITEMS.registerItem(kind.id() + "_array", p -> new ArrayItem(p, kind), new Item.Properties().stacksTo(16)));
        int[][] eggs = {{0xF4EFE6, 0xE8743A}, {0xDDE4E8, 0x3A4654}, {0x6B5140, 0x9AA3AD}, {0x3F9C8C, 0xE8C860}, {0x46605C, 0xCEE8E2}, {0xF8F8F4, 0xCE2C30}, {0x4A5480, 0xFAF0BE}, {0xF2F4FA, 0xEEBAC4}, {0x5C7296, 0xE6F0FF}, {0x92222A, 0xE2B05C}, {0x1A1E46, 0x78E2F4}, {0x2C3268, 0xF6CE6E}, {0xDCE8F4, 0x5C8CC0}, {0xD8321E, 0xFFC24A}, {0xF4F2EA, 0x2A2C34}, {0x22343A, 0x5AB0C8}};
        for (SpiritBeast.Kind kind : SpiritBeast.Kind.values()) {
            int[] colors = eggs[kind.ordinal()];
            ITEMS.register(kind.id() + "_spawn_egg", () -> new DeferredSpawnEggItem(EndlessHeavens.BEASTS.get(kind), colors[0], colors[1], new Item.Properties()));
        }
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.endlessheavens"))
                .icon(() -> manual(Manual.HEAVEN_SWALLOWING)).displayItems((params, out) -> {
                    for (Manual m : Manual.values()) if (m != Manual.BREATHING_BASICS) out.accept(manual(m));
                    for (Technique t : Technique.values()) if (t != Technique.QI_PALM && !t.isFused()) out.accept(scroll(t));
                    ITEMS.getEntries().forEach(e -> { if (!DecoBlocks.ITEMS.contains(e) && e.get() != CULTIVATION_MANUAL.get() && e.get() != TECHNIQUE_SCROLL.get() && !isCrafted(e.get())) out.accept(e.get()); });
                    for (var root : dev.endlessheavens.cultivation.SpiritRoot.values()) out.accept(BeastCore.of(root, dev.endlessheavens.cultivation.Realm.GOLDEN_CORE, false, 1));
                    for (var kind : TROPHIES.keySet()) out.accept(BeastCore.of(kind == SpiritBeast.Kind.VERMILION_BIRD ? dev.endlessheavens.cultivation.SpiritRoot.FIRE : kind == SpiritBeast.Kind.WHITE_TIGER ? dev.endlessheavens.cultivation.SpiritRoot.METAL : dev.endlessheavens.cultivation.SpiritRoot.WATER, dev.endlessheavens.cultivation.Realm.GOLDEN_CORE, true, 1));
                    for (var herb : dev.endlessheavens.block.ModBlocks.HERBS) for (int age = 1; age <= dev.endlessheavens.block.HerbBlock.OLDEST; age++) out.accept(dev.endlessheavens.block.HerbBlock.aged(new ItemStack(herb.get()), age));
                }).build());
        TABS.register("crafts", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.endlessheavens.crafts")).withTabsBefore(EndlessHeavens.id("main"))
                .icon(() -> Quality.HEAVENLY.on(new ItemStack(PILLS.get(Pill.QI_GATHERING).get()))).displayItems((params, out) -> ITEMS.getEntries().stream().filter(e -> isCrafted(e.get())).forEach(e -> {
                    if (e.get() instanceof dev.endlessheavens.craft.Forged f && f.isTreasure()) out.accept(e.get());
                    else for (Quality q : Quality.values()) out.accept(q.on(new ItemStack(e.get())));
                })).build());
        TABS.register("building", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.endlessheavens.building"))
                .icon(() -> new ItemStack(DecoBlocks.ALL.get("gray_tile_eaves").get())).displayItems((params, out) -> DecoBlocks.ITEMS.forEach(i -> out.accept(i.get()))).build());
    }

    private static DeferredItem<SwordItem> iron(String name, float damage, float speed) {
        return ITEMS.registerItem(name, p -> new SwordItem(Tiers.IRON, p.attributes(SwordItem.createAttributes(Tiers.IRON, damage, speed))));
    }

    /** Everything that can be made well or badly. */
    public static boolean isCrafted(Item item) { return item instanceof PillItem || item instanceof dev.endlessheavens.craft.Forged || item instanceof TalismanItem || item instanceof ArrayItem || item instanceof SealScriptItem; }

    private ModItems() {}

    public static ItemStack manual(Manual manual) {
        ItemStack stack = new ItemStack(CULTIVATION_MANUAL.get());
        stack.set(MANUAL.get(), manual);
        return stack;
    }

    public static ItemStack scroll(Technique technique) {
        ItemStack stack = new ItemStack(TECHNIQUE_SCROLL.get());
        stack.set(TECHNIQUE.get(), technique);
        return stack;
    }

    public static void register(IEventBus modBus) {
        RobeItem.MATERIALS.register(modBus);
        COMPONENTS.register(modBus);
        ITEMS.register(modBus);
        RingMenu.MENUS.register(modBus);
        TABS.register(modBus);
    }
}
