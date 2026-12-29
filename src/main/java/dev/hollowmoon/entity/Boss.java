package dev.hollowmoon.entity;

import dev.hollowmoon.combat.ServerScheduler;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.progression.Progression;
import java.util.List;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared boss rules: health bar, attack rhythm, telegraphed area hits, reward, and leaving when nobody fights. */
public abstract class Boss extends Monster {
	private static final int LEAVES_AFTER = 2400;
	private final ServerBossEvent bar;
	private int nextMove = 60;
	private int alone;
	private boolean introduced;

	protected Boss(EntityType<? extends Boss> type, Level level, BossEvent.BossBarColor color) {
		super(type, level);
		bar = new ServerBossEvent(getUUID(), getDisplayName(), color, BossEvent.BossBarOverlay.NOTCHED_10);
		setPersistenceRequired();
	}

	/** Starts one attack and returns the ticks to wait before the next. */
	protected abstract int act(ServerLevel level, LivingEntity target, boolean enraged);

	protected abstract int renown();

	/** The line under the name when the fight begins. */
	protected abstract String epithet();

	protected abstract int barColor();

	/** Whether its name is shown as soon as it sees someone. */
	protected boolean introduces() {
		return true;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		bar.setProgress(getHealth() / getMaxHealth());
		LivingEntity target = getTarget();
		if (target == null || !target.isAlive()) {
			if (++alone > LEAVES_AFTER) {
				discard();
			}
			return;
		}
		alone = 0;
		if (!introduced && introduces()) {
			introduced = true;
			for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(48))) {
				Payloads.send(player, new Payloads.Intro(getType().getDescription().getString(), epithet(), barColor()));
			}
		}
		if (--nextMove <= 0) {
			nextMove = act(level, target, isEnraged());
		}
	}

	/** Waits this long before the next move. */
	protected void rest(int ticks) {
		nextMove = ticks;
	}

	public boolean isEnraged() {
		return getHealth() < getMaxHealth() / 2;
	}

	/** Runs later, but only while the boss still lives. */
	protected void later(int ticks, Runnable action) {
		ServerScheduler.after(ticks, () -> {
			if (isAlive() && !isRemoved()) {
				action.run();
			}
		});
	}

	/** The ring shows for a full second before anything hurts. */
	protected void shatter(ServerLevel level, Vec3 at, double radius, float damage) {
		Payloads.broadcast(level, "glass_burst", at, new Vec3(radius, 0, 0));
		later(20, () -> strike(level, at, radius, damage, 0.8));
	}

	protected void strike(ServerLevel level, Vec3 at, double radius, float damage, double force) {
		for (LivingEntity player : around(level, at, radius)) {
			wound(level, player, at, damage, force);
		}
	}

	protected static List<LivingEntity> around(ServerLevel level, Vec3 at, double radius) {
		return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at.add(0, 1, 0), radius * 2, 7, radius * 2),
			player -> (player instanceof Player || player instanceof Beast) && player.isAlive() && !player.isSpectator() && player.position().subtract(at).horizontalDistance() <= radius);
	}

	protected boolean wound(ServerLevel level, LivingEntity player, Vec3 from, float damage, double force) {
		if (!player.hurtServer(level, level.damageSources().mobAttack(this), damage)) {
			return false;
		}
		Vec3 away = player.position().subtract(from).multiply(1, 0, 1);
		away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
		player.push(away.x * force, 0.4, away.z * force);
		player.syncVelocity = true;
		return true;
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (level() instanceof ServerLevel level) {
			Payloads.broadcast(level, "moonfall_echo", position(), Vec3.ZERO);
			for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(48))) {
				dev.hollowmoon.tutorial.Lesson.BOSS.done(player);
				Progression.award(player, renown());
				defeated(player);
			}
		}
	}

	protected void defeated(ServerPlayer player) {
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
