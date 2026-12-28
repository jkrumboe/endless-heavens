package dev.endlessheavens.craft;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.Sect;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Armor that never breaks and grows with its owner, like the weapons. The game itself draws nothing of it, see client/GearLayer.java. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public class RobeItem extends ArmorItem implements Forged {
    public enum Set {
        /** Light. Techniques flow through it. */
        CLOUD(0, 0x8FE8FF, 2, 5, 4, 2),
        /** Balanced. Whoever strikes it cuts themselves. */
        TIDE(1, 0x6EF6D6, 3, 7, 5, 2),
        /** Heavy. Nothing moves it. */
        MOUNTAIN(2, 0xFF9E42, 3, 8, 6, 3);

        final int tier, color;
        final int[] armor;
        Set(int tier, int color, int... armor) {
            this.tier = tier;
            this.color = color;
            this.armor = armor;
        }
        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    private static final Type[] TYPES = {Type.HELMET, Type.CHESTPLATE, Type.LEGGINGS, Type.BOOTS};

    /** set: which one it belongs to. The treasures replace the chest piece of a set. */
    public record Piece(String id, Set set, Type type, @Nullable Sect sect, int color) {
        private static final List<Piece> ALL = new ArrayList<>();
        static {
            for (Set s : Set.values()) for (Type t : TYPES) ALL.add(new Piece(s.id() + "_" + t.getName(), s, t, null, s.color));
        }
        public static final List<Piece> COMMON = List.copyOf(ALL);
        public static final Piece MANTLE = treasure("cloud_treading_mantle", Set.CLOUD, Sect.AZURE_CLOUD, 0x8FD8FF), VEIL = treasure("veil_of_nights", Set.TIDE, Sect.THOUSAND_SHADOWS, 0xB070F0), CUIRASS = treasure("moonblood_cuirass", Set.TIDE, Sect.CRIMSON_MOON, 0xE83040),
                PLATE = treasure("mountain_heart_plate", Set.MOUNTAIN, Sect.IRON_MOUNTAIN, 0xFF8A3A), VESTMENT = treasure("evergreen_vestment", Set.CLOUD, Sect.HUNDRED_HERBS, 0x9BE07A), DAWN = treasure("ninth_dawn_robe", Set.CLOUD, Sect.NINE_HEAVENS, 0xFFD36A);
        public static final List<Piece> TREASURES = ALL.stream().filter(Piece::isTreasure).toList();
        public static final List<Piece> EVERY = List.copyOf(ALL);

        private static Piece treasure(String id, Set set, Sect sect, int color) {
            Piece p = new Piece(id, set, Type.CHESTPLATE, sect, color);
            ALL.add(p);
            return p;
        }
        public boolean isTreasure() { return sect != null; }
        public ItemStack stack() { return new ItemStack(ModItems.ROBES.get(this).get()); }
        public static Piece of(Sect sect) { return TREASURES.stream().filter(p -> p.sect == sect).findFirst().orElseThrow(); }
        /** 0 to 5, like the ranks of a smith. */
        public int tier() { return set.tier + (type == Type.CHESTPLATE || type == Type.LEGGINGS ? 1 : 0); }
        int slot() { return type.ordinal(); }
    }

    // The pictures on the body are shapes of our own, so the material has no layers.
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, EndlessHeavens.MODID);
    private static DeferredHolder<ArmorMaterial, ArmorMaterial> material(String id, int[] armor, int enchanting, Supplier<Ingredient> repair) {
        var map = new java.util.EnumMap<Type, Integer>(Type.class);
        for (Type t : Type.values()) map.put(t, armor[t.ordinal() < 4 ? t.ordinal() : 1]);
        return MATERIALS.register(id, () -> new ArmorMaterial(map, enchanting, SoundEvents.ARMOR_EQUIP_CHAIN, repair, List.of(), 0, 0));
    }
    private static final DeferredHolder<ArmorMaterial, ArmorMaterial> SPIRIT = material("spirit", Set.TIDE.armor, 18, () -> Ingredient.EMPTY);
    /** What the guards of towns wear. Ordinary iron, which wears out. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> IRON = material("iron_guard", new int[] {2, 6, 5, 2}, 9, () -> Ingredient.of(Items.IRON_INGOT));

    public final Piece piece;

    public RobeItem(Properties properties, Piece piece) {
        super(SPIRIT, piece.type, properties.stacksTo(1).component(DataComponents.UNBREAKABLE, new Unbreakable(false)));
        this.piece = piece;
    }

    @Override
    public boolean isTreasure() { return piece.isTreasure(); }
    @Override
    public int color() { return piece.color; }
    @Override
    public int[] shape() {
        int[] shape = switch (piece.type) {
            case HELMET -> new int[] {2, 3, 3, 2};
            case CHESTPLATE -> new int[] {2, 3, 4, 3, 2};
            case LEGGINGS -> new int[] {3, 2, 2, 3};
            default -> new int[] {2, 3, 2};
        };
        if (piece.set == Set.MOUNTAIN) for (int i = 0; i < shape.length; i++) shape[i]++;
        return shape;
    }
    @Override
    public String about() { return "robe.endlessheavens." + piece.set.id(); }

    @Override
    public Component getName(ItemStack stack) { return isTreasure() ? super.getName(stack).copy().withColor(piece.color) : Quality.of(stack).paint(super.getName(stack)); }

    /** Quality counts less than for a blade, there are four pieces of it. */
    private static double edge(ItemStack stack) { return 1 + (Quality.of(stack).edge() - 1) * 0.4; }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        WeaponSoul s = Forged.soul(stack);
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(piece.type.getSlot());
        var b = ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, of("armor", (piece.set.armor[piece.slot()] + (isTreasure() ? 1 : 0)) * edge(stack) + 0.5 * s.grade() + 0.1 * s.craft(), Operation.ADD_VALUE), slot)
                .add(Attributes.ARMOR_TOUGHNESS, of("toughness", 0.5 * piece.set.tier + 0.5 * s.grade() + 0.1 * s.level(), Operation.ADD_VALUE), slot);
        if (piece.set == Set.MOUNTAIN) b.add(Attributes.KNOCKBACK_RESISTANCE, of("stand", 0.1, Operation.ADD_VALUE), slot);
        if (piece == Piece.MANTLE) b.add(Attributes.MOVEMENT_SPEED, of("treasure", 0.08, Operation.ADD_MULTIPLIED_BASE), slot);
        if (piece == Piece.VEIL) b.add(Attributes.SNEAKING_SPEED, of("treasure", 0.4, Operation.ADD_VALUE), slot);
        if (piece == Piece.CUIRASS) b.add(Attributes.ATTACK_DAMAGE, of("treasure", 0.08, Operation.ADD_MULTIPLIED_BASE), slot);
        if (piece == Piece.PLATE) b.add(Attributes.MAX_HEALTH, of("treasure", 8, Operation.ADD_VALUE), slot);
        return b.build();
    }
    private AttributeModifier of(String what, double amount, Operation how) { return new AttributeModifier(EndlessHeavens.id("robe_" + what + "_" + piece.type.getName()), amount, how); }

    /** What a single piece gives to techniques. */
    private static double focus(ItemStack stack) {
        if (!(stack.getItem() instanceof RobeItem r) || r.piece.set != Set.CLOUD) return 0;
        WeaponSoul s = Forged.soul(stack);
        return (0.02 * (s.grade() + 1) + 0.003 * s.level()) * Quality.of(stack).edge() + (r.piece == Piece.DAWN ? 0.1 : 0);
    }

    /** How much stronger techniques get in these clothes. */
    public static double techniqueBonus(LivingEntity e) {
        double sum = wearsAll(e, Set.CLOUD) ? 0.08 : 0;
        for (ItemStack s : e.getArmorSlots()) sum += focus(s);
        return sum;
    }

    public static boolean wearsAll(LivingEntity e, Set set) {
        int n = 0;
        for (ItemStack s : e.getArmorSlots()) if (s.getItem() instanceof RobeItem r && r.piece.set == set) n++;
        return n == 4;
    }

    /** The colour of the arrays behind the back, or 0. Only a whole set of the highest grade has them. */
    public static int halo(LivingEntity e) {
        Set set = null;
        int color = 0;
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = e.getItemBySlot(slot);
            if (!(s.getItem() instanceof RobeItem r) || set != null && r.piece.set != set || Forged.soul(s).grade() < WeaponSoul.LAST_GRADE) return 0;
            set = r.piece.set;
            if (slot == EquipmentSlot.CHEST) color = r.piece.color;
        }
        return color;
    }

    /** Everything that is worn learns from a victory, but less than the blade does. */
    static void feed(ServerPlayer p, float amount) {
        for (ItemStack s : p.getArmorSlots()) if (s.getItem() instanceof RobeItem) WeaponItem.grow(p, s, amount * 0.5F);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity e, int slot, boolean selected) {
        if (piece == Piece.VESTMENT && !level.isClientSide && e.tickCount % 80 == 0 && e instanceof Player p && p.getItemBySlot(EquipmentSlot.CHEST) == stack && p.getHealth() < p.getMaxHealth()) p.heal(1);
    }

    @SubscribeEvent
    static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity e = event.getEntity();
        if (!e.level().isClientSide && event.getSource().getEntity() != null && wearsAll(e, Set.MOUNTAIN)) event.setNewDamage(event.getNewDamage() * 0.88F);
    }

    @SubscribeEvent
    static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity e = event.getEntity();
        DamageSource source = event.getSource();
        if (e.level().isClientSide || event.getNewDamage() <= 0 || !source.isDirect() || !(source.getEntity() instanceof LivingEntity attacker) || attacker == e || source.is(net.minecraft.world.damagesource.DamageTypes.THORNS) || !wearsAll(e, Set.TIDE)) return;
        attacker.hurt(e.damageSources().thorns(e), Math.min(6, event.getNewDamage() * 0.25F));
    }

    @SubscribeEvent
    static void onFall(LivingFallEvent event) {
        if (wearsAll(event.getEntity(), Set.CLOUD)) event.setDamageMultiplier(event.getDamageMultiplier() * 0.4F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        WeaponSoul s = Forged.soul(stack);
        lines.add(s.gradeName());
        if (!isTreasure()) lines.add(Quality.of(stack).line());
        lines.add(Component.translatable(about()).withStyle(ChatFormatting.DARK_GRAY));
        if (isTreasure()) {
            lines.add(Component.translatable("item.endlessheavens." + piece.id + ".text").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            lines.add(Component.translatable("item.endlessheavens." + piece.id + ".gift").withColor(piece.color));
        }
        lines.add(Component.translatable("tooltip.endlessheavens.robe_level", s.level(), s.highestLevel()).withStyle(ChatFormatting.GRAY));
        if (piece.set == Set.CLOUD) lines.add(Component.translatable("stat.endlessheavens.technique_damage", "+" + Math.round(focus(stack) * 100) + "%").withStyle(ChatFormatting.GREEN));
        lines.add(Component.translatable("robe.endlessheavens." + piece.set.id() + ".full").withStyle(ChatFormatting.GOLD));
        if (s.isRipe() && s.grade() < WeaponSoul.STAR_GRADE) lines.add(Component.translatable("tooltip.endlessheavens.weapon_ripe").withStyle(ChatFormatting.YELLOW));
        PillItem.maker(stack, lines);
    }

    /** Something fine that somebody left behind. */
    public static ItemStack found(net.minecraft.util.RandomSource r, int grade, float growth) {
        ItemStack s = Piece.COMMON.get(r.nextInt(Piece.COMMON.size())).stack();
        s.set(ModItems.SOUL.get(), new WeaponSoul(grade, growth, 1));
        return s;
    }

    /** One of the great treasures: mostly a weapon, sometimes a robe. sect: null for any. */
    public static ItemStack treasure(net.minecraft.util.RandomSource r, @Nullable Sect sect) {
        Sect of = sect == null ? Sect.values()[r.nextInt(Sect.values().length)] : sect;
        return r.nextInt(3) == 0 ? Piece.of(of).stack() : WeaponItem.Kind.of(of).stack();
    }

    public static void dressGuard(net.minecraft.world.entity.Mob guard) {
        for (Type t : TYPES) {
            guard.setItemSlot(t.getSlot(), new ItemStack(ModItems.GUARD.get(t).get()));
            guard.setDropChance(t.getSlot(), 0);
        }
    }
}
