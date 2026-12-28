package dev.endlessheavens.craft;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.item.ModItems;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Pills, weapons and arrays that lie in chests were made by somebody, well or badly. */
public class FoundQuality extends LootModifier {
    public static final MapCodec<FoundQuality> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).apply(i, FoundQuality::new));
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> MODIFIERS = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, EndlessHeavens.MODID);
    static { MODIFIERS.register("found_quality", () -> CODEC); }

    public FoundQuality(LootItemCondition[] conditions) { super(conditions); }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        String table = context.getQueriedLootTableId().getPath();
        if (table.startsWith("chests/") || table.startsWith("entities/")) for (ItemStack s : loot)
            if (ModItems.isCrafted(s.getItem()) && !s.has(ModItems.QUALITY.get()) && !(s.getItem() instanceof WeaponItem w && w.kind.isTreasure())) Quality.found(context.getRandom()).on(s);
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() { return CODEC; }
}
