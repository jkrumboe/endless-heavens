package dev.endlessheavens.block;

import dev.endlessheavens.EndlessHeavens;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Furniture, treasures and big signs. Names, models and recipes come from tools/furniture.py. */
public final class FurnitureBlocks {
    public static final String[] COLORS = {"red", "azure", "jade", "violet", "gold", "black"};
    public static final String[] THRONES = {"dragon", "cloud", "shadow", "moon", "mountain", "lotus", "sun"};
    public static final Map<String, DeferredBlock<MonumentBlock>> MONUMENTS = new LinkedHashMap<>();
    public static final DeferredBlock<PedestalBlock> PEDESTAL;
    public static final List<DeferredBlock<TreasureChestBlock>> CHESTS = new ArrayList<>();
    public static final List<DeferredBlock<ChimeBlock>> CHIMES = new ArrayList<>();
    public static final List<DeferredBlock<dev.endlessheavens.board.BoardBlock>> BOARDS = new ArrayList<>();
    /** Cannot be seen: gives giant blades something solid. */
    public static final DeferredBlock<Block> CORE = ModBlocks.BLOCKS.register("monument_core", () -> new CoreBlock(Properties.of().noOcclusion().strength(1F).noLootTable()
            .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).pushReaction(PushReaction.BLOCK)));

    static {
        Supplier<Properties> wood = () -> Properties.of().mapColor(MapColor.COLOR_BROWN).strength(1.5F, 3F).sound(SoundType.WOOD).ignitedByLava().noOcclusion();
        Supplier<Properties> stone = () -> Properties.of().mapColor(MapColor.STONE).strength(1.5F, 6F).sound(SoundType.STONE).noOcclusion();
        Supplier<Properties> metal = () -> Properties.of().mapColor(MapColor.GOLD).strength(2F, 6F).sound(SoundType.COPPER).noOcclusion();
        Supplier<Properties> pot = () -> Properties.of().mapColor(MapColor.SNOW).strength(0.4F).sound(SoundType.DECORATED_POT).noOcclusion();
        Supplier<Properties> cloth = () -> Properties.of().mapColor(MapColor.COLOR_RED).strength(0.3F).sound(SoundType.WOOL).ignitedByLava().noOcclusion();

        for (String c : COLORS) DecoBlocks.add(c + "_cushion", () -> new SeatBlock(cloth.get(), 0.16, true, 1, 0, 1, 15, 3, 15));
        DecoBlocks.add("drum_stool", () -> new SeatBlock(wood.get(), 0.56, false, 3, 0, 3, 13, 9.6, 13));
        DecoBlocks.add("long_bench", () -> new SeatBlock(wood.get(), 0.52, false, 0, 0, 5, 16, 9, 11));
        DecoBlocks.add("scholar_chair", () -> new SeatBlock(wood.get(), 0.56, false, 1, 0, 1, 15, 9.6, 15));
        DecoBlocks.add("official_chair", () -> new SeatBlock(wood.get(), 0.56, false, 1, 0, 1, 15, 9.6, 15));
        for (String t : THRONES) DecoBlocks.add(t + "_throne", () -> new SeatBlock(metal.get().lightLevel(s -> 6), 0.6, false, 0, 0, 0, 16, 10, 16));

        ornament("low_table", wood, 0, 0, 0, 16, 8, 16);
        ornament("tea_table", wood, 0, 0, 0, 16, 8, 16);
        for (var game : dev.endlessheavens.board.BoardBlock.Game.values()) BOARDS.add(DecoBlocks.add(game.id() + "_table", () -> new dev.endlessheavens.board.BoardBlock(wood.get(), game)));
        for (String t : new String[] {"square_table", "feast_table", "writing_desk"}) ornament(t, wood, 0, 0, 0, 16, 16, 16);
        DecoBlocks.add("altar_table", () -> new OrnamentBlock(wood.get().lightLevel(s -> 9), true, 0, 0, 2, 16, 16, 14));
        ornament("shop_counter", wood, 0, 0, 0, 16, 16, 16);
        for (String s : new String[] {"scroll_shelf", "curio_shelf", "herb_cabinet"}) DecoBlocks.add(s, () -> new OrnamentBlock(Properties.of().mapColor(MapColor.COLOR_BROWN).strength(1.5F, 3F).sound(SoundType.CHISELED_BOOKSHELF).ignitedByLava(), false, 0, 0, 0, 16, 16, 16));
        ornament("weapon_rack", wood, 0, 0, 4, 16, 16, 13);
        ornament("treasure_heap", metal, 0, 0, 1, 16, 6, 15);
        for (TreasureChestBlock.Kind k : TreasureChestBlock.Kind.values()) CHESTS.add(DecoBlocks.add(k.id() + "_chest", () -> new TreasureChestBlock((k.ordinal() < 2 ? wood : stone).get().strength(2.5F, k == TreasureChestBlock.Kind.LACQUER ? 3 : 8), k)));
        DecoBlocks.add("spirit_stone_heap", () -> new OrnamentBlock(metal.get().sound(SoundType.AMETHYST_CLUSTER).lightLevel(s -> 9), false, 1, 0, 1, 15, 14, 15));
        DecoBlocks.add("radiant_spirit_stone_heap", () -> new OrnamentBlock(metal.get().sound(SoundType.AMETHYST_CLUSTER).lightLevel(s -> 13), false, 1, 0, 1, 15, 14, 15));

        ornament("porcelain_vase", pot, 3, 0, 3, 13, 13, 13);
        ornament("blossom_vase", pot, 3, 0, 3, 13, 14, 13);
        ornament("vase_stand", pot, 3, 0, 3, 13, 16, 13);
        ornament("bonsai", pot, 1, 0, 3, 15, 14, 13);
        DecoBlocks.add("candle_stand", () -> new OrnamentBlock(metal.get().lightLevel(s -> 14), false, 4, 0, 4, 12, 16, 12));
        DecoBlocks.add("bronze_brazier", () -> new OrnamentBlock(metal.get().lightLevel(s -> 14), true, 0, 0, 0, 16, 12, 16));
        ornament("folding_screen", wood, 0, 0, 6, 16, 16, 10);
        for (String s : new String[] {"landscape_scroll", "bamboo_scroll", "calligraphy_scroll"}) DecoBlocks.add(s, () -> new OrnamentBlock(cloth.get().noCollission(), false, 1, 0, 14, 15, 16, 16));
        for (String c : COLORS) DecoBlocks.add(c + "_curtain", () -> new OrnamentBlock(cloth.get().noCollission(), false, 0, 0, 13, 16, 16, 16));
        for (String c : COLORS) DecoBlocks.add(c + "_rug", () -> new OrnamentBlock(cloth.get(), false, 0, 0, 0, 16, 0.6, 16));
        DecoBlocks.add("bed_canopy", () -> new OrnamentBlock(cloth.get().noCollission(), false, 0, 8, 0, 16, 16, 16));
        DecoBlocks.add("stone_lantern", () -> new OrnamentBlock(stone.get().lightLevel(s -> 13), false, 2, 0, 2, 14, 16, 14));
        CHIMES.add(DecoBlocks.add("war_drum", () -> new ChimeBlock(wood.get(), ChimeBlock.Kind.DRUM, 0, 0, 1, 16, 23, 15)));
        CHIMES.add(DecoBlocks.add("bronze_bell", () -> new ChimeBlock(metal.get(), ChimeBlock.Kind.BELL, 0, 0, 3, 16, 28, 13)));
        CHIMES.add(DecoBlocks.add("bronze_gong", () -> new ChimeBlock(metal.get(), ChimeBlock.Kind.GONG, 0, 0, 5, 16, 23, 11)));
        ornament("skeleton_remains", stone, 2, 0, 0, 14, 4, 16);
        ornament("sitting_skeleton", stone, 3, 0, 4, 13, 14, 15);
        ornament("bone_pile", stone, 1, 0, 1, 15, 6, 15);
        ornament("stone_coffin", stone, 0, 0, 0, 16, 14, 16);
        DecoBlocks.add("tomb_floor", () -> new Block(stone.get()));
        for (TrapBlock.Kind k : TrapBlock.Kind.values()) DecoBlocks.add(k.name().toLowerCase(java.util.Locale.ROOT) + "_trap", () -> new TrapBlock(stone.get().noLootTable(), k));
        PEDESTAL = DecoBlocks.add("treasure_pedestal", () -> new PedestalBlock(metal.get().strength(3F, 1200F).lightLevel(s -> 8)));

        for (String s : new String[] {"azure_cloud", "thousand_shadows", "crimson_moon", "iron_mountain", "hundred_herbs", "nine_heavens", "city", "treasure", "shen", "du", "guan", "ye", "jin", "lu"})
            monument(s + "_emblem", MonumentBlock.Shape.SIGN, s.equals("crimson_moon") || s.equals("nine_heavens") ? 15 : 10);
        monument("floating_crimson_moon", MonumentBlock.Shape.FLOATING, 15);
        for (String s : new String[] {"great_cloud_sword", "great_shadow_fang", "great_moon_saber", "great_dawn_sword", "great_iron_sword"}) monument(s, MonumentBlock.Shape.PLANTED, 9);
        DecoBlocks.add("clan_banner", () -> new dev.endlessheavens.clan.ClanBanner(Properties.of().mapColor(MapColor.WOOL).strength(0.8F).sound(SoundType.WOOL).noOcclusion().noCollission()));
        for (dev.endlessheavens.hidden.Trials.Kind k : dev.endlessheavens.hidden.Trials.Kind.values()) DecoBlocks.add("trial_stone_" + k.id(), () -> new dev.endlessheavens.hidden.TrialBlock(stone.get().strength(-1F, 3600000F).noLootTable().lightLevel(s -> 12), k));
        DecoBlocks.add("realm_heart", () -> new dev.endlessheavens.hidden.TrialBlock(stone.get().strength(-1F, 3600000F).noLootTable().lightLevel(s -> 15), null));
        monument("great_mountain_hammer", MonumentBlock.Shape.STANDING, 9);
        for (String s : new String[] {"sword", "sage", "general", "lotus", "dragon"}) MONUMENTS.put("statue_" + s, DecoBlocks.add("statue_" + s, () -> new MonumentBlock(stone.get().strength(2F, 1200F), MonumentBlock.Shape.STATUE)));
        // Market stalls, see tools/market.py
        for (String c : new String[] {"red", "orange", "yellow", "light_blue", "lime", "white", "purple"}) {
            ornament(c + "_awning", cloth, 0, 0, 0, 16, 7, 16);
            ornament(c + "_awning_ridge", cloth, 0, 7, 0, 16, 12, 16);
        }
        ornament("stall_post", wood, 6, 0, 6, 10, 16, 10);
        ornament("stall_post_top", wood, 6, 0, 6, 10, 16, 10);
        for (String g : new String[] {"fruit", "herbs", "fish", "buns", "cloth", "pottery", "blades", "books"}) ornament("counter_" + g, wood, 0, 0, 1, 16, 14, 15);
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MonumentEntity>> MONUMENT_ENTITY = EndlessHeavens.BLOCK_ENTITIES.register("monument",
            () -> BlockEntityType.Builder.of(MonumentEntity::new, MONUMENTS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PedestalEntity>> PEDESTAL_ENTITY = EndlessHeavens.BLOCK_ENTITIES.register("pedestal",
            () -> BlockEntityType.Builder.of(PedestalEntity::new, PEDESTAL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TreasureChestBlock.Entity>> CHEST_ENTITY = EndlessHeavens.BLOCK_ENTITIES.register("treasure_chest",
            () -> BlockEntityType.Builder.of(TreasureChestBlock.Entity::new, CHESTS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChimeBlock.Entity>> CHIME_ENTITY = EndlessHeavens.BLOCK_ENTITIES.register("chime",
            () -> BlockEntityType.Builder.of(ChimeBlock.Entity::new, CHIMES.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.endlessheavens.board.BoardEntity>> BOARD_ENTITY = EndlessHeavens.BLOCK_ENTITIES.register("board",
            () -> BlockEntityType.Builder.of(dev.endlessheavens.board.BoardEntity::new, BOARDS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));

    private FurnitureBlocks() {}

    static void init() {}

    private static void ornament(String name, Supplier<Properties> p, double... box) { DecoBlocks.add(name, () -> new OrnamentBlock(p.get(), false, box)); }
    private static void monument(String name, MonumentBlock.Shape shape, int light) {
        MONUMENTS.put(name, DecoBlocks.add(name, () -> new MonumentBlock(Properties.of().mapColor(MapColor.GOLD).strength(2F, 1200F).sound(SoundType.METAL).noOcclusion().lightLevel(s -> light), shape)));
    }
}
