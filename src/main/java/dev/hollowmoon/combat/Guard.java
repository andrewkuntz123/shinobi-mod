package dev.hollowmoon.combat;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.PhaseEyes;
import dev.hollowmoon.jutsu.HandSigns;
import dev.hollowmoon.network.Payloads;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Holding guard turns frontal hits into chakra loss. A guard raised just before the hit triggers Afterimage:
 * the attacker strikes an ink silhouette and the defender is suddenly behind them.
 */
public final class Guard {
	private static final int PERFECT_WINDOW = 8;
	private static final int FORESIGHT = 6;
	private static final int PERFECT_REST = 20;
	private static final int FREE_AFTER_BLOCK = 10;
	private static final Map<UUID, State> STATES = new HashMap<>();

	private static final class State {
		boolean raised;
		boolean sharp;
		long changed = -1000;
		long blocked = -1000;
	}

	private Guard() {
	}

	public static void init() {
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Guard.TYPE, (payload, context) -> set(context.player(), payload.held()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.player.getUUID()));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !stops(player, source, amount));
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(player -> {
			if (isRaised(player)) {
				player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 6, 1, true, false, false));
			}
		}));
	}

	public static void set(ServerPlayer player, boolean raised) {
		State state = STATES.computeIfAbsent(player.getUUID(), id -> new State());
		if (state.raised == raised || raised && (!player.isAlive() || player.isSpectator())) {
			return;
		}
		if (raised) {
			HandSigns.breakOff(player);
		}
		// Tapping guard over and over must not keep the perfect window open.
		state.sharp = raised && now(player) - state.changed >= PERFECT_REST;
		state.raised = raised;
		state.changed = now(player);
	}

	public static boolean isRaised(ServerPlayer player) {
		State state = STATES.get(player.getUUID());
		return state != null && state.raised && player.isAlive();
	}

	private static long now(ServerPlayer player) {
		return player.level().getServer().getTickCount();
	}

	private static boolean stops(ServerPlayer player, DamageSource source, float amount) {
		Vec3 from = source.getSourcePosition();
		if (from == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		if (!isRaised(player)) {
			if (source.getEntity() instanceof LivingEntity attacker && attacker != player && PhaseEyes.evades(player)) {
				afterimage(player, attacker);
				return true;
			}
			return false;
		}
		Vec3 toward = from.subtract(player.position()).multiply(1, 0, 1);
		Vec3 look = player.getLookAngle().multiply(1, 0, 1);
		if (toward.lengthSqr() > 0.01 && toward.normalize().dot(look.normalize()) < 0.1) {
			return false;
		}
		State state = STATES.get(player.getUUID());
		long now = now(player);
		if (now - state.blocked < FREE_AFTER_BLOCK) {
			return true;
		}
		ShinobiData data = ShinobiData.of(player);
		if (state.sharp && now - state.changed <= PERFECT_WINDOW + (PhaseEyes.isOpen(player) ? FORESIGHT : 0)) {
			state.blocked = now;
			state.sharp = false;
			data.withChakra(data.chakra() + 12).save(player);
			PhaseEyes.grow(player, 3);
			dev.hollowmoon.tutorial.Lesson.AFTERIMAGE.done(player);
			afterimage(player, source.getEntity() instanceof LivingEntity attacker ? attacker : null);
			return true;
		}
		float cost = Math.max(4, amount * 2.5F);
		Vec3 front = player.position().add(0, 1.1, 0).add(look.normalize().scale(0.8));
		if (data.chakra() < cost) {
			data.withChakra(0).save(player);
			set(player, false);
			Payloads.broadcast(player.level(), "guard_break", front, look.normalize());
			return false;
		}
		state.blocked = now;
		data.withChakra(data.chakra() - cost).save(player);
		dev.hollowmoon.tutorial.Lesson.GUARD.done(player);
		Payloads.broadcast(player.level(), "guard_spark", front, look.normalize());
		return true;
	}

	private static void afterimage(ServerPlayer player, LivingEntity attacker) {
		Payloads.broadcast(player.level(), "afterimage", player.position(), player.getLookAngle());
		player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 40, 1));
		if (attacker == null || attacker == player || attacker.distanceTo(player) > 10) {
			return;
		}
		attacker.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 3), player);
		double yaw = Math.toRadians(attacker.getYRot());
		double gap = attacker.getBbWidth() / 2 + 1.2;
		Vec3 behind = attacker.position().add(Math.sin(yaw) * gap, 0, -Math.cos(yaw) * gap);
		if (player.level().noCollision(player, player.getBoundingBox().move(behind.subtract(player.position())))) {
			player.connection.teleport(behind.x, behind.y, behind.z, attacker.getYRot(), 5);
		}
	}
}
