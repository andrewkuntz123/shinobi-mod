package dev.hollowmoon.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.moon.InnerMoon;
import dev.hollowmoon.story.Attack;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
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
			BlockPos.CODEC.optionalFieldOf("village").forGetter(s -> Optional.ofNullable(s.village)),
			Codec.BOOL.optionalFieldOf("school", false).forGetter(s -> s.school),
			Codec.INT.optionalFieldOf("stage", Chapter.COMPLETE).forGetter(s -> s.stage),
			Codec.INT.listOf().optionalFieldOf("progress", List.of()).forGetter(s -> List.of(s.progress[0], s.progress[1]))
		).apply(i, (village, school, stage, progress) -> {
			State state = new State();
			state.village = village.orElse(null);
			state.school = school;
			state.stage = stage;
			for (int n = 0; n < Math.min(2, progress.size()); n++) {
				state.progress[n] = progress.get(n);
			}
			return state;
		}));
		public static final SavedDataType<State> TYPE = new SavedDataType<>(HollowMoon.id("world"), State::new, CODEC, DataFixTypes.LEVEL);
		private BlockPos village;
		/** Whether the captain and the examiner have moved in. Villages from before 0.11 start without them. */
		private boolean school;
		/** Which rebuilding chapter is next. Villages from before 0.12 were never attacked, so they count as complete. */
		private int stage = Chapter.COMPLETE;
		private final int[] progress = new int[2];
	}

	public static void init() {
		BuildQueue.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			ServerLevel level = server.overworld();
			WorldGenSettings settings = server.getDataStorage().get(WorldGenSettings.TYPE);
			boolean brandNew = level.getGameTime() < 20 && village(level) == null;
			if (brandNew && settings != null && settings.options().generateStructures()) {
				place(level, findSite(level));
				setStage(level, Chapter.BEFORE);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 0) {
				welcomeSchool(server.overworld());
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
			.then(Commands.literal("raid").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(context -> {
				boolean started = Raid.start(context.getSource().getServer().overworld());
				context.getSource().sendSuccess(() -> Component.literal(started ? "Raiders are on the road." : "There can be no raid right now."), true);
				return started ? 1 : 0;
			}))
			.then(Commands.literal("ruin").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(context -> {
				boolean done = ruin(context.getSource().getServer().overworld());
				context.getSource().sendSuccess(() -> Component.literal(done ? "Tsukikage lies in ruins. Open the scroll and go to Village to rebuild it." : "There is no village to ruin, or it is being built."), true);
				return done ? 1 : 0;
			}))
			.then(Commands.literal("rebuild").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(context -> {
				boolean done = BuildQueue.isIdle() && Rebuild.complete(context.getSource().getServer().overworld());
				context.getSource().sendSuccess(() -> Component.literal(done ? "One chapter rebuilt." : "There is nothing to rebuild right now."), true);
				return done ? 1 : 0;
			}))
			.then(Commands.literal("attack").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(context -> {
				boolean started = Attack.start(context.getSource().getServer().overworld(), false);
				context.getSource().sendSuccess(() -> Component.literal(started ? "The moon opens." : "There is no village to show, or something is already happening."), true);
				return started ? 1 : 0;
			}))
			.then(Commands.literal("moon").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(context -> {
				boolean opened = InnerMoon.enter(context.getSource().getPlayerOrException());
				context.getSource().sendSuccess(() -> Component.literal(opened ? "The shard opens." : "The shard stays shut."), true);
				return opened ? 1 : 0;
			}))
			.then(Commands.literal("where").executes(context -> {
				BlockPos at = village(context.getSource().getServer().overworld());
				context.getSource().sendSuccess(() -> Component.literal(at == null ? "This world has no village yet." : "Tsukikage lies at " + at.toShortString()), false);
				return at == null ? 0 : 1;
			}))));
	}

	/** Once someone is close enough for the streets to be loaded, an older village gets its two new residents. */
	private static void welcomeSchool(ServerLevel level) {
		State state = level.getDataStorage().computeIfAbsent(State.TYPE);
		if (state.village != null && !state.school && level.players().stream().anyMatch(player -> player.blockPosition().closerThan(state.village, 60))) {
			state.school = true;
			state.setDirty();
			dev.hollowmoon.entity.ModEntities.settleSchool(level, state.village);
		}
	}

	/** Points newcomers at the village until they have picked a clan. */
	public static void welcome(ServerPlayer player) {
		BlockPos at = village(player.level().getServer().overworld());
		if (ShinobiData.of(player).clan() != Clan.NONE) {
			return;
		}
		if (stage(player.level().getServer().overworld()) == Chapter.BEFORE) {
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

	public static int stage(ServerLevel level) {
		return level.getServer().overworld().getDataStorage().computeIfAbsent(State.TYPE).stage;
	}

	public static void setStage(ServerLevel level, int stage) {
		State state = level.getServer().overworld().getDataStorage().computeIfAbsent(State.TYPE);
		state.stage = stage;
		state.progress[0] = 0;
		state.progress[1] = 0;
		state.setDirty();
	}

	public static int progress(ServerLevel level, int task) {
		return level.getServer().overworld().getDataStorage().computeIfAbsent(State.TYPE).progress[task];
	}

	static void setProgress(ServerLevel level, int task, int amount) {
		State state = level.getServer().overworld().getDataStorage().computeIfAbsent(State.TYPE);
		state.progress[task] = amount;
		state.setDirty();
	}

	/** Knocks down the whole village at once, with nobody watching. */
	public static boolean ruin(ServerLevel level) {
		BlockPos center = village(level);
		if (center == null || !BuildQueue.isIdle() || Attack.running() || Raid.running()) {
			return false;
		}
		for (Ruin.District district : Ruin.District.values()) {
			Ruin.strike(level, center, district, null);
		}
		BuildQueue.add(() -> afterTheFall(level));
		return true;
	}

	/** The morning after: only the survivors are left, and the rebuilding can start. */
	public static void afterTheFall(ServerLevel level) {
		setStage(level, 0);
		dev.hollowmoon.entity.ModEntities.scatter(level, village(level));
		Rebuild.tellAll(level);
	}

	/** Builds the village whole and lived-in. */
	public static void place(ServerLevel level, BlockPos center) {
		State state = level.getDataStorage().computeIfAbsent(State.TYPE);
		state.village = center;
		state.school = true;
		setStage(level, Chapter.COMPLETE);
		Tsukikage.build(level, center, () -> {
			dev.hollowmoon.entity.ModEntities.populate(level, center);
			Rebuild.tellAll(level);
		});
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
			for (int out = 80; out <= 180; out += 20) {
				// The gate faces south, and should not open onto the sea. Asked of the generator, so no chunks are made for it.
				int floor = level.getChunkSource().getGenerator().getFirstFreeHeight(x, z + out, Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState());
				score += floor < level.getSeaLevel() ? 6 : 0;
			}
			if (score < bestScore) {
				bestScore = score;
				best = new BlockPos(x, Math.max(level.getSeaLevel() + 1, sum / 5 - 2), z);
			}
		}
		return best;
	}
}
