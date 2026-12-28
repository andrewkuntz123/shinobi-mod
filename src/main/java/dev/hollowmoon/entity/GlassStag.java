package dev.hollowmoon.entity;

import dev.hollowmoon.combat.ServerScheduler;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.progression.Progression;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** First boss. Charges, shatters the ground around it, and below half health calls falling glass. */
public final class GlassStag extends Monster {
	private final ServerBossEvent bar = new ServerBossEvent(getUUID(), getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
	private int nextMove = 60;
	private int charging;

	public GlassStag(EntityType<? extends GlassStag> type, Level level) {
		super(type, level);
		setPersistenceRequired();
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		bar.setProgress(getHealth() / getMaxHealth());
		if (charging > 0) {
			charging--;
			strike(level, getBoundingBox().inflate(1.2), 12, 1.3);
		}
		LivingEntity target = getTarget();
		if (target == null || --nextMove > 0) {
			return;
		}
		boolean enraged = getHealth() < getMaxHealth() / 2;
		nextMove = enraged ? 55 : 85;
		int choice = getRandom().nextInt(enraged ? 3 : 2);
		if (choice == 0) {
			Vec3 way = target.position().subtract(position()).multiply(1, 0, 1).normalize();
			Payloads.broadcast(level, "warning", target.position().add(0, 0.2, 0), Vec3.ZERO);
			ServerScheduler.after(14, () -> {
				if (isAlive()) {
					setDeltaMovement(way.x * 2.1, 0.25, way.z * 2.1);
					charging = 16;
				}
			});
		} else if (choice == 1) {
			shatter(level, position(), 8, 11);
		} else {
			for (int i = 0; i < 6; i++) {
				int wait = i * 8;
				ServerScheduler.after(wait + 1, () -> {
					if (isAlive() && target.isAlive()) {
						shatter(level, target.position().add((getRandom().nextDouble() - 0.5) * 5, 0, (getRandom().nextDouble() - 0.5) * 5), 3.5, 9);
					}
				});
			}
		}
	}

	/** The ring shows for a full second before anything hurts. */
	private void shatter(ServerLevel level, Vec3 at, double radius, float damage) {
		Payloads.broadcast(level, "glass_burst", at, new Vec3(radius, 0, 0));
		ServerScheduler.after(20, () -> {
			if (isAlive()) {
				strike(level, AABB.ofSize(at.add(0, 1.5, 0), radius * 2, 4, radius * 2), damage, 0.8);
			}
		});
	}

	private void strike(ServerLevel level, AABB area, float damage, double force) {
		for (Player player : level.getEntitiesOfClass(Player.class, area, LivingEntity::isAlive)) {
			if (player.hurtServer(level, level.damageSources().mobAttack(this), damage)) {
				Vec3 away = player.position().subtract(position()).multiply(1, 0, 1).normalize();
				player.push(away.x * force, 0.4, away.z * force);
				player.syncVelocity = true;
			}
		}
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (level() instanceof ServerLevel level) {
			Payloads.broadcast(level, "moonfall_echo", position(), Vec3.ZERO);
			level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(48)).forEach(player -> Progression.award(player, 300));
		}
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		bar.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		bar.removePlayer(player);
	}
}
