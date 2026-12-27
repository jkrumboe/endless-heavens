package dev.endlessheavens.craft;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** Paper with a finished effect inside. Works without Qi and without knowing the technique. */
public class TalismanItem extends Item {
    public enum Kind {
        FIRE, THUNDER, SHIELD, ESCAPE;
        public String id() { return name().toLowerCase(Locale.ROOT) + "_talisman"; }
    }

    private final Kind kind;

    public TalismanItem(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user instanceof ServerPlayer p) {
            float power = 1 + 0.28F * CultivationLogic.get(p).level();
            switch (kind) {
                case FIRE -> Techniques.cast(new Techniques.Cast(p, Technique.NEEDLE_RAIN, 5 * power, SpiritRoot.FIRE, 1));
                case THUNDER -> Techniques.cast(new Techniques.Cast(p, Technique.SWORD_RAIN, 7 * power, SpiritRoot.LIGHTNING, 1));
                case SHIELD -> {
                    p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1 + CultivationLogic.get(p).realm().ordinal()));
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
                }
                case ESCAPE -> {
                    if (!escape(p)) {
                        CultivationLogic.hint(p, "no_escape");
                        return InteractionResultHolder.fail(stack);
                    }
                }
            }
            stack.consume(1, p);
            p.getCooldowns().addCooldown(this, 60);
            level.playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, p.getSoundSource(), 0.7F, 1.5F);
            Qi.send(p.serverLevel(), Qi.of(Qi.Look.RUNE, Qi.GOLD, 1.2F), p.getX(), p.getY() + 1.3, p.getZ(), 7, 0.4, 0.4, 0.4, 0.02);
            Qi.send(p.serverLevel(), Qi.of(Qi.Look.EMBER, 0xFF8A3D, 1), p.getX(), p.getY() + 1.2, p.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Far enough to lose any pursuer, on dry ground. */
    private static boolean escape(ServerPlayer p) {
        for (int tries = 0; tries < 16; tries++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2;
            BlockPos pos = p.blockPosition().offset((int) (Math.cos(a) * 48), 0, (int) (Math.sin(a) * 48));
            if (!p.serverLevel().isLoaded(pos) || p.serverLevel().dimensionType().hasCeiling()) continue;
            pos = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos);
            if (pos.getY() <= p.serverLevel().getMinBuildHeight() || !p.serverLevel().getFluidState(pos.below()).isEmpty()) continue;
            Qi.vanish(p.serverLevel(), p, 40);
            p.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            p.resetFallDistance();
            return true;
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.endlessheavens." + kind.id() + ".text").withStyle(ChatFormatting.GRAY));
    }
}
