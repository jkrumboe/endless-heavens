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
    @org.spongepowered.asm.mixin.Unique
    private static net.minecraft.world.item.Item endlessheavens$ours(LivingEntity e, net.minecraft.world.entity.EquipmentSlot slot) {
        net.minecraft.world.item.Item i = e.getItemBySlot(slot).getItem();
        return i instanceof net.minecraft.world.item.ArmorItem && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(EndlessHeavens.MODID) ? i : null;
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void endlessheavens$sit(LivingEntity e, float walk, float speed, float age, float headYaw, float headPitch, CallbackInfo info) {
        PlayerModel<?> m = (PlayerModel<?>) (Object) this;
        // Armor of this mod lies close to the body. The outer layer of the skin would stick out of it (the game shows it again before every picture)
        if (e instanceof net.minecraft.client.player.AbstractClientPlayer p) {
            net.minecraft.world.item.Item head = endlessheavens$ours(p, net.minecraft.world.entity.EquipmentSlot.HEAD);
            if (head != null && !net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(head).getPath().startsWith("cloud")) m.hat.visible = false; // under a crown one still sees the hair
            if (endlessheavens$ours(p, net.minecraft.world.entity.EquipmentSlot.CHEST) != null) m.jacket.visible = m.leftSleeve.visible = m.rightSleeve.visible = false;
            if (endlessheavens$ours(p, net.minecraft.world.entity.EquipmentSlot.LEGS) != null || endlessheavens$ours(p, net.minecraft.world.entity.EquipmentSlot.FEET) != null) m.leftPants.visible = m.rightPants.visible = false;
        }
        dev.endlessheavens.client.SeatedLegs.now = e instanceof net.minecraft.client.player.AbstractClientPlayer && dev.endlessheavens.client.SeatedLegs.isSeated(e);
        if (!dev.endlessheavens.client.SeatedLegs.now) return;
        float breath = Mth.sin(age * 0.055F);
        m.rightLeg.visible = m.leftLeg.visible = m.rightPants.visible = m.leftPants.visible = false; // GearLayer draws them with knees
        m.rightArm.xRot = m.leftArm.xRot = -0.78F + 0.03F * breath;
        m.rightArm.yRot = 0.12F;
        m.leftArm.yRot = -0.12F;
        m.rightArm.zRot = 0.13F + 0.02F * breath;
        m.leftArm.zRot = -m.rightArm.zRot;
        m.head.xRot = 0.2F + 0.025F * breath; // the eyes look at nothing
        m.head.yRot = m.head.zRot = 0;
        m.hat.copyFrom(m.head);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
    }
}
