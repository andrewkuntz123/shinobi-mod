package dev.hollowmoon.jutsu;

import dev.hollowmoon.combat.ServerScheduler;
import dev.hollowmoon.entity.Beast;
import dev.hollowmoon.entity.SwapLog;
import dev.hollowmoon.network.Payloads;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a technique can see and do while it is being cast. */
public record CastContext(ServerLevel level, ServerPlayer caster, float power, Vec3 eye, Vec3 look, Clash.Flight flight) {
	public CastContext(ServerLevel level, ServerPlayer caster, float power) {
		this(level, caster, power, caster.getEyePosition(), caster.getLookAngle());
	}

	public CastContext(ServerLevel level, ServerPlayer caster, float power, Vec3 eye, Vec3 look) {
		this(level, caster, power, eye, look, new Clash.Flight());
	}

	public CastContext withFlight(Clash.Flight value) {
		return new CastContext(level, caster, power, eye, look, value);
	}

	public Vec3 flatLook() {
		double yaw = Math.toRadians(caster.getYRot());
		return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
	}

	/** First block or creature under the crosshair, or the point at full range. */
	public Vec3 aim(double range) {
		Vec3 from = eye();
		Vec3 to = level.clip(new ClipContext(from, from.add(look().scale(range)), ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE, caster)).getLocation();
		Vec3 best = to;
		double nearest = from.distanceToSqr(to);
		for (LivingEntity target : targets(new AABB(from, to).inflate(1))) {
			Vec3 hit = target.getBoundingBox().inflate(0.4).clip(from, to).orElse(null);
			if (hit != null && from.distanceToSqr(hit) < nearest) {
				nearest = from.distanceToSqr(hit);
				best = target.getBoundingBox().getCenter();
			}
		}
		return best;
	}

	/** The aimed point dropped to the ground below it. */
	public Vec3 groundAim(double range) {
		Vec3 point = aim(range);
		return level.clip(new ClipContext(point.add(0, 0.5, 0), point.add(0, -24, 0), ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE, caster)).getLocation();
	}

	public List<LivingEntity> targets(AABB box) {
		return level.getEntitiesOfClass(LivingEntity.class, box, target -> target != caster && target.isAlive() && !(target instanceof SwapLog) && !(target instanceof Beast beast && beast.belongsTo(caster))
			&& !target.isSpectator() && !caster.isAlliedTo(target)
			&& (!(target instanceof Player player) || caster.canHarmPlayer(player)));
	}

	public List<LivingEntity> near(Vec3 center, double radius) {
		if (radius < 4) {
			dev.hollowmoon.world.Rebuild.shatter(caster, center, radius);
		}
		return targets(AABB.ofSize(center, radius * 2, radius * 2, radius * 2)).stream()
			.filter(target -> target.getBoundingBox().getCenter().distanceTo(center) <= radius + target.getBbWidth()).toList();
	}

	public boolean hurt(LivingEntity target, float amount) {
		target.damageCooldownTime = 0;
		return target.hurtServer(level, level.damageSources().indirectMagic(caster, caster), amount * power);
	}

	public void burst(Vec3 center, double radius, float damage, double force) {
		dev.hollowmoon.world.Rebuild.shatter(caster, center, radius);
		for (LivingEntity target : near(center, radius)) {
			double falloff = 1 - 0.5 * Math.min(1, target.position().distanceTo(center) / radius);
			if (hurt(target, (float) (damage * falloff))) {
				Vec3 away = target.position().subtract(center);
				away = away.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : away.normalize();
				target.push(away.x * force * falloff, 0.35 * force * falloff, away.z * force * falloff);
				target.syncVelocity = true;
			}
		}
	}

	public void after(int ticks, Runnable action) {
		ServerScheduler.after(ticks, () -> {
			if (!caster.isRemoved() && caster.level() == level && !flight.broken()) {
				action.run();
			}
		});
	}

	public void show(String effect, Vec3 origin, Vec3 aim) {
		Payloads.broadcast(level, effect, origin, aim);
	}
}
