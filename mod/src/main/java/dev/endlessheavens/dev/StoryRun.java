package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.*;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.client.screen.CultivationScreen;
import dev.endlessheavens.cultivation.Birth;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.story.Saga;
import dev.endlessheavens.story.StoryLogic;
import dev.endlessheavens.world.Settlement;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** Begins a random life and plays part of the story in the real world: who comes, what they say, a fight, an attack, the chronicle. */
final class StoryRun {
    private static final String[] LOOKS = {"stranger", "court_agent", "regent", "young_master", "house_guard", "steward", "bandit_chief", "storyteller", "elder", "healer", "pedlar", "herald", "lamplighter", "beggar", "innkeeper", "challenger", "orphan", "fortune_teller"};

    private static void look(ServerPlayer p) {
        Saga s = CultivationLogic.get(p).saga;
        EndlessHeavens.LOGGER.info("SHOTRUN story: actor {}, fight {}, goal {}, tasks {}, renown {}, marks {}", s.actor != null, s.fight != null, s.goal, s.tasks.size(), s.renown, s.marks);
    }

    private static Citizen actor(ServerPlayer p) {
        Saga s = CultivationLogic.get(p).saga;
        return s.actor != null && p.serverLevel().getEntity(s.actor) instanceof Citizen c ? c : null;
    }

    private static void face(ServerPlayer p) {
        Citizen c = actor(p);
        if (c == null) return;
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, c.getEyePosition());
    }

    /** A scene from the approach to the page after the answer. */
    private static void scene(Minecraft mc, String id, int answer, int stones) {
        step(120, () -> {
            mc.setScreen(null);
            server(mc, p -> {
                if (stones > 0) p.getInventory().add(new net.minecraft.world.item.ItemStack(dev.endlessheavens.item.ModItems.SPIRIT_STONE.get(), stones));
                StoryLogic.play(p, id);
            });
        });
        step(8, () -> server(mc, StoryRun::face));
        step(4, () -> shot(mc, "s_" + id + "_1comes"));
        step(12, () -> server(mc, p -> {
            Citizen c = actor(p);
            if (c == null) EndlessHeavens.LOGGER.error("SHOTRUN nobody came for {}", id);
            else {
                EndlessHeavens.LOGGER.info("SHOTRUN {} came to within {} blocks", id, Math.round(c.distanceTo(p)));
                c.interact(p, InteractionHand.MAIN_HAND);
            }
        }));
        step(4, () -> shot(mc, "s_" + id + "_2talk"));
        step(12, () -> { mc.setScreen(null); server(mc, p -> Dialogue.choose(p, answer)); });
        step(4, () -> shot(mc, "s_" + id + "_3answer"));
    }

    static void plan(Minecraft mc) {
        birthWanted = true;
        for (int i = 0; i < 4; i++) { // four worlds' worth of beginnings
            step(10, () -> server(mc, p -> p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "cultivation birth")));
            step(260, () -> server(mc, p -> {
                Birth b = Birth.random(p.getRandom());
                long start = System.nanoTime();
                dev.endlessheavens.cultivation.Births.begin(p, b.ordinal());
                Settlement here = Settlement.at(p.serverLevel(), p.blockPosition());
                EndlessHeavens.LOGGER.info("SHOTRUN born as {} in {} ({}) at {}, {} ms", b.id(), here == null ? "NOWHERE" : here.name().getString(), here == null ? "" : here.kind(), p.blockPosition().toShortString(), (System.nanoTime() - start) / 1000000);
            }));
        }
        step(10, () -> mc.setScreen(null));
        step(5, () -> shot(mc, "s_0home"));
        step(10, () -> server(mc, p -> {
            Cultivation c = CultivationLogic.get(p);
            c.saga = new Saga();
            p.serverLevel().setDayTime(3000);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        }));
        step(40, () -> { });
        step(60, () -> server(mc, p -> { StoryLogic.hurry(p); look(p); }));
        step(10, () -> server(mc, p -> { look(p); if (actor(p) == null) EndlessHeavens.LOGGER.error("SHOTRUN the story did not begin by itself"); }));
        scene(mc, "stranger", 0, 0);
        scene(mc, "thief", 2, 0);
        step(20, () -> mc.setScreen(null));
        step(5, () -> shot(mc, "s_hud"));
        scene(mc, "young_master", 1, 0);
        step(30, () -> { mc.setScreen(null); server(mc, p -> CultivationLogic.get(p).saga.fight.foes.stream().map(id -> p.serverLevel().getEntity(id)).forEach(e -> p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.getEyePosition()))); });
        step(5, () -> shot(mc, "s_duel"));
        step(40, () -> server(mc, p -> CultivationLogic.get(p).saga.fight.foes.stream().map(id -> p.serverLevel().getEntity(id)).toList().forEach(e -> {
            for (int i = 0; i < 40 && e.isAlive(); i++) {
                e.invulnerableTime = 0;
                p.setHealth(p.getMaxHealth());
                e.hurt(p.damageSources().playerAttack(p), 60);
            }
        })));
        step(5, () -> { server(mc, StoryRun::look); shot(mc, "s_duel_won"); });
        step(40, () -> { mc.setScreen(null); server(mc, p -> CultivationLogic.get(p).set(Realm.QI_AWAKENING, 2)); });
        scene(mc, "tide", 0, 0);
        step(20, () -> mc.setScreen(CultivationScreen.open(4)));
        step(5, () -> shot(mc, "s_page"));
        step(20, () -> { mc.setScreen(null); server(mc, p -> CultivationLogic.get(p).saga.tasks.clear()); });
        scene(mc, "tide", 2, 0);
        step(100, () -> { mc.setScreen(null); server(mc, p -> { p.setHealth(p.getMaxHealth()); p.setInvulnerable(true); StoryLogic.hurry(p); }); });
        step(160, () -> server(mc, p -> { look(p); var f = CultivationLogic.get(p).saga.fight; if (f != null) f.foes.stream().map(id -> p.serverLevel().getEntity(id)).filter(e -> e != null).findFirst().ifPresent(e -> p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.getEyePosition())); }));
        step(5, () -> shot(mc, "s_attack"));
        for (int i = 0; i < 9; i++) step(60, () -> server(mc, p -> {
            var f = CultivationLogic.get(p).saga.fight;
            if (f != null) f.foes.stream().map(id -> p.serverLevel().getEntity(id)).filter(e -> e != null).toList().forEach(e -> { e.invulnerableTime = 0; e.hurt(p.damageSources().playerAttack(p), 5000); });
        }));
        step(5, () -> { server(mc, StoryRun::look); shot(mc, "s_attack_over"); });
        for (String id : new String[] {"ashes", "truth", "lanterns", "banquet", "challenger"}) scene(mc, id, 1, 40);
        step(20, () -> mc.setScreen(CultivationScreen.open(4)));
        step(5, () -> shot(mc, "s_page_later"));
        step(20, () -> mc.screen.mouseScrolled(mc.screen.width * 0.6, mc.screen.height / 2.0, 0, -6));
        step(5, () -> shot(mc, "s_page_scrolled"));
        step(60, () -> {
            mc.setScreen(null);
            server(mc, p -> {
                p.setInvulnerable(true);
                p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                Vec3 at = p.position().add(0, 60, 0);
                p.teleportTo(p.serverLevel(), at.x, at.y, at.z, 0, 8);
                for (int i = 0; i < LOOKS.length; i++) {
                    Citizen c = EndlessHeavens.CITIZEN.get().create(p.serverLevel());
                    c.play(LOOKS[i], Component.literal(LOOKS[i]), p);
                    c.setNoAi(true);
                    c.setNoGravity(true);
                    c.moveTo(at.x + (4 - i % 9) * 1.1, at.y + (i < 9 ? 1.1 : -1.5), at.z + 6, 180, 0);
                    c.setYHeadRot(180);
                    c.setYBodyRot(180);
                    p.serverLevel().addFreshEntity(c);
                }
            });
        });
        step(5, () -> shot(mc, "s_people"));
    }

    private StoryRun() {}
}
