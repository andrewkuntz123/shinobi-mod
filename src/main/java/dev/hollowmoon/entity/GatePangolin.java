package dev.hollowmoon.entity;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Stone-scaled and patient, with an old village gate growing out of its back. Curls up and rolls through a crowd. */
public final class GatePangolin extends Beast {
	private static final EntityDataAccessor<Boolean> ROLLING = SynchedEntityData.defineId(GatePangolin.class, EntityDataSerializers.BOOLEAN);
	private final Set<LivingEntity> struck = new HashSet<>();
	private int roll;
	private Vec3 way = Vec3.ZERO;

	public GatePangolin(EntityType<? extends GatePangolin> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(ROLLING, false);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, true));
	}

	public boolean isRolling() {
		return entityData.get(ROLLING);
	}

	@Override
	protected int act(ServerLevel level, LivingEntity target) {
		way = target.position().subtract(position()).multiply(1, 0, 1).normalize();
		roll = 24;
		struck.clear();
		entityData.set(ROLLING, true);
		return 110;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (roll <= 0) {
			return;
		}
		setDeltaMovement(way.x * 0.75, getDeltaMovement().y, way.z * 0.75);
		for (LivingEntity target : foes(level, position().add(0, 1, 0), 2.8)) {
			if (struck.add(target)) {
				strike(level, target, 13);
				target.push(way.x * 0.7, 0.6, way.z * 0.7);
				target.syncVelocity = true;
			}
		}
		if (--roll == 0) {
			entityData.set(ROLLING, false);
		}
	}
}
