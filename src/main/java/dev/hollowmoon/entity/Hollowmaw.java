package dev.hollowmoon.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/** The many-tailed thing that lived inside the moon. It exists only for the night it came through, and the scene moves it. */
public final class Hollowmaw extends Mob implements MawBody {
	/** What its body is doing. The client animates each from the moment it starts. The last five belong to the fight. */
	public enum Act { FALL, STAND, ROAR, RUN, CLAW, SWEEP, CHARGE, FIRE, BOUND, PROWL, STAB, CROUCH, STAGGER, SUN }

	private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Hollowmaw.class, EntityDataSerializers.INT);
	private Act shown = Act.STAND;
	private int since;

	public Hollowmaw(EntityType<? extends Hollowmaw> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(ACT, Act.FALL.ordinal());
	}

	@Override
	public Act act() {
		return Act.values()[Math.clamp(entityData.get(ACT), 0, Act.values().length - 1)];
	}

	public void act(Act act) {
		entityData.set(ACT, act.ordinal());
	}

	@Override
	public float actAge(float partial) {
		return (tickCount - since + partial) / 20;
	}

	@Override
	public void tick() {
		super.tick();
		if (shown != act()) {
			shown = act();
			since = tickCount;
		}
	}

	@Override
	protected void registerGoals() {
	}

	@Override
	public void travel(net.minecraft.world.phys.Vec3 input) {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 400 * 400;
	}
}
