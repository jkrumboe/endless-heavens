package dev.endlessheavens.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** The core of a beast. It is what the beast was: its element, and how far it had come. Every recipe takes any of them. */
public class BeastCore extends QiItem {
    /** What is known about a core. One without this comes from an old chest, and nobody can tell any more. */
    public record Core(SpiritRoot element, int realm, boolean divine) {
        public static final Codec<Core> CODEC = RecordCodecBuilder.create(i -> i.group(StringRepresentable.fromEnum(SpiritRoot::values).fieldOf("element").forGetter(Core::element),
                Codec.INT.fieldOf("realm").forGetter(Core::realm), Codec.BOOL.optionalFieldOf("divine", false).forGetter(Core::divine)).apply(i, Core::new));
    }

    public BeastCore(Properties properties) { super(properties, 60, 15, 12); }

    public static ItemStack of(SpiritRoot element, Realm realm, boolean divine, int count) {
        ItemStack stack = new ItemStack(ModItems.BEAST_CORE.get(), count);
        stack.set(ModItems.CORE.get(), new Core(element, realm.ordinal(), divine));
        return stack;
    }

    @javax.annotation.Nullable public static Core core(ItemStack stack) { return stack.get(ModItems.CORE.get()); }
    /** Which picture it has: 0 for unknown, 1 for none, then the elements, 10 for a divine one. */
    public static int look(ItemStack stack) {
        Core c = core(stack);
        return c == null ? 0 : c.divine ? 10 : 1 + c.element.ordinal();
    }
    /** What a merchant pays for one, in spirit stones. */
    public static int price(ItemStack stack) {
        Core c = core(stack);
        return c == null ? 2 : (2 + c.realm * (c.realm + 1)) * (c.divine ? 6 : 1);
    }

    private static boolean suits(Cultivation c, Core core) { return core.element != SpiritRoot.NONE && (c.root() == core.element || c.minorRoots().contains(core.element)); }

    @Override
    protected float qi(ItemStack stack) {
        Core c = core(stack);
        return c == null ? super.qi(stack) : 80 * Realm.byIndex(c.realm).worth() * (c.divine ? 8 : 1);
    }
    @Override
    protected float progress(ItemStack stack, @javax.annotation.Nullable Cultivation who) {
        Core c = core(stack);
        return c == null ? super.progress(stack, who) : 12 * (1 + c.realm) * (c.divine ? 5 : 1) * (who != null && suits(who, c) ? 1.5F : 1);
    }
    /** Raw power of the own kind does no harm. */
    @Override
    protected float deviation(ItemStack stack, @javax.annotation.Nullable Cultivation who) {
        Core c = core(stack);
        return c == null ? super.deviation(stack, who) : c.divine || who != null && suits(who, c) ? 0 : 10 + 6 * Math.max(0, c.realm - (who == null ? c.realm : who.realm().ordinal()));
    }

    private static Holder<MobEffect> gift(SpiritRoot element) {
        return switch (element) {
            case FIRE -> MobEffects.FIRE_RESISTANCE;
            case WATER -> MobEffects.WATER_BREATHING;
            case WOOD -> MobEffects.REGENERATION;
            case METAL -> MobEffects.DAMAGE_BOOST;
            case EARTH -> MobEffects.DAMAGE_RESISTANCE;
            case LIGHTNING -> MobEffects.MOVEMENT_SPEED;
            case ICE -> MobEffects.SLOW_FALLING;
            case SHADOW -> MobEffects.INVISIBILITY;
            default -> MobEffects.JUMP;
        };
    }

    @Override
    protected void absorbed(ServerPlayer p, ItemStack stack) {
        Core c = core(stack);
        if (c == null) return;
        p.addEffect(new MobEffectInstance(gift(c.element), (30 + 15 * c.realm) * 20, c.divine ? 1 : 0));
        if (c.divine) CultivationLogic.addInsight(p, 20);
    }

    @Override
    public Component getName(ItemStack stack) {
        Core c = core(stack);
        if (c == null) return super.getName(stack);
        String key = "core.endlessheavens." + (c.divine ? "divine" : c.element == SpiritRoot.NONE ? "plain" : c.element.getSerializedName());
        return c.element == SpiritRoot.NONE ? Component.translatable(key) : Component.translatable(key).withColor(c.element.color);
    }

    @Override
    public boolean isFoil(ItemStack stack) { return core(stack) != null && core(stack).divine; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Core c = core(stack);
        if (c != null) lines.add(Component.translatable("tooltip.endlessheavens.core_realm", Realm.byIndex(c.realm).displayName()).withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, lines, flag);
        if (c != null) lines.add(Component.translatable("tooltip.endlessheavens.core_gift", gift(c.element).value().getDisplayName(), 30 + 15 * c.realm).withStyle(ChatFormatting.DARK_AQUA));
        if (c != null && !c.divine && c.element != SpiritRoot.NONE) lines.add(Component.translatable("tooltip.endlessheavens.core_suits", c.element.displayName()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
