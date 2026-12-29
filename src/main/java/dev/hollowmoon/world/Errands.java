package dev.hollowmoon.world;

import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.entity.Role;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.story.Attack;
import java.util.List;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The parts of a chapter that happen at marked places: braziers to light, splinters to break, pages to pick up, people to dig out.
 * Each place that is still waiting shows a pillar of light, so it can be found from across the village. Which ones are done is
 * kept with the world as one bit each.
 */
public final class Errands {
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS;
	private static final Role[] BURIED = {Role.WEAVER, Role.MASON, Role.GARDENER, Role.LAMPLIGHTER, Role.CARPENTER, Role.FISHER};
	private static final String[] PAGES = {
		"\"Hana, lamplighter. Left her ladder where the next one would find it.\"",
		"\"Two brothers, stonecutters. They argued about the third tier until the end.\"",
		"\"The woman from the noodle stall, who never told anyone her name. We write: the woman from the noodle stall.\"",
		"\"Idris, nine years old, who counted the fish. There were forty-one.\"",
		"\"Gate watch, second bell. All six of them stayed.\"",
		"\"Old Per, who said the moon was humming. We laughed.\"",
		"\"Mirel and her goat. The goat came back.\"",
		"\"This page is blank. Nettle says to leave it so.\""};

	private Errands() {
	}

	public static void init() {
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer who && !player.isSpectator()) {
				Chapter.Kind kind = kind(who.level());
				if ((kind == Chapter.Kind.LIGHT || kind == Chapter.Kind.PAGE) && touch(who, hit.getBlockPos())) {
					return InteractionResult.SUCCESS_SERVER;
				}
			}
			return InteractionResult.PASS;
		});
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer who && state.is(Blocks.BUDDING_AMETHYST) && kind(who.level()) == Chapter.Kind.SPLINTER) {
				touch(who, pos);
			}
		});
	}

	/** What the marked places of the current chapter are, or null when it has none. */
	private static Chapter.Kind kind(ServerLevel level) {
		Chapter chapter = level == level.getServer().overworld() ? Rebuild.chapter(level) : null;
		return chapter == null ? null : kind(chapter);
	}

	private static Chapter.Kind kind(Chapter chapter) {
		return chapter.tasks.stream().map(Chapter.Task::kind)
			.filter(kind -> kind == Chapter.Kind.LIGHT || kind == Chapter.Kind.SPLINTER || kind == Chapter.Kind.PAGE || kind == Chapter.Kind.FIND).findFirst().orElse(null);
	}

	/** The places in the world that are still waiting, and nothing once they are all done. */
	public static List<BlockPos> waiting(ServerLevel level) {
		Chapter chapter = Rebuild.chapter(level);
		if (chapter == null) {
			return List.of();
		}
		BlockPos center = WorldSetup.village(level);
		List<BlockPos> spots = Plan.spots(chapter);
		return java.util.stream.IntStream.range(0, spots.size()).filter(i -> !WorldSetup.marked(level, i)).mapToObj(i -> center.offset(spots.get(i))).toList();
	}

	/** Does the errand at a place, if one is waiting there: on the block itself, or on the one under it. */
	private static boolean touch(ServerPlayer player, BlockPos pos) {
		ServerLevel level = player.level();
		if (!BuildQueue.isIdle()) {
			return false;
		}
		for (BlockPos spot : waiting(level)) {
			if (spot.equals(pos) || spot.below().equals(pos)) {
				finish(player, spot);
				return true;
			}
		}
		return false;
	}

	/** Techniques light braziers and break splinters too. */
	static void blast(ServerPlayer player, Vec3 at, double radius) {
		Chapter.Kind kind = kind(player.level());
		if (kind != Chapter.Kind.LIGHT && kind != Chapter.Kind.SPLINTER || !BuildQueue.isIdle()) {
			return;
		}
		for (BlockPos spot : waiting(player.level())) {
			if (Vec3.atCenterOf(spot).distanceTo(at) <= Math.min(radius, 7) + 1) {
				finish(player, spot);
			}
		}
	}

	private static void finish(ServerPlayer player, BlockPos spot) {
		ServerLevel level = player.level();
		Chapter chapter = Rebuild.chapter(level);
		if (chapter == null) {
			return;
		}
		int index = Plan.spots(chapter).indexOf(spot.subtract(WorldSetup.village(level)));
		if (index < 0 || WorldSetup.marked(level, index)) {
			return;
		}
		Chapter.Kind kind = kind(chapter);
		WorldSetup.mark(level, index);
		Vec3 middle = Vec3.atCenterOf(spot);
		switch (kind) {
			case LIGHT -> {
				level.setBlock(spot, fire(true), QUIET);
				Payloads.broadcast(level, "errand_done", middle, new Vec3(0, 0, 0));
			}
			case SPLINTER -> {
				clear(level, spot);
				Payloads.broadcast(level, "maw_shatter", middle, Vec3.ZERO);
				Payloads.broadcast(level, "errand_done", middle, new Vec3(1, 0, 0));
				if (level.getDifficulty() != Difficulty.PEACEFUL) {
					for (int side = -1; side <= 1; side += 2) {
						EntityTypes.HUSK.spawn(level, spot.offset(side * 4, 1, side * 4), EntitySpawnReason.TRIGGERED);
					}
				}
			}
			case PAGE -> {
				level.setBlock(spot, Blocks.AIR.defaultBlockState(), QUIET);
				Payloads.broadcast(level, "errand_done", middle, new Vec3(2, 0, 0));
				player.sendSystemMessage(Component.literal(PAGES[index % PAGES.length]).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
			}
			default -> Payloads.broadcast(level, "raise", Vec3.atBottomCenterOf(spot), new Vec3(3, 0, 0));
		}
		Rebuild.advance(player, kind, 1);
	}

	/** Someone was dug out. */
	public static void freed(ServerPlayer player, BlockPos where) {
		for (BlockPos spot : waiting(player.level())) {
			if (kind(player.level()) == Chapter.Kind.FIND && spot.closerThan(where, 8)) {
				finish(player, spot);
				return;
			}
		}
	}

	private static BlockState fire(boolean lit) {
		return Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit).setValue(CampfireBlock.SIGNAL_FIRE, lit);
	}

	/** Every two seconds: puts back whatever is missing where someone could see it, and marks it. */
	static void tick(ServerLevel level) {
		Chapter.Kind kind = kind(level);
		if (kind == null || !BuildQueue.isIdle() || Attack.running()) {
			return;
		}
		for (BlockPos spot : waiting(level)) {
			if (!level.areEntitiesLoaded(ChunkPos.containing(spot).pack())) {
				continue;
			}
			place(level, kind, spot);
			Payloads.broadcast(level, "errand", Vec3.atCenterOf(spot), new Vec3(kind == Chapter.Kind.SPLINTER ? 1 : kind == Chapter.Kind.PAGE ? 2 : kind == Chapter.Kind.FIND ? 3 : 0, 0, 0), 0, 260);
		}
	}

	private static void place(ServerLevel level, Chapter.Kind kind, BlockPos spot) {
		switch (kind) {
			case LIGHT -> {
				if (!level.getBlockState(spot).is(Blocks.SOUL_CAMPFIRE) || level.getBlockState(spot).getValue(CampfireBlock.LIT)) {
					level.setBlock(spot.below(), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), QUIET);
					level.setBlock(spot, fire(false), QUIET);
					level.setBlock(spot.above(), Blocks.AIR.defaultBlockState(), QUIET);
				}
			}
			case PAGE -> {
				if (!level.getBlockState(spot).is(Blocks.LECTERN)) {
					level.setBlock(spot, Blocks.LECTERN.defaultBlockState(), QUIET);
					level.setBlock(spot.above(), Blocks.AIR.defaultBlockState(), QUIET);
				}
			}
			case SPLINTER -> {
				if (!level.getBlockState(spot).is(Blocks.BUDDING_AMETHYST)) {
					for (int h = -2; h <= 5; h++) {
						for (Direction way : Direction.Plane.HORIZONTAL) {
							int reach = way.getAxis() == Direction.Axis.X ? 2 : 3;
							if (h < reach) {
								level.setBlock(spot.relative(way).above(h), Blocks.AMETHYST_BLOCK.defaultBlockState(), QUIET);
							}
						}
						level.setBlock(spot.above(h), Blocks.AMETHYST_BLOCK.defaultBlockState(), QUIET);
					}
					// The heart is in reach from two sides.
					level.setBlock(spot, Blocks.BUDDING_AMETHYST.defaultBlockState(), QUIET);
					for (int h = 0; h < 3; h++) {
						level.setBlock(spot.relative(Direction.SOUTH).above(h), Blocks.AIR.defaultBlockState(), QUIET);
						level.setBlock(spot.relative(Direction.NORTH).above(h), Blocks.AIR.defaultBlockState(), QUIET);
					}
				}
			}
			case FIND -> {
				if (level.getEntitiesOfClass(Resident.class, new AABB(spot).inflate(5), Resident::trapped).isEmpty()) {
					ModEntities.trap(level, spot, BURIED[Math.floorMod(spot.getX() + spot.getZ(), BURIED.length)]);
				}
			}
			default -> {
			}
		}
	}

	private static void clear(ServerLevel level, BlockPos spot) {
		for (BlockPos pos : BlockPos.betweenClosed(spot.offset(-1, -2, -1), spot.offset(1, 5, 1))) {
			if (level.getBlockState(pos).is(Blocks.AMETHYST_BLOCK) || level.getBlockState(pos).is(Blocks.BUDDING_AMETHYST)) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
			}
		}
	}

	/** Takes care of whatever nobody got to, when a chapter is finished by command. */
	static void tidy(ServerLevel level, BlockPos center, Chapter chapter) {
		Chapter.Kind kind = kind(chapter);
		if (kind == null) {
			return;
		}
		for (BlockPos offset : Plan.spots(chapter)) {
			BlockPos spot = center.offset(offset);
			switch (kind) {
				case LIGHT -> {
					level.setBlock(spot.below(), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), QUIET);
					level.setBlock(spot, fire(true), QUIET);
				}
				case PAGE -> {
					if (level.getBlockState(spot).is(Blocks.LECTERN)) {
						level.setBlock(spot, Blocks.AIR.defaultBlockState(), QUIET);
					}
				}
				case SPLINTER -> clear(level, spot);
				default -> {
				}
			}
		}
	}
}
