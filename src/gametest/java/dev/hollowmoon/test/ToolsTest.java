package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.client.config.VisualConfig;
import dev.hollowmoon.client.fx.FxPreviewCommand;
import dev.hollowmoon.client.ui.ScrollScreen;
import dev.hollowmoon.item.ModItems;
import dev.hollowmoon.mission.MissionLog;
import java.nio.file.Files;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffects;

/** Recipes, thrown tools, the blade, loot, and the menu used with a real mouse. */
public final class ToolsTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty normal");
			server.runCommand("time set 18000");
			server.runCommand("gamemode survival @a");
			server.runCommand("tp @a 0.5 -60 0.5 0 0");
			context.waitTicks(10);

			for (String recipe : List.of("moon_sliver", "ink_bomb", "crescent_blade", "pangolin_contract", "moth_contract", "sealing_tag")) {
				check(server.computeOnServer(s -> s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, HollowMoon.id(recipe))).isPresent()), "recipe loads: " + recipe);
			}

			// Menu, clicked at real screen positions.
			context.setScreen(() -> new ScrollScreen(ScrollScreen.Tab.PATH));
			context.waitTicks(3);
			click(context, 60, 34 + 14 + 61 + 19 + 8);
			context.waitTicks(5);
			check(ask(server, p -> ShinobiData.of(p).clan()) == Clan.KUROGANE, "clicking a clan joins it");
			check(ask(server, p -> p.getInventory().countItem(ModItems.MOON_SLIVER)) == 24, "joining gives the starter kit");
			context.setScreen(() -> new ScrollScreen(ScrollScreen.Tab.MISSIONS));
			context.waitTicks(3);
			click(context, 60, 34 + 9);
			context.waitTicks(5);
			check(ask(server, p -> MissionLog.of(p).active()).equals("lamplighter"), "clicking a mission accepts it");
			context.setScreen(() -> new ScrollScreen(ScrollScreen.Tab.SETTINGS));
			context.waitTicks(3);
			click(context, 12 + 66 + 30, 34 + 9);
			context.waitTicks(3);
			context.takeScreenshot("settings");
			check(context.computeOnClient(c -> VisualConfig.get().effectDistance) == 64, "performance preset applies");
			click(context, 12 + 232 + 9, 34 + 28 + 10);
			context.waitTicks(3);
			check(context.computeOnClient(c -> VisualConfig.get().screenShake) == 0.75, "plus button raises screen shake");
			check(settingsFile().contains("\"effectDistance\": 64"), "settings are written to disk");
			context.runOnClient(c -> VisualConfig.load());
			check(context.computeOnClient(c -> VisualConfig.get().effectDistance) == 64, "settings survive a reload");
			click(context, 12 + 66 + 76 + 30, 34 + 9);
			context.waitTicks(3);
			context.setScreen(() -> null);

			server.runCommand("summon husk 0.5 -60 6.5 {NoAI:1b}");
			context.waitTicks(5);
			float before = foeHealth(server);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			context.waitTicks(12);
			check(ask(server, p -> p.getInventory().countItem(ModItems.MOON_SLIVER)) == 23, "throwing uses one sliver");
			check(foeHealth(server) < before - 3, "moon sliver damage");
			server.runCommand("clear @a");
			server.runCommand("give @a hollowmoon:ink_bomb 2");
			server.runCommand("tp @a 0.5 -60 0.5 0 25");
			context.waitTicks(5);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			context.waitTicks(14);
			check(ask(server, p -> p.hasEffect(MobEffects.INVISIBILITY)), "ink bomb hides the thrower");
			check(ask(server, p -> foe(p).hasEffect(MobEffects.BLINDNESS)), "ink bomb blinds enemies");
			context.takeScreenshot("ink_bomb");

			server.runCommand("kill @e[type=husk]");
			server.runCommand("clear @a");
			server.runCommand("give @a hollowmoon:crescent_blade");
			server.runCommand("tp @a 0.5 -60 0.5 0 0");
			server.runCommand("summon ravager 0.5 -60 3.5 {NoAI:1b}");
			context.waitTicks(20);
			context.takeScreenshot("crescent_blade");
			float[] dealt = new float[4];
			for (int i = 0; i < 4; i++) {
				float from = foeHealth(server);
				server.runOnServer(s -> player(s).attack(foe(player(s))));
				context.waitTicks(14);
				dealt[i] = from - foeHealth(server);
			}
			System.out.println("[HM-TEST] crescent blade combo " + java.util.Arrays.toString(dealt));
			check(dealt[0] > 6 && dealt[3] > dealt[0] + 6, "blade finisher releases a gale");

			server.runCommand("kill @e[type=ravager]");
			server.runCommand("clear @a");
			server.runCommand("summon hollowmoon:glass_stag 0.5 -60 5.5 {NoAI:1b}");
			context.waitTicks(3);
			server.runOnServer(s -> foe(player(s)).hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player(s)), 9000));
			context.waitTicks(30);
			server.runCommand("execute as @a at @s run tp @e[type=item] @s");
			context.waitTicks(45);
			check(ask(server, p -> p.getInventory().countItem(ModItems.MOONSTEEL)) >= 2, "glass stag drops moonsteel");

			server.runCommand("kill @e[type=!player]");
			server.runCommand("tp @a 0.5 -60 0.5 0 -8");
			context.waitTicks(20);
			for (String effect : List.of("eclipse", "toll", "undertow", "ink_cloud")) {
				check(context.computeOnClient(c -> FxPreviewCommand.play(effect)) == 1, "effect plays: " + effect);
				context.waitTicks(effect.equals("eclipse") ? 48 : 26);
				context.takeScreenshot(effect);
				if (effect.equals("eclipse")) {
					context.waitTicks(17);
					context.takeScreenshot("eclipse_fall");
				}
				context.waitTicks(40);
			}
		}
	}

	private static String settingsFile() {
		try {
			return Files.readString(FabricLoader.getInstance().getConfigDir().resolve("hollowmoon-visuals.json"));
		} catch (java.io.IOException e) {
			throw new AssertionError("Failed: settings file is missing", e);
		}
	}

	/** Clicks a point measured from the scroll's top-left corner. */
	private static void click(ClientGameTestContext context, int x, int y) {
		double[] at = context.computeOnClient(client -> {
			double scale = client.getWindow().getGuiScale();
			return new double[] {((client.gui.screen().width - ScrollScreen.W) / 2 + x) * scale, ((client.gui.screen().height - ScrollScreen.H) / 2 + y) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
	}
}
