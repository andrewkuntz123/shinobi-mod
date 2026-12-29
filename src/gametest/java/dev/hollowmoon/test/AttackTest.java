package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hollowmoon.client.story.Theater;
import dev.hollowmoon.client.ui.CutsceneScreen;
import dev.hollowmoon.entity.Hollowmaw;
import dev.hollowmoon.story.Attack;
import dev.hollowmoon.story.Script;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.WorldSetup;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/** The night of the attack: seen through once, played again as a memory, skipped, and walked out on. Parts: scene, memory, leave, early, near. */
public final class AttackTest implements FabricClientGameTest {
	private static final BlockPos CENTER = new BlockPos(0, -48, 0);

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(client -> client.options.renderDistance().set(12));
		if (runs("scene")) {
			try (TestSingleplayerContext world = open(context)) {
				scene(context, world.getServer());
			}
		}
		if (runs("memory")) {
			try (TestSingleplayerContext world = open(context)) {
				memory(context, world.getServer());
			}
		}
		if (runs("leave")) {
			leave(context);
		}
		if (runs("early")) {
			early(context);
		}
		if (runs("near")) {
			near(context);
		}
	}

	private static TestSingleplayerContext open(ClientGameTestContext context) {
		TestSingleplayerContext world = context.worldBuilder().create();
		world.getServer().runCommand("gamemode survival @a");
		world.getServer().runCommand("tp @a 0.5 -60 230.5 0 0");
		return world;
	}

	private static void scene(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> {
			WorldSetup.place(s.overworld(), CENTER);
			WorldSetup.setStage(s.overworld(), Chapter.BEFORE);
		});
		server.waitFor(s -> Attack.running(), 4000);
		context.waitTicks(3);
		check(context.computeOnClient(c -> c.gui.screen() instanceof CutsceneScreen && (Theater.waiting() || Theater.building())), "a new village starts the scene by itself, behind a black screen");
		context.takeScreenshot("scene_0_building");
		context.waitFor(c -> Theater.waiting() || Theater.playing(), 4000);
		server.waitFor(s -> Attack.tickNow() >= 0, 4000);
		int last = 0;
		for (int tick : new int[] {12, 60, 90, 125, 160, 190, 212, 240, 262, 276, 284, 300, 322, 350, 384, 404, 412, 422, 436, 452, 466, 474, 486, 505, 525, 545, 560, 570, 584, 612, 632, 646, 660, 676, 700, 720, 740, 754, 768, 790, 812, 824, 838, 850, 864, 876, 890, 912, 930, 946, 962, 984, 1010, 1040, 1060, 1072, 1090, 1108, 1140, 1190, 1240, 1280, 1330, 1360}) {
			context.waitTicks(Math.max(1, tick - last - 1));
			context.waitFor(c -> !Theater.playing() || Theater.time(0) >= tick);
			int now = context.computeOnClient(c -> (int) Theater.time(0));
			context.takeScreenshot("scene_" + String.format("%04d", tick));
			last = context.computeOnClient(c -> (int) Theater.time(0));
			if (Math.abs(now - tick) > 6) {
				System.out.println("[HM-TEST] picture " + tick + " taken at " + now);
			}
		}
		server.waitFor(s -> !Attack.running(), 200);
		context.waitTicks(10);
		check(context.computeOnClient(c -> c.gui.screen() == null && !Theater.playing()), "the screen closes when it is over");
		check(server.computeOnServer(s -> WorldSetup.stage(s.overworld())) == 0, "the village in the world really fell");
		check(ask(server, p -> p.gameMode.isSurvival() && p.position().distanceTo(new net.minecraft.world.phys.Vec3(0.5, -35, 150.5)) < 6), "the player wakes at the gate, in survival: " + ask(server, p -> p.position().toString()));
		check(ask(server, p -> p.getHealth() == p.getMaxHealth()), "and unhurt");
		check(server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Hollowmaw.class, new AABB(CENTER).inflate(300)).isEmpty()), "the beast is gone");
		context.takeScreenshot("scene_after");
	}

	/** Seen again, it changes nothing. */
	private static void memory(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> WorldSetup.place(s.overworld(), CENTER));
		server.waitFor(s -> BuildQueue.isIdle(), 4000);
		server.runCommand("gamemode creative @a");
		server.runCommand("time set 5000");
		server.runOnServer(s -> player(s).connection.teleport(20.5, -40, 230.5, 30, 10));
		context.waitTicks(20);
		java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> before = server.computeOnServer(s -> blocks(s.overworld()));
		server.runCommand("tsukikage attack");
		server.waitFor(s -> Attack.tickNow() >= Script.SWEEPS + 10, 4000);
		java.util.List<String> changed = server.computeOnServer(s -> before.entrySet().stream().filter(entry -> s.overworld().getBlockState(entry.getKey()).getBlock() != entry.getValue().getBlock() && !entry.getValue().is(net.minecraft.world.level.block.Blocks.WATER) && !entry.getValue().is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) && !entry.getValue().is(net.minecraft.world.level.block.Blocks.DIRT))
			.map(entry -> entry.getKey().toShortString() + " " + entry.getValue() + " -> " + s.overworld().getBlockState(entry.getKey())).toList());
		System.out.println("[HM-TEST] changed during the replay: " + changed.size() + " " + changed.stream().limit(5).toList());
		check(changed.size() < 6, "a replay breaks nothing");
		context.getInput().pressKey(InputConstants.KEY_SPACE);
		context.waitTicks(4);
		check(server.computeOnServer(s -> Attack.running()), "one press does not skip");
		context.takeScreenshot("scene_skip");
		context.getInput().pressKey(InputConstants.KEY_SPACE);
		context.waitTicks(10);
		check(!server.computeOnServer(s -> Attack.running()) && context.computeOnClient(c -> c.gui.screen() == null), "two presses do");
		check(ask(server, p -> p.gameMode.isCreative() && Math.abs(p.getX() - 20.5) < 1 && Math.abs(p.getZ() - 230.5) < 1), "the viewer is back where they stood, in creative");
		check(server.computeOnServer(s -> WorldSetup.stage(s.overworld())) == Chapter.COMPLETE, "the village still stands");
	}

	/** Leaving in the middle of the real thing. */
	private static void leave(ClientGameTestContext context) {
		TestWorldSave save;
		try (TestSingleplayerContext world = open(context)) {
			save = world.getWorldSave();
			TestServerContext server = world.getServer();
			server.runCommand("gamemode survival @a");
			server.runOnServer(s -> {
				WorldSetup.place(s.overworld(), CENTER);
				WorldSetup.setStage(s.overworld(), Chapter.BEFORE);
			});
			server.waitFor(s -> Attack.tickNow() >= Script.CLAWS - 60, 4000);
		}
		try (TestSingleplayerContext world = save.open()) {
			TestServerContext server = world.getServer();
			context.waitTicks(40);
			server.waitFor(s -> BuildQueue.isIdle(), 4000);
			check(ask(server, p -> p.gameMode.isSurvival()), "quitting in the middle leaves nobody a spectator");
			check(server.computeOnServer(s -> WorldSetup.stage(s.overworld())) == 0 && !server.computeOnServer(s -> Attack.running()), "and the village has fallen all the same");
			check(server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Hollowmaw.class, new AABB(CENTER).inflate(300)).isEmpty()), "no beast is left in the save");
			context.takeScreenshot("scene_reopened");
		}
	}

	/** A real new world, left while the village is still being raised. */
	private static void early(ClientGameTestContext context) {
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed("4004")).create()) {
			save = world.getWorldSave();
			world.getServer().waitFor(s -> Attack.running(), 600);
			context.waitTicks(10);
			check(!world.getServer().computeOnServer(s -> BuildQueue.isIdle()) && context.computeOnClient(c -> Theater.building()), "a new world shows the black screen while the village is raised");
			context.takeScreenshot("scene_early");
		}
		long start = System.nanoTime();
		try (TestSingleplayerContext world = save.open()) {
			TestServerContext server = world.getServer();
			context.waitFor(c -> Theater.playing(), 1200);
			System.out.println("[HM-TEST] the scene plays " + (System.nanoTime() - start) / 1_000_000 + " ms after leaving");
			BlockPos center = server.computeOnServer(s -> WorldSetup.village(s.overworld()));
			check(server.computeOnServer(s -> Attack.running() && s.overworld().getBlockState(center).is(net.minecraft.world.level.block.Blocks.WATER)), "leaving at that point does not cost the player the scene");
			context.getInput().pressKey(InputConstants.KEY_SPACE);
			context.waitTicks(4);
			context.getInput().pressKey(InputConstants.KEY_SPACE);
			context.waitTicks(10);
			server.waitFor(s -> !Attack.running() && BuildQueue.isIdle(), 4000);
			context.waitTicks(60);
			check(server.computeOnServer(s -> WorldSetup.stage(s.overworld()) == 0 && !Attack.running()) && context.computeOnClient(c -> !Theater.playing()), "and the village falls after it, once");
			check(ask(server, p -> p.gameMode.isSurvival()), "with nobody left a spectator");
			check(context.computeOnClient(c -> c.options.renderDistance().get()) == 12, "the render distance is the player's own again");
			server.runCommand("gamemode spectator @a");
			server.runCommand("tp @a " + (center.getX() + 90) + " " + (center.getY() + 70) + " " + (center.getZ() + 120) + " 143 28");
			context.waitTicks(80);
			context.takeScreenshot("scene_early_reopened");
		}
	}

	/** Skipping too soon, and then the whole thing with a short view. */
	private static void near(ClientGameTestContext context) {
		context.runOnClient(client -> client.options.renderDistance().set(6));
		try (TestSingleplayerContext world = open(context)) {
			TestServerContext server = world.getServer();
			server.runOnServer(s -> {
				WorldSetup.place(s.overworld(), CENTER);
				WorldSetup.setStage(s.overworld(), Chapter.BEFORE);
			});
			context.waitFor(c -> Theater.building(), 400);
			context.waitTicks(5);
			context.getInput().pressKey(InputConstants.KEY_SPACE);
			context.waitTicks(4);
			context.getInput().pressKey(InputConstants.KEY_SPACE);
			context.waitTicks(3);
			context.takeScreenshot("near_0_skip");
			server.waitFor(s -> !Attack.running() && BuildQueue.isIdle(), 4000);
			context.waitTicks(30);
			check(server.computeOnServer(s -> WorldSetup.stage(s.overworld())) == 0 && ask(server, p -> p.gameMode.isSurvival() && p.onGround() && p.getHealth() == p.getMaxHealth()), "skipping before the village stands wakes the player in its ruins, unhurt");
			check(context.computeOnClient(c -> c.gui.screen() == null && c.options.renderDistance().get() == 6), "with their own render distance");
			server.runOnServer(s -> WorldSetup.place(s.overworld(), CENTER));
			context.waitTicks(5);
			server.waitFor(s -> BuildQueue.isIdle(), 4000);
			server.runCommand("tsukikage attack");
			context.waitFor(c -> Theater.playing(), 4000);
			check(context.computeOnClient(c -> c.options.renderDistance().get()) == 14, "a short view is lengthened for the scene");
			for (int tick : new int[] {30, 100, 230, 290, 370, 440, 530, 640, 715, 760, 838, 935, 1010, 1160, 1300}) {
				context.waitFor(c -> !Theater.playing() || Theater.time(0) >= tick);
				context.takeScreenshot("near_" + String.format("%04d", tick));
			}
			server.waitFor(s -> !Attack.running(), 400);
			context.waitTicks(10);
			check(context.computeOnClient(c -> c.options.renderDistance().get()) == 6, "and short again afterwards");
		}
	}

	private static java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> blocks(net.minecraft.server.level.ServerLevel level) {
		java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> blocks = new java.util.HashMap<>();
		for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-66, 1, -66), CENTER.offset(66, 50, 66))) {
			blocks.put(pos.immutable(), level.getBlockState(pos));
		}
		return blocks;
	}
}
