package dev.endlessheavens.item;

import dev.endlessheavens.sect.SectDialogues;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Tells its reader where the sects are. */
public class SectLetterItem extends Item {
    public SectLetterItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        if (user instanceof ServerPlayer p) SectDialogues.letter(p);
        return InteractionResultHolder.sidedSuccess(user.getItemInHand(hand), level.isClientSide);
    }
}
