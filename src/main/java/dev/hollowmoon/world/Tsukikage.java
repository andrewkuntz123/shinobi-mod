package dev.hollowmoon.world;

import static dev.hollowmoon.world.Plan.*;

import dev.hollowmoon.HollowMoon;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Raises the Village Under the Crack, 340 blocks from wall to wall. Two terraces ring a crater lake, a splinter of the moon
 * hangs over the water, and two canals fall from terrace to terrace. North holds the Warden's Spire, east the school, south
 * the gate, west the proving grounds. Where everything stands is written in {@link Plan}.
 */
public final class Tsukikage {
	private static final int RAISE_TICKS = 110;
	private static final Block[] CLOTH = {Blocks.CHERRY_SLAB, Blocks.DARK_PRISMARINE_SLAB, Blocks.WARPED_SLAB, Blocks.CRIMSON_SLAB, Blocks.BIRCH_SLAB};
	private static final int CHUNKS = (RADIUS + APRON) / 16 + 1;

	private static final List<int[]> TREES = plant();
	/** Keeps the site loaded while it is worked on. Not saved, so a crash cannot leave it loaded for ever. */
	private static final TicketType SITE = Registry.register(BuiltInRegistries.TICKET_TYPE, HollowMoon.id("site"), new TicketType(0, TicketType.FLAG_LOADING));

	private final ServerLevel level;
	private final Mason mason;
	private final int cx;
	private final int cy;
	private final int cz;

	/** Registers what must be known before a world opens. */
	static void init() {
	}

	private Tsukikage(ServerLevel level, BlockPos center) {
		this.level = level;
		this.mason = new Mason(level);
		this.cx = center.getX();
		this.cy = center.getY();
		this.cz = center.getZ();
	}

	/** @param center the plaza surface: people stand on the block above it */
	public static void build(ServerLevel level, BlockPos center, Runnable whenDone) {
		Tsukikage work = new Tsukikage(level, center);
		hold(level, center);
		work.plan(() -> {
			whenDone.run();
			release(level, center);
		});
	}

	/** Has the game load the whole site in the background, and waits for it. Loading it piece by piece would freeze the game. */
	public static void hold(ServerLevel level, BlockPos center) {
		ChunkPos middle = ChunkPos.containing(center);
		BuildQueue.add(() -> level.getChunkSource().addTicketWithRadius(SITE, middle, CHUNKS));
		BuildQueue.addWait(() -> {
			int loaded = 0;
			for (int x = -CHUNKS; x <= CHUNKS; x++) {
				for (int z = -CHUNKS; z <= CHUNKS; z++) {
					loaded += level.getChunkSource().getChunkNow(middle.x() + x, middle.z() + z) != null ? 1 : 0;
				}
			}
			return loaded / (double) ((2 * CHUNKS + 1) * (2 * CHUNKS + 1));
		});
	}

	public static void release(ServerLevel level, BlockPos center) {
		level.getChunkSource().removeTicketWithRadius(SITE, ChunkPos.containing(center), CHUNKS);
	}

	private void plan(Runnable whenDone) {
		int out = RADIUS + APRON;
		for (int x = -out; x <= out; x++) {
			int column = x;
			for (int z = -out; z <= out; z += 66) {
				int from = z;
				BuildQueue.add(() -> land(column, from, Math.min(out, from + 65)));
			}
		}
		BuildQueue.add(this::canals);
		BuildQueue.add(this::roads);
		BuildQueue.add(this::moonShard);
		BuildQueue.add(this::spire);
		BuildQueue.add(this::school);
		BuildQueue.add(this::arena);
		BuildQueue.add(this::market);
		BuildQueue.add(this::mender);
		BuildQueue.add(this::steam);
		BuildQueue.add(this::archive);
		BuildQueue.add(this::forge);
		BuildQueue.add(this::undercroft);
		BuildQueue.add(this::wall);
		BuildQueue.add(this::approach);
		BuildQueue.add(this::gate);
		homes().forEach(home -> BuildQueue.add(() -> home(home)));
		BuildQueue.add(this::greenery);
		BuildQueue.add(() -> watchfires(true));
		BuildQueue.add(() -> {
			HollowMoon.LOGGER.info("Tsukikage finished at {} {} {}, with {} homes", cx, cy, cz, homes().size());
			whenDone.run();
		});
	}

	// ---- The land ----

	private void land(int dx, int from, int to) {
		for (int dz = from; dz <= to; dz++) {
			double r = Math.sqrt(dx * dx + dz * dz);
			if (r > RADIUS + APRON) {
				continue;
			}
			if (r > RADIUS) {
				ease(cx + dx, cz + dz, r - RADIUS);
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
			boolean ledge = ledge(r);
			for (int y = Math.max(bottom, top - 60); y < top; y++) {
				mason.set(x, y, z, ledge || r > WALL - 2 ? Blocks.DEEPSLATE_BRICKS : y > top - 4 ? Blocks.DIRT : Blocks.STONE);
			}
			mason.set(x, top, z, ground(r, dx, dz));
			if (r < LAKE) {
				// Flat worlds are thin: keep the lakebed inside the world, or swimmers fall out of it.
				int depth = Math.min((int) Math.round(9 * Math.sqrt(1 - r * r / (LAKE * LAKE))), top - level.getMinY());
				for (int d = 0; d <= depth; d++) {
					mason.set(x, top - d, z, d == depth ? r < 9 ? Blocks.SEA_LANTERN : Blocks.CALCITE : Blocks.WATER);
				}
			} else if (r < LAKE + 1.4 && offCanal(dx, dz) > 2.2) {
				mason.set(x, top + 1, z, Blocks.POLISHED_DEEPSLATE_WALL);
			}
		}
	}

	private static boolean ledge(double r) {
		return Math.abs(r - STEP_1) < 1.2 || Math.abs(r - STEP_2) < 1.2;
	}

	/** Slopes the land just outside the wall up or down to meet the country around it. */
	private void ease(int x, int z, double out) {
		int now = ground(x, z);
		int give = (int) (1 + out * 1.15 + 2 * Math.sin(x * 0.21) * Math.sin(z * 0.17));
		int edge = cy + terrace(RADIUS);
		int top = Math.clamp(now, edge - give, edge + give);
		if (top == now && out > 9) {
			return;
		}
		BlockState skin = level.getBlockState(new BlockPos(x, now, z));
		if (skin.getFluidState().isEmpty() && !skin.is(BlockTags.LOGS)) {
			// The land keeps its own colour: grass, sand or snow.
		} else {
			skin = Blocks.GRASS_BLOCK.defaultBlockState();
		}
		for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > top; y--) {
			mason.set(x, y, z, Blocks.AIR);
		}
		if (top > now) {
			int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
			for (int y = Math.max(floor, top - 60); y < top; y++) {
				mason.set(x, y, z, y > top - 4 ? Blocks.DIRT : Blocks.STONE);
			}
		}
		if (top != now) {
			mason.set(x, top, z, skin);
		}
	}

	private static Block ground(double r, int dx, int dz) {
		if (ledge(r)) {
			return Blocks.POLISHED_DEEPSLATE;
		}
		if (bank(dx, dz)) {
			return Blocks.POLISHED_DEEPSLATE;
		}
		if (r < STEP_1) {
			// Broken-ring inlay, the mark of the village.
			double turn = Math.atan2(dz, dx);
			if (Math.abs(r - 39.5) < 1.1 && (turn < 0.6 || turn > 1.5) || Math.abs(r - 58.5) < 0.6) {
				return Blocks.CALCITE;
			}
			return ((dx * 7 + dz * 13) & 7) == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS;
		}
		if (street(r)) {
			return Ruin.hash(dx, dz, 51) < 0.2 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS;
		}
		if (dz > 106 && dz < 134 && Math.abs(dx) < 13) {
			return Math.abs(Math.hypot(dx, dz - WARD_Z) - 9) < 0.8 ? Blocks.CALCITE : Blocks.STONE_BRICKS;
		}
		return Blocks.GRASS_BLOCK;
	}

	// ---- Water ----

	/** The canals: from a pool under the wall, down two waterfalls, into the lake. Streets cross them on bridges. */
	private void canals() {
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				if (dx * dz > 0 || !canal(dx, dz)) {
					continue;
				}
				double r = Math.sqrt(dx * dx + dz * dz);
				int top = cy + terrace(r);
				int x = cx + dx;
				int z = cz + dz;
				boolean deck = bridge(dx, dz);
				mason.set(x, top - 3, z, Blocks.DEEPSLATE_BRICKS);
				mason.set(x, top - 2, z, r > WALL - 25 && pool(dx, dz) < 3 ? Blocks.SEA_LANTERN : Blocks.PRISMARINE_BRICKS);
				mason.set(x, top - 1, z, Blocks.WATER);
				mason.set(x, top, z, deck ? Blocks.DARK_OAK_PLANKS : Blocks.WATER);
				for (int step : new int[] {STEP_1, STEP_2}) {
					if (r < step && r >= step - 1.3) {
						for (int h = 1; h <= RISE; h++) {
							mason.set(x, top + h, z, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8));
						}
					}
				}
			}
		}
		// Rails on the bridges, and a lamp at each corner.
		for (int side = -1; side <= 1; side += 2) {
			for (int street : new int[] {48, STREET_1, STREET_2}) {
				for (double p = -3.4; p <= 3.4; p += 0.5) {
					for (int edge = -1; edge <= 1; edge += 2) {
						double s = street + edge * 2.6;
						int dx = (int) Math.round(side * s / Math.sqrt(2) + p / Math.sqrt(2));
						int dz = (int) Math.round(-side * s / Math.sqrt(2) + p / Math.sqrt(2));
						int y = cy + terrace(Math.hypot(dx, dz)) + 1;
						mason.set(cx + dx, y, cz + dz, Math.abs(p) > 2.9 ? Blocks.CRIMSON_STEM : Blocks.CRIMSON_FENCE);
						if (Math.abs(p) > 2.9) {
							mason.lantern(cx + dx, y + 1, cz + dz, false);
						}
					}
				}
			}
		}
	}

	// ---- Roads ----

	/** Four avenues from the plaza, with stairs up each terrace, and lamps along them and along the ring streets. */
	private void roads() {
		for (Direction way : Direction.Plane.HORIZONTAL) {
			pave(way);
		}
		for (int street : new int[] {STREET_1, STREET_2}) {
			int posts = street == STREET_1 ? 36 : 52;
			for (int i = 0; i < posts; i++) {
				double a = (i + 0.5) * Math.TAU / posts;
				double r = street + (i % 2 == 0 ? 3.6 : -3.6);
				int dx = (int) Math.round(Math.cos(a) * r);
				int dz = (int) Math.round(Math.sin(a) * r);
				if (offCanal(dx, dz) > 5 && Math.min(Math.abs(dx), Math.abs(dz)) > LANE + 3 && open(dx, dz)) {
					mason.lampPost(cx + dx, cy + terrace(r) + 1, cz + dz);
				}
			}
		}
	}

	/** Not on the school, the arena, the spire's court or the ward square. */
	private static boolean open(int dx, int dz) {
		return !(Math.abs(dz) < 39 && Math.abs(dx) > 105) && !(Math.abs(dx) < 31 && dz < -103) && !(Math.abs(dx) < 14 && dz > 105);
	}

	private void pave(Direction way) {
		int fx = way.getStepX();
		int fz = way.getStepZ();
		int end = way == Direction.SOUTH ? WALL : 112;
		for (int d = LAKE + 2; d < end; d++) {
			for (int w = -LANE; w <= LANE; w++) {
				int x = cx + fx * d + fz * w;
				int z = cz + fz * d + fx * w;
				int top = cy + climb(d);
				for (int y = top + 1; y <= top + 8; y++) {
					mason.set(x, y, z, Blocks.AIR);
				}
				boolean stair = climb(d) > climb(d - 1);
				if (stair && Math.abs(w) < LANE) {
					mason.set(x, top, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, way));
				} else {
					mason.set(x, top, z, Math.abs(w) == LANE ? Blocks.POLISHED_DEEPSLATE : w == 0 && d % 3 != 0 ? Blocks.CALCITE : Blocks.STONE_BRICKS);
				}
				for (int y = top - 1; y > cy - 1; y--) {
					mason.set(x, y, z, Blocks.STONE_BRICKS);
				}
			}
			if (d % 9 == 0) {
				for (int side = -1; side <= 1; side += 2) {
					int w = side * (LANE + 1);
					mason.lampPost(cx + fx * d + fz * w, cy + terrace(Math.hypot(d, w)) + 1, cz + fz * d + fx * w);
				}
			}
		}
	}

	// ---- Landmarks ----

	/** A jagged splinter of the moon with a glowing crack, as tall as a tower, floating above the lake. */
	private void moonShard() {
		int my = cy + SHARD_UP;
		for (int dy = -27; dy <= 27; dy++) {
			double t = dy / 27.0;
			double radius = 13.5 * Math.pow(1 - Math.abs(t), 0.62) * (dy < 0 ? 0.85 : 1);
			for (int dx = -15; dx <= 15; dx++) {
				for (int dz = -15; dz <= 15; dz++) {
					double facet = Math.max(Math.abs(dx * 0.92 + dz * 0.38), Math.abs(dz * 0.92 - dx * 0.38)) * 1.12 + ((dx * 5 + dz * 11 + dy * 3) & 3) * 0.14;
					if (facet > radius) {
						continue;
					}
					double crack = dx - Math.sin(dy * 0.35) * 3.2;
					Block block = Math.abs(crack) < 1.4 ? Blocks.PEARLESCENT_FROGLIGHT
						: Math.abs(crack) < 3 ? Blocks.AMETHYST_BLOCK
						: ((dx * 3 + dy * 7 + dz) & 7) == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.CALCITE;
					mason.set(cx + dx, my + dy, cz + dz, block);
				}
			}
		}
		for (int i = 0; i < 16; i++) {
			double a = i * Math.TAU / 16;
			double r = 18 + i % 3 * 1.5;
			int x = cx + (int) Math.round(Math.cos(a) * r);
			int z = cz + (int) Math.round(Math.sin(a) * r);
			int y = my - 14 + (i * 11) % 27;
			mason.box(x, y, z, x + i % 2, y + 2 + i % 4, z + 1, Blocks.CALCITE);
			mason.set(x, y - 1, z, Blocks.PEARLESCENT_FROGLIGHT);
		}
	}

	/** Eleven tapering tiers at the end of the north avenue, with a ladder up the middle, between two lesser towers. */
	private void spire() {
		int y = cy + 2 * RISE;
		int z = cz + SPIRE_Z;
		mason.box(cx - 28, y, z - 17, cx + 28, y, z + 24, Blocks.POLISHED_DEEPSLATE);
		mason.box(cx - 3, y, z + 13, cx + 3, y, z + 24, Blocks.CALCITE);
		tower(cx, y, z, 11, 11, 11);
		tower(cx - 22, y, z + 4, 5, 5, 3);
		tower(cx + 22, y, z + 4, 5, 5, 3);
		mason.box(cx - 2, y + 2, z + 11, cx + 2, y + 5, z + 11, Blocks.AIR);
		for (int side = -1; side <= 1; side += 2) {
			mason.box(cx + side * 5, y + 1, z + 20, cx + side * 5, y + 1, z + 20, Blocks.POLISHED_DEEPSLATE);
			mason.lampPost(cx + side * 5, y + 2, z + 20);
			mason.lampPost(cx + side * 12, y + 1, z + 20);
		}
	}

	private void tower(int x, int y, int z, int tiers, int base, int least) {
		int top = y + 1 + tiers * 6;
		for (int tier = 0; tier < tiers; tier++) {
			int r = Math.max(least, base - tier * (base - least) / Math.max(1, tiers - 1));
			int ty = y + 1 + tier * 6;
			mason.storey(x, ty, z, r, r, 4, CIVIC);
			mason.roof(x, ty + 5, z, r, r, CIVIC, tier == tiers - 1);
		}
		// A pillar to climb, right up to the last room.
		mason.box(x, y + 2, z, x, top - 3, z, Blocks.STRIPPED_DARK_OAK_LOG);
		for (int h = y + 2; h <= top - 3; h++) {
			mason.set(x, h, z + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
		}
		int tip = top + least + 2;
		mason.box(x, tip, z, x, tip + 5, z, Blocks.LIGHTNING_ROD.weathering().unaffected());
		mason.door(x, y + 2, z + base, Direction.SOUTH);
	}

	/** Three halls around a yard, with a bell tower. */
	private void school() {
		int y = cy + 2 * RISE;
		mason.box(cx + 109, y, cz - 18, cx + 138, y, cz + 18, Blocks.STONE_BRICKS);
		mason.box(cx + 112, y, cz - 1, cx + 138, y, cz + 1, Blocks.CALCITE);
		mason.house(cx + 146, y, cz, 6, 14, 3, Direction.WEST, CIVIC);
		mason.house(cx + 125, y, cz + 27, 12, 6, 2, Direction.NORTH, CIVIC);
		mason.house(cx + 125, y, cz - 27, 12, 6, 2, Direction.SOUTH, CIVIC);
		for (int z = -12; z <= 12; z += 4) {
			if (z != 0) {
				mason.box(cx + 135, y + 1, cz + z, cx + 135, y + 2, cz + z, Blocks.TARGET);
			}
		}
		for (int side = -1; side <= 1; side += 2) {
			mason.box(cx + 113, y + 1, cz + side * 14, cx + 113, y + 9, cz + side * 14, Blocks.CRIMSON_STEM);
			mason.box(cx + 112, y + 10, cz + side * 14 - 1, cx + 114, y + 10, cz + side * 14 + 1, Blocks.DARK_PRISMARINE);
			mason.lantern(cx + 114, y + 9, cz + side * 14, true);
		}
	}

	/** An oval of sand with stone benches around it. */
	private void arena() {
		int y = cy + 2 * RISE;
		for (int dx = -24; dx <= 24; dx++) {
			for (int dz = -34; dz <= 34; dz++) {
				double k = Math.hypot(dx / 18.0, dz / 27.0);
				if (k > 1.27 || Math.hypot(dx + ARENA_X, dz) > WALL - 4) {
					continue;
				}
				int x = cx + ARENA_X + dx;
				int z = cz + dz;
				// The way in, from the avenue.
				boolean way = dx > 0 && Math.abs(dz) <= LANE;
				int seat = way || k < 1.03 ? 0 : k < 1.11 ? 1 : k < 1.19 ? 2 : 3;
				mason.set(x, y, z, way && k > 0.95 ? Blocks.STONE_BRICKS : k < 0.95 ? Blocks.SAND : Blocks.POLISHED_DEEPSLATE);
				for (int h = 1; h <= seat; h++) {
					mason.set(x, y + h, z, h == seat ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS);
				}
			}
		}
		for (int i = 0; i < 8; i++) {
			int z = cz + (i < 4 ? -22 + i * 5 : 7 + (i - 4) * 5);
			int x = cx + ARENA_X + (i % 2 == 0 ? -9 : 9);
			mason.box(x, y + 1, z, x, y + 2, z, Blocks.STRIPPED_DARK_OAK_LOG);
			mason.set(x, y + 3, z, Blocks.HAY_BLOCK);
		}
		for (int side = -1; side <= 1; side += 2) {
			mason.box(cx - 111, y + 1, cz + side * 6, cx - 111, y + 8, cz + side * 6, Blocks.CRIMSON_STEM);
			mason.lantern(cx - 111, y + 9, cz + side * 6, false);
		}
	}

	/** Two rings of stalls around the plaza, and red arches hung with lanterns over the south avenue. */
	private void market() {
		for (int ring = 0; ring < 2; ring++) {
			int count = ring == 0 ? 20 : 26;
			for (int i = 0; i < count; i++) {
				double a = (i + 0.5) * Math.TAU / count;
				int dx = (int) Math.round(Math.cos(a) * (ring == 0 ? 43 : 54));
				int dz = (int) Math.round(Math.sin(a) * (ring == 0 ? 43 : 54));
				if (Math.min(Math.abs(dx), Math.abs(dz)) < LANE + 5 || offCanal(dx, dz) < 8 || Math.hypot(dx - 29, dz - 48) < 6) {
					continue;
				}
				stall(cx + dx, cz + dz, CLOTH[(i + ring * 2) % CLOTH.length], i + ring);
			}
		}
		for (int d = 74; d < 158; d += 14) {
			if (Math.abs(d - WARD_Z) < 12) {
				continue;
			}
			int y = cy + climb(d);
			for (int side = -1; side <= 1; side += 2) {
				mason.box(cx + side * 6, y + 1, cz + d, cx + side * 6, y + 9, cz + d, Blocks.CRIMSON_STEM);
				mason.lantern(cx + side * 3, y + 7, cz + d, true);
			}
			mason.box(cx - 6, y + 8, cz + d, cx + 6, y + 8, cz + d, Blocks.CRIMSON_PLANKS);
			mason.box(cx - 8, y + 10, cz + d, cx + 8, y + 10, cz + d, Blocks.CRIMSON_SLAB);
		}
	}

	private void stall(int x, int z, Block cloth, int i) {
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				mason.set(x + dx, cy + 4, z + dz, cloth);
				if (Math.abs(dx) == 2 && Math.abs(dz) == 2) {
					mason.box(x + dx, cy + 1, z + dz, x + dx, cy + 3, z + dz, Blocks.DARK_OAK_FENCE);
				}
			}
		}
		mason.box(x - 1, cy + 1, z, x + 1, cy + 1, z, i % 3 == 0 ? Blocks.BARREL : i % 3 == 1 ? Blocks.LOOM : Blocks.COMPOSTER);
		mason.lantern(x, cy + 3, z, true);
	}

	private void mender() {
		int y = cy + RISE;
		mason.house(cx + 50, y, cz + 50, 9, 6, 2, Direction.WEST, CIVIC);
		mason.box(cx + 45, y + 1, cz + 55, cx + 46, y + 1, cz + 55, Blocks.BREWING_STAND);
		mason.box(cx + 52, y + 1, cz + 55, cx + 56, y + 1, cz + 55, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE));
	}

	/** The long noodle kitchen, and the bathhouse across the lake with its steaming pool. */
	private void steam() {
		int y = cy + RISE;
		mason.house(cx + 71, y, cz - 29, 5, 8, 1, Direction.WEST, CLAY);
		mason.box(cx + 74, y + 1, cz - 35, cx + 74, y + 1, cz - 23, Blocks.SMOKER);
		for (int z = -35; z <= -23; z += 4) {
			mason.set(cx + 64, y + 1, cz + z, Blocks.CHERRY_SLAB);
			mason.lantern(cx + 65, y + 4, cz + z, true);
		}
		mason.house(cx - 76, y, cz + 33, 4, 7, 2, Direction.EAST, ASH);
		for (int dx = -5; dx <= 5; dx++) {
			for (int dz = -5; dz <= 5; dz++) {
				double r = Math.hypot(dx, dz);
				if (r > 5.4) {
					continue;
				}
				int x = cx - 66 + dx;
				int z = cz + 24 + dz;
				if (r < 4.3) {
					mason.set(x, y - 2, z, r < 1.5 ? Blocks.SOUL_SAND : Blocks.CALCITE);
					mason.set(x, y - 1, z, Blocks.WATER);
					mason.set(x, y, z, Blocks.WATER);
				} else {
					mason.set(x, y, z, Blocks.CALCITE);
				}
			}
		}
	}

	/** Archive, teahouse and shrine: the quiet side of the village. */
	private void archive() {
		int y = cy + RISE;
		mason.house(cx - 54, y, cz - 52, 7, 6, 3, Direction.EAST, CIVIC);
		mason.box(cx - 59, y + 1, cz - 57, cx - 49, y + 3, cz - 57, Blocks.BOOKSHELF);
		mason.box(cx - 59, y + 1, cz - 47, cx - 49, y + 3, cz - 47, Blocks.BOOKSHELF);
		tower(cx - 31, y, cz - 73, 3, 4, 2);
		y = cy + 2 * RISE;
		mason.box(cx - 110, y, cz - 110, cx - 98, y, cz - 98, Blocks.POLISHED_DEEPSLATE);
		mason.house(cx - 104, y, cz - 104, 5, 5, 1, Direction.SOUTH, CIVIC);
		for (int i = 0; i < 3; i++) {
			int z = cz - 96 + i * 3;
			mason.box(cx - 107, y + 1, z, cx - 107, y + 5, z, Blocks.CRIMSON_STEM);
			mason.box(cx - 101, y + 1, z, cx - 101, y + 5, z, Blocks.CRIMSON_STEM);
			mason.box(cx - 108, y + 6, z, cx - 100, y + 6, z, Blocks.CRIMSON_STEM);
			mason.box(cx - 109, y + 7, z, cx - 99, y + 7, z, Blocks.CRIMSON_SLAB);
		}
	}

	private void forge() {
		int y = cy + RISE;
		mason.house(cx + 30, y, cz + 71, 7, 5, 1, Direction.NORTH, CLAY);
		mason.box(cx + 25, y + 1, cz + 75, cx + 35, y + 1, cz + 75, Blocks.BLAST_FURNACE);
		mason.set(cx + 28, y + 1, cz + 71, Blocks.SMITHING_TABLE);
		mason.set(cx + 32, y + 1, cz + 71, Blocks.ANVIL);
		for (int side = -1; side <= 1; side += 2) {
			mason.box(cx + 30 + side * 6, y + 1, cz + 75, cx + 30 + side * 6, y + 13, cz + 75, Blocks.DEEPSLATE_BRICKS);
			mason.set(cx + 30 + side * 6, y + 14, cz + 75, Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
		}
	}

	/** Hidden archive under the south plaza, reached by a ladder behind the market. */
	private void undercroft() {
		int y = cy - 9;
		int z = cz + 48;
		int x = cx + 20;
		mason.box(x - 10, y - 1, z - 7, x + 10, y + 5, z + 7, Blocks.POLISHED_BLACKSTONE_BRICKS);
		mason.box(x - 9, y, z - 6, x + 9, y + 4, z + 6, Blocks.AIR);
		for (int px = x - 6; px <= x + 6; px += 4) {
			mason.box(px, y, z - 5, px, y + 4, z - 5, Blocks.CHISELED_POLISHED_BLACKSTONE);
			mason.box(px, y, z + 5, px, y + 4, z + 5, Blocks.CHISELED_POLISHED_BLACKSTONE);
			mason.set(px, y + 5, z, Blocks.PEARLESCENT_FROGLIGHT);
			mason.lantern(px, y, z - 4, false);
			mason.lantern(px, y, z + 4, false);
		}
		mason.set(x, y, z, Blocks.LODESTONE);
		for (int h = y; h <= cy; h++) {
			mason.set(x + 9, h, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
		}
		mason.set(x + 9, cy + 1, z, Blocks.AIR);
	}

	// ---- The wall ----

	/** A wall wide enough to walk on, with sixteen towers. */
	private void wall() {
		int y = cy + 2 * RISE;
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				double r = Math.sqrt(dx * dx + dz * dz);
				if (Math.abs(r - WALL) > 2.6) {
					continue;
				}
				boolean outer = r > WALL + 1.6;
				for (int h = 1; h <= 10; h++) {
					mason.set(cx + dx, y + h, cz + dz, h == 10 ? Blocks.DEEPSLATE_TILES : h == 1 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_BRICKS);
				}
				if (outer && Math.floorMod((int) (Math.atan2(dz, dx) * WALL / 1.5), 2) == 0) {
					mason.set(cx + dx, y + 11, cz + dz, Blocks.DEEPSLATE_TILES);
				}
			}
		}
		for (int[] tower : towers()) {
			int x = cx + tower[0];
			int z = cz + tower[1];
			Direction in = Math.abs(tower[0]) > Math.abs(tower[1]) ? tower[0] > 0 ? Direction.WEST : Direction.EAST : tower[1] > 0 ? Direction.NORTH : Direction.SOUTH;
			mason.box(x - 4, y + 1, z - 4, x + 4, y + 15, z + 4, Blocks.DEEPSLATE_BRICKS);
			mason.box(x - 2, y + 1, z - 2, x + 2, y + 14, z + 2, Blocks.AIR);
			mason.box(x - 5, y + 15, z - 5, x + 5, y + 15, z + 5, Blocks.POLISHED_DEEPSLATE);
			for (int side = -5; side <= 5; side += 2) {
				mason.set(x + side, y + 16, z - 5, Blocks.DEEPSLATE_TILES);
				mason.set(x + side, y + 16, z + 5, Blocks.DEEPSLATE_TILES);
				mason.set(x - 5, y + 16, z + side, Blocks.DEEPSLATE_TILES);
				mason.set(x + 5, y + 16, z + side, Blocks.DEEPSLATE_TILES);
			}
			// The ladder is on the outer wall, and the doorway faces the village.
			int lx = x - in.getStepX() * 2;
			int lz = z - in.getStepZ() * 2;
			for (int h = 1; h <= 15; h++) {
				mason.set(lx, y + h, lz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, in));
			}
			for (int out = 3; out <= 4; out++) {
				mason.box(x + in.getStepX() * out, y + 1, z + in.getStepZ() * out, x + in.getStepX() * out, y + 3, z + in.getStepZ() * out, Blocks.AIR);
			}
			// Doorways onto the wall walk.
			for (int side = -1; side <= 1; side += 2) {
				for (int out = 3; out <= 4; out++) {
					int wx = x + in.getStepZ() * side * out;
					int wz = z + in.getStepX() * side * out;
					mason.box(wx, y + 11, wz, wx, y + 13, wz, Blocks.AIR);
				}
			}
			mason.box(x - 1, y + 10, z - 1, x + 2, y + 10, z + 1, Blocks.AIR);
			for (int a = -2; a <= 2; a++) {
				for (int b = -2; b <= 2; b++) {
					if (x + a != lx || z + b != lz) {
						mason.set(x + a, y + 10, z + b, Blocks.DARK_OAK_PLANKS);
					}
				}
			}
			mason.lantern(x, y + 14, z, true);
			mason.set(x, y + 16, z, Blocks.POLISHED_DEEPSLATE);
			mason.set(x, y + 17, z, Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
		}
	}

	/** The fires on the towers. */
	private void watchfires(boolean lit) {
		for (int[] tower : towers()) {
			mason.set(cx + tower[0], cy + 2 * RISE + 17, cz + tower[1], Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit).setValue(CampfireBlock.SIGNAL_FIRE, true));
		}
	}

	private void gate() {
		int y = cy + 2 * RISE;
		int z = cz + WALL;
		mason.box(cx - 6, y + 1, z - 4, cx + 6, y + 12, z + 4, Blocks.AIR);
		for (int side = -1; side <= 1; side += 2) {
			// Two square towers with roofs carry the great red gate between them.
			mason.box(cx + side * 12 - 5, y + 1, z - 5, cx + side * 12 + 5, y + 16, z + 5, Blocks.DEEPSLATE_BRICKS);
			mason.box(cx + side * 12 - 3, y + 11, z - 3, cx + side * 12 + 3, y + 15, z + 3, Blocks.AIR);
			mason.roof(cx + side * 12, y + 17, z, 5, 5, CIVIC, true);
			mason.box(cx + side * 7, y + 1, z - 1, cx + side * 7, y + 20, z + 1, Blocks.CRIMSON_STEM);
			mason.lantern(cx + side * 4, y + 12, z, true);
			mason.lantern(cx + side * 2, y + 12, z, true);
			mason.lampPost(cx + side * (LANE + 1), y + 1, z + 5);
		}
		mason.box(cx - 9, y + 13, z, cx + 9, y + 14, z, Blocks.CRIMSON_STEM);
		mason.box(cx - 2, y + 15, z, cx + 2, y + 18, z, Blocks.CALCITE);
		mason.box(cx - 11, y + 19, z - 1, cx + 11, y + 19, z + 1, Blocks.CRIMSON_STEM);
		mason.box(cx - 14, y + 21, z - 2, cx + 14, y + 21, z + 2, Blocks.DARK_PRISMARINE);
		mason.box(cx - 15, y + 22, z - 1, cx + 15, y + 22, z + 1, Blocks.DARK_PRISMARINE_SLAB);
	}

	/** Stairway from the gate that follows the land, up or down, until it meets ground that can be walked on. */
	private void approach() {
		int y = cy + 2 * RISE;
		boolean descending = false;
		for (int d = WALL + 4; d < RADIUS + 160; d++) {
			int z = cz + d;
			if (d > RADIUS && opensOnto(y, z, descending)) {
				return;
			}
			int change = d <= RADIUS ? 0 : Integer.compare(ground(cx, z), y);
			int step = change > 0 ? y + 1 : y;
			for (int w = -LANE - 1; w <= LANE + 1; w++) {
				int x = cx + w;
				boolean rail = Math.abs(w) == LANE + 1;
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
				mason.lampPost(cx - LANE - 1, step + 1, z);
				mason.lampPost(cx + LANE + 1, step + 1, z);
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

	private void home(Home home) {
		int y = cy + terrace(Math.hypot(home.dx(), home.dz()));
		mason.house(cx + home.dx(), y, cz + home.dz(), home.rx(), home.rz(), home.floors(), home.front(), home.style());
		Direction front = home.front();
		int reach = front.getStepX() != 0 ? home.rx() : home.rz();
		// A path from the door to the street, and something to work at inside.
		for (int d = reach + 1; d <= reach + 8; d++) {
			int dx = home.dx() + front.getStepX() * d;
			int dz = home.dz() + front.getStepZ() * d;
			double r = Math.hypot(dx, dz);
			if (street(r) || ledge(r) || bank(dx, dz) || canal(dx, dz) || r > WALL - 4) {
				break;
			}
			mason.set(cx + dx, y, cz + dz, Blocks.PACKED_MUD);
		}
		Block[] tools = {Blocks.CRAFTING_TABLE, Blocks.LOOM, Blocks.BOOKSHELF, Blocks.CARTOGRAPHY_TABLE};
		mason.set(cx + home.dx() + home.rx() - 1, y + 1, cz + home.dz() - home.rz() + 1, tools[Math.floorMod(home.dx() * 3 + home.dz(), tools.length)]);
	}

	private void ring(boolean lower) {
		homes().stream().filter(home -> home.ring() < 2 == lower).forEach(this::home);
	}

	// ---- Rebuilding ----

	/**
	 * Puts one chapter of the village back the way it was, from the ground up over a few seconds.
	 * Rubble in the way is cleared, and chests with something in them are left alone.
	 */
	static void restore(ServerLevel level, BlockPos center, Chapter chapter, Runnable whenDone) {
		hold(level, center);
		BuildQueue.add(() -> new Tsukikage(level, center).raise(center, chapter, () -> {
			whenDone.run();
			release(level, center);
		}));
	}

	private void raise(BlockPos center, Chapter chapter, Runnable whenDone) {
		Map<BlockPos, BlockState> plan = mason.sketch();
		switch (chapter) {
			case ROAD -> {
				mend();
				roads();
			}
			case MENDER -> mender();
			case CANALS -> canals();
			case SCHOOL -> {
				school();
				arena();
			}
			case MARKET -> market();
			case STEAM -> steam();
			case ARCHIVE -> archive();
			case LOWER -> {
				ring(true);
				forge();
			}
			case GATE -> {
				wall();
				gate();
			}
			case UPPER -> {
				ring(false);
				watchfires(true);
			}
			case SPIRE -> spire();
			case SHARD -> {
				mend();
				moonShard();
				greenery();
			}
		}
		sweep(plan, chapter);
		// Clear first, then build upward.
		List<Map.Entry<BlockPos, BlockState>> order = plan.entrySet().stream().filter(entry -> level.getBlockState(entry.getKey()) != entry.getValue())
			.sorted(Comparator.comparingInt(entry -> entry.getValue().isAir() ? Integer.MIN_VALUE : entry.getKey().getY())).toList();
		int slice = Math.max(1, order.size() / RAISE_TICKS + 1);
		BuildQueue.next(() -> whenDone.run());
		// A block can knock out its neighbour, such as half a door, while things go up. Whatever was lost that way is put back.
		BuildQueue.next(() -> order.forEach(entry -> Mason.place(level, entry.getKey(), entry.getValue())));
		for (int from = (order.size() - 1) / slice * slice; from >= 0 && !order.isEmpty(); from -= slice) {
			List<Map.Entry<BlockPos, BlockState>> part = order.subList(from, Math.min(order.size(), from + slice));
			BuildQueue.nextSlowly(() -> {
				part.forEach(entry -> Mason.place(level, entry.getKey(), entry.getValue()));
				for (int i = 0; i < 5; i++) {
					BlockPos spark = part.get(part.size() * i / 5).getKey();
					level.sendParticles(ParticleTypes.END_ROD, true, false, spark.getX() + 0.5, spark.getY() + 0.5, spark.getZ() + 0.5, 5, 2, 1, 2, 0.02);
				}
			});
		}
	}

	/** Fills the gouges and scorch marks, but not the floors of houses. */
	private void mend() {
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				double r = Math.sqrt(dx * dx + dz * dz);
				if (r > RADIUS || r < LAKE || canal(dx, dz)) {
					continue;
				}
				int top = cy + terrace(r);
				if (r < LAKE + 1.4 && offCanal(dx, dz) > 2.2) {
					mason.set(cx + dx, top + 1, cz + dz, Blocks.POLISHED_DEEPSLATE_WALL);
				}
				if (avenue(dx, dz) && (dz > 0 || Math.max(Math.abs(dx), Math.abs(dz)) < 112)) {
					continue;
				}
				int gouge = Ruin.gouge(dx, dz, r);
				for (int y = top - gouge; y <= top; y++) {
					BlockState now = level.getBlockState(new BlockPos(cx + dx, y, cz + dz));
					if (gouge > 0 && now.isAir() || Ruin.isScorched(now) || y == top && now.is(Blocks.DIRT)) {
						mason.set(cx + dx, y, cz + dz, y == top ? ground(r, dx, dz) : ledge(r) || r > WALL - 2 ? Blocks.DEEPSLATE_BRICKS : Blocks.DIRT);
					}
				}
			}
		}
	}

	/** Adds the rubble lying where this chapter builds, and under the last chapter all that is left. */
	private void sweep(Map<BlockPos, BlockState> plan, Chapter chapter) {
		Set<Long> columns = new HashSet<>();
		if (chapter != Chapter.ROAD) {
			for (BlockPos pos : plan.keySet()) {
				for (int x = -1; x <= 1; x++) {
					for (int z = -1; z <= 1; z++) {
						columns.add(BlockPos.asLong(pos.getX() + x, 0, pos.getZ() + z));
					}
				}
			}
		}
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				double r = Math.sqrt(dx * dx + dz * dz);
				boolean here = chapter == Chapter.SHARD || chapter == Chapter.ROAD && (r <= STEP_1 || street(r) || avenue(dx, dz)) || columns.contains(BlockPos.asLong(cx + dx, 0, cz + dz));
				if (r > RADIUS || r < LAKE + 1 || !here || canal(dx, dz)) {
					continue;
				}
				int top = Plan.surface(dx, dz);
				BlockPos lawn = new BlockPos(cx + dx, cy + top, cz + dz);
				if (level.getBlockState(lawn).is(Blocks.DIRT)) {
					// Grass dies under rubble.
					plan.putIfAbsent(lawn, Blocks.GRASS_BLOCK.defaultBlockState());
				}
				for (int h = 1; h <= 18; h++) {
					BlockPos pos = new BlockPos(cx + dx, cy + top + h, cz + dz);
					if (Ruin.isRubble(level.getBlockState(pos))) {
						plan.putIfAbsent(pos, Blocks.AIR.defaultBlockState());
					}
				}
			}
		}
	}

	// ---- Growing things ----

	private void greenery() {
		for (int[] tree : TREES) {
			mason.blossom(cx + tree[0], cy + terrace(Math.hypot(tree[0], tree[1])) + 1, cz + tree[1], tree[2]);
		}
		greatBlossom(101, 101);
		paddies();
	}

	/** Blossoms wherever there is room for them: the same places every time, whatever has been built or broken. */
	private static List<int[]> plant() {
		List<int[]> trees = new ArrayList<>();
		for (int i = 0; i < 620; i++) {
			double r = STEP_1 + 5 + Ruin.hash(i, 3, 61) * (WALL - STEP_1 - 10);
			double a = Ruin.hash(i, 5, 62) * Math.TAU;
			int dx = (int) Math.round(Math.cos(a) * r);
			int dz = (int) Math.round(Math.sin(a) * r);
			if (roomy(dx, dz) && trees.stream().noneMatch(tree -> Math.hypot(tree[0] - dx, tree[1] - dz) < 9)) {
				trees.add(new int[] {dx, dz, 5 + i % 3});
			}
		}
		return List.copyOf(trees);
	}

	private static boolean roomy(int dx, int dz) {
		double r = Math.hypot(dx, dz);
		if (!open(dx, dz) || street(r - 2) || street(r + 2) || ledge(r - 2) || ledge(r + 2) || r > WALL - 8 || Math.min(Math.abs(dx), Math.abs(dz)) < LANE + 5
			|| dx * dz < 0 && (offCanal(dx, dz) < 6 || pool(dx, dz) < 13)) {
			return false;
		}
		for (Home home : homes()) {
			if (Math.abs(dx - home.dx()) < home.rx() + 6 && Math.abs(dz - home.dz()) < home.rz() + 6) {
				return false;
			}
		}
		int[][] halls = {{50, 50, 9, 6}, {-50, -50, 9, 7}, {71, -29, 7, 8}, {-72, 30, 12, 12}, {30, 71, 7, 5}, {-31, -73, 4, 4}, {-104, -101, 7, 11}, {101, 101, 13, 13}, {-70, 126, 14, 10}};
		for (int[] hall : halls) {
			if (Math.abs(dx - hall[0]) < hall[2] + 6 && Math.abs(dz - hall[1]) < hall[3] + 6) {
				return false;
			}
		}
		return true;
	}

	/** The oldest tree in the village, as tall as a house of six floors. */
	private void greatBlossom(int dx, int dz) {
		int x = cx + dx;
		int z = cz + dz;
		int y = cy + 2 * RISE + 1;
		for (int h = -1; h <= 20; h++) {
			double thick = h < 3 ? 3.4 - h * 0.5 : 1.9 - h * 0.04;
			for (int a = -4; a <= 4; a++) {
				for (int b = -4; b <= 4; b++) {
					if (Math.hypot(a, b) <= thick) {
						mason.set(x + a + (int) Math.round(Math.sin(h * 0.25) * 1.5), y + h, z + b, Blocks.CHERRY_LOG);
					}
				}
			}
		}
		for (int i = 0; i < 9; i++) {
			double a = i * Math.TAU / 9;
			double out = i % 2 == 0 ? 7.5 : 5;
			mason.crown(x + (int) Math.round(Math.cos(a) * out), y + 15 + i * 5 % 7, z + (int) Math.round(Math.sin(a) * out), 5);
		}
		mason.crown(x, y + 23, z, 6);
		for (int i = 0; i < 10; i++) {
			double a = i * Math.TAU / 10 + 0.2;
			mason.lantern(x + (int) Math.round(Math.cos(a) * 9), y, z + (int) Math.round(Math.sin(a) * 9), false);
		}
	}

	private void paddies() {
		int y = cy + 2 * RISE;
		for (int dx = -82; dx <= -58; dx++) {
			for (int dz = 118; dz <= 134; dz++) {
				double r = Math.hypot(dx, dz);
				if (street(r) || r > WALL - 5 || r < STREET_2) {
					continue;
				}
				boolean dam = Math.floorMod(dx, 8) == 6 || dz == 118 || dz == 126 || dz == 134 || dx == -82 || dx == -58 || street(r - 1.5) || r > WALL - 6.5;
				mason.set(cx + dx, y - 1, cz + dz, Blocks.MUD);
				mason.set(cx + dx, y, cz + dz, dam ? Blocks.MUD_BRICKS : Blocks.WATER);
				if (!dam && Ruin.hash(dx, dz, 81) < 0.5) {
					mason.set(cx + dx, y + 1, cz + dz, Blocks.LILY_PAD);
				}
			}
		}
	}
}
