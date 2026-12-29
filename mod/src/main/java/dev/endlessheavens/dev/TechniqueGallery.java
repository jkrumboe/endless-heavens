package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import dev.endlessheavens.client.screen.CultivationScreen;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Manual;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;

/** Shows every technique and scroll. Run with: TASKS="runClientShots" ONLY="techniques" bash tools/check.sh */
final class TechniqueGallery {
    static void plan(Minecraft mc) {
        step(20, () -> server(mc, p -> {
            CultivationLogic.advance(p, Realm.BODY_TEMPERING, 1);
            CultivationLogic.get(p).setRoot(SpiritRoot.WATER);
            for (Technique t : Technique.values()) if (!t.isFused()) p.getInventory().add(ModItems.scroll(t));
            for (Manual m : Manual.values()) p.getInventory().add(ModItems.manual(m));
            p.getInventory().setItem(2, ModItems.scroll(Technique.SWORD_WAVE));
            p.getInventory().selected = 2;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(2));
        }));
        step(6, () -> mc.setScreen(new InventoryScreen(mc.player)));
        step(4, () -> { quiet(mc); });
        step(4, () -> { shot(mc, "s1_scrolls"); mc.setScreen(null); });
        step(6, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        step(16, () -> shot(mc, "s2_unrolling"));
        step(4, () -> shot(mc, "s3_open"));
        step(14, () -> { mc.setScreen(null); Network.send(Network.Action.STUDY, 0, 0); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); });
        step(4, () -> { shot(mc, "s4_learned"); mc.options.setCameraType(CameraType.FIRST_PERSON); });
        step(16, () -> server(mc, p -> {
            boolean learned = CultivationLogic.get(p).knows(Technique.SWORD_WAVE);
            dev.endlessheavens.EndlessHeavens.LOGGER.info("SHOTRUN scroll learned: {}", learned);
            p.getInventory().clearContent();
            for (Technique t : Technique.values()) CultivationLogic.get(p).learn(t);
        }));
        step(6, () -> { CultivationScreen s = CultivationScreen.open(2); s.select(Technique.DRAGON_UPPERCUT); mc.setScreen(s); });
        step(4, () -> { shot(mc, "s5_tab"); mc.setScreen(null); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); });
        for (Technique t : Technique.values()) show(mc, t, "");
        step(4, () -> { mc.options.setCameraType(CameraType.FIRST_PERSON); server(mc, p -> p.serverLevel().setDayTime(18000)); });
        for (Technique t : new Technique[] {Technique.QI_PALM, Technique.SWORD_WAVE, Technique.LIONS_ROAR, Technique.STAR_FALL}) show(mc, t, "night_");
    }

    /** Nothing in front of the picture. */
    private static void quiet(Minecraft mc) {
        mc.getToasts().clear();
        mc.gui.getChat().clearMessages(true);
    }

    private static void show(Minecraft mc, Technique t, String prefix) {
        String name = prefix + String.format("%02d_", t.ordinal()) + t.getSerializedName();
        step(6, () -> server(mc, p -> {
            Techniques.clearOngoing();
            p.serverLevel().getEntitiesOfClass(Zombie.class, p.getBoundingBox().inflate(60)).forEach(Zombie::discard);
            p.setHealth(p.getMaxHealth());
            p.teleportTo(p.serverLevel(), 0.5 + 60 * t.ordinal(), -60, 0.5, 0, 6); // a new place, so nothing of the last one is seen
            Zombie z = EntityType.ZOMBIE.create(p.serverLevel());
            z.moveTo(p.getX() + 1, p.getY(), p.getZ() + 6, 180, 0);
            z.setNoAi(true);
            z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
            p.serverLevel().addFreshEntity(z);
        }));
        boolean ahead = t == Technique.QI_PALM || t == Technique.FINGER_RAY || t == Technique.SWORD_WAVE || t == Technique.NEEDLE_RAIN || t == Technique.BLOOD_PALM || t == Technique.MIRROR_BLADES;
        step(1, () -> { quiet(mc); mc.options.setCameraType(ahead ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK); });
        step(5, () -> server(mc, p -> Techniques.cast(new Techniques.Cast(p, t, 1, SpiritRoot.WATER, 1))));
        step(9, () -> shot(mc, name + "_a"));
        step(switch (t) { case STAR_FALL, WORLD_TURNING -> 24; case NINE_SUNS -> 40; case THOUSAND_FISTS, MOLTEN_BLADE, GALE_KICK -> 3; default -> 11; }, () -> shot(mc, name + "_b"));
    }
}
