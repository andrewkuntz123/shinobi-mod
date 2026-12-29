package dev.hollowmoon.entity;

import dev.hollowmoon.network.Payloads;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Second boss. A temple bell that sank and kept ringing. Its toll rolls along the ground: jump it, or guard. */
public final class DrownedBell extends Boss {
	public static final int TOLL_WINDUP = 14;
	public static final int TOLL_TRAVEL = 28;
	public static final double TOLL_RADIUS = 14;

	private static final int CALL = 0;
	private static final int TOLL = 1;
	private static final int UNDERTOW = 2;
	/** The undertow drags people about three blocks before it shatters, and the blast reaches five. */
	private static final double UNDERTOW_REACH = 8;
	private int last = -1;

	public DrownedBell(EntityType<? extends DrownedBell> type, Level level) {
		super(type, level, BossEvent.BossBarColor.GREEN);
		setNoGravity(true);
	}

	@Override
	protected void registerGoals() {
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
	}

	@Override
	protected String epithet() {
		return "It sank, and kept ringing";
	}

	@Override
	protected int barColor() {
		return 0xFF4FE0B8;
	}

	@Override
	protected int renown() {
		return 450;
	}

	@Override
	public boolean canBreatheUnderwater() {
		return true;
	}

	/** Drifts just above the ground toward its target, and rises over anything in the way. */
	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		LivingEntity target = getTarget();
		Vec3 drift = new Vec3(0, 0, 0);
		if (target != null) {
			Vec3 way = target.position().subtract(position());
			double speed = way.horizontalDistance() > 6 ? 0.17 : 0;
			Vec3 flat = way.multiply(1, 0, 1).normalize().scale(speed);
			double lift = Math.clamp((way.y + 1.2) * 0.1, -0.15, 0.2);
			drift = new Vec3(flat.x, horizontalCollision ? 0.25 : lift, flat.z);
			getLookControl().setLookAt(target);
		}
		setDeltaMovement(getDeltaMovement().lerp(drift, 0.2));
	}

	@Override
	protected int act(ServerLevel level, LivingEntity target, boolean enraged) {
		int roll = getRandom().nextInt(5);
		int choice = roll == 0 ? CALL : roll <= 2 ? TOLL : UNDERTOW;
		if (choice != TOLL && choice == last || choice == UNDERTOW && distanceTo(target) > UNDERTOW_REACH) {
			choice = TOLL;
		}
		last = choice;
		if (choice == CALL && level.getEntitiesOfClass(Drowned.class, getBoundingBox().inflate(24)).size() < 4) {
			Payloads.broadcast(level, "undertow", ground(level), new Vec3(6, 0, 0));
			for (int i = -1; i <= 1; i += 2) {
				EntityTypes.DROWNED.spawn(level, BlockPos.containing(target.position().add(i * 5, 0.5, 4)), EntitySpawnReason.MOB_SUMMONED);
			}
			return 60;
		}
		if (choice != UNDERTOW) {
			int tolls = enraged ? 3 : 1;
			for (int i = 0; i < tolls; i++) {
				later(i * 18 + 1, () -> toll(level));
			}
			return 70 + tolls * 14;
		}
		undertow(level);
		return enraged ? 80 : 110;
	}

	/** Point on the floor below the bell. */
	private Vec3 ground(ServerLevel level) {
		BlockPos.MutableBlockPos at = blockPosition().mutable();
		for (int i = 0; i < 12 && level.getBlockState(at).getCollisionShape(level, at).isEmpty(); i++) {
			at.move(0, -1, 0);
		}
		return new Vec3(getX(), at.getY() + 1, getZ());
	}

	private void toll(ServerLevel level) {
		Vec3 center = ground(level);
		Payloads.broadcast(level, "toll", center, new Vec3(TOLL_RADIUS, 0, 0));
		Set<LivingEntity> struck = new HashSet<>();
		for (int tick = 0; tick <= TOLL_TRAVEL; tick++) {
			double radius = TOLL_RADIUS * tick / TOLL_TRAVEL;
			later(TOLL_WINDUP + tick, () -> {
				for (LivingEntity player : around(level, center, radius + 0.8)) {
					double distance = player.position().subtract(center).horizontalDistance();
					if (distance > radius - 0.8 && player.getY() - center.y < 0.7 && struck.add(player)) {
						wound(level, player, center, 10, 0.9);
					}
				}
			});
		}
	}

	private void undertow(ServerLevel level) {
		Vec3 center = ground(level);
		Payloads.broadcast(level, "undertow", center, new Vec3(15, 0, 0));
		for (int tick = 6; tick < 40; tick += 2) {
			later(tick, () -> {
				for (LivingEntity player : around(level, center, 15)) {
					Vec3 pull = center.subtract(player.position()).multiply(1, 0, 1);
					if (pull.length() > 1.5) {
						pull = pull.normalize().scale(0.13);
						player.push(pull.x, 0, pull.z);
						player.syncVelocity = true;
					}
				}
			});
		}
		later(24, () -> shatter(level, center, 5, 13));
	}
}
