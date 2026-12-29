package dev.hollowmoon.test;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.jutsu.JutsuCaster;
import dev.hollowmoon.jutsu.JutsuCaster.Result;
import dev.hollowmoon.progression.Progression;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

/** Proves the server rules: damage, cost, cooldown, rank locks, key input and ranking up. */
public final class CombatTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("time set 18000");
			server.runCommand("gamemode creative @a");
			server.runCommand("tp @a 0.5 -60 0.5 0 4");
			context.waitTicks(20);

			check(cast(server, "moonfall") == Result.RANK_TOO_LOW, "rank lock");
			spawn(server, 8);
			float before = health(server);
			context.getInput().pressKey(ShinobiInput.CAST);
			context.waitTicks(3);
			check(server.computeOnServer(s -> ShinobiData.of(player(s)).chakra()) < 95, "key press spent chakra");
			check(cast(server, "crescent_gale") == Result.COOLING_DOWN, "cooldown refused");
			context.waitTicks(9);
			context.takeScreenshot("combat_crescent_gale");
			context.waitTicks(24);
			check(health(server) < before, "crescent gale damage");

			spawn(server, 10);
			before = health(server);
			check(cast(server, "thornbolt") == Result.CAST, "thornbolt cast");
			context.waitTicks(14);
			check(health(server) < before, "thornbolt damage");

			double startZ = context.computeOnClient(c -> c.player.getZ());
			context.getInput().pressKey(ShinobiInput.DASH);
			context.waitTicks(12);
			check(context.computeOnClient(c -> c.player.getZ()) - startZ > 2, "dash moves the player");
			server.runCommand("tp @a 0.5 -60 0.5 0 4");
			context.waitTicks(5);

			server.runOnServer(s -> Progression.award(player(s), 1200));
			spawn(server, 12);
			before = health(server);
			check(cast(server, "moonfall") == Result.CAST, "moonfall cast after ranking up");
			context.waitTicks(73);
			context.takeScreenshot("combat_moonfall");
			check(health(server) < before, "moonfall damage");
			server.runOnServer(s -> ShinobiData.of(player(s)).withChakra(20).save(player(s)));
			check(cast(server, "lantern_colossus") == Result.NO_CHAKRA, "chakra shortage refused");
			check(server.computeOnServer(s -> ShinobiData.of(player(s)).chakra()) >= 20, "refused cast costs nothing");
			server.runOnServer(s -> ShinobiData.of(player(s)).withChakra(235).save(player(s)));
			spawn(server, 6);
			before = health(server);
			check(cast(server, "lantern_colossus") == Result.CAST, "colossus cast at full chakra");
			context.waitTicks(64);
			check(health(server) < before, "colossus slam damage");
			check(context.computeOnClient(c -> ShinobiData.of(c.player).xp()) >= 1200, "progress synced to client");
		}
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static Result cast(TestServerContext server, String id) {
		return server.computeOnServer(s -> JutsuCaster.tryCast(player(s), id));
	}

	private static void spawn(TestServerContext server, int distance) {
		server.runCommand("kill @e[type=husk]");
		for (int x = -1; x <= 1; x++) {
			server.runCommand("summon husk " + (x * 2 + 0.5) + " -60 " + distance + " {NoAI:1b}");
		}
	}

	private static float health(TestServerContext server) {
		return server.computeOnServer(s -> {
			List<LivingEntity> foes = player(s).level().getEntitiesOfClass(LivingEntity.class,
				player(s).getBoundingBox().inflate(40), e -> e instanceof Enemy && e.isAlive());
			return (float) foes.stream().mapToDouble(LivingEntity::getHealth).sum();
		});
	}

	private static void check(boolean passed, String what) {
		if (!passed) {
			throw new AssertionError("Failed: " + what);
		}
		System.out.println("[HM-TEST] passed: " + what);
	}
}
