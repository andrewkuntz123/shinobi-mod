package dev.hollowmoon.entity;

import dev.hollowmoon.network.Payloads;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Suzu mends and throws bells; Jiro hits things with a hammer. They follow their squad leader anywhere. */
public final class Squadmate extends Beast {
	public static final String[] NAMES = {"Suzu Arden", "Jiro Fenn"};
	private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(Squadmate.class, EntityDataSerializers.INT);

	public Squadmate(EntityType<? extends Squadmate> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(WHO, 0);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
	}

	public int who() {
		return entityData.get(WHO);
	}

	public void join(ServerPlayer leader, int who) {
		bind(leader);
		entityData.set(WHO, who);
		setCustomName(Component.literal(NAMES[who]));
	}

	@Override
	protected int lifetime() {
		return Integer.MAX_VALUE;
	}

	@Override
	public void leave() {
		if (level() instanceof ServerLevel level && !isRemoved()) {
			level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 18, 0.3, 0.6, 0.3, 0.04);
			discard();
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		ServerPlayer leader = owner();
		if (!isRemoved() && who() == 0 && leader != null && tickCount % 100 == 0 && leader.getHealth() < leader.getMaxHealth() * 0.7F && distanceTo(leader) < 16) {
			leader.heal(4);
			Payloads.broadcast(level, "moth_mend", getEyePosition(), leader.position().add(0, 1, 0));
		}
		if (tickCount % 60 == 0 && getTarget() == null) {
			heal(2);
		}
	}

	@Override
	protected int act(ServerLevel level, LivingEntity target) {
		if (who() == 0) {
			if (!hasLineOfSight(target)) {
				return 10;
			}
			Vec3 way = target.getBoundingBox().getCenter().subtract(getEyePosition()).normalize();
			Payloads.broadcast(level, "needle_fan", getEyePosition(), way);
			dev.hollowmoon.combat.ServerScheduler.after(3, () -> {
				if (isAlive() && target.isAlive()) {
					strike(level, target, 7);
				}
			});
			return 70;
		}
		if (distanceTo(target) > 5) {
			Vec3 way = target.position().subtract(position()).normalize();
			setDeltaMovement(way.x * 0.9, 0.45, way.z * 0.9);
			return 14;
		}
		Vec3 at = target.position();
		Payloads.broadcast(level, "iron_wave", position(), at.subtract(position()).multiply(1, 0, 1).normalize());
		for (LivingEntity foe : foes(level, at, 3.5)) {
			strike(level, foe, 8);
			foe.push(0, 0.5, 0);
			foe.syncVelocity = true;
		}
		return 90;
	}
}
