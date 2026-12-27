package dev.endlessheavens.own;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.CultivationLogic;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** Puts up a hall. The first use on the ground shows its outline, the second one builds it. */
public class BlueprintItem extends Item {
    private static final int PREVIEW_TICKS = 300, FOUNDATION = 12;
    private static final Map<ServerPlayer, Preview> PREVIEWS = new WeakHashMap<>();
    private record Preview(BlockPos pos, Direction facing, Hall hall, long until) {}

    private final Hall hall;

    public BlueprintItem(Properties properties, Hall hall) {
        super(properties.stacksTo(1));
        this.hall = hall;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getPlayer() instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        ServerLevel level = p.serverLevel();
        BlockPos pos = context.getClickedPos();
        if (level.getBlockState(pos).canBeReplaced()) pos = pos.below(); // aimed at grass
        OwnSect s = OwnSects.of(p);
        if (s == null) return fail(p, "hall_no_sect");
        if (s.halls.contains(hall)) return fail(p, "hall_exists");
        if (!s.covers(level, pos, 0)) return fail(p, "hall_far");

        StructureTemplate template = level.getStructureManager().getOrCreate(EndlessHeavens.id("own_" + hall.id()));
        Direction look = p.getDirection();
        Rotation rotation = Rotation.NONE;
        for (Rotation r : Rotation.values()) if (r.rotate(Direction.SOUTH) == look.getOpposite()) rotation = r; // the door faces the builder
        int width = template.getSize().getX(), depth = template.getSize().getZ();
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation).setRotationPivot(new BlockPos(width / 2, 0, depth / 2));
        BlockPos corner = pos.relative(look, depth / 2 + 1).offset(-width / 2, 0, -depth / 2);
        BoundingBox box = template.getBoundingBox(settings, corner);
        for (BlockPos b : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (level.isOutsideBuildHeight(b) || !isNatural(level.getBlockState(b))) {
                outline(p, box, true);
                return fail(p, "hall_blocked");
            }
        }
        Preview preview = PREVIEWS.get(p);
        if (preview == null || !preview.pos.equals(pos) || preview.facing != look || preview.hall != hall || level.getGameTime() > preview.until) {
            PREVIEWS.put(p, new Preview(pos.immutable(), look, hall, level.getGameTime() + PREVIEW_TICKS));
            outline(p, box, false);
            CultivationLogic.hint(p, "hall_preview");
            return InteractionResult.CONSUME;
        }
        PREVIEWS.remove(p);
        for (BlockPos b : BlockPos.betweenClosed(box.minX(), box.minY() + 1, box.minZ(), box.maxX(), box.maxY(), box.maxZ())) level.setBlock(b, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos(x, box.minY() - 1, z);
                for (int i = 0; i < FOUNDATION && level.getBlockState(b).canBeReplaced(); i++, b.move(Direction.DOWN)) level.setBlock(b, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        template.placeInWorld(level, corner, corner, settings, level.random, Block.UPDATE_CLIENTS);
        context.getItemInHand().consume(1, p);
        s.halls.add(hall);
        OwnSects.tell(p.server, s, "hall_built", hall.displayName());
        OwnSects.addFame(p.server, s, 25);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1F, 0.7F);
        BlockPos middle = new BlockPos(box.getCenter());
        Qi.send(level, Qi.of(Qi.Look.MIST, Qi.PALE, 2.5F), middle.getX(), box.minY() + 2, middle.getZ(), 160, width / 3.0, 1.5, depth / 3.0, 0.05);
        Qi.send(level, Qi.of(Qi.Look.SEAL, Qi.GOLD, Math.max(width, depth) / 2F, 60), middle.getX() + 0.5, box.minY() + 1.1, middle.getZ() + 0.5, 1, 0, 0, 0, 0);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult fail(ServerPlayer p, String key) {
        CultivationLogic.hint(p, key);
        return InteractionResult.FAIL;
    }

    /** Only air, plants, trees and plain ground make way, never anything built. */
    private static boolean isNatural(BlockState s) {
        return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.is(BlockTags.DIRT)
                || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.SAND) || s.is(BlockTags.SNOW) || s.is(Blocks.GRAVEL) || s.is(Blocks.CALCITE) || s.is(Blocks.BAMBOO) || s.is(Blocks.MOSS_CARPET) || s.is(Blocks.PINK_PETALS);
    }

    private static void outline(ServerPlayer p, BoundingBox box, boolean blocked) {
        var particle = Qi.of(Qi.Look.MOTE, blocked ? Qi.BLOOD : Qi.JADE, 1.6F, 50);
        double x1 = box.minX(), y1 = box.minY() + 1, z1 = box.minZ(), x2 = box.maxX() + 1, y2 = box.maxY() + 1, z2 = box.maxZ() + 1;
        for (double x = x1; x <= x2; x += 0.5) for (double y : new double[] {y1, y2}) for (double z : new double[] {z1, z2}) p.serverLevel().sendParticles(p, particle, true, x, y, z, 1, 0, 0, 0, 0);
        for (double z = z1; z <= z2; z += 0.5) for (double y : new double[] {y1, y2}) for (double x : new double[] {x1, x2}) p.serverLevel().sendParticles(p, particle, true, x, y, z, 1, 0, 0, 0, 0);
        for (double y = y1; y <= y2; y += 0.5) for (double x : new double[] {x1, x2}) for (double z : new double[] {z1, z2}) p.serverLevel().sendParticles(p, particle, true, x, y, z, 1, 0, 0, 0, 0);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(hall.effect().copy().withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.endlessheavens.blueprint.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
