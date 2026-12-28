package dev.endlessheavens.heart;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Proof of what somebody can do. People know it without seeing the badge, so nothing is lost with it. */
public class BadgeItem extends Item {
    public BadgeItem(Properties properties) { super(properties); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.endlessheavens.craft_badge.text").withStyle(ChatFormatting.GRAY));
    }
}
