package dev.endlessheavens.item;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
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

/** Something whose Qi can be drawn out by hand: spirit stones and beast cores. */
public class QiItem extends Item {
    private final float qi, progress, deviation;

    public QiItem(Properties properties, float qi, float progress, float deviation) {
        super(properties);
        this.qi = qi;
        this.progress = progress;
        this.deviation = deviation;
    }

    protected float qi(ItemStack stack) { return qi; }
    protected float progress(ItemStack stack, @javax.annotation.Nullable Cultivation who) { return progress; }
    protected float deviation(ItemStack stack, @javax.annotation.Nullable Cultivation who) { return deviation; }
    protected void absorbed(ServerPlayer p, ItemStack stack) {}

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user instanceof ServerPlayer player) {
            Cultivation c = CultivationLogic.get(player);
            if (c.qi() >= c.maxQi() && (progress(stack, c) == 0 || c.isProgressFull())) {
                CultivationLogic.hint(player, "qi_full");
                return InteractionResultHolder.fail(stack);
            }
            float progress = progress(stack, c), deviation = deviation(stack, c);
            c.setQi(c.qi() + qi(stack));
            if (progress > 0) CultivationLogic.addProgress(player, progress);
            if (deviation > 0) CultivationLogic.addDeviation(player, deviation);
            absorbed(player, stack);
            stack.consume(1, player);
            player.getCooldowns().addCooldown(this, 20);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, player.getSoundSource(), 1F, 0.8F);
            Qi.send(player.serverLevel(), Qi.of(Qi.Look.GATHER, Qi.JADE, 1.1F), player.getX(), player.getY() + 1.1, player.getZ(), 24, 0.1, 0.2, 0.1, 1.3);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        float qi = qi(stack), progress = progress(stack, null), deviation = deviation(stack, null);
        lines.add(Component.translatable("tooltip.endlessheavens.qi", Cultivation.count(qi)).withStyle(ChatFormatting.AQUA));
        if (progress > 0) lines.add(Component.translatable("tooltip.endlessheavens.progress", (int) progress).withStyle(ChatFormatting.GOLD));
        if (deviation > 0) lines.add(Component.translatable("tooltip.endlessheavens.deviation", (int) deviation).withStyle(ChatFormatting.RED));
    }
}
