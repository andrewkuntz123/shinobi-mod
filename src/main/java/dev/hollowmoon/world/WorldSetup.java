package dev.hollowmoon.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Clan;
import java.util.Optional;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Decides where the village goes, and remembers it. Only brand-new worlds are changed automatically. */
public final class WorldSetup {
	private WorldSetup() {
	}

	public static final class State extends SavedData {
		private static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
			BlockPos.CODEC.optionalFieldOf("village").forGetter(s -> Optional.ofNullable(s.village))
		).apply(i, village -> {
			State state = new State();
			state.village = village.orElse(null);
			return state;
		}));
		public static final SavedDataType<State> TYPE = new SavedDataType<>(HollowMoon.id("world"), State::new, CODEC, DataFixTypes.LEVEL);
		private BlockPos village;
	}

	public static void init() {
		BuildQueue.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			ServerLevel level = server.overworld();
			WorldGenSettings settings = server.getDataStorage().get(WorldGenSettings.TYPE);
			boolean brandNew = level.getGameTime() < 20 && village(level) == null;
			if (brandNew && settings != null && settings.options().generateStructures()) {
				place(level, findSite(level));
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> welcome(handler.player));
		CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(Commands.literal("tsukikage")
			.then(Commands.literal("build").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(context -> {
				BlockPos at = BlockPos.containing(context.getSource().getPosition()).below();
				place(context.getSource().getServer().overworld(), at);
				context.getSource().sendSuccess(() -> Component.literal("Raising Tsukikage around " + at.toShortString()), true);
				return 1;
			}))
			.then(Commands.literal("where").executes(context -> {
				BlockPos at = village(context.getSource().getServer().overworld());
				context.getSource().sendSuccess(() -> Component.literal(at == null ? "This world has no village yet." : "Tsukikage lies at " + at.toShortString()), false);
				return at == null ? 0 : 1;
			}))));
	}

	/** Points newcomers at the village until they have picked a clan. */
	private static void welcome(ServerPlayer player) {
		BlockPos at = village(player.level().getServer().overworld());
		if (ShinobiData.of(player).clan() != Clan.NONE) {
			return;
		}
		player.sendSystemMessage(Component.literal("Press J to open the Shinobi Scroll and choose a clan.").withStyle(ChatFormatting.AQUA));
		if (at != null) {
			player.sendSystemMessage(Component.literal("Tsukikage lies at " + at.getX() + ", " + at.getZ() + ". Its gate faces south.").withStyle(ChatFormatting.GRAY));
		}
	}

	public static BlockPos village(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(State.TYPE).village;
	}

	public static void place(ServerLevel level, BlockPos center) {
		State state = level.getDataStorage().computeIfAbsent(State.TYPE);
		state.village = center;
		state.setDirty();
		Tsukikage.build(level, center, () -> dev.hollowmoon.entity.ModEntities.populate(level, center));
	}

	/** Flattest dry spot among a ring of candidates near spawn. */
	private static BlockPos findSite(ServerLevel level) {
		BlockPos spawn = level.getRespawnData().pos();
		BlockPos best = null;
		int bestScore = Integer.MAX_VALUE;
		for (int i = 0; i < 8; i++) {
			int x = spawn.getX() + (int) (Math.cos(i * Math.TAU / 8) * 190);
			int z = spawn.getZ() + (int) (Math.sin(i * Math.TAU / 8) * 190);
			int low = Integer.MAX_VALUE;
			int high = Integer.MIN_VALUE;
			int sum = 0;
			for (int s = 0; s < 5; s++) {
				int h = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x + (s == 1 ? 45 : s == 2 ? -45 : 0), z + (s == 3 ? 45 : s == 4 ? -45 : 0)) - 1;
				low = Math.min(low, h);
				high = Math.max(high, h);
				sum += h;
			}
			int score = high - low + Math.max(0, level.getSeaLevel() - low) * 4;
			if (score < bestScore) {
				bestScore = score;
				best = new BlockPos(x, Math.max(level.getSeaLevel() + 1, sum / 5 - 2), z);
			}
		}
		return best;
	}
}
