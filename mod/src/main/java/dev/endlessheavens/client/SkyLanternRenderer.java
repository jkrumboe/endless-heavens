package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.endlessheavens.city.SkyLantern;
import dev.endlessheavens.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the item, glowing and swaying. */
public class SkyLanternRenderer extends EntityRenderer<SkyLantern> {
    private ItemStack stack;

    public SkyLanternRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(SkyLantern e) { return InventoryMenu.BLOCK_ATLAS; }

    @Override
    public void render(SkyLantern e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (stack == null) stack = new ItemStack(ModItems.SKY_LANTERN.get());
        float time = e.tickCount + partial, size = Math.min(1, time / 14) * Math.clamp((SkyLantern.LIFE - time) / 60, 0.01F, 1);
        pose.pushPose();
        pose.translate(0, 0.5, 0);
        pose.mulPose(Axis.YP.rotationDegrees(e.getYRot() + time * 0.4F));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.05F) * 5));
        pose.scale(size, size, size);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), 0);
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }
}
