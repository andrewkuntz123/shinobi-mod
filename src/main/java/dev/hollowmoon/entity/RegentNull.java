package dev.hollowmoon.entity;

import dev.hollowmoon.network.Payloads;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Final boss. The ruler whose name was struck from the archive. Steps through space, and in the end brings the eclipse. */
public final class RegentNull extends Boss {
	public static final int ECLIPSE_WINDUP = 60;
	private static final double ECLIPSE_RADIUS = 9;
	private int moves;
	private int summons;
	private boolean spoken;

	public RegentNull(EntityType<? extends RegentNull> type, Level level) {
		super(type, level, BossEvent.BossBarColor.PURPLE);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
	}

	@Override
	protected String epithet() {
		return "The name the archive struck out";
	}

	@Override
	protected int barColor() {
		return 0xFFB08CFF;
	}

	@Override
	protected int renown() {
		return 1200;
	}

	@Override
	protected void defeated(ServerPlayer player) {
		say(player, "Then write it down. I had a name.");
		player.sendSystemMessage(Component.literal("The moon is still broken. Tonight, at least, it is quiet.").withStyle(ChatFormatting.GOLD));
	}

	private static void say(ServerPlayer player, String line) {
		player.sendSystemMessage(Component.literal("Regent Null: ").withStyle(ChatFormatting.DARK_PURPLE).append(Component.literal(line).withStyle(ChatFormatting.WHITE)));
	}

	@Override
	protected int act(ServerLevel level, LivingEntity target, boolean enraged) {
		if (enraged && !spoken) {
			spoken = true;
			level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(48)).forEach(player -> say(player, "Enough. Let the sky close."));
			eclipse(level, target);
			return 70;
		}
		if (summons < (enraged ? 2 : getHealth() < getMaxHealth() * 0.75F ? 1 : 0)) {
			summons++;
			Payloads.broadcast(level, "null_step", position(), getLookAngle());
			for (int side = -1; side <= 1; side += 2) {
				ModEntities.ASHEN_ROGUE.spawn(level, BlockPos.containing(position().add(side * 3, 0.5, 0)), EntitySpawnReason.MOB_SUMMONED);
			}
			return 50;
		}
		moves++;
		if (enraged && moves % 4 == 0) {
			eclipse(level, target);
			return 75;
		}
		switch (distanceTo(target) > 14 ? 0 : getRandom().nextInt(3)) {
			case 0 -> step(level, target);
			case 1 -> lances(level, target, enraged ? 5 : 3);
			default -> shatter(level, position(), 6, 12);
		}
		return enraged ? 40 : 60;
	}

	/** Vanishes, appears behind the target, and cuts half a second later. */
	private void step(ServerLevel level, LivingEntity target) {
		Payloads.broadcast(level, "null_step", position(), getLookAngle());
		double yaw = Math.toRadians(target.getYRot());
		Vec3 behind = target.position().add(Math.sin(yaw) * 2.4, 0, -Math.cos(yaw) * 2.4);
		if (!level.noCollision(this, getBoundingBox().move(behind.subtract(position())))) {
			behind = target.position();
		}
		snapTo(behind.x, behind.y, behind.z, target.getYRot(), 0);
		getNavigation().stop();
		Payloads.broadcast(level, "warning", behind.add(0, 1.4, 0), Vec3.ZERO);
		later(11, () -> {
			swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
			Payloads.broadcast(level, "finisher", position().add(getLookAngle().multiply(1, 0, 1).scale(1.6)).add(0, 1.2, 0), getLookAngle());
			strike(level, position(), 3.4, 13, 1.1);
		});
	}

	private void lances(ServerLevel level, LivingEntity target, int count) {
		for (int i = 0; i < count; i++) {
			later(i * 9 + 1, () -> {
				Vec3 mark = target.position().add(target.getDeltaMovement().multiply(8, 0, 8));
				Payloads.broadcast(level, "warning", mark.add(0, 1, 0), Vec3.ZERO);
				later(14, () -> {
					Payloads.broadcast(level, "null_lance", getEyePosition().add(0, 1.4, 0), mark);
					strike(level, mark, 2.2, 9, 0.4);
				});
			});
		}
	}

	/** Leave the ring before the light goes out. */
	private void eclipse(ServerLevel level, LivingEntity target) {
		Vec3 at = target.position();
		Payloads.broadcast(level, "eclipse", at, new Vec3(ECLIPSE_RADIUS, 0, 0));
		later(ECLIPSE_WINDUP, () -> strike(level, at, ECLIPSE_RADIUS, 24, 1.2));
	}
}
