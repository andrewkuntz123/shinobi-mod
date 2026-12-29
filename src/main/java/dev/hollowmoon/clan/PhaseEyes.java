package dev.hollowmoon.clan;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.jutsu.CastContext;
import dev.hollowmoon.network.Payloads;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The Kagamori gift: eyes that hold a reflection of the moon. They stay open while chakra lasts, and what is done
 * with them open makes them wax: crescent, half, full, eclipse. Each phase keeps the powers of the last.
 */
public final class PhaseEyes {
	/** Growth is kept with technique mastery under this name. */
	public static final String KEY = "phase_eyes";
	public static final float OPEN_COST = 20;
	private static final float DRAIN = 1.25F;
	private static final int EVADE_REST = 120;
	private static final int STILL_REST = 300;
	private static final float STILL_COST = 25;
	private static final Map<UUID, Open> OPEN = new HashMap<>();

	public enum Phase {
		CRESCENT("Crescent", 0, "Foresight: see where they will be, and guard with ease"), HALF("Half", 15, "Slip: the first blow finds only your reflection"),
		FULL("Full", 50, "Standstill: sneak and press to hold them still"), ECLIPSE("Eclipse", 120, "Totality: faster signs, stronger techniques");

		public final String title;
		public final int growth;
		public final String gift;

		Phase(String title, int growth, String gift) {
			this.title = title;
			this.growth = growth;
			this.gift = gift;
		}
	}

	private static final class Open {
		long evaded = -1000;
		long stilled = -1000;
	}

	private PhaseEyes() {
	}

	public static void init() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> OPEN.remove(handler.player.getUUID()));
		EntityTrackingEvents.START_TRACKING.register((entity, watcher) -> {
			if (entity instanceof ServerPlayer player && isOpen(player)) {
				Payloads.send(watcher, new Payloads.Eyes(player.getId(), phase(player).ordinal() + 1));
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 5 == 0) {
				server.getPlayerList().getPlayers().forEach(PhaseEyes::drain);
			}
		});
	}

	public static Phase phaseFor(int growth) {
		Phase best = Phase.CRESCENT;
		for (Phase phase : Phase.values()) {
			if (growth >= phase.growth) {
				best = phase;
			}
		}
		return best;
	}

	public static Phase phase(ServerPlayer player) {
		return phaseFor(ShinobiData.of(player).masteryOf(KEY));
	}

	public static boolean isOpen(ServerPlayer player) {
		return OPEN.containsKey(player.getUUID());
	}

	public static boolean has(ServerPlayer player, Phase phase) {
		return isOpen(player) && phase(player).ordinal() >= phase.ordinal();
	}

	/** The bloodline key. Opens or closes the eyes, or, sneaking with the Full phase, holds enemies still. */
	public static boolean use(CastContext c) {
		ServerPlayer player = c.caster();
		if (!isOpen(player)) {
			ShinobiData data = ShinobiData.of(player);
			if (data.chakra() < OPEN_COST) {
				return false;
			}
			data.withChakra(data.chakra() - OPEN_COST).save(player);
			OPEN.put(player.getUUID(), new Open());
			tell(player);
			c.show("eyes_" + (phase(player).ordinal() + 1), player.position(), c.flatLook());
			return true;
		}
		if (player.isCrouching() && has(player, Phase.FULL)) {
			return standstill(c);
		}
		close(player);
		return true;
	}

	public static void close(ServerPlayer player) {
		if (OPEN.remove(player.getUUID()) != null) {
			Payloads.toWatchers(player, new Payloads.Eyes(player.getId(), 0));
		}
	}

	private static void tell(ServerPlayer player) {
		Payloads.toWatchers(player, new Payloads.Eyes(player.getId(), phase(player).ordinal() + 1));
	}

	private static boolean standstill(CastContext c) {
		ServerPlayer player = c.caster();
		Open open = OPEN.get(player.getUUID());
		ShinobiData data = ShinobiData.of(player);
		long now = now(player);
		if (now - open.stilled < STILL_REST || data.chakra() < STILL_COST) {
			return false;
		}
		open.stilled = now;
		data.withChakra(data.chakra() - STILL_COST).save(player);
		c.show("standstill", player.getEyePosition(), c.look());
		for (LivingEntity target : c.near(player.getEyePosition(), 16)) {
			Vec3 way = target.getBoundingBox().getCenter().subtract(player.getEyePosition());
			if (way.normalize().dot(c.look()) > 0.6 && player.hasLineOfSight(target)) {
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 9), player);
				target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 9), player);
				target.setDeltaMovement(Vec3.ZERO);
			}
		}
		return true;
	}

	private static void drain(ServerPlayer player) {
		if (!isOpen(player)) {
			return;
		}
		ShinobiData data = ShinobiData.of(player);
		if (!player.isAlive() || player.isSpectator() || data.chakra() <= DRAIN) {
			close(player);
			return;
		}
		data.withChakra(data.chakra() - DRAIN).save(player);
	}

	/** Half phase and later: one blow every six seconds passes through. */
	public static boolean evades(ServerPlayer player) {
		if (!has(player, Phase.HALF)) {
			return false;
		}
		Open open = OPEN.get(player.getUUID());
		if (now(player) - open.evaded < EVADE_REST) {
			return false;
		}
		open.evaded = now(player);
		return true;
	}

	/** Deeds done with the eyes open make them wax. */
	public static void grow(ServerPlayer player, int amount) {
		if (!isOpen(player)) {
			return;
		}
		Phase before = phase(player);
		ShinobiData.of(player).practised(KEY, amount).save(player);
		Phase after = phase(player);
		if (after != before) {
			tell(player);
			Payloads.broadcast(player.level(), "eyes_" + (after.ordinal() + 1), player.position(), player.getLookAngle());
			player.sendSystemMessage(Component.literal("Your eyes wax to the " + after.title + " phase. " + after.gift + ".").withStyle(ChatFormatting.AQUA));
		}
	}

	private static long now(ServerPlayer player) {
		return player.level().getServer().getTickCount();
	}
}
