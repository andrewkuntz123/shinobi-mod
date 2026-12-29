package dev.hollowmoon.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** The two sizes Tsukikage comes in. Villages raised before 0.14 are small, and stay as they are. */
public enum Town {
	SMALL(70, 27, new BlockPos(-57, 9, 0), new BlockPos(0, 1, 26), new BlockPos(0, 9, 78)),
	LARGE(Plan.RADIUS, Plan.SHARD_UP, new BlockPos(Plan.ARENA_X, 2 * Plan.RISE + 1, 0), new BlockPos(0, 2 * Plan.RISE + 1, Plan.WARD_Z), new BlockPos(0, 2 * Plan.RISE + 1, Plan.RADIUS + 5));

	public final int radius;
	/** Height of the middle of the shard. */
	public final int shard;
	/** All of these are counted from the plaza. */
	public final BlockPos arena;
	public final BlockPos ward;
	public final BlockPos gate;

	Town(int radius, int shard, BlockPos arena, BlockPos ward, BlockPos gate) {
		this.radius = radius;
		this.shard = shard;
		this.arena = arena;
		this.ward = ward;
		this.gate = gate;
	}

	public static Town of(ServerLevel level) {
		return WorldSetup.large(level) ? LARGE : SMALL;
	}

	/** Height of the walking surface above the plaza. */
	public int surface(int dx, int dz) {
		return this == LARGE ? Plan.surface(dx, dz) : OldTsukikage.terrace(Math.hypot(dx, dz));
	}

	/** Whether a place is in the village or right outside its wall. */
	public boolean holds(BlockPos village, BlockPos pos, int beyond) {
		return Math.hypot(pos.getX() - village.getX(), pos.getZ() - village.getZ()) <= radius + beyond && Math.abs(pos.getY() - village.getY()) < 110;
	}
}
