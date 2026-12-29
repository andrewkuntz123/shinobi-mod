package dev.hollowmoon.world;

import dev.hollowmoon.world.Mason.Style;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;

/**
 * Where everything in Tsukikage stands, as plain geometry around the plaza. The builders, the ruin, the missions and the
 * scene all read it from here, so they can never disagree. North is -z. Heights are blocks above the plaza.
 */
public final class Plan {
	public static final int RADIUS = 170;
	/** How far outside the wall the land is eased into the village, so that no cliff is left. */
	static final int APRON = 28;
	public static final int LAKE = 34;
	static final int STEP_1 = 62;
	static final int STEP_2 = 106;
	static final int WALL = 163;
	public static final int RISE = 6;
	/** The two ring streets, one on each terrace. */
	static final int STREET_1 = 88;
	static final int STREET_2 = 128;
	/** Half the width of an avenue. */
	static final int LANE = 4;
	/** The heart of the shard. */
	public static final int SHARD_UP = 58;
	static final int SPIRE_Z = -132;
	static final int ARENA_X = -133;
	/** The square inside the gate, where the ward lamp burns. */
	public static final int WARD_Z = 118;
	/** Where the two canals begin, on the north-east and south-west diagonals. */
	private static final double SPRING = 148;

	static final Style WHITE = new Style(Blocks.DYED_TERRACOTTA.pick(DyeColor.WHITE), Blocks.STRIPPED_DARK_OAK_LOG, Blocks.CHERRY_PLANKS,
		Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILES);
	static final Style CLAY = new Style(Blocks.MUD_BRICKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS,
		Blocks.NETHER_BRICK_STAIRS, Blocks.NETHER_BRICK_SLAB, Blocks.NETHER_BRICKS);
	static final Style ASH = new Style(Blocks.CALCITE, Blocks.SPRUCE_LOG, Blocks.BIRCH_PLANKS,
		Blocks.RED_NETHER_BRICK_STAIRS, Blocks.RED_NETHER_BRICK_SLAB, Blocks.RED_NETHER_BRICKS);
	static final Style CIVIC = new Style(Blocks.CALCITE, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_PLANKS,
		Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE_SLAB, Blocks.DARK_PRISMARINE);

	private Plan() {
	}

	/** One home: its middle, half its size, the ring it belongs to (0 is the innermost), which way it opens, and its look. */
	public record Home(int dx, int dz, int rx, int rz, int ring, Direction front, int floors, Style style) {
	}

	/** Land that belongs to a landmark, so no home is put there. */
	private record Yard(int x0, int z0, int x1, int z1) {
	}

	private static final List<Yard> YARDS = List.of(
		new Yard(38, 40, 62, 60), // Mender's House
		new Yard(-66, -62, -42, -41), // Archive of Names
		new Yard(62, -40, 80, -18), // kitchens
		new Yard(-82, 16, -60, 42), // bathhouse
		new Yard(20, 63, 40, 80), // moon forge
		new Yard(-40, -82, -22, -63), // teahouse
		new Yard(-30, -160, 30, -104), // Warden's Spire
		new Yard(106, -38, 160, 38), // Sign School
		new Yard(-160, -38, -106, 38), // Proving Grounds
		new Yard(-13, 106, 13, 134), // ward square
		new Yard(-117, -117, -88, -88), // shrine
		new Yard(88, 88, 114, 114), // the Great Blossom
		new Yard(-86, 115, -54, 137)); // paddies

	private static final double[] RINGS = {74, 98, 116.5, 140, 153};
	private static final int[] SLOTS = {28, 34, 38, 44, 48};
	private static final boolean[] OUTWARD = {true, false, true, false, false};
	private static final int[][] SIZES = {{4, 4}, {4, 3}, {3, 4}, {3, 3}, {3, 2}, {2, 3}};
	private static final List<Home> HOMES = layOut();

	/** Height of the ground at a distance from the middle of the lake. */
	public static int terrace(double r) {
		return r < STEP_1 ? 0 : r < STEP_2 ? RISE : 2 * RISE;
	}

	/** Height of an avenue at a distance from the middle, with its stairs. */
	static int climb(int d) {
		return Math.clamp(d - (STEP_1 - 4), 0, RISE) + Math.clamp(d - (STEP_2 - 4), 0, RISE);
	}

	static boolean avenue(int dx, int dz) {
		return Math.min(Math.abs(dx), Math.abs(dz)) <= LANE && Math.max(Math.abs(dx), Math.abs(dz)) > LAKE + 2;
	}

	/** Height of the walking surface. */
	public static int surface(int dx, int dz) {
		return avenue(dx, dz) ? climb(Math.max(Math.abs(dx), Math.abs(dz))) : terrace(Math.sqrt(dx * dx + dz * dz));
	}

	static boolean street(double r) {
		return Math.abs(r - STREET_1) <= 2.6 || Math.abs(r - STREET_2) <= 2.6;
	}

	/** Distance from the middle line of the canals. */
	static double offCanal(double dx, double dz) {
		return Math.abs(dx + dz) / Math.sqrt(2);
	}

	/** Where the canals and their two pools lie, not counting the lake. */
	static boolean canal(int dx, int dz) {
		double r = Math.sqrt(dx * dx + dz * dz);
		return r >= LAKE && (r < SPRING && offCanal(dx, dz) <= 2.2 || pool(dx, dz) <= 8.5);
	}

	/** Distance from the middle of the nearer pool. */
	static double pool(double dx, double dz) {
		double s = Math.signum(dx - dz) * SPRING / Math.sqrt(2);
		return Math.hypot(dx - s, dz + s);
	}

	static boolean bank(int dx, int dz) {
		double r = Math.sqrt(dx * dx + dz * dz);
		return r >= LAKE && !canal(dx, dz) && (r < SPRING && offCanal(dx, dz) <= 3.7 || pool(dx, dz) <= 10);
	}

	/** Where a street crosses a canal. */
	static boolean bridge(int dx, int dz) {
		double r = Math.sqrt(dx * dx + dz * dz);
		return (street(r) || Math.abs(r - 48) <= 2.6) && offCanal(dx, dz) <= 3.7;
	}

	public static List<Home> homes() {
		return HOMES;
	}

	private static List<Home> layOut() {
		List<Home> homes = new ArrayList<>();
		for (int ring = 0; ring < RINGS.length; ring++) {
			for (int i = 0; i < SLOTS[ring]; i++) {
				double a = (i + 0.5 + (ring % 2) * 0.3) * Math.TAU / SLOTS[ring];
				int dx = (int) Math.round(Math.cos(a) * RINGS[ring]);
				int dz = (int) Math.round(Math.sin(a) * RINGS[ring]);
				settle(homes, ring, dx, dz, front(ring, dx, dz));
			}
		}
		// Then the gaps: lanes stay two blocks wide.
		for (int ring = 0; ring < RINGS.length; ring++) {
			for (int out = -4; out <= 4; out += 2) {
				for (int i = 0; i < 240; i++) {
					double a = i * Math.TAU / 240;
					int dx = (int) Math.round(Math.cos(a) * (RINGS[ring] + out));
					int dz = (int) Math.round(Math.sin(a) * (RINGS[ring] + out));
					if (Ruin.hash(dx, dz, 74) < 0.7) {
						settle(homes, ring, dx, dz, front(ring, dx, dz));
					}
				}
			}
		}
		return List.copyOf(homes);
	}

	/** Homes turn toward their street. */
	private static Direction front(int ring, int dx, int dz) {
		Direction in = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.WEST : Direction.EAST : dz > 0 ? Direction.NORTH : Direction.SOUTH;
		return OUTWARD[ring] ? in.getOpposite() : in;
	}

	/** Puts the largest home here that there is room for, if any. */
	private static void settle(List<Home> homes, int ring, int dx, int dz, Direction front) {
		int first = (int) (Ruin.hash(dx, dz, 71) * 4);
		for (int k = 0; k < SIZES.length; k++) {
			int[] size = SIZES[k < 4 ? (first + k) % 4 : k];
			int floors = 1 + (int) (Ruin.hash(dx, dz, 72) * 2.7);
			double look = Ruin.hash(dx, dz, 73);
			Home home = new Home(dx, dz, size[0], size[1], ring, front, floors, look < 0.5 ? WHITE : look < 0.78 ? CLAY : ASH);
			if (fits(home, homes)) {
				homes.add(home);
				return;
			}
		}
	}

	private static boolean fits(Home home, List<Home> others) {
		// The eaves reach two blocks past the walls.
		int ex = home.rx + 2;
		int ez = home.rz + 2;
		for (Yard yard : YARDS) {
			if (home.dx + ex >= yard.x0 && home.dx - ex <= yard.x1 && home.dz + ez >= yard.z0 && home.dz - ez <= yard.z1) {
				return false;
			}
		}
		for (Home other : others) {
			if (Math.abs(home.dx - other.dx) <= ex + other.rx + 2 && Math.abs(home.dz - other.dz) <= ez + other.rz + 2) {
				return false;
			}
		}
		int level = terrace(Math.hypot(home.dx, home.dz));
		for (int x = -ex; x <= ex; x++) {
			for (int z = -ez; z <= ez; z++) {
				int dx = home.dx + x;
				int dz = home.dz + z;
				double r = Math.sqrt(dx * dx + dz * dz);
				boolean ledge = terrace(r + 1.5) != level || terrace(r - 1.5) != level;
				if (ledge || r > WALL - 3 || street(r) || Math.min(Math.abs(dx), Math.abs(dz)) <= LANE + 2 || canal(dx, dz) || bank(dx, dz)) {
					return false;
				}
			}
		}
		return true;
	}

	/** Where the nth of the village's working people lives: always on a street or the plaza, never in a wall. */
	public static int[] folk(int i) {
		double r = i % 4 == 0 ? 48 : i % 4 == 1 ? STREET_1 : STREET_2;
		double a = i * 2.39996 + 0.35;
		for (int tries = 0; tries < 40; tries++, a += 0.17) {
			int dx = (int) Math.round(Math.cos(a) * r);
			int dz = (int) Math.round(Math.sin(a) * r);
			boolean open = offCanal(dx, dz) > 7 && Math.min(Math.abs(dx), Math.abs(dz)) > 9;
			for (Yard yard : YARDS) {
				open &= dx < yard.x0 - 1 || dx > yard.x1 + 1 || dz < yard.z0 - 1 || dz > yard.z1 + 1;
			}
			if (open) {
				return new int[] {dx, dz};
			}
		}
		return new int[] {8, 44};
	}

	/** How many people live here who have no name of their own. */
	public static final int FOLK = 64;

	/** Whether the watchtower at this angle exists: none stands on the gate or behind the great yards. */
	static List<int[]> towers() {
		List<int[]> towers = new ArrayList<>();
		for (int i = 0; i < 16; i++) {
			double a = (i + 0.5) * Math.TAU / 16;
			towers.add(new int[] {(int) Math.round(Math.cos(a) * WALL), (int) Math.round(Math.sin(a) * WALL)});
		}
		return towers;
	}

	/** Where the errands of a chapter wait, as block positions around the plaza: the block that is lit, broken or picked up. */
	static List<BlockPos> spots(Chapter chapter) {
		List<BlockPos> spots = new ArrayList<>();
		switch (chapter) {
			case ROAD -> {
				for (int[] at : new int[][] {{6, 152}, {-6, 133}, {6, 97}, {-6, 80}, {12, 48}, {-12, -48}, {48, 12}, {-48, -12}}) {
					spots.add(new BlockPos(at[0], surface(at[0], at[1]) + 2, at[1]));
				}
			}
			case MENDER -> {
				List<Home> inner = HOMES.stream().filter(home -> home.ring == 0).toList();
				for (int i = 0; i < 6; i++) {
					Home home = inner.get(i * inner.size() / 6);
					spots.add(new BlockPos(home.dx, surface(home.dx, home.dz) + 1, home.dz));
				}
			}
			case CANALS -> {
				for (int side = -1; side <= 1; side += 2) {
					for (int s : new int[] {56, 76, 118}) {
						int d = (int) Math.round(s / Math.sqrt(2));
						spots.add(new BlockPos(side * d, terrace(s) + 1, -side * d));
					}
				}
			}
			case ARCHIVE -> {
				for (int i = 0; i < 8; i++) {
					Home home = HOMES.get((i * 2 + 1) * HOMES.size() / 16);
					int reach = home.front.getStepX() != 0 ? home.rx : home.rz;
					int dx = home.dx + home.front.getStepX() * (reach + 2);
					int dz = home.dz + home.front.getStepZ() * (reach + 2);
					spots.add(new BlockPos(dx, surface(dx, dz) + 1, dz));
				}
			}
			case UPPER -> {
				List<int[]> towers = towers();
				for (int i = 0; i < towers.size(); i += 2) {
					spots.add(new BlockPos(towers.get(i)[0], 2 * RISE + 17, towers.get(i)[1]));
				}
			}
			default -> {
			}
		}
		return spots;
	}
}
