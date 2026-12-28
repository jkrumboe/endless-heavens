package dev.endlessheavens.city;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.item.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A paper lantern that carries a wish into the sky until its flame goes out. */
public class SkyLantern extends Entity {
    public static final int LIFE = 900;

    public SkyLantern(EntityType<? extends SkyLantern> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static SkyLantern release(ServerLevel level, double x, double y, double z) {
        SkyLantern l = new SkyLantern(EndlessHeavens.SKY_LANTERN.get(), level);
        l.setPos(x, y, z);
        l.setYRot(level.random.nextFloat() * 360);
        level.addFreshEntity(l);
        level.playSound(null, x, y, z, SoundEvents.FIRECHARGE_USE, SoundSource.AMBIENT, 0.25F, 1.6F);
        return l;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override
    public boolean isPickable() { return false; }
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 160 * 160; }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > LIFE) {
            discard();
            return;
        }
        double t = (tickCount + getId() * 37) * 0.02, rise = Math.min(0.055, tickCount * 0.0012);
        setDeltaMovement(new Vec3(Mth.sin((float) t) * 0.018 + 0.008, rise, Mth.cos((float) t * 0.7F) * 0.018));
        move(MoverType.SELF, getDeltaMovement());
    }

    /** Set free on the ground, with the flame already burning. */
    public static class LanternItem extends Item {
        public LanternItem(Properties properties) { super(properties); }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            if (c.getLevel() instanceof ServerLevel level) {
                Vec3 at = c.getClickLocation();
                release(level, at.x, at.y + 0.1, at.z);
                c.getItemInHand().consume(1, c.getPlayer());
            }
            return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
        }

        @Override
        public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext context, java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
            lines.add(net.minecraft.network.chat.Component.translatable(getDescriptionId() + ".text").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }
}
