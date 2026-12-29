package dev.endlessheavens.mixin;

import dev.endlessheavens.client.SeatedLegs;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Trousers and boots of those who meditate are drawn with knees instead. */
@Mixin(HumanoidArmorLayer.class)
abstract class HumanoidArmorLayerMixin {
    @Inject(method = "setPartVisibility", at = @At("TAIL"))
    private void endlessheavens$hideLegs(HumanoidModel<?> model, EquipmentSlot slot, CallbackInfo info) {
        if (SeatedLegs.now) model.rightLeg.visible = model.leftLeg.visible = false;
    }
}
