package dev.endlessheavens.craft;

import dev.endlessheavens.sect.Sect;
import dev.endlessheavens.effect.Qi;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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
public class WeaponItem extends SwordItem implements Forged {
    public enum Kind {
        /** Balanced. */
        SWORD(6, 1.6, 0, 1),
        /** Reaches further, but is slower. */
        SPEAR(7.5, 1.2, 1.5, 1),
        /** Weak and fast, but doubles what techniques gain from it. */
        FAN(3.5, 2.2, 0, 2),
        /** Finishes whoever is already wounded. */
        SABER(7, 1.4, 0, 1),
        /** Sweeps wide and far. */
        GLAIVE(8.5, 1.0, 1.25, 1),
        /** Deadly from behind. */
        DAGGER(4, 2.6, -0.25, 1.25),
        /** Cares little for armor. */
        HAMMER(10, 0.8, 0, 0.75),
        /** Every blow brings back some Qi. */
        STAFF(5, 1.6, 0.75, 1.75),
        /** Its sound calms the Qi inside. */
        FLUTE(3, 1.9, 0, 2.5),
        // One of a kind: what the masters of the great sects carry.
        CLOUD_PARTING_SWORD(SWORD, 1.25), THOUSAND_NIGHT_FANG(DAGGER, 1.3), MOON_DRINKER(SABER, 1.25), MOUNTAIN_HEART(HAMMER, 1.2), EVERGREEN_FAN(FAN, 1.4), NINTH_DAWN(SWORD, 1.5);

        final double damage, speed, reach, focus;
        /** The ordinary kind that fights the same way. */
        public final Kind base;
        Kind(double damage, double speed, double reach, double focus) {
            this.damage = damage;
            this.speed = speed;
            this.reach = reach;
            this.focus = focus;
            base = this;
        }

        Kind(Kind base, double better) {
            damage = base.damage * better;
            speed = base.speed;
            reach = base.reach;
            focus = base.focus * better;
            this.base = base;
        }

        public boolean isTreasure() { return base != this; }
        public String id() { return (isTreasure() ? "" : "spirit_") + name().toLowerCase(Locale.ROOT); }
        public ItemStack stack() { return new ItemStack(ModItems.WEAPONS.get(this).get()); }

        /** What the master of this sect carries. */
        public static Kind of(Sect sect) {
            return switch (sect) {
                case AZURE_CLOUD -> CLOUD_PARTING_SWORD;
                case THOUSAND_SHADOWS -> THOUSAND_NIGHT_FANG;
                case CRIMSON_MOON -> MOON_DRINKER;
                case IRON_MOUNTAIN -> MOUNTAIN_HEART;
                case HUNDRED_HERBS -> EVERGREEN_FAN;
                case NINE_HEAVENS -> NINTH_DAWN;
            };
        }

        /** Everything a smith can make. */
        public static final List<Kind> COMMON = Stream.of(values()).filter(k -> !k.isTreasure()).toList();
        public static final List<Kind> TREASURES = Stream.of(values()).filter(Kind::isTreasure).toList();
    }

    public final Kind kind;

    public WeaponItem(Properties properties, Kind kind) {
        super(Tiers.DIAMOND, properties.stacksTo(1).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(false)));
        this.kind = kind;
    }

    @Override
    public boolean isTreasure() { return kind.isTreasure(); }
    @Override
    public int color() { return color(kind); }
    @Override
    public String about() { return "item.endlessheavens." + kind.base.id() + ".text"; }
    @Override
    public int[] shape() {
        return switch (kind.base) {
            case SWORD -> new int[] {2, 3, 3, 3, 2};
            case SPEAR -> new int[] {4, 2, 2, 1};
            case FAN -> new int[] {1, 2, 1, 2, 1, 2, 1};
            case SABER -> new int[] {2, 2, 3, 4, 3};
            case GLAIVE -> new int[] {4, 4, 2, 1, 1};
            case DAGGER -> new int[] {2, 3, 2};
            case HAMMER -> new int[] {5, 5, 4};
            case STAFF -> new int[] {3, 1, 2, 1, 3};
            default -> new int[] {1, 2, 1, 2, 2, 1};
        };
    }

    public static int color(Kind kind) {
        return switch (kind) {
            case CLOUD_PARTING_SWORD -> 0x8FD8FF;
            case THOUSAND_NIGHT_FANG -> 0xB070F0;
            case MOON_DRINKER -> 0xE83040;
            case MOUNTAIN_HEART -> 0xFF8A3A;
            case EVERGREEN_FAN -> 0x9BE07A;
            default -> 0xFFD36A;
        };
    }

    @Override
    public Component getName(ItemStack stack) { return kind.isTreasure() ? super.getName(stack).copy().withColor(color(kind)) : Quality.of(stack).paint(super.getName(stack)); }

    public static WeaponSoul soul(ItemStack stack) { return Forged.soul(stack); }

    /** How much stronger techniques get while this is held. */
    public static double techniqueBonus(ItemStack stack) { return stack.getItem() instanceof WeaponItem w ? soul(stack).techniqueBonus() * w.kind.focus * Quality.of(stack).edge() : 0; }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        var b = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, (kind.damage + soul(stack).damage()) * Quality.of(stack).edge(), Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, kind.speed - 4, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if (kind.reach != 0) b.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(EndlessHeavens.id("weapon_reach"), kind.reach, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        return b.build();
    }

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        if (!(target instanceof LivingEntity victim)) return 0;
        return switch (kind.base) {
            case SABER -> victim.getHealth() < victim.getMaxHealth() * 0.5F ? damage * 0.3F : 0;
            case HAMMER -> damage * Math.min(0.5F, victim.getArmorValue() * 0.025F);
            case DAGGER -> source.getEntity() != null && victim.getLookAngle().dot(source.getEntity().position().subtract(victim.position()).normalize()) < -0.2 ? damage * 0.8F : 0;
            default -> 0;
        };
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer p && soul(stack).isAwake() && p.getRandom().nextInt(4) == 0) {
            float damage = Techniques.playerDamage(CultivationLogic.get(p), Technique.SWORD_WAVE) * 0.6F;
            Techniques.cast(new Techniques.Cast(p, Technique.SWORD_WAVE, damage, CultivationLogic.get(p).root(), 1));
        }
        if (attacker instanceof ServerPlayer p) {
            var c = CultivationLogic.get(p);
            if (kind.base == Kind.STAFF) c.setQi(c.qi() + 1 + c.maxQi() * 0.02F);
            if (kind.base == Kind.FLUTE) c.setDeviation(c.deviation() - 0.4F);
            if (kind.base == Kind.HAMMER) target.knockback(0.6, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
            int grade = soul(stack).grade();
            if (kind.isTreasure() || grade > 0) Qi.send(p.serverLevel(), Qi.of(Qi.Look.FLARE, kind.isTreasure() ? color(kind) : WeaponSoul.COLORS[grade], kind.isTreasure() ? 1.4F : 0.6F + 0.25F * grade), target.getX(), target.getY(0.6), target.getZ(), 1, 0, 0, 0, 0);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    /** Called when its owner defeats something. */
    public static void feed(ServerPlayer p, float amount) {
        ItemStack stack = p.getMainHandItem();
        if (stack.getItem() instanceof WeaponItem) grow(p, stack, amount);
        RobeItem.feed(p, amount);
    }

    static void grow(ServerPlayer p, ItemStack stack, float amount) {
        WeaponSoul before = soul(stack), after = before.grow(amount);
        stack.set(ModItems.SOUL.get(), after);
        if (stack.getItem() instanceof WeaponItem && after.isAwake() && !before.isAwake()) p.sendSystemMessage(Component.translatable("message.endlessheavens.weapon_awake", stack.getHoverName()).withStyle(ChatFormatting.GOLD));
        else if (after.level() > before.level()) p.displayClientMessage(Component.translatable(after.isRipe() ? "message.endlessheavens.weapon_ripe" : "message.endlessheavens.weapon_level", stack.getHoverName(), after.level()), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        WeaponSoul s = soul(stack);
        lines.add(s.gradeName());
        if (!kind.isTreasure()) {
            Quality q = Quality.of(stack);
            lines.add(q.line());
            if (q != Quality.COMMON) lines.add(Component.translatable("tooltip.endlessheavens.edge", String.format(Locale.ROOT, "%+d%%", Math.round((q.edge() - 1) * 100))).withColor(q.color));
        }
        lines.add(Component.translatable("item.endlessheavens." + kind.base.id() + ".text").withStyle(ChatFormatting.DARK_GRAY));
        if (kind.isTreasure()) lines.add(Component.translatable("item.endlessheavens." + kind.id() + ".text").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable("tooltip.endlessheavens.weapon_level", s.level(), s.highestLevel()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("stat.endlessheavens.technique_damage", "+" + Math.round(techniqueBonus(stack) * 100) + "%").withStyle(ChatFormatting.GREEN));
        if (s.isAwake()) lines.add(Component.translatable("tooltip.endlessheavens.weapon_awake").withStyle(ChatFormatting.GOLD));
        else if (s.isRipe() && s.grade() < WeaponSoul.LAST_GRADE) lines.add(Component.translatable("tooltip.endlessheavens.weapon_ripe").withStyle(ChatFormatting.YELLOW));
        PillItem.maker(stack, lines);
    }

    @Override
    public boolean isFoil(ItemStack stack) { return false; } // it has a light of its own
}
