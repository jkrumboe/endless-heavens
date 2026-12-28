package dev.endlessheavens.block;

import dev.endlessheavens.item.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/** Building blocks for halls, pagodas and city walls. Names, models and recipes come from tools/deco.py. */
public final class DecoBlocks {
    /** All of them by name, in the order of the creative tab. */
    public static final Map<String, DeferredBlock<? extends Block>> ALL = new LinkedHashMap<>();
    public static final List<DeferredItem<? extends Item>> ITEMS = new ArrayList<>();
    public static final String[] ROOFS = {"gray", "jade", "gold", "azure", "crimson"};

    static {
        MapColor[] colors = {MapColor.COLOR_GRAY, MapColor.COLOR_GREEN, MapColor.GOLD, MapColor.COLOR_BLUE, MapColor.COLOR_RED};
        for (int i = 0; i < ROOFS.length; i++) {
            MapColor color = colors[i];
            Supplier<Properties> tile = () -> Properties.of().mapColor(color).requiresCorrectToolForDrops().strength(1.8F, 6F).sound(SoundType.DEEPSLATE_TILES);
            String n = ROOFS[i] + "_tile";
            DeferredBlock<Block> full = add(n + "s", () -> new Block(tile.get()));
            add(n + "_eaves", () -> new EavesBlock(full.get().defaultBlockState(), tile.get().noOcclusion()));
            add(n + "_stairs", () -> new StairBlock(full.get().defaultBlockState(), tile.get().noOcclusion()));
            add(n + "_slab", () -> new SlabBlock(tile.get()));
            add(n + "_ridge", () -> new OrnamentBlock(tile.get().noOcclusion(), false, 0, 0, 4, 16, 9, 12));
            add(n + "_ridge_end", () -> new OrnamentBlock(tile.get().noOcclusion(), false, 4, 0, 0, 12, 16, 14));
        }
        Function<MapColor, Properties> wood = c -> Properties.of().mapColor(c).strength(2F, 3F).sound(SoundType.WOOD).ignitedByLava();
        add("vermilion_pillar", () -> new RotatedPillarBlock(wood.apply(MapColor.COLOR_RED)));
        add("lacquer_pillar", () -> new RotatedPillarBlock(wood.apply(MapColor.COLOR_BLACK)));
        add("gilded_pillar", () -> new RotatedPillarBlock(wood.apply(MapColor.GOLD)));
        add("painted_beam", () -> new Block(wood.apply(MapColor.COLOR_CYAN)));
        add("bracket_set", () -> new OrnamentBlock(wood.apply(MapColor.COLOR_RED).noOcclusion(), false, 2, 0, 0, 14, 16, 16));
        add("lattice_window", () -> new WindowBlock(wood.apply(MapColor.SAND).noOcclusion().lightLevel(s -> s.getValue(WindowBlock.LIT) ? 13 : 6)));
        add("dark_lattice_window", () -> new WindowBlock(wood.apply(MapColor.COLOR_BROWN).noOcclusion()));
        add("vermilion_railing", () -> new FenceBlock(wood.apply(MapColor.COLOR_RED)));
        add("palace_door", () -> new DoorBlock(BlockSetType.OAK, wood.apply(MapColor.COLOR_RED).noOcclusion()));
        Function<MapColor, Properties> stone = c -> Properties.of().mapColor(c).requiresCorrectToolForDrops().strength(1.8F, 6F);
        add("white_plaster", () -> new Block(stone.apply(MapColor.SNOW)));
        add("timbered_plaster", () -> new Block(stone.apply(MapColor.SNOW)));
        add("vermilion_wall", () -> new Block(stone.apply(MapColor.COLOR_RED)));
        for (String n : new String[] {"city_brick", "white_marble"}) {
            MapColor c = n.equals("city_brick") ? MapColor.STONE : MapColor.QUARTZ;
            DeferredBlock<Block> full = add(n + (n.endsWith("brick") ? "s" : ""), () -> new Block(stone.apply(c)));
            add(n + "_stairs", () -> new StairBlock(full.get().defaultBlockState(), stone.apply(c)));
            add(n + "_slab", () -> new SlabBlock(stone.apply(c)));
            add(n.equals("city_brick") ? "city_brick_wall" : "marble_balustrade", () -> new WallBlock(stone.apply(c).forceSolidOn()));
        }
        add("carved_marble", () -> new Block(stone.apply(MapColor.QUARTZ)));
        add("flagstones", () -> new Block(stone.apply(MapColor.STONE)));
        add("carved_flagstones", () -> new Block(stone.apply(MapColor.STONE)));
        Function<Integer, Properties> seal = l -> Properties.of().mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(3F, 1200F).sound(SoundType.DEEPSLATE_BRICKS).lightLevel(s -> l);
        DeferredBlock<Block> sealstone = add("sealstone_bricks", () -> new Block(seal.apply(0)));
        add("sealstone_tiles", () -> new Block(seal.apply(0)));
        add("carved_sealstone", () -> new Block(seal.apply(5)));
        add("sealstone_channel", () -> new Block(seal.apply(6)));
        add("sealstone_pillar", () -> new RotatedPillarBlock(seal.apply(4)));
        add("sealstone_stairs", () -> new StairBlock(sealstone.get().defaultBlockState(), seal.apply(0)));
        add("sealstone_slab", () -> new SlabBlock(seal.apply(0)));
        for (String n : new String[] {"gate_ring", "heaven_ring"}) {
            add(n, () -> new Block(seal.apply(0).mapColor(n.equals("gate_ring") ? MapColor.COLOR_BLACK : MapColor.QUARTZ).sound(SoundType.NETHERITE_BLOCK)));
            add(n + "_rune", () -> new Block(seal.apply(9).mapColor(MapColor.GOLD).sound(SoundType.NETHERITE_BLOCK)));
        }
        add("paper_lantern", () -> new LanternBlock(Properties.of().mapColor(MapColor.COLOR_RED).strength(0.5F).sound(SoundType.WOOL).noOcclusion().lightLevel(s -> 15)));
        add("palace_lantern", () -> new LanternBlock(Properties.of().mapColor(MapColor.GOLD).strength(0.5F).sound(SoundType.WOOL).noOcclusion().lightLevel(s -> 15)));
        add("stone_lion", () -> new OrnamentBlock(stone.apply(MapColor.STONE).noOcclusion(), false, 2, 0, 1, 14, 16, 15));
        add("incense_burner", () -> new OrnamentBlock(stone.apply(MapColor.COLOR_ORANGE).sound(SoundType.COPPER).noOcclusion().lightLevel(s -> 7), true, 1, 0, 1, 15, 15, 15));
        add("hall_plaque", () -> new OrnamentBlock(wood.apply(MapColor.COLOR_BLUE).noOcclusion(), false, 0, 2, 13, 16, 14, 16));
        add("wine_jars", () -> new OrnamentBlock(stone.apply(MapColor.COLOR_BROWN).sound(SoundType.DECORATED_POT).noOcclusion(), false, 1, 0, 1, 15, 12, 15));
        add("cloud", () -> new CloudBlock(Properties.of().mapColor(MapColor.SNOW).strength(0.2F).sound(SoundType.WOOL).noOcclusion().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false)));
    }

    private DecoBlocks() {}

    /** Loads the class, so that everything is registered in time. */
    public static void init() { FurnitureBlocks.init(); }

    static <B extends Block> DeferredBlock<B> add(String name, Supplier<B> block) {
        DeferredBlock<B> b = ModBlocks.BLOCKS.register(name, block);
        ALL.put(name, b);
        ITEMS.add(ModItems.ITEMS.registerSimpleBlockItem(b));
        return b;
    }
}
