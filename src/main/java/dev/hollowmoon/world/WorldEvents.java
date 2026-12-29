package dev.hollowmoon.world;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.RivalShinobi;
import dev.hollowmoon.entity.Style;
import dev.hollowmoon.progression.Rank;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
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
			if (server.getTickCount() % CHECK_EVERY == 0) {
				patrol(server.overworld());
			}
		});
	}

	/** One nightly check of every player who can be found. Returns how many were. */
	public static int patrol(ServerLevel level) {
		if (!level.isDarkOutside() || level.getDifficulty() == Difficulty.PEACEFUL) {
			return 0;
		}
		if (level.getRandom().nextFloat() < 0.08F && WorldSetup.village(level) != null && Rebuild.raidsAllowed(level) && defended(level)) {
			Raid.start(level);
		}
		return (int) level.players().stream().filter(player -> player.isAlive() && !player.isCreative() && !player.isSpectator())
			.filter(player -> encounter(level, player, level.getRandom().nextFloat())).count();
	}

	/** Decides what finds this player tonight. Luck runs from 0 to 1, and lower means rarer. True if something came. */
	public static boolean encounter(ServerLevel level, ServerPlayer player, float luck) {
		if (dev.hollowmoon.squad.Exam.sitting(player)) {
			return false;
		}
		BlockPos village = WorldSetup.village(level);
		if (village != null && Math.hypot(player.getX() - village.getX(), player.getZ() - village.getZ()) < Town.of(level).radius + 20) {
			return false;
		}
		Rank rank = ShinobiData.of(player).rank();
		if (rank.atLeast(Rank.BLADE) && luck < 0.05F) {
			boolean rain = level.isRaining();
			spawn(level, player, rain ? ModEntities.DROWNED_BELL : ModEntities.GLASS_STAG, 26);
			player.sendSystemMessage(Component.literal(rain ? "Under the rain, a bell is tolling." : "Glass rings somewhere in the dark.").withStyle(ChatFormatting.AQUA));
			return true;
		}
		if (rank.atLeast(Rank.LANTERN) && luck < 0.15F) {
			Style.Village from = Style.Village.values()[level.getRandom().nextInt(Style.Village.values().length)];
			for (int i = 0; i < 1 + rank.ordinal(); i++) {
				if (spawn(level, player, ModEntities.RIVAL, 18) instanceof RivalShinobi rival) {
					rival.school(from.styles.get(i % from.styles.size()));
				}
			}
			player.sendSystemMessage(Component.literal("A patrol from " + from.title + ", " + from.epithet + ", has your trail.").withStyle(ChatFormatting.RED));
			return true;
		}
		if (rank.atLeast(Rank.LANTERN) && luck < 0.3F) {
			for (int i = 0; i < 1 + rank.ordinal(); i++) {
				spawn(level, player, ModEntities.ASHEN_ROGUE, 18);
			}
			player.sendSystemMessage(Component.literal("Ash on the wind. You are being followed.").withStyle(ChatFormatting.RED));
			return true;
		}
		return false;
	}

	/** Raiders only come when there is someone worth fighting at home. */
	private static boolean defended(ServerLevel level) {
		BlockPos village = WorldSetup.village(level);
		return level.players().stream().anyMatch(player -> !player.isCreative() && !player.isSpectator() && player.isAlive()
			&& player.blockPosition().closerThan(village, Town.of(level).radius) && ShinobiData.of(player).rank().atLeast(Rank.LANTERN));
	}

	private static Entity spawn(ServerLevel level, ServerPlayer near, EntityType<?> type, int distance) {
		double a = level.getRandom().nextDouble() * Math.TAU;
		BlockPos at = near.blockPosition().offset((int) (Math.cos(a) * distance), 0, (int) (Math.sin(a) * distance));
		return type.spawn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at), EntitySpawnReason.EVENT);
	}
}
