package dev.hollowmoon.entity;

import dev.hollowmoon.network.Payloads;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** First boss. Charges, shatters the ground around it, and below half health calls falling glass. */
public final class GlassStag extends Boss {
	private int charging;

	public GlassStag(EntityType<? extends GlassStag> type, Level level) {
		super(type, level, BossEvent.BossBarColor.BLUE);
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
	protected String epithet() {
		return "What the moon dropped, still running";
	}

	@Override
	protected int barColor() {
		return 0xFF9FE8FF;
	}

	@Override
	protected int renown() {
		return 300;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (charging > 0) {
			charging--;
			strike(level, position(), 2.2, 12, 1.3);
		}
	}

	@Override
	protected int act(ServerLevel level, LivingEntity target, boolean enraged) {
		int choice = getRandom().nextInt(enraged ? 3 : 2);
		if (choice == 0) {
			Vec3 way = target.position().subtract(position()).multiply(1, 0, 1).normalize();
			Payloads.broadcast(level, "warning", target.position().add(0, 0.2, 0), Vec3.ZERO);
			later(14, () -> {
				setDeltaMovement(way.x * 2.1, 0.25, way.z * 2.1);
				charging = 16;
			});
		} else if (choice == 1) {
			shatter(level, position(), 8, 11);
		} else {
			for (int i = 0; i < 6; i++) {
				later(i * 8 + 1, () -> shatter(level, target.position().add((getRandom().nextDouble() - 0.5) * 5, 0, (getRandom().nextDouble() - 0.5) * 5), 3.5, 9));
			}
		}
		return enraged ? 55 : 85;
	}
}
