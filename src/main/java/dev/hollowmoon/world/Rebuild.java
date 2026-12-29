package dev.hollowmoon.world;

import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.entity.Role;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.progression.Progression;
import dev.hollowmoon.tutorial.Lesson;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Runs the rebuilding missions. The village belongs to everyone, so progress is kept with the world and every player adds to it. */
public final class Rebuild {
	/** Who stayed through the night of the attack. */
	public static final Set<Role> SURVIVORS = Set.of(Role.ISHE, Role.TOMA, Role.QUILL, Role.VESPER, Role.NETTLE);

	private Rebuild() {
	}

	public static void init() {
		Errands.init();
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			if (world instanceof ServerLevel level && player instanceof ServerPlayer who && Ruin.isRubble(state) && inVillage(level, pos)) {
				advance(who, Chapter.Kind.CLEAR, 1);
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			tell(handler.player);
			Lesson.catchUp(handler.player);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 0) {
				Errands.tick(server.overworld());
				if (server.overworld().getDifficulty() == Difficulty.PEACEFUL) {
					check(server.overworld());
				}
			}
		});
	}

	public static Chapter chapter(ServerLevel level) {
		return WorldSetup.village(level) == null ? null : Chapter.at(WorldSetup.stage(level));
	}

	public static boolean inVillage(ServerLevel level, BlockPos pos) {
		BlockPos village = WorldSetup.village(level);
		return village != null && level == level.getServer().overworld() && Town.of(level).holds(village, pos, 12);
	}

	/** Counts something a player did toward the current chapter. */
	public static void advance(ServerPlayer player, Chapter.Kind kind, int amount) {
		ServerLevel level = player.level().getServer().overworld();
		Chapter chapter = chapter(level);
		if (chapter == null || !BuildQueue.isIdle()) {
			return;
		}
		boolean moved = false;
		for (int i = 0; i < chapter.tasks.size(); i++) {
			Chapter.Task task = chapter.tasks.get(i);
			if (task.kind() == kind && WorldSetup.progress(level, i) < task.amount()) {
				WorldSetup.setProgress(level, i, Math.min(task.amount(), WorldSetup.progress(level, i) + amount));
				moved = true;
				player.sendOverlayMessage(Component.literal(chapter.title + ": " + task.text().toLowerCase(java.util.Locale.ROOT) + "  " + WorldSetup.progress(level, i) + " / " + task.amount()).withStyle(ChatFormatting.GOLD));
			}
		}
		if (moved) {
			Lesson.REBUILD.done(player);
			tellAll(level);
			check(level);
		}
	}

	/** Hands over whatever the current chapter needs from the player's inventory. Returns how many items were taken. */
	public static int deliver(ServerPlayer player) {
		ServerLevel level = player.level();
		Chapter chapter = chapter(level.getServer().overworld());
		if (chapter == null || !BuildQueue.isIdle()) {
			return 0;
		}
		if (!inVillage(level, player.blockPosition())) {
			say(player, "Bring it to the village first.", ChatFormatting.GRAY);
			return 0;
		}
		int taken = 0;
		Inventory inventory = player.getInventory();
		for (int i = 0; i < chapter.tasks.size(); i++) {
			Chapter.Task task = chapter.tasks.get(i);
			int need = task.kind() == Chapter.Kind.BRING ? task.amount() - WorldSetup.progress(level, i) : 0;
			for (int slot = 0; slot < inventory.getContainerSize() && need > 0; slot++) {
				ItemStack stack = inventory.getItem(slot);
				if (!stack.isEmpty() && task.wanted().test(stack)) {
					int part = Math.min(need, stack.getCount());
					stack.shrink(part);
					need -= part;
					taken += part;
					WorldSetup.setProgress(level, i, task.amount() - need);
				}
			}
		}
		if (taken == 0) {
			say(player, "You are not carrying anything the builders still need.", ChatFormatting.GRAY);
			return 0;
		}
		inventory.setChanged();
		say(player, "The builders take " + taken + (taken == 1 ? " item." : " items."), ChatFormatting.AQUA);
		Lesson.REBUILD.done(player);
		tellAll(level);
		check(level);
		return taken;
	}

	/** Lights the ward lamp, which calls the raid that the spire chapter is about. */
	public static boolean light(ServerPlayer player) {
		ServerLevel level = player.level();
		Chapter chapter = chapter(level.getServer().overworld());
		if (chapter == null || chapter.tasks.stream().noneMatch(task -> task.kind() == Chapter.Kind.DEFEND) || !inVillage(level, player.blockPosition()) || !BuildQueue.isIdle()) {
			return false;
		}
		return Raid.start(level);
	}

	private static boolean finished(ServerLevel level, Chapter chapter) {
		boolean peaceful = level.getDifficulty() == Difficulty.PEACEFUL;
		for (int i = 0; i < chapter.tasks.size(); i++) {
			Chapter.Task task = chapter.tasks.get(i);
			// Nothing can be fought on Peaceful, so fighting is not asked for there.
			boolean excused = peaceful && (task.kind() == Chapter.Kind.SLAY || task.kind() == Chapter.Kind.DEFEND);
			if (!excused && WorldSetup.progress(level, i) < task.amount()) {
				return false;
			}
		}
		return true;
	}

	private static void check(ServerLevel level) {
		Chapter chapter = chapter(level);
		if (chapter != null && BuildQueue.isIdle() && finished(level, chapter)) {
			complete(level);
		}
	}

	/** Finishes the current chapter: that part of the village rises again and its people come home. */
	public static boolean complete(ServerLevel level) {
		Chapter chapter = chapter(level);
		BlockPos center = WorldSetup.village(level);
		if (chapter == null) {
			return false;
		}
		WorldSetup.setStage(level, chapter.ordinal() + 1);
		tellAll(level);
		boolean last = chapter.ordinal() + 1 == Chapter.COMPLETE;
		for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
			Payloads.send(player, new Payloads.Intro(last ? "Tsukikage stands" : chapter.title, last ? "The shard is lit. Sleep well, whatever you are." : "Rebuilt: " + chapter.restores, 0xFFFFD27A));
			say(player, "Rebuilding " + (chapter.ordinal() + 1) + " of " + Chapter.COMPLETE + " complete: " + chapter.title + " (+" + chapter.renown + " renown)", ChatFormatting.AQUA);
			Progression.award(player, chapter.renown);
		}
		raise(level, center, chapter);
		Tsukikage.restore(level, center, chapter, () -> {
			Errands.tidy(level, center, chapter);
			comeHome(level, center, chapter);
			unbury(level, center);
			if (last) {
				Payloads.broadcast(level, "shard_lit@2.8", Vec3.atCenterOf(center.above(Plan.SHARD_UP)), Vec3.ZERO, 0, 300);
			}
		});
		return true;
	}

	private static void raise(ServerLevel level, BlockPos center, Chapter chapter) {
		int size = switch (chapter) {
			case SPIRE -> 95;
			case SHARD -> 80;
			case ARCHIVE, GATE, SCHOOL -> 28;
			default -> 16;
		};
		for (int[] spot : switch (chapter) {
			case ROAD -> new int[][] {{0, 48}, {0, 80}, {0, 118}, {0, -80}, {80, 0}, {-80, 0}, {62, 62}, {-62, -62}};
			case MENDER -> new int[][] {{44, 50}, {56, 50}};
			case CANALS -> new int[][] {{35, -35}, {-35, 35}, {55, -55}, {-55, 55}, {80, -80}, {-80, 80}, {104, -104}, {-104, 104}};
			case SCHOOL -> new int[][] {{146, 0}, {125, 27}, {125, -27}, {-133, 18}, {-133, -18}};
			case MARKET -> new int[][] {{42, 20}, {-20, 42}, {20, -42}, {-42, -20}, {0, 88}, {0, 144}};
			case STEAM -> new int[][] {{71, -36}, {71, -22}, {-76, 33}, {-66, 24}};
			case ARCHIVE -> new int[][] {{-54, -52}, {-31, -73}, {-104, -104}};
			case LOWER -> homeSpots(true);
			case GATE -> new int[][] {{0, 163}, {62, 150}, {-62, 150}, {115, 115}, {-115, 115}, {150, 62}, {-150, 62}, {115, -115}, {-115, -115}};
			case UPPER -> homeSpots(false);
			case SPIRE -> new int[][] {{0, Plan.SPIRE_Z}, {22, Plan.SPIRE_Z + 4}, {-22, Plan.SPIRE_Z + 4}};
			case SHARD -> new int[][] {{0, 0}, {101, 101}};
		}) {
			Payloads.broadcast(level, "raise", Vec3.atBottomCenterOf(center.offset(spot[0], Plan.surface(spot[0], spot[1]) + 1, spot[1])), new Vec3(size, 0, 0), 0, 260);
		}
	}

	private static int[][] homeSpots(boolean lower) {
		List<Plan.Home> homes = Plan.homes().stream().filter(home -> home.ring() < 2 == lower).toList();
		return java.util.stream.IntStream.range(0, 12).mapToObj(i -> homes.get(i * homes.size() / 12)).map(home -> new int[] {home.dx(), home.dz()}).toArray(int[][]::new);
	}

	private static void comeHome(ServerLevel level, BlockPos center, Chapter chapter) {
		switch (chapter) {
			case MENDER -> {
				// Whoever was dug out stays. If the chapter was skipped by command, the rest get up by themselves.
				List<Resident> folk = level.getEntitiesOfClass(Resident.class, new AABB(center).inflate(Plan.RADIUS, 60, Plan.RADIUS), resident -> resident.role().ordinal() >= Role.WEAVER.ordinal());
				folk.forEach(resident -> resident.setTrapped(false));
				ModEntities.settleFolk(level, center, Math.min(6, folk.size()), 6);
			}
			case SCHOOL -> ModEntities.settleSchool(level, center);
			case MARKET -> ModEntities.settleFolk(level, center, 6, 16);
			case STEAM -> {
				ModEntities.settle(level, center, Role.BRAM);
				ModEntities.settleFolk(level, center, 16, 20);
			}
			case LOWER -> ModEntities.settleFolk(level, center, 20, 38);
			case UPPER -> ModEntities.settleFolk(level, center, 38, Plan.FOLK);
			default -> {
			}
		}
	}

	/** Anyone standing where a wall now is gets lifted out of it. */
	private static void unbury(ServerLevel level, BlockPos center) {
		for (LivingEntity who : level.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(Plan.RADIUS + 2, 100, Plan.RADIUS + 2), who -> !who.isSpectator())) {
			for (int up = 1; up < 60 && !level.noCollision(who, who.getBoundingBox().deflate(0.05)); up++) {
				Vec3 to = who.position().add(0, 1, 0);
				if (who instanceof ServerPlayer player) {
					player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot());
				} else {
					who.snapTo(to.x, to.y, to.z, who.getYRot(), who.getXRot());
				}
			}
		}
	}

	/** Clears a standing space in the rubble. */
	public static void pocket(ServerLevel level, BlockPos at) {
		for (int h = 0; h < 2; h++) {
			if (Ruin.isRubble(level.getBlockState(at.above(h)))) {
				level.setBlock(at.above(h), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
			}
		}
	}

	/** Techniques break rubble too. */
	public static void shatter(ServerPlayer player, Vec3 at, double radius) {
		ServerLevel level = player.level();
		if (chapter(level.getServer().overworld()) == null || !inVillage(level, BlockPos.containing(at))) {
			return;
		}
		Errands.blast(player, at, radius);
		int reach = (int) Math.min(3, Math.ceil(radius));
		List<BlockPos> broken = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at).offset(-reach, -reach, -reach), BlockPos.containing(at).offset(reach, reach, reach))) {
			// Only what lies on the ground, not the scars in it.
			if (broken.size() < 6 && Ruin.isRubble(level.getBlockState(pos)) && !level.getBlockState(pos.below()).isAir()
				&& level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty() && pos.getY() > ground(level, pos)) {
				broken.add(pos.immutable());
			}
		}
		broken.forEach(pos -> level.destroyBlock(pos, false, player));
		if (!broken.isEmpty()) {
			advance(player, Chapter.Kind.CLEAR, broken.size());
		}
	}

	private static int ground(ServerLevel level, BlockPos pos) {
		BlockPos center = WorldSetup.village(level);
		int dx = pos.getX() - center.getX();
		int dz = pos.getZ() - center.getZ();
		return center.getY() + Town.of(level).surface(dx, dz);
	}

	/** Raids wait until there is a gate to defend. */
	static boolean raidsAllowed(ServerLevel level) {
		return WorldSetup.stage(level) > Chapter.GATE.ordinal();
	}

	public static void tell(ServerPlayer player) {
		ServerLevel level = player.level().getServer().overworld();
		int stage = WorldSetup.village(level) == null ? Chapter.COMPLETE + 1 : WorldSetup.stage(level);
		Payloads.send(player, new Payloads.Village(stage, WorldSetup.progress(level, 0), WorldSetup.progress(level, 1)));
	}

	public static void tellAll(ServerLevel level) {
		level.getServer().getPlayerList().getPlayers().forEach(Rebuild::tell);
	}

	private static void say(ServerPlayer player, String text, ChatFormatting color) {
		player.sendSystemMessage(Component.literal(text).withStyle(color));
	}
}
