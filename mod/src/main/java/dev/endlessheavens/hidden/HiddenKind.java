package dev.endlessheavens.hidden;

import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.story.StoryLogic;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.BoneCultivator;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.entity.SpiritBeast;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;

/** The four places that drift behind the sky. Their land is built in tools/hidden.py, their texts are in tools/hidden_texts.py. */
public enum HiddenKind {
    /** The Garden of Ten Thousand Herbs. */ GARDEN(0x7CE0A0),
    /** The Sword Grave. */ SWORDS(0xE07A6A),
    /** The Frozen Moon Palace. */ MOON(0xA8D0FF),
    /** The Furnace of the Fallen Star. */ STAR(0xFFA040);

    public final int color;
    HiddenKind(int color) { this.color = color; }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public String site() { return "hidden_" + id(); }
    public String key() { return "hidden.endlessheavens." + id(); }
    public Component displayName() { return Component.translatable(key()); }
    public static HiddenKind byIndex(int i) { return values()[Math.floorMod(i, values().length)]; }

    /** What cannot be found anywhere else. */
    ItemStack treasure(RandomSource random) {
        return switch (this) {
            case GARDEN -> new ItemStack(ModItems.SOUL_LOTUS.get());
            case SWORDS -> dev.endlessheavens.craft.WeaponItem.Kind.TREASURES.get(random.nextInt(dev.endlessheavens.craft.WeaponItem.Kind.TREASURES.size())).stack();
            case MOON -> new ItemStack(ModItems.MOON_DEW.get());
            case STAR -> new ItemStack(ModItems.STAR_MARROW.get());
        };
    }

    /** Whoever guards this place. Number 0 of a wave is the strongest. */
    Mob guardian(ServerLevel level, BlockPos at, Realm realm, int number) {
        EntityType<? extends CultivatorMob> type = switch (this) {
            case GARDEN -> EndlessHeavens.BEASTS.get(number == 0 ? SpiritBeast.Kind.MIST_TIGER : SpiritBeast.Kind.SPIRIT_FOX).get();
            case SWORDS -> EndlessHeavens.BONE_CULTIVATOR.get();
            case MOON -> EndlessHeavens.ROGUE_CULTIVATOR.get();
            case STAR -> number % 2 == 0 ? EndlessHeavens.BEASTS.get(SpiritBeast.Kind.IRONBACK_BOAR).get() : EndlessHeavens.ROGUE_CULTIVATOR.get();
        };
        CultivatorMob m = type.create(level);
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        m.setRealm(realm);
        if (m instanceof RogueCultivator r) dress(r);
        m.addTag(StoryLogic.TAG);
        m.setPersistenceRequired();
        level.addFreshEntity(m);
        if (m instanceof BoneCultivator b) b.rise();
        Qi.vanish(level, m, 18);
        return m;
    }

    /** The keepers of the palace and the smiths of the star. */
    void dress(RogueCultivator r) {
        if (this == MOON || this == STAR) r.play(this == MOON ? "moon_keeper_woman" : "star_smith", Component.translatable(key() + ".keeper"), null, false);
    }
}
