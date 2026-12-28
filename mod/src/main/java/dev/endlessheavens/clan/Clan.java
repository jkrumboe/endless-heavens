package dev.endlessheavens.clan;

import dev.endlessheavens.city.Job;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.story.Saga.Spot;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/** The six families that count. Each lives in many cities, and each has one other that it cannot stand. Texts are in tools/clan_texts.py. */
public enum Clan {
    /** Healers with nine needles. */ SHEN(0x5FC08A, true, WeaponItem.Kind.FAN, Job.Type.HERBS),
    /** Poison, and what helps against it. */ DU(0xA06AD8, false, WeaponItem.Kind.DAGGER, Job.Type.BEASTS),
    /** Smiths. */ GUAN(0xE08A3C, false, WeaponItem.Kind.HAMMER, Job.Type.GOODS),
    /** Swords, and nothing else. */ YE(0xBFD8F0, false, WeaponItem.Kind.SWORD, Job.Type.BANDITS),
    /** Money. */ JIN(0xF0C850, true, WeaponItem.Kind.GLAIVE, Job.Type.PARCEL),
    /** Arrays and ink. */ LU(0x6A8CE0, false, WeaponItem.Kind.STAFF, Job.Type.WATCH);

    public final int color;
    /** Whether the heir is a daughter. */
    public final boolean daughter;
    final WeaponItem.Kind weapon;
    final Job.Type work;

    Clan(int color, boolean daughter, WeaponItem.Kind weapon, Job.Type work) {
        this.color = color;
        this.daughter = daughter;
        this.weapon = weapon;
        this.work = work;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    private MutableComponent text(String key) { return Component.translatable("clan.endlessheavens." + id() + "." + key); }
    public MutableComponent displayName() { return text("name"); }
    public Component craft() { return text("craft"); }
    public Component lore() { return text("lore"); }
    /** Whoever will lead the family one day, and is not letting anybody forget it. */
    public Component heir() { return text("heir"); }
    public Component patriarch() { return text("patriarch"); }

    public ItemStack arms(ClanMember.Role role) {
        return new ItemStack(role == ClanMember.Role.DISCIPLE && weapon == WeaponItem.Kind.SWORD ? ModItems.IRON_JIAN.get() : ModItems.WEAPONS.get(weapon).get());
    }

    /** The family next door. Whoever helps one of them annoys the other. */
    public Clan rival() { return values()[ordinal() ^ 1]; }

    /** The family that has its seat in this place, or null. Villages are too small for one. */
    @Nullable
    public static Clan of(Spot spot) {
        if (spot.name().isEmpty() || spot.radius() < 50) return null;
        long h = spot.centre().getX() * 341873128712L + spot.centre().getZ() * 132897987541L;
        h = (h ^ h >>> 31) * 0x9E3779B97F4A7C15L;
        return values()[(int) Math.floorMod(h ^ h >>> 29, (long) values().length)];
    }

    @Nullable
    public static Clan byName(String id) {
        for (Clan c : values()) if (c.id().equals(id)) return c;
        return null;
    }

    public static Clan byIndex(int i) { return values()[Math.floorMod(i, values().length)]; }
}
