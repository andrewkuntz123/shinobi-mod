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

/** The night of the attack: seen through once, played again as a memory, skipped, and walked out on. Parts: scene, memory, leave. */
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
	}

	private static TestSingleplayerContext open(ClientGameTestContext context) {
		TestSingleplayerContext world = context.worldBuilder().create();
		world.getServer().runCommand("gamemode survival @a");
		world.getServer().runCommand("tp @a 0.5 -60 120.5 0 0");
		return world;
	}

	private static void scene(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> {
			WorldSetup.place(s.overworld(), CENTER);
			WorldSetup.setStage(s.overworld(), Chapter.BEFORE);
		});
		server.waitFor(s -> Attack.running(), 1200);
		context.waitTicks(3);
		check(context.computeOnClient(c -> c.gui.screen() instanceof CutsceneScreen && Theater.waiting()), "a new village starts the scene by itself, behind a black screen");
		context.takeScreenshot("scene_waiting");
		server.waitFor(s -> Attack.tickNow() >= 0, 700);
		int last = 0;
		for (int tick : new int[] {40, 100, 136, 170, 199, 214, 240, 262, 290, 312, 321, 334, 358, 366, 398, 416, 452, 470, 480, 490, 500, 520, 552, 580, 602, 613, 628, 680, 760, 812}) {
			context.waitTicks(Math.max(1, tick - last - 1));
			context.waitFor(c -> !Theater.playing() || Theater.time(0) >= tick);
			int now = context.computeOnClient(c -> (int) Theater.time(0));
			context.takeScreenshot("scene_" + String.format("%03d", tick));
			last = context.computeOnClient(c -> (int) Theater.time(0));
			if (Math.abs(now - tick) > 6) {
				System.out.println("[HM-TEST] picture " + tick + " taken at " + now);
			}
		}
		server.waitFor(s -> !Attack.running(), 200);
		context.waitTicks(10);
		check(context.computeOnClient(c -> c.gui.screen() == null && !Theater.playing()), "the screen closes when it is over");
		check(server.computeOnServer(s -> WorldSetup.stage(s.overworld())) == 0, "the village in the world really fell");
		check(ask(server, p -> p.gameMode.isSurvival() && p.position().distanceTo(new net.minecraft.world.phys.Vec3(0.5, -39, 61.5)) < 6), "the player wakes at the gate, in survival: " + ask(server, p -> p.position().toString()));
		check(ask(server, p -> p.getHealth() == p.getMaxHealth()), "and unhurt");
		check(server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Hollowmaw.class, new AABB(CENTER).inflate(200)).isEmpty()), "the beast is gone");
		context.takeScreenshot("scene_after");
	}

	/** Seen again, it changes nothing. */
	private static void memory(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> WorldSetup.place(s.overworld(), CENTER));
		server.waitFor(s -> BuildQueue.isIdle(), 1200);
		server.runCommand("gamemode creative @a");
		server.runCommand("time set 5000");
		server.runOnServer(s -> player(s).connection.teleport(20.5, -40, 90.5, 30, 10));
		context.waitTicks(20);
		java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> before = server.computeOnServer(s -> blocks(s.overworld()));
		server.runCommand("tsukikage attack");
		server.waitFor(s -> Attack.tickNow() >= Script.SWEEPS + 10, 1200);
		java.util.List<String> changed = server.computeOnServer(s -> before.entrySet().stream().filter(entry -> s.overworld().getBlockState(entry.getKey()).getBlock() != entry.getValue().getBlock() && !entry.getValue().is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) && !entry.getValue().is(net.minecraft.world.level.block.Blocks.DIRT))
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
		check(ask(server, p -> p.gameMode.isCreative() && Math.abs(p.getX() - 20.5) < 1 && Math.abs(p.getZ() - 90.5) < 1), "the viewer is back where they stood, in creative");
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
			server.waitFor(s -> Attack.tickNow() >= Script.CLAWS - 60, 1200);
		}
		try (TestSingleplayerContext world = save.open()) {
			TestServerContext server = world.getServer();
			context.waitTicks(40);
			server.waitFor(s -> BuildQueue.isIdle(), 1200);
			check(ask(server, p -> p.gameMode.isSurvival()), "quitting in the middle leaves nobody a spectator");
			check(server.computeOnServer(s -> WorldSetup.stage(s.overworld())) == 0 && !server.computeOnServer(s -> Attack.running()), "and the village has fallen all the same");
			check(server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Hollowmaw.class, new AABB(CENTER).inflate(200)).isEmpty()), "no beast is left in the save");
			context.takeScreenshot("scene_reopened");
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
