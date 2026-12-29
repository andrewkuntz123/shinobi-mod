package dev.hollowmoon.jutsu;

import dev.hollowmoon.network.Payloads;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Two aimed techniques that meet head-on lock together. Each side pushes; the loser takes both. */
public final class Clash {
	public static final int LENGTH = 50;
	private static final double REACH = 2.5;
	private static final float STEP = 0.07F;
	private static final List<Shot> SHOTS = new ArrayList<>();
	private static final List<Clash> ACTIVE = new ArrayList<>();

	/** Lets a technique that is already under way be stopped. */
	public static final class Flight {
		private boolean broken;

		public boolean broken() {
			return broken;
		}
	}

	private record Shot(LivingEntity owner, Vec3 from, Vec3 to, long until, float power, int color, Flight flight) {
	}

	private final ServerLevel level;
	private final Shot first;
	private final Shot second;
	private final Map<UUID, Long> pushedAt = new HashMap<>();
	private float balance = 0.5F;
	private int left = LENGTH;

	private Clash(ServerLevel level, Shot first, Shot second) {
		this.level = level;
		this.first = first;
		this.second = second;
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			SHOTS.removeIf(shot -> shot.until < server.getTickCount() || shot.flight.broken);
			ACTIVE.removeIf(Clash::tick);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			SHOTS.clear();
			ACTIVE.clear();
		});
	}

	/** Announces an aimed technique. The flight comes back broken if it ran straight into a clash. */
	public static Flight launch(ServerLevel level, LivingEntity owner, Vec3 from, Vec3 to, int life, float power, int color) {
		Shot shot = new Shot(owner, from, to, level.getServer().getTickCount() + life, power, color, new Flight());
		for (Shot other : SHOTS) {
			if (!other.flight.broken && other.owner.level() == level && hostile(owner, other.owner) && !locked(owner) && !locked(other.owner) && meet(shot, other)) {
				shot.flight.broken = true;
				other.flight.broken = true;
				ACTIVE.add(new Clash(level, other, shot));
				Payloads.broadcast(level, "clash", other.from, from, (long) other.color << 32 | color & 0xFFFFFFFFL);
				return shot.flight;
			}
		}
		SHOTS.add(shot);
		return shot.flight;
	}

	public static boolean locked(LivingEntity entity) {
		return find(entity) != null;
	}

	/** True if this player was in a clash, so the key press belonged to it. */
	public static boolean push(ServerPlayer player) {
		Clash clash = find(player);
		if (clash == null) {
			return false;
		}
		long now = clash.level.getServer().getTickCount();
		// Two ticks between pushes, so an auto-clicker gains nothing over quick fingers.
		if (now - clash.pushedAt.getOrDefault(player.getUUID(), -10L) >= 2) {
			clash.pushedAt.put(player.getUUID(), now);
			boolean isFirst = clash.first.owner == player;
			clash.balance += (isFirst ? STEP : -STEP) * Math.min(1.6F, (isFirst ? clash.first : clash.second).power);
		}
		return true;
	}

	private static Clash find(LivingEntity entity) {
		for (Clash clash : ACTIVE) {
			if (clash.first.owner == entity || clash.second.owner == entity) {
				return clash;
			}
		}
		return null;
	}

	private static boolean hostile(LivingEntity a, LivingEntity b) {
		if (a == b || a.isAlliedTo(b) || !b.isAlive()) {
			return false;
		}
		boolean players = a instanceof ServerPlayer && b instanceof ServerPlayer;
		return players ? ((ServerPlayer) a).canHarmPlayer((ServerPlayer) b) : a instanceof ServerPlayer || b instanceof ServerPlayer;
	}

	private static boolean meet(Shot a, Shot b) {
		Vec3 da = a.to.subtract(a.from);
		Vec3 db = b.to.subtract(b.from);
		if (da.lengthSqr() < 1 || db.lengthSqr() < 1 || da.normalize().dot(db.normalize()) > -0.6) {
			return false;
		}
		for (int i = 0; i <= 24; i++) {
			Vec3 at = a.from.add(da.scale(i / 24.0));
			double along = Math.clamp(at.subtract(b.from).dot(db) / db.lengthSqr(), 0.0, 1.0);
			if (at.distanceTo(b.from.add(db.scale(along))) < REACH) {
				return true;
			}
		}
		return false;
	}

	private boolean tick() {
		LivingEntity a = first.owner;
		LivingEntity b = second.owner;
		if (!a.isAlive() || !b.isAlive() || a.isRemoved() || b.isRemoved() || a.level() != level || b.level() != level) {
			tell(0);
			return true;
		}
		left--;
		if (!(a instanceof ServerPlayer)) {
			balance += 0.009F * first.power;
		}
		if (!(b instanceof ServerPlayer)) {
			balance -= 0.009F * second.power;
		}
		balance = Math.clamp(balance, 0.0F, 1.0F);
		for (LivingEntity side : List.of(a, b)) {
			side.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 5, 9, true, false, false));
		}
		boolean over = left <= 0 || balance <= 0 || balance >= 1;
		tell(over ? 0 : left);
		if (over) {
			finish(balance >= 0.5F ? first : second, balance >= 0.5F ? second : first);
		}
		return over;
	}

	private void tell(int ticks) {
		if (first.owner instanceof ServerPlayer player) {
			Payloads.send(player, new Payloads.ClashState(balance, ticks));
		}
		if (second.owner instanceof ServerPlayer player) {
			Payloads.send(player, new Payloads.ClashState(1 - balance, ticks));
		}
	}

	private void finish(Shot winner, Shot loser) {
		Vec3 at = loser.owner.getBoundingBox().getCenter();
		Vec3 way = at.subtract(winner.owner.getBoundingBox().getCenter());
		way = way.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : way.normalize();
		Payloads.broadcast(level, "clash_end", at, way, (long) winner.color << 32 | loser.color & 0xFFFFFFFFL);
		if (winner.owner instanceof ServerPlayer player) {
			dev.hollowmoon.tutorial.Lesson.CLASH.done(player);
		}
		loser.owner.damageCooldownTime = 0;
		loser.owner.hurtServer(level, level.damageSources().indirectMagic(winner.owner, winner.owner), 14 * Math.min(2.2F, winner.power));
		loser.owner.push(way.x * 1.3, 0.5, way.z * 1.3);
		loser.owner.syncVelocity = true;
	}
}
