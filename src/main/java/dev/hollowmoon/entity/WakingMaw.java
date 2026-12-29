package dev.hollowmoon.entity;

import dev.hollowmoon.entity.Hollowmaw.Act;
import dev.hollowmoon.moon.InnerMoon;
import dev.hollowmoon.network.Payloads;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Hollowmaw awake, inside the moon. It fights in three phases. Every blow is shown on the ground first, and most leave it open:
 * a tail hook can stick in the stone and be cut, a rush can end in a pillar, and the black sun dies with its three hearts.
 */
public final class WakingMaw extends Boss implements MawBody {
	/** Ticks from its appearance until it fights. */
	public static final int WAKES = 110;
	/** Ticks its end takes. */
	public static final int ENDS = 120;
	public static final int WAVE_WINDUP = 16;
	/** Blocks a shockwave travels each tick. */
	public static final double WAVE_SPEED = 0.7;
	public static final double WAVE_REACH = 44;
	public static final int CONE_REACH = 25;
	public static final double CONE_WIDTH = Math.toRadians(55);
	/** How long the breath takes to cross the arena, and how far it turns. */
	public static final int BREATH_TICKS = 60;
	public static final int BREATH_CHARGE = 50;
	public static final float BREATH_ARC = 130;
	public static final int BREATH_NEAR = 13;
	public static final int SUN_TICKS = 380;
	public static final int SUN_HEIGHT = 32;
	private static final int STUCK = 95;
	private static final double CENTER_X = 0.5;
	private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(WakingMaw.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> SEVERED = SynchedEntityData.defineId(WakingMaw.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(WakingMaw.class, EntityDataSerializers.INT);
	private static final String[] NAMES = {"", "The Moon Falls In", "The Last Light"};
	private static final String[] LINES = {"", "It has stopped playing with you", "It would rather burn than go back to sleep"};
	private static final int[] TINTS = {0xFFB9C8FF, 0xFFB08CFF, 0xFFFF4F6B};

	private interface Motion {
		/** Moves the body for one tick. False when it is done. */
		boolean step(int tick);
	}

	private final List<MawLimb> limbs = new ArrayList<>();
	private Act shown = Act.FALL;
	private int since;
	/** Health cannot fall below this until the next phase has been announced. */
	private float gate;
	private int epoch;
	private int awake;
	private int busyUntil;
	private int openUntil;
	private int closedUntil;
	private int movesToSun = 6;
	private int last = -1;
	private int ending = -1;
	private Motion motion;
	private int motionTick;
	private DamageSource killer;

	public WakingMaw(EntityType<? extends WakingMaw> type, Level level) {
		super(type, level, BossEvent.BossBarColor.BLUE);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(ACT, Act.FALL.ordinal());
		data.define(SEVERED, 0);
		data.define(PHASE, 1);
	}

	@Override
	public Act act() {
		return Act.values()[Math.clamp(entityData.get(ACT), 0, Act.values().length - 1)];
	}

	private void act(Act act) {
		entityData.set(ACT, act.ordinal());
	}

	@Override
	public float actAge(float partial) {
		return (tickCount - since + partial) / 20;
	}

	@Override
	public int severed() {
		return entityData.get(SEVERED);
	}

	@Override
	public int phase() {
		return entityData.get(PHASE);
	}

	/** Whether it is down or stuck, and takes half as much damage again. */
	public boolean isOpen() {
		return tickCount < openUntil;
	}

	/** How big it still is. At the end the moon draws it in. */
	public float size(float partial) {
		float k = act() == Act.BOUND ? Math.clamp((actAge(partial) - 2.6F) / 3.2F, 0, 1) : 0;
		return 1 - 0.94F * k * k * (3 - 2 * k);
	}

	public boolean isAwake() {
		return awake >= WAKES;
	}

	public boolean isEnding() {
		return ending >= 0;
	}

	public List<MawLimb> limbs() {
		return List.copyOf(limbs);
	}

	@Override
	public void tick() {
		super.tick();
		if (shown != act()) {
			shown = act();
			since = tickCount;
		}
	}

	@Override
	protected void registerGoals() {
	}

	@Override
	protected String epithet() {
		return "It remembers your village";
	}

	@Override
	protected int barColor() {
		return TINTS[0];
	}

	@Override
	protected int renown() {
		return 1500;
	}

	// The body goes only where a move takes it.

	@Override
	public void travel(Vec3 input) {
	}

	@Override
	public void push(double x, double y, double z) {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 400 * 400;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.RAVAGER_HURT;
	}

	@Override
	public float getVoicePitch() {
		return 0.45F;
	}

	@Override
	protected float getSoundVolume() {
		return 2;
	}

	// Damage

	/** Shares a blow between everyone fighting, so more people means a longer fight and not a trivial one. */
	float shared(float damage) {
		return damage / (1 + 0.6F * Math.max(0, InnerMoon.standing() - 1));
	}

	@Override
	public void setHealth(float health) {
		super.setHealth(Math.max(health, gate));
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			gate = 0;
			return super.hurtServer(level, source, damage);
		}
		if (awake < WAKES || isEnding() || tickCount < closedUntil) {
			return false;
		}
		if (!super.hurtServer(level, source, shared(damage) * (isOpen() ? 1.5F : 1))) {
			return false;
		}
		killer = source;
		return true;
	}

	/** A wound that armour and numbers do not soften: a lost tail, or its own sun falling on it. */
	private void bleed(float amount) {
		setHealth(getHealth() - amount);
	}

	/** Called when a hook is cut or a heart is broken. */
	void broken(ServerLevel level, MawLimb limb) {
		limbs.remove(limb);
		if (isEnding() || !isAlive()) {
			return;
		}
		if (limb.isHeart()) {
			Payloads.broadcast(level, "maw_heart", limb.position().add(0, 1.6, 0), Vec3.ZERO);
			long left = limbs.stream().filter(MawLimb::isHeart).count();
			if (left == 0) {
				interrupt();
				Payloads.broadcast(level, "maw_sun_falls", sun(), position());
				tell(level, "The sun falls on the one who made it!", ChatFormatting.GOLD);
				later(12, () -> bleed(70));
				stagger(level, 150);
			} else {
				tell(level, left == 1 ? "One heart left!" : left + " hearts left!", ChatFormatting.LIGHT_PURPLE);
			}
			return;
		}
		int mask = severed();
		for (int i = 0; i < 6; i++) {
			// From the outside in, so what is left still looks like a fan.
			int tail = i % 2 == 0 ? i / 2 : 5 - i / 2;
			if ((mask & 1 << tail) == 0) {
				entityData.set(SEVERED, mask | 1 << tail);
				break;
			}
		}
		interrupt();
		Payloads.broadcast(level, "maw_cut", limb.position().add(0, 1.5, 0), rump());
		tell(level, "You cut one of its tails!", ChatFormatting.GOLD);
		bleed(35);
		stagger(level, 70);
	}

	public int tailsLeft() {
		return 6 - Integer.bitCount(severed());
	}

	/** Drops it on its belly. */
	private void stagger(ServerLevel level, int ticks) {
		act(Act.STAGGER);
		openUntil = tickCount + ticks;
		busyUntil = tickCount + ticks;
		rest(ticks + 14);
		Vec3 fell = new Vec3(getX(), InnerMoon.FLOOR, getZ());
		setPos(fell);
		Payloads.broadcast(level, "maw_down", fell, new Vec3(ticks / 20.0, 0, 0));
		beat(ticks, () -> act(Act.STAND));
	}

	/** Stops whatever it was doing. */
	private void interrupt() {
		epoch++;
		motion = null;
		List.copyOf(limbs).forEach(MawLimb::discard);
		limbs.clear();
	}

	// Rhythm

	/** Runs later, unless the move it belongs to has been broken off. */
	private void beat(int ticks, Runnable action) {
		int mine = epoch;
		later(Math.max(1, ticks), () -> {
			if (mine == epoch) {
				action.run();
			}
		});
	}

	private void move(Motion next) {
		motion = next;
		motionTick = 0;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		setDeltaMovement(Vec3.ZERO);
		if (awake < WAKES) {
			wake(level, awake++);
			return;
		}
		if (ending >= 0) {
			end(level, ending++);
			return;
		}
		if (getHealth() <= gate + 0.01F) {
			turn(level);
			return;
		}
		if (tickCount % 160 == 0 || getTarget() == null || !getTarget().isAlive() || getTarget().isSpectator() || getTarget().level() != level) {
			List<ServerPlayer> prey = InnerMoon.fighters(level);
			setTarget(prey.isEmpty() ? null : prey.get(getRandom().nextInt(prey.size())));
		}
		super.customServerAiStep(level);
		if (motion != null) {
			Motion now = motion;
			if (!now.step(motionTick++) && motion == now) {
				motion = null;
			}
		} else if (tickCount >= busyUntil) {
			prowl();
		}
		if (phase() > 1 && tickCount % (phase() == 2 ? 130 : 90) == 0 && !isOpen()) {
			rain(level);
		}
	}

	/** It falls out of the dark, and then it says so. */
	private void wake(ServerLevel level, int tick) {
		if (tick == 0) {
			gate = getMaxHealth() * 2 / 3;
		}
		double drop = Math.clamp((tick - 28) / 18.0, 0.0, 1.0);
		setPos(CENTER_X, InnerMoon.FLOOR + 58 * (1 - drop * drop), CENTER_X);
		if (tick == 46) {
			act(Act.STAND);
			Payloads.broadcast(level, "maw_land", position(), Vec3.ZERO);
			dust(level, position(), 50, 8);
			shove(level, position(), 16, 1.4);
		} else if (tick == 60) {
			act(Act.ROAR);
			Payloads.broadcast(level, "maw_roar", position().add(0, 16, 0), facing());
			for (ServerPlayer player : InnerMoon.everyone(level)) {
				Payloads.send(player, new Payloads.Intro("Hollowmaw", epithet(), barColor()));
			}
		} else if (tick == WAKES - 1) {
			act(Act.STAND);
			rest(20);
		}
	}

	@Override
	protected boolean introduces() {
		return false;
	}

	/** The next phase, or the end. */
	private void turn(ServerLevel level) {
		interrupt();
		int phase = phase();
		if (phase == 3) {
			ending = 0;
			return;
		}
		entityData.set(PHASE, phase + 1);
		gate = phase == 1 ? getMaxHealth() / 3 : 1;
		closedUntil = tickCount + 90;
		busyUntil = tickCount + 90;
		openUntil = 0;
		rest(96);
		movesToSun = phase == 1 ? 99 : 0;
		setPos(getX(), InnerMoon.FLOOR, getZ());
		act(Act.CROUCH);
		beat(14, () -> {
			act(Act.ROAR);
			Payloads.broadcast(level, "maw_roar", position().add(0, 16, 0), facing());
			Payloads.broadcast(level, "maw_turn", position(), new Vec3(phase, 0, 0));
			shove(level, position(), 24, 1.8);
			for (ServerPlayer player : InnerMoon.everyone(level)) {
				Payloads.send(player, new Payloads.Intro(NAMES[phase], LINES[phase], TINTS[phase]));
			}
		});
		beat(40, () -> InnerMoon.raisePillars(level));
		beat(74, () -> act(Act.STAND));
	}

	/** Chains out of the dark, and then only a light where it was. */
	private void end(ServerLevel level, int tick) {
		if (tick == 0) {
			act(Act.BOUND);
			Payloads.broadcast(level, "maw_end", new Vec3(CENTER_X, InnerMoon.FLOOR, CENTER_X), position());
			tell(level, "The moon has hold of it!", ChatFormatting.GOLD);
		}
		double k = Math.clamp((tick - 10) / 60.0, 0.0, 1.0);
		if (tick >= 10) {
			Vec3 at = position().lerp(new Vec3(CENTER_X, InnerMoon.FLOOR + 6 * k * k, CENTER_X), 0.07);
			setPos(at);
			face(getYRot() + 4);
		}
		if (tick >= ENDS) {
			gate = 0;
			setHealth(0);
			die(killer == null ? level.damageSources().magic() : killer);
			InnerMoon.won(level);
			discard();
		}
	}

	// Moving

	public Vec3 facing() {
		return Vec3.directionFromRotation(0, getYRot());
	}

	private Vec3 rump() {
		return rump(position(), getYRot());
	}

	/** Where its tails begin. */
	public static Vec3 rump(Vec3 at, float yaw) {
		return at.subtract(Vec3.directionFromRotation(0, yaw).scale(6)).add(0, 14, 0);
	}

	private static Vec3 sun() {
		return new Vec3(CENTER_X, InnerMoon.FLOOR + SUN_HEIGHT, CENTER_X);
	}

	private void face(float yaw) {
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	private float yawTo(Vec3 at) {
		return (float) Math.toDegrees(Math.atan2(-(at.x - getX()), at.z - getZ()));
	}

	private void turnToward(Vec3 at, float most) {
		face(Mth.approachDegrees(getYRot(), yawTo(at), most));
	}

	private static Vec3 inside(Vec3 at, double radius) {
		Vec3 flat = new Vec3(at.x - CENTER_X, 0, at.z - CENTER_X);
		double far = flat.length();
		return far <= radius ? new Vec3(at.x, InnerMoon.FLOOR, at.z) : flat.scale(radius / far).add(CENTER_X, InnerMoon.FLOOR, CENTER_X);
	}

	/** Between moves it keeps its eyes on someone, and its distance. */
	private void prowl() {
		LivingEntity target = getTarget();
		if (target == null) {
			act(Act.STAND);
			return;
		}
		turnToward(target.position(), 5);
		double far = target.position().subtract(position()).horizontalDistance();
		boolean near = far < 17;
		act(near ? Act.STAND : Act.PROWL);
		if (!near) {
			setPos(inside(position().add(facing().scale(0.34)), 36));
		}
	}

	// Moves

	@Override
	protected int act(ServerLevel level, LivingEntity target, boolean enraged) {
		int phase = phase();
		int calm = phase == 1 ? 42 : phase == 2 ? 32 : 22;
		if (phase == 3 && --movesToSun < 0) {
			movesToSun = 6;
			return busy(blackSun(level)) + calm;
		}
		double far = target.position().subtract(position()).horizontalDistance();
		int choice = last;
		for (int tries = 0; tries < 12 && (choice == last || !fits(choice, far, phase)); tries++) {
			choice = getRandom().nextInt(6);
		}
		last = choice;
		return busy(switch (choice) {
			case 0 -> claws(level, target);
			case 1 -> waves(level, phase);
			case 2 -> hooks(level, target);
			case 3 -> rush(level, target, phase == 1 ? 1 : 2);
			case 4 -> leap(level, target);
			default -> breath(level, target);
		}) + calm;
	}

	private boolean fits(int choice, double far, int phase) {
		return switch (choice) {
			case 0 -> far < CONE_REACH;
			case 2 -> tailsLeft() > 0;
			case 3 -> far > 12;
			case 4, 5 -> phase > 1;
			default -> true;
		};
	}

	/** Makes it do the named move next, for tests and for operators. Returns the ticks it takes. */
	public int perform(ServerLevel level, String name) {
		LivingEntity target = getTarget();
		if (awake < WAKES || isEnding() || target == null) {
			return 0;
		}
		interrupt();
		openUntil = 0;
		int ticks = busy(switch (name) {
			case "claws" -> claws(level, target);
			case "waves" -> waves(level, phase());
			case "hooks" -> hooks(level, target);
			case "rush" -> rush(level, target, 1);
			case "leap" -> leap(level, target);
			case "breath" -> breath(level, target);
			case "sun" -> blackSun(level);
			case "rain" -> {
				rain(level);
				yield 40;
			}
			default -> 0;
		});
		rest(ticks + 40);
		return ticks;
	}

	private int busy(int ticks) {
		busyUntil = tickCount + ticks;
		return ticks;
	}

	/** Three raking cuts over everything in front of it. */
	private int claws(ServerLevel level, LivingEntity target) {
		face(yawTo(target.position()));
		act(Act.CROUCH);
		Vec3 way = facing();
		Payloads.broadcast(level, "maw_cone", position(), way.scale(1.1));
		beat(15, () -> act(Act.CLAW));
		beat(23, () -> {
			Payloads.broadcast(level, "maw_claws", position().add(way.scale(14)).add(0, 6, 0), way);
			dust(level, position().add(way.scale(14)), 24, 6);
			for (LivingEntity who : around(level, position(), CONE_REACH)) {
				Vec3 to = who.position().subtract(position()).multiply(1, 0, 1);
				if (to.length() < 5 || Math.acos(Math.clamp(to.normalize().dot(way), -1.0, 1.0)) < CONE_WIDTH) {
					wound(level, who, position(), 13, 1.5);
				}
			}
		});
		beat(44, () -> act(Act.STAND));
		return 46;
	}

	/** All its tails hit the ground at once. Jump the ring. */
	private int waves(ServerLevel level, int count) {
		for (int i = 0; i < count; i++) {
			int start = i * 30;
			beat(start + 1, () -> act(Act.SWEEP));
			beat(start + 1 + WAVE_WINDUP, () -> wave(level, position(), 11));
			beat(start + 28, () -> act(Act.STAND));
		}
		hint(level, "Jump the ring!");
		return count * 30 + 10;
	}

	private void wave(ServerLevel level, Vec3 center, float damage) {
		Payloads.broadcast(level, "maw_wave", center, Vec3.ZERO);
		dust(level, center, 20, 9);
		Set<LivingEntity> struck = new HashSet<>();
		for (int tick = 0; tick * WAVE_SPEED < WAVE_REACH; tick++) {
			double radius = 4 + tick * WAVE_SPEED;
			beat(tick + 1, () -> {
				for (LivingEntity who : around(level, center, radius + 0.9)) {
					double far = who.position().subtract(center).horizontalDistance();
					if (far > radius - 0.9 && who.getY() - center.y < 0.6 && struck.add(who)) {
						wound(level, who, center, damage, 1.1);
					}
				}
			});
		}
	}

	/** One tail after another comes down where people stand. The last goes in too deep. */
	private int hooks(ServerLevel level, LivingEntity target) {
		act(Act.STAB);
		int count = Math.max(1, tailsLeft());
		int pace = phase() == 1 ? 11 : 8;
		for (int i = 0; i < count; i++) {
			boolean final_ = i == count - 1;
			int turn = i;
			beat(8 + i * pace, () -> {
				List<ServerPlayer> prey = InnerMoon.fighters(level);
				LivingEntity who = prey.isEmpty() ? target : prey.get(turn % prey.size());
				Vec3 ahead = turn % 2 == 0 ? Vec3.ZERO : who.getDeltaMovement().multiply(9, 0, 9);
				Vec3 at = inside(who.position().add(ahead), InnerMoon.RADIUS - 3);
				Payloads.broadcast(level, "maw_mark", at, new Vec3(3, 1, 0));
				beat(16, () -> Payloads.broadcast(level, "maw_hook", rump(), at));
				beat(20, () -> {
					strike(level, at, 3, 11, 0.6);
					dust(level, at, 5, 1);
					if (final_) {
						stick(level, at);
					}
				});
			});
		}
		int thrown = 8 + (count - 1) * pace + 20;
		beat(thrown + STUCK, () -> {
			interrupt();
			act(Act.STAND);
		});
		return thrown + STUCK + 6;
	}

	private void stick(ServerLevel level, Vec3 at) {
		MawLimb hook = limb(level, at, false, 42);
		if (hook != null) {
			openUntil = tickCount + STUCK;
			tell(level, "A hook is stuck in the stone. Cut it!", ChatFormatting.AQUA);
		}
	}

	private MawLimb limb(ServerLevel level, Vec3 at, boolean heart, float health) {
		MawLimb limb = ModEntities.MAW_LIMB.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (limb != null) {
			limb.belong(this, heart);
			limb.snapTo(at.x, at.y, at.z, 180 + yawTo(at), 0);
			limb.setYBodyRot(limb.getYRot());
			limb.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(health);
			limb.setHealth(health);
			level.addFreshEntity(limb);
			limbs.add(limb);
		}
		return limb;
	}

	/** Straight across the arena. It does not stop for people, or for pillars. */
	private int rush(ServerLevel level, LivingEntity target, int times) {
		Vec3 from = position();
		Vec3 way = target.position().subtract(from).multiply(1, 0, 1);
		way = way.lengthSqr() < 1 ? facing() : way.normalize();
		Vec3 to = inside(from.add(way.scale(74)), 37);
		Vec3 path = to.subtract(from).multiply(1, 0, 1);
		if (path.length() < 8) {
			to = inside(new Vec3(CENTER_X, 0, CENTER_X).subtract(from.subtract(CENTER_X, 0, CENTER_X)), 37);
			path = to.subtract(from).multiply(1, 0, 1);
		}
		Vec3 dir = path.normalize();
		int run = Math.max(6, (int) Math.ceil(path.length() / 1.7));
		act(Act.CROUCH);
		Payloads.broadcast(level, "maw_lane", from, to);
		hint(level, "It will not stop for pillars!");
		Set<LivingEntity> struck = new HashSet<>();
		Vec3 end = to;
		int windup = times == 1 && phase() > 1 ? 18 : 25;
		move(tick -> {
			turnToward(end, 14);
			if (tick < windup) {
				return true;
			}
			act(Act.RUN);
			int gone = tick - windup;
			setPos(from.lerp(end, Math.min(1, gone / (double) run)));
			if (gone % 5 == 0) {
				Payloads.broadcast(level, "maw_step", position(), Vec3.ZERO);
				dust(level, position(), 8, 4);
			}
			for (LivingEntity who : around(level, position().add(dir.scale(4)), 6.5)) {
				if (struck.add(who)) {
					wound(level, who, position().subtract(dir.scale(4)), 14, 1.9);
				}
			}
			int pillar = InnerMoon.pillarNear(position().add(dir.scale(6)), 5.5);
			if (pillar >= 0) {
				InnerMoon.breakPillar(level, pillar);
				interrupt();
				tell(level, "It ran into the pillar. Now!", ChatFormatting.GOLD);
				stagger(level, 90);
				return false;
			}
			if (gone < run) {
				return true;
			}
			if (times > 1 && getTarget() != null) {
				rest(busy(rush(level, getTarget(), times - 1)) + 24);
				return true;
			}
			act(Act.STAND);
			return false;
		});
		return (windup + run + 4) * times;
	}

	/** Up, out of sight, and down on someone. The landing throws a ring. */
	private int leap(ServerLevel level, LivingEntity target) {
		leapTo(level, target, null);
		return 100;
	}

	private void leapTo(ServerLevel level, LivingEntity target, Vec3 fixed) {
		Vec3 from = position();
		Vec3[] aim = {fixed == null ? inside(target.position(), 38) : fixed};
		act(Act.CROUCH);
		move(tick -> {
			if (tick < 14) {
				return true;
			}
			if (tick < 32) {
				if (tick == 14) {
					act(Act.FALL);
					Payloads.broadcast(level, "maw_step", from, Vec3.ZERO);
					dust(level, from, 24, 6);
				}
				double k = (tick - 14) / 18.0;
				setPos(from.lerp(aim[0], k * 0.5).add(0, 62 * Math.sin(k * Math.PI / 2), 0));
				return true;
			}
			if (tick == 32) {
				if (fixed == null) {
					aim[0] = inside(target.position(), 38);
				}
				Payloads.broadcast(level, "maw_mark", aim[0], new Vec3(11, 1.7, 1));
			}
			if (tick < 58) {
				setPos(aim[0].add(0, 62, 0));
				return true;
			}
			double fall = (tick - 57) / 9.0;
			setPos(aim[0].add(0, 62 * (1 - fall * fall), 0));
			if (fall < 1) {
				return true;
			}
			setPos(aim[0]);
			act(Act.STAND);
			Payloads.broadcast(level, "maw_land", aim[0], Vec3.ZERO);
			dust(level, aim[0], 40, 9);
			for (LivingEntity who : around(level, aim[0], 11)) {
				wound(level, who, aim[0], who.position().subtract(aim[0]).horizontalDistance() < 5.5 ? 18 : 12, 1.6);
			}
			int pillar = InnerMoon.pillarNear(aim[0], 9);
			if (pillar >= 0) {
				InnerMoon.breakPillar(level, pillar);
			}
			if (fixed == null) {
				wave(level, aim[0], 9);
			}
			return false;
		});
	}

	/** The breath that broke the spire, dragged from one side of the arena to the other. Only stone stops it. */
	private int breath(ServerLevel level, LivingEntity target) {
		face(yawTo(target.position()));
		act(Act.CHARGE);
		float middle = getYRot();
		int way = getRandom().nextBoolean() ? 1 : -1;
		float start = middle - way * BREATH_ARC / 2;
		Payloads.broadcast(level, "maw_inhale", position(), new Vec3(middle, start, 0));
		hint(level, "Get behind a pillar, or under its chin!");
		Set<LivingEntity> struck = new HashSet<>();
		Set<Integer> burnt = new HashSet<>();
		move(tick -> {
			if (tick < BREATH_CHARGE) {
				face(Mth.rotLerp(Math.clamp((tick - BREATH_CHARGE + 20) / 18.0F, 0, 1), middle, start));
				return true;
			}
			int blown = tick - BREATH_CHARGE;
			if (blown == 0) {
				act(Act.FIRE);
				Payloads.broadcast(level, "maw_fire", position(), new Vec3(start, start + way * BREATH_ARC, 0));
			}
			face(start + way * BREATH_ARC * Math.min(1, blown / (float) BREATH_TICKS));
			Vec3 dir = facing();
			Vec3 low = position().add(dir.scale(BREATH_NEAR)).add(0, 1.4, 0);
			for (LivingEntity who : around(level, position(), 90)) {
				Vec3 to = who.position().subtract(position()).multiply(1, 0, 1);
				double along = to.dot(dir);
				double beside = to.subtract(dir.scale(along)).length();
				if (along > BREATH_NEAR && beside < 2.6 && !struck.contains(who) && !InnerMoon.covered(level, low, who)) {
					struck.add(who);
					wound(level, who, position(), 15, 1.2);
				}
			}
			// A pillar holds while the breath is on it, and falls once it has passed.
			for (int i = 0; i < InnerMoon.PILLARS; i++) {
				Vec3 to = InnerMoon.pillar(i).subtract(position()).multiply(1, 0, 1);
				double along = to.dot(dir);
				if (along > 0 && to.subtract(dir.scale(along)).length() < 3 && InnerMoon.stands(i)) {
					burnt.add(i);
				} else if (burnt.remove(i)) {
					InnerMoon.breakPillar(level, i);
				}
			}
			if (blown < BREATH_TICKS) {
				return true;
			}
			burnt.forEach(i -> InnerMoon.breakPillar(level, i));
			act(Act.STAND);
			return false;
		});
		return BREATH_CHARGE + BREATH_TICKS + 14;
	}

	/** Pieces of the sky, one for everyone and a few for nobody. */
	private void rain(ServerLevel level) {
		List<Vec3> marks = new ArrayList<>();
		InnerMoon.fighters(level).forEach(player -> marks.add(player.position()));
		int more = phase() == 2 ? 4 : 7;
		for (int i = 0; i < more; i++) {
			double a = getRandom().nextDouble() * Math.TAU;
			double r = 34 * Math.sqrt(getRandom().nextDouble());
			marks.add(new Vec3(Math.cos(a) * r, 0, Math.sin(a) * r));
		}
		for (Vec3 mark : marks) {
			Vec3 at = inside(mark, InnerMoon.RADIUS - 3);
			int wait = 1 + getRandom().nextInt(12);
			later(wait, () -> Payloads.broadcast(level, "maw_rain", at, new Vec3(2.8, 1.3, 0)));
			later(wait + 26, () -> {
				if (!isEnding()) {
					strike(level, at, 2.8, 9, 0.5);
				}
			});
		}
	}

	/** It gathers the last of the light over the arena. Break the three hearts that feed it, or hide from what comes. */
	private int blackSun(ServerLevel level) {
		Vec3 middle = new Vec3(CENTER_X, InnerMoon.FLOOR, CENTER_X);
		leapTo(level, this, middle);
		beat(70, () -> {
			InnerMoon.raisePillars(level);
			act(Act.SUN);
			Payloads.broadcast(level, "maw_sun", sun(), new Vec3(SUN_TICKS / 20.0, 0, 0));
			double turn = getRandom().nextDouble() * Math.TAU;
			for (int i = 0; i < 3; i++) {
				double a = turn + i * Math.TAU / 3;
				limb(level, middle.add(Math.cos(a) * 16, 0, Math.sin(a) * 16), true, 30);
			}
			tell(level, "Break the three hearts before the sun is whole!", ChatFormatting.RED);
		});
		beat(SUN_TICKS, () -> tell(level, "Too late. Get behind a pillar!", ChatFormatting.RED));
		beat(70 + SUN_TICKS, () -> {
			long left = limbs.stream().filter(MawLimb::isHeart).count();
			Payloads.broadcast(level, "maw_sun_bursts", middle, Vec3.ZERO);
			Vec3 low = middle.add(0, 1.4, 0);
			for (LivingEntity who : around(level, middle, InnerMoon.RADIUS + 6)) {
				if (!InnerMoon.covered(level, low, who)) {
					wound(level, who, middle, 8 + 6 * left, 2.2);
				}
			}
			interrupt();
			act(Act.STAND);
		});
		return 70 + SUN_TICKS + 30;
	}

	// Small things

	private void shove(ServerLevel level, Vec3 from, double radius, double force) {
		for (LivingEntity who : around(level, from, radius)) {
			Vec3 away = who.position().subtract(from).multiply(1, 0, 1);
			away = away.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : away.normalize();
			who.push(away.x * force, 0.35, away.z * force);
			who.syncVelocity = true;
		}
	}

	private static void dust(ServerLevel level, Vec3 at, int count, double spread) {
		level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, true, at.x, at.y + 0.6, at.z, count, spread, 0.6, spread, 0.03);
	}

	private static void tell(ServerLevel level, String text, ChatFormatting color) {
		InnerMoon.everyone(level).forEach(player -> player.sendOverlayMessage(Component.literal(text).withStyle(color)));
	}

	/** Advice, only while the fight is young. */
	private void hint(ServerLevel level, String text) {
		if (tickCount < 3600) {
			tell(level, text, ChatFormatting.AQUA);
		}
	}
}
