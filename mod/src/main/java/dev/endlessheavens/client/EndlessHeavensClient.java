package dev.endlessheavens.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.network.Network.ActionPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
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
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@Mod(value = EndlessHeavens.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = EndlessHeavens.MODID, value = Dist.CLIENT)
public class EndlessHeavensClient {
    private static final KeyMapping MEDITATE = key("meditate", GLFW.GLFW_KEY_V);
    private static final KeyMapping QI_PALM = key("qi_palm", GLFW.GLFW_KEY_R);
    private static final KeyMapping BREAKTHROUGH = key("breakthrough", GLFW.GLFW_KEY_B);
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
        event.register(QI_PALM);
        event.register(BREAKTHROUGH);
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EndlessHeavens.MEDITATION_SEAT.get(), NoopRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.ROGUE_CULTIVATOR.get(), RogueCultivatorRenderer::new);
    }

    @SubscribeEvent
    static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(EndlessHeavens.id("cultivation"), CultivationHud::render);
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) return;
        send(MEDITATE, ActionPayload.MEDITATE);
        send(QI_PALM, ActionPayload.QI_PALM);
        send(BREAKTHROUGH, ActionPayload.BREAKTHROUGH);
    }

    private static void send(KeyMapping key, int action) {
        boolean pressed = false;
        while (key.consumeClick()) pressed = true;
        if (pressed) PacketDistributor.sendToServer(new ActionPayload(action));
    }

    /** Shows a cultivator's realm, or "???" if it is above yours. */
    @SubscribeEvent
    static void onNameTag(RenderNameTagEvent event) {
        var player = Minecraft.getInstance().player;
        if (player == null || !(event.getEntity() instanceof RogueCultivator enemy)) return;
        if (enemy.isInvisible() || enemy.distanceToSqr(player) > NAME_TAG_RANGE * NAME_TAG_RANGE) return;
        boolean hidden = enemy.getRealm().ordinal() > Realm.of(player).ordinal();
        Component realm = hidden ? Component.literal("???").withStyle(ChatFormatting.RED) : enemy.getRealm().displayName();
        event.setContent(Component.empty().append(enemy.getName()).append(" [").append(realm).append("]"));
        event.setCanRender(TriState.TRUE);
    }
}
