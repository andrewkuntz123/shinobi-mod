package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.entity.Hollowmaw;
import dev.hollowmoon.entity.ModEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.EntitySpawnReason;

/** Portraits of Hollowmaw in daylight and at dusk, one for each thing its body can do. */
public final class MawTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamemode spectator @a");
			server.runCommand("time set 6000");
			server.runOnServer(s -> {
				Hollowmaw maw = ModEntities.HOLLOWMAW.create(s.overworld(), EntitySpawnReason.COMMAND);
				maw.snapTo(0, -60, 0, 0, 0);
				maw.act(Hollowmaw.Act.STAND);
				s.overworld().addFreshEntity(maw);
			});
			shot(context, server, "maw_day", "22 -42 34 147 6");
			shot(context, server, "maw_face", "7 -38 26 165 -2");
			shot(context, server, "maw_side", "46 -44 4 95 4");
			server.runCommand("time set 13350");
			for (Hollowmaw.Act act : Hollowmaw.Act.values()) {
				server.runOnServer(s -> s.overworld().getEntitiesOfClass(Hollowmaw.class, player(s).getBoundingBox().inflate(120)).forEach(maw -> maw.act(act)));
				server.runCommand("tp @a 26 -46 34 143 2");
				context.waitTicks(act == Hollowmaw.Act.STAND ? 30 : 16);
				context.takeScreenshot("maw_" + act.name().toLowerCase(java.util.Locale.ROOT));
			}
			check(server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Hollowmaw.class, player(s).getBoundingBox().inflate(120)).size()) == 1, "the beast stands where it was put");
		}
	}

	private static void shot(ClientGameTestContext context, TestServerContext server, String name, String where) {
		server.runCommand("tp @a " + where);
		context.waitTicks(30);
		context.takeScreenshot(name);
	}
}
