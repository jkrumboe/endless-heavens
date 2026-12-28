package dev.endlessheavens.array;

import dev.endlessheavens.block.TreasureChestBlock;
import dev.endlessheavens.craft.PillItem;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.Secret;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.effect.Qi;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Closes a chest for everybody but the one who lays it. The better it is written, the more rings the seal has. */
public class SealScriptItem extends Item {
    public SealScriptItem(Properties properties) { super(properties); }

    public static int tier(ItemStack stack, boolean master) { return Math.min(5, 1 + Quality.of(stack).ordinal() + (master ? 1 : 0)); }

    /** Before the chest opens. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        if (!(context.getLevel().getBlockEntity(pos) instanceof TreasureChestBlock.Entity chest)) return InteractionResult.PASS;
        if (!(context.getPlayer() instanceof ServerPlayer p)) return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        if (chest.seal() > 0 || chest.getLootTable() != null) {
            CultivationLogic.hint(p, "already_sealed");
            return InteractionResult.CONSUME;
        }
        chest.seal(tier(stack, CultivationLogic.get(p).artisan.knows(Secret.KEY_AND_LOCK)), p.getUUID());
        stack.consume(1, p);
        p.serverLevel().playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.4F, 0.7F);
        p.serverLevel().playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1, 0.8F);
        Qi.send(p.serverLevel(), Qi.of(Qi.Look.RUNE, 0xC08CFF, 1.1F), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 10, 0.4, 0.3, 0.4, 0.02);
        CultivationLogic.hint(p, "sealed");
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() instanceof ServerPlayer p) CultivationLogic.hint(p, "seal_what");
        return InteractionResult.PASS;
    }

    @Override
    public Component getName(ItemStack stack) { return Quality.of(stack).paint(super.getName(stack)); }
    @Override
    public boolean isFoil(ItemStack stack) { return Quality.of(stack) == Quality.HEAVENLY; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Quality.of(stack).line());
        lines.add(Component.translatable("item.endlessheavens.sealing_script.text").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.endlessheavens.seal_tier", tier(stack, false)).withStyle(ChatFormatting.DARK_AQUA));
        PillItem.maker(stack, lines);
    }
}
