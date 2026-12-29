package dev.hollowmoon.entity;

import dev.hollowmoon.combat.ServerScheduler;
import dev.hollowmoon.jutsu.Clash;
import dev.hollowmoon.network.Payloads;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Outlaw shinobi. Closes with a dash, and throws a dodgeable ash lance from range. */
public final class AshenRogue extends Monster {
	private int technique = 50;

	public AshenRogue(EntityType<? extends AshenRogue> type, Level level) {
		super(type, level);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
		targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Squadmate.class, true));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		LivingEntity target = getTarget();
		if (target == null || Clash.locked(this) || --technique > 0 || !hasLineOfSight(target)) {
			return;
		}
		technique = 70 + getRandom().nextInt(40);
		if (distanceTo(target) < 6) {
			Vec3 away = target.position().subtract(position()).normalize();
			setDeltaMovement(away.x * 1.1, 0.3, away.z * 1.1);
			return;
		}
		Vec3 mark = target.getBoundingBox().getCenter();
		Payloads.broadcast(level, "warning", mark, Vec3.ZERO);
		Clash.Flight flight = Clash.launch(level, this, getEyePosition(), mark, 16, 1, 0xFFFF6A4D);
		ServerScheduler.after(16, () -> {
			if (isAlive() && !flight.broken()) {
				Payloads.broadcast(level, "ash_lance", getEyePosition(), mark);
				for (Player player : level.getEntitiesOfClass(Player.class, target.getBoundingBox().inflate(6), p -> p.getBoundingBox().getCenter().distanceTo(mark) < 2.4)) {
					player.hurtServer(level, level.damageSources().mobAttack(this), 6);
				}
			}
		});
	}
}
