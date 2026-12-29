package dev.hollowmoon.world;

import dev.hollowmoon.world.Mason.Style;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The village as it was before 0.14: 140 blocks across. New ones are no longer built this way. This is kept so that a
 * village which was still in ruins when its world was updated can be finished.
 */
final class OldTsukikage {
	private static final int RADIUS = 70;
	static final int LAKE = 15;
	static final int STEP_1 = 31;
	private static final int STEP_2 = 50;
	static final int WALL = 67;
	private static final Style HOME = new Style(Blocks.DYED_TERRACOTTA.pick(DyeColor.WHITE), Blocks.STRIPPED_DARK_OAK_LOG, Blocks.CHERRY_PLANKS,
		Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILES);
	private static final Style CIVIC = new Style(Blocks.CALCITE, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_PLANKS,
		Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE_SLAB, Blocks.DARK_PRISMARINE);

	private final ServerLevel level;
	private final Mason mason;
	private final int cx;
	private final int cy;
	private final int cz;

	private OldTsukikage(ServerLevel level, BlockPos center) {
		this.level = level;
		this.mason = new Mason(level);
		this.cx = center.getX();
		this.cy = center.getY();
		this.cz = center.getZ();
	}

	/** Height of the ground above the plaza at a distance from the lake. */
	static int terrace(double r) {
		return r < STEP_1 ? 0 : r < STEP_2 ? 4 : 8;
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

	/** Finishes a village that was still being rebuilt when the larger one came. Chapters below the stage already stand. */
	static void finish(ServerLevel level, BlockPos center, int stage, Runnable whenDone) {
		OldTsukikage work = new OldTsukikage(level, center);
		BuildQueue.add(() -> {
			work.clear();
			work.mend();
			if (stage < 1) {
				Direction.Plane.HORIZONTAL.forEach(work::road);
			}
			if (stage < 2) {
				work.civicHouses();
			}
			if (stage < 3) {
				work.signSchool();
				work.provingGrounds();
			}
			if (stage < 4) {
				work.market();
			}
			if (stage < 5) {
				for (int dx = -RADIUS; dx <= RADIUS; dx++) {
					for (int dz = -RADIUS; dz <= RADIUS; dz++) {
						work.wall(dx, dz, Math.sqrt(dx * dx + dz * dz));
					}
				}
				work.gate();
			}
			if (stage < 6) {
				homes().forEach(work::home);
			}
			if (stage < 7) {
				work.spire();
			}
			work.moonShard();
			work.greenery();
		});
		BuildQueue.add(whenDone);
	}

	/** Takes away the rubble. */
	private void clear() {
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				double r = Math.sqrt(dx * dx + dz * dz);
				if (r > RADIUS || r < LAKE + 1) {
					continue;
				}
				int across = Math.min(Math.abs(dx), Math.abs(dz));
				int top = cy + (across <= 3 ? climb(Math.max(Math.abs(dx), Math.abs(dz))) : terrace(r));
				for (int h = 1; h <= 14; h++) {
					BlockPos pos = new BlockPos(cx + dx, top + h, cz + dz);
					if (Ruin.isRubble(level.getBlockState(pos))) {
						mason.set(pos.getX(), pos.getY(), pos.getZ(), Blocks.AIR);
					}
				}
			}
		}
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
				int gouge = gouge(dx, dz, r);
				for (int y = top - gouge; y <= top; y++) {
					BlockState now = level.getBlockState(new BlockPos(cx + dx, y, cz + dz));
					if (gouge > 0 && now.isAir() || Ruin.isScorched(now) || y == top && now.is(Blocks.DIRT)) {
						mason.set(cx + dx, y, cz + dz, y == top ? ground(r, dx, dz, ledge) : ledge || r > WALL - 1 ? Blocks.DEEPSLATE_BRICKS : Blocks.DIRT);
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

	/** How deep the claws went here. Roads, the lake shore and the spire were spared. */
	private static int gouge(int dx, int dz, double r) {
		if (Math.min(Math.abs(dx), Math.abs(dz)) <= 4 || r < LAKE + 3 || Math.abs(dx) <= 9 && Math.abs(dz + 57) <= 9) {
			return 0;
		}
		double along = dz / 70.0;
		double line = 21 * along + 17 + 3 * Math.sin(along * 4);
		for (int i = -1; i <= 1; i++) {
			double off = Math.abs(dx - line - i * 7);
			if (off < 1.7 && Ruin.noise(dz * 0.12, i * 9 + 60) > 0.3) {
				return off < 0.8 ? 2 : 1;
			}
		}
		return 0;
	}
}
