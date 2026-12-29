package dev.endlessheavens.entity;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.technique.Techniques;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A flying technique. */
public class QiProjectile extends Projectile {
    public static final int WAVE = 0, NEEDLE = 1, SWORD = 2;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(QiProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ELEMENT = SynchedEntityData.defineId(QiProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(QiProjectile.class, EntityDataSerializers.INT);

    @Nullable private Techniques.Cast cast;
    private int pierce;
    private final Set<Integer> alreadyHit = new HashSet<>();

    public QiProjectile(EntityType<? extends QiProjectile> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public void setup(Techniques.Cast cast, int kind, int pierce) {
        this.cast = cast;
        this.pierce = pierce;
        setOwner(cast.user());
        entityData.set(KIND, kind);
        entityData.set(ELEMENT, cast.element().ordinal());
        entityData.set(FORM, cast.mastery());
    }

    /** Somebody has sent it back. */
    public void turn(Techniques.Cast by) {
        cast = new Techniques.Cast(by.user(), by.technique(), cast == null ? by.damage() : cast.damage(), by.element(), by.mastery());
        setOwner(by.user());
        alreadyHit.clear();
        tickCount = 0;
        entityData.set(ELEMENT, by.element().ordinal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, WAVE);
        builder.define(ELEMENT, 0);
        builder.define(FORM, 1);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = getDeltaMovement();
        if (level().isClientSide) {
            trail(motion);
        } else {
            if (cast == null || tickCount > 30) { // unloaded and reloaded, or out of range
                discard();
                return;
            }
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) onHit(hit);
        }
        setPos(position().add(motion));
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return target instanceof LivingEntity living && cast != null && !alreadyHit.contains(target.getId()) && Techniques.canHit(cast.user(), living);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        alreadyHit.add(result.getEntity().getId());
        Techniques.hit(cast, (LivingEntity) result.getEntity());
        if (--pierce <= 0) discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level() instanceof net.minecraft.server.level.ServerLevel level) { // a blade of light breaks on the wall
            Vec3 at = result.getLocation();
            Qi.send(level, Qi.of(Qi.Look.FLARE, color(), isNeedle() ? 0.5F : 1.1F), at.x, at.y + 0.1, at.z, 1, 0, 0, 0, 0);
            Qi.send(level, Qi.of(Qi.Look.MOTE, color(), 0.8F), at.x, at.y + 0.1, at.z, isNeedle() ? 2 : 8, 0.1, 0.1, 0.1, 0.06);
            if (result.getDirection() == net.minecraft.core.Direction.UP) Qi.send(level, Qi.of(Qi.Look.RING, color(), isNeedle() ? 0.7F : 1.4F, 10), at.x, at.y + 0.05, at.z, 1, 0, 0, 0, 0);
        }
        discard();
    }

    /** Thin and straight, a sword too. */
    public boolean isNeedle() { return entityData.get(KIND) != WAVE; }
    /** How well its user knows the technique, 0 to 3. */
    public int form() { return entityData.get(FORM); }
    public boolean isSword() { return entityData.get(KIND) == SWORD; }
    public int color() { return Qi.color(SpiritRoot.values()[entityData.get(ELEMENT)]); }

    /** The blade itself is drawn by the renderer. This is what falls off it. */
    private void trail(Vec3 motion) {
        var particle = Techniques.aura(SpiritRoot.values()[entityData.get(ELEMENT)]);
        if (isNeedle()) {
            level().addParticle(Qi.of(Qi.Look.MOTE, color(), 0.55F + 0.15F * form(), 7 + 2 * form()), getX(), getY() + 0.2, getZ(), 0, 0, 0);
            if (form() >= 3 && tickCount % 2 == 0) level().addParticle(Qi.of(Qi.Look.SPARK, 0xFFE6A0, 0.7F), getX(), getY() + 0.2, getZ(), 0, 0, 0);
            return;
        }
        Vec3 side = motion.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 back = motion.normalize();
        for (int i = 0; i < 2 + 2 * form(); i++) {
            double s = random.nextDouble() * 3 - 1.5;
            Vec3 p = position().add(side.scale(s)).subtract(back.scale(s * s * 0.45 + 0.2));
            level().addParticle(i == 0 ? particle : form() >= 3 && i % 3 == 1 ? Qi.of(Qi.Look.MOTE, 0xFFE6A0, 0.9F, 14) : Qi.of(Qi.Look.WISP, color(), 0.8F, 9), p.x, p.y + 0.25, p.z, motion.x * 0.25, 0, motion.z * 0.25);
        }
    }
}
