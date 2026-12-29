package dev.hollowmoon.world;

import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.world.Mason.Style;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The Village Under the Crack. Two terraces ring a crater lake, and a splinter of the moon hangs over the water.
 * North holds the Warden's Spire, east the school, south the gate, west the proving grounds.
 */
public final class Tsukikage {
	public static final int RADIUS = 70;
	static final int LAKE = 15;
	static final int STEP_1 = 31;
	private static final int STEP_2 = 50;
	static final int WALL = 67;
	private static final int RAISE_TICKS = 110;
	private static final Style HOME = new Style(Blocks.DYED_TERRACOTTA.pick(DyeColor.WHITE), Blocks.STRIPPED_DARK_OAK_LOG, Blocks.CHERRY_PLANKS,
		Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILES);
	private static final Style CIVIC = new Style(Blocks.CALCITE, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_PLANKS,
		Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE_SLAB, Blocks.DARK_PRISMARINE);

	private final ServerLevel level;
	private final Mason mason;
	private final int cx;
	private final int cy;
	private final int cz;

	private Tsukikage(ServerLevel level, BlockPos center) {
		this.level = level;
		this.mason = new Mason(level);
		this.cx = center.getX();
		this.cy = center.getY();
		this.cz = center.getZ();
	}

	/** @param center the plaza surface: people stand on the block above it */
	public static void build(ServerLevel level, BlockPos center, Runnable whenDone) {
		new Tsukikage(level, center).plan(whenDone);
	}

	/** Height of the ground above the plaza at a distance from the lake. */
	public static int terrace(double r) {
		return r < STEP_1 ? 0 : r < STEP_2 ? 4 : 8;
	}

	private void plan(Runnable whenDone) {
		for (int x = -RADIUS; x <= RADIUS; x++) {
			int column = x;
			BuildQueue.add(() -> land(column, -RADIUS, 0));
			BuildQueue.add(() -> land(column, 1, RADIUS));
		}
		for (Direction way : Direction.Plane.HORIZONTAL) {
			BuildQueue.add(() -> road(way));
		}
		BuildQueue.add(this::moonShard);
		BuildQueue.add(this::spire);
		BuildQueue.add(this::signSchool);
		BuildQueue.add(this::market);
		BuildQueue.add(this::civicHouses);
		BuildQueue.add(this::provingGrounds);
		BuildQueue.add(this::undercroft);
		BuildQueue.add(this::gate);
		BuildQueue.add(this::approach);
		homes().forEach(home -> BuildQueue.add(() -> home(home)));
		BuildQueue.add(this::greenery);
		BuildQueue.add(() -> {
			HollowMoon.LOGGER.info("Tsukikage finished at {} {} {}", cx, cy, cz);
			whenDone.run();
		});
	}

	private void land(int dx, int from, int to) {
		for (int dz = from; dz <= to; dz++) {
			double r = Math.sqrt(dx * dx + dz * dz);
			if (r > RADIUS) {
				continue;
			}
			int x = cx + dx;
			int z = cz + dz;
			int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
			int top = cy + terrace(r);
			for (int y = surface; y > top; y--) {
				mason.set(x, y, z, Blocks.AIR);
			}
			int bottom = Math.min(top - 6, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1);
			boolean ledge = Math.abs(r - STEP_1) < 1.2 || Math.abs(r - STEP_2) < 1.2;
			for (int y = Math.max(bottom, top - 40); y < top; y++) {
				mason.set(x, y, z, ledge || r > WALL - 1 ? Blocks.DEEPSLATE_BRICKS : y > top - 4 ? Blocks.DIRT : Blocks.STONE);
			}
			mason.set(x, top, z, ground(r, dx, dz, ledge));
			if (r < LAKE) {
				// Flat worlds are thin: keep the lakebed inside the world, or swimmers fall out of it.
				int depth = Math.min((int) Math.round(6 * Math.sqrt(1 - r * r / (LAKE * LAKE))), top - level.getMinY());
				for (int d = 0; d <= depth; d++) {
					mason.set(x, top - d, z, d == depth ? r < 5 ? Blocks.SEA_LANTERN : Blocks.CALCITE : Blocks.WATER);
				}
			} else if (r < LAKE + 1.4) {
				mason.set(x, top + 1, z, Blocks.POLISHED_DEEPSLATE_WALL);
			}
			wall(dx, dz, r);
		}
	}

	private void wall(int dx, int dz, double r) {
		if (r > WALL - 1.2 && r <= WALL + 1.2) {
			for (int h = 1; h <= 7; h++) {
				mason.set(cx + dx, cy + terrace(r) + h, cz + dz, h == 7 ? Blocks.DEEPSLATE_TILES : h == 1 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_BRICKS);
			}
		}
	}

	private static Block ground(double r, int dx, int dz, boolean ledge) {
		if (ledge) {
			return Blocks.POLISHED_DEEPSLATE;
		}
		if (r < STEP_1) {
			// Broken-ring inlay, the mark of the village.
			double turn = Math.atan2(dz, dx);
			if (Math.abs(r - 23) < 0.8 && (turn < 0.6 || turn > 1.5)) {
				return Blocks.CALCITE;
			}
			return ((dx * 7 + dz * 13) & 7) == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS;
		}
		return Blocks.GRASS_BLOCK;
	}

	/** Road from the plaza to the wall, with stairs up each terrace. */
	private void road(Direction way) {
		int fx = way.getStepX();
		int fz = way.getStepZ();
		for (int d = LAKE + 2; d < WALL; d++) {
			for (int w = -3; w <= 3; w++) {
				int x = cx + fx * d + fz * w;
				int z = cz + fz * d + fx * w;
				int top = cy + climb(d);
				for (int y = top + 1; y <= top + 6; y++) {
					mason.set(x, y, z, Blocks.AIR);
				}
				boolean stair = climb(d) > climb(d - 1);
				if (stair && Math.abs(w) < 3) {
					mason.set(x, top, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, way));
				} else {
					mason.set(x, top, z, Math.abs(w) == 3 ? Blocks.POLISHED_DEEPSLATE : Blocks.STONE_BRICKS);
				}
				for (int y = top - 1; y > cy - 1; y--) {
					mason.set(x, y, z, Blocks.STONE_BRICKS);
				}
			}
			if (d % 8 == 0) {
				mason.lampPost(cx + fx * d + fz * 4, cy + terrace(d) + 1, cz + fz * d + fx * 4);
				mason.lampPost(cx + fx * d - fz * 4, cy + terrace(d) + 1, cz + fz * d - fx * 4);
			}
		}
	}

	static int climb(int d) {
		return Math.clamp(d - (STEP_1 - 3), 0, 4) + Math.clamp(d - (STEP_2 - 3), 0, 4);
	}

	/** A jagged splinter of the moon with a glowing crack, floating above the lake. */
	private void moonShard() {
		int my = cy + 27;
		for (int dy = -13; dy <= 13; dy++) {
			double t = dy / 13.0;
			double radius = 6.5 * Math.pow(1 - Math.abs(t), 0.62) * (dy < 0 ? 0.85 : 1);
			for (int dx = -7; dx <= 7; dx++) {
				for (int dz = -7; dz <= 7; dz++) {
					double facet = Math.max(Math.abs(dx * 0.92 + dz * 0.38), Math.abs(dz * 0.92 - dx * 0.38)) * 1.12 + ((dx * 5 + dz * 11 + dy * 3) & 3) * 0.12;
					if (facet > radius) {
						continue;
					}
					double crack = dx - Math.sin(dy * 0.7) * 1.6;
					Block block = Math.abs(crack) < 0.8 ? Blocks.PEARLESCENT_FROGLIGHT
						: Math.abs(crack) < 1.8 ? Blocks.AMETHYST_BLOCK
						: ((dx * 3 + dy * 7 + dz) & 7) == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.CALCITE;
					mason.set(cx + dx, my + dy, cz + dz, block);
				}
			}
		}
		for (int i = 0; i < 9; i++) {
			double a = i * Math.TAU / 9;
			int x = cx + (int) Math.round(Math.cos(a) * 10);
			int z = cz + (int) Math.round(Math.sin(a) * 10);
			int y = my - 5 + (i * 5) % 11;
			mason.box(x, y, z, x, y + 1 + i % 2, z, Blocks.CALCITE);
			mason.set(x, y - 1, z, Blocks.PEARLESCENT_FROGLIGHT);
		}
	}

	/** Seven tapering tiers beside the north road. */
	private void spire() {
		int x = cx;
		int z = cz - 57;
		int y = cy + 8;
		mason.box(x - 9, y, z - 6, x + 9, y, z + 6, Blocks.POLISHED_DEEPSLATE);
		for (int tier = 0; tier < 7; tier++) {
			int r = 6 - (tier + 1) / 2;
			int ty = y + 1 + tier * 6;
			mason.storey(x, ty, z, r, Math.min(r, 6), 4, CIVIC);
			mason.roof(x, ty + 5, z, r, Math.min(r, 6), CIVIC, tier == 6);
		}
		mason.box(x, y + 47, z, x, y + 53, z, Blocks.LIGHTNING_ROD.weathering().unaffected());
		mason.box(x - 1, y + 2, z + 6, x + 1, y + 4, z + 6, Blocks.AIR);
	}

	private void signSchool() {
		int x = cx + 57;
		int y = cy + 8;
		mason.house(x, y, cz + 13, 5, 8, 2, Direction.WEST, CIVIC);
		mason.house(x, y, cz - 13, 5, 8, 2, Direction.WEST, CIVIC);
		for (int z = cz - 4; z <= cz + 4; z += 4) {
			mason.set(x + 4, y + 1, z, Blocks.TARGET);
			mason.set(x + 4, y + 2, z, Blocks.TARGET);
		}
	}

	private void market() {
		Block[] cloth = {Blocks.CHERRY_SLAB, Blocks.DARK_PRISMARINE_SLAB, Blocks.WARPED_SLAB, Blocks.CRIMSON_SLAB};
		for (int i = 0; i < 12; i++) {
			double a = (i + 0.5) * Math.TAU / 12;
			if (Math.min(Math.abs(Math.sin(a)), Math.abs(Math.cos(a))) < 0.2) {
				continue;
			}
			int x = cx + (int) Math.round(Math.cos(a) * 26);
			int z = cz + (int) Math.round(Math.sin(a) * 26);
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					mason.set(x + dx, cy + 4, z + dz, cloth[i % cloth.length]);
					if (Math.abs(dx) == 2 && Math.abs(dz) == 2) {
						mason.box(x + dx, cy + 1, z + dz, x + dx, cy + 3, z + dz, Blocks.DARK_OAK_FENCE);
					}
				}
			}
			mason.box(x - 1, cy + 1, z, x + 1, cy + 1, z, Blocks.BARREL);
			mason.lantern(x, cy + 3, z, true);
		}
	}

	private void civicHouses() {
		int y = cy + 4;
		mason.house(cx + 28, y, cz + 28, 5, 5, 2, Direction.WEST, CIVIC);
		mason.set(cx + 25, y + 1, cz + 31, Blocks.BREWING_STAND);
		mason.house(cx - 28, y, cz - 28, 6, 5, 2, Direction.EAST, CIVIC);
		for (int dx = -5; dx <= 5; dx++) {
			mason.box(cx - 28 + dx, y + 1, cz - 32, cx - 28 + dx, y + 3, cz - 32, Blocks.BOOKSHELF);
		}
		mason.house(cx + 28, y, cz - 28, 5, 4, 1, Direction.WEST, HOME);
		mason.box(cx + 25, y + 1, cz - 26, cx + 29, y + 1, cz - 26, Blocks.SMOKER);
	}

	private void provingGrounds() {
		int x = cx - 57;
		int y = cy + 8;
		for (int dx = -7; dx <= 7; dx++) {
			for (int dz = -20; dz <= 20; dz++) {
				if (Math.abs(dz) > 4 && Math.hypot(dx + 57 - 57 + (x - cx), dz) < WALL - 3) {
					boolean rim = Math.abs(dx) == 7 || Math.abs(dz) == 20 || Math.abs(dz) == 5;
					mason.set(x + dx, y, cz + dz, rim ? Blocks.POLISHED_DEEPSLATE : Blocks.SAND);
				}
			}
		}
		for (int i = 0; i < 6; i++) {
			int z = cz + (i < 3 ? -16 + i * 4 : 8 + (i - 3) * 4);
			int px = x + (i % 2 == 0 ? -2 : 3);
			mason.box(px, y + 1, z, px, y + 2, z, Blocks.STRIPPED_DARK_OAK_LOG);
			mason.set(px, y + 3, z, Blocks.HAY_BLOCK);
		}
	}

	/** Hidden archive under the south plaza, reached by a ladder behind the market. */
	private void undercroft() {
		int y = cy - 9;
		int z = cz + 23;
		int x = cx + 9;
		mason.box(x - 7, y - 1, z - 5, x + 7, y + 5, z + 5, Blocks.POLISHED_BLACKSTONE_BRICKS);
		mason.box(x - 6, y, z - 4, x + 6, y + 4, z + 4, Blocks.AIR);
		for (int px = x - 4; px <= x + 4; px += 4) {
			mason.box(px, y, z - 3, px, y + 4, z - 3, Blocks.CHISELED_POLISHED_BLACKSTONE);
			mason.box(px, y, z + 3, px, y + 4, z + 3, Blocks.CHISELED_POLISHED_BLACKSTONE);
			mason.set(px, y + 5, z, Blocks.PEARLESCENT_FROGLIGHT);
			mason.lantern(px, y, z - 2, false);
			mason.lantern(px, y, z + 2, false);
		}
		mason.set(x, y, z, Blocks.LODESTONE);
		for (int h = y; h <= cy; h++) {
			mason.set(x + 6, h, z, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.WEST));
		}
		mason.set(x + 6, cy + 1, z, Blocks.AIR);
	}

	private void gate() {
		int y = cy + 8;
		int z = cz + WALL;
		mason.box(cx - 4, y + 1, z - 2, cx + 4, y + 8, z + 2, Blocks.AIR);
		for (int side = -1; side <= 1; side += 2) {
			mason.box(cx + side * 5, y + 1, z, cx + side * 5, y + 12, z, Blocks.CRIMSON_STEM);
			mason.lantern(cx + side * 3, y + 9, z, true);
		}
		mason.box(cx - 6, y + 10, z, cx + 6, y + 10, z, Blocks.CRIMSON_STEM);
		mason.box(cx - 8, y + 13, z - 1, cx + 8, y + 13, z + 1, Blocks.DARK_PRISMARINE);
		mason.box(cx - 9, y + 14, z, cx + 9, y + 14, z, Blocks.DARK_PRISMARINE_SLAB);
	}

	/** Stairway from the gate that follows the land, up or down, until it meets ground that can be walked on. */
	private void approach() {
		int y = cy + 8;
		boolean descending = false;
		for (int d = RADIUS - 1; d < RADIUS + 120; d++) {
			int z = cz + d;
			if (d > RADIUS && opensOnto(y, z, descending)) {
				return;
			}
			int change = d <= RADIUS ? 0 : Integer.compare(ground(cx, z), y);
			int step = change > 0 ? y + 1 : y;
			for (int w = -4; w <= 4; w++) {
				int x = cx + w;
				boolean rail = Math.abs(w) == 4;
				int land = ground(x, z);
				for (int h = Math.max(step + 7, Math.min(land + 9, step + 60)); h > step; h--) {
					mason.set(x, h, z, Blocks.AIR);
				}
				int floor = this.level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
				for (int h = step - 1; h > Math.max(floor, step - 60); h--) {
					mason.set(x, h, z, Blocks.DEEPSLATE_BRICKS);
				}
				if (rail || change == 0) {
					mason.set(x, step, z, rail ? Blocks.POLISHED_DEEPSLATE : Blocks.STONE_BRICKS);
				} else {
					mason.set(x, step, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
						.setValue(StairBlock.FACING, change < 0 ? Direction.NORTH : Direction.SOUTH));
				}
			}
			if (d % 7 == 0) {
				mason.lampPost(cx - 4, step + 1, z);
				mason.lampPost(cx + 4, step + 1, z);
			}
			y += change;
			descending = change < 0;
		}
		HollowMoon.LOGGER.warn("The gate road ran out before it reached open ground");
	}

	/** True when someone leaving the road at this height can keep walking: dry, clear, and no step higher than one block.
	 * The last stair down already stands one block above y, so from there the land must not be any lower. */
	private boolean opensOnto(int y, int z, boolean descending) {
		if (descending && ground(cx, z) < y) {
			return false;
		}
		for (int ahead = 0; ahead < 8; ahead++) {
			int next = ground(cx, z + ahead);
			BlockPos top = new BlockPos(cx, next, z + ahead);
			if (Math.abs(next - y) > 1 || !level.getFluidState(top).isEmpty() || blocks(top.above()) || blocks(top.above(2))) {
				return false;
			}
			y = next;
		}
		return true;
	}

	private boolean blocks(BlockPos pos) {
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	/** Highest land or water surface, looking through trees and plants. */
	private int ground(int x, int z) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
		while (at.getY() > level.getMinY() && level.getFluidState(at).isEmpty()
			&& (!blocks(at) || level.getBlockState(at).is(BlockTags.LOGS) || level.getBlockState(at).is(BlockTags.LEAVES))) {
			at.move(Direction.DOWN);
		}
		return at.getY();
	}

	/** One home: where it stands, which way it opens, and how tall it is. */
	record Home(int dx, int dz, int ring, Direction front, int floors) {
	}

	static List<Home> homes() {
		List<Home> homes = new ArrayList<>();
		for (int ring = 0; ring < 2; ring++) {
			int count = ring == 0 ? 12 : 20;
			double r = ring == 0 ? 40.5 : 58;
			for (int i = 0; i < count; i++) {
				double a = (i + 0.5) * Math.TAU / count;
				int dx = (int) Math.round(Math.cos(a) * r);
				int dz = (int) Math.round(Math.sin(a) * r);
				boolean road = Math.min(Math.abs(dx), Math.abs(dz)) < 10;
				boolean civicCorner = ring == 0 && Math.abs(Math.abs(dx) - Math.abs(dz)) < 8 && !(dx < 0 && dz > 0);
				boolean reserved = ring == 1 && (Math.abs(dz) < 25 || dz < 0 && Math.abs(dx) < 16);
				if (road || civicCorner || reserved) {
					continue;
				}
				Direction front = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.WEST : Direction.EAST : dz > 0 ? Direction.NORTH : Direction.SOUTH;
				homes.add(new Home(dx, dz, ring, front, 1 + (i * 7 + ring) % 2));
			}
		}
		return homes;
	}

	private void home(Home home) {
		mason.house(cx + home.dx, cy + (home.ring == 0 ? 4 : 8), cz + home.dz, 3, 3, home.floors, home.front, HOME);
	}

	/**
	 * Puts one chapter of the village back the way it was, from the ground up over a few seconds.
	 * Rubble in the way is cleared, and chests with something in them are left alone.
	 */
	static void restore(ServerLevel level, BlockPos center, Chapter chapter, Runnable whenDone) {
		Tsukikage work = new Tsukikage(level, center);
		Map<BlockPos, BlockState> plan = work.mason.sketch();
		switch (chapter) {
			case ROAD -> {
				work.mend();
				Direction.Plane.HORIZONTAL.forEach(work::road);
			}
			case MENDER -> work.civicHouses();
			case SCHOOL -> {
				work.signSchool();
				work.provingGrounds();
			}
			case MARKET -> work.market();
			case GATE -> {
				for (int dx = -RADIUS; dx <= RADIUS; dx++) {
					for (int dz = -RADIUS; dz <= RADIUS; dz++) {
						work.wall(dx, dz, Math.sqrt(dx * dx + dz * dz));
					}
				}
				// The other three roads end in an alcove.
				for (int w = -3; w <= 3; w++) {
					for (int h = 1; h <= 6; h++) {
						for (Direction way : List.of(Direction.EAST, Direction.WEST, Direction.NORTH)) {
							int d = WALL - 1;
							work.mason.set(center.getX() + way.getStepX() * d + way.getStepZ() * w, center.getY() + climb(d) + h, center.getZ() + way.getStepZ() * d + way.getStepX() * w, Blocks.AIR);
						}
					}
				}
				work.gate();
			}
			case HOMES -> homes().forEach(work::home);
			case SPIRE -> work.spire();
			case SHARD -> {
				work.mend();
				work.moonShard();
				work.greenery();
			}
		}
		work.sweep(plan, chapter);
		// Clear first, then build upward.
		List<Map.Entry<BlockPos, BlockState>> order = plan.entrySet().stream().filter(entry -> level.getBlockState(entry.getKey()) != entry.getValue())
			.sorted(Comparator.comparingInt(entry -> entry.getValue().isAir() ? Integer.MIN_VALUE : entry.getKey().getY())).toList();
		int slice = Math.max(1, order.size() / RAISE_TICKS + 1);
		for (int from = 0; from < order.size(); from += slice) {
			List<Map.Entry<BlockPos, BlockState>> part = order.subList(from, Math.min(order.size(), from + slice));
			BuildQueue.addSlowly(() -> {
				part.forEach(entry -> Mason.place(level, entry.getKey(), entry.getValue()));
				BlockPos spark = part.get(part.size() / 2).getKey();
				level.sendParticles(ParticleTypes.END_ROD, true, false, spark.getX() + 0.5, spark.getY() + 0.5, spark.getZ() + 0.5, 6, 2, 1, 2, 0.02);
			});
		}
		BuildQueue.add(whenDone);
	}

	/** Fills the gouges and scorch marks, but not the floors of houses. */
	private void mend() {
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				double r = Math.sqrt(dx * dx + dz * dz);
				if (r > RADIUS || r < LAKE) {
					continue;
				}
				int top = cy + terrace(r);
				if (r < LAKE + 1.4) {
					mason.set(cx + dx, top + 1, cz + dz, Blocks.POLISHED_DEEPSLATE_WALL);
				}
				if (Math.min(Math.abs(dx), Math.abs(dz)) <= 3) {
					continue;
				}
				boolean ledge = Math.abs(r - STEP_1) < 1.2 || Math.abs(r - STEP_2) < 1.2;
				int gouge = Ruin.gouge(dx, dz, r);
				for (int y = top - gouge; y <= top; y++) {
					BlockState now = level.getBlockState(new BlockPos(cx + dx, y, cz + dz));
					if (gouge > 0 && now.isAir() || Ruin.isScorched(now) || y == top && now.is(Blocks.DIRT)) {
						mason.set(cx + dx, y, cz + dz, y == top ? ground(r, dx, dz, ledge) : ledge || r > WALL - 1 ? Blocks.DEEPSLATE_BRICKS : Blocks.DIRT);
					}
				}
			}
		}
	}

	/** Adds the rubble lying where this chapter builds, and under the last chapter all that is left. */
	private void sweep(Map<BlockPos, BlockState> plan, Chapter chapter) {
		Set<Long> columns = new HashSet<>();
		for (BlockPos pos : plan.keySet()) {
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					columns.add(BlockPos.asLong(pos.getX() + x, 0, pos.getZ() + z));
				}
			}
		}
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				double r = Math.sqrt(dx * dx + dz * dz);
				boolean here = chapter == Chapter.SHARD || chapter == Chapter.ROAD && r <= STEP_1 || columns.contains(BlockPos.asLong(cx + dx, 0, cz + dz)) && chapter != Chapter.ROAD;
				if (r > RADIUS || r < LAKE + 1 || !here) {
					continue;
				}
				int top = Ruin.surface(dx, dz, r);
				BlockPos lawn = new BlockPos(cx + dx, cy + top, cz + dz);
				if (level.getBlockState(lawn).is(Blocks.DIRT)) {
					// Grass dies under rubble.
					plan.putIfAbsent(lawn, Blocks.GRASS_BLOCK.defaultBlockState());
				}
				for (int h = 1; h <= 14; h++) {
					BlockPos pos = new BlockPos(cx + dx, cy + top + h, cz + dz);
					if (Ruin.isRubble(level.getBlockState(pos))) {
						plan.putIfAbsent(pos, Blocks.AIR.defaultBlockState());
					}
				}
			}
		}
	}

	private void greenery() {
		int[][] trees = {{12, 47}, {-13, 46}, {46, 12}, {-46, 12}, {46, -12}, {-46, -12}, {13, -46}, {-13, -46}, {35, 45}, {-36, 45}, {-18, 36}, {18, 36}, {-47, 38}, {47, 38}};
		for (int[] tree : trees) {
			int top = cy + terrace(Math.hypot(tree[0], tree[1]));
			mason.blossom(cx + tree[0], top + 1, cz + tree[1], 5 + (tree[0] & 1));
		}
	}
}
