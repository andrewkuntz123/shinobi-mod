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
import dev.hollowmoon.world.Errands;
import dev.hollowmoon.world.Plan;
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
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Plays the rebuilding missions the way a player would: digging, fighting, finding people, handing things over, holding a raid. Parts: road, market, wall, raid. */
public final class StoryTest implements FabricClientGameTest {
	private static final BlockPos CENTER = new BlockPos(0, -48, 0);

	@Override
	public void runTest(ClientGameTestContext context) {
		if (runs("road")) {
			try (TestSingleplayerContext world = ruins(context)) {
				road(context, world.getServer());
			}
		}
		if (runs("market")) {
			market(context);
		}
		if (runs("wall")) {
			try (TestSingleplayerContext world = standing(context, Chapter.LOWER)) {
				wall(context, world.getServer());
			}
		}
		if (runs("raid")) {
			try (TestSingleplayerContext world = standing(context, Chapter.SPIRE)) {
				raid(context, world.getServer());
			}
		}
	}

	/** A village in ruins. */
	private static TestSingleplayerContext ruins(ClientGameTestContext context) {
		TestSingleplayerContext world = village(context);
		TestServerContext server = world.getServer();
		server.runCommand("tsukikage ruin");
		settle(context, server);
		check(context.computeOnClient(c -> Watched.stage()) == 0, "the client knows the village has fallen");
		return world;
	}

	/** A village that waits for a later chapter. The buildings of the earlier ones already stand, which is all that matters here. */
	private static TestSingleplayerContext standing(ClientGameTestContext context, Chapter chapter) {
		TestSingleplayerContext world = village(context);
		world.getServer().runOnServer(s -> WorldSetup.setStage(s.overworld(), chapter.ordinal()));
		context.waitTicks(5);
		return world;
	}

	private static TestSingleplayerContext village(ClientGameTestContext context) {
		// Everyone in the village has to be near enough to be counted.
		context.runOnClient(client -> client.options.renderDistance().set(18));
		TestSingleplayerContext world = context.worldBuilder().create();
		TestServerContext server = world.getServer();
		server.runCommand("gamemode survival @a");
		server.runCommand("effect give @a resistance infinite 4 true");
		server.runCommand("time set 1000");
		server.runCommand("tp @a 0.5 -20 60.5 180 0");
		server.runCommand("effect give @a slow_falling 60 0 true");
		server.runOnServer(s -> WorldSetup.place(s.overworld(), CENTER));
		settle(context, server);
		return world;
	}

	/** Goes to the next place that is waiting and does what a player would do there. */
	private static void errand(ClientGameTestContext context, TestServerContext server, String picture) {
		BlockPos spot = server.computeOnServer(s -> Errands.waiting(s.overworld()).getFirst());
		server.runOnServer(s -> player(s).connection.teleport(spot.getX() + 0.5, spot.getY() + 1, spot.getZ() - 2.5, 0, 20));
		int before = server.computeOnServer(s -> Errands.waiting(s.overworld()).size());
		server.waitFor(s -> !s.overworld().getBlockState(spot).isAir(), 200);
		if (picture != null) {
			context.waitTicks(45);
			context.takeScreenshot(picture);
		}
		server.runOnServer(s -> {
			if (s.overworld().getBlockState(spot).is(Blocks.BUDDING_AMETHYST)) {
				player(s).gameMode.destroyBlock(spot);
			} else {
				player(s).gameMode.useItemOn(player(s), s.overworld(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(spot), Direction.UP, spot, false));
			}
		});
		if (picture != null) {
			context.waitTicks(8);
			context.takeScreenshot(picture + "_done");
		}
		if (server.computeOnServer(s -> Errands.waiting(s.overworld()).size()) >= before && before > 1) {
			throw new AssertionError("Failed: nothing happened at " + spot.toShortString() + ", which is " + server.computeOnServer(s -> s.overworld().getBlockState(spot).toString()));
		}
	}

	/** Chapters 1 to 3: lighting braziers, digging, finding people, breaking splinters, handing over. */
	private static void road(ClientGameTestContext context, TestServerContext server) {
		// 1. Clear the Road.
		server.runCommand("tp @a 0.5 -46 52.5 0 0");
		check(ask(server, p -> dig(p, 6)) == 6 && progress(server, 1) == 6, "digging rubble counts, block by block");
		check(ask(server, p -> Lesson.REBUILD.learned(ShinobiData.of(p))), "and teaches the rebuilding lesson");
		context.waitTicks(45);
		check(server.computeOnServer(s -> Errands.waiting(s.overworld()).size()) == 8, "eight braziers are waiting");
		errand(context, server, "story_brazier");
		check(progress(server, 0) == 1 && context.computeOnClient(c -> Watched.progress(0)) == 1, "a hand on a brazier lights it, and the client knows");
		BlockPos cold = server.computeOnServer(s -> Errands.waiting(s.overworld()).getFirst());
		ready(server, 3000);
		server.runOnServer(s -> player(s).connection.teleport(cold.getX() + 0.5, cold.getY() + 1, cold.getZ() + 0.5, 0, 90));
		context.waitTicks(45);
		cast(server, "cinder_bloom");
		context.waitTicks(60);
		check(progress(server, 0) >= 2, "so does a technique");
		check(progress(server, 1) > 6, "and techniques break rubble: " + progress(server, 1));
		for (int i = progress(server, 0); i < 8; i++) {
			errand(context, server, null);
		}
		check(progress(server, 0) == 8 && stage(server) == 0, "light alone does not clear the road");
		server.runOnServer(s -> dig(player(s), 40));
		check(stage(server) == 1, "forty pieces of rubble later, it is done");
		settle(context, server);

		// 2. A Roof for the Mender.
		server.runCommand("tp @a 0.5 -46 52.5 180 0");
		server.waitFor(s -> trapped(player(s)).size() == 6, 300);
		check(ask(server, p -> trapped(p).stream().allMatch(r -> r.hasGlowingTag() && r.isNoAi())), "six people glow under the houses");
		server.runOnServer(s -> {
			Resident first = trapped(player(s)).getFirst();
			player(s).connection.teleport(first.getX(), first.getY() + 1, first.getZ() + 4, 180, 20);
		});
		context.waitTicks(40);
		context.takeScreenshot("story_trapped");
		server.runOnServer(s -> trapped(player(s)).forEach(r -> r.interact(player(s), InteractionHand.MAIN_HAND, r.position())));
		String left = ask(server, p -> trapped(p).stream().map(r -> r.blockPosition().toShortString()).toList() + " waiting " + dev.hollowmoon.world.Errands.waiting(p.level()));
		check(ask(server, p -> trapped(p).isEmpty()) && progress(server, 0) == 6, "using them frees them, still trapped: " + left + ", progress " + progress(server, 0));
		context.waitTicks(50);
		check(ask(server, p -> trapped(p).isEmpty()), "and nobody is buried twice");
		server.runCommand("give @a cherry_log 16");
		server.runCommand("give @a oak_log 40");
		context.setScreen(() -> new ScrollScreen(ScrollScreen.Tab.VILLAGE));
		context.waitTicks(5);
		context.takeScreenshot("story_village_tab");
		click(context, 12 + 40, 34 + 57 + 7);
		context.waitTicks(5);
		check(stage(server) == 2, "the button on the Village page hands over the logs");
		check(ask(server, p -> p.getInventory().countItem(net.minecraft.world.item.Items.OAK_LOG) + p.getInventory().countItem(net.minecraft.world.item.Items.CHERRY_LOG)) == 24, "and takes only the 32 that are needed");
		context.setScreen(() -> null);
		settle(context, server);
		check(ask(server, p -> count(p, Role.QUILL)) == 1, "Quill has a house again");

		// 3. Let the Water Through.
		BlockPos bed = CENTER.offset(60, 6, -60);
		check(server.computeOnServer(s -> s.overworld().getBlockState(bed).isAir()), "the canals are dry");
		errand(context, server, "story_splinter");
		check(server.computeOnServer(s -> s.overworld().getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Husk.class, new AABB(CENTER).inflate(200)).size()) == 2, "something was waiting inside the splinter");
		for (int i = 1; i < 6; i++) {
			errand(context, server, null);
		}
		server.runCommand("kill @e[type=husk]");
		server.runCommand("give @a cobblestone 48");
		deliver(server);
		check(stage(server) == 3, "six splinters and a stack of stone open the canals");
		settle(context, server);
		context.waitTicks(20);
		check(server.computeOnServer(s -> s.overworld().getBlockState(bed).is(Blocks.WATER)), "and the water is back");
	}

	/** Chapters 4 to 7, with a reload in the middle. */
	private static void market(ClientGameTestContext context) {
		TestWorldSave save;
		try (TestSingleplayerContext world = standing(context, Chapter.SCHOOL)) {
			save = world.getWorldSave();
			TestServerContext server = world.getServer();
			server.runCommand("tp @a 9.5 -46 52.5 180 0");
			server.runCommand("give @a stone 64");
			ready(server, 0);
			for (int i = 0; i < 20; i++) {
				server.runCommand("shinobi chakra @a");
				check(cast(server, "crescent_gale") == dev.hollowmoon.jutsu.JutsuCaster.Result.CAST, "practice " + (i + 1));
				context.waitTicks(28);
			}
			deliver(server);
			check(stage(server) == 4, "twenty techniques and a stack of stone reopen the school");
			settle(context, server);
			check(ask(server, p -> count(p, Role.SORREL)) == 1 && ask(server, p -> count(p, Role.ODALYS)) == 1, "the captain and the examiner are there, once each");
			server.runCommand("give @a white_wool 24");
			server.runCommand("give @a charcoal 24");
			deliver(server);
			check(stage(server) == 5, "the market has its awnings and its light");
			settle(context, server);
			server.runCommand("give @a bread 10");
			server.runCommand("give @a sweet_berries 14");
			deliver(server);
			slay(context, server, 10);
			check(stage(server) == 6, "bread, berries and ten monsters less: the kitchens smoke again");
			settle(context, server);
			errand(context, server, "story_page");
			errand(context, server, null);
			errand(context, server, null);
			check(progress(server, 0) == 3, "three of the lost pages");
		}
		try (TestSingleplayerContext world = save.open()) {
			TestServerContext server = world.getServer();
			context.waitTicks(60);
			check(stage(server) == 6 && progress(server, 0) == 3 && context.computeOnClient(c -> Watched.stage() == 6 && Watched.progress(0) == 3), "the chapter and its counts survive a reload");
			check(server.computeOnServer(s -> Errands.waiting(s.overworld()).size()) == 5, "and so does which pages were found");
			for (int i = 3; i < 8; i++) {
				errand(context, server, null);
			}
			server.runCommand("give @a paper 16");
			deliver(server);
			check(stage(server) == 7, "eight pages and something to copy them on");
			settle(context, server);
		}
	}

	/** Chapters 8 to 10, with an evening on Peaceful. */
	private static void wall(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("give @a oak_log 96");
		server.runCommand("give @a glass 32");
		deliver(server);
		check(stage(server) == 8, "logs and glass put doors back on the lower homes");
		settle(context, server);
		server.runCommand("give @a cobbled_deepslate 128");
		deliver(server);
		check(stage(server) == 8, "stone alone does not mend the gate");
		server.runCommand("difficulty peaceful");
		context.waitTicks(60);
		check(stage(server) == 9, "on Peaceful, nobody is asked to fight");
		server.runCommand("difficulty normal");
		settle(context, server);
		context.waitTicks(45);
		errand(context, server, "story_watchfire");
		for (int i = 1; i < 8; i++) {
			errand(context, server, null);
		}
		server.runCommand("give @a spruce_log 128");
		deliver(server);
		check(stage(server) == 10, "eight fires and a lot of logs finish the upper town");
		settle(context, server);
	}

	/** Chapters 11 and 12: the ward lamp, the raid it calls, and the shard. */
	private static void raid(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("give @a iron_ingot 32");
		deliver(server);
		check(stage(server) == 10 && !server.computeOnServer(s -> Raid.running()), "the spire waits for the raid");
		server.runCommand("tp @a 6.5 -35 126.5 180 0");
		server.runOnServer(s -> dev.hollowmoon.world.Rebuild.light(player(s)));
		check(server.computeOnServer(s -> Raid.running()), "lighting the ward lamp calls it");
		for (int wave = 1; wave <= Raid.WAVES; wave++) {
			int now = wave;
			server.waitFor(s -> Raid.wave() == now, 400);
			if (wave == 1) {
				context.waitTicks(30);
				context.takeScreenshot("story_raid");
			}
			server.runOnServer(s -> s.overworld().getEntitiesOfClass(RivalShinobi.class, new AABB(CENTER).inflate(260)).forEach(LivingEntity::discard));
		}
		server.waitFor(s -> !Raid.running(), 400);
		check(stage(server) == 11, "holding it raises the spire");
		settle(context, server);
		check(ask(server, p -> Lesson.RAID.learned(ShinobiData.of(p))), "winning a raid is a lesson learned");
		server.runCommand("give @a amethyst_shard 24");
		deliver(server);
		server.runOnServer(s -> dev.hollowmoon.world.Rebuild.advance(player(s), Chapter.Kind.PRACTICE, 40));
		check(stage(server) == Chapter.COMPLETE, "the last chapter lights the shard");
		context.waitTicks(60);
		context.takeScreenshot("story_lit");
		settle(context, server);
		int people = TestKit.villagers(context, server, CENTER, 8 + Plan.FOLK);
		check(people == 8 + Plan.FOLK, "all seventy-two people are home: " + people);
	}

	private static void settle(ClientGameTestContext context, TestServerContext server) {
		server.waitFor(s -> BuildQueue.isIdle(), 4000);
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
		return player.level().getEntitiesOfClass(Resident.class, new AABB(CENTER).inflate(200), Resident::trapped);
	}

	private static long count(ServerPlayer player, Role role) {
		return player.level().getEntitiesOfClass(Resident.class, new AABB(CENTER).inflate(200), resident -> resident.role() == role).size();
	}

	private static List<BlockPos> rubble(ServerPlayer player) {
		List<BlockPos> found = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-52, 1, 40), CENTER.offset(52, 1, 58))) {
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
