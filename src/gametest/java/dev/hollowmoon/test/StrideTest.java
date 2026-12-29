package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.client.input.Footwork;
import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.entity.SwapLog;
import dev.hollowmoon.movement.Stride;
import dev.hollowmoon.progression.Rank;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/** Water walking, wall running, tree leaping and the log swap, all driven by real key presses. */
public final class StrideTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty normal");
			server.runCommand("time set 18000");
			server.runCommand("gamerule natural_health_regeneration false");
			server.runCommand("gamemode survival @a");
			server.runCommand("tp @a 0.5 -60 0.5 0 0");
			context.waitTicks(20);
			context.runOnClient(client -> client.gui.hud.getChat().clearMessages(false));
			String part = System.getenv("HM_SEED");
			if (runs(part, "water")) {
				water(context, server);
			}
			if (runs(part, "walls")) {
				walls(context, server);
			}
			if (runs(part, "leap")) {
				leap(context, server);
			}
			if (runs(part, "swap")) {
				swap(context, server);
			}
		}
	}

	private static boolean runs(String part, String name) {
		return part == null || part.isBlank() || part.equals(name);
	}

	private static float chakra(TestServerContext server) {
		return ask(server, p -> ShinobiData.of(p).chakra());
	}

	private static Vec3 at(ClientGameTestContext context) {
		return context.computeOnClient(c -> c.player.position());
	}

	private static void water(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("fill -8 -63 4 8 -61 40 water");
		ready(server, 0);
		context.waitTicks(10);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(60);
		check(at(context).z > 10 && at(context).y > -60.3 && !context.computeOnClient(c -> c.player.isInWater()), "walks out onto water: " + at(context));
		float before = chakra(server);
		context.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(30);
		context.takeScreenshot("water_walk");
		context.runOnClient(c -> c.options.setCameraType(CameraType.FIRST_PERSON));
		context.getInput().releaseKey(options -> options.keyUp);
		check(chakra(server) < before, "standing on water costs chakra");
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(25);
		check(context.computeOnClient(c -> c.player.isInWater()), "sneaking sinks");
		context.getInput().releaseKey(options -> options.keyShift);
		server.runCommand("tp @a 0.5 -59.5 20.5 0 0");
		for (int i = 0; i < 16; i++) {
			// Held at nothing, or it recovers enough to stand before the fall is over.
			server.runOnServer(s -> ShinobiData.of(player(s)).withChakra(0).save(player(s)));
			context.waitTick();
		}
		check(context.computeOnClient(c -> c.player.isInWater()), "water does not hold anyone without chakra");
		server.runCommand("fill -8 -63 4 8 -61 40 stone");
	}

	private static void walls(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("fill -3 -60 4 3 -49 6 stone");
		server.runCommand("tp @a 0.5 -60 2.5 0 0");
		ready(server, 0);
		context.waitTicks(10);
		context.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(16);
		check(context.computeOnClient(c -> Footwork.mode()) == Stride.CLIMB && ask(server, Stride::onWall), "forward and jump run up a wall");
		context.takeScreenshot("wall_climb");
		context.waitTicks(34);
		context.getInput().releaseKey(options -> options.keyJump);
		context.getInput().releaseKey(options -> options.keyUp);
		context.waitTicks(10);
		check(at(context).y > -48.5, "reaches the top of a twelve block wall: " + at(context));
		check(chakra(server) < 95, "walls cost chakra");

		server.runCommand("fill -3 -60 4 3 -49 6 air");
		server.runCommand("fill 2 -60 0 2 -48 45 stone");
		server.runCommand("tp @a 1.65 -60 1.5 0 0");
		ready(server, 0);
		context.waitTicks(10);
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keySprint);
		context.waitTicks(8);
		context.getInput().holdKeyFor(options -> options.keyJump, 2);
		context.waitTicks(12);
		check(context.computeOnClient(c -> Footwork.mode()) == Stride.RUN && ask(server, Stride::onWall), "sprinting beside a wall runs along it");
		context.takeScreenshot("wall_run");
		double from = at(context).z;
		context.waitTicks(12);
		check(at(context).z - from > 4 && at(context).y > -59, "stays up and moves along: " + at(context));
		context.getInput().holdKeyFor(options -> options.keyJump, 2);
		context.waitTicks(6);
		check(at(context).x < 0.4, "jumping kicks off the wall: " + at(context));
		context.getInput().releaseKey(options -> options.keyUp);
		context.getInput().releaseKey(options -> options.keySprint);
		context.waitTicks(30);
		check(!ask(server, Stride::onWall) && ask(server, p -> p.getHealth()) == 20, "lands unhurt");
		context.runOnClient(c -> c.options.setCameraType(CameraType.FIRST_PERSON));
		server.runCommand("fill 2 -60 0 2 -48 45 air");
	}

	private static void leap(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("fill -2 -60 0 2 -51 8 oak_leaves[persistent=true]");
		server.runCommand("tp @a 0.5 -50 1.5 0 0");
		ready(server, 0);
		context.waitTicks(10);
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keySprint);
		context.waitTicks(10);
		double from = at(context).z;
		float before = chakra(server);
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(3);
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(5);
		context.takeScreenshot("tree_leap");
		check(chakra(server) < before - 0.5F, "a leap costs chakra");
		context.waitTicks(8);
		check(at(context).z - from > 8, "a leap from leaves goes far: " + (at(context).z - from));
		context.getInput().releaseKey(options -> options.keyUp);
		context.getInput().releaseKey(options -> options.keySprint);
		context.waitTicks(50);
		check(at(context).y < -59 && ask(server, p -> p.getHealth()) == 20, "a leap ends softly");
		server.runCommand("fill -2 -60 0 2 -51 8 air");
	}

	private static void swap(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("tp @a 0.5 -60 0.5 0 0");
		server.runCommand("summon husk 0.5 -60 3.5 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
		ready(server, Rank.LANTERN.xpNeeded);
		context.waitTicks(5);
		context.getInput().pressKey(ShinobiInput.SWAP);
		context.waitTicks(4);
		Vec3 before = at(context);
		check(!hit(server) && ask(server, p -> p.getHealth()) == 20, "the log takes the hit");
		context.waitTicks(4);
		context.takeScreenshot("log_swap");
		check(at(context).distanceTo(before) > 2 && ask(server, p -> p.hasEffect(MobEffects.STRENGTH)), "you are somewhere else, and ready to strike");
		check(ask(server, p -> p.level().getEntitiesOfClass(SwapLog.class, p.getBoundingBox().inflate(20)).size()) == 1, "a log is left behind");
		check(hit(server), "it works once");
		context.waitTicks(170);
		check(ask(server, p -> p.level().getEntitiesOfClass(SwapLog.class, p.getBoundingBox().inflate(20)).isEmpty()), "the log rots away");
		ready(server, Rank.LANTERN.xpNeeded);
		context.getInput().pressKey(ShinobiInput.SWAP);
		context.waitTicks(3);
		float spent = chakra(server);
		context.waitTicks(32);
		check(chakra(server) > spent + 9, "an unused swap gives back half");
	}

	private static boolean hit(TestServerContext server) {
		return ask(server, p -> {
			p.damageCooldownTime = 0;
			return p.hurtServer(p.level(), p.level().damageSources().mobAttack(TestKit.foe(p)), 5);
		});
	}
}
