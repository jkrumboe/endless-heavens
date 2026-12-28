package dev.endlessheavens.item;

import dev.endlessheavens.block.HerbBlock;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** A picked herb. Its age is part of its name. */
public class HerbItem extends BlockItem {
    private static final int[] COLORS = {0xFFFFFF, 0x9FE0A0, 0x7FC8F0, 0xFFD65C};
    public HerbItem(Block block, Properties properties) { super(block, properties); }

    @Override
    public Component getName(ItemStack stack) {
        int age = HerbBlock.age(stack);
        return age == 0 ? super.getName(stack) : Component.translatable("herb.endlessheavens.name." + age, super.getName(stack)).withColor(COLORS[age]);
    }

    @Override
    public boolean isFoil(ItemStack stack) { return HerbBlock.age(stack) == HerbBlock.OLDEST || super.isFoil(stack); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("herb.endlessheavens.text." + HerbBlock.age(stack)).withStyle(ChatFormatting.GRAY));
    }
}
