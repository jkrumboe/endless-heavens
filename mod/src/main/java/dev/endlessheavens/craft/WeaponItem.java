package dev.endlessheavens.craft;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** A weapon that never breaks and grows with its owner. */
public class WeaponItem extends SwordItem {
    public enum Kind {
        /** Balanced. */
        SWORD(6, 1.6, 0, 1),
        /** Reaches further, but is slower. */
        SPEAR(7.5, 1.2, 1.5, 1),
        /** Weak and fast, but doubles what techniques gain from it. */
        FAN(3.5, 2.2, 0, 2);

        final double damage, speed, reach, focus;
        Kind(double damage, double speed, double reach, double focus) {
            this.damage = damage;
            this.speed = speed;
            this.reach = reach;
            this.focus = focus;
        }
    }

    public final Kind kind;

    public WeaponItem(Properties properties, Kind kind) {
        super(Tiers.DIAMOND, properties.stacksTo(1).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(false)));
        this.kind = kind;
    }

    public static WeaponSoul soul(ItemStack stack) { return stack.getOrDefault(ModItems.SOUL.get(), WeaponSoul.NEW); }

    /** How much stronger techniques get while this is held. */
    public static double techniqueBonus(ItemStack stack) { return stack.getItem() instanceof WeaponItem w ? soul(stack).techniqueBonus() * w.kind.focus : 0; }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        var b = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, kind.damage + soul(stack).damage(), Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, kind.speed - 4, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if (kind.reach > 0) b.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(EndlessHeavens.id("weapon_reach"), kind.reach, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        return b.build();
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer p && soul(stack).isAwake() && p.getRandom().nextInt(4) == 0) {
            float damage = Techniques.playerDamage(CultivationLogic.get(p), Technique.SWORD_WAVE) * 0.6F;
            Techniques.cast(new Techniques.Cast(p, Technique.SWORD_WAVE, damage, CultivationLogic.get(p).root(), 1));
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    /** Called when its owner defeats something. */
    public static void feed(ServerPlayer p, float amount) {
        ItemStack stack = p.getMainHandItem();
        if (!(stack.getItem() instanceof WeaponItem)) return;
        WeaponSoul before = soul(stack), after = before.grow(amount);
        stack.set(ModItems.SOUL.get(), after);
        if (after.isAwake() && !before.isAwake()) p.sendSystemMessage(Component.translatable("message.endlessheavens.weapon_awake", stack.getHoverName()).withStyle(ChatFormatting.GOLD));
        else if (after.level() > before.level()) p.displayClientMessage(Component.translatable(after.isRipe() ? "message.endlessheavens.weapon_ripe" : "message.endlessheavens.weapon_level", stack.getHoverName(), after.level()), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        WeaponSoul s = soul(stack);
        lines.add(s.gradeName());
        lines.add(Component.translatable("tooltip.endlessheavens.weapon_level", s.level(), s.highestLevel()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("stat.endlessheavens.technique_damage", "+" + Math.round(techniqueBonus(stack) * 100) + "%").withStyle(ChatFormatting.GREEN));
        if (s.isAwake()) lines.add(Component.translatable("tooltip.endlessheavens.weapon_awake").withStyle(ChatFormatting.GOLD));
        else if (s.isRipe() && s.grade() < WeaponSoul.LAST_GRADE) lines.add(Component.translatable("tooltip.endlessheavens.weapon_ripe").withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public boolean isFoil(ItemStack stack) { return soul(stack).isAwake(); }
}
