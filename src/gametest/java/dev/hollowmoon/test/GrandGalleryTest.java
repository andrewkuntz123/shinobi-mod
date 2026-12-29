package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.client.fx.FxPreviewCommand;
import dev.hollowmoon.jutsu.JutsuCaster;
import dev.hollowmoon.jutsu.JutsuCaster.Result;
import dev.hollowmoon.progression.Rank;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** The large techniques: each must hurt what it hits, and each is photographed beat by beat. */
public final class GrandGalleryTest implements FabricClientGameTest {
	private static final Map<String, int[]> BEATS = new LinkedHashMap<>();

	static {
		BEATS.put("heaven_pinwheel", new int[] {10, 24, 40});
		BEATS.put("sunken_cathedral", new int[] {14, 34, 48, 62, 74});
		BEATS.put("stone_sundial", new int[] {18, 40, 58, 72});
		BEATS.put("stitched_sky", new int[] {14, 34, 56, 68, 76});
		BEATS.put("kiln_sun", new int[] {20, 48, 64, 71, 84});
		BEATS.put("talon_fall", new int[] {6, 10, 16});
		BEATS.put("thousand_feathers", new int[] {10, 22});
		BEATS.put("hush", new int[] {20, 40, 52});
		BEATS.put("owl_wake", new int[] {12, 19, 28});
		BEATS.put("owl_rest", new int[] {10});
		BEATS.put("leap", new int[] {5});
		BEATS.put("swap", new int[] {4});
		BEATS.put("mist_step", new int[] {10});
		BEATS.put("needle_fan", new int[] {4});
		BEATS.put("iron_wave", new int[] {14});
		BEATS.put("kiln_breath", new int[] {12});
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		String part = System.getenv("HM_SEED");
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("time set 18000");
			server.runCommand("gamemode creative @a");
			server.runCommand("tp @a 0.5 -60 0.5 0 -10");
			context.waitTicks(20);
			context.runOnClient(client -> client.gui.hud.getChat().clearMessages(false));
			context.getInput().pressKey(options -> options.keyToggleGui);
			int index = 0;
			for (Map.Entry<String, int[]> each : BEATS.entrySet()) {
				String effect = each.getKey();
				boolean grand = index++ < 5;
				boolean mine = part == null || part.isBlank() || part.equals(effect) || part.equals("small") && !grand;
				if (!mine) {
					continue;
				}
				check(context.computeOnClient(c -> FxPreviewCommand.play(effect)) == 1, "effect plays: " + effect);
				int now = 0;
				for (int tick : each.getValue()) {
					context.waitTicks(tick - now);
					now = tick;
					context.takeScreenshot(effect + "_" + tick);
				}
				context.waitTicks(130 - now);
				if (grand) {
					damage(context, server, effect);
				}
			}
		}
	}

	private static void damage(ClientGameTestContext context, TestServerContext server, String id) {
		server.runCommand("difficulty normal");
		server.runCommand("gamemode survival @a");
		server.runCommand("tp @a 0.5 -60 0.5 0 3");
		server.runCommand("summon husk 0.5 -60 11.5 {NoAI:1b,Silent:1b,Rotation:[180f,0f],attributes:[{id:\"max_health\",base:500}],Health:500f}");
		context.waitTicks(5);
		ready(server, Rank.LANTERN.xpNeeded);
		check(cast(server, id) == Result.RANK_TOO_LOW, id + " needs rank");
		ready(server, Rank.SHADE.xpNeeded);
		server.runOnServer(s -> JutsuCaster.clearCooldowns(player(s)));
		check(cast(server, id) == Result.CAST, "cast " + id);
		context.waitTicks(110);
		float dealt = 500 - foeHealth(server);
		check(dealt > 20, id + " hurts: " + dealt);
		check(ask(server, p -> p.getHealth()) == 20, id + " spares its caster");
		server.runCommand("kill @e[type=husk]");
		server.runCommand("gamemode creative @a");
		server.runCommand("tp @a 0.5 -60 0.5 0 -10");
		context.waitTicks(30);
	}
}
