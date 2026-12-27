package dev.endlessheavens.item;

import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.RootTest;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Raises a spirit root by one grade, for those who live through it. */
public class SoulLotusItem extends Item {
    public SoulLotusItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user instanceof ServerPlayer p) {
            String problem = RootTest.raiseProblem(CultivationLogic.get(p));
            if (problem != null) {
                CultivationLogic.hint(p, problem);
                return InteractionResultHolder.fail(stack);
            }
            stack.consume(1, p);
            level.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EAT, p.getSoundSource(), 1, 0.8F);
            RootTest.beginWash(p);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endlessheavens.lotus").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.endlessheavens.lotus_danger").withStyle(ChatFormatting.RED));
    }
}
