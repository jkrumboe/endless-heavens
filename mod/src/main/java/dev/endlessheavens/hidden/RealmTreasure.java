package dev.endlessheavens.hidden;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.effect.Qi;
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

/** Dew from the frozen moon clears the mind, marrow from a fallen star hardens the bones. Both do in one moment what else takes weeks. */
public class RealmTreasure extends Item {
    private final boolean dew;

    public RealmTreasure(Properties properties, boolean dew) {
        super(properties);
        this.dew = dew;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user instanceof ServerPlayer p) {
            Cultivation c = CultivationLogic.get(p);
            float value = dew ? c.insight() : c.body();
            if (value >= c.trainingCap() && (!dew || c.deviation() < 1)) {
                CultivationLogic.hint(p, "treasure_useless");
                return InteractionResultHolder.fail(stack);
            }
            float gain = c.trainingCap() * 0.45F;
            if (dew) {
                c.setDeviation(0);
                CultivationLogic.addInsight(p, gain);
            } else {
                CultivationLogic.addBody(p, gain);
                p.heal(p.getMaxHealth());
            }
            c.setQi(c.maxQi());
            c.markChanged();
            stack.consume(1, p);
            int color = dew ? HiddenKind.MOON.color : HiddenKind.STAR.color;
            Qi.send(p.serverLevel(), Qi.of(Qi.Look.GATHER, color, 1.4F), p.getX(), p.getY() + 1, p.getZ(), 60, 0.2, 0.4, 0.2, 1.6);
            level.playSound(null, p.blockPosition(), dew ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.ANVIL_USE, p.getSoundSource(), 1, 0.7F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".text").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(getDescriptionId() + ".from").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
