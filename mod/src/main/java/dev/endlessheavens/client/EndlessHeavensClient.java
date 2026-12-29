package dev.endlessheavens.client;

import dev.endlessheavens.client.screen.ShopScreen;
import dev.endlessheavens.block.FurnitureBlocks;
import com.mojang.blaze3d.platform.InputConstants;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.client.model.BeastModel;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.client.screen.DialogueScreen;
import dev.endlessheavens.client.screen.MinigameScreen;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import dev.endlessheavens.client.screen.Ui;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.entity.Disciple;
import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.entity.SectMember;
import dev.endlessheavens.item.ModItems;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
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
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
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
    private static final KeyMapping FLY = key("fly", GLFW.GLFW_KEY_H);
    private static final KeyMapping SOUL = key("soul", GLFW.GLFW_KEY_J);
    /** Shows the aura. While sneaking it hides one's strength instead. */
    private static final KeyMapping PRESENCE = key("presence", GLFW.GLFW_KEY_N);
    private static final Map<Integer, dev.endlessheavens.cultivation.Presence.Mode> PRESENCES = new HashMap<>();
    /** Players who are riding a sword, by entity id. */
    private static final Set<Integer> FLYING = new HashSet<>();
    /** Realms of other players, by entity id. */
    private static final Map<Integer, Realm> REALMS = new HashMap<>();
    private static boolean guarding;
    private static final KeyMapping BREAKTHROUGH = key("breakthrough", GLFW.GLFW_KEY_B);
    private static final KeyMapping SCREEN = key("screen", GLFW.GLFW_KEY_K);
    private static final KeyMapping MAP = key("map", GLFW.GLFW_KEY_M);
    private static CreateWorldScreen lastCreateScreen;
    private static final double NAME_TAG_RANGE = 16;

    public EndlessHeavensClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.endlessheavens." + name, InputConstants.Type.KEYSYM, code, "key.categories.endlessheavens");
    }

    /** Only Minecraft's own title screen is replaced, never that of another mod. */
    @SubscribeEvent
    static void titleScreen(net.neoforged.neoforge.client.event.ScreenEvent.Opening event) {
        if (event.getNewScreen() != null && event.getNewScreen().getClass() == net.minecraft.client.gui.screens.TitleScreen.class && dev.endlessheavens.client.screen.HeavenTitleScreen.wanted())
            event.setNewScreen(dev.endlessheavens.client.screen.HeavenTitleScreen.open());
    }

    @SubscribeEvent
    static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(MEDITATE);
        for (KeyMapping key : TECHNIQUES) event.register(key);
        event.register(GUARD);
        event.register(FLY);
        event.register(SOUL);
        event.register(PRESENCE);
        event.register(BREAKTHROUGH);
        event.register(SCREEN);
        event.register(MAP);
    }

    @SubscribeEvent
    static void menus(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) { event.register(dev.endlessheavens.item.RingMenu.TYPE.get(), dev.endlessheavens.client.screen.RingScreen::new); }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EndlessHeavens.MEDITATION_SEAT.get(), NoopRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.CHAIR_SEAT.get(), NoopRenderer::new);
        event.registerBlockEntityRenderer(FurnitureBlocks.MONUMENT_ENTITY.get(), TreasureRenderers.Monument::new);
        event.registerBlockEntityRenderer(FurnitureBlocks.PEDESTAL_ENTITY.get(), TreasureRenderers.Pedestal::new);
        event.registerBlockEntityRenderer(FurnitureBlocks.CHEST_ENTITY.get(), Shapes.Chest::new);
        event.registerBlockEntityRenderer(FurnitureBlocks.CHIME_ENTITY.get(), Shapes.Chime::new);
        event.registerBlockEntityRenderer(dev.endlessheavens.block.ModBlocks.GATE_HEART_ENTITY.get(), SealPainter.Heart::new);
        event.registerBlockEntityRenderer(FurnitureBlocks.BOARD_ENTITY.get(), BoardRenderer::new);
        event.registerBlockEntityRenderer(dev.endlessheavens.block.ModBlocks.ARRAY_ENTITY.get(), ArrayRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.SPACE_CRACK.get(), CrackRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.REALM_GATE.get(), RealmGateRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.VEIL.get(), VeilRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.TRAVELLER.get(), TravellerRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.CLAN_MEMBER.get(), c -> new CultivatorRenderer<>(c, dev.endlessheavens.clan.ClanMember::skin));
        event.registerEntityRenderer(EndlessHeavens.SKY_LANTERN.get(), SkyLanternRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.SAMPAN.get(), Shapes.Boats::new);
        event.registerEntityRenderer(EndlessHeavens.DRAGON_BOAT.get(), Shapes.Boats::new);
        event.registerEntityRenderer(EndlessHeavens.STAR_SHIP.get(), Shapes.StarShips::new);
        event.registerEntityRenderer(EndlessHeavens.BONE_CULTIVATOR.get(), BonesRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.QI_PROJECTILE.get(), QiProjectileRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.ROGUE_CULTIVATOR.get(), c -> new CultivatorRenderer<>(c, dev.endlessheavens.entity.RogueCultivator::skin));
        event.registerEntityRenderer(EndlessHeavens.GATE_GUARDIAN.get(), c -> new CultivatorRenderer<>(c, e -> "gate_guardian"));
        event.registerEntityRenderer(EndlessHeavens.PLAYER_DOUBLE.get(), DoubleRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.SKY_DRAGON.get(), DragonRenderer::new);
        event.registerEntityRenderer(EndlessHeavens.MERCHANT.get(), c -> new CultivatorRenderer<>(c, e -> "merchant"));
        event.registerEntityRenderer(EndlessHeavens.CITIZEN.get(), c -> new CultivatorRenderer<>(c, dev.endlessheavens.entity.Citizen::skin));
        event.registerEntityRenderer(EndlessHeavens.DISCIPLE.get(), c -> new CultivatorRenderer<>(c, e -> "disciple_" + (isWoman(e) ? "woman_" : "") + e.color()));
        event.registerEntityRenderer(EndlessHeavens.SECT_MEMBER.get(), c -> new CultivatorRenderer<>(c, EndlessHeavensClient::skin));
        EndlessHeavens.BEASTS.forEach((kind, type) -> event.registerEntityRenderer(type.get(), c -> new BeastRenderer(c, kind)));
    }

    /** One diamond for a disciple, two for an elder, three for whoever rules. */
    private static Component marks(CultivatorMob m) {
        return switch (RankLayer.rank(m)) {
            case NONE -> Component.empty();
            case DISCIPLE -> Component.literal("\u25c6 ").withColor(0xB98A5E);
            case ELDER -> Component.literal("\u25c6\u25c6 ").withColor(0xD5DCE8);
            case MASTER, LORD -> Component.literal("\u25c6\u25c6\u25c6 ").withColor(0xF2C14E);
        };
    }

    private static String skin(SectMember m) { return m.getSect().getSerializedName() + switch (m.getRole()) { case DISCIPLE -> isWoman(m) ? "_woman" : ""; case ELDER -> "_elder"; case MASTER -> "_master"; }; }

    /** Half of all disciples. It never changes for the same person. */
    private static boolean isWoman(CultivatorMob m) { return (m.getUUID().getLeastSignificantBits() & 1) == 0; }

    public static void setFlying(Network.FlightPayload payload) {
        if (payload.flying()) FLYING.add(payload.player());
        else FLYING.remove(payload.player());
    }

    public static void setRealm(Network.RealmPayload payload) { 
        REALMS.put(payload.player(), Realm.byIndex(payload.realm()));
        PRESENCES.put(payload.player(), dev.endlessheavens.cultivation.Presence.Mode.byIndex(payload.presence()));
    }

    public static void ceremony(Network.CeremonyPayload news) { CeremonyHud.show(news); }

    public static void openScroll(dev.endlessheavens.technique.Technique t, net.minecraft.world.InteractionHand hand) { Minecraft.getInstance().setScreen(new dev.endlessheavens.client.screen.ScrollScreen(t, hand)); }

    /** Which picture a scroll or manual has. The order is the one in tools/sigils.py. */
    @SubscribeEvent
    static void onSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        var kind = EndlessHeavens.id("kind");
        event.enqueueWork(() -> {
            for (var item : ModItems.ITEMS.getEntries()) if (ModItems.isCrafted(item.get())) net.minecraft.client.renderer.item.ItemProperties.register(item.get(), EndlessHeavens.id("quality"), (stack, level, user, seed) -> dev.endlessheavens.craft.Quality.of(stack).picture());
            net.minecraft.client.renderer.item.ItemProperties.register(ModItems.BEAST_CORE.get(), kind, (stack, level, user, seed) -> dev.endlessheavens.item.BeastCore.look(stack) / 100F);
            for (var herb : dev.endlessheavens.block.ModBlocks.HERBS) net.minecraft.client.renderer.item.ItemProperties.register(herb.asItem(), EndlessHeavens.id("age"), (stack, level, user, seed) -> dev.endlessheavens.block.HerbBlock.age(stack) / 10F);
            net.minecraft.client.renderer.item.ItemProperties.register(ModItems.TECHNIQUE_SCROLL.get(), kind, (stack, level, user, seed) -> dev.endlessheavens.item.ScrollItem.technique(stack).ordinal() / 100F);
            net.minecraft.client.renderer.item.ItemProperties.register(ModItems.CULTIVATION_MANUAL.get(), kind, (stack, level, user, seed) -> dev.endlessheavens.item.ManualItem.manual(stack).ordinal() / 100F);
        });
    }

    public static void openGuide() { Minecraft.getInstance().setScreen(CultivationScreen.openGuide()); }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        FLYING.clear();
        WAITING.clear();
        CeremonyHud.clear();
        REALMS.clear();
        PRESENCES.clear();
        CeremonyHud.clear();
    }

    /** Draws the sword under the feet of flying cultivators. */
    @SubscribeEvent
    static void onRenderPlayer(RenderPlayerEvent.Post event) {
        if (!FLYING.contains(event.getEntity().getId())) return;
        var pose = event.getPoseStack();
        RelicRenderer.ridden = null;
        sword((net.minecraft.client.player.AbstractClientPlayer) event.getEntity(), event.getPartialTick(), pose, event.getMultiBufferSource(), event.getPackedLight());
    }

    /** A sword that carries somebody is not in the hand at the same time. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    static void beforePlayer(RenderPlayerEvent.Pre event) {
        RelicRenderer.ridden = FLYING.contains(event.getEntity().getId()) ? event.getEntity().getMainHandItem() : null;
        if (!event.isCanceled() && isMeditating(event.getEntity())) event.getPoseStack().translate(0, lift(event.getEntity(), event.getPartialTick()), 0);
    }

    @SubscribeEvent
    static void onHand(net.neoforged.neoforge.client.event.RenderHandEvent event) {
        var p = Minecraft.getInstance().player;
        if (p != null && event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND && FLYING.contains(p.getId()) && p.getMainHandItem().getItem() instanceof WeaponItem) event.setCanceled(true);
    }

    /** Nobody sees their own body, but the sword below it. */
    @SubscribeEvent
    static void onWorld(net.neoforged.neoforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() == net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES) RelicMesh.nextFrame();
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.player == null || mc.getCameraEntity() != mc.player
                || event.getCamera().isDetached() || !FLYING.contains(mc.player.getId())) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var at = mc.player.getPosition(partial).subtract(event.getCamera().getPosition());
        var pose = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        sword(mc.player, partial, pose, buffers, mc.getEntityRenderDispatcher().getPackedLightCoords(mc.player, partial));
        pose.popPose();
        buffers.endBatch();
    }

    private static void sword(net.minecraft.client.player.AbstractClientPlayer p, float partial, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        var held = p.getMainHandItem();
        var sword = held.getItem() instanceof WeaponItem ? held : new ItemStack(ModItems.WEAPONS.get(WeaponItem.Kind.SWORD).get());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot)));
        pose.translate(0, -0.08, -0.1);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.ZP.rotationDegrees(45)); // the picture is drawn diagonally
        pose.scale(2.2F, 2.2F, 2.2F);
        Minecraft.getInstance().getItemRenderer().renderStatic(sword, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers, p.level(), 0);
        pose.popPose();
    }

    public static void openMinigame(Network.MinigamePayload game) { Minecraft.getInstance().setScreen(new MinigameScreen(game)); }

    public static void openSeal(Network.UnsealPayload seal) {
        if (Minecraft.getInstance().screen instanceof dev.endlessheavens.client.screen.UnsealScreen s) s.update(seal);
        else if (seal.news() == 0) Minecraft.getInstance().setScreen(new dev.endlessheavens.client.screen.UnsealScreen(seal));
    }
    public static void openMeridian(Network.MeridianPayload payload) { Minecraft.getInstance().setScreen(new dev.endlessheavens.client.screen.MeridianScreen(payload)); }

    /** The great gate looks open to those who have defeated its guardian. */
    public static boolean seesOpenGates() { return Minecraft.getInstance().player != null && dev.endlessheavens.world.Gate.mayPass(Minecraft.getInstance().player); }

    public static void openWorkshop(Network.WorkshopPayload payload) { Minecraft.getInstance().setScreen(new dev.endlessheavens.client.screen.WorkshopScreen(payload)); }
    public static void openCraft(Network.CraftPayload payload) {
        Minecraft.getInstance().setScreen(switch (dev.endlessheavens.craft.Craft.values()[payload.craft()]) {
            case ALCHEMY -> new dev.endlessheavens.client.screen.BrewScreen(payload);
            case SMITHING -> new dev.endlessheavens.client.screen.ForgeScreen(payload);
            case ARRAYS -> new dev.endlessheavens.client.screen.InscribeScreen(payload);
        });
    }

    public static void openBoard(Network.BoardPayload board) {
        if (Minecraft.getInstance().screen instanceof dev.endlessheavens.client.screen.BoardScreen s) s.update(board);
        else if (!dev.endlessheavens.client.screen.BoardScreen.isDismissed(board)) Minecraft.getInstance().setScreen(new dev.endlessheavens.client.screen.BoardScreen(board));
    }

    public static void openShop(Network.ShopPayload shop) {
        if (Minecraft.getInstance().screen instanceof ShopScreen s) s.update(shop);
        else Minecraft.getInstance().setScreen(new ShopScreen(shop));
    }

    public static void openMap(dev.endlessheavens.map.MapNet.MapPayload map) { dev.endlessheavens.client.screen.MapScreen.open(map); }
    public static void mapLand(dev.endlessheavens.map.MapNet.LandPayload land) { dev.endlessheavens.client.screen.MapLand.receive(land); }
    public static void openStory(Network.StoryPayload story) { Minecraft.getInstance().setScreen(new dev.endlessheavens.client.screen.StoryScreen(story)); }
    public static void openBirth() { Minecraft.getInstance().setScreen(new dev.endlessheavens.client.screen.BirthScreen()); }

    public static void openDialogue(Network.DialoguePayload page) { Minecraft.getInstance().setScreen(new DialogueScreen(page)); }

    /** In the Spirit World the clouds lie below the islands. */
    @SubscribeEvent
    static void registerSky(RegisterDimensionSpecialEffectsEvent event) {
        event.register(EndlessHeavens.id("spirit_world"), new DimensionSpecialEffects.OverworldEffects() {
            @Override
            public float getCloudHeight() { return 34; }
        });
        event.register(EndlessHeavens.id("secret_realm"), new HiddenSky());
        event.register(EndlessHeavens.id("star_sea"), new StarSky());
        event.register(EndlessHeavens.id("open_heaven"), new HeavenSky(false));
        event.register(EndlessHeavens.id("inner_world"), new HeavenSky(true));
        // Between the worlds there is no sun, no horizon and no end
        event.register(EndlessHeavens.id("void_rift"), new DimensionSpecialEffects(Float.NaN, false, DimensionSpecialEffects.SkyType.END, true, false) {
            @Override
            public net.minecraft.world.phys.Vec3 getBrightnessDependentFogColor(net.minecraft.world.phys.Vec3 color, float brightness) { return color; }
            @Override
            public boolean isFoggyAt(int x, int y) { return false; }
        });
    }

    /** A small diamond in the corner tells the quality of what was made, even when the picture is tiny. */
    @SubscribeEvent
    static void registerMarks(net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent event) {
        for (var item : ModItems.ITEMS.getEntries()) if (ModItems.isCrafted(item.get())) event.register(item.get(), (g, font, stack, x, y) -> {
            if (item.get() instanceof dev.endlessheavens.craft.Forged f && f.isTreasure()) return false;
            var q = dev.endlessheavens.craft.Quality.of(stack);
            if (q == dev.endlessheavens.craft.Quality.COMMON) return false;
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            for (int i = 0; i < 3; i++) {
                g.fill(x + i, y + 2 - i, x + 5 - i, y + 3 + i, 0xFF100C14);
            }
            for (int i = 0; i < 2; i++) g.fill(x + 1 + i, y + 2 - i, x + 4 - i, y + 3 + i, 0xFF000000 | q.color);
            g.pose().popPose();
            return true;
        });
    }

    @SubscribeEvent
    static void registerModels(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(RankLayer.LAYER, RankLayer::create);
        event.registerLayerDefinition(WomanLayer.LAYER, WomanLayer::create);
        event.registerLayerDefinition(BonesRenderer.LAYER, BonesRenderer::create);
        event.registerLayerDefinition(DragonRenderer.LAYER, DragonRenderer::create);
        for (SpiritBeast.Kind kind : SpiritBeast.Kind.values()) event.registerLayerDefinition(BeastModel.layer(kind), () -> BeastModel.create(kind));
    }

    /** Weapons, armor and giant blades are drawn by RelicRenderer. */
    @SubscribeEvent
    static void registerRelics(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        var how = RelicRenderer.extension();
        ModItems.WEAPONS.values().forEach(i -> event.registerItem(how, i.get()));
        ModItems.ROBES.values().forEach(i -> event.registerItem(how, i.get()));
        ModItems.GUARD.values().forEach(i -> event.registerItem(how, i.get()));
        event.registerItem(how, ModItems.IRON_JIAN.get(), ModItems.IRON_DAO.get(), ModItems.IRON_QIANG.get());
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) if (RelicRenderer.isGreat(item) || RelicRenderer.isTrinket(item)) event.registerItem(how, item);
    }

    @SubscribeEvent
    static void onReload(net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent event) { event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) m -> {
        RelicMesh.forget();
        ArtMesh.forget();
    }); }

    @SubscribeEvent
    static void addGear(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) dress(event.getSkin(skin));
        for (var type : event.getEntityTypes()) dress(event.getRenderer(type));
    }
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void dress(net.minecraft.client.renderer.entity.EntityRenderer<?> r) {
        if (r instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer l && l.getModel() instanceof net.minecraft.client.model.HumanoidModel) l.addLayer(new GearLayer(l));
    }

    @SubscribeEvent
    static void growCrystals(net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult event) { OreModel.wrap(event); }
    @SubscribeEvent
    static void registerShapes(net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional event) { Shapes.register(event); }

    /** New worlds start on the Jianghu world type. It can still be changed on the World tab. */
    @SubscribeEvent
    static void onCreateWorldScreen(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof CreateWorldScreen screen) || screen == lastCreateScreen) return;
        lastCreateScreen = screen;
        for (var type : screen.getUiState().getNormalPresetList()) {
            if (type.preset() != null && type.preset().is(EndlessHeavens.id("jianghu"))) screen.getUiState().setWorldType(type);
        }
    }

    /** During the ceremony at the testing stone, nothing else is on the screen. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGH)
    static void onLayer(RenderGuiLayerEvent.Pre event) {
        if (CeremonyHud.isActive() && Minecraft.getInstance().screen == null && event.getName().getNamespace().equals("minecraft") && !event.getName().equals(VanillaGuiLayers.CAMERA_OVERLAYS)) event.setCanceled(true);
    }

    /** News about advancements waits until the stone has spoken. */
    private static final java.util.List<net.minecraft.client.gui.components.toasts.Toast> WAITING = new java.util.ArrayList<>();

    @SubscribeEvent
    static void onToast(net.neoforged.neoforge.client.event.ToastAddEvent event) {
        if (!CeremonyHud.isActive()) return;
        WAITING.add(event.getToast());
        event.setCanceled(true);
    }

    @SubscribeEvent
    static void onSystemMessage(net.neoforged.neoforge.client.event.ClientChatReceivedEvent.System event) {
        if (!event.isOverlay()) CeremonyHud.hear(event.getMessage());
        else if (CultivationHud.say(event.getMessage())) event.setCanceled(true);
    }

    /** Above twenty hearts, one bar with a number takes less room than rows of hearts. */
    @SubscribeEvent
    static void onHealthBar(RenderGuiLayerEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.getName().equals(VanillaGuiLayers.PLAYER_HEALTH) || event.isCanceled() || mc.player == null || mc.player.getMaxHealth() <= 40
                || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
        event.setCanceled(true);
        var g = event.getGuiGraphics();
        int x = g.guiWidth() / 2 - 91, y = g.guiHeight() - mc.gui.leftHeight;
        float health = mc.player.getHealth(), max = mc.player.getMaxHealth(), extra = mc.player.getAbsorptionAmount();
        int color = mc.player.hasEffect(MobEffects.POISON) ? 0xFF6E8B2B : mc.player.hasEffect(MobEffects.WITHER) ? 0xFF3A3036 : 0xFFB3262E;
        Component label = Component.literal(Mth.ceil(health) + " / " + Mth.ceil(max) + (extra > 0 ? " +" + Mth.ceil(extra) : ""));
        Ui.bar(g, x, y, 81, 9, health / max, color, null);
        if (extra > 0) g.fill(x, y + 7, x + Math.round(81 * Math.min(1, extra / max)), y + 9, 0xFFE8B84F);
        g.drawCenteredString(mc.font, label, x + 41, y + 1, 0xFFFFFF);
        mc.gui.leftHeight += 11;
    }

    @SubscribeEvent
    static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(EndlessHeavens.id("cultivation"), CultivationHud::render);
        event.registerAboveAll(EndlessHeavens.id("ceremony"), CeremonyHud::render);
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) return;
        if (!WAITING.isEmpty() && !CeremonyHud.isActive()) {
            WAITING.forEach(Minecraft.getInstance().getToasts()::addToast);
            WAITING.clear();
        }
        showAuras(Minecraft.getInstance());
        if (pressed(MEDITATE)) Network.send(Network.Action.MEDITATE, 0, 0);
        for (int i = 0; i < TECHNIQUES.length; i++) if (pressed(TECHNIQUES[i])) Network.send(Network.Action.TECHNIQUE, i, 0);
        if (pressed(SOUL)) Network.send(Network.Action.SOUL, 0, 0);
        if (pressed(PRESENCE)) Network.send(Network.Action.PRESENCE, Minecraft.getInstance().player.isShiftKeyDown() ? 2 : 1, 0);
        if (pressed(FLY)) Network.send(Network.Action.FLY, 0, 0);
        if (GUARD.isDown() != guarding) {
            guarding = GUARD.isDown();
            Network.send(Network.Action.GUARD, guarding ? 1 : 0, 0);
        }
        Minecraft.getInstance().player.getData(EndlessHeavens.CULTIVATION).tickCooldowns();
        if (pressed(BREAKTHROUGH)) Network.send(Network.Action.BREAKTHROUGH, 0, 0);
        if (pressed(MAP)) Network.send(Network.Action.MAP, 0, 0);
        if (pressed(SCREEN)) Minecraft.getInstance().setScreen(Minecraft.getInstance().player.getData(EndlessHeavens.CULTIVATION).isUnborn() ? new dev.endlessheavens.client.screen.BirthScreen() : new CultivationScreen());
    }

    /** Players have an aura too. Your own is only drawn when you can see yourself. */
    private static void showAuras(Minecraft mc) {
        if (mc.isPaused() || mc.level == null) return;
        for (var p : mc.level.players()) {
            if (p.isSpectator() || p.isInvisible() || !p.isAlive()) continue;
            Realm realm = realmOf(p);
            var own = p == mc.player ? p.getData(EndlessHeavens.CULTIVATION) : null;
            var mode = own != null ? own.presence : PRESENCES.getOrDefault(p.getId(), dev.endlessheavens.cultivation.Presence.Mode.PLAIN);
            int color = own != null && own.root() != SpiritRoot.NONE ? own.root().color : realm.color;
            boolean unseen = p == mc.player && mc.options.getCameraType().isFirstPerson();
            if (mode == dev.endlessheavens.cultivation.Presence.Mode.SHOWN) {
                if (!unseen || p.tickCount % 3 == 0) Qi.flare(mc.level, p, realm, color); // from the inside it must not hide everything
                continue;
            }
            if (unseen) continue;
            if (isMeditating(p)) Qi.breath(mc.level, p, realm, realm == Realm.BODY_TEMPERING ? Qi.PALE : color, p.getVehicle().getY() + lift(p, 0));
            if (p.isPassenger() || mode == dev.endlessheavens.cultivation.Presence.Mode.HIDDEN) continue;
            Qi.aura(mc.level, p, realm, SpiritRoot.NONE, false);
        }
    }

    /** For texts: how far the one who reads them has come. */
    public static net.minecraft.world.entity.player.Player me() { return Minecraft.getInstance().player; }
    public static int ownRealm() { return Minecraft.getInstance().player == null ? 0 : Realm.of(Minecraft.getInstance().player).ordinal(); }
    private static Realm realmOf(net.minecraft.world.entity.player.Player p) { return p == Minecraft.getInstance().player ? Realm.of(p) : REALMS.getOrDefault(p.getId(), Realm.BODY_TEMPERING); }
    private static boolean isMeditating(net.minecraft.world.entity.player.Player p) { return p.getVehicle() != null && p.getVehicle().getType() == EndlessHeavens.MEDITATION_SEAT.get(); }
    /** From Golden Core on the ground lets go of those who meditate. */
    private static float lift(net.minecraft.world.entity.player.Player p, float partial) {
        int r = realmOf(p).ordinal();
        return r < Realm.GOLDEN_CORE.ordinal() ? 0 : Math.min(1, (p.tickCount + partial) / 40F) * (0.12F + 0.09F * (r - 2) + 0.05F * Mth.sin((p.tickCount + partial) * 0.055F));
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
    public static boolean isMapKey(int key, int scan) { return MAP.matches(key, scan); }
    public static boolean isScreenKey(int key, int scan) { return SCREEN.matches(key, scan); }

    /** Shows a cultivator's realm, or "???" if it is above yours. */
    @SubscribeEvent
    static void onNameTag(RenderNameTagEvent event) {
        var player = Minecraft.getInstance().player;
        if (player != null && REALMS.get(event.getEntity().getId()) instanceof Realm other && event.getEntity() instanceof net.minecraft.world.entity.player.Player) {
            Component shown = other.ordinal() > Realm.of(player).ordinal() ? Component.literal("???").withStyle(ChatFormatting.RED) : other.displayName();
            event.setContent(Component.empty().append(event.getContent()).append(" [").append(shown).append("]"));
            return;
        }
        if (player == null || !(event.getEntity() instanceof CultivatorMob enemy)) return;
        if (DialogueScreen.drawingPortrait || enemy instanceof SpiritBeast && enemy.isVehicle()) { // nobody reads a name through the back of a rider
            event.setCanRender(TriState.FALSE);
            return;
        }
        if (enemy.isInvisible() || enemy.distanceToSqr(player) > (enemy instanceof dev.endlessheavens.entity.Citizen ? 25 : NAME_TAG_RANGE * NAME_TAG_RANGE)) return;
        boolean hidden = enemy.getRealm().ordinal() > Realm.of(player).ordinal();
        Component realm = hidden ? Component.literal("???").withStyle(ChatFormatting.RED) : enemy.getRealm().displayName();
        if (enemy instanceof SectMember m) { // sect people show whom they serve
            event.setContent(Component.empty().append(marks(m)).append(m.getName().copy().withColor(m.getSect().color)).append(" [").append(realm).append("]"));
            event.setCanRender(TriState.TRUE);
            return;
        }
        Component name = enemy instanceof Citizen c ? Component.empty().append(marks(c)).append(c.getName()) : enemy instanceof Disciple d ? d.getName().copy().withColor(OwnSect.COLORS[d.color()]) : enemy.getName();
        boolean actor = enemy instanceof Citizen c && c.getKind() == Citizen.Kind.ACTOR; // nobody asks people of the story for their realm
        event.setContent(actor ? name : Component.empty().append(name).append(" [").append(realm).append("]"));
        event.setCanRender(TriState.TRUE);
    }
}
