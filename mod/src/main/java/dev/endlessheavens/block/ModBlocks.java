package dev.endlessheavens.block;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.array.ArrayBlock;
import dev.endlessheavens.array.ArrayEntity;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.world.Gate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.registries.DeferredHolder;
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
        for (String herb : new String[] {"spirit_grass", "moon_orchid", "jade_shoot", "cloud_ginseng", "blood_lotus", "fire_lily", "snow_lotus", "purple_lingzhi", "dragonbeard_fern"}) {
            HERBS.add(herb(herb, () -> new HerbBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak()
                    .sound(SoundType.GRASS).lightLevel(s -> 4 + 2 * HerbBlock.age(s)).randomTicks().pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ))));
        }
    }

    /** Where a strong beast sleeps, and hides what it has gathered. */
    public static final DeferredBlock<dev.endlessheavens.wild.NestBlock> BEAST_NEST = block("beast_nest", () -> new dev.endlessheavens.wild.NestBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).strength(1F).sound(SoundType.AZALEA).randomTicks().noOcclusion().pushReaction(PushReaction.DESTROY)));
    /** Stands on a strong spirit vein. Only hands can move the vein, not picks. */
    public static final DeferredBlock<dev.endlessheavens.wild.VeinStone> VEIN_STONE = block("vein_stone", () -> new dev.endlessheavens.wild.VeinStone(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(-1F, 3600000F).sound(SoundType.STONE).lightLevel(s -> 9).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<TubBlock> BATH_TUB = block("bath_tub", () -> new TubBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).strength(2F).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<Block> SPIRIT_STONE_ORE = block("spirit_stone_ore", () -> new DropExperienceBlock(UniformInt.of(2, 5),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3F, 3F).lightLevel(s -> 5)));
    public static final DeferredBlock<Block> DEEPSLATE_SPIRIT_STONE_ORE = block("deepslate_spirit_stone_ore", () -> new DropExperienceBlock(UniformInt.of(2, 5),
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).requiresCorrectToolForDrops().strength(4.5F, 3F).lightLevel(s -> 5).sound(SoundType.DEEPSLATE)));

    /** Only in the Spirit World: middle stones, and sometimes a high one. */
    public static final DeferredBlock<Block> RADIANT_ORE = block("radiant_spirit_stone_ore", () -> new DropExperienceBlock(UniformInt.of(4, 9),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops().strength(4F, 3F).lightLevel(s -> 8)));

    /** Only on the stars, most of it on the heavy ones. */
    public static final DeferredBlock<Block> STAR_IRON_ORE = block("star_iron_ore", () -> new DropExperienceBlock(UniformInt.of(5, 11),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).requiresCorrectToolForDrops().strength(5F, 9F).sound(SoundType.DEEPSLATE).lightLevel(s -> 6)));
    /** Stands on every star dock and calls the ships. */
    public static final DeferredBlock<StationBlock> STAR_HELM = block("star_helm", () -> new StationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1F, 3600000F).noLootTable()
            .sound(SoundType.COPPER).noOcclusion().lightLevel(s -> 12).pushReaction(PushReaction.BLOCK), Block.box(1, 0, 1, 15, 28, 15), dev.endlessheavens.star.StarSea::helm));

    /** Stands in the middle of every land of Open Heaven and knows its law. */
    public static final DeferredBlock<StationBlock> LAW_STONE = block("law_stone", () -> new StationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(-1F, 3600000F).noLootTable()
            .sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> 14).pushReaction(PushReaction.BLOCK), Block.box(3, 0, 3, 13, 48, 13), dev.endlessheavens.open.OpenHeaven::stone));
    /** Here worlds are made, and in every one of them stands another. */
    public static final DeferredBlock<StationBlock> WORLD_CRADLE = block("world_cradle", () -> new StationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1F, 3600000F).noLootTable()
            .sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> 15).pushReaction(PushReaction.BLOCK), Block.box(1, 0, 1, 15, 26, 15), dev.endlessheavens.open.OpenHeaven::cradle));

    public static final DeferredBlock<WorkshopBlock> ALCHEMY_CAULDRON = block("alchemy_cauldron", () -> new WorkshopBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_ORANGE).requiresCorrectToolForDrops().strength(3F, 6F).sound(SoundType.COPPER).noOcclusion().lightLevel(s -> 9), Craft.ALCHEMY, 1, 0, 1, 15, 16, 15));
    public static final DeferredBlock<WorkshopBlock> SPIRIT_FORGE = block("spirit_forge", () -> new WorkshopBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(4F, 8F).sound(SoundType.NETHER_BRICKS).noOcclusion().lightLevel(s -> 11), Craft.SMITHING, 0, 0, 0, 16, 14, 16));
    public static final DeferredBlock<WorkshopBlock> ARRAY_TABLE = block("array_table", () -> new WorkshopBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops().strength(3F, 6F).sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 8), Craft.ARRAYS, 0, 0, 0, 16, 14, 16));
    /** One block for all arrays. The items are in ModItems, one for each kind. */
    public static final DeferredBlock<ArrayBlock> ARRAY = BLOCKS.register("array", () -> new ArrayBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.DEEPSLATE).strength(1.5F, 1200F).sound(SoundType.DEEPSLATE_TILES).noOcclusion().pushReaction(PushReaction.BLOCK).lightLevel(s -> s.getValue(ArrayBlock.LIT) ? 9 : 1)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArrayEntity>> ARRAY_ENTITY = EndlessHeavens.BLOCK_ENTITIES.register("array", () -> BlockEntityType.Builder.of(ArrayEntity::new, ARRAY.get()).build(null));
    public static final DeferredBlock<Block> VOID_ROCK = block("void_rock", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(2.5F, 9F).sound(SoundType.DEEPSLATE).lightLevel(s -> 3)));
    public static final DeferredBlock<VoidCrystalBlock> VOID_CRYSTAL = block("void_crystal", () -> new VoidCrystalBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops().strength(1.5F, 3F).sound(SoundType.AMETHYST_CLUSTER).noOcclusion().lightLevel(s -> 11).pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<FormationBlock> FORMATION_CORE = block("formation_core", () -> new FormationBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.GOLD).requiresCorrectToolForDrops().strength(2F, 6F).sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> s.getValue(FormationBlock.LIT) ? 10 : 2)));

    public static final DeferredBlock<TestingStoneBlock> TESTING_STONE = block("testing_stone", () -> new TestingStoneBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(6F, 1200F).sound(SoundType.DEEPSLATE).noOcclusion().pushReaction(PushReaction.BLOCK)
            .lightLevel(s -> s.getValue(TestingStoneBlock.LIT) == 0 ? 3 : 5 + 2 * s.getValue(TestingStoneBlock.LIT))));

    public static final DeferredBlock<ChronicleBlock> CHRONICLE = block("chronicle_stele", () -> new ChronicleBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(6F, 1200F).sound(SoundType.STONE).noOcclusion().pushReaction(PushReaction.BLOCK).lightLevel(s -> 5)));

    /** Where the people of a settlement ask for help. */
    public static final DeferredBlock<dev.endlessheavens.city.NoticeBoardBlock> NOTICE_BOARD = block("notice_board", () -> new dev.endlessheavens.city.NoticeBoardBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).strength(2.5F, 1200F).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** Stands by the road and names the places at both ends. */
    public static final DeferredBlock<dev.endlessheavens.road.MilestoneBlock> MILESTONE = block("milestone", () -> new dev.endlessheavens.road.MilestoneBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(2.5F, 1200F).sound(SoundType.STONE).noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** Whoever breaks it does not get rid of the owner. */
    public static final DeferredBlock<dev.endlessheavens.city.HousePlaque> HOUSE_PLAQUE = block("house_plaque", () -> new dev.endlessheavens.city.HousePlaque(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).strength(-1F, 3600000F).noLootTable().sound(SoundType.WOOD).noOcclusion().noCollission().pushReaction(PushReaction.BLOCK)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.endlessheavens.city.HouseEntity>> HOUSE_ENTITY = EndlessHeavens.BLOCK_ENTITIES.register("house_plaque",
            () -> BlockEntityType.Builder.of(dev.endlessheavens.city.HouseEntity::new, HOUSE_PLAQUE.get()).build(null));

    /** The altar of a great family. As long as it stands, somebody comes home. */
    public static final DeferredBlock<dev.endlessheavens.clan.ClanTablet> CLAN_TABLET = block("ancestor_tablets", () -> new dev.endlessheavens.clan.ClanTablet(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).strength(-1F, 3600000F).noLootTable().sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 7).pushReaction(PushReaction.BLOCK)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.endlessheavens.clan.ClanSeat>> CLAN_SEAT = EndlessHeavens.BLOCK_ENTITIES.register("ancestor_tablets",
            () -> BlockEntityType.Builder.of(dev.endlessheavens.clan.ClanSeat::new, CLAN_TABLET.get()).build(null));

    /** Cannot be broken by hand: a sect ends through its own pages. */
    public static final DeferredBlock<SectBannerBlock> SECT_BANNER = block("sect_banner", () -> new SectBannerBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_RED).strength(-1F, 3600000F).noLootTable().sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 9).pushReaction(PushReaction.BLOCK)));

    /** Filled the gates of older worlds. Turns into the three blocks below as soon as somebody is near. */
    public static final DeferredBlock<Block> GATE_SEAL = BLOCKS.register("gate_seal", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE).strength(-1F, 3600000F).noLootTable().sound(SoundType.AMETHYST).lightLevel(s -> 12).randomTicks()) {
        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { Gate.renew(level, pos); }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel s) Gate.renew(s, pos);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    });
    private static BlockBehaviour.Properties veil() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1F, 3600000F).noLootTable().sound(SoundType.AMETHYST).lightLevel(s -> 12).noOcclusion()
                .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).pushReaction(PushReaction.BLOCK);
    }
    public static final DeferredBlock<SealVeilBlock> SEAL_VEIL = BLOCKS.register("seal_veil", () -> new SealVeilBlock(veil()));
    public static final DeferredBlock<GateHeartBlock> GATE_HEART = BLOCKS.register("gate_heart", () -> new GateHeartBlock(veil()));
    public static final DeferredBlock<SealAnchorBlock> SEAL_ANCHOR = BLOCKS.register("seal_anchor", () -> new SealAnchorBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).strength(-1F, 3600000F).noLootTable().sound(SoundType.DEEPSLATE).noOcclusion().pushReaction(PushReaction.BLOCK).lightLevel(s -> s.getValue(SealAnchorBlock.BROKEN) ? 0 : 10)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GateHeartBlock.Entity>> GATE_HEART_ENTITY = EndlessHeavens.BLOCK_ENTITIES.register("gate_heart",
            () -> BlockEntityType.Builder.of(GateHeartBlock.Entity::new, GATE_HEART.get()).build(null));

    private ModBlocks() {}

    /** Registers a block together with its item. */
    private static DeferredBlock<HerbBlock> herb(String name, Supplier<HerbBlock> block) {
        DeferredBlock<HerbBlock> result = BLOCKS.register(name, block);
        ModItems.ITEMS.register(name, () -> new dev.endlessheavens.item.HerbItem(result.get(), new net.minecraft.world.item.Item.Properties()));
        return result;
    }
    private static <B extends Block> DeferredBlock<B> block(String name, Supplier<B> block) {
        DeferredBlock<B> b = BLOCKS.register(name, block);
        ModItems.ITEMS.registerSimpleBlockItem(b);
        return b;
    }
}
