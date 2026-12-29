package dev.endlessheavens.item;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Stat;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.SpiritBeast;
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

/** What a divine beast leaves to those who defeat it. The first of each kind stays with its owner for good. */
public class DivineTrophy extends Item {
    /** Everything a person can carry from the divine beasts. */
    public static final List<DivineTrophy> ALL = new java.util.ArrayList<>();
    public final SpiritBeast.Kind beast;
    public final Stat.Bonus bonus;
    private final String key;

    public DivineTrophy(Properties properties, SpiritBeast.Kind beast, Stat.Bonus bonus) {
        super(properties);
        this.beast = beast;
        this.bonus = bonus;
        key = "blessing/" + beast.id();
        ALL.add(this);
    }

    public static double bonus(Cultivation c, Stat stat) {
        double sum = 0;
        for (DivineTrophy t : ALL) if (t.bonus.stat() == stat && c.hasDiscovered(t.key)) sum += t.bonus.amount();
        return sum;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user instanceof ServerPlayer p) {
            Cultivation c = CultivationLogic.get(p);
            boolean first = c.discover(key);
            if (first) {
                CultivationLogic.addInsight(p, 30);
                CultivationLogic.applyBonuses(p);
            } else CultivationLogic.addProgress(p, c.requiredProgress() * 0.15F);
            c.setQi(c.maxQi());
            c.markChanged();
            p.sendSystemMessage(Component.translatable("message.endlessheavens." + (first ? "trophy_first" : "trophy_again"), getDescription(), bonus.text()).withStyle(ChatFormatting.GOLD));
            stack.consume(1, p);
            int color = beast.color();
            Qi.send(p.serverLevel(), Qi.of(Qi.Look.GATHER, color, 1.5F), p.getX(), p.getY() + 1, p.getZ(), 70, 0.2, 0.4, 0.2, 1.7);
            Qi.send(p.serverLevel(), Qi.of(Qi.Look.LOTUS, color, 2.4F, 90), p.getX(), p.getY() + 0.1, p.getZ(), 1, 0, 0, 0, 0);
            level.playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, p.getSoundSource(), 0.6F, 1.2F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endlessheavens.trophy." + beast.id()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.endlessheavens.trophy").withStyle(ChatFormatting.DARK_AQUA));
        lines.add(bonus.text());
    }
}
