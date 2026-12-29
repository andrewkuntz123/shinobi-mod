package dev.hollowmoon.world;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.RivalShinobi;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap;

/** Following one leader of the Ashen Hand. The trail points somewhere over the hills; they show themselves when you get close. */
public final class Hunt {
	private static final int TRAIL = 130;
	private static final int FOUND = 26;
	private static final String[] WINDS = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
	private static final Map<UUID, Trail> TRAILS = new HashMap<>();

	private record Trail(Finger finger, ServerLevel level, double x, double z) {
	}

	private Hunt() {
	}

	public static void init() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> TRAILS.remove(handler.player.getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 10 == 0) {
				server.getPlayerList().getPlayers().forEach(Hunt::follow);
			}
		});
	}

	public static boolean track(ServerPlayer player, String name) {
		for (Finger finger : Finger.values()) {
			if (finger.name().equals(name) && finger.open(ShinobiData.of(player)) && player.level().getDifficulty() != Difficulty.PEACEFUL) {
				double a = player.getRandom().nextDouble() * Math.TAU;
				TRAILS.put(player.getUUID(), new Trail(finger, player.level(), player.getX() + Math.cos(a) * TRAIL, player.getZ() + Math.sin(a) * TRAIL));
				player.sendSystemMessage(Component.literal("You pick up the trail of " + finger.title + ", " + finger.epithet + ".").withStyle(ChatFormatting.RED));
				return true;
			}
		}
		return false;
	}

	/** Where the trail leads, or null. */
	public static BlockPos goal(ServerPlayer player) {
		Trail trail = TRAILS.get(player.getUUID());
		return trail == null ? null : BlockPos.containing(trail.x, player.getY(), trail.z);
	}

	private static void follow(ServerPlayer player) {
		Trail trail = TRAILS.get(player.getUUID());
		if (trail == null || !player.isAlive() || player.level() != trail.level) {
			return;
		}
		double dx = trail.x - player.getX();
		double dz = trail.z - player.getZ();
		double far = Math.hypot(dx, dz);
		if (far > FOUND) {
			int wind = Math.floorMod(Math.round((float) (Math.atan2(-dx, dz) / (Math.TAU / 8))), 8);
			player.sendOverlayMessage(Component.literal(trail.finger.title + ": " + Math.round(far) + " blocks " + WINDS[wind]).withStyle(ChatFormatting.RED));
			return;
		}
		TRAILS.remove(player.getUUID());
		RivalShinobi leader = place(trail.level, ModEntities.RIVAL, trail.x, trail.z);
		if (leader != null) {
			leader.lead(trail.finger);
			leader.setTarget(player);
			for (int i = 0; i < 1 + trail.finger.ordinal() / 2; i++) {
				place(trail.level, ModEntities.ASHEN_ROGUE, trail.x + 3 - i * 3, trail.z + 2);
			}
		}
	}

	static <T extends net.minecraft.world.entity.Mob> T place(ServerLevel level, EntityType<T> type, double x, double z) {
		return type.spawn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0, z)), EntitySpawnReason.EVENT);
	}
}
