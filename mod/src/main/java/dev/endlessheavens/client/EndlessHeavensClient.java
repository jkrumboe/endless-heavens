package dev.endlessheavens.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.client.model.BeastModel;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.client.screen.DialogueScreen;
import dev.endlessheavens.client.screen.MinigameScreen;
import dev.endlessheavens.entity.SectMember;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.client.screen.CultivationScreen;
import dev.endlessheavens.network.Network;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.util.TriState;
import org.lwjgl.glfw.GLFW;

@Mod(value = EndlessHeavens.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = EndlessHeavens.MODID, value = Dist.CLIENT)
public class EndlessHeavensClient {
    private static final KeyMapping MEDITATE = key("meditate", GLFW.GLFW_KEY_V);
    /** Four technique slots, then the movement skill. */
    public static final KeyMapping[] TECHNIQUES = {key("technique1", GLFW.GLFW_KEY_R), key("technique2", GLFW.GLFW_KEY_G),
            key("technique3", GLFW.GLFW_KEY_X), key("technique4", GLFW.GLFW_KEY_Z), key("movement", GLFW.GLFW_KEY_LEFT_ALT)};
    private static final KeyMapping GUARD = key("guard", GLFW.GLFW_KEY_C);
    private static boolean guarding;
    private static final KeyMapping BREAKTHROUGH = key("breakthrough", GLFW.GLFW_KEY_B);
    private static final KeyMapping SCREEN = key("screen", GLFW.GLFW_KEY_K);
    private static CreateWorldScreen lastCreateScreen;
    private static final double NAME_TAG_RANGE = 16;

    public EndlessHeavensClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.endlessheavens." + name, InputConstants.Type.KEYSYM, code, "key.categories.endlessheavens");
    }

    @SubscribeEvent
    static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(MEDITATE);
        for (KeyMapping key : TECHNIQUES) event.register(key);
        event.register(GUARD);
        event.register(BREAKTHROUGH);
        event.register(SCREEN);
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EndlessHeavens.MEDITATION_SEAT.get(), NoopRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.QI_PROJECTILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.ROGUE_CULTIVATOR.get(), c -> new CultivatorRenderer<>(c, e -> "rogue_cultivator"));
        event.registerEntityRenderer(EndlessHeavens.MERCHANT.get(), c -> new CultivatorRenderer<>(c, e -> "merchant"));
        event.registerEntityRenderer(EndlessHeavens.SECT_MEMBER.get(), c -> new CultivatorRenderer<>(c, EndlessHeavensClient::skin));
        EndlessHeavens.BEASTS.forEach((kind, type) -> event.registerEntityRenderer(type.get(), c -> new BeastRenderer(c, kind)));
    }

    private static String skin(SectMember m) { return m.getSect().getSerializedName() + (m.getRole() == SectMember.Role.DISCIPLE ? "" : "_elder"); }

    public static void openMinigame(Network.MinigamePayload game) { Minecraft.getInstance().setScreen(new MinigameScreen(game)); }

    public static void openDialogue(Network.DialoguePayload page) { Minecraft.getInstance().setScreen(new DialogueScreen(page)); }

    @SubscribeEvent
    static void registerModels(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (SpiritBeast.Kind kind : SpiritBeast.Kind.values()) event.registerLayerDefinition(BeastModel.layer(kind), () -> BeastModel.create(kind));
    }

    /** New worlds start on the Jianghu world type. It can still be changed on the World tab. */
    @SubscribeEvent
    static void onCreateWorldScreen(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof CreateWorldScreen screen) || screen == lastCreateScreen) return;
        lastCreateScreen = screen;
        for (var type : screen.getUiState().getNormalPresetList()) {
            if (type.preset() != null && type.preset().is(EndlessHeavens.id("jianghu"))) screen.getUiState().setWorldType(type);
        }
    }

    @SubscribeEvent
    static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(EndlessHeavens.id("cultivation"), CultivationHud::render);
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) return;
        if (pressed(MEDITATE)) Network.send(Network.Action.MEDITATE, 0, 0);
        for (int i = 0; i < TECHNIQUES.length; i++) if (pressed(TECHNIQUES[i])) Network.send(Network.Action.TECHNIQUE, i, 0);
        if (GUARD.isDown() != guarding) {
            guarding = GUARD.isDown();
            Network.send(Network.Action.GUARD, guarding ? 1 : 0, 0);
        }
        Minecraft.getInstance().player.getData(EndlessHeavens.CULTIVATION).tickCooldowns();
        if (pressed(BREAKTHROUGH)) Network.send(Network.Action.BREAKTHROUGH, 0, 0);
        if (pressed(SCREEN)) Minecraft.getInstance().setScreen(new CultivationScreen());
    }

    private static boolean pressed(KeyMapping key) {
        boolean pressed = false;
        while (key.consumeClick()) pressed = true;
        return pressed;
    }

    /** The key's name, cut down to fit small labels: "Left Alt" becomes "Alt". */
    public static String shortKey(int slot) {
        String name = TECHNIQUES[slot].getTranslatedKeyMessage().getString();
        return name.length() > 4 ? name.substring(name.lastIndexOf(' ') + 1) : name;
    }

    public static boolean isGuarding() { return guarding; }

    /** Lets the screen close with the key that opened it. */
    public static boolean isScreenKey(int key, int scan) { return SCREEN.matches(key, scan); }

    /** Shows a cultivator's realm, or "???" if it is above yours. */
    @SubscribeEvent
    static void onNameTag(RenderNameTagEvent event) {
        var player = Minecraft.getInstance().player;
        if (player == null || !(event.getEntity() instanceof CultivatorMob enemy)) return;
        if (DialogueScreen.drawingPortrait) {
            event.setCanRender(TriState.FALSE);
            return;
        }
        if (enemy.isInvisible() || enemy.distanceToSqr(player) > NAME_TAG_RANGE * NAME_TAG_RANGE) return;
        boolean hidden = enemy.getRealm().ordinal() > Realm.of(player).ordinal();
        Component realm = hidden ? Component.literal("???").withStyle(ChatFormatting.RED) : enemy.getRealm().displayName();
        if (enemy instanceof SectMember m) { // sect people show whom they serve
            event.setContent(Component.empty().append(m.getName().copy().withColor(m.getSect().color)).append(" [").append(realm).append("]"));
            event.setCanRender(TriState.TRUE);
            return;
        }
        event.setContent(Component.empty().append(enemy.getName()).append(" [").append(realm).append("]"));
        event.setCanRender(TriState.TRUE);
    }
}
