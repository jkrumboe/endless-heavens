package dev.endlessheavens.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.endlessheavens.EndlessHeavens;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nobody holds anything while they meditate. */
@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"), cancellable = true)
    private void endlessheavens$emptyHands(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity e, float a, float b, float c, float d, float f, float g, CallbackInfo info) {
        if (e.getVehicle() != null && e.getVehicle().getType() == EndlessHeavens.MEDITATION_SEAT.get()) info.cancel();
    }
}
