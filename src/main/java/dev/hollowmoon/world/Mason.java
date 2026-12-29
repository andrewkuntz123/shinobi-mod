package dev.hollowmoon.world;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Building vocabulary shared by every structure: walls, eaves, lanterns, trees. */
public final class Mason {
	public record Style(Block wall, Block post, Block floor, Block roofStair, Block roofSlab, Block roofBlock) {
	}

	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS;
	private final ServerLevel level;
	/** When set, blocks are written down here instead of being placed. */
	private Map<BlockPos, BlockState> sketch;

	public Mason(ServerLevel level) {
		this.level = level;
	}

	public void set(int x, int y, int z, BlockState state) {
		BlockPos pos = new BlockPos(x, y, z);
		if (sketch != null) {
			sketch.put(pos, state);
		} else if (level.getBlockState(pos) != state) {
			level.setBlock(pos, state, QUIET);
		}
	}

	/** From now on, only remember what would be built. */
	Map<BlockPos, BlockState> sketch() {
		sketch = new LinkedHashMap<>();
		return sketch;
	}

	/** Places one block without touching anything a player has stored things in. */
	static void place(ServerLevel level, BlockPos pos, BlockState state) {
		if (level.getBlockState(pos) != state && !(level.getBlockEntity(pos) instanceof Container box && !box.isEmpty())) {
			level.setBlock(pos, state, QUIET);
		}
	}

	public void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	public void box(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				for (int y = y0; y <= y1; y++) {
					set(x, y, z, block);
				}
			}
		}
	}

	public void lantern(int x, int y, int z, boolean hanging) {
		set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, hanging));
	}

	public void lampPost(int x, int y, int z) {
		set(x, y, z, Blocks.POLISHED_DEEPSLATE);
		set(x, y + 1, z, Blocks.DARK_OAK_FENCE);
		set(x, y + 2, z, Blocks.DARK_OAK_FENCE);
		lantern(x, y + 3, z, false);
	}

	/** One storey: floor, corner posts, walls and glowing paper windows. */
	public void storey(int cx, int y, int cz, int rx, int rz, int height, Style s) {
		box(cx - rx, y, cz - rz, cx + rx, y, cz + rz, s.floor);
		for (int x = -rx; x <= rx; x++) {
			for (int z = -rz; z <= rz; z++) {
				boolean edgeX = Math.abs(x) == rx;
				boolean edgeZ = Math.abs(z) == rz;
				for (int h = 1; h <= height; h++) {
					Block block = Blocks.AIR;
					if (edgeX && edgeZ) {
						block = s.post;
					} else if (edgeX || edgeZ) {
						int along = edgeX ? z : x;
						boolean window = h >= 2 && h < height && Math.floorMod(along, 3) != 0;
						block = window ? Blocks.OCHRE_FROGLIGHT : h == height ? s.post : s.wall;
						if (window && h == 2) {
							block = s.wall;
						}
					}
					set(cx + x, y + h, cz + z, block);
				}
			}
		}
		lantern(cx, y + height, cz, true);
		set(cx, y + height + 1, cz, s.floor);
	}

	/** Hipped roof with deep eaves whose corners sweep upward. */
	public void roof(int cx, int y, int cz, int rx, int rz, Style s, boolean cap) {
		int ox = rx + 2;
		int oz = rz + 2;
		for (int layer = 0; layer <= Math.min(ox, oz); layer++) {
			int ex = ox - layer;
			int ez = oz - layer;
			int ry = y + layer;
			if (!cap && layer > 2) {
				return;
			}
			for (int x = -ex; x <= ex; x++) {
				edge(cx + x, ry, cz - ez, Direction.SOUTH, s);
				edge(cx + x, ry, cz + ez, Direction.NORTH, s);
			}
			for (int z = -ez; z <= ez; z++) {
				edge(cx - ex, ry, cz + z, Direction.EAST, s);
				edge(cx + ex, ry, cz + z, Direction.WEST, s);
			}
			for (int x = -ex + 1; x < ex && layer > 0; x++) {
				set(cx + x, ry, cz - ez + 1, s.roofBlock);
				set(cx + x, ry, cz + ez - 1, s.roofBlock);
			}
			for (int z = -ez + 1; z < ez && layer > 0; z++) {
				set(cx - ex + 1, ry, cz + z, s.roofBlock);
				set(cx + ex - 1, ry, cz + z, s.roofBlock);
			}
			if (layer == 0) {
				for (int sx = -1; sx <= 1; sx += 2) {
					for (int sz = -1; sz <= 1; sz += 2) {
						int x = cx + sx * ex;
						int z = cz + sz * ez;
						set(x, ry, z, s.roofBlock);
						set(x, ry + 1, z, s.roofSlab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
						lantern(x, ry - 1, z, true);
					}
				}
			}
		}
	}

	private void edge(int x, int y, int z, Direction up, Style s) {
		set(x, y, z, s.roofStair.defaultBlockState().setValue(StairBlock.FACING, up));
	}

	public void door(int x, int y, int z, Direction front) {
		BlockState door = Blocks.CHERRY_DOOR.defaultBlockState().setValue(DoorBlock.FACING, front.getOpposite());
		set(x, y, z, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		set(x, y + 1, z, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
	}

	public void house(int cx, int y, int cz, int rx, int rz, int floors, Direction front, Style s) {
		for (int f = 0; f < floors; f++) {
			storey(cx, y + f * 5, cz, rx, rz, 4, s);
		}
		roof(cx, y + floors * 5, cz, rx, rz, s, true);
		int dx = cx + front.getStepX() * rx;
		int dz = cz + front.getStepZ() * rz;
		set(dx, y + 3, dz, s.post);
		door(dx, y + 1, dz, front);
		set(dx + front.getStepX(), y, dz + front.getStepZ(), Blocks.POLISHED_DEEPSLATE);
		for (int f = 1; f < floors; f++) {
			for (int h = 1; h <= 5; h++) {
				BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, front);
				set(cx - front.getStepX() * (rx - 1) + (front.getStepX() == 0 ? rx - 1 : 0), y + (f - 1) * 5 + h,
					cz - front.getStepZ() * (rz - 1) + (front.getStepZ() == 0 ? rz - 1 : 0), ladder);
			}
		}
	}

	/** A round cloud of blossoms. */
	void crown(int x, int y, int z, int size) {
		BlockState leaves = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		for (int dx = -size; dx <= size; dx++) {
			for (int dz = -size; dz <= size; dz++) {
				for (int dy = -2; dy <= 3; dy++) {
					if (Math.sqrt(dx * dx + dz * dz + dy * dy * 3) < size + ((dx * 31 + dz * 17) & 3) * 0.2) {
						set(x + dx, y + dy, z + dz, leaves);
					}
				}
			}
		}
	}

	public void blossom(int x, int y, int z, int height) {
		box(x, y, z, x, y + height, z, Blocks.CHERRY_LOG);
		BlockState leaves = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				for (int dy = -1; dy <= 2; dy++) {
					double r = Math.sqrt(dx * dx + dz * dz + dy * dy * 3.2);
					if (r < 4.1 + ((dx * 31 + dz * 17) & 3) * 0.15 && (dx != 0 || dz != 0 || dy > 0)) {
						set(x + dx, y + height + dy, z + dz, leaves);
					}
				}
			}
		}
	}
}
