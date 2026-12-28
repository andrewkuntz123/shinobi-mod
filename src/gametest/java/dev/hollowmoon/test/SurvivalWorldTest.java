package dev.hollowmoon.test;

import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.WorldSetup;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A brand-new normal world must get its village automatically, on real terrain, with people in it. */
public final class SurvivalWorldTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(client -> client.options.renderDistance().set(10));
		long start = System.nanoTime();
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).create()) {
			TestServerContext server = world.getServer();
			BlockPos at = server.computeOnServer(s -> WorldSetup.village(s.overworld()));
			if (at == null) {
				throw new AssertionError("Failed: new world has no village");
			}
			server.runCommand("gamemode spectator @a");
			server.runCommand("time set 2000");
			server.runCommand("tp @a " + (at.getX() + 62) + " " + (at.getY() + 56) + " " + (at.getZ() + 88) + " 145 32");
			server.waitFor(s -> BuildQueue.isIdle(), 2400);
			System.out.println("[HM-TEST] world ready with village at " + at.toShortString() + " after " + (System.nanoTime() - start) / 1_000_000 + " ms");
			context.waitTicks(60);
			boolean lake = server.computeOnServer(s -> s.overworld().getBlockState(at).is(Blocks.WATER));
			int people = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Resident.class, AABB.ofSize(Vec3.atCenterOf(at), 160, 60, 160)).size());
			System.out.println("[HM-TEST] lake=" + lake + " residents=" + people);
			context.takeScreenshot("natural_overview");
			server.runCommand("tp @a " + (at.getX() + 0.5) + " " + (at.getY() + 12) + " " + (at.getZ() + 90) + " 180 6");
			context.waitTicks(40);
			context.takeScreenshot("natural_gate");
			if (!lake || people < 15) {
				throw new AssertionError("Failed: village incomplete, lake=" + lake + " residents=" + people);
			}
		}
	}
}
