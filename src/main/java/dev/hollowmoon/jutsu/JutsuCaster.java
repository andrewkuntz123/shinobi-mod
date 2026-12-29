package dev.hollowmoon.jutsu;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Bloodline;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.clan.PhaseEyes;
import dev.hollowmoon.mission.Mission;
import dev.hollowmoon.mission.MissionLog;
import dev.hollowmoon.moon.InnerMoon;
import dev.hollowmoon.movement.LogSwap;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.seal.Vessel;
import dev.hollowmoon.squad.Squad;
import dev.hollowmoon.story.Attack;
import dev.hollowmoon.tutorial.Lesson;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.Hunt;
import dev.hollowmoon.world.Rebuild;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The only place a technique can start. Every rule is checked here, on the server. */
public final class JutsuCaster {
	private static final String DASH = "dash";
	/** Techniques that fly along the aim, with how far they reach and how many ticks they can be met. */
	private static final Map<String, int[]> AIMED = Map.of("crescent_gale", new int[] {22, 24}, "thornbolt", new int[] {32, 8}, "coilwave", new int[] {22, 12});
	private static final Map<UUID, String> LAST = new HashMap<>();
	private static final Map<UUID, Map<String, Long>> READY_AT = new HashMap<>();

	public enum Result { CAST, UNKNOWN, UNABLE, RANK_TOO_LOW, COOLING_DOWN, NO_CHAKRA, WEAVING, PUSHED }

	private JutsuCaster() {
	}

	public static void init() {
		InkDoubles.init();
		HandSigns.init();
		Clash.init();
		PhaseEyes.init();
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Cast.TYPE, (payload, context) -> tryCast(context.player(), payload.jutsu()));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Dash.TYPE, (payload, context) -> dash(context.player(), payload.backward()));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Choose.TYPE, (payload, context) -> {
			switch (payload.kind()) {
				case "clan" -> Bloodline.join(context.player(), payload.id());
				case "mission" -> MissionLog.accept(context.player(), payload.id());
				case "abandon" -> MissionLog.abandon(context.player());
				case "bloodline" -> awaken(context.player());
				case "swap" -> LogSwap.prepare(context.player());
				case "unseal" -> Vessel.toggle(context.player());
				case "hunt" -> Hunt.track(context.player(), payload.id());
				case "deliver" -> Rebuild.deliver(context.player());
				case "shard" -> InnerMoon.knock(context.player());
				case "ward" -> Rebuild.light(context.player());
				case "scene" -> Attack.hear(context.player(), payload.id());
				case "disband" -> Squad.disband(context.player());
				case "service" -> dev.hollowmoon.entity.Resident.serve(context.player(), payload.id());
				default -> {
				}
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			READY_AT.remove(handler.player.getUUID());
			LAST.remove(handler.player.getUUID());
		});
	}

	public static Result tryCast(ServerPlayer player, String id) {
		Jutsu jutsu = JutsuRegistry.get(id);
		if (jutsu == null) {
			return Result.UNKNOWN;
		}
		if (!player.isAlive() || player.isSpectator()) {
			return Result.UNABLE;
		}
		if (Vessel.wild(player)) {
			return Result.UNABLE;
		}
		if (Clash.push(player)) {
			return Result.PUSHED;
		}
		boolean owl = JutsuRegistry.owl().contains(jutsu);
		if (owl != (Vessel.stage(player) == Vessel.LOOSED)) {
			return Result.UNABLE;
		}
		if (owl) {
			if (!ready(player, id)) {
				return Result.COOLING_DOWN;
			}
			cool(player, id, jutsu.cooldown());
			// The owl's strength is its own, but it leans on the rank of whoever carries it.
			jutsu.behavior().cast(new CastContext(player.level(), player, 1 + 0.2F * ShinobiData.of(player).rank().ordinal()));
			return Result.CAST;
		}
		ShinobiData data = ShinobiData.of(player);
		if (!data.knows(jutsu)) {
			return Result.RANK_TOO_LOW;
		}
		if (!ready(player, id)) {
			return Result.COOLING_DOWN;
		}
		if (HandSigns.busy(player)) {
			return Result.WEAVING;
		}
		if (id.equals("beast_call") && data.contract().isEmpty()) {
			player.sendSystemMessage(Component.literal("No beast knows your name yet. Sign a contract scroll first.").withStyle(ChatFormatting.GRAY));
			return Result.UNABLE;
		}
		if (data.chakra() < data.costOf(jutsu)) {
			return Result.NO_CHAKRA;
		}
		float mastery = 1 + Math.min(100, data.masteryOf(id)) * 0.004F;
		float power = (1 + 0.15F * data.rank().ordinal()) * mastery * data.clan().powerFor(jutsu.element());
		data.withChakra(data.chakra() - data.costOf(jutsu)).practised(id).save(player);
		cool(player, id, jutsu.cooldown());
		int weave = jutsu.weaveTicks(data.masteryOf(id));
		HandSigns.begin(player, jutsu, PhaseEyes.has(player, PhaseEyes.Phase.ECLIPSE) ? Math.max(2, weave / 2) : weave, () -> release(player, jutsu, power));
		PhaseEyes.grow(player, 1);
		MissionLog.advance(player, Mission.Goal.PRACTICE, 1);
		Rebuild.advance(player, Chapter.Kind.PRACTICE, 1);
		Lesson.CAST.done(player);
		String before = LAST.put(player.getUUID(), id);
		if (before != null && !before.equals(id)) {
			Lesson.NEXT.done(player);
		}
		return Result.CAST;
	}

	/** The last sign is made: aim is read now, not when the key was pressed. */
	private static void release(ServerPlayer player, Jutsu jutsu, float power) {
		CastContext cast = new CastContext(player.level(), player, PhaseEyes.has(player, PhaseEyes.Phase.ECLIPSE) ? power * 1.25F : power);
		int[] aimed = AIMED.get(jutsu.id());
		if (aimed != null) {
			Clash.Flight flight = Clash.launch(cast.level(), player, cast.eye(), cast.aim(aimed[0]), aimed[1], cast.power(), jutsu.element().color);
			if (flight.broken()) {
				return;
			}
			cast = cast.withFlight(flight);
		}
		jutsu.behavior().cast(cast);
		InkDoubles.repeat(cast, jutsu);
	}

	public static Result awaken(ServerPlayer player) {
		ShinobiData data = ShinobiData.of(player);
		if (data.clan() == Clan.NONE || !player.isAlive() || player.isSpectator()) {
			return Result.UNABLE;
		}
		if (data.clan() == Clan.KAGAMORI) {
			boolean used = PhaseEyes.use(new CastContext(player.level(), player, 1));
			if (used) {
				Lesson.BLOODLINE.done(player);
			}
			return used ? Result.CAST : Result.NO_CHAKRA;
		}
		if (!ready(player, Bloodline.KEY)) {
			return Result.COOLING_DOWN;
		}
		if (data.chakra() < Bloodline.COST) {
			return Result.NO_CHAKRA;
		}
		data.withChakra(data.chakra() - Bloodline.COST).save(player);
		Lesson.BLOODLINE.done(player);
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
		Lesson.DASH.done(player);
		cool(player, DASH, 14);
		double yaw = Math.toRadians(player.getYRot());
		double force = backward ? -1.25 : 1.55;
		player.setDeltaMovement(new Vec3(-Math.sin(yaw) * force, 0.28, Math.cos(yaw) * force));
		player.syncVelocity = true;
		player.resetFallDistance();
		return Result.CAST;
	}

	/** Makes every technique ready again. */
	public static void clearCooldowns(ServerPlayer player) {
		READY_AT.remove(player.getUUID());
	}

	public static boolean ready(ServerPlayer player, String key) {
		return READY_AT.getOrDefault(player.getUUID(), Map.of()).getOrDefault(key, 0L) <= player.level().getServer().getTickCount();
	}

	public static void cool(ServerPlayer player, String key, int ticks) {
		READY_AT.computeIfAbsent(player.getUUID(), id -> new HashMap<>()).put(key, (long) player.level().getServer().getTickCount() + ticks);
		if (ServerPlayNetworking.canSend(player, Payloads.Cooldown.TYPE)) {
			ServerPlayNetworking.send(player, new Payloads.Cooldown(key, ticks));
		}
	}
}
