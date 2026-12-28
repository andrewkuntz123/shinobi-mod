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
		context.runOnClient(client -> client.options.renderDistance().set(10));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamemode spectator @a");
			server.runCommand("time set 12700");
			server.runCommand("tp @a 0 -20 0");
			long start = System.nanoTime();
			server.runOnServer(s -> WorldSetup.place(s.overworld(), new BlockPos(0, -48, 0)));
			int ticks = server.waitFor(s -> BuildQueue.isIdle(), 1200);
			System.out.println("[HM-TEST] village built in " + ticks + " ticks, " + (System.nanoTime() - start) / 1_000_000 + " ms");
			if (!server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(0, -48, 0)).is(Blocks.WATER))) {
				throw new AssertionError("Failed: crater lake is missing");
			}
			shot(context, server, "village_overview", "62 8 88 145 32");
			shot(context, server, "village_gate", "0.5 -36 60 180 4");
			shot(context, server, "village_plaza", "-20 -44 22 -130 -12");
			shot(context, server, "village_spire", "14 -34 -30 155 -14");
			shot(context, server, "village_undercroft", "14 -54.5 23.5 90 5");
		}
	}

	private static void shot(ClientGameTestContext context, TestServerContext server, String name, String where) {
		server.runCommand("tp @a " + where);
		context.waitTicks(50);
		context.takeScreenshot(name);
	}
}
