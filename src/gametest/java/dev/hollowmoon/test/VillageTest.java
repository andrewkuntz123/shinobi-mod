package dev.hollowmoon.test;

import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.WorldSetup;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

/** Raises the village in a real world and photographs its landmarks. */
public final class VillageTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(client -> client.options.renderDistance().set(24));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamemode spectator @a");
			server.runCommand("time set 12700");
			server.runCommand("tp @a 0 -20 0");
			long start = System.nanoTime();
			server.runOnServer(s -> WorldSetup.place(s.overworld(), new BlockPos(0, -48, 0)));
			int ticks = server.waitFor(s -> BuildQueue.isIdle(), 4000);
			System.out.println("[HM-TEST] village built in " + ticks + " ticks, " + (System.nanoTime() - start) / 1_000_000 + " ms");
			if (!server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(0, -48, 0)).is(Blocks.WATER))) {
				throw new AssertionError("Failed: crater lake is missing");
			}
			String[][] shots = {
				{"01_overview", "165 45 190 139 26"}, {"02_plan", "0 215 0 180 90"}, {"03_approach", "0.5 -28 214 180 -4"}, {"04_avenue", "0.5 -28 150 180 6"},
				{"05_plaza", "-32 -40 54 -150 -18"}, {"06_market", "46 -41 8 40 8"}, {"07_falls", "84 -26 -52 118 18"}, {"08_spire", "40 -20 -70 147 -12"},
				{"09_school", "84 -30 26 -112 8"}, {"10_arena", "-96 -22 34 125 20"}, {"11_wall", "122 -10 92 60 14"}, {"12_mender", "40 -36 68 -160 12"},
				{"13_archive", "-26 -34 -38 140 6"}, {"14_shrine", "-86 -28 -86 135 4"}, {"15_tree", "78 -26 82 -45 -4"}, {"16_undercroft", "28.5 -54.5 48.5 90 5"}};
			for (String[] shot : shots) {
				shot(context, server, "village_" + shot[0], shot[1]);
			}
		}
	}

	private static void shot(ClientGameTestContext context, TestServerContext server, String name, String where) {
		server.runCommand("tp @a " + where);
		context.waitTicks(40);
		context.takeScreenshot(name);
	}
}
