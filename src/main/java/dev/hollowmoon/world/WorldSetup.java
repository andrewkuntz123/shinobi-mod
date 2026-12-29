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
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Decides where the village goes, and remembers it. Only brand-new worlds are changed automatically. */
public final class WorldSetup {
	private static final String OLD = "This village is from before 0.14, and too small for that. /tsukikage build raises a large one where you stand, and it becomes this world's village.";

	private WorldSetup() {
	}

	public static final class State extends SavedData {
		private static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
			BlockPos.CODEC.optionalFieldOf("village").forGetter(s -> Optional.ofNullable(s.village)),
			Codec.BOOL.optionalFieldOf("school", false).forGetter(s -> s.school),
			Codec.INT.optionalFieldOf("stage", Chapter.COMPLETE).forGetter(s -> s.stage),
			Codec.INT.listOf().optionalFieldOf("progress", List.of()).forGetter(s -> List.of(s.progress[0], s.progress[1])),
			Codec.INT.optionalFieldOf("marks", 0).forGetter(s -> s.marks),
			Codec.BOOL.optionalFieldOf("large", false).forGetter(s -> s.large)
		).apply(i, (village, school, stage, progress, marks, large) -> {
			State state = new State();
			state.village = village.orElse(null);
			state.school = school;
			state.stage = stage;
			state.marks = marks;
			state.large = large;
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
		/** Which errands of the chapter are done, one bit each. */
		private int marks;
		/** Whether this is the large village. Those from before 0.14 are not. */
		private boolean large;
	}

	public static void init() {
		BuildQueue.init();
		Tsukikage.init();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> finishedOld = false);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			ServerLevel level = server.overworld();
			WorldGenSettings settings = server.getDataStorage().get(WorldGenSettings.TYPE);
			boolean brandNew = level.getGameTime() < 20 && village(level) == null;
			if (brandNew && settings != null && settings.options().generateStructures()) {
				long began = System.nanoTime();
				BlockPos site = findSite(level);
				HollowMoon.LOGGER.info("Tsukikage will stand at {}, chosen in {} ms", site.toShortString(), (System.nanoTime() - began) / 1_000_000);
				place(level, site);
				setStage(level, Chapter.BEFORE);
				// Nobody should have to walk home from the other side of a hill each time they fall.
				level.setRespawnData(new LevelData.RespawnData(GlobalPos.of(level.dimension(), site.offset(0, Town.LARGE.gate.getY(), Plan.RADIUS - 18)), 180, 0));
			}
			settleOldVillage(level);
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
				context.getSource().sendSuccess(() -> Component.literal(done ? "Tsukikage lies in ruins. Open the scroll and go to Village to rebuild it." : village(context.getSource().getServer().overworld()) != null && !large(context.getSource().getServer().overworld()) ? OLD : "There is no village to ruin, or it is being built."), true);
				return done ? 1 : 0;
			}))
			.then(Commands.literal("rebuild").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(context -> {
				boolean done = BuildQueue.isIdle() && Rebuild.complete(context.getSource().getServer().overworld());
				context.getSource().sendSuccess(() -> Component.literal(done ? "One chapter rebuilt." : "There is nothing to rebuild right now."), true);
				return done ? 1 : 0;
			}))
			.then(Commands.literal("attack").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(context -> {
				boolean started = Attack.start(context.getSource().getServer().overworld(), false);
				context.getSource().sendSuccess(() -> Component.literal(started ? "The moon opens." : village(context.getSource().getServer().overworld()) != null && !large(context.getSource().getServer().overworld()) ? OLD : "There is no village to show, or something is already happening."), true);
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
		if (state.village != null && !state.school && level.players().stream().anyMatch(player -> player.blockPosition().closerThan(state.village, Town.of(level).radius))) {
			state.school = true;
			state.setDirty();
			dev.hollowmoon.entity.ModEntities.settleSchool(level, state.village);
		}
	}

	/** A small village from before 0.14 whose rebuilding was not over: its missions are gone, so it is finished here. */
	private static void settleOldVillage(ServerLevel level) {
		State state = level.getDataStorage().computeIfAbsent(State.TYPE);
		if (state.village == null || state.large || state.stage >= Chapter.COMPLETE) {
			return;
		}
		// Eight chapters were all there were.
		int stage = state.stage;
		setStage(level, Chapter.COMPLETE);
		if (stage < 0 || stage >= 8) {
			return;
		}
		BlockPos center = state.village;
		state.school = true;
		Tsukikage.hold(level, center);
		OldTsukikage.finish(level, center, stage, () -> {
			dev.hollowmoon.entity.ModEntities.clear(level, center);
			dev.hollowmoon.entity.ModEntities.populate(level, center);
			Tsukikage.release(level, center);
			Rebuild.tellAll(level);
			HollowMoon.LOGGER.info("Finished the older, smaller village at {}", center.toShortString());
		});
		finishedOld = true;
	}

	private static boolean finishedOld;

	public static boolean large(ServerLevel level) {
		return level.getServer().overworld().getDataStorage().computeIfAbsent(State.TYPE).large;
	}

	static boolean marked(ServerLevel level, int spot) {
		return (level.getServer().overworld().getDataStorage().computeIfAbsent(State.TYPE).marks >> spot & 1) == 1;
	}

	static void mark(ServerLevel level, int spot) {
		State state = level.getServer().overworld().getDataStorage().computeIfAbsent(State.TYPE);
		state.marks |= 1 << spot;
		state.setDirty();
	}

	/** Points newcomers at the village until they have picked a clan. */
	public static void welcome(ServerPlayer player) {
		BlockPos at = village(player.level().getServer().overworld());
		if (finishedOld) {
			player.sendSystemMessage(Component.literal("While you were away, the builders finished Tsukikage. New villages are now six times as large, with new missions. /tsukikage build raises one where you stand.").withStyle(ChatFormatting.AQUA));
		}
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
		state.marks = 0;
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
		if (center == null || !large(level) || !BuildQueue.isIdle() || Attack.running() || Raid.running()) {
			return false;
		}
		ruinNow(level, center);
		return true;
	}

	/** Queues the fall of everything, and the morning after it. */
	public static void ruinNow(ServerLevel level, BlockPos center) {
		// From this moment the attack is over, even though the last walls are still coming down.
		setStage(level, 0);
		Tsukikage.hold(level, center);
		for (Ruin.District district : Ruin.District.values()) {
			Ruin.strike(level, center, district, null);
		}
		BuildQueue.add(() -> {
			afterTheFall(level);
			Tsukikage.release(level, center);
		});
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
		state.large = true;
		setStage(level, Chapter.COMPLETE);
		Tsukikage.build(level, center, () -> {
			dev.hollowmoon.entity.ModEntities.populate(level, center);
			Rebuild.tellAll(level);
		});
	}

	/** The flattest dry country within a walk of spawn. The generator is asked about the land, so no chunks are made for it. */
	private static BlockPos findSite(ServerLevel level) {
		BlockPos spawn = level.getRespawnData().pos();
		BlockPos best = null;
		double bestScore = Double.MAX_VALUE;
		int reach = Plan.RADIUS + 15;
		for (int distance = 230; distance <= 530; distance += 100) {
			for (int i = 0; i < 12; i++) {
				double turn = (i + distance / 100 % 2 * 0.5) * Math.TAU / 12;
				int x = spawn.getX() + (int) (Math.cos(turn) * distance);
				int z = spawn.getZ() + (int) (Math.sin(turn) * distance);
				double sum = 0;
				double squares = 0;
				double wet = 0;
				int count = 0;
				for (int s = 0; s < 25; s++) {
					// A spiral that covers the whole site evenly.
					double r = reach * Math.sqrt((s + 0.5) / 25);
					int h = height(level, x + (int) (Math.cos(s * 2.39996) * r), z + (int) (Math.sin(s * 2.39996) * r));
					wet += Math.max(0, level.getSeaLevel() - h);
					h = Math.max(h, level.getSeaLevel() - 6);
					sum += h;
					squares += h * h;
					count++;
				}
				double mean = sum / count;
				double score = Math.sqrt(Math.max(0, squares / count - mean * mean)) + wet / count * 1.5 + distance * 0.004;
				for (int out = 190; out <= 290; out += 25) {
					// The gate faces south, and should not open onto the sea.
					score += height(level, x, z + out) < level.getSeaLevel() ? 1.5 : 0;
				}
				if (score < bestScore) {
					bestScore = score;
					// The upper terrace ends up a little above the country around it.
					best = new BlockPos(x, Math.max(level.getSeaLevel() + 1, (int) mean - 2 * Plan.RISE + 3), z);
				}
			}
		}
		return best;
	}

	private static int height(ServerLevel level, int x, int z) {
		return level.getChunkSource().getGenerator().getFirstFreeHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState()) - 1;
	}
}
