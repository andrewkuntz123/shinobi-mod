package dev.hollowmoon.test;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.client.ui.DialogueScreen;
import dev.hollowmoon.entity.GlassStag;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.entity.Role;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

/** Residents, dialogue, services, rogues and the first boss. */
public final class PeopleTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty normal");
			server.runCommand("time set 1000");
			server.runCommand("gamemode creative @a");
			server.runCommand("tp @a 0.5 -60 0.5 0 8");
			server.runOnServer(s -> {
				for (Role role : Role.values()) {
					Resident resident = ModEntities.RESIDENT.create(s.overworld(), EntitySpawnReason.STRUCTURE);
					resident.setRole(role);
					resident.setNoAi(true);
					resident.snapTo(-5.5 + role.ordinal() * 1.5, -60, 6.5, 180, 0);
					resident.setYHeadRot(180);
					resident.setYBodyRot(180);
					s.overworld().addFreshEntity(resident);
				}
			});
			context.waitTicks(30);
			context.takeScreenshot("residents");

			server.runCommand("gamemode survival @a");
			server.runOnServer(s -> player(s).setHealth(4));
			check(server.computeOnServer(s -> Resident.serve(player(s), "HEAL")), "mender serves nearby");
			check(server.computeOnServer(s -> player(s).getHealth()) >= 20, "mender heals");
			server.runCommand("tp @a 60 -60 0");
			check(!server.computeOnServer(s -> Resident.serve(player(s), "HEAL")), "no healing from far away");
			context.setScreen(() -> new DialogueScreen(Role.ISHE, 0));
			context.waitTicks(50);
			context.takeScreenshot("dialogue");
			context.setScreen(() -> null);

			server.runCommand("time set 18000");
			server.runCommand("tp @a 60.5 -60 0.5 0 0");
			server.runOnServer(s -> player(s).setHealth(20));
			server.runCommand("summon hollowmoon:ashen_rogue 60.5 -60 6.5 {Rotation:[180f,0f]}");
			context.waitTicks(12);
			context.takeScreenshot("ashen_rogue");
			context.waitTicks(90);
			check(server.computeOnServer(s -> player(s).getHealth()) < 20 || server.computeOnServer(s -> !player(s).isAlive()), "rogue attacks the player");

			server.runCommand("kill @e[type=hollowmoon:ashen_rogue]");
			server.runCommand("gamemode creative @a");
			server.runCommand("tp @a 60.5 -60 0.5 0 -8");
			server.runCommand("summon hollowmoon:glass_stag 60.5 -60 9.5 {NoAI:1b,Rotation:[150f,0f]}");
			context.waitTicks(15);
			context.takeScreenshot("glass_stag");
			server.runCommand("data merge entity @e[type=hollowmoon:glass_stag,limit=1] {NoAI:0b}");
			server.runCommand("gamemode survival @a");
			server.runCommand("effect give @a resistance 30 3 true");
			server.runCommand("effect give @a regeneration 30 4 true");
			context.waitTicks(100);
			context.takeScreenshot("glass_stag_fight");
			int before = server.computeOnServer(s -> ShinobiData.of(player(s)).xp());
			server.runOnServer(s -> s.overworld().getEntitiesOfClass(GlassStag.class, player(s).getBoundingBox().inflate(60))
				.forEach(stag -> stag.hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player(s)), 5000)));
			context.waitTicks(5);
			check(server.computeOnServer(s -> ShinobiData.of(player(s)).xp()) >= before + 300, "stag pays renown");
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
