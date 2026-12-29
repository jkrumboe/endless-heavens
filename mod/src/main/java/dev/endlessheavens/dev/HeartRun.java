package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.client.screen.CultivationScreen;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.heart.ProbeForTests;
import dev.endlessheavens.heart.Hearts;
import dev.endlessheavens.heart.Intent;
import dev.endlessheavens.heart.Lesson;
import dev.endlessheavens.heart.Masters;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.technique.Technique;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Masters, intents, demons and exams. Run with: gradlew runClientShots -Ponly=heart, or runClientTour for real land. */
final class HeartRun {
    private static Vec3 base = Vec3.ZERO;
    private static volatile boolean there;

    private static void log(String what, Object... args) { EndlessHeavens.LOGGER.info("SHOTRUN " + what, args); }
    private static void choose(ServerPlayer p, String part) {
        var all = Dialogue.options(p);
        for (int i = 0; i < all.size(); i++) if (all.get(i).enabled() && all.get(i).text().toString().contains(part)) {
            Dialogue.choose(p, i);
            return;
        }
        log("PROBLEM: no answer {} to {}", part, Dialogue.text(p).getString());
    }
    private static void clearMobs(ServerPlayer p) { p.serverLevel().getEntitiesOfClass(Mob.class, new AABB(BlockPos.containing(base)).inflate(60)).forEach(Mob::discard); }
    private static void setup(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        c.set(Realm.QI_TRANSFORMATION, 1);
        for (Technique t : new Technique[] {Technique.QI_PALM, Technique.SWORD_WAVE, Technique.LIONS_ROAR}) {
            c.learn(t);
            c.addMastery(t, t == Technique.LIONS_ROAR ? 60 : 100000);
        }
        c.assign(0, Technique.QI_PALM);
        c.assign(1, Technique.SWORD_WAVE);
        c.assign(2, Technique.LIONS_ROAR);
        c.setInsight(280);
        c.setQi(c.maxQi());
        c.markChanged();
    }

    /** The list of tasks, and a master who comes when the lesson is done. */
    static void tasks(Minecraft mc) {
        step(40, () -> server(mc, p -> {
            base = p.position();
            p.serverLevel().setDayTime(4000);
            setup(p);
            Cultivation c = CultivationLogic.get(p);
            for (Technique t : new Technique[] {Technique.TIGER_CLAWS, Technique.PHOENIX_FLIGHT, Technique.HEAVEN_PALM}) c.learn(t);
            Masters.accept(p, 4);
            var h = Hearts.of(p);
            while (h.lesson() != Lesson.STILLNESS && h.lesson < Lesson.values().length - 1) h.lesson++;
            h.progress = 45;
            c.standing.sect = dev.endlessheavens.sect.Sect.AZURE_CLOUD;
            c.standing.mission = new dev.endlessheavens.sect.Mission(dev.endlessheavens.sect.Mission.Type.ROGUES, "", 3, 45, false);
            c.standing.mission.progress = 1;
            var town = new dev.endlessheavens.story.Saga.Spot("city.endlessheavens.legend.0.end.0|city.endlessheavens.name.0", p.blockPosition().offset(180, 0, 240), 53, p.level().dimension().location().toString());
            c.city.jobs.add(new dev.endlessheavens.city.Job(dev.endlessheavens.city.Job.Type.PARCEL, town, "", 1, 12, 2));
            c.city.jobs.add(new dev.endlessheavens.city.Job(dev.endlessheavens.city.Job.Type.HERBS, town, dev.endlessheavens.block.ModBlocks.HERBS.getFirst().getId().toString(), 4, 12, 2));
            c.markChanged();
        }));
        for (int german = 0; german < 2; german++) {
            String n = german == 1 ? "_de" : "";
            if (german == 1) step(200, () -> { mc.setScreen(null); mc.getLanguageManager().setSelected("de_de"); mc.reloadResourcePacks(); });
            step(60, () -> mc.gui.clear());
            step(30, () -> { mc.getToasts().clear(); mc.gui.getChat().clearMessages(true); });
            step(3, () -> shot(mc, "q1_hud" + n));
            step(10, () -> mc.setScreen(CultivationScreen.open(7)));
            step(3, () -> shot(mc, "q2_tab" + n));
            step(10, () -> { var s = CultivationScreen.open(2); s.select(Technique.HEAVEN_PALM); mc.setScreen(s); });
            step(3, () -> shot(mc, "q3_techniques" + n));
            step(5, () -> mc.setScreen(null));
        }
        step(10, () -> server(mc, p -> { Hearts.of(p).progress = Lesson.STILLNESS.amount - 3; CultivationLogic.toggleMeditation(p); }));
        for (int i = 0; i < 8; i++) { int k = i; step(30, () -> shot(mc, "q4_done_" + k)); }
    }

    static void plan(Minecraft mc) {
        step(40, () -> server(mc, p -> {
            base = p.position();
            p.serverLevel().setDayTime(4000);
            setup(p);
            p.teleportTo(p.serverLevel(), base.x, base.y, base.z, 0, 3);
            Masters.accept(p, 4);
        }));
        step(3, () -> shot(mc, "h01_title"));
        step(50, () -> { mc.gui.clear(); server(mc, p -> Dialogue.open(p, null, new ItemStack(ModItems.JADE_SLIP.get()).getHoverName(), Masters.slip(p))); });
        step(3, () -> shot(mc, "h02_slip"));
        step(25, () -> server(mc, p -> choose(p, "call_master")));
        step(3, () -> shot(mc, "h03_master"));
        step(15, () -> server(mc, p -> choose(p, "next_lesson")));
        step(3, () -> shot(mc, "h04_lesson"));
        step(40, () -> { mc.setScreen(null); });
        step(3, () -> { mc.options.hideGui = true; shot(mc, "h05_stands"); });
        step(20, () -> { mc.options.hideGui = false; server(mc, p -> {
            var h = Hearts.of(p);
            h.intent = Intent.RIVER;
            h.depth = 120;
            h.blood = 1;
            h.broken = 3;
            CultivationLogic.get(p).saga.marks.add("betrayed");
            CultivationLogic.get(p).markChanged();
        }); });
        step(10, () -> mc.setScreen(CultivationScreen.open(4)));
        step(3, () -> shot(mc, "h06_story"));
        step(10, () -> mc.setScreen(CultivationScreen.open(2)));
        step(3, () -> shot(mc, "h07_techniques"));
        // The six intents, one after the other
        for (Intent i : Intent.values()) {
            step(30, () -> { mc.setScreen(null); server(mc, p -> {
                clearMobs(p);
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(p.serverLevel(), base.x, base.y, base.z, 0, 8);
                Cultivation c = CultivationLogic.get(p);
                c.setQi(c.maxQi());
                for (Technique t : Technique.values()) c.setCooldown(t, 0);
                Hearts.of(p).intent = i;
                for (double[] at : new double[][] {{0, 3.2}, {1.8, 4.6}, {-1.8, 4.6}}) {
                    Mob m = EntityType.HUSK.create(p.serverLevel());
                    m.moveTo(base.x + at[0], base.y, base.z + at[1], 180, 0);
                    m.setYHeadRot(180);
                    m.setNoAi(true);
                    m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
                    m.setHealth(500);
                    p.serverLevel().addFreshEntity(m);
                }
            }); });
            if (i == Intent.MOON) step(1, () -> server(mc, dev.endlessheavens.heart.Intents::parried));
            if (i == Intent.RIVER) step(12, () -> server(mc, p -> dev.endlessheavens.technique.Techniques.use(p, 1)));
            if (i == Intent.FLAME) for (int k = 0; k < 2; k++) step(6, () -> server(mc, p -> { dev.endlessheavens.technique.Techniques.use(p, 0); CultivationLogic.get(p).setCooldown(Technique.QI_PALM, 0); }));
            step(3, () -> server(mc, p -> dev.endlessheavens.technique.Techniques.use(p, 0)));
            step(8, () -> shot(mc, "h1" + i.ordinal() + "_" + i.id()));
            step(2, () -> server(mc, p -> log("{}: {}", i, p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(9)).stream().map(LivingEntity::getHealth).toList())));
        }
        step(20, () -> server(mc, p -> {
            clearMobs(p);
            p.setGameMode(GameType.SURVIVAL);
            p.setInvulnerable(true);
            Hearts.of(p).trust = 80;
            CultivationLogic.get(p).set(Realm.QI_TRANSFORMATION, 2);
            CultivationLogic.beginTribulation(p);
        }));
        step(28, () -> { });
        step(3, () -> shot(mc, "h20_first_bolt"));
        step(1, () -> ProbeForTests.untilFacing(mc));
        step(20, () -> { });
        step(3, () -> shot(mc, "h21_demon_speaks"));
        step(45, () -> { mc.setScreen(null); server(mc, p -> choose(p, "demon_necessary")); });
        step(3, () -> shot(mc, "h22_demon"));
        step(40, () -> server(mc, p -> {
            ProbeForTests.beat(p);
            log("after the demon: {} in tribulation {}", CultivationLogic.get(p).realm(), CultivationLogic.get(p).inTribulation());
        }));
        step(3, () -> shot(mc, "h23_rests"));
        // The guild
        step(40, () -> server(mc, p -> {
            Cultivation c = CultivationLogic.get(p);
            for (Craft craft : Craft.values()) c.artisan.skill(craft).rank = 1 + craft.ordinal();
            c.heart.setBadge(Craft.ALCHEMY, 1);
            Purse.give(p, 300);
            Dialogue.open(p, null, net.minecraft.network.chat.Component.translatable("dialogue.endlessheavens.option.board_exams"), dev.endlessheavens.heart.Exams.page(p, q -> null));
        }));
        step(3, () -> shot(mc, "h30_guild"));
        step(20, () -> server(mc, p -> Dialogue.choose(p, 1)));
        step(3, () -> shot(mc, "h31_question"));
        step(15, () -> server(mc, p -> Dialogue.choose(p, 0)));
        step(3, () -> shot(mc, "h32_answer"));
        step(30, () -> server(mc, p -> Dialogue.choose(p, 0)));
        step(3, () -> shot(mc, "h33_work"));
        step(150, () -> { });
        step(20, () -> { mc.setScreen(null); });
        step(3, () -> shot(mc, "h34_judged"));
        step(20, () -> { mc.setScreen(null); server(mc, p -> { CultivationLogic.get(p).heart.setBadge(Craft.SMITHING, 2); CultivationLogic.get(p).markChanged(); }); });
        step(10, () -> mc.setScreen(new dev.endlessheavens.client.screen.WorkshopScreen(new Network.WorkshopPayload(1, true))));
        step(3, () -> shot(mc, "h35_workshop"));
        for (int i = 54; i < 58; i++) {
            int page = i;
            step(6, () -> { var s = CultivationScreen.openGuide(); s.guidePage(page); mc.setScreen(s); });
            step(2, () -> shot(mc, "h40_guide" + page));
        }
        step(5, () -> mc.setScreen(null));
    }

    /** In land that really exists: do people find a place to stand, and do the places say what the handbook promises? */
    static void tour(Minecraft mc) {
        step(60, () -> server(mc, p -> {
            base = p.position();
            Cultivation c = CultivationLogic.get(p);
            log("loaded: realm {}, master {}, memories {}, discoveries of 1.10 {}", c.realm(), c.heart.master, dev.endlessheavens.heart.Memory.awake(c), c.hasDiscovered("disciple"));
            setup(p);
            p.setGameMode(GameType.SURVIVAL);
            p.setInvulnerable(true);
            p.serverLevel().setDayTime(4000);
            BlockPos ground = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition());
            p.teleportTo(p.serverLevel(), ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, 0, 5);
            c.saga.fate = Math.max(0, c.saga.fate);
        }));
        step(40, () -> server(mc, p -> ProbeForTests.offer(p, 9)));
        step(30, () -> { });
        step(3, () -> shot(mc, "t01_offer"));
        step(40, () -> server(mc, p -> choose(p, "accept_master")));
        step(3, () -> { shot(mc, "t02_accepted"); });
        step(20, () -> { mc.setScreen(null); server(mc, ProbeForTests::endanger); });
        step(30, () -> server(mc, p -> Dialogue.open(p, null, new ItemStack(ModItems.JADE_SLIP.get()).getHoverName(), Masters.slip(p))));
        step(3, () -> shot(mc, "t03_danger"));
        step(50, () -> { mc.setScreen(null); server(mc, p -> choose(p, "rescue")); });
        step(3, () -> shot(mc, "t04_hunted"));
        for (int i = 0; i < 4; i++) step(45, () -> server(mc, p -> log("wave: {}", ProbeForTests.sweep(p))));
        step(3, () -> shot(mc, "t05_saved"));
        step(5, () -> { mc.setScreen(null); server(mc, p -> log("saved: {} trust {} trouble {}", Hearts.of(p).repaid, Hearts.of(p).trust, ProbeForTests.isInTrouble(p))); });
        // How often is there a place for each intent within an hour's walk?
        step(200, () -> server(mc, p -> {
            BlockPos high = p.blockPosition();
            for (int r = 1; r < 14; r++) for (int k = 0; k < 8; k++) {
                int x = p.blockPosition().getX() + (int) (Math.cos(k * 0.785) * r * 56), z = p.blockPosition().getZ() + (int) (Math.sin(k * 0.785) * r * 56);
                p.serverLevel().getChunk(x >> 4, z >> 4);
                BlockPos at = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
                if (at.getY() > high.getY()) high = at;
            }
            for (int i = 0; i < 60; i++) for (int dx = -8; dx <= 8; dx += 4) for (int dz = -8; dz <= 8; dz += 4) { // uphill from there
                p.serverLevel().getChunk(high.offset(dx, 0, dz));
                BlockPos at = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, high.offset(dx, 0, dz));
                if (at.getY() > high.getY()) high = at;
            }
            p.teleportTo(p.serverLevel(), high.getX() + 0.5, high.getY(), high.getZ() + 0.5, 0, 20);
            log("peak at {}", high.toShortString());
            there = true;
        }));
        step(40, () -> { if (!there) ScreenshotRun.again(); });
        step(2, () -> server(mc, CultivationLogic::toggleMeditation));
        step(60, () -> server(mc, p -> log("sits {} on the peak, it says {}", CultivationLogic.isMeditating(p), ProbeForTests.place(p))));
        step(3, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); });
        step(3, () -> shot(mc, "t06_peak"));
        step(660, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        step(3, () -> shot(mc, "t07_found"));
        step(3, () -> mc.setScreen(null));
    }
}
