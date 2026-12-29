package dev.hollowmoon.entity;

import dev.hollowmoon.network.Payloads;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A moth the size of a cart, with a lit lantern in each wing. Showers burning dust on enemies and mends its caller. */
public final class LanternMoth extends Beast {
	public LanternMoth(EntityType<? extends LanternMoth> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	@Override
	protected int act(ServerLevel level, LivingEntity target) {
		Vec3 at = target.position();
		Payloads.broadcast(level, "moth_dust", position().add(0, 0.6, 0), at);
		dev.hollowmoon.combat.ServerScheduler.after(12, () -> {
			if (isAlive()) {
				for (LivingEntity each : foes(level, at, 4.5)) {
					strike(level, each, 8);
					each.igniteForSeconds(4);
				}
			}
		});
		return 45;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		ServerPlayer owner = owner();
		if (owner == null || isRemoved()) {
			return;
		}
		if (tickCount % 80 == 0 && owner.getHealth() < owner.getMaxHealth() && distanceTo(owner) < 24) {
			owner.heal(3);
			Payloads.broadcast(level, "moth_mend", owner.position(), position());
		}
		// Circles above whatever it is minding.
		LivingEntity target = getTarget();
		LivingEntity mind = target == null ? owner : target;
		double turn = tickCount * 0.045;
		Vec3 goal = mind.position().add(Math.cos(turn) * 4.5, 4 + Math.sin(turn * 1.7) * 0.6, Math.sin(turn) * 4.5);
		Vec3 path = goal.subtract(position());
		double speed = Math.min(0.55, path.length() * 0.12);
		Vec3 drift = path.lengthSqr() < 0.01 ? Vec3.ZERO : path.normalize().scale(speed);
		setDeltaMovement(getDeltaMovement().lerp(horizontalCollision ? drift.add(0, 0.3, 0) : drift, 0.2));
		getLookControl().setLookAt(mind);
		if (drift.horizontalDistance() > 0.05) {
			setYRot((float) Math.toDegrees(Math.atan2(-drift.x, drift.z)));
			yBodyRot = getYRot();
		}
	}

	@Override
	public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
		return false;
	}
}
