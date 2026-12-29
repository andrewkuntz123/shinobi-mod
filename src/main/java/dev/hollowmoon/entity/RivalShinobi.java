package dev.hollowmoon.entity;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.combat.ServerScheduler;
import dev.hollowmoon.item.ModItems;
import dev.hollowmoon.jutsu.Clash;
import dev.hollowmoon.movement.LogSwap;
import dev.hollowmoon.movement.Stride;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.progression.Progression;
import dev.hollowmoon.squad.Exam;
import dev.hollowmoon.world.Finger;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An enemy shinobi. The school decides how they fight; leaders of the Ashen Hand are the same thing, only much better at it. */
public final class RivalShinobi extends Monster {
	private static final EntityDataAccessor<String> STYLE = SynchedEntityData.defineId(RivalShinobi.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Integer> FINGER = SynchedEntityData.defineId(RivalShinobi.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> BRACED = SynchedEntityData.defineId(RivalShinobi.class, EntityDataSerializers.BOOLEAN);
	private final ServerBossEvent bar = new ServerBossEvent(getUUID(), Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
	private int nextMove = 40;
	private int swapRest = 60;
	private boolean introduced;
	private UUID examinee;
	private BlockPos march;

	public RivalShinobi(EntityType<? extends RivalShinobi> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(STYLE, Style.MIST.name());
		data.define(FINGER, -1);
		data.define(BRACED, false);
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

	public Style style() {
		return Style.byName(entityData.get(STYLE));
	}

	/** Which leader this is, or null. */
	public Finger finger() {
		int index = entityData.get(FINGER);
		return index < 0 || index >= Finger.values().length ? null : Finger.values()[index];
	}

	public boolean braced() {
		return entityData.get(BRACED);
	}

	public RivalShinobi school(Style style) {
		entityData.set(STYLE, style.name());
		return this;
	}

	public RivalShinobi lead(Finger finger) {
		school(finger.style);
		entityData.set(FINGER, finger.ordinal());
		setCustomName(Component.literal(finger.title));
		getAttribute(Attributes.MAX_HEALTH).setBaseValue(finger.health);
		getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(6 + finger.ordinal());
		getAttribute(Attributes.ARMOR).setBaseValue(6);
		getAttribute(Attributes.SCALE).setBaseValue(1.15);
		setHealth(finger.health);
		setPersistenceRequired();
		return this;
	}

	/** An opponent in the exam: fights only the examinee, and yields instead of dying. */
	public RivalShinobi sit(ServerPlayer player, String name, float health) {
		examinee = player.getUUID();
		if (name != null) {
			setCustomName(Component.literal(name));
		}
		getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
		setHealth(health);
		setTarget(player);
		setPersistenceRequired();
		return this;
	}

	public RivalShinobi march(BlockPos to) {
		march = to;
		setPersistenceRequired();
		return this;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString("Style", style().name());
		output.putInt("Finger", entityData.get(FINGER));
		output.putBoolean("Passing", examinee != null || march != null);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		school(Style.byName(input.getStringOr("Style", Style.MIST.name())));
		entityData.set(FINGER, input.getIntOr("Finger", -1));
		if (input.getBooleanOr("Passing", false)) {
			// Exams and raids do not outlive the session, so neither do the people in them.
			discard();
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		Finger finger = finger();
		if (finger != null) {
			bar.setName(Component.literal(finger.title));
			bar.setProgress(getHealth() / getMaxHealth());
		}
		swapRest--;
		LivingEntity target = getTarget();
		if (target == null || !target.isAlive()) {
			if (march != null && tickCount % 20 == 0 && !march.closerThan(blockPosition(), 4)) {
				getNavigation().moveTo(march.getX(), march.getY(), march.getZ(), 1.0);
			}
			return;
		}
		if (finger != null && !introduced) {
			introduced = true;
			around(level, position(), 48).stream().filter(ServerPlayer.class::isInstance)
				.forEach(player -> Payloads.send((ServerPlayer) player, new Payloads.Intro(finger.title, finger.epithet, style().color)));
		}
		if (Clash.locked(this) || --nextMove > 0 || !hasLineOfSight(target)) {
			return;
		}
		int rest = switch (style()) {
			case MIST -> mist(level, target);
			case NEEDLE -> needles(level, target);
			case IRON -> iron(level, target);
			case KILN -> kiln(level, target);
			case INK -> ink(level, target);
		};
		nextMove = finger == null ? rest + getRandom().nextInt(30) : rest * 2 / 3;
	}

	private float might() {
		return finger() == null ? 1 : 1.3F + 0.1F * finger().ordinal();
	}

	private void later(int ticks, Runnable action) {
		ServerScheduler.after(ticks, () -> {
			if (isAlive() && !isRemoved()) {
				action.run();
			}
		});
	}

	private static List<LivingEntity> around(ServerLevel level, Vec3 at, double radius) {
		return level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), other -> (other instanceof Player || other instanceof Beast)
			&& other.isAlive() && !other.isSpectator() && other.getBoundingBox().getCenter().distanceTo(at) <= radius + 0.6);
	}

	private void wound(ServerLevel level, LivingEntity who, float damage, Vec3 push) {
		if (who.hurtServer(level, level.damageSources().mobAttack(this), damage * might())) {
			who.push(push.x, push.y, push.z);
			who.syncVelocity = true;
		}
	}

	/** Shiosato's blades: gone in the fog, then behind you. */
	private int mist(ServerLevel level, LivingEntity target) {
		Vec3 left = position();
		addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 16, 0, true, false, false));
		Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(2.2));
		later(8, () -> {
			if (level.noCollision(this, getBoundingBox().move(behind.subtract(position())))) {
				teleportTo(behind.x, behind.y, behind.z);
			}
			Payloads.broadcast(level, "warning", target.getBoundingBox().getCenter(), Vec3.ZERO);
		});
		Payloads.broadcast(level, "mist_step", left, behind);
		later(22, () -> {
			Vec3 way = target.position().subtract(position()).multiply(1, 0, 1).normalize();
			Payloads.broadcast(level, "finisher", position().add(way.scale(1.6)).add(0, 1, 0), way);
			around(level, position().add(way.scale(1.6)).add(0, 1, 0), 2.4).forEach(who -> wound(level, who, 7, way.scale(0.5).add(0, 0.2, 0)));
		});
		return 80;
	}

	/** Shiosato's needles: a fan from far away, and never where you last looked. */
	private int needles(ServerLevel level, LivingEntity target) {
		Vec3 aim = target.getBoundingBox().getCenter();
		Payloads.broadcast(level, "warning", aim, Vec3.ZERO);
		later(13, () -> {
			Vec3 from = getEyePosition();
			Vec3 way = aim.subtract(from).normalize();
			Payloads.broadcast(level, "needle_fan", from, way);
			for (int step = 1; step <= 9; step++) {
				Vec3 at = from.add(way.scale(step * 2));
				later(step / 2 + 1, () -> around(level, at, 1.3).forEach(who -> wound(level, who, 5, way.scale(0.25))));
			}
			if (distanceTo(target) < 7) {
				Vec3 away = position().subtract(target.position()).multiply(1, 0, 1).normalize();
				setDeltaMovement(away.x * 1.1, 0.42, away.z * 1.1);
			}
		});
		return 60;
	}

	/** Tetsuhana's guard: nothing gets through the front, then the ground opens in a line. */
	private int iron(ServerLevel level, LivingEntity target) {
		entityData.set(BRACED, true);
		getNavigation().stop();
		later(34, () -> {
			entityData.set(BRACED, false);
			Vec3 way = target.position().subtract(position()).multiply(1, 0, 1).normalize();
			Vec3 from = position();
			Payloads.broadcast(level, "iron_wave", from, way);
			for (int step = 1; step <= 6; step++) {
				Vec3 at = from.add(way.scale(step * 2)).add(0, 0.8, 0);
				later(step * 2, () -> around(level, at, 1.9).forEach(who -> wound(level, who, 6, new Vec3(0, 0.55, 0))));
			}
		});
		return 96;
	}

	/** Tetsuhana's furnaces: a deep breath in, and a long one out. */
	private int kiln(ServerLevel level, LivingEntity target) {
		if (distanceTo(target) > 9) {
			Vec3 way = target.position().subtract(position()).normalize();
			setDeltaMovement(way.x * 1.2, 0.35, way.z * 1.2);
			return 16;
		}
		Payloads.broadcast(level, "warning", target.getBoundingBox().getCenter(), Vec3.ZERO);
		later(16, () -> {
			Vec3 from = getEyePosition();
			Vec3 way = target.getBoundingBox().getCenter().subtract(from).normalize();
			Payloads.broadcast(level, "kiln_breath", from, way);
			for (int beat = 0; beat < 3; beat++) {
				later(4 + beat * 6, () -> around(level, from, 9).stream()
					.filter(who -> who.getBoundingBox().getCenter().subtract(from).normalize().dot(way) > 0.8).forEach(who -> {
						wound(level, who, 3.5F, way.scale(0.2));
						who.igniteForSeconds(3);
					}));
			}
		});
		return 84;
	}

	/** The Ashen Hand's own school: three of them, and only one throws the real lance. */
	private int ink(ServerLevel level, LivingEntity target) {
		Vec3 mark = target.getBoundingBox().getCenter();
		Vec3 way = target.position().subtract(position()).multiply(1, 0, 1).normalize();
		Payloads.broadcast(level, "ink_doubles", position(), way);
		Payloads.broadcast(level, "warning", mark, Vec3.ZERO);
		Vec3 side = new Vec3(-way.z, 0, way.x);
		Clash.Flight flight = Clash.launch(level, this, getEyePosition(), mark, 16, might(), 0xFFB9BCD8);
		for (int i = -1; i <= 1; i++) {
			int slot = i;
			later(16 + (i + 1) * 5, () -> {
				if (flight.broken()) {
					return;
				}
				Vec3 at = target.getBoundingBox().getCenter().add(target.getDeltaMovement().multiply(4, 0, 4));
				Payloads.broadcast(level, "ash_lance", getEyePosition().add(side.scale(slot * 2.4)), at);
				around(level, at, 1.8).forEach(who -> wound(level, who, 5, way.scale(0.3)));
			});
		}
		return 90;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		Vec3 from = source.getSourcePosition();
		if (braced() && from != null && from.subtract(position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, getYHeadRot())) > 0.2) {
			Payloads.broadcast(level, "guard_spark", position().add(0, 1.1, 0), Vec3.directionFromRotation(0, getYHeadRot()));
			damage *= 0.2F;
		}
		if (style() == Style.MIST && swapRest <= 0 && source.getEntity() instanceof LivingEntity foe && getRandom().nextFloat() < 0.35F) {
			Vec3 to = Stride.footing(this, foe.position(), 5, 8);
			if (to != null) {
				swapRest = 160;
				LogSwap.leaveLog(level, this);
				teleportTo(to.x, to.y, to.z);
				return false;
			}
		}
		return super.hurtServer(level, source, damage);
	}

	@Override
	public void die(DamageSource source) {
		if (level() instanceof ServerLevel level && examinee != null) {
			level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 26, 0.3, 0.6, 0.3, 0.05);
			Exam.yielded(examinee, this);
			discard();
			return;
		}
		super.die(source);
		Finger finger = finger();
		if (level() instanceof ServerLevel level && finger != null) {
			spawnAtLocation(level, new ItemStack(ModItems.MOONSTEEL));
			Payloads.broadcast(level, "moonfall_echo", position(), Vec3.ZERO);
			for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(48))) {
				ShinobiData data = ShinobiData.of(player);
				if (finger.open(data)) {
					data.practised(finger.key()).save(player);
					dev.hollowmoon.tutorial.Lesson.HUNT.done(player);
					Progression.award(player, 120 + 60 * finger.ordinal());
					player.sendSystemMessage(Component.literal(finger.title + " is finished. " + (finger == Finger.NOBODY
						? "The Ashen Hand closes on nothing." : "They were carrying a map to the next one.")).withStyle(ChatFormatting.GOLD));
				}
			}
		}
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		if (finger() != null) {
			bar.addPlayer(player);
		}
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		bar.removePlayer(player);
	}
}
