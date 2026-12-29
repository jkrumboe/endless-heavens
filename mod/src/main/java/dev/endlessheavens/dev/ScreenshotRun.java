package dev.endlessheavens.dev;

import com.mojang.blaze3d.platform.InputConstants;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;

/** Plays through the main features by pressing the real keys, saves screenshots and quits. Run with: gradlew runClientShots */
@EventBusSubscriber(modid = EndlessHeavens.MODID, value = Dist.CLIENT)
public class ScreenshotRun {
    private static final boolean ACTIVE = Boolean.getBoolean("endlessheavens.screenshots");
    /** Tours the Jianghu instead of playing through the mechanics. */
    private static final boolean TOUR = Boolean.getBoolean("endlessheavens.tour");
    /** "host" or "guest": two games that play together over the local network. */
    private static final String MULTI = System.getProperty("endlessheavens.multi", "");
    private static boolean started;
    private static final List<Step> steps = new ArrayList<>();
    private static int next, wait = 60, repeats, asked;
    private static boolean repeat;
    /** Otherwise the question where to be born would get in the way of the script. */
    static boolean birthWanted;

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        if (!ACTIVE) return;
        Minecraft mc = Minecraft.getInstance();
        if (MULTI.equals("guest") && !started) {
            if (mc.screen == null || mc.getOverlay() != null || !MultiRun.hostReady()) return;
            started = true;
            MultiRun.connect(mc);
            return;
        }
        if (System.getProperty("endlessheavens.only", "").equals("title")) {
            if (mc.screen != null && mc.getOverlay() == null) TitleRun.tick(mc);
            return;
        }
        if (!started) {
            if (mc.screen == null || mc.getOverlay() != null) return;
            started = true;
            mc.options.pauseOnLostFocus = false;
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            if (Boolean.getBoolean("endlessheavens.tour")) mc.options.renderDistance().set(15);
            mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
            if (System.getProperty("endlessheavens.only", "").startsWith("old_")) { // a copy of a world from an older version lies there already
                mc.createWorldOpenFlows().openWorld("shots", () -> EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: the old world does not open"));
                return;
            }
            GameRules rules = new GameRules();
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            mc.createWorldOpenFlows().createFreshLevel("shots", new LevelSettings("shots", GameType.SURVIVAL, false,
                            Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT), new WorldOptions(Long.getLong("endlessheavens.seed", 1L), TOUR, false),
                    r -> r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(TOUR ? ResourceKey.create(Registries.WORLD_PRESET, EndlessHeavens.id("jianghu")) : WorldPresets.FLAT).createWorldDimensions(), mc.screen);
            return;
        }
        if (mc.level == null && mc.screen != null && mc.isRunning() && System.getProperty("endlessheavens.only", "").startsWith("old_")) { // the questions before an older world opens
            var buttons = mc.screen.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.Button b && b.active).map(c -> (net.minecraft.client.gui.components.Button) c).toList();
            if (mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen || buttons.size() < 2) return;
            EndlessHeavens.LOGGER.info("SHOTRUN asked: {} {}", mc.screen.getTitle().getString(), buttons.stream().map(b -> b.getMessage().getString()).toList());
            // Only questions that are known get an answer. Anything else, such as a world that is missing, ends the run: its first button may open a browser.
            if (mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen) buttons.get(1).onPress();
            else if (mc.screen instanceof net.minecraft.client.gui.screens.ConfirmScreen && !(mc.screen instanceof net.minecraft.client.gui.screens.ConfirmLinkScreen) && asked++ < 5) buttons.get(0).onPress();
            else { EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: the old world does not open"); mc.stop(); }
            return;
        }
        if (mc.player == null || mc.level == null) return;
        if (mc.screen instanceof dev.endlessheavens.client.screen.BirthScreen && !birthWanted) mc.setScreen(null);
        if (mc.screen instanceof dev.endlessheavens.client.screen.RollScreen && (TOUR || !System.getProperty("endlessheavens.only", "").equals("rituals")) && !System.getProperty("endlessheavens.only", "").matches(".*(birth|story).*")) mc.setScreen(null); // it would cover the pictures
        if (steps.isEmpty()) {
            if (System.getProperty("endlessheavens.only", "").startsWith("poster")) PosterRun.plan(mc, System.getProperty("endlessheavens.only", ""));
            else if (System.getProperty("endlessheavens.only", "").startsWith("speed_")) SpeedRun.plan(mc, System.getProperty("endlessheavens.only", ""));
            else if (System.getProperty("endlessheavens.only", "").matches("(old_)?heaven.*")) HeavenRun.plan(mc, System.getProperty("endlessheavens.only", ""));
            else if (System.getProperty("endlessheavens.only", "").matches("(old_)?star.*")) StarRun.plan(mc, System.getProperty("endlessheavens.only", ""));
            else if (TOUR && System.getProperty("endlessheavens.only", "").contains("birth")) BirthRun.plan(mc);
            else if (TOUR && System.getProperty("endlessheavens.only", "").contains("story")) StoryRun.plan(mc);
            else if (System.getProperty("endlessheavens.only", "").endsWith("relic")) RelicRun.plan(mc);
            else if (System.getProperty("endlessheavens.only", "").startsWith("polish")) PolishRun.plan(mc);
            else if (System.getProperty("endlessheavens.only", "").endsWith("heart")) { if (TOUR) HeartRun.tour(mc); else HeartRun.plan(mc); }
            else if (TOUR && System.getProperty("endlessheavens.only", "").startsWith("wild") || TOUR && System.getProperty("endlessheavens.only", "").equals("old_wild")) WildRun.tour(mc);
            else if (System.getProperty("endlessheavens.only", "").matches("(old_)?travel_.*")) TravelRun.plan(mc, System.getProperty("endlessheavens.only", ""));
            else if (System.getProperty("endlessheavens.only", "").matches("(old_)?secrets")) NewRun.secrets(mc);
            else if (TOUR && System.getProperty("endlessheavens.only", "").matches("(nights|roads|road_life|doors|old_).*")) JianghuRun.plan(mc, System.getProperty("endlessheavens.only", ""));
            else if (TOUR) WorldTour.plan(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("wild")) WildRun.plan(mc);
            else if (MULTI.equals("host")) MultiRun.host(mc);
            else if (MULTI.equals("guest")) MultiRun.guest(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("techniques")) TechniqueGallery.plan(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("tasks")) HeartRun.tasks(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("craft")) CraftRun.plan(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("flight")) RelicRun.flight(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("core")) RitualRun.core(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("clouds")) RitualRun.clouds(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("rituals")) RitualRun.plan(mc);
            else if (System.getProperty("endlessheavens.only", "").contains("homes")) WorldTour.plan(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("clans")) ClanRun.plan(mc);
            else if (System.getProperty("endlessheavens.only", "").startsWith("hidden")) ClanRun.realms(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("skies")) ClanRun.skies(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("citylife")) CityRun.plan(mc);
            else if (System.getProperty("endlessheavens.only", "").startsWith("arrays")) ArrayRun.plan(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("wonders")) WonderRun.plan(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("new")) NewRun.plan(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("newworlds")) NewRun.worlds(mc);
            else if (System.getProperty("endlessheavens.only", "").equals("tombs")) WonderRun.buildings(mc);
            else Walkthrough.plan(mc);
        }
        if (--wait > 0) return;
        if (next >= steps.size()) {
            EndlessHeavens.LOGGER.info("SHOTRUN finished {} steps", next);
            mc.stop();
            next = -100000; // only once
            wait = Integer.MAX_VALUE;
            return;
        }
        Step step = steps.get(next++);
        repeat = false;
        try {
            step.action.run();
        } catch (RuntimeException e) {
            EndlessHeavens.LOGGER.error("SHOTRUN step {} failed", next, e);
        }
        wait = step.waitAfter;
        if (repeat && ++repeats < 1200) next--;
        else {
            if (repeats >= 1200) EndlessHeavens.LOGGER.error("SHOTRUN multi PROBLEM: gave up waiting at step {}", next);
            repeats = 0;
        }
    }

    private record Step(Runnable action, int waitAfter) {}

    /** Adds a step, then waits the given number of ticks. */
    static void step(int waitAfter, Runnable action) { steps.add(new Step(action, waitAfter)); }

    /** Called inside a step: runs the same step once more. Gives up after a minute, when the copies run out. */
    public static void again() { repeat = true; }

    static void press(int key) {
        KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(key));
    }

    static void server(Minecraft mc, Consumer<ServerPlayer> action) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), m -> { });
    }

    static void log(Minecraft mc) {
        Cultivation c = mc.player.getData(EndlessHeavens.CULTIVATION);
        EndlessHeavens.LOGGER.info("SHOTRUN step={} title={} qi={} progress={} health={}/{} riding={}", next, c.title().getString(),
                c.qi(), c.progress(), mc.player.getHealth(), mc.player.getMaxHealth(), mc.player.isPassenger());
    }
}
