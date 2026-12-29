package dev.hollowmoon.mission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.progression.Progression;
import dev.hollowmoon.squad.Squad;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** A player's current mission. An empty id means they are free to take one. */
public record MissionLog(String active, int progress, int completed, double startX, double startZ) {
	public static final MissionLog EMPTY = new MissionLog("", 0, 0, 0, 0);
	private static final Codec<MissionLog> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.optionalFieldOf("active", "").forGetter(MissionLog::active),
		Codec.INT.optionalFieldOf("progress", 0).forGetter(MissionLog::progress),
		Codec.INT.optionalFieldOf("completed", 0).forGetter(MissionLog::completed),
		Codec.DOUBLE.optionalFieldOf("start_x", 0.0).forGetter(MissionLog::startX),
		Codec.DOUBLE.optionalFieldOf("start_z", 0.0).forGetter(MissionLog::startZ)
	).apply(i, MissionLog::new));
	public static final AttachmentType<MissionLog> TYPE = AttachmentRegistry.create(HollowMoon.id("missions"), b -> b
		.persistent(CODEC).copyOnDeath().initializer(() -> EMPTY)
		.syncWith(ByteBufCodecs.fromCodecWithRegistries(CODEC), AttachmentSyncPredicate.targetOnly()));

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0) {
				server.getPlayerList().getPlayers().forEach(MissionLog::measureScouting);
			}
		});
	}

	public static MissionLog of(Player player) {
		return player.getAttachedOrElse(TYPE, EMPTY);
	}

	public static boolean accept(ServerPlayer player, String id) {
		Mission mission = Mission.get(id);
		MissionLog log = of(player);
		if (mission == null || !log.active.isEmpty() || !ShinobiData.of(player).rank().atLeast(mission.grade().rank)) {
			return false;
		}
		player.setAttached(TYPE, new MissionLog(id, 0, log.completed, player.getX(), player.getZ()));
		return true;
	}

	public static void abandon(ServerPlayer player) {
		player.setAttached(TYPE, new MissionLog("", 0, of(player).completed, 0, 0));
	}

	public static void advance(ServerPlayer player, Mission.Goal goal, int amount) {
		MissionLog log = of(player);
		Mission mission = Mission.get(log.active);
		if (mission != null && mission.goal() == goal) {
			update(player, log, mission, log.progress + amount);
		}
	}

	private static void measureScouting(ServerPlayer player) {
		MissionLog log = of(player);
		Mission mission = Mission.get(log.active);
		if (mission != null && mission.goal() == Mission.Goal.SCOUT) {
			int distance = (int) Math.hypot(player.getX() - log.startX, player.getZ() - log.startZ);
			if (distance > log.progress) {
				update(player, log, mission, distance);
			}
		}
	}

	private static void update(ServerPlayer player, MissionLog log, Mission mission, int progress) {
		if (progress < mission.amount()) {
			player.setAttached(TYPE, new MissionLog(log.active, progress, log.completed, log.startX, log.startZ));
			return;
		}
		player.setAttached(TYPE, new MissionLog("", 0, log.completed + 1, 0, 0));
		// Squads are paid a quarter more.
		int renown = Squad.has(player) ? mission.grade().xp * 5 / 4 : mission.grade().xp;
		player.sendSystemMessage(Component.literal("Mission complete: " + mission.title() + " (+" + renown + " renown)").withStyle(ChatFormatting.AQUA));
		Progression.award(player, renown);
		dev.hollowmoon.tutorial.Lesson.MISSION.done(player);
	}
}
