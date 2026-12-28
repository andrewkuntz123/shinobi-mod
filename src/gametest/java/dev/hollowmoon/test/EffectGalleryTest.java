package dev.hollowmoon.test;

import dev.hollowmoon.client.fx.FxPreviewCommand;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Plays every technique in a real world and captures its key beats for visual review. */
public final class EffectGalleryTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("time set 18000");
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("tp @a 0.5 -60 0.5 0 -14");
			context.waitTicks(20);
			context.runOnClient(client -> client.gui.hud.getChat().clearMessages(false));
			capture(context, "moonfall", 24, 44, 60, 80);
			capture(context, "thornbolt", 6, 14);
			capture(context, "cinder_bloom", 28, 42);
			capture(context, "crescent_gale", 8, 14);
			capture(context, "lantern_colossus", 24, 70);
		}
	}

	private static void capture(ClientGameTestContext context, String effect, int... ticks) {
		int played = context.computeOnClient(client -> FxPreviewCommand.play(effect));
		if (played != 1) {
			throw new AssertionError("Effect did not play: " + effect);
		}
		int now = 0;
		for (int tick : ticks) {
			context.waitTicks(tick - now);
			now = tick;
			context.takeScreenshot(effect + "_" + tick);
		}
		context.waitTicks(effect.equals("lantern_colossus") ? 5 : 60);
	}
}
