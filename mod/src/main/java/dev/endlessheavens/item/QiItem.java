package dev.endlessheavens.item;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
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

/** Something whose Qi can be drawn out by hand: spirit stones and beast cores. */
public class QiItem extends Item {
    private final float qi, progress, deviation;

    public QiItem(Properties properties, float qi, float progress, float deviation) {
        super(properties);
        this.qi = qi;
        this.progress = progress;
        this.deviation = deviation;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user instanceof ServerPlayer player) {
            Cultivation c = CultivationLogic.get(player);
            if (c.qi() >= c.maxQi() && (progress == 0 || c.isProgressFull())) {
                CultivationLogic.hint(player, "qi_full");
                return InteractionResultHolder.fail(stack);
            }
            c.setQi(c.qi() + qi);
            if (progress > 0) CultivationLogic.addProgress(player, progress);
            if (deviation > 0) CultivationLogic.addDeviation(player, deviation);
            stack.consume(1, player);
            player.getCooldowns().addCooldown(this, 20);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, player.getSoundSource(), 1F, 0.8F);
            player.serverLevel().sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.4, player.getZ(), 25, 0.3, 0.3, 0.3, 0.6);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endlessheavens.qi", (int) qi).withStyle(ChatFormatting.AQUA));
        if (progress > 0) lines.add(Component.translatable("tooltip.endlessheavens.progress", (int) progress).withStyle(ChatFormatting.GOLD));
        if (deviation > 0) lines.add(Component.translatable("tooltip.endlessheavens.deviation", (int) deviation).withStyle(ChatFormatting.RED));
    }
}
