package dev.endlessheavens.block;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.item.ModItems;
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

    private ModBlocks() {}

    /** Registers a block together with its item. */
    private static <B extends Block> DeferredBlock<B> block(String name, Supplier<B> block) {
        DeferredBlock<B> b = BLOCKS.register(name, block);
        ModItems.ITEMS.registerSimpleBlockItem(b);
        return b;
    }
}
