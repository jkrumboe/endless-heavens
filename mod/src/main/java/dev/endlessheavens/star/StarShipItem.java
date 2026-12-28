package dev.endlessheavens.star;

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

/** A ship of one's own. It is called like the others, but it comes to wherever its owner is and costs nothing. */
public class StarShipItem extends Item {
    public StarShipItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p) {
            if (StarSea.isAbove(level) && !level.canSeeSky(p.blockPosition().above())) dev.endlessheavens.cultivation.CultivationLogic.hint(p, "need_sky");
            else StarSea.ask(p, true);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) { lines.add(Component.translatable(getDescriptionId() + ".text").withStyle(ChatFormatting.GRAY)); }
}
