package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.client.ui.ScrollScreen;
import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.entity.RivalShinobi;
import dev.hollowmoon.entity.Role;
import dev.hollowmoon.tutorial.Lesson;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.Raid;
import dev.hollowmoon.world.Ruin;
import dev.hollowmoon.world.WorldSetup;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/** Plays the rebuilding missions the way a player would: digging, fighting, finding people, handing things over, holding a raid. Parts: road, gate, raid. */
public final class StoryTest implements FabricClientGameTest {
	private static final BlockPos CENTER = new BlockPos(0, -48, 0);

	@Override
	public void runTest(ClientGameTestContext context) {
		if (runs("road")) {
			try (TestSingleplayerContext world = ruins(context, 0)) {
				road(context, world.getServer());
			}
		}
		if (runs("gate")) {
			gate(context);
		}
		if (runs("raid")) {
			try (TestSingleplayerContext world = ruins(context, 6)) {
				raid(context, world.getServer());
			}
		}
	}

	/** A ruined village, with this many chapters already behind it. */
	private static TestSingleplayerContext ruins(ClientGameTestContext context, int chapters) {
		TestSingleplayerContext world = context.worldBuilder().create();
		TestServerContext server = world.getServer();
		server.runCommand("gamemode survival @a");
		server.runCommand("effect give @a resistance infinite 4 true");
		server.runCommand("time set 1000");
		server.runCommand("tp @a 0.5 -39 40.5 180 0");
		server.runOnServer(s -> WorldSetup.place(s.overworld(), CENTER));
		server.waitFor(s -> BuildQueue.isIdle(), 1200);
		server.runCommand("tsukikage ruin");
		server.waitFor(s -> BuildQueue.isIdle(), 1200);
		context.waitTicks(5);
		check(context.computeOnClient(c -> Watched.stage()) == 0, "the client knows the village has fallen");
		for (int i = 0; i < chapters; i++) {
			server.runCommand("tsukikage rebuild");
			settle(context, server);
		}
		return world;
	}

	/** Chapters 1 and 2: digging, fighting, finding, handing over. */
	private static void road(ClientGameTestContext context, TestServerContext server) {
		// 1. Clear the Road.
		check(ask(server, p -> dig(p, 6)) == 6 && progress(server, 0) == 6, "digging rubble counts, block by block");
		check(context.computeOnClient(c -> Watched.progress(0)) >= 0 && ask(server, p -> Lesson.REBUILD.learned(ShinobiData.of(p))), "and teaches the rebuilding lesson");
		ready(server, 3000);
		server.runOnServer(s -> {
			BlockPos heap = rubble(player(s)).getFirst();
			player(s).connection.teleport(heap.getX() + 0.5, heap.getY() + 1, heap.getZ() + 0.5, 0, 60);
		});
		context.waitTicks(5);
		cast(server, "kiln_sun");
		cast(server, "cinder_bloom");
		context.waitTicks(130);
		check(progress(server, 0) > 6 || stage(server) > 0, "techniques break rubble too: " + progress(server, 0));
		ask(server, p -> dig(p, 20));
		check(progress(server, 0) == 20 && stage(server) == 0, "digging alone does not finish the chapter");
		slay(context, server, 3);
		check(stage(server) == 1, "three monsters later, the road is done");
		settle(context, server);

		// 2. A Roof for the Mender.
		server.runOnServer(s -> player(s).connection.teleport(0.5, -47, 20.5, 180, 0));
		server.waitFor(s -> trapped(player(s)).size() == 3, 200);
		context.waitTicks(20);
		context.takeScreenshot("story_trapped");
		check(ask(server, p -> trapped(p).stream().allMatch(r -> r.hasGlowingTag() && r.isNoAi())), "three people glow under the houses");
		server.runOnServer(s -> trapped(player(s)).forEach(r -> r.interact(player(s), InteractionHand.MAIN_HAND, r.position())));
		check(ask(server, p -> trapped(p).isEmpty()) && progress(server, 0) == 3, "using them frees them");
		server.runCommand("give @a cherry_log 16");
		server.runCommand("give @a oak_log 40");
		context.setScreen(() -> new ScrollScreen(ScrollScreen.Tab.VILLAGE));
		context.waitTicks(5);
		context.takeScreenshot("story_village_tab");
		click(context, 12 + 40, 34 + 57 + 7);
		context.waitTicks(5);
		check(stage(server) == 2, "the button on the Village page hands over the logs");
		check(ask(server, p -> p.getInventory().countItem(net.minecraft.world.item.Items.OAK_LOG) + p.getInventory().countItem(net.minecraft.world.item.Items.CHERRY_LOG)) == 32, "and takes only the 24 that are needed");
		context.setScreen(() -> null);
		settle(context, server);
		check(ask(server, p -> count(p, Role.BRAM)) == 1, "Bram is back");
		server.runOnServer(s -> {
			Resident bram = player(s).level().getEntitiesOfClass(Resident.class, new AABB(CENTER).inflate(100), resident -> resident.role() == Role.BRAM).getFirst();
			player(s).connection.teleport(bram.getX(), bram.getY(), bram.getZ() + 2, 180, 0);
			bram.interact(player(s), InteractionHand.MAIN_HAND, bram.position());
		});
		context.waitTicks(5);
		check(ask(server, p -> Lesson.TALK.learned(ShinobiData.of(p))) && context.computeOnClient(c -> c.gui.screen() instanceof dev.hollowmoon.client.ui.DialogueScreen), "he answers, and speaking to someone is a lesson learned");
		context.takeScreenshot("story_talk");
		context.setScreen(() -> null);
	}

	/** Chapters 3 to 6, with a reload in the middle and an evening on Peaceful. */
	private static void gate(ClientGameTestContext context) {
		TestWorldSave save;
		try (TestSingleplayerContext world = ruins(context, 2)) {
			save = world.getWorldSave();
			TestServerContext server = world.getServer();
			server.runCommand("give @a stone 32");
			server.runCommand("shinobi chakra @a");
			for (int i = 0; i < 12; i++) {
				server.runCommand("shinobi chakra @a");
				check(cast(server, "crescent_gale") == dev.hollowmoon.jutsu.JutsuCaster.Result.CAST, "practice " + (i + 1));
				context.waitTicks(28);
			}
			deliver(server);
			check(stage(server) == 3, "twelve techniques and a stack of stone reopen the school");
			settle(context, server);
			check(ask(server, p -> count(p, Role.SORREL)) == 1 && ask(server, p -> count(p, Role.ODALYS)) == 1, "the captain and the examiner are back, once each");
			server.runCommand("give @a white_wool 12");
			server.runCommand("give @a charcoal 16");
			deliver(server);
			check(stage(server) == 4, "the market has its awnings and its light");
			settle(context, server);
			server.runCommand("give @a cobbled_deepslate 64");
			deliver(server);
			server.runCommand("give @a glass 3");
			check(stage(server) == 4, "stone alone does not mend the gate");
		}
		try (TestSingleplayerContext world = save.open()) {
			TestServerContext server = world.getServer();
			context.waitTicks(40);
			check(stage(server) == 4 && progress(server, 1) == 64 && context.computeOnClient(c -> Watched.stage() == 4 && Watched.progress(1) == 64), "the chapter and its counts survive a reload");
			server.runCommand("difficulty peaceful");
			context.waitTicks(60);
			check(stage(server) == 5, "on Peaceful, nobody is asked to fight");
			server.runCommand("difficulty normal");
			settle(context, server);
			server.runCommand("clear @a");
			server.runCommand("give @a oak_log 48");
			server.runCommand("give @a glass 16");
			deliver(server);
			check(stage(server) == 6, "logs and glass put doors back on the homes");
			settle(context, server);
		}
	}

	/** Chapter 7: the ward lamp, and the raid it calls. */
	private static void raid(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("give @a iron_ingot 16");
		deliver(server);
		check(stage(server) == 6 && !server.computeOnServer(s -> Raid.running()), "the spire waits for the raid");
		server.runOnServer(s -> dev.hollowmoon.world.Rebuild.light(player(s)));
		check(server.computeOnServer(s -> Raid.running()), "lighting the ward lamp calls it");
		for (int wave = 1; wave <= Raid.WAVES; wave++) {
			int now = wave;
			server.waitFor(s -> Raid.wave() == now, 400);
			server.runOnServer(s -> s.overworld().getEntitiesOfClass(RivalShinobi.class, new AABB(CENTER).inflate(150)).forEach(LivingEntity::discard));
		}
		server.waitFor(s -> !Raid.running(), 400);
		check(stage(server) == 7, "holding it raises the spire");
		settle(context, server);
		check(ask(server, p -> Lesson.RAID.learned(ShinobiData.of(p))), "winning a raid is a lesson learned");
		check(ask(server, p -> p.level().getEntitiesOfClass(Resident.class, new AABB(CENTER).inflate(100)).size()) == 20, "all twenty people are home");
	}

	private static void settle(ClientGameTestContext context, TestServerContext server) {
		server.waitFor(s -> BuildQueue.isIdle(), 1200);
		context.waitTicks(3);
	}

	private static void deliver(TestServerContext server) {
		server.runOnServer(s -> dev.hollowmoon.world.Rebuild.deliver(player(s)));
	}

	private static int stage(TestServerContext server) {
		return server.computeOnServer(s -> WorldSetup.stage(s.overworld()));
	}

	private static int progress(TestServerContext server, int task) {
		return server.computeOnServer(s -> WorldSetup.progress(s.overworld(), task));
	}

	private static List<Resident> trapped(ServerPlayer player) {
		return player.level().getEntitiesOfClass(Resident.class, new AABB(CENTER).inflate(100), Resident::trapped);
	}

	private static long count(ServerPlayer player, Role role) {
		return player.level().getEntitiesOfClass(Resident.class, new AABB(CENTER).inflate(100), resident -> resident.role() == role).size();
	}

	private static List<BlockPos> rubble(ServerPlayer player) {
		List<BlockPos> found = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-28, 1, -28), CENTER.offset(28, 1, 28))) {
			if (Ruin.isRubble(player.level().getBlockState(pos))) {
				found.add(pos.immutable());
			}
		}
		return found;
	}

	private static int dig(ServerPlayer player, int count) {
		int dug = 0;
		for (BlockPos pos : rubble(player)) {
			if (dug < count && player.gameMode.destroyBlock(pos)) {
				dug++;
			}
		}
		return dug;
	}

	private static void slay(ClientGameTestContext context, TestServerContext server, int count) {
		for (int i = 0; i < count; i++) {
			server.runCommand("execute as @a at @s run summon husk ~ ~ ~2 {NoAI:1b}");
			context.waitTicks(2);
			server.runOnServer(s -> foe(player(s)).hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player(s)), 200));
			context.waitTicks(25);
		}
	}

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
