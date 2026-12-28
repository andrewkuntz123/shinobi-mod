package dev.hollowmoon.jutsu;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Bloodline;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.mission.Mission;
import dev.hollowmoon.mission.MissionLog;
import dev.hollowmoon.network.Payloads;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The only place a technique can start. Every rule is checked here, on the server. */
public final class JutsuCaster {
	private static final String DASH = "dash";
	private static final Map<UUID, Map<String, Long>> READY_AT = new HashMap<>();

	public enum Result { CAST, UNKNOWN, UNABLE, RANK_TOO_LOW, COOLING_DOWN, NO_CHAKRA }

	private JutsuCaster() {
	}

	public static void init() {
		InkDoubles.init();
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Cast.TYPE, (payload, context) -> tryCast(context.player(), payload.jutsu()));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Dash.TYPE, (payload, context) -> dash(context.player(), payload.backward()));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Choose.TYPE, (payload, context) -> {
			switch (payload.kind()) {
				case "clan" -> Bloodline.join(context.player(), payload.id());
				case "mission" -> MissionLog.accept(context.player(), payload.id());
				case "abandon" -> MissionLog.abandon(context.player());
				case "bloodline" -> awaken(context.player());
				case "service" -> dev.hollowmoon.entity.Resident.serve(context.player(), payload.id());
				default -> {
				}
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> READY_AT.remove(handler.player.getUUID()));
	}

	public static Result tryCast(ServerPlayer player, String id) {
		Jutsu jutsu = JutsuRegistry.get(id);
		if (jutsu == null) {
			return Result.UNKNOWN;
		}
		if (!player.isAlive() || player.isSpectator()) {
			return Result.UNABLE;
		}
		ShinobiData data = ShinobiData.of(player);
		if (!data.rank().atLeast(jutsu.rank())) {
			return Result.RANK_TOO_LOW;
		}
		if (!ready(player, id)) {
			return Result.COOLING_DOWN;
		}
		if (data.chakra() < jutsu.cost()) {
			return Result.NO_CHAKRA;
		}
		float mastery = 1 + Math.min(100, data.masteryOf(id)) * 0.004F;
		float power = (1 + 0.15F * data.rank().ordinal()) * mastery * data.clan().powerFor(jutsu.element());
		data.withChakra(data.chakra() - jutsu.cost()).practised(id).save(player);
		cool(player, id, jutsu.cooldown());
		CastContext cast = new CastContext(player.level(), player, power);
		jutsu.behavior().cast(cast);
		InkDoubles.repeat(cast, jutsu);
		MissionLog.advance(player, Mission.Goal.PRACTICE, 1);
		return Result.CAST;
	}

	public static Result awaken(ServerPlayer player) {
		ShinobiData data = ShinobiData.of(player);
		if (data.clan() == Clan.NONE || !player.isAlive() || player.isSpectator()) {
			return Result.UNABLE;
		}
		if (!ready(player, Bloodline.KEY)) {
			return Result.COOLING_DOWN;
		}
		if (data.chakra() < Bloodline.COST) {
			return Result.NO_CHAKRA;
		}
		data.withChakra(data.chakra() - Bloodline.COST).save(player);
		cool(player, Bloodline.KEY, Bloodline.COOLDOWN);
		Bloodline.awaken(new CastContext(player.level(), player, 1), data.clan(), data.rank().ordinal());
		return Result.CAST;
	}

	public static Result dash(ServerPlayer player, boolean backward) {
		ShinobiData data = ShinobiData.of(player);
		if (!player.isAlive() || player.isSpectator() || player.isPassenger()) {
			return Result.UNABLE;
		}
		if (!ready(player, DASH)) {
			return Result.COOLING_DOWN;
		}
		if (data.chakra() < 8) {
			return Result.NO_CHAKRA;
		}
		data.withChakra(data.chakra() - 8).save(player);
		cool(player, DASH, 14);
		double yaw = Math.toRadians(player.getYRot());
		double force = backward ? -1.25 : 1.55;
		player.setDeltaMovement(new Vec3(-Math.sin(yaw) * force, 0.28, Math.cos(yaw) * force));
		player.syncVelocity = true;
		player.resetFallDistance();
		return Result.CAST;
	}

	private static boolean ready(ServerPlayer player, String key) {
		return READY_AT.getOrDefault(player.getUUID(), Map.of()).getOrDefault(key, 0L) <= player.level().getServer().getTickCount();
	}

	private static void cool(ServerPlayer player, String key, int ticks) {
		READY_AT.computeIfAbsent(player.getUUID(), id -> new HashMap<>()).put(key, (long) player.level().getServer().getTickCount() + ticks);
		if (ServerPlayNetworking.canSend(player, Payloads.Cooldown.TYPE)) {
			ServerPlayNetworking.send(player, new Payloads.Cooldown(key, ticks));
		}
	}
}
