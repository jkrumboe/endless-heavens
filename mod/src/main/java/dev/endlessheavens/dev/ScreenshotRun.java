package dev.endlessheavens.dev;

import com.mojang.blaze3d.platform.InputConstants;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.RogueCultivator;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.registries.Registries;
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
    private static boolean started;
    private static int tick;

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        if (!ACTIVE) return;
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (mc.screen == null || mc.getOverlay() != null) return;
            started = true;
            mc.options.pauseOnLostFocus = false;
            mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
            GameRules rules = new GameRules();
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            mc.createWorldOpenFlows().createFreshLevel("shots", new LevelSettings("shots", GameType.SURVIVAL, false,
                            Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT), new WorldOptions(1L, false, false),
                    r -> r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(), mc.screen);
            return;
        }
        if (mc.player == null || mc.level == null || mc.screen != null) return;
        switch (++tick) {
            case 60 -> shot(mc, "1_hud");
            case 65 -> press(GLFW.GLFW_KEY_V);
            case 70 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 130 -> { log(mc); shot(mc, "2_meditating"); }
            case 135 -> { press(GLFW.GLFW_KEY_V); mc.options.setCameraType(CameraType.FIRST_PERSON); }
            case 145 -> server(mc, p -> {
                RogueCultivator mob = new RogueCultivator(EndlessHeavens.ROGUE_CULTIVATOR.get(), p.serverLevel());
                var pos = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(3.5));
                mob.moveTo(pos.x, pos.y, pos.z, p.getYRot() + 180, 0);
                mob.setYHeadRot(p.getYRot() + 180);
                mob.setNoAi(true);
                mob.setRealm(Realm.QI_TRANSFORMATION);
                p.serverLevel().addFreshEntity(mob);
            });
            case 165 -> shot(mc, "3_hidden_realm");
            case 170 -> press(GLFW.GLFW_KEY_R);
            case 174 -> { log(mc); shot(mc, "4_qi_palm"); }
            case 180 -> server(mc, p -> {
                CultivationLogic.advance(p, Realm.QI_AWAKENING, 2);
                Cultivation c = CultivationLogic.get(p);
                c.setProgress(c.requiredProgress());
            });
            case 200 -> { log(mc); press(GLFW.GLFW_KEY_B); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }
            case 243 -> shot(mc, "5_tribulation");
            case 400 -> { log(mc); mc.options.setCameraType(CameraType.FIRST_PERSON); }
            case 405 -> shot(mc, "6_new_realm");
            case 415 -> mc.stop();
            default -> { }
        }
    }

    private static void press(int key) {
        KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(key));
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), m -> { });
    }

    private static void log(Minecraft mc) {
        Cultivation c = mc.player.getData(EndlessHeavens.CULTIVATION);
        EndlessHeavens.LOGGER.info("SHOTRUN tick={} title={} qi={} progress={} health={}/{} riding={}", tick, c.title().getString(),
                c.qi(), c.progress(), mc.player.getHealth(), mc.player.getMaxHealth(), mc.player.isPassenger());
    }
}
