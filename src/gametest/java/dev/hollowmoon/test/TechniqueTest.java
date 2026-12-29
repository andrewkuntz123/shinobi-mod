package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.client.fx.FxPreviewCommand;
import dev.hollowmoon.client.fx.FxSound;
import dev.hollowmoon.jutsu.JutsuCaster.Result;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Damage and behaviour of the later techniques, plus every sound cue. */
public final class TechniqueTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("time set 18000");
			server.runCommand("gamemode creative @a");
			server.runCommand("tp @a 0.5 -60 0.5 0 4");
			context.waitTicks(20);
			context.runOnClient(client -> client.gui.hud.getChat().clearMessages(false));

			String missing = context.computeOnClient(client -> FxSound.CUES.values().stream().flatMap(java.util.List::stream).map(FxSound.Cue::sound).distinct()
				.filter(name -> client.getSoundManager().getSoundEvent(HollowMoon.id(name)) == null).toList().toString());
			check(missing.equals("[]"), "every sound cue resolves " + missing);

			ready(server, 1200);
			summon(server, 11, false);
			double far = ask(server, p -> (double) foe(p).distanceTo(p));
			float before = foeHealth(server);
			check(cast(server, "coilwave") == Result.CAST, "coilwave cast");
			context.waitTicks(18);
			context.takeScreenshot("coilwave");
			context.waitTicks(25);
			check(foeHealth(server) < before, "coilwave damage");
			check(ask(server, p -> (double) foe(p).distanceTo(p)) < far - 3, "coilwave drags the target closer");

			summon(server, 9, true);
			before = foeHealth(server);
			check(cast(server, "cinder_bloom") == Result.CAST, "cinder bloom cast");
			context.waitTicks(72);
			check(foeHealth(server) < before, "cinder bloom damage");

			ready(server, 1200);
			summon(server, 3, false);
			before = foeHealth(server);
			check(cast(server, "basalt_crown") == Result.CAST, "basalt crown cast");
			context.waitTicks(48);
			check(ask(server, p -> (double) foe(p).distanceTo(p)) > 3.8, "basalt crown keeps enemies out");
			context.waitTicks(28);
			check(ask(server, p -> p.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(30), e -> e != p && e.isAlive() && e.getHealth() >= e.getMaxHealth()).isEmpty()), "basalt crown shrapnel damage");

			// Same technique, same target, with and without doubles.
			ready(server, 1200);
			summon(server, 9, true);
			before = foeHealth(server);
			cast(server, "crescent_gale");
			context.waitTicks(55);
			float alone = before - foeHealth(server);
			ready(server, 1200);
			check(cast(server, "ink_doubles") == Result.CAST, "ink doubles cast");
			context.waitTicks(20);
			before = foeHealth(server);
			cast(server, "crescent_gale");
			context.waitTicks(16);
			context.takeScreenshot("ink_doubles_repeat");
			context.waitTicks(45);
			float together = before - foeHealth(server);
			System.out.println("[HM-TEST] crescent gale alone " + alone + ", with doubles " + together);
			check(alone > 0 && together > alone * 1.4F, "ink doubles add damage");
			server.runCommand("kill @e[type=husk]");
			server.runCommand("kill @e[type=ravager]");
			context.waitTicks(150);

			server.runCommand("tp @a 0.5 -60 0.5 0 2");
			capture(context, "basalt_crown", 30, 66);
			capture(context, "ink_doubles", 40);
			capture(context, "coilwave", 7, 16);
			context.waitTicks(140);
			capture(context, "finisher", 5);
			capture(context, "afterimage", 5);
			capture(context, "guard_break", 4);
		}
	}

	private static void capture(ClientGameTestContext context, String effect, int... ticks) {
		check(context.computeOnClient(client -> FxPreviewCommand.play(effect)) == 1, "effect plays: " + effect);
		int now = 0;
		for (int tick : ticks) {
			context.waitTicks(tick - now);
			now = tick;
			context.takeScreenshot(effect + "_" + tick);
		}
		context.waitTicks(30);
	}

	private static void summon(TestServerContext server, int distance, boolean still) {
		server.runCommand("kill @e[type=husk]");
		server.runCommand("kill @e[type=ravager]");
		server.runCommand("summon " + (still ? "ravager" : "husk") + " 0.5 -60 " + (distance + 0.5) + (still ? " {NoAI:1b}" : ""));
	}
}
