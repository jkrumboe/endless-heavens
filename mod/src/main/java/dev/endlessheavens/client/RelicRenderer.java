package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.craft.Forged;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.craft.WeaponSoul;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Draws weapons and armor as real shapes, with what shines around the great ones. */
class RelicRenderer extends BlockEntityWithoutLevelRenderer {
    /** Giant weapons are the treasures of the sects, only larger. */
    private static final Map<String, WeaponItem.Kind> GREAT = Map.of("great_cloud_sword", WeaponItem.Kind.CLOUD_PARTING_SWORD, "great_shadow_fang", WeaponItem.Kind.THOUSAND_NIGHT_FANG, "great_moon_saber", WeaponItem.Kind.MOON_DRINKER,
            "great_mountain_hammer", WeaponItem.Kind.MOUNTAIN_HEART, "great_dawn_sword", WeaponItem.Kind.NINTH_DAWN, "great_iron_sword", WeaponItem.Kind.SWORD);
    private static final float[] PLAIN = {1, 1, 1};
    /** By quality and material, like the pictures from tools/relic.py. */
    private static final float[][][] TINTS = {
            {{.66F, .59F, .52F}, {.58F, .52F, .46F}, {.7F, .68F, .66F}, {.66F, .64F, .62F}, {.5F, .5F, .5F}, {.3F, .3F, .3F}, {.62F, .6F, .58F}},
            {PLAIN, PLAIN, PLAIN, PLAIN, PLAIN, PLAIN, PLAIN},
            {{1.04F, 1.09F, 1.16F}, {1.1F, 1.08F, 1.04F}, PLAIN, PLAIN, PLAIN, PLAIN, PLAIN},
            {{1.16F, 1.12F, 1}, {1.24F, 1.12F, .86F}, PLAIN, {1.1F, 1.08F, 1.02F}, PLAIN, PLAIN, PLAIN}};

    private static final class Shard extends RenderStateShard {
        private Shard() { super("", () -> {}, () -> {}); }
        static final RenderType SOLID = RenderType.create("endlessheavens_relic", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 262144, true, false, RenderType.CompositeState.builder()
                .setShaderState(RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER).setTextureState(new TextureStateShard(EndlessHeavens.id("textures/relic/materials.png"), true, false))
                .setTransparencyState(NO_TRANSPARENCY).setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).createCompositeState(true));
        static final RenderType AURA = RenderType.create("endlessheavens_relic_aura", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 131072, false, true, RenderType.CompositeState.builder()
                .setShaderState(RENDERTYPE_ENERGY_SWIRL_SHADER).setTextureState(new TextureStateShard(EndlessHeavens.id("textures/relic/flow.png"), true, false))
                .setTransparencyState(ADDITIVE_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).createCompositeState(false));
    }

    /** How strong something is, and in which colour it shows. */
    record Might(int color, int grade, boolean awake, Quality quality) {
        static Might of(ItemStack stack) {
            Quality q = Quality.of(stack);
            if (stack.getItem() instanceof Forged f) {
                WeaponSoul s = Forged.soul(stack);
                return f.isTreasure() ? new Might(f.color(), Math.max(2, s.grade()), s.isAwake(), Quality.COMMON) : new Might(f instanceof dev.endlessheavens.craft.RobeItem ? SealPainter.mix(f.color(), WeaponSoul.COLORS[s.grade()], 0.25F) : WeaponSoul.COLORS[s.grade()], s.grade(), s.isAwake(), q);
            }
            WeaponItem.Kind great = GREAT.get(name(stack));
            return great == null ? new Might(0xFFFFFF, 0, false, q) : great.isTreasure() ? new Might(WeaponItem.color(great), 3, false, q) : new Might(0x9FD8FF, 1, false, q);
        }

        RelicMesh.Look look() {
            float light = grade == 0 ? 0 : grade == 1 ? 0.7F : 1;
            return new RelicMesh.Look(TINTS[quality.ordinal()], color, light, switch (quality) { case FLAWED -> 0.25F; case COMMON -> 0.8F; case FINE -> 1.1F; case HEAVENLY -> 1.35F; });
        }
    }

    RelicRenderer() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }

    static IClientItemExtensions extension() {
        return new IClientItemExtensions() {
            private RelicRenderer renderer;
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() { return renderer == null ? renderer = new RelicRenderer() : renderer; }
        };
    }

    /** The weapon under the feet of whoever is being drawn right now. */
    static ItemStack ridden;

    static boolean isGreat(net.minecraft.world.item.Item item) {
        var id = BuiltInRegistries.ITEM.getKey(item);
        return id.getNamespace().equals(EndlessHeavens.MODID) && GREAT.containsKey(id.getPath());
    }
    /** Books, scrolls and pills are one item with many faces. */
    private static String trinket(ItemStack stack, String name) {
        if (stack.getItem() instanceof dev.endlessheavens.item.ManualItem) return "manual_" + dev.endlessheavens.item.ManualItem.manual(stack).name().toLowerCase(java.util.Locale.ROOT);
        if (stack.getItem() instanceof dev.endlessheavens.item.ScrollItem) return "scroll_" + dev.endlessheavens.item.ScrollItem.technique(stack).name().toLowerCase(java.util.Locale.ROOT);
        if (name.endsWith("_pill")) return switch (Quality.of(stack)) { case FINE -> name + "_fine"; case HEAVENLY -> name + "_heavenly"; default -> name; };
        return name;
    }
    /** The small things from tools/trinkets.py. */
    static boolean isTrinket(net.minecraft.world.item.Item item) {
        var id = BuiltInRegistries.ITEM.getKey(item);
        String n = id.getPath();
        return id.getNamespace().equals(EndlessHeavens.MODID) && !(item instanceof net.minecraft.world.item.BlockItem)
                && (n.endsWith("_pill") || n.endsWith("_bath") || n.endsWith("spirit_stone") || n.endsWith("_talisman") || n.endsWith("_badge") || item instanceof dev.endlessheavens.item.RingItem || java.util.Set.of("spatial_stone", "sealing_script", "jade_slip", "handbook", "cultivation_manual", "technique_scroll").contains(n));
    }
    static String name(ItemStack stack) { return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(); }
    static float time() { return Util.getMillis() % 7200000 / 50F; }

    /** Runes that nobody has woken are only scratches. */
    private static RelicMesh.Look quiet(RelicMesh.Look l) {
        if (l.light() > 0) return l;
        float[][] t = l.tint().clone();
        t[RelicMesh.RUNE] = new float[] {.3F, .3F, .34F};
        return new RelicMesh.Look(t, l.glow(), 0, l.shine());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext how, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (stack == ridden && (how == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || how == ItemDisplayContext.THIRD_PERSON_LEFT_HAND)) return;
        String name = name(stack);
        WeaponItem.Kind great = GREAT.get(name);
        boolean blade = great != null || stack.getItem() instanceof WeaponItem || stack.getItem() instanceof net.minecraft.world.item.SwordItem;
        String shape = great == null ? trinket(stack, name) : great.id();
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        if (blade) {
            if (great == null) pose.mulPose(Axis.ZP.rotationDegrees(-45)); // as in the pictures, it points up to the right
            float s = (great == null ? 1.36F : 1) / 16;
            pose.scale(s, s, s);
            pose.translate(0, -8, 0);
        }
        RelicMesh mesh = RelicMesh.get(shape);
        if (!blade) {
            float s = 0.95F / mesh.size;
            pose.scale(s, s, s);
            pose.translate(-mesh.midX, -mesh.midY, -mesh.midZ);
        }
        int form = RelicMesh.form(pose.last(), 16);
        boolean far = form > 0;
        RelicMesh simple = RelicMesh.get(shape, form);
        Might might = Might.of(stack);
        RelicMesh.Look look = quiet(might.look());
        float time = time();
        for (var e : simple.parts.entrySet()) {
            RelicMesh.Part at = mesh.parts.get(e.getKey());
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            RelicMesh.draw(e.getValue(), pose.last(), buffers.getBuffer(Shard.SOLID), look, time, 0, light, overlay);
            pose.popPose();
        }
        float near = how.firstPerson() ? 0.5F : 1; // it must not blind its owner
        for (var e : simple.parts.entrySet()) {
            RelicMesh.Part at = mesh.parts.get(e.getKey());
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            shells(e.getValue(), pose, buffers, might, near, blade ? 1 : 1.3F, time, 0, far);
            pose.popPose();
        }
        if (blade && might.grade >= WeaponSoul.LAST_GRADE && !far) rings(pose, buffers, might, near, time, great != null);
        pose.popPose();
    }

    /** Light that flows over it, more for every grade. */
    static void shells(RelicMesh.Part part, PoseStack pose, MultiBufferSource buffers, Might m, float near, float size, float time, float walk, boolean far) {
        if (m.quality == Quality.HEAVENLY) RelicMesh.aura(part, pose.last(), buffers.getBuffer(Shard.AURA), 0xFFD27A, 0.5F * near, 0.05F * size, time * 0.6F, walk);
        if (m.grade < 2) return;
        float beat = 0.9F + 0.1F * net.minecraft.util.Mth.sin(time * 0.11F);
        RelicMesh.aura(part, pose.last(), buffers.getBuffer(Shard.AURA), m.color, (m.grade == 2 ? 0.75F : 0.95F) * near * beat, 0.14F * size, time, walk);
        if (m.grade >= 3 && !far) RelicMesh.aura(part, pose.last(), buffers.getBuffer(Shard.AURA), m.color, (m.awake ? 0.8F : 0.5F) * near * beat, 0.4F * size, time * 1.7F + 400, walk);
    }

    /** Arrays that turn around the blade where it leaves the hand. */
    private static void rings(PoseStack pose, MultiBufferSource buffers, Might m, float near, float time, boolean great) {
        pose.pushPose();
        pose.translate(0, great ? 5.6F : 5.4F, 0);
        pose.mulPose(Axis.XP.rotationDegrees(90)); // the blade goes through the middle of every ring
        SealPainter.layer(pose, buffers, "ring_2", great ? 3 : 2.3F, 0, time * 1.4F, SealPainter.color(m.color, 0.85F * near));
        if (m.awake || great) {
            SealPainter.layer(pose, buffers, "ring_1", great ? 2.4F : 1.7F, -2.6F - 0.3F * net.minecraft.util.Mth.sin(time * 0.05F), -time * 2, SealPainter.color(m.color, 0.7F * near));
            SealPainter.layer(pose, buffers, "ring_0", great ? 1.8F : 1.2F, -5.2F - 0.4F * net.minecraft.util.Mth.sin(time * 0.05F + 1), time * 2.6F, SealPainter.color(m.color, 0.6F * near));
        }
        pose.popPose();
    }

    /** For clothes that somebody wears: the pose is already at that part of the body. */
    static void worn(ItemStack stack, String part, int cut, PoseStack pose, MultiBufferSource buffers, float walk, int light, int overlay) {
        String name = name(stack);
        int form = RelicMesh.form(pose.last(), 16);
        boolean far = form > 0;
        RelicMesh.Part p = RelicMesh.get(name, form).parts.get(part);
        if (p == null) return;
        p = p.cut(cut);
        if (p.quads == 0) return;
        Might might = Might.of(stack);
        float time = time();
        RelicMesh.draw(p, pose.last(), buffers.getBuffer(Shard.SOLID), quiet(might.look()), time, walk, light, overlay);
        shells(p, pose, buffers, might, 0.75F, 1.2F, time, walk, far);
    }
}
