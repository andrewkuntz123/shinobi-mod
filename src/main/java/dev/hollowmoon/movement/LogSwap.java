package dev.hollowmoon.movement;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.SwapLog;
import dev.hollowmoon.jutsu.JutsuCaster;
import dev.hollowmoon.network.Payloads;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Get ready, and the next blow lands on a log while you stand somewhere else. Ready too early and half the chakra is wasted. */
public final class LogSwap {
	public static final String KEY = "swap";
	public static final float COST = 20;
	public static final int WINDOW = 30;
	private static final int COOLDOWN = 160;
	private static final Map<UUID, Long> READY = new HashMap<>();

	private LogSwap() {
	}

	public static void init() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> READY.remove(handler.player.getUUID()));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !escapes(player, source));
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(player -> {
			Long until = READY.get(player.getUUID());
			if (until != null && server.getTickCount() > until) {
				READY.remove(player.getUUID());
				ShinobiData data = ShinobiData.of(player);
				data.withChakra(data.chakra() + COST / 2).save(player);
			}
		}));
	}

	public static JutsuCaster.Result prepare(ServerPlayer player) {
		ShinobiData data = ShinobiData.of(player);
		if (!player.isAlive() || player.isSpectator()) {
			return JutsuCaster.Result.UNABLE;
		}
		if (!JutsuCaster.ready(player, KEY)) {
			return JutsuCaster.Result.COOLING_DOWN;
		}
		if (data.chakra() < COST) {
			return JutsuCaster.Result.NO_CHAKRA;
		}
		data.withChakra(data.chakra() - COST).save(player);
		JutsuCaster.cool(player, KEY, COOLDOWN);
		READY.put(player.getUUID(), (long) player.level().getServer().getTickCount() + WINDOW);
		Payloads.broadcast(player.level(), "swap_ready", player.position(), Vec3.ZERO);
		return JutsuCaster.Result.CAST;
	}

	private static boolean escapes(ServerPlayer player, DamageSource source) {
		Entity attacker = source.getEntity();
		if (attacker == null || attacker == player || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !READY.containsKey(player.getUUID())) {
			return false;
		}
		Vec3 to = Stride.footing(player, attacker.position(), 5, 8);
		if (to == null) {
			return false;
		}
		READY.remove(player.getUUID());
		dev.hollowmoon.tutorial.Lesson.SWAP.done(player);
		leaveLog(player.level(), player);
		player.connection.teleport(to.x, to.y, to.z, player.getYRot(), 0);
		player.lookAt(EntityAnchorArgument.Anchor.EYES, attacker.getEyePosition());
		player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 60, 1));
		Payloads.broadcast(player.level(), "swap", to, Vec3.ZERO);
		return true;
	}

	/** A log in a puff of smoke, standing where someone just was. */
	public static void leaveLog(ServerLevel level, LivingEntity who) {
		SwapLog log = ModEntities.SWAP_LOG.create(level, EntitySpawnReason.TRIGGERED);
		if (log != null) {
			log.snapTo(who.getX(), who.getY(), who.getZ(), who.getYRot(), 0);
			log.setDeltaMovement(level.getRandom().nextGaussian() * 0.08, 0.32, level.getRandom().nextGaussian() * 0.08);
			level.addFreshEntity(log);
		}
		level.sendParticles(ParticleTypes.CLOUD, who.getX(), who.getY() + 1, who.getZ(), 34, 0.35, 0.6, 0.35, 0.06);
		Payloads.broadcast(level, "swap", who.position(), Vec3.ZERO);
	}
}
