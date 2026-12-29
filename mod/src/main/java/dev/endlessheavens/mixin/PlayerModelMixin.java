package dev.endlessheavens.mixin;

import dev.endlessheavens.EndlessHeavens;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whoever meditates sits cross-legged and upright, with the hands on the knees, and breathes. */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void endlessheavens$sit(LivingEntity e, float walk, float speed, float age, float headYaw, float headPitch, CallbackInfo info) {
        if (e.getVehicle() == null || e.getVehicle().getType() != EndlessHeavens.MEDITATION_SEAT.get()) return;
        PlayerModel<?> m = (PlayerModel<?>) (Object) this;
        float breath = Mth.sin(age * 0.055F);
        m.rightLeg.xRot = m.leftLeg.xRot = -1.42F;
        m.rightLeg.yRot = -0.98F; // the feet lie in front of the body, one over the other
        m.leftLeg.yRot = 0.98F;
        m.rightLeg.zRot = 0.06F;
        m.leftLeg.zRot = -0.06F;
        m.rightLeg.x = -3.8F;
        m.leftLeg.x = 3.8F;
        m.leftLeg.y += 0.35F;
        m.leftLeg.xRot -= 0.14F;
        m.rightArm.xRot = m.leftArm.xRot = -0.72F + 0.03F * breath;
        m.rightArm.yRot = 0.12F;
        m.leftArm.yRot = -0.12F;
        m.rightArm.zRot = 0.24F + 0.02F * breath;
        m.leftArm.zRot = -m.rightArm.zRot;
        m.head.xRot = 0.2F + 0.025F * breath; // the eyes look at nothing
        m.head.yRot = m.head.zRot = 0;
        m.hat.copyFrom(m.head);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftPants.copyFrom(m.leftLeg);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
    }
}
