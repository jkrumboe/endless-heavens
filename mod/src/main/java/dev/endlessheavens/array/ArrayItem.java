package dev.endlessheavens.array;

import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.craft.PillItem;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.rift.Rift;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A plate with a finished array. Lay it on the ground, feed it with spirit stones, and it works. */
public class ArrayItem extends BlockItem {
    public final ArrayKind kind;

    public ArrayItem(Properties properties, ArrayKind kind) {
        super(ModBlocks.ARRAY.get(), properties);
        this.kind = kind;
    }

    @Override
    public String getDescriptionId() { return getOrCreateDescriptionId(); }

    @Override
    @Nullable
    protected BlockState getPlacementState(BlockPlaceContext context) {
        if ((kind == ArrayKind.TELEPORT || kind == ArrayKind.VOID) && Rift.is(context.getLevel())) return null; // nothing holds between the worlds
        BlockState state = super.getPlacementState(context);
        return state == null ? null : state.setValue(ArrayBlock.KIND, kind).setValue(ArrayBlock.LIT, !kind.burnsStones());
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player, ItemStack stack, BlockState state) {
        if (level.getBlockEntity(pos) instanceof ArrayEntity e && !level.isClientSide) e.lay(stack, player);
        return super.updateCustomBlockEntityTag(pos, level, player, stack, state);
    }

    @Override
    public Component getName(ItemStack stack) { return Quality.of(stack).paint(super.getName(stack)); }
    @Override
    public boolean isFoil(ItemStack stack) { return Quality.of(stack) == Quality.HEAVENLY; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Quality q = Quality.of(stack);
        lines.add(q.line());
        lines.add(Component.translatable(getDescriptionId() + ".text").withStyle(ChatFormatting.GRAY));
        if (kind.burnsStones()) {
            lines.add(Component.translatable("tooltip.endlessheavens.array_radius", Math.round(ArrayEntity.radius(kind, q, 0))).withStyle(ChatFormatting.DARK_AQUA));
            lines.add(Component.translatable("tooltip.endlessheavens.array_fuel", kind.seconds / 60).withStyle(ChatFormatting.DARK_AQUA));
        }
        PillItem.maker(stack, lines);
    }
}
