package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.*;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.client.screen.CultivationScreen;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationEvents;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Manual;
import dev.endlessheavens.cultivation.Meridian;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.block.FormationEntity;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.craft.Crafting;
import dev.endlessheavens.craft.Minigame;
import dev.endlessheavens.entity.Merchant;
import dev.endlessheavens.cultivation.Soul;
import dev.endlessheavens.entity.PlayerDouble;
import dev.endlessheavens.world.SpiritWorld;
import dev.endlessheavens.entity.SectMember;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.own.Hall;
import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.own.OwnSects;
import dev.endlessheavens.own.Pupil;
import dev.endlessheavens.sect.Trading;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.sect.Sect;
import dev.endlessheavens.sect.SectDialogues;
import dev.endlessheavens.sect.SectLogic;
import net.minecraft.world.entity.MobSpawnType;
import dev.endlessheavens.technique.Technique;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import org.lwjgl.glfw.GLFW;

/** What the scripted playthrough does. */
final class Walkthrough {
    static void plan(Minecraft mc) {
        step(5, () -> press(GLFW.GLFW_KEY_V));
        step(60, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(5, () -> { log(mc); shot(mc, "01_meditating"); });
        step(20, () -> { press(GLFW.GLFW_KEY_V); mc.options.setCameraType(CameraType.FIRST_PERSON); });
        step(20, () -> server(mc, p -> spawnRogue(p, Realm.QI_TRANSFORMATION)));
        step(4, () -> press(GLFW.GLFW_KEY_R));
        step(10, () -> { log(mc); shot(mc, "02_palm_on_stronger"); });
        step(20, () -> server(mc, p -> {
            CultivationLogic.advance(p, Realm.QI_AWAKENING, 2);
            CultivationLogic.learnManual(p, Manual.HEAVEN_SWALLOWING);
            Cultivation c = CultivationLogic.get(p);
            c.setInsight(170);
            c.setBody(120);
            for (Meridian m : new Meridian[] {Meridian.CROWN, Meridian.THROAT, Meridian.HEART, Meridian.RIGHT_ARM}) c.setMeridian(m, m.ordinal() % 2 + 1);
            c.setQi(c.maxQi());
        }));
        step(8, () -> press(GLFW.GLFW_KEY_K));
        step(5, () -> { log(mc); shot(mc, "03_overview"); });
        step(8, () -> {
            CultivationScreen screen = CultivationScreen.open(1);
            screen.select(Meridian.DANTIAN);
            mc.setScreen(screen);
        });
        step(5, () -> shot(mc, "04_meridians"));
        step(8, () -> mc.setScreen(CultivationScreen.open(5)));
        step(5, () -> shot(mc, "05_guide"));
        step(10, () -> server(mc, p -> {
            for (Technique t : Technique.values()) CultivationLogic.get(p).learn(t);
            CultivationLogic.get(p).addMastery(Technique.SWORD_WAVE, 200);
            CultivationLogic.get(p).setQi(9999);
        }));
        step(8, () -> {
            CultivationScreen screen = CultivationScreen.open(2);
            screen.select(Technique.SWORD_WAVE);
            mc.setScreen(screen);
        });
        step(5, () -> shot(mc, "05_techniques"));
        step(5, () -> { mc.setScreen(null); press(GLFW.GLFW_KEY_G); });
        step(5, () -> shot(mc, "05b_sword_wave"));
        step(4, () -> server(mc, p -> CultivationLogic.get(p).assign(2, Technique.PETAL_BLADES)));
        step(12, () -> press(GLFW.GLFW_KEY_X));
        step(5, () -> shot(mc, "05c_petals"));
        step(20, () -> server(mc, CultivationEvents::fill));
        step(44, () -> press(GLFW.GLFW_KEY_B));
        step(150, () -> shot(mc, "06_tribulation"));
        step(5, () -> { log(mc); shot(mc, "07_after_breakthrough"); });
        step(30, () -> server(mc, p -> {
            p.serverLevel().getEntitiesOfClass(RogueCultivator.class, p.getBoundingBox().inflate(30)).forEach(RogueCultivator::discard);
            int i = 0;
            for (SpiritBeast.Kind kind : SpiritBeast.Kind.values()) {
                SpiritBeast beast = EndlessHeavens.BEASTS.get(kind).get().create(p.serverLevel());
                beast.moveTo(p.getX() - 4.5 + 3 * i, p.getY(), p.getZ() + 6);
                beast.setYRot(145);
                beast.setYBodyRot(145);
                beast.setYHeadRot(145);
                beast.setNoAi(true);
                beast.setRealm(Realm.byIndex(i % 3));
                p.serverLevel().addFreshEntity(beast);
                i++;
            }
            for (int h = 0; h < 6; h++) p.serverLevel().setBlockAndUpdate(p.blockPosition().offset(h - 3, 0, 3), ModBlocks.HERBS.get(h).get().defaultBlockState());
            p.serverLevel().setBlockAndUpdate(p.blockPosition().offset(-5, 0, 4), ModBlocks.SPIRIT_STONE_ORE.get().defaultBlockState());
            p.serverLevel().setBlockAndUpdate(p.blockPosition().offset(5, 0, 4), ModBlocks.DEEPSLATE_SPIRIT_STONE_ORE.get().defaultBlockState());
            p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), 0, 8);
        }));
        step(5, () -> shot(mc, "08_beasts"));
        step(20, () -> server(mc, p -> {
            p.serverLevel().getEntitiesOfClass(SpiritBeast.class, p.getBoundingBox().inflate(30)).forEach(SpiritBeast::discard);
            int i = 0;
            for (Sect sect : Sect.values()) for (SectMember.Role role : SectMember.Role.values()) {
                SectMember m = EndlessHeavens.SECT_MEMBER.get().create(p.serverLevel());
                m.setup(sect, role);
                boolean front = i < 9; // three sects in front of the player, three behind
                m.moveTo(p.getX() - 5.6 + 1.4 * (i++ % 9), p.getY(), p.getZ() + (front ? 5 : -5));
                m.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.EVENT, null);
                m.setRealm(Realm.byIndex(role.ordinal()));
                float turn = front ? 180 : 0;
                m.setYRot(turn); m.setYBodyRot(turn); m.setYHeadRot(turn);
                m.setNoAi(true);
                p.serverLevel().addFreshEntity(m);
            }
        }));
        step(15, () -> { shot(mc, "09_sect_people"); server(mc, p -> p.serverLevel().getEntitiesOfClass(SectMember.class, p.getBoundingBox().inflate(30)).forEach(m -> { m.setYRot(m.getYRot() + 150); m.setYBodyRot(m.getYRot()); m.setYHeadRot(m.getYRot()); })); });
        step(10, () -> { shot(mc, "09b_ranks_behind"); mc.player.setYRot(180); });
        step(15, () -> { shot(mc, "09c_ranks_behind"); server(mc, p -> p.serverLevel().getEntitiesOfClass(SectMember.class, p.getBoundingBox().inflate(30)).forEach(m -> { m.setYRot(m.getYRot() - 150); m.setYBodyRot(m.getYRot()); m.setYHeadRot(m.getYRot()); })); });
        step(5, () -> { shot(mc, "09d_sect_people"); mc.player.setYRot(0); });
        step(15, () -> server(mc, p -> SectDialogues.talk(p, elder(p, Sect.AZURE_CLOUD))));
        step(5, () -> shot(mc, "10_elder_stranger"));
        step(70, () -> { // a testing stone among the people of the sects
            mc.setScreen(null);
            server(mc, p -> {
                var c = CultivationLogic.get(p);
                c.setRoots(dev.endlessheavens.cultivation.SpiritRoot.WATER, java.util.List.of(dev.endlessheavens.cultivation.SpiritRoot.WOOD, dev.endlessheavens.cultivation.SpiritRoot.METAL));
                c.setGrade(dev.endlessheavens.cultivation.RootGrade.HEAVEN);
                for (int x = -3; x < 3; x++) p.serverLevel().removeBlock(p.blockPosition().offset(x, 0, 3), false);
                useOn(p, new net.minecraft.world.item.ItemStack(ModBlocks.TESTING_STONE.get()), p.blockPosition().offset(1, -1, 3), 0);
                p.getMainHandItem().setCount(0);
                dev.endlessheavens.cultivation.RootTest.start(p, p.blockPosition().offset(1, 0, 3));
            });
        });
        step(72, () -> shot(mc, "10b_testing"));
        step(60, () -> shot(mc, "10c_reaction"));
        step(60, () -> shot(mc, "10c_body"));
        step(5, () -> { mc.setScreen(CultivationScreen.open(0)); });
        step(8, () -> shot(mc, "10d_root"));
        step(40, () -> { mc.setScreen(null); server(mc, p -> {
            CultivationLogic.get(p).setRoot(dev.endlessheavens.cultivation.SpiritRoot.LIGHTNING);
        }); });
        step(150, () -> server(mc, p -> dev.endlessheavens.cultivation.RootTest.start(p, p.blockPosition().offset(1, 0, 3))));
        step(5, () -> shot(mc, "10e_crack"));
        step(5, () -> { mc.setScreen(null); server(mc, p -> {
            p.serverLevel().setBlockAndUpdate(p.blockPosition().offset(1, 0, 3), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            CultivationLogic.get(p).setTested(false);
        }); });
        step(15, () -> server(mc, p -> {
            SectLogic.join(p, Sect.AZURE_CLOUD);
            SectLogic.addContribution(p, 90);
            SectLogic.accept(p, SectLogic.offers(p).getFirst());
            SectLogic.home(p, Sect.AZURE_CLOUD);
            SectDialogues.talk(p, elder(p, Sect.AZURE_CLOUD));
        }));
        step(5, () -> shot(mc, "11_elder_member"));
        step(15, () -> Network.send(Network.Action.DIALOGUE, 1, 0));
        step(5, () -> shot(mc, "12_library"));
        step(8, () -> mc.setScreen(CultivationScreen.open(3)));
        step(5, () -> shot(mc, "13_sect_tab"));
        step(15, () -> { mc.setScreen(null); server(mc, SectDialogues::letter); });
        step(5, () -> shot(mc, "14_letter"));
        step(10, () -> { mc.setScreen(null); server(mc, p -> {
            p.serverLevel().getEntitiesOfClass(SectMember.class, p.getBoundingBox().inflate(30)).forEach(SectMember::discard);
            int x = 0;
            for (var block : new net.minecraft.world.level.block.Block[] {ModBlocks.ALCHEMY_CAULDRON.get(), ModBlocks.SPIRIT_FORGE.get(), ModBlocks.FORMATION_CORE.get()}) {
                p.serverLevel().setBlockAndUpdate(p.blockPosition().offset(2 - 2 * x++, 0, 3), block.defaultBlockState());
            }
            ((FormationEntity) p.serverLevel().getBlockEntity(p.blockPosition().offset(-2, 0, 3))).addStone();
            Merchant m = EndlessHeavens.MERCHANT.get().create(p.serverLevel());
            m.moveTo(p.getX() - 4, p.getY(), p.getZ() + 4);
            m.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.EVENT, null);
            p.serverLevel().addFreshEntity(m);
            ModItems.WEAPONS.values().forEach(i -> p.getInventory().add(new net.minecraft.world.item.ItemStack(i.get())));
            ModItems.TALISMANS.values().forEach(i -> p.getInventory().add(new net.minecraft.world.item.ItemStack(i.get(), 3)));
            ModItems.PILLS.values().forEach(i -> p.getInventory().add(new net.minecraft.world.item.ItemStack(i.get(), 2)));
            p.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.SPIRIT_STONE.get(), 60));
            p.getInventory().selected = 1;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(1));
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.position().add(0, 0.3, 4));
        }); });
        step(30, () -> shot(mc, "15_stations"));
        step(10, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(5, () -> shot(mc, "16_items"));
        step(10, () -> { mc.setScreen(null); server(mc, Crafting::openCauldron); });
        step(5, () -> shot(mc, "17_cauldron"));
        step(10, () -> Network.send(Network.Action.DIALOGUE, 1, 0));
        step(5, () -> shot(mc, "18_pill"));
        step(60, () -> server(mc, p -> Minigame.start(p, Minigame.Kind.FLAME, 1, net.minecraft.network.chat.Component.translatable("item.endlessheavens.healing_pill"), (q, s) -> { })));
        step(5, () -> shot(mc, "19_flame"));
        step(45, () -> server(mc, p -> Minigame.start(p, Minigame.Kind.TIMING, 1, net.minecraft.network.chat.Component.translatable("item.endlessheavens.spirit_sword"), (q, s) -> { })));
        step(5, () -> shot(mc, "20_timing"));
        step(10, () -> { mc.setScreen(null); server(mc, p -> p.serverLevel().getEntitiesOfClass(Merchant.class, p.getBoundingBox().inflate(30)).forEach(m -> Trading.talk(p, m))); });
        step(5, () -> shot(mc, "21_shop"));
        step(5, () -> { mc.setScreen(null); server(mc, p -> p.serverLevel().getEntitiesOfClass(Merchant.class, p.getBoundingBox().inflate(30)).forEach(m -> { m.setAuctioneer(true); Trading.talk(p, m); })); });
        step(10, () -> Network.send(Network.Action.DIALOGUE, 0, 0));
        step(5, () -> shot(mc, "22_auction"));
        step(20, () -> { mc.setScreen(null); server(mc, p -> {
            p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(40)).forEach(net.minecraft.world.entity.Entity::discard);
            CultivationLogic.advance(p, Realm.GOLDEN_CORE, 1);
            Cultivation c = CultivationLogic.get(p);
            c.core = dev.endlessheavens.craft.Quality.HEAVENLY;
            CultivationEvents.fill(p);
            double[] side = {-4.5, -1.5, 1.5, 4.5};
            for (int i = 0; i < 4; i++) {
                SectMember m = EndlessHeavens.SECT_MEMBER.get().create(p.serverLevel());
                m.setup(i < 2 ? Sect.IRON_MOUNTAIN : Sect.HUNDRED_HERBS, i % 2 == 0 ? SectMember.Role.DISCIPLE : SectMember.Role.ELDER);
                m.setNoAi(true);
                var pos = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(5)).add(p.getLookAngle().multiply(1, 0, 1).normalize().yRot(-1.57F).scale(side[i]));
                m.moveTo(pos.x, pos.y, pos.z, p.getYRot() + 180, 0);
                m.setYHeadRot(p.getYRot() + 180);
                p.serverLevel().addFreshEntity(m);
            }
            var g = EndlessHeavens.GATE_GUARDIAN.get().create(p.serverLevel());
            var pos = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(7));
            g.moveTo(pos.x, pos.y, pos.z, p.getYRot() + 180, 0);
            g.setYHeadRot(p.getYRot() + 180);
            g.setRealm(Realm.GOLDEN_CORE);
            g.setNoAi(true);
            p.serverLevel().addFreshEntity(g);
        }); });
        step(5, () -> shot(mc, "23_guardian"));
        step(8, () -> mc.setScreen(CultivationScreen.open(0)));
        step(5, () -> shot(mc, "24_golden_core"));
        step(8, () -> mc.setScreen(CultivationScreen.open(3)));
        step(5, () -> shot(mc, "25_reputation"));
        step(10, () -> { mc.setScreen(null); server(mc, SectDialogues::letter); });
        step(5, () -> shot(mc, "26_letter"));
        step(30, () -> { mc.setScreen(null); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); press(GLFW.GLFW_KEY_H); });
        step(5, () -> { log(mc); shot(mc, "27_flight"); });
        step(20, () -> { mc.player.setXRot(55); mc.player.setYRot(mc.player.getYRot() + 70); });
        step(5, () -> shot(mc, "28_flight_front"));
        step(100, () -> server(mc, p -> EndlessHeavens.LOGGER.info("SHOTRUN spirit world problem: {}", ModTests.spiritWorldProblem(p))));
        step(80, () -> { mc.options.setCameraType(CameraType.FIRST_PERSON); server(mc, p -> {
            CultivationLogic.advance(p, Realm.NASCENT_SOUL, 2);
            CultivationLogic.get(p).setRoot(dev.endlessheavens.cultivation.SpiritRoot.FIRE);
            CultivationEvents.fill(p);
            var at = SpiritWorld.gate(p.serverLevel());
            p.teleportTo(p.serverLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 2.5, 0, 0);
        }); });
        step(20, () -> press(GLFW.GLFW_KEY_J));
        step(10, () -> server(mc, p -> p.teleportTo(p.serverLevel(), p.getX() + 1, p.getY() + 1.5, p.getZ() + 5, 170, 20)));
        step(5, () -> shot(mc, "29_soul"));
        step(20, () -> press(GLFW.GLFW_KEY_J));
        step(20, () -> server(mc, p -> {
            CultivationLogic.advance(p, Realm.GOLDEN_CORE, 2);
            Cultivation c = CultivationLogic.get(p);
            CultivationEvents.fill(p);
            Soul.summonFoe(p, c);
        }));
        step(5, () -> shot(mc, "30_inner_demon"));
        step(10, () -> server(mc, p -> {
            p.serverLevel().getEntitiesOfClass(PlayerDouble.class, p.getBoundingBox().inflate(30)).forEach(d -> {
                d.setNoAi(true);
                d.setInvulnerable(false);
                d.hurt(p.damageSources().playerAttack(p), 1e6F);
            });
            CultivationLogic.advance(p, Realm.DOMAIN_LORD, 0);
            CultivationLogic.get(p).assign(0, Technique.DOMAIN);
            CultivationEvents.fill(p);
            p.setXRot(0);
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0, 5);
            spawnRogue(p, Realm.NASCENT_SOUL);
        }));
        step(50, () -> { press(GLFW.GLFW_KEY_R); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); });
        step(5, () -> { log(mc); shot(mc, "31_domain"); });
        step(8, () -> { mc.options.setCameraType(CameraType.FIRST_PERSON); mc.setScreen(CultivationScreen.open(0)); });
        step(5, () -> shot(mc, "32_domain_lord"));
        step(8, () -> mc.setScreen(CultivationScreen.open(3)));
        step(5, () -> shot(mc, "33_six_sects"));
        step(8, () -> mc.setScreen(CultivationScreen.open(2)));
        step(5, () -> shot(mc, "34_techniques"));
        ownSect(mc);
    }

    /** Founds a sect with the real items and builds every hall. */
    private static void ownSect(Minecraft mc) {
        step(120, () -> { mc.setScreen(null); server(mc, p -> {
            SectLogic.leave(p);
            dev.endlessheavens.cultivation.CultivationLogic.get(p).standing.mission = null;
            p.teleportTo(p.server.overworld(), 300.5, -60, 300.5, 0, 30);
            p.server.overworld().setDayTime(3000);
        }); });
        step(20, () -> server(mc, p -> {
            var banner = new net.minecraft.world.item.ItemStack(ModBlocks.SECT_BANNER.get());
            banner.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Hall of Quiet Rain"));
            useOn(p, banner, new net.minecraft.core.BlockPos(300, -61, 304), 0);
            OwnSect s = OwnSects.of(p);
            EndlessHeavens.LOGGER.info("SHOTRUN sect founded: {}", s == null ? null : s.name);
            s.stones = 200;
            for (int i = 0; i < 2; i++) OwnSects.answer(p.server, s, OwnSects.applicant(p.server, s), true);
            Object[][] plans = {{Hall.QUARTERS, 284, 300, 90}, {Hall.TRAINING, 316, 296, -90}, {Hall.LIBRARY, 300, 316, 0}, {Hall.GARDEN, 284, 320, 90}, {Hall.POOL, 318, 318, -90}};
            for (Object[] plan : plans) for (int i = 0; i < 2; i++)
                useOn(p, new net.minecraft.world.item.ItemStack(ModItems.BLUEPRINTS.get((Hall) plan[0]).get()), new net.minecraft.core.BlockPos((int) plan[1], -61, (int) plan[2]), (int) plan[3]);
            EndlessHeavens.LOGGER.info("SHOTRUN halls built: {}", s.halls);
            useOn(p, new net.minecraft.world.item.ItemStack(ModItems.BLUEPRINTS.get(Hall.QUARTERS).get()), new net.minecraft.core.BlockPos(300, -61, 296), 180);
            s.pupils.get(1).job = Pupil.Job.FOLLOW;
            OwnSects.changed(p.server, s);
            OwnSects.tick(p.server, s);
        }));
        step(40, () -> server(mc, p -> p.teleportTo(p.server.overworld(), 302.5, -59, 301.5, 40, 5)));
        step(5, () -> shot(mc, "35_banner"));
        step(10, () -> server(mc, p -> dev.endlessheavens.own.OwnSectDialogues.banner(p, new net.minecraft.core.BlockPos(300, -60, 304))));
        step(5, () -> shot(mc, "36_banner_page"));
        step(10, () -> Network.send(Network.Action.DIALOGUE, 2, 0));
        step(5, () -> shot(mc, "37_halls"));
        step(10, () -> { mc.setScreen(null); server(mc, p -> p.serverLevel().getEntitiesOfClass(dev.endlessheavens.entity.Disciple.class, p.getBoundingBox().inflate(30)).stream().findFirst().ifPresent(d -> dev.endlessheavens.own.OwnSectDialogues.talk(p, d))); });
        step(5, () -> shot(mc, "38_disciple"));
        step(8, () -> mc.setScreen(CultivationScreen.open(3)));
        step(5, () -> shot(mc, "39_own_sect_tab"));
        step(40, () -> { mc.setScreen(null); server(mc, p -> { p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR); p.teleportTo(p.server.overworld(), 300.5, -34, 276, 0, 38); }); });
        step(5, () -> shot(mc, "40_own_sect"));
        step(10, () -> mc.setScreen(new net.minecraft.client.gui.screens.advancements.AdvancementsScreen(mc.player.connection.getAdvancements())));
        step(5, () -> shot(mc, "41_advancements"));
        showroom(mc);
        for (int part = 0; part < 4; part++) { // all building blocks as items
            int first = part * 36;
            step(10, () -> server(mc, p -> {
                p.getInventory().clearContent();
                dev.endlessheavens.block.DecoBlocks.ITEMS.stream().skip(first).limit(36).forEach(i -> p.getInventory().add(new net.minecraft.world.item.ItemStack(i.get())));
            }));
            step(10, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
            step(5, () -> shot(mc, "42_blocks_" + first));
        }
        step(8, () -> { mc.setScreen(null); server(mc, p -> OwnSects.dissolve(p.server.overworld(), OwnSects.of(p))); });
    }

    /** Every piece of furniture in rows, then the signs and blades. */
    private static void showroom(Minecraft mc) {
        var pieces = dev.endlessheavens.block.DecoBlocks.ITEMS.stream().map(i -> ((net.minecraft.world.item.BlockItem) i.get()).getBlock()).toList();
        var furniture = pieces.stream().filter(b -> b instanceof dev.endlessheavens.block.OrnamentBlock || b instanceof dev.endlessheavens.block.PedestalBlock).toList();
        step(40, () -> { mc.setScreen(null); server(mc, p -> {
            var level = p.server.overworld();
            for (int i = 0; i < furniture.size(); i++) level.setBlockAndUpdate(new net.minecraft.core.BlockPos(396 + i % 9 * 4, -60, 400 + i / 9 * 4), furniture.get(i).defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.NORTH));
            int x = 380;
            for (var m : dev.endlessheavens.block.FurnitureBlocks.MONUMENTS.values()) level.setBlockAndUpdate(new net.minecraft.core.BlockPos(x += 6, m.get().shape == dev.endlessheavens.block.MonumentBlock.Shape.SIGN || m.get().shape == dev.endlessheavens.block.MonumentBlock.Shape.FLOATING ? -56 : -60, 340),
                    m.get().defaultBlockState().setValue(dev.endlessheavens.block.MonumentBlock.SIZE, 2).setValue(dev.endlessheavens.block.MonumentBlock.FACING, net.minecraft.core.Direction.NORTH));
            p.teleportTo(level, 402, -55, 394, 0, 38);
        }); });
        step(10, () -> shot(mc, "43_furniture_a"));
        step(10, () -> server(mc, p -> p.teleportTo(p.serverLevel(), 424, -55, 394, 0, 38)));
        step(10, () -> shot(mc, "43_furniture_b"));
        step(10, () -> server(mc, p -> p.teleportTo(p.serverLevel(), 402, -55, 406, 0, 38)));
        step(10, () -> shot(mc, "43_furniture_c"));
        step(10, () -> server(mc, p -> p.teleportTo(p.serverLevel(), 424, -55, 406, 0, 38)));
        step(10, () -> shot(mc, "43_furniture_d"));
        step(20, () -> server(mc, p -> p.teleportTo(p.serverLevel(), 404, -54, 320, 0, 5)));
        step(10, () -> shot(mc, "44_monuments_a"));
        step(20, () -> server(mc, p -> p.teleportTo(p.serverLevel(), 446, -54, 320, 0, 5)));
        step(10, () -> shot(mc, "44_monuments_b"));
    }

    private static void useOn(ServerPlayer p, net.minecraft.world.item.ItemStack stack, net.minecraft.core.BlockPos ground, int yaw) {
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        p.setYRot(yaw);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(ground).add(0, 0.5, 0), net.minecraft.core.Direction.UP, ground, false);
        stack.useOn(new net.minecraft.world.item.context.UseOnContext(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND, stack, hit));
    }

    private static SectMember elder(ServerPlayer p, Sect sect) {
        return p.serverLevel().getEntitiesOfClass(SectMember.class, p.getBoundingBox().inflate(30), m -> m.getSect() == sect && m.getRole() == SectMember.Role.ELDER).getFirst();
    }

    static void spawnRogue(ServerPlayer p, Realm realm) {
        RogueCultivator mob = new RogueCultivator(EndlessHeavens.ROGUE_CULTIVATOR.get(), p.serverLevel());
        var pos = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(3.5));
        mob.moveTo(pos.x, pos.y, pos.z, p.getYRot() + 180, 0);
        mob.setYHeadRot(p.getYRot() + 180);
        mob.setNoAi(true);
        mob.setRealm(realm);
        p.serverLevel().addFreshEntity(mob);
    }
}
