package dev.hollowmoon.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hollowmoon.story.Attack;
import dev.hollowmoon.world.Chapter;
import net.minecraft.server.level.ServerPlayer;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.Plan;
import dev.hollowmoon.world.WorldSetup;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A brand-new normal world must get its village automatically, on real terrain, see it fall, and be able to rebuild it
 * whole, with people in it and a way in.
 * Seeds are fixed so a failure can be repeated. HM_SEED picks one of them, or any other.
 */
public final class SurvivalWorldTest implements FabricClientGameTest {
	private static final String[] SEEDS = {"-6427482907849010906", "1001", "2002", "1002", "1003", "1004", "1005", "3003"};

	private record Route(boolean open, String detail, int y, int z) {
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(client -> client.options.renderDistance().set(16));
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
			// The night of the attack comes first. It is real here, and skipping it must leave the same ruins.
			server.waitFor(s -> Attack.tickNow() >= 0, 6000);
			context.getInput().pressKey(InputConstants.KEY_SPACE);
			context.waitTicks(4);
			context.getInput().pressKey(InputConstants.KEY_SPACE);
			server.waitFor(s -> !Attack.running() && BuildQueue.isIdle(), 4000);
			context.waitTicks(20);
			boolean safe = server.computeOnServer(s -> {
				ServerPlayer player = TestKit.player(s);
				return player.gameMode.isSurvival() && player.getHealth() == player.getMaxHealth() && player.onGround() && !player.isInWall();
			});
			context.takeScreenshot("natural_wake_" + seed);
			int survivors = TestKit.villagers(context, server, at, 5);
			Route ruined = server.computeOnServer(s -> walk(s.overworld(), at));
			if (!safe || survivors != 5 || !ruined.open || server.computeOnServer(s -> WorldSetup.stage(s.overworld())) != 0) {
				throw new AssertionError("Failed: ruined village, seed " + seed + " safe=" + safe + " survivors=" + survivors + " route=" + ruined);
			}
			System.out.println("[HM-TEST] passed: seed " + seed + " wakes in ruins, with five survivors and an open gate road");
			server.runCommand("gamemode spectator @a");
			server.runCommand("time set 2000");
			server.runCommand("tp @a " + (at.getX() + 150) + " " + (at.getY() + 95) + " " + (at.getZ() + 180) + " 140 27");
			context.waitTicks(40);
			context.takeScreenshot("natural_ruin_" + seed);
			for (int chapter = 0; chapter < Chapter.COMPLETE; chapter++) {
				server.runCommand("tsukikage rebuild");
				server.waitFor(s -> BuildQueue.isIdle(), 4000);
				context.waitTicks(2);
			}
			System.out.println("[HM-TEST] seed " + seed + ": village at " + at.toShortString() + " after " + (System.nanoTime() - start) / 1_000_000 + " ms");
			context.waitTicks(60);
			boolean lake = server.computeOnServer(s -> s.overworld().getBlockState(at).is(Blocks.WATER));
			int people = TestKit.villagers(context, server, at, 8 + Plan.FOLK);
			context.takeScreenshot("natural_overview_" + seed);
			Route route = server.computeOnServer(s -> walk(s.overworld(), at));
			server.runCommand("tp @a " + (at.getX() + 7.5) + " " + (route.y + 12) + " " + (route.z + 12) + " 168 18");
			context.waitTicks(40);
			context.takeScreenshot("natural_gate_" + seed);
			if (!lake || people != 8 + Plan.FOLK) {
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
		int y = at.getY() + 2 * Plan.RISE;
		int natural = 0;
		for (int z = at.getZ() + 120; z < at.getZ() + 300; z++) {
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
			if (z > at.getZ() + Plan.RADIUS + 2 && natural >= 5) {
				return new Route(true, "", y, z);
			}
		}
		return new Route(false, "never reached natural ground", y, at.getZ() + 300);
	}

	private static boolean solid(ServerLevel level, int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}
}
