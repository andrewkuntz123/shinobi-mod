package dev.hollowmoon.entity;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.jutsu.CastContext;
import dev.hollowmoon.network.Payloads;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A contracted beast. It fights beside its caller for a while, never harms them, and is never saved with the world. */
public abstract class Beast extends PathfinderMob {
	public static final int LIFETIME = 900;
	public static final int ARRIVAL = 24;
	private UUID ownerId;
	private int age;
	private int nextMove = 30;

	protected Beast(EntityType<? extends Beast> type, Level level) {
		super(type, level);
	}

	/** The special move. Returns the ticks to rest afterwards. */
	protected abstract int act(ServerLevel level, LivingEntity target);

	/** Beast Call: the seal opens, and the beast steps out of it. An earlier one leaves first. */
	public static void call(CastContext c) {
		ServerPlayer player = c.caster();
		EntityType<? extends Beast> type = ModEntities.beast(ShinobiData.of(player).contract());
		Vec3 at = c.groundAim(9);
		Vec3 facing = c.flatLook();
		c.level().getEntities(player, player.getBoundingBox().inflate(128), entity -> entity instanceof Beast beast && !(beast instanceof Squadmate) && beast.belongsTo(player))
			.forEach(entity -> ((Beast) entity).leave());
		c.show("beast_call", at, facing);
		c.after(ARRIVAL, () -> {
			Beast beast = type.create(c.level(), EntitySpawnReason.MOB_SUMMONED);
			if (beast != null) {
				beast.ownerId = player.getUUID();
				beast.snapTo(at.x, at.y, at.z, player.getYRot(), 0);
				beast.setHealth(beast.getMaxHealth());
				c.level().addFreshEntity(beast);
				dev.hollowmoon.tutorial.Lesson.BEAST.done(player);
				c.burst(at, 6, 10, 1.2);
			}
		});
	}

	protected int lifetime() {
		return LIFETIME;
	}

	protected void bind(ServerPlayer owner) {
		ownerId = owner.getUUID();
	}

	public ServerPlayer owner() {
		return ownerId != null && level() instanceof ServerLevel level && level.getPlayerByUUID(ownerId) instanceof ServerPlayer player ? player : null;
	}

	public boolean belongsTo(Entity entity) {
		return ownerId != null && ownerId.equals(entity.getUUID());
	}

	public void leave() {
		if (level() instanceof ServerLevel level && !isRemoved()) {
			Payloads.broadcast(level, "beast_leave", position().add(0, getBbHeight() / 2, 0), Vec3.ZERO);
			discard();
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		ServerPlayer owner = owner();
		if (owner == null || !owner.isAlive() || ++age > lifetime()) {
			leave();
			return;
		}
		if (tickCount % 10 == 0) {
			setTarget(choose(level, owner));
		}
		if (distanceTo(owner) > 30) {
			BlockPos near = owner.blockPosition();
			snapTo(near.getX() + 0.5, near.getY(), near.getZ() + 0.5, owner.getYRot(), 0);
			getNavigation().stop();
		} else if (getTarget() == null && distanceTo(owner) > 7) {
			getNavigation().moveTo(owner, 1.1);
		}
		LivingEntity target = getTarget();
		if (--nextMove <= 0 && target != null && target.isAlive()) {
			nextMove = act(level, target);
		}
	}

	/** Whoever the caller is fighting comes first, then the nearest monster. */
	private LivingEntity choose(ServerLevel level, ServerPlayer owner) {
		for (LivingEntity foe : new LivingEntity[] {owner.getLastHurtMob(), owner.getLastHurtByMob()}) {
			if (foe != null && foe.isAlive() && foe.level() == level && mayHarm(foe) && foe.distanceTo(owner) < 28) {
				return foe;
			}
		}
		return level.getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(18), mob -> mob instanceof Enemy && mob.isAlive() && mayHarm(mob))
			.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
	}

	protected boolean mayHarm(LivingEntity target) {
		ServerPlayer owner = owner();
		return owner != null && target != this && target != owner && !isAlliedTo(target) && !(target instanceof Resident) && !(target instanceof SwapLog)
			&& (!(target instanceof ServerPlayer player) || owner.canHarmPlayer(player));
	}

	protected List<LivingEntity> foes(ServerLevel level, Vec3 at, double radius) {
		return level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(radius),
			target -> target.isAlive() && !target.isSpectator() && mayHarm(target) && (target instanceof Enemy || target == getTarget()));
	}

	protected void strike(ServerLevel level, LivingEntity target, float damage) {
		target.damageCooldownTime = 0;
		target.hurtServer(level, level.damageSources().mobAttack(this), damage);
	}

	@Override
	protected boolean considersEntityAsAlly(Entity other) {
		return belongsTo(other) || other instanceof Beast beast && ownerId != null && ownerId.equals(beast.ownerId) || super.considersEntityAsAlly(other);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return (source.getEntity() == null || !belongsTo(source.getEntity())) && super.hurtServer(level, source, damage);
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}
}
