package dev.endlessheavens.item;

import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.sect.SectLogic;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A spirit stone of one of four grades. Ten of one grade are worth one of the next, and can be pressed into it. */
public class StoneItem extends QiItem {
    private final int grade;

    public StoneItem(Properties properties, int grade, float qi, float progress) {
        super(properties, qi, progress, 0);
        this.grade = grade;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        if (!user.isSecondaryUseActive()) return super.use(level, user, hand);
        ItemStack stack = user.getItemInHand(hand);
        boolean fuse = stack.getCount() >= Purse.RATIO && grade < Purse.LAST;
        if (!fuse && grade == 0) {
            if (user instanceof ServerPlayer p) CultivationLogic.hint(p, "fuse_ten");
            return InteractionResultHolder.fail(stack);
        }
        if (user instanceof ServerPlayer p) {
            stack.consume(fuse ? Purse.RATIO : 1, p);
            SectLogic.give(p, new ItemStack(Purse.stone(fuse ? grade + 1 : grade - 1), fuse ? 1 : Purse.RATIO));
            level.playSound(null, p.blockPosition(), fuse ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.AMETHYST_CLUSTER_BREAK, p.getSoundSource(), 1.2F, 0.8F + 0.15F * grade);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        if (grade > 0) lines.add(Component.translatable("tooltip.endlessheavens.stone_worth", Purse.worth(grade)).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.endlessheavens." + (grade == 0 ? "stone_fuse" : grade < Purse.LAST ? "stone_both" : "stone_split")).withStyle(ChatFormatting.DARK_GRAY));
    }
}
