package dev.endlessheavens.block;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.world.Gate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndlessHeavens.MODID);
    public static final List<DeferredBlock<HerbBlock>> HERBS = new ArrayList<>();

    static {
        for (String herb : new String[] {"spirit_grass", "moon_orchid", "jade_shoot", "cloud_ginseng", "blood_lotus", "fire_lily"}) {
            HERBS.add(block(herb, () -> new HerbBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak()
                    .sound(SoundType.GRASS).lightLevel(s -> 4).pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ))));
        }
    }

    public static final DeferredBlock<Block> SPIRIT_STONE_ORE = block("spirit_stone_ore", () -> new DropExperienceBlock(UniformInt.of(2, 5),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3F, 3F).lightLevel(s -> 5)));
    public static final DeferredBlock<Block> DEEPSLATE_SPIRIT_STONE_ORE = block("deepslate_spirit_stone_ore", () -> new DropExperienceBlock(UniformInt.of(2, 5),
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).requiresCorrectToolForDrops().strength(4.5F, 3F).lightLevel(s -> 5).sound(SoundType.DEEPSLATE)));

    /** Only in the Spirit World: middle stones, and sometimes a high one. */
    public static final DeferredBlock<Block> RADIANT_ORE = block("radiant_spirit_stone_ore", () -> new DropExperienceBlock(UniformInt.of(4, 9),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops().strength(4F, 3F).lightLevel(s -> 8)));

    public static final DeferredBlock<WorkshopBlock> ALCHEMY_CAULDRON = block("alchemy_cauldron", () -> new WorkshopBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_ORANGE).requiresCorrectToolForDrops().strength(3F, 6F).sound(SoundType.COPPER).noOcclusion().lightLevel(s -> 9), Craft.ALCHEMY, 1, 0, 1, 15, 16, 15));
    public static final DeferredBlock<WorkshopBlock> SPIRIT_FORGE = block("spirit_forge", () -> new WorkshopBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(4F, 8F).sound(SoundType.NETHER_BRICKS).noOcclusion().lightLevel(s -> 11), Craft.SMITHING, 0, 0, 0, 16, 14, 16));
    public static final DeferredBlock<FormationBlock> FORMATION_CORE = block("formation_core", () -> new FormationBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.GOLD).requiresCorrectToolForDrops().strength(2F, 6F).sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> s.getValue(FormationBlock.LIT) ? 10 : 2)));

    public static final DeferredBlock<TestingStoneBlock> TESTING_STONE = block("testing_stone", () -> new TestingStoneBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(6F, 1200F).sound(SoundType.DEEPSLATE).noOcclusion().pushReaction(PushReaction.BLOCK)
            .lightLevel(s -> s.getValue(TestingStoneBlock.LIT) == 0 ? 3 : 5 + 2 * s.getValue(TestingStoneBlock.LIT))));

    public static final DeferredBlock<ChronicleBlock> CHRONICLE = block("chronicle_stele", () -> new ChronicleBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(6F, 1200F).sound(SoundType.STONE).noOcclusion().pushReaction(PushReaction.BLOCK).lightLevel(s -> 5)));

    /** Cannot be broken by hand: a sect ends through its own pages. */
    public static final DeferredBlock<SectBannerBlock> SECT_BANNER = block("sect_banner", () -> new SectBannerBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_RED).strength(-1F, 3600000F).noLootTable().sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 9).pushReaction(PushReaction.BLOCK)));

    /** Fills the sealed gate. */
    public static final DeferredBlock<StationBlock> GATE_SEAL = block("gate_seal", () -> new StationBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE).strength(-1F, 3600000F).noLootTable().sound(SoundType.AMETHYST).lightLevel(s -> 12), Block.box(0, 0, 0, 16, 16, 16), Gate::touch));

    private ModBlocks() {}

    /** Registers a block together with its item. */
    private static <B extends Block> DeferredBlock<B> block(String name, Supplier<B> block) {
        DeferredBlock<B> b = BLOCKS.register(name, block);
        ModItems.ITEMS.registerSimpleBlockItem(b);
        return b;
    }
}
