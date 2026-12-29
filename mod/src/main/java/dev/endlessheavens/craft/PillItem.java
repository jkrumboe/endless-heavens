package dev.endlessheavens.craft;

import dev.endlessheavens.item.ModItems;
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

public class PillItem extends Item {
    private final Pill pill;

    public PillItem(Properties properties, Pill pill) {
        super(properties);
        this.pill = pill;
    }

    public Pill pill() { return pill; }
    private static Quality quality(ItemStack stack) { return Quality.of(stack); }

    @Override
    public Component getName(ItemStack stack) { return quality(stack).paint(super.getName(stack)); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (pill.isBath()) {
            if (user instanceof ServerPlayer p) p.displayClientMessage(Component.translatable("message.endlessheavens.bath_not_drunk"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (user instanceof ServerPlayer p) {
            pill.apply(p, quality(stack));
            Workshop.swallowed(p, stack);
            stack.consume(1, p);
            ModItems.PILLS.values().forEach(i -> p.getCooldowns().addCooldown(i.get(), 100)); // one pill at a time
            level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_BURP, p.getSoundSource(), 0.6F, 1.4F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static void maker(ItemStack stack, List<Component> lines) {
        String name = stack.get(ModItems.MAKER.get());
        if (name != null) lines.add(Component.translatable("tooltip.endlessheavens.maker", name).withStyle(ChatFormatting.DARK_AQUA));
    }

    @Override
    public boolean isFoil(ItemStack stack) { return quality(stack) == Quality.HEAVENLY; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Quality q = quality(stack);
        lines.add(q.line());
        lines.add(pill.description(q).copy().withStyle(ChatFormatting.GRAY));
        if (pill.poison * q.poison > 0) lines.add(Component.translatable("tooltip.endlessheavens.deviation", Math.round(pill.poison * q.poison)).withStyle(ChatFormatting.RED));
        maker(stack, lines);
    }
}
