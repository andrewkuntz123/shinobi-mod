package dev.hollowmoon.entity;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.item.ModItems;
import dev.hollowmoon.network.Payloads;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A thrown moon sliver or ink bomb. The item it carries decides what happens where it lands. */
public final class ThrownTool extends ThrowableItemProjectile {
	public ThrownTool(EntityType<? extends ThrownTool> type, Level level) {
		super(type, level);
	}

	public ThrownTool(Level level, LivingEntity thrower, ItemStack stack) {
		super(ModEntities.THROWN_TOOL, thrower, level, stack);
	}

	@Override
	protected Item getDefaultItem() {
		return ModItems.MOON_SLIVER;
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		super.onHitEntity(hit);
		if (level() instanceof ServerLevel level && getItem().is(ModItems.MOON_SLIVER)) {
			int rank = getOwner() instanceof Player player ? ShinobiData.of(player).rank().ordinal() : 0;
			if (hit.getEntity() instanceof LivingEntity target && !(target instanceof Player other && getOwner() instanceof Player player && !player.canHarmPlayer(other))) {
				target.damageCooldownTime = 0;
				target.hurtServer(level, level.damageSources().thrown(this, getOwner()), 4 + rank);
			}
		}
	}

	@Override
	protected void onHit(HitResult hit) {
		super.onHit(hit);
		if (level() instanceof ServerLevel level) {
			if (getItem().is(ModItems.INK_BOMB)) {
				burst(level, hit.getLocation());
			}
			discard();
		}
	}

	/** Blinds pursuers, makes them lose their target, and hides the thrower for a moment. Bosses see through it. */
	private void burst(ServerLevel level, Vec3 at) {
		Payloads.broadcast(level, "ink_cloud", at, Vec3.ZERO);
		for (Mob mob : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(6), mob -> !(mob instanceof Boss) && !(mob instanceof Resident))) {
			mob.setTarget(null);
			mob.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80));
			mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2));
		}
		if (getOwner() instanceof LivingEntity thrower && thrower.position().distanceTo(at) < 7) {
			thrower.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80));
			thrower.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 1));
		}
	}
}
