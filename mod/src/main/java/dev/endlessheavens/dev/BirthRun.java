package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.*;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.client.screen.BirthScreen;
import dev.endlessheavens.client.screen.CultivationScreen;
import dev.endlessheavens.cultivation.Birth;
import dev.endlessheavens.cultivation.Births;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.world.Settlement;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

/** Is born a few times and looks around: the choice, the story, the family, the chronicle. */
final class BirthRun {
    static void plan(Minecraft mc) {
        birthWanted = true;
        String only = System.getProperty("endlessheavens.only", "");
        step(60, () -> EndlessHeavens.LOGGER.info("SHOTRUN birth screen by itself: {}", mc.screen instanceof BirthScreen));
        for (Birth b : new Birth[] {Birth.FARMER, Birth.CLAN}) {
            step(5, () -> mc.setScreen(new BirthScreen(b)));
            step(5, () -> shot(mc, "b_choice_" + b.id()));
        }
        step(10, () -> mc.setScreen(null));
        for (Birth b : Birth.values()) {
            if (!only.contains(b.id())) continue;
            step(20, () -> server(mc, p -> p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "cultivation birth")));
            step(500, () -> {
                mc.setScreen(null);
                server(mc, p -> {
                    long start = System.nanoTime();
                    Births.begin(p, b.ordinal());
                    Settlement here = Settlement.at(p.serverLevel(), p.blockPosition());
                    EndlessHeavens.LOGGER.info("SHOTRUN born as {} in {} ({}) at {}, {} ms, items {}", b.id(), here == null ? "NOWHERE" : here.name().getString(), here == null ? "" : here.kind(), p.blockPosition().toShortString(), (System.nanoTime() - start) / 1000000, p.getInventory().items.stream().filter(i -> !i.isEmpty()).count());
                });
            });
            step(5, () -> shot(mc, "b_" + b.id() + "_1story"));
            step(20, () -> mc.setScreen(null));
            step(5, () -> shot(mc, "b_" + b.id() + "_2home"));
            step(20, () -> server(mc, p -> p.serverLevel().getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(20), c -> c.birth().equals(b.id())).stream().findFirst()
                    .ifPresentOrElse(c -> { c.moveTo(p.position().add(p.getLookAngle().scale(2))); c.interact(p, InteractionHand.MAIN_HAND); }, () -> EndlessHeavens.LOGGER.error("SHOTRUN no family for {}", b.id()))));
            step(5, () -> shot(mc, "b_" + b.id() + "_3family"));
            step(10, () -> mc.setScreen(null));
            step(20, () -> server(mc, p -> {
                Settlement here = Settlement.at(p.serverLevel(), p.blockPosition());
                if (here != null) dev.endlessheavens.network.Network.send(p, new dev.endlessheavens.network.Network.StoryPayload(here.name(), here.line(), here.history()));
            }));
            step(5, () -> shot(mc, "b_" + b.id() + "_4chronicle"));
            step(10, () -> mc.setScreen(CultivationScreen.open(0)));
            step(5, () -> shot(mc, "b_" + b.id() + "_5overview"));
            step(10, () -> mc.setScreen(null));
            step(40, () -> server(mc, p -> {
                long start = System.nanoTime();
                var next = Settlement.track(p);
                EndlessHeavens.LOGGER.info("SHOTRUN next city: {}, {} ms", next == null ? "NOWHERE" : next.getString(), (System.nanoTime() - start) / 1000000);
            }));
        }
    }
}
