package dev.endlessheavens.cultivation;

import com.mojang.authlib.GameProfile;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.craft.WeaponSoul;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.open.WorldPart;
import dev.endlessheavens.sect.Trading;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Keeps the eight realms fair: nobody falls at once, no fight lasts for ever, and sitting still is never the best way. */
@GameTestHolder(EndlessHeavens.MODID)
@PrefixGameTestTemplate(false)
public class BalanceTests {
    private static final String ARENA = "arena";
    /** What somebody usually has when they are half way through a realm. */
    private static final Manual[] MANUALS = {Manual.FLOWING_RIVER, Manual.FLOWING_RIVER, Manual.FLOWING_RIVER, Manual.CLOUD_SWORD, Manual.CLOUD_SWORD, Manual.CLOUD_SWORD, Manual.NINE_HEAVENS, Manual.NINE_HEAVENS};
    private static final int[] WEAPON = {0, 0, 1, 1, 2, 3, 3, 4};
    private static final float[] DENSITY = {1, 1, 1.4F, 2.1F, 2.6F, 2.8F, 3, 3.5F};

    private static ServerPlayer player(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "scales-player"), false);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        return p;
    }

    private static void prepare(ServerPlayer p, int r) {
        CultivationLogic.advance(p, Realm.byIndex(r), 1);
        Cultivation c = CultivationLogic.get(p);
        // somebody ordinary, or luck would decide
        c.setRoot(dev.endlessheavens.cultivation.SpiritRoot.METAL);
        c.setGrade(RootGrade.BLACK);
        c.setConstitution(null);
        c.setManual(MANUALS[r]);
        c.setBody(c.trainingCap() * 0.6F);
        ItemStack weapon = WeaponItem.Kind.SWORD.stack();
        weapon.set(ModItems.SOUL.get(), new WeaponSoul(WEAPON[r], 60, 1));
        p.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        String set = r < 2 ? "iron_guard" : r < 4 ? "cloud" : r < 6 ? "tide" : "mountain", ns = "endlessheavens:";
        String[] parts = {"helmet", "chestplate", "leggings", "boots"};
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) {
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(ns + set + "_" + parts[i]));
            ItemStack s = new ItemStack(item);
            if (r >= 2) s.set(ModItems.SOUL.get(), new WeaponSoul(WEAPON[r], 60, 1));
            p.setItemSlot(slots[i], s);
        }
        for (EquipmentSlot s : EquipmentSlot.values()) { // normally the next tick does this
            ItemStack worn = p.getItemBySlot(s);
            worn.forEachModifier(s, (a, m) -> { var i = p.getAttribute(a); if (i != null) i.addOrUpdateTransientModifier(m); });
        }
        CultivationLogic.applyBonuses(p);
    }

    /** One fight and one stage in each realm. */
    @GameTest(template = ARENA)
    public static void theRealmsAreFair(GameTestHelper h) {
        ServerPlayer p = player(h);
        StringBuilder wrong = new StringBuilder();
        for (int r = 0; r < Realm.values().length; r++) {
            prepare(p, r);
            Cultivation c = CultivationLogic.get(p);
            CultivatorMob foe = EndlessHeavens.ROGUE_CULTIVATOR.get().create(h.getLevel());
            foe.setRealm(Realm.byIndex(r));
            double hit = p.getAttributeValue(Attributes.ATTACK_DAMAGE), speed = p.getAttributeValue(Attributes.ATTACK_SPEED), health = foe.getMaxHealth() * foe.toughness();
            Technique best = r < 1 ? Technique.QI_PALM : r < 3 ? Technique.DRAGON_UPPERCUT : Technique.STAR_FALL;
            double skill = 0; // what the techniques in the four slots do in a second, as far as the Qi lasts
            for (Technique t : r < 1 ? new Technique[] {best} : new Technique[] {Technique.QI_PALM, Technique.SWORD_WAVE, best}) {
                c.addMastery(t, 70 - c.mastery(t));
                skill += Techniques.playerDamage(c, t) * (1 + WeaponItem.techniqueBonus(p.getMainHandItem())) / (t.cooldown / 20.0 + 0.8);
            }
            double seconds = health / (hit * speed * 0.6 + skill * 0.7), taken = foe.getAttributeValue(Attributes.ATTACK_DAMAGE);
            float worn = CombatRules.getDamageAfterAbsorb(p, (float) taken, h.getLevel().damageSources().mobAttack(foe), (float) p.getAttributeValue(Attributes.ARMOR), (float) p.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
            double falls = p.getMaxHealth() / worn, bare = p.getMaxHealth() / taken;
            double sitting = c.requiredProgress() / (DENSITY[r] * (1 + c.stat(Stat.CULTIVATION))) / 60, each = CultivationEvents.lesson(health, r, r) * c.manual().combatProgress, foes = c.requiredProgress() / each;
            // one opponent takes the fight and three quarters of a minute to find them and to get well again
            double fighting = foes * (seconds + 45) / 60;
            EndlessHeavens.LOGGER.info(String.format(Locale.ROOT, "BALANCE %d %-20s hp %.0f hit %.0f skill/s %.0f | foe hp %.0f hits %.0f | fight %.1f s, falls after %.1f hits (bare %.1f) | stage %.0f: sitting %.1f min, fighting %.1f min with %.1f foes", r + 1, Realm.byIndex(r), p.getMaxHealth(), hit, skill,
                    health, taken, seconds, falls, bare, c.requiredProgress(), sitting, fighting, foes));
            if (seconds < 1.5 || seconds > 30) wrong.append("\nrealm ").append(r + 1).append(": a fight lasts ").append(seconds);
            if (falls < 4) wrong.append("\nrealm ").append(r + 1).append(": one falls after hits: ").append(falls);
            // the first realms are learned in peace, after that the world is the better teacher
            if (fighting > sitting * (r < 3 ? 5 : 1)) wrong.append("\nrealm ").append(r + 1).append(": sitting is faster, ").append(sitting).append(" against ").append(fighting);
        }
        for (int law = 0; law < 4; law++) EndlessHeavens.LOGGER.info("BALANCE law {} {}", law, WorldPart.law(law));
        CultivatorMob saint = EndlessHeavens.ROGUE_CULTIVATOR.get().create(h.getLevel());
        saint.setRealm(Realm.WORLD_CREATOR);
        saint.setNoAi(true);
        saint.setPos(p.position().add(1, 0, 1));
        h.getLevel().addFreshEntity(saint);
        saint.hurt(h.getLevel().damageSources().magic(), 100);
        double lost = saint.getMaxHealth() - saint.getHealth();
        saint.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        if (Math.abs(lost - 100 / saint.toughness()) > 1 || saint.toughness() < 1.5) wrong.append("\nthe strongest lose ").append(lost);
        h.assertTrue(wrong.isEmpty(), wrong.toString());
        h.succeed();
    }

    /** Nobody gets rich by carrying things from one stall to the next, not even when a caravan has just come. */
    @GameTest(template = ARENA)
    public static void nobodyEarnsByCarryingThingsAround(GameTestHelper h) {
        String wrong = Trading.tooGood(h.getLevel().random);
        h.assertTrue(wrong.isEmpty(), wrong);
        h.succeed();
    }
}
