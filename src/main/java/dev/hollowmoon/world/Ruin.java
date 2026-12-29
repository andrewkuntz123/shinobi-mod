package dev.hollowmoon.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Knocks the village down, one district at a time: broken walls, heaps of rubble, claw marks and smoke. The middle of each road stays open. */
public final class Ruin {
	/** The order in which they fall. */
	public enum District { GATE, WEST, PLAZA, EAST, SPIRE, SHARD }

	private static final Set<Block> RUBBLE = Set.of(Blocks.COBBLED_DEEPSLATE, Blocks.BLACKSTONE, Blocks.BASALT, Blocks.AMETHYST_BLOCK, Blocks.CAMPFIRE);
	private static final Set<Block> SCORCH = Set.of(Blocks.BLACKSTONE, Blocks.COARSE_DIRT, Blocks.BASALT, Blocks.COBBLED_DEEPSLATE);
	private static final Set<Block> FRAGILE = Set.of(Blocks.OCHRE_FROGLIGHT, Blocks.PEARLESCENT_FROGLIGHT, Blocks.BARREL, Blocks.SMOKER, Blocks.BREWING_STAND, Blocks.HAY_BLOCK, Blocks.TARGET,
		Blocks.SOUL_CAMPFIRE, Blocks.LOOM, Blocks.COMPOSTER, Blocks.BLAST_FURNACE, Blocks.LILY_PAD);
	/** How many blocks a tick the ruin spreads while someone is watching. */
	private static final double SPEED = 4;
	private static final int SHARD_REACH = 25;
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS;

	private final ServerLevel level;
	private final BlockPos center;
	private final District district;
	/** Where the blow came from, so wreckage flies away from it. Null when nobody is watching. */
	private final Vec3 blow;
	private int flying;

	private Ruin(ServerLevel level, BlockPos center, District district, Vec3 blow) {
		this.level = level;
		this.center = center;
		this.district = district;
		this.blow = blow;
	}

	public static boolean isRubble(BlockState state) {
		return RUBBLE.contains(state.getBlock());
	}

	static boolean isScorched(BlockState state) {
		return SCORCH.contains(state.getBlock());
	}

	/** Queues the fall of one district. When someone is watching, it falls outward from the blow like a wave. */
	public static void strike(ServerLevel level, BlockPos center, District district, Vec3 blow) {
		Ruin ruin = new Ruin(level, center, district, blow);
		List<List<int[]>> rings = new ArrayList<>();
		for (int dx = -Plan.RADIUS; dx <= Plan.RADIUS; dx++) {
			for (int dz = -Plan.RADIUS; dz <= Plan.RADIUS + 8; dz++) {
				double r = Math.sqrt(dx * dx + dz * dz);
				if (r > Plan.RADIUS && !eaves(dx, dz) || !ruin.falls(dx, dz, r)) {
					continue;
				}
				int ring = blow == null ? (dx + Plan.RADIUS) / 3 : (int) (Math.hypot(center.getX() + dx - blow.x, center.getZ() + dz - blow.z) / SPEED);
				while (rings.size() <= ring) {
					rings.add(new ArrayList<>());
				}
				rings.get(ring).add(new int[] {dx, dz});
			}
		}
		for (List<int[]> ring : rings) {
			Runnable fall = () -> {
				ruin.flying = 0;
				ring.forEach(column -> ruin.column(column[0], column[1]));
			};
			if (blow == null) {
				BuildQueue.add(fall);
			} else if (!ring.isEmpty()) {
				BuildQueue.addSlowly(fall);
			}
		}
	}

	/** The roof of the gate reaches out past the edge of the village. */
	private static boolean eaves(int dx, int dz) {
		return Math.abs(dx) <= 32 && dz > Plan.WALL;
	}

	private boolean falls(int dx, int dz, double r) {
		if (district == District.SHARD) {
			return r < SHARD_REACH;
		}
		return r > Plan.LAKE - 0.5 && districtOf(dx, dz, r) == district;
	}

	private static District districtOf(int dx, int dz, double r) {
		if (dz > 100) {
			return District.GATE;
		}
		if (dz < -96) {
			return District.SPIRE;
		}
		return r <= Plan.STEP_1 ? District.PLAZA : dx < 0 ? District.WEST : District.EAST;
	}

	private void column(int dx, int dz) {
		double r = Math.sqrt(dx * dx + dz * dz);
		if (district == District.SHARD) {
			shard(dx, dz);
			return;
		}
		if (r > Plan.RADIUS) {
			for (int h = 8; h <= 30; h++) {
				BlockPos pos = at(dx, center.getY() + 2 * Plan.RISE + h, dz);
				BlockState now = level.getBlockState(pos);
				if (now.is(Blocks.DARK_PRISMARINE) || now.is(Blocks.DARK_PRISMARINE_STAIRS) || now.is(Blocks.DARK_PRISMARINE_SLAB) || now.is(Blocks.LANTERN)) {
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
				}
			}
			return;
		}
		if (Plan.canal(dx, dz)) {
			drain(dx, dz, r);
			return;
		}
		int top = center.getY() + Plan.surface(dx, dz);
		int across = Math.min(Math.abs(dx), Math.abs(dz));
		boolean lane = across <= 1;
		int gouge = gouge(dx, dz, r);
		double keep = gouge > 0 ? 0 : standing(dx, dz, r);
		int lost = 0;
		int high = Math.min(125, level.getHeight(Heightmap.Types.WORLD_SURFACE, center.getX() + dx, center.getZ() + dz) - top);
		for (int h = 1; h <= high && !(r < SHARD_REACH && h > 20); h++) {
			BlockPos pos = at(dx, top + h, dz);
			BlockState now = level.getBlockState(pos);
			if (now.isAir() || level.getBlockEntity(pos) instanceof Container box && !box.isEmpty()) {
				continue;
			}
			BlockState next = h > keep ? Blocks.AIR.defaultBlockState() : worn(now, dx, h, dz);
			if (next.isAir()) {
				lost++;
				fling(pos, now, dx * 31 + h * 7 + dz);
			}
			if (next != now) {
				level.setBlock(pos, next, QUIET);
			}
		}
		if (r < Plan.LAKE + 1.4) {
			return;
		}
		if (gouge > 0) {
			for (int d = 0; d <= gouge; d++) {
				level.setBlock(at(dx, top - d, dz), (d == gouge ? Blocks.BLACKSTONE : Blocks.AIR).defaultBlockState(), QUIET);
			}
			return;
		}
		BlockPos floor = at(dx, top, dz);
		BlockState ground = level.getBlockState(floor);
		if (noise(dx * 0.17 + 40, dz * 0.17) > 0.64 && hash(dx, dz, 5) > 0.25 && !Plan.avenue(dx, dz) && !Plan.bank(dx, dz) && !ground.is(Blocks.LADDER) && ground.getFluidState().isEmpty()) {
			level.setBlock(floor, (hash(dx, dz, 6) > 0.45 ? Blocks.COARSE_DIRT : Blocks.BLACKSTONE).defaultBlockState(), QUIET);
		}
		if (ground.getFluidState().isEmpty()) {
			heap(dx, dz, r, top, lost, lane);
		}
	}

	/** The canals run dry, dammed at both ends. The bridges hold. */
	private void drain(int dx, int dz, double r) {
		int top = center.getY() + Plan.terrace(r);
		boolean dam = r < Plan.LAKE + 3.5;
		for (int h = Plan.RISE; h >= -1; h--) {
			BlockPos pos = at(dx, top + h, dz);
			BlockState now = level.getBlockState(pos);
			if (now.getFluidState().isEmpty() && !dam) {
				continue;
			}
			if (dam && h <= 0) {
				level.setBlock(pos, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), QUIET);
			} else if (!now.isAir()) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
			}
		}
		BlockPos bed = at(dx, top - 1, dz);
		if (!dam && !Plan.bridge(dx, dz) && noise(dx * 0.3, dz * 0.3 + 40) > 0.62) {
			level.setBlock(bed, (hash(dx, dz, 41) < 0.5 ? Blocks.COBBLED_DEEPSLATE : Blocks.BLACKSTONE).defaultBlockState(), QUIET);
		}
	}

	/** Loose rubble: deeper where more came down. */
	private void heap(int dx, int dz, double r, int top, int lost, boolean lane) {
		// The ladder to the undercroft and the lanes stay clear.
		if (lane || Math.abs(dx - 29) <= 2 && Math.abs(dz - 48) <= 2) {
			return;
		}
		double bulk = noise(dx * 0.31, dz * 0.31 + 90) + Math.min(0.28, lost * 0.045) - (Plan.avenue(dx, dz) || Plan.street(r) ? 0.16 : 0);
		int height = bulk > 0.98 ? 2 : bulk > 0.72 ? 1 : 0;
		for (int h = 1; h <= height; h++) {
			BlockPos pos = at(dx, top + h, dz);
			if (!level.getBlockState(pos).isAir()) {
				return;
			}
			double pick = hash(dx, dz, h + 20);
			level.setBlock(pos, (pick < 0.5 ? Blocks.COBBLED_DEEPSLATE : pick < 0.8 ? Blocks.BLACKSTONE : Blocks.BASALT).defaultBlockState(), QUIET);
		}
		if (height > 0 && hash(dx, dz, 33) < 0.022) {
			// Something is still burning under there.
			BlockPos pos = at(dx, top + height + 1, dz);
			if (level.getBlockState(pos).isAir()) {
				level.setBlock(pos, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true), QUIET);
			}
		} else if (hash(dx, dz, 34) < (r < Plan.STEP_1 ? 0.012 : 0.003)) {
			// Splinters of the moon, driven into the ground.
			for (int h = 1; h <= 2 + (int) (hash(dx, dz, 35) * 3); h++) {
				level.setBlock(at(dx, top + h, dz), Blocks.AMETHYST_BLOCK.defaultBlockState(), QUIET);
			}
		}
	}

	/** How many blocks of a wall are left here. */
	private static double standing(int dx, int dz, double r) {
		if (Math.abs(dx) <= 13 && Math.abs(dz - Plan.SPIRE_Z) <= 13) {
			// Snapped off at a slant.
			return 25 + dx * 1.15 + 6 * noise(dx * 0.3, dz * 0.3);
		}
		if (dz > 0 && Math.abs(dx) < 26 && r > Plan.WALL - 7) {
			// Where it came in.
			return dx <= -6 && dx >= -8 ? 13 : dx >= 6 && dx <= 8 ? 5 : Math.abs(dx) < 6 ? 0 : noise(dx * 0.4, 3) * 7;
		}
		if (Math.abs(r - Plan.WALL) < 6.5) {
			double turn = Math.atan2(dz, dx) * 14;
			double breach = noise(turn, 7);
			return breach < 0.36 ? hash(dx, dz, 9) * 1.6 : 5 + breach * 8;
		}
		return (noise(dx * 0.17, dz * 0.17 + 11) - 0.3) * 14 + hash(dx, dz, 2) * 1.4;
	}

	private BlockState worn(BlockState now, int dx, int h, int dz) {
		Block block = now.getBlock();
		double luck = hash(dx * 3 + h, dz, h);
		if (now.is(BlockTags.LOGS) && block == Blocks.CHERRY_LOG) {
			return (h < 4 ? Blocks.BASALT : Blocks.AIR).defaultBlockState();
		}
		if (FRAGILE.contains(block) || block instanceof LanternBlock || block instanceof DoorBlock || block instanceof LadderBlock || block instanceof SlabBlock
			|| block instanceof StairBlock || now.is(BlockTags.LEAVES) || now.is(BlockTags.FENCES) && luck < 0.6 || luck < 0.09) {
			return Blocks.AIR.defaultBlockState();
		}
		if (now.is(BlockTags.LOGS) && luck < 0.45) {
			return Blocks.BASALT.defaultBlockState();
		}
		return luck < 0.24 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : now;
	}

	/** How deep the claws went here. Roads, water, the wall and the spire are spared. */
	static int gouge(int dx, int dz, double r) {
		boolean spared = Math.min(Math.abs(dx), Math.abs(dz)) <= Plan.LANE + 1 || r < Plan.LAKE + 4 || r > Plan.WALL - 6 || dx * dz < 0 && (Plan.offCanal(dx, dz) < 6 || Plan.pool(dx, dz) < 13)
			|| Math.abs(dx) <= 30 && dz < -106 || Math.hypot(dx - 101, dz - 101) < 14;
		return spared ? 0 : claw(dx, dz);
	}

	/** Three long gouges, from the gate past the lake to the spire. Returns how deep. */
	private static int claw(int dx, int dz) {
		// Distance from a slanting line, a little bent.
		double along = dz / (double) Plan.RADIUS;
		double line = 44 * along + 40 + 7 * Math.sin(along * 4);
		for (int i = -1; i <= 1; i++) {
			double off = Math.abs(dx - line - i * 12);
			if (off < 2.8 && noise(dz * 0.07, i * 9 + 60) > 0.27) {
				return off < 1.2 ? 3 : off < 2 ? 2 : 1;
			}
		}
		return 0;
	}

	/** The light goes out of the shard, and part of it is gone. */
	private void shard(int dx, int dz) {
		for (int h = 24; h <= 92; h++) {
			BlockPos pos = at(dx, center.getY() + h, dz);
			BlockState now = level.getBlockState(pos);
			if (now.isAir()) {
				continue;
			}
			boolean gone = noise(dx * 0.18 + h * 0.08, dz * 0.18 - h * 0.12) > 0.7;
			BlockState next = gone ? Blocks.AIR.defaultBlockState()
				: now.is(Blocks.PEARLESCENT_FROGLIGHT) ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
				: now.is(Blocks.AMETHYST_BLOCK) ? Blocks.OBSIDIAN.defaultBlockState() : now.is(Blocks.SMOOTH_QUARTZ) ? Blocks.SMOOTH_BASALT.defaultBlockState() : now;
			if (gone) {
				fling(pos, now, h + dx);
			}
			level.setBlock(pos, next, QUIET);
		}
	}

	private void fling(BlockPos pos, BlockState state, int salt) {
		if (blow == null || flying >= 9 || !state.isSolid() || hash(pos.getX(), pos.getZ(), salt) > 0.035) {
			return;
		}
		flying++;
		FallingBlockEntity piece = FallingBlockEntity.fall(level, pos, state);
		piece.dropItem = false;
		piece.disableDrop();
		Vec3 away = Vec3.atCenterOf(pos).subtract(blow).normalize();
		double force = 0.5 + level.getRandom().nextDouble() * 0.9;
		piece.setDeltaMovement(away.x * force, 0.45 + level.getRandom().nextDouble() * 0.7, away.z * force);
		piece.syncVelocity = true;
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), true, true, pos.getX(), pos.getY(), pos.getZ(), 24, 1.5, 1.5, 1.5, 0.2);
		if (flying % 6 == 0) {
			level.sendParticles(ParticleTypes.EXPLOSION, true, true, pos.getX(), pos.getY(), pos.getZ(), 2, 2, 2, 2, 0);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, true, true, pos.getX(), pos.getY(), pos.getZ(), 16, 2.5, 2, 2.5, 0.05);
		}
	}

	private BlockPos at(int dx, int y, int dz) {
		return new BlockPos(center.getX() + dx, y, center.getZ() + dz);
	}

	static double hash(int x, int z, int salt) {
		long h = x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL + salt * 0x165667B19E3779F9L;
		h = (h ^ h >>> 32) * 0xD6E8FEB86659FD93L;
		return ((h ^ h >>> 32) & 0xFFFFFF) / (double) 0x1000000;
	}

	/** Smooth noise from 0 to 1. */
	static double noise(double x, double z) {
		int ix = (int) Math.floor(x);
		int iz = (int) Math.floor(z);
		double fx = x - ix;
		double fz = z - iz;
		fx = fx * fx * (3 - 2 * fx);
		fz = fz * fz * (3 - 2 * fz);
		double a = hash(ix, iz, 1) + (hash(ix + 1, iz, 1) - hash(ix, iz, 1)) * fx;
		double b = hash(ix, iz + 1, 1) + (hash(ix + 1, iz + 1, 1) - hash(ix, iz + 1, 1)) * fx;
		return a + (b - a) * fz;
	}
}
