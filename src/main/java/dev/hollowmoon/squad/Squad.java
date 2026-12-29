package dev.hollowmoon.squad;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.Squadmate;
import dev.hollowmoon.jutsu.Jutsu;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.movement.Stride;
import dev.hollowmoon.progression.Rank;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/** Two teammates and the captain who put them together. The squad is remembered; the bodies are made anew whenever they are needed. */
public final class Squad {
	public static final String KEY = "squad";
	private static final String LESSON = "squad_lesson";
	private static final int LESSON_WORTH = 5;
	private static final int DOWN_FOR = 1200;
	private static final Map<UUID, Mate[]> MATES = new HashMap<>();

	private static final class Mate {
		Squadmate body;
		long backAt;
	}

	private Squad() {
	}

	public static void init() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> dismiss(handler.player));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> MATES.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0) {
				server.getPlayerList().getPlayers().forEach(Squad::muster);
			}
		});
	}

	public static boolean has(ServerPlayer player) {
		return ShinobiData.of(player).masteryOf(KEY) > 0;
	}

	/** Speaking to Captain Sorrel: forms the squad, or gives one lesson a day once there is one. */
	public static boolean speak(ServerPlayer player) {
		ShinobiData data = ShinobiData.of(player);
		if (!data.rank().atLeast(Rank.LANTERN)) {
			say(player, "\"Earn a lantern first. I don't hand out teammates to people who trip on gates.\"");
			return false;
		}
		if (!has(player)) {
			data.practised(KEY).save(player);
			dev.hollowmoon.tutorial.Lesson.SQUAD.done(player);
			say(player, "\"Suzu, Jiro: this one leads. Try to bring them back in one piece.\"");
			muster(player);
			return true;
		}
		int today = (int) (player.level().getGameTime() / 24000) + 1;
		if (data.masteryOf(LESSON) >= today) {
			say(player, "\"That was today's lesson. Sleep on it.\"");
			return false;
		}
		Jutsu weakest = JutsuRegistry.all().stream().filter(jutsu -> data.rank().atLeast(jutsu.rank()))
			.min(Comparator.comparingInt(jutsu -> data.masteryOf(jutsu.id()))).orElseThrow();
		data.practised(weakest.id(), LESSON_WORTH).practised(LESSON, today - data.masteryOf(LESSON)).save(player);
		say(player, "\"Your " + weakest.title() + " is sloppy. Again. Again. Better.\" (+" + LESSON_WORTH + " mastery)");
		return true;
	}

	public static void disband(ServerPlayer player) {
		ShinobiData data = ShinobiData.of(player);
		data.practised(KEY, -data.masteryOf(KEY)).save(player);
		dismiss(player);
	}

	/** Sends the bodies away without ending the squad. */
	public static void dismiss(ServerPlayer player) {
		Mate[] mates = MATES.remove(player.getUUID());
		if (mates != null) {
			for (Mate mate : mates) {
				if (mate.body != null) {
					mate.body.leave();
				}
			}
		}
	}

	/** Makes sure both are standing beside their leader, unless they are still recovering. */
	private static void muster(ServerPlayer player) {
		if (!has(player) || !player.isAlive() || player.isSpectator() || Exam.sitting(player)) {
			return;
		}
		Mate[] mates = MATES.computeIfAbsent(player.getUUID(), id -> new Mate[] {new Mate(), new Mate()});
		long now = player.level().getServer().getTickCount();
		for (int who = 0; who < mates.length; who++) {
			Mate mate = mates[who];
			if (mate.body != null && mate.body.isDeadOrDying()) {
				mate.body = null;
				mate.backAt = now + DOWN_FOR;
				say(player, Squadmate.NAMES[who] + " is down, and will be back in a minute.");
			}
			if (mate.body != null && (mate.body.isRemoved() || mate.body.level() != player.level())) {
				mate.body.leave();
				mate.body = null;
			}
			if (mate.body == null && now >= mate.backAt) {
				Squadmate body = ModEntities.SQUADMATE.create(player.level(), EntitySpawnReason.TRIGGERED);
				if (body != null) {
					body.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
					Vec3 at = Stride.footing(body, player.position(), 2, 5);
					if (at == null) {
						continue;
					}
					body.join(player, who);
					body.snapTo(at.x, at.y, at.z, player.getYRot(), 0);
					player.level().addFreshEntity(body);
					mate.body = body;
				}
			}
		}
	}

	private static void say(ServerPlayer player, String text) {
		player.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.AQUA));
	}
}
