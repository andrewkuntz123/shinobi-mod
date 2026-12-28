package dev.hollowmoon.world;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.progression.Rank;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap;

/** Night encounters that scale with rank. The village itself is always safe. */
public final class WorldEvents {
	private static final int CHECK_EVERY = 1200;

	private WorldEvents() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel level = server.overworld();
			if (server.getTickCount() % CHECK_EVERY == 0 && level.isDarkOutside() && level.getDifficulty() != Difficulty.PEACEFUL) {
				level.players().stream().filter(player -> player.isAlive() && !player.isCreative() && !player.isSpectator()).forEach(player -> roll(level, player));
			}
		});
	}

	private static void roll(ServerLevel level, ServerPlayer player) {
		BlockPos village = WorldSetup.village(level);
		if (village != null && Math.hypot(player.getX() - village.getX(), player.getZ() - village.getZ()) < Tsukikage.RADIUS + 20) {
			return;
		}
		Rank rank = ShinobiData.of(player).rank();
		float luck = level.getRandom().nextFloat();
		if (rank.atLeast(Rank.BLADE) && luck < 0.05F) {
			boolean rain = level.isRaining();
			spawn(level, player, rain ? ModEntities.DROWNED_BELL : ModEntities.GLASS_STAG, 26);
			player.sendSystemMessage(Component.literal(rain ? "Under the rain, a bell is tolling." : "Glass rings somewhere in the dark.").withStyle(ChatFormatting.AQUA));
		} else if (rank.atLeast(Rank.LANTERN) && luck < 0.3F) {
			for (int i = 0; i < 1 + rank.ordinal(); i++) {
				spawn(level, player, ModEntities.ASHEN_ROGUE, 18);
			}
			player.sendSystemMessage(Component.literal("Ash on the wind. You are being followed.").withStyle(ChatFormatting.RED));
		}
	}

	private static void spawn(ServerLevel level, ServerPlayer near, EntityType<?> type, int distance) {
		double a = level.getRandom().nextDouble() * Math.TAU;
		BlockPos at = near.blockPosition().offset((int) (Math.cos(a) * distance), 0, (int) (Math.sin(a) * distance));
		type.spawn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at), EntitySpawnReason.EVENT);
	}
}
