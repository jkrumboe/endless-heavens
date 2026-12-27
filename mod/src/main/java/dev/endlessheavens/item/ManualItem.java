package dev.endlessheavens.item;

import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Manual;
import dev.endlessheavens.cultivation.Stat;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Right-click to follow the cultivation art written in it. */
public class ManualItem extends Item {
    public ManualItem(Properties properties) { super(properties); }

    private static Manual manual(ItemStack stack) {
        return stack.getOrDefault(ModItems.MANUAL.get(), Manual.BREATHING_BASICS);
    }

    @Override
    public Component getName(ItemStack stack) { return manual(stack).displayName(); }

    @Override
    public boolean isFoil(ItemStack stack) { return manual(stack).grade.ordinal() >= Manual.Grade.HEAVEN.ordinal(); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp && CultivationLogic.learnManual(sp, manual(stack))) stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        describe(manual(stack), lines);
        lines.add(Component.translatable("tooltip.endlessheavens.manual").withStyle(ChatFormatting.DARK_GRAY));
    }

    public static void describe(Manual manual, List<Component> lines) {
        lines.add(Component.translatable("tooltip.endlessheavens.grade", manual.grade.displayName()).withStyle(ChatFormatting.GRAY));
        for (Stat.Bonus bonus : manual.bonuses) lines.add(bonus.text());
        if (manual.combatProgress > 1) lines.add(Component.translatable("tooltip.endlessheavens.combat_progress", (int) manual.combatProgress).withStyle(ChatFormatting.GREEN));
        if (manual.foundation != 0) {
            lines.add(Component.translatable(manual.foundation > 0 ? "tooltip.endlessheavens.stable" : "tooltip.endlessheavens.unstable")
                    .withStyle(manual.foundation > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
    }
}
