package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.endlessheavens.EndlessHeavens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Legs of the game are one straight piece. Whoever meditates gets knees: every leg is drawn as a thigh and a shin, and so is what is worn on it. */
public final class SeatedLegs {
    private static final int KNEE = 6;
    /** Where thigh and shin point to, for the left leg. The right one is the mirror image, except that its foot rests on the other shin. */
    private static final Vector3f THIGH = new Vector3f(0.6F, 0.06F, -0.8F).normalize(), SHIN = new Vector3f(-1, 0.02F, -0.12F).normalize();
    private static final Vector3f OTHER_THIGH = new Vector3f(-0.66F, 0.03F, -0.7F).normalize(), OTHER_SHIN = new Vector3f(1, -0.42F, 0.1F).normalize();

    /** Whether the player who is being drawn right now sits like that. The game's own legs are hidden then. */
    public static boolean now;

    private SeatedLegs() {}

    public static boolean isSeated(Entity e) { return e.getVehicle() != null && e.getVehicle().getType() == EndlessHeavens.MEDITATION_SEAT.get(); }

    /** Goes to one half of a leg. Afterwards everything can be drawn as if the leg were straight. */
    static void bend(PoseStack pose, ModelPart hip, boolean left, boolean shin) {
        Vector3f y = left ? THIGH : OTHER_THIGH, d = left ? SHIN : OTHER_SHIN;
        Vector3f z = new Vector3f(d).fma(-d.dot(y), y).normalize(), x = new Vector3f(y).cross(z);
        pose.translate(hip.x / 16, hip.y / 16, hip.z / 16);
        pose.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(x, y, z)));
        if (!shin) return;
        pose.translate(0, KNEE / 16F, 0);
        pose.mulPose(Axis.XP.rotation((float) Math.acos(d.dot(y))));
        pose.translate(0, -KNEE / 16F, 0);
    }

    /** The bare legs, or trousers, of the skin, and armor that is not from this mod. */
    static void draw(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, ModelPart right, ModelPart left) {
        int overlay = LivingEntityRenderer.getOverlayCoords(p, 0);
        if (!p.isInvisible()) {
            VertexConsumer skin = buffers.getBuffer(RenderType.entityTranslucent(p.getSkin().texture()));
            leg(pose, skin, right, false, 0, 16, 64, 64, 0, false, light, overlay, -1);
            leg(pose, skin, left, true, 16, 48, 64, 64, 0, false, light, overlay, -1);
            if (!covers(p, EquipmentSlot.LEGS) && !covers(p, EquipmentSlot.FEET)) {
                if (p.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG)) leg(pose, skin, right, false, 0, 32, 64, 64, 0.25F, false, light, overlay, -1);
                if (p.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG)) leg(pose, skin, left, true, 0, 48, 64, 64, 0.25F, false, light, overlay, -1);
            }
        }
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = p.getItemBySlot(slot);
            if (!(stack.getItem() instanceof ArmorItem a) || a.getEquipmentSlot() != slot || covers(p, slot)) continue;
            boolean inner = slot == EquipmentSlot.LEGS;
            float grow = inner ? 0.4F : 0.9F;
            var how = IClientItemExtensions.of(stack);
            var layers = a.getMaterial().value().layers();
            for (int i = 0; i < layers.size(); i++) {
                int color = how.getArmorLayerTintColor(stack, p, layers.get(i), i, how.getDefaultDyeColor(stack));
                if (color != 0) both(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(ClientHooks.getArmorTexture(p, stack, layers.get(i), inner, slot))), right, left, grow, light, color);
            }
            var trim = stack.get(DataComponents.TRIM);
            if (trim != null) both(pose, Minecraft.getInstance().getModelManager().getAtlas(Sheets.ARMOR_TRIMS_SHEET).getSprite(inner ? trim.innerTexture(a.getMaterial()) : trim.outerTexture(a.getMaterial()))
                    .wrap(buffers.getBuffer(Sheets.armorTrimsSheet(trim.pattern().value().decal()))), right, left, grow, light, -1);
            if (stack.hasFoil()) both(pose, buffers.getBuffer(RenderType.armorEntityGlint()), right, left, grow, light, -1);
        }
    }

    private static boolean covers(AbstractClientPlayer p, EquipmentSlot slot) {
        var item = p.getItemBySlot(slot).getItem();
        return item instanceof ArmorItem && BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(EndlessHeavens.MODID);
    }

    private static void both(PoseStack pose, VertexConsumer out, ModelPart right, ModelPart left, float grow, int light, int color) {
        leg(pose, out, right, false, 0, 16, 64, 32, grow, false, light, OverlayTexture.NO_OVERLAY, color);
        leg(pose, out, left, true, 0, 16, 64, 32, grow, true, light, OverlayTexture.NO_OVERLAY, color);
    }

    private static void leg(PoseStack pose, VertexConsumer out, ModelPart hip, boolean left, int u, int v, int wide, int high, float grow, boolean mirror, int light, int overlay, int color) {
        for (int half = 0; half < 2; half++) {
            pose.pushPose();
            bend(pose, hip, left, half == 1);
            // Both reach a little beyond the knee, so that it is closed
            box(pose.last(), out, u, v, wide, high, half == 0 ? 0 : KNEE - 1.5F, half == 0 ? KNEE + 1.5F : 12, half == 0, grow, mirror, light, overlay, color);
            pose.popPose();
        }
    }

    /** A part of a leg between two heights, with the same picture as on the straight one. */
    private static void box(PoseStack.Pose pose, VertexConsumer out, int u, int v, float wide, float high, float from, float to, boolean thigh, float grow, boolean mirror, int light, int overlay, int color) {
        float a = -2 - grow, b = 2 + grow, top = thigh ? from - grow : from, low = thigh ? to : to + grow;
        float v0 = v + 4 + from, v1 = v + 4 + to;
        float[][] side = { // x and z of both edges, where they are on the picture, and where the side looks to
                {b, a, a, a, u + 8, u + 4, 0, -1}, {a, a, a, b, u + 4, u, -1, 0}, {b, b, b, a, u + 12, u + 8, 1, 0}, {a, b, b, b, u + 16, u + 12, 0, 1}};
        for (int i = 0; i < 4; i++) {
            float[] s = side[i], tex = mirror && s[6] != 0 ? side[3 - i] : s; // mirrored, left and right swap their pictures
            float u0 = mirror ? tex[5] : tex[4], u1 = mirror ? tex[4] : tex[5];
            quad(pose, out, new float[] {s[0], top, s[1], s[2], top, s[3], s[2], low, s[3], s[0], low, s[1]}, new float[] {u0, v0, u1, v0, u1, v1, u0, v1}, wide, high, s[6], 0, s[7], light, overlay, color);
        }
        float sole = thigh ? u + 4 : u + 8; // the knee shows the same cloth as the leg around it
        quad(pose, out, new float[] {a, top, a, b, top, a, b, top, b, a, top, b}, thigh ? new float[] {u + 4, v + 4, u + 8, v + 4, u + 8, v, u + 4, v} : new float[] {u + 4, v0, u + 8, v0, u + 8, v0 + 4, u + 4, v0 + 4}, wide, high, 0, -1, 0, light, overlay, color);
        quad(pose, out, new float[] {b, low, a, a, low, a, a, low, b, b, low, b}, thigh ? new float[] {sole + 4, v1, sole, v1, sole, v1 - 4, sole + 4, v1 - 4} : new float[] {sole + 4, v + 4, sole, v + 4, sole, v, sole + 4, v}, wide, high, 0, 1, 0, light, overlay, color);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer out, float[] at, float[] uv, float wide, float high, float nx, float ny, float nz, int light, int overlay, int color) {
        for (int i = 0; i < 4; i++) out.addVertex(pose, at[i * 3] / 16, at[i * 3 + 1] / 16, at[i * 3 + 2] / 16).setColor(color).setUv(uv[i * 2] / wide, uv[i * 2 + 1] / high).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
