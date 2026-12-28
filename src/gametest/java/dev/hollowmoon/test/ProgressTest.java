package dev.hollowmoon.test;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Bloodline;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.client.fx.FxFactory;
import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.client.ui.ScrollScreen;
import dev.hollowmoon.jutsu.JutsuCaster;
import dev.hollowmoon.jutsu.JutsuCaster.Result;
import dev.hollowmoon.mission.MissionLog;
import dev.hollowmoon.progression.Progression;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/** Clans, bloodline powers, missions and the scroll menu. */
public final class ProgressTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("time set 18000");
			server.runCommand("gamemode creative @a");
			server.runCommand("tp @a 0.5 -60 0.5 0 4");
			context.waitTicks(20);
			context.getInput().pressKey(ShinobiInput.SCROLL);
			context.waitForScreen(ScrollScreen.class);
			context.waitTicks(2);
			context.takeScreenshot("scroll_choose_clan");

			check(server.computeOnServer(s -> JutsuCaster.awaken(player(s))) == Result.UNABLE, "no bloodline without a clan");
			check(server.computeOnServer(s -> Bloodline.join(player(s), "KUROGANE")), "join a clan");
			check(!server.computeOnServer(s -> Bloodline.join(player(s), "ASAGIRI")), "clan choice is permanent");
			check(server.computeOnServer(s -> JutsuCaster.awaken(player(s))) == Result.CAST, "awaken bloodline");
			check(server.computeOnServer(s -> player(s).hasEffect(MobEffects.RESISTANCE)), "ironblood hardens skin");

			check(!server.computeOnServer(s -> MissionLog.accept(player(s), "falling_sky")), "mission rank lock");
			check(server.computeOnServer(s -> MissionLog.accept(player(s), "lamplighter")), "accept mission");
			check(!server.computeOnServer(s -> MissionLog.accept(player(s), "first_forms")), "one mission at a time");
			kill(server, context, 2);
			check(server.computeOnServer(s -> MissionLog.of(player(s)).progress()) == 2, "kills count toward mission");
			server.runOnServer(s -> Progression.award(player(s), 460));
			show(context, ScrollScreen.Tab.MISSIONS, "scroll_missions");
			show(context, ScrollScreen.Tab.TECHNIQUES, "scroll_techniques");
			show(context, ScrollScreen.Tab.PATH, "scroll_path");
			int before = server.computeOnServer(s -> ShinobiData.of(player(s)).xp());
			kill(server, context, 2);
			check(server.computeOnServer(s -> MissionLog.of(player(s)).completed()) == 1, "mission completes");
			check(server.computeOnServer(s -> ShinobiData.of(player(s)).xp()) >= before + 40, "mission pays renown");
			check(context.computeOnClient(c -> ShinobiData.of(c.player).clan()) == Clan.KUROGANE, "clan synced to client");

			context.setScreen(() -> null);
			for (String clan : new String[] {"asagiri", "kurogane", "hoshikawa", "yorukaze"}) {
				context.runOnClient(c -> {
					Vec3 at = c.player.position().add(0, 0, 7);
					FxFactory.play("bloodline_" + clan, at, at.add(5, 5, 4), 42);
				});
				context.waitTicks(12);
				context.takeScreenshot("bloodline_" + clan);
				context.waitTicks(38);
			}
		}
	}

	private static void show(ClientGameTestContext context, ScrollScreen.Tab tab, String name) {
		context.setScreen(() -> new ScrollScreen(tab));
		context.waitTicks(3);
		context.takeScreenshot(name);
	}

	private static void kill(TestServerContext server, ClientGameTestContext context, int count) {
		for (int i = 0; i < count; i++) {
			server.runCommand("summon husk 0.5 -60 6 {NoAI:1b,Tags:[\"mark\"]}");
			server.runCommand("execute as @p run damage @e[tag=mark,limit=1] 100 minecraft:player_attack by @s");
			context.waitTicks(3);
			server.runCommand("tag @e[tag=mark] remove mark");
		}
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(boolean passed, String what) {
		if (!passed) {
			throw new AssertionError("Failed: " + what);
		}
		System.out.println("[HM-TEST] passed: " + what);
	}
}
