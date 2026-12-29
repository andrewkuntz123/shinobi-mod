package dev.hollowmoon.test;

import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.WorldSetup;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A brand-new normal world must get its village automatically, on real terrain, with people in it and a way in.
 * Seeds are fixed so a failure can be repeated. HM_SEED picks one of them, or any other.
 */
public final class SurvivalWorldTest implements FabricClientGameTest {
	private static final String[] SEEDS = {"-6427482907849010906", "1001", "2002", "1002", "1003", "1004", "1005", "3003"};

	private record Route(boolean open, String detail, int y, int z) {
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(client -> client.options.renderDistance().set(10));
		String only = System.getenv("HM_SEED");
		for (String seed : only == null || only.isBlank() ? SEEDS : new String[] {only}) {
			check(context, seed);
		}
	}

	private static void check(ClientGameTestContext context, String seed) {
		long start = System.nanoTime();
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(seed)).create()) {
			TestServerContext server = world.getServer();
			BlockPos at = server.computeOnServer(s -> WorldSetup.village(s.overworld()));
			if (at == null) {
				throw new AssertionError("Failed: new world has no village, seed " + seed);
			}
			server.runCommand("gamemode spectator @a");
			server.runCommand("time set 2000");
			server.runCommand("tp @a " + (at.getX() + 62) + " " + (at.getY() + 56) + " " + (at.getZ() + 88) + " 145 32");
			server.waitFor(s -> BuildQueue.isIdle(), 2400);
			System.out.println("[HM-TEST] seed " + seed + ": village at " + at.toShortString() + " after " + (System.nanoTime() - start) / 1_000_000 + " ms");
			context.waitTicks(60);
			boolean lake = server.computeOnServer(s -> s.overworld().getBlockState(at).is(Blocks.WATER));
			int people = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Resident.class, AABB.ofSize(Vec3.atCenterOf(at), 160, 60, 160)).size());
			context.takeScreenshot("natural_overview_" + seed);
			Route route = server.computeOnServer(s -> walk(s.overworld(), at));
			server.runCommand("tp @a " + (at.getX() + 7.5) + " " + (route.y + 12) + " " + (route.z + 12) + " 168 18");
			context.waitTicks(40);
			context.takeScreenshot("natural_gate_" + seed);
			if (!lake || people < 15) {
				throw new AssertionError("Failed: village incomplete, seed " + seed + " lake=" + lake + " residents=" + people);
			}
			if (!route.open) {
				throw new AssertionError("Failed: gate route " + route.detail + ", seed " + seed);
			}
			System.out.println("[HM-TEST] passed: seed " + seed + " residents=" + people + ", gate road reaches open ground at z+" + (route.z - at.getZ()));
		}
	}

	/** Walks the road from inside the gate, one block at a time, until five blocks of natural ground are behind us. */
	private static Route walk(ServerLevel level, BlockPos at) {
		int y = at.getY() + 8;
		int natural = 0;
		for (int z = at.getZ() + 52; z < at.getZ() + 200; z++) {
			int next = Integer.MIN_VALUE;
			for (int h = y + 1; h >= y - 1 && next == Integer.MIN_VALUE; h--) {
				if (solid(level, at.getX(), h, z)) {
					next = h;
				}
			}
			if (next == Integer.MIN_VALUE || solid(level, at.getX(), next + 1, z) || solid(level, at.getX(), next + 2, z)) {
				StringBuilder column = new StringBuilder();
				for (int h = y + 4; h >= y - 4; h--) {
					column.append(' ').append(level.getBlockState(new BlockPos(at.getX(), h, z)).getBlock().getDescriptionId().replace("block.minecraft.", ""));
				}
				return new Route(false, "blocked at z+" + (z - at.getZ()) + " y=" + y + ", column from y+4 down:" + column, y, z);
			}
			BlockState floor = level.getBlockState(new BlockPos(at.getX(), next, z));
			natural = floor.is(Blocks.STONE_BRICKS) || floor.is(Blocks.STONE_BRICK_STAIRS) ? 0 : natural + 1;
			y = next;
			if (z > at.getZ() + 72 && natural >= 5) {
				return new Route(true, "", y, z);
			}
		}
		return new Route(false, "never reached natural ground", y, at.getZ() + 200);
	}

	private static boolean solid(ServerLevel level, int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}
}
