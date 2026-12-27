package dev.endlessheavens.item;

import dev.endlessheavens.client.EndlessHeavensClient;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Opens the guide. */
public class HandbookItem extends Item {
    public HandbookItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        if (level.isClientSide) EndlessHeavensClient.openGuide();
        return InteractionResultHolder.sidedSuccess(user.getItemInHand(hand), level.isClientSide);
    }
}
