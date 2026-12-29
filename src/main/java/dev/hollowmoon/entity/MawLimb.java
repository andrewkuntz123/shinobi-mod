package dev.hollowmoon.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A part of the fight that can be broken by itself: a tail hook caught in the stone, or one of the hearts that feed the black sun. */
public final class MawLimb extends Mob {
	private static final EntityDataAccessor<Boolean> HEART = SynchedEntityData.defineId(MawLimb.class, EntityDataSerializers.BOOLEAN);
	private WakingMaw owner;

	public MawLimb(EntityType<? extends MawLimb> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(HEART, false);
	}

	void belong(WakingMaw maw, boolean heart) {
		owner = maw;
		entityData.set(HEART, heart);
	}

	public boolean isHeart() {
		return entityData.get(HEART);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && (owner == null || owner.isRemoved())) {
			discard();
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return super.hurtServer(level, source, owner == null ? damage : owner.shared(damage));
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (owner != null && level() instanceof ServerLevel level) {
			owner.broken(level, this);
		}
		discard();
	}

	@Override
	protected void registerGoals() {
	}

	@Override
	public void travel(Vec3 input) {
	}

	@Override
	public void push(double x, double y, double z) {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}
}
