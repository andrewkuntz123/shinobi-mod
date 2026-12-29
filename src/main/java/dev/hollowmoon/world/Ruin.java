package dev.hollowmoon.world;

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
import net.minecraft.world.phys.Vec3;

/** Knocks the village down, one district at a time: broken walls, heaps of rubble, claw marks and smoke. The middle of each road stays open. */
public final class Ruin {
	/** The order in which they fall. */
	public enum District { GATE, WEST, PLAZA, EAST, SPIRE, SHARD }

	private static final Set<Block> RUBBLE = Set.of(Blocks.COBBLED_DEEPSLATE, Blocks.BLACKSTONE, Blocks.BASALT, Blocks.AMETHYST_BLOCK, Blocks.CAMPFIRE);
	private static final Set<Block> SCORCH = Set.of(Blocks.BLACKSTONE, Blocks.COARSE_DIRT, Blocks.BASALT, Blocks.COBBLED_DEEPSLATE);
	private static final Set<Block> FRAGILE = Set.of(Blocks.OCHRE_FROGLIGHT, Blocks.PEARLESCENT_FROGLIGHT, Blocks.BARREL, Blocks.SMOKER, Blocks.BREWING_STAND, Blocks.HAY_BLOCK, Blocks.TARGET);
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

	/** Queues the fall of one district. */
	public static void strike(ServerLevel level, BlockPos center, District district, Vec3 blow) {
		Ruin ruin = new Ruin(level, center, district, blow);
		for (int x = -Tsukikage.RADIUS; x <= Tsukikage.RADIUS; x++) {
			int dx = x;
			BuildQueue.add(() -> {
				for (int dz = -Tsukikage.RADIUS; dz <= Tsukikage.RADIUS; dz++) {
					ruin.column(dx, dz);
				}
			});
		}
	}

	/** Height of the walking surface above the plaza. */
	static int surface(int dx, int dz, double r) {
		int across = Math.min(Math.abs(dx), Math.abs(dz));
		return across <= 3 && r > Tsukikage.LAKE + 1 ? Tsukikage.climb(Math.max(Math.abs(dx), Math.abs(dz))) : Tsukikage.terrace(r);
	}

	private static District districtOf(int dx, int dz, double r) {
		if (dz > 44) {
			return District.GATE;
		}
		if (dz < -44) {
			return District.SPIRE;
		}
		return r <= Tsukikage.STEP_1 ? District.PLAZA : dx < 0 ? District.WEST : District.EAST;
	}

	private void column(int dx, int dz) {
		double r = Math.sqrt(dx * dx + dz * dz);
		if (r > Tsukikage.RADIUS) {
			return;
		}
		if (district == District.SHARD) {
			if (r < 13) {
				shard(dx, dz);
			}
			return;
		}
		if (districtOf(dx, dz, r) != district || r < Tsukikage.LAKE - 0.5) {
			return;
		}
		int top = center.getY() + surface(dx, dz, r);
		int across = Math.min(Math.abs(dx), Math.abs(dz));
		boolean lane = across <= 1;
		boolean spire = Math.abs(dx) <= 9 && Math.abs(dz + 57) <= 9;
		int gouge = gouge(dx, dz, r);
		double keep = gouge > 0 ? 0 : standing(dx, dz, r, spire);
		int lost = 0;
		for (int h = 1; h <= 62 && !(r < 13 && h > 11); h++) {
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
		if (r < Tsukikage.LAKE + 1.4) {
			return;
		}
		if (gouge > 0) {
			for (int d = 0; d <= gouge; d++) {
				level.setBlock(at(dx, top - d, dz), (d == gouge ? Blocks.BLACKSTONE : Blocks.AIR).defaultBlockState(), QUIET);
			}
			return;
		}
		BlockPos floor = at(dx, top, dz);
		if (noise(dx * 0.17 + 40, dz * 0.17) > 0.64 && hash(dx, dz, 5) > 0.25 && across > 3 && !level.getBlockState(floor).is(Blocks.LADDER)) {
			level.setBlock(floor, (hash(dx, dz, 6) > 0.45 ? Blocks.COARSE_DIRT : Blocks.BLACKSTONE).defaultBlockState(), QUIET);
		}
		heap(dx, dz, r, top, lost, lane);
	}

	/** Loose rubble: deeper where more came down. */
	private void heap(int dx, int dz, double r, int top, int lost, boolean lane) {
		// The ladder to the undercroft and the lanes stay clear.
		if (lane || Math.abs(dx - 15) <= 2 && Math.abs(dz - 23) <= 2) {
			return;
		}
		double bulk = noise(dx * 0.31, dz * 0.31 + 90) + Math.min(0.28, lost * 0.045) - (Math.min(Math.abs(dx), Math.abs(dz)) <= 3 ? 0.16 : 0);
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
		} else if (r < Tsukikage.STEP_1 && hash(dx, dz, 34) < 0.012) {
			// Splinters of the moon, driven into the plaza.
			for (int h = 1; h <= 2 + (int) (hash(dx, dz, 35) * 3); h++) {
				level.setBlock(at(dx, top + h, dz), Blocks.AMETHYST_BLOCK.defaultBlockState(), QUIET);
			}
		}
	}

	/** How many blocks of a wall are left here. */
	private static double standing(int dx, int dz, double r, boolean spire) {
		if (spire) {
			// Snapped off at a slant.
			return 13 + dx * 0.95 + 4 * noise(dx * 0.4, dz * 0.4);
		}
		if (dz > 0 && Math.abs(dx) < 15 && r > Tsukikage.WALL - 4) {
			// Where it came in.
			return dx == -5 ? 8 : dx == 5 ? 3 : Math.abs(dx) < 6 ? 0 : noise(dx * 0.5, 3) * 3;
		}
		if (r > Tsukikage.WALL - 1.3) {
			double turn = Math.atan2(dz, dx) * 9;
			double breach = noise(turn, 7);
			return breach < 0.36 ? hash(dx, dz, 9) * 1.6 : 4 + breach * 4;
		}
		return (noise(dx * 0.21, dz * 0.21 + 11) - 0.3) * 11 + hash(dx, dz, 2) * 1.4;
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

	/** How deep the claws went here. Roads, the lake shore and the spire are spared. */
	static int gouge(int dx, int dz, double r) {
		boolean spared = Math.min(Math.abs(dx), Math.abs(dz)) <= 4 || r < Tsukikage.LAKE + 3 || Math.abs(dx) <= 9 && Math.abs(dz + 57) <= 9;
		return spared ? 0 : claw(dx, dz);
	}

	/** Three long gouges, from the gate past the lake to the spire. Returns how deep. */
	private static int claw(int dx, int dz) {
		// Distance from a slanting line, a little bent.
		double along = dz / 70.0;
		double line = 21 * along + 17 + 3 * Math.sin(along * 4);
		for (int i = -1; i <= 1; i++) {
			double off = Math.abs(dx - line - i * 7);
			if (off < 1.7 && noise(dz * 0.12, i * 9 + 60) > 0.3) {
				return off < 0.8 ? 2 : 1;
			}
		}
		return 0;
	}

	/** The light goes out of the shard, and part of it is gone. */
	private void shard(int dx, int dz) {
		for (int h = 12; h <= 44; h++) {
			BlockPos pos = at(dx, center.getY() + h, dz);
			BlockState now = level.getBlockState(pos);
			if (now.isAir()) {
				continue;
			}
			boolean gone = noise(dx * 0.3 + h * 0.13, dz * 0.3 - h * 0.21) > 0.7;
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
		if (blow == null || flying >= 70 || !state.isSolid() || hash(pos.getX(), pos.getZ(), salt) > 0.035) {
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
	private static double noise(double x, double z) {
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
