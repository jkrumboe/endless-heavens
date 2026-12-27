package dev.endlessheavens.item;

import dev.endlessheavens.client.EndlessHeavensClient;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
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

/** Right-click to unroll it. The technique on it is learned from the open scroll. */
public class ScrollItem extends Item {
    public ScrollItem(Properties properties) { super(properties); }

    public static Technique technique(ItemStack stack) { return stack.getOrDefault(ModItems.TECHNIQUE.get(), Technique.QI_PALM); }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.endlessheavens.technique_scroll.of", technique(stack).displayName());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) EndlessHeavensClient.openScroll(technique(stack), hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Someone has read the scroll in this hand to the end. */
    public static void study(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof ScrollItem) || !player.isAlive() || player.isSpectator()) return;
        Technique t = technique(stack);
        if (!Techniques.learn(player, t)) return;
        stack.consume(1, player);
        Techniques.showLearned(player, t);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Technique t = technique(stack);
        lines.add(t.description().copy().withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.endlessheavens.scroll").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable("tooltip.endlessheavens.requires", t.realm().displayName()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
