package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.Plan;
import dev.hollowmoon.world.WorldSetup;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Knocks the village down, then puts it back chapter by chapter. At the end it must be the village it was. Parts: ruin, first, last. */
public final class RuinTest implements FabricClientGameTest {
	private static final BlockPos CENTER = new BlockPos(0, -48, 0);
	private static final BlockPos CHEST = new BlockPos(9, -47, 56);

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(client -> client.options.renderDistance().set(20));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamemode spectator @a");
			server.runCommand("time set 1000");
			server.runCommand("tp @a 0 -20 0");
			server.runOnServer(s -> WorldSetup.place(s.overworld(), CENTER));
			server.waitFor(s -> BuildQueue.isIdle(), 4000);
			server.runOnServer(s -> {
				s.overworld().setBlockAndUpdate(CHEST, Blocks.CHEST.defaultBlockState());
				((Container) s.overworld().getBlockEntity(CHEST)).setItem(0, new ItemStack(Items.DIAMOND, 7));
			});
			BlockState[] whole = server.computeOnServer(RuinTest::blocks);
			if (runs("ruin")) {
				shot(context, server, "ruin_0_before", "165 45 190 139 26");
			}
			server.runCommand("tsukikage ruin");
			int ticks = server.waitFor(s -> BuildQueue.isIdle(), 4000);
			context.waitTicks(20);
			check(server.computeOnServer(s -> WorldSetup.stage(s.overworld())) == 0, "the village is ruined, in " + ticks + " ticks");
			check(people(server) == 5, "five survivors: " + people(server));
			check(server.computeOnServer(RuinTest::roadsOpen), "every road can be walked from the plaza to the wall");
			check(diamonds(server) == 7, "a player's chest is untouched by the ruin");
			BlockState[] fallen = server.computeOnServer(RuinTest::blocks);
			System.out.println("[HM-TEST] blocks changed by the ruin: " + java.util.stream.IntStream.range(0, whole.length).filter(i -> whole[i] != fallen[i]).count());
			if (runs("ruin")) {
				String[][] shots = {
					{"01_overview", "165 45 190 139 26"}, {"02_plan", "0 215 0 180 90"}, {"03_gate", "0.5 -24 206 180 4"}, {"04_avenue", "0.5 -28 150 180 6"},
					{"05_plaza", "-32 -40 54 -150 -14"}, {"06_canal", "84 -20 -52 118 24"}, {"07_spire", "44 -20 -76 142 -2"}, {"08_school", "84 -26 26 -112 12"},
					{"09_arena", "-96 -22 34 125 20"}, {"10_claws", "95 0 70 125 40"}, {"11_shard", "20 -34 60 160 -30"}, {"12_wall", "122 -10 92 60 14"}};
				for (String[] shot : shots) {
					shot(context, server, "ruin_" + shot[0], shot[1]);
				}
				if (System.getenv("HM_SEED") != null && !System.getenv("HM_SEED").isBlank()) {
					return;
				}
			}
			for (Chapter chapter : Chapter.values()) {
				server.runCommand("tsukikage rebuild");
				if (!runs(chapter.ordinal() < 6 ? "first" : "last")) {
					server.waitFor(s -> BuildQueue.isIdle(), 4000);
					context.waitTicks(3);
					continue;
				}
				String where = switch (chapter) {
					case ROAD -> "20 -10 130 165 24";
					case MENDER -> "34 -34 74 -150 16";
					case CANALS -> "84 -20 -52 118 24";
					case SCHOOL -> "84 -26 26 -112 12";
					case MARKET -> "46 -34 4 40 20";
					case STEAM -> "50 -34 -44 -110 12";
					case ARCHIVE -> "-20 -30 -34 140 10";
					case LOWER -> "30 0 96 150 32";
					case GATE -> "30 -12 200 165 8";
					case UPPER -> "150 20 120 125 26";
					case SPIRE -> "60 -20 -60 140 -14";
					case SHARD -> "110 30 130 140 14";
				};
				server.runCommand("tp @a " + where);
				context.waitTicks(55);
				context.takeScreenshot("rebuild_" + String.format("%02d", chapter.ordinal() + 1) + "_rising");
				server.waitFor(s -> BuildQueue.isIdle(), 4000);
				context.waitTicks(35);
				context.takeScreenshot("rebuild_" + String.format("%02d", chapter.ordinal() + 1) + "_done");
				System.out.println("[HM-TEST] after " + chapter + ": residents=" + people(server));
				if (chapter == Chapter.STEAM && !runs("last")) {
					return;
				}
			}
			check(server.computeOnServer(s -> WorldSetup.stage(s.overworld())) == Chapter.COMPLETE, "the last chapter completes the village");
			check(people(server) == 8 + Plan.FOLK, "all seventy-two residents are home: " + people(server));
			check(diamonds(server) == 7, "a player's chest is untouched by the rebuilding");
			BlockState[] again = server.computeOnServer(RuinTest::blocks);
			Map<String, Integer> wrong = new TreeMap<>();
			Map<String, String> example = new TreeMap<>();
			for (int i = 0; i < whole.length; i++) {
				if (whole[i] == null) {
					continue;
				}
				// Shape and distance settle in their own order, and grass comes and goes by itself.
				boolean lawn = (whole[i].is(Blocks.GRASS_BLOCK) || whole[i].is(Blocks.DIRT)) && (again[i].is(Blocks.GRASS_BLOCK) || again[i].is(Blocks.DIRT));
				if (again[i].getBlock() != whole[i].getBlock() && !lawn) {
					String what = name(whole[i]) + " -> " + name(again[i]);
					wrong.merge(what, 1, Integer::sum);
					example.putIfAbsent(what, (i / (WIDE * WIDE) + LOW) + "h " + (i % WIDE - REACH) + "," + (i / WIDE % WIDE - REACH));
				}
			}
			int total = wrong.values().stream().mapToInt(Integer::intValue).sum();
			System.out.println("[HM-TEST] still different: " + total + " " + wrong.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(16).map(entry -> entry + " at " + example.get(entry.getKey())).toList());
			shot(context, server, "rebuild_9_overview", "165 45 190 139 26");
			check(total <= 200, "the rebuilt village is the village it was");
		}
	}

	private static String name(BlockState state) {
		return state.getBlock().getDescriptionId().replace("block.minecraft.", "");
	}

	private static final int REACH = Plan.RADIUS;
	private static final int WIDE = 2 * REACH + 1;
	private static final int LOW = -5;
	private static final int HIGH = 118;

	/** The whole village, layer by layer. Outside its round it is null. */
	private static BlockState[] blocks(MinecraftServer server) {
		BlockState[] blocks = new BlockState[WIDE * WIDE * (HIGH - LOW)];
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int x = -REACH; x <= REACH; x++) {
			for (int z = -REACH; z <= REACH; z++) {
				for (int y = LOW; y < HIGH && Math.hypot(x, z) <= REACH - 0.5; y++) {
					blocks[(y - LOW) * WIDE * WIDE + (z + REACH) * WIDE + x + REACH] = server.overworld().getBlockState(at.set(CENTER.getX() + x, CENTER.getY() + y, CENTER.getZ() + z));
				}
			}
		}
		return blocks;
	}

	private static int people(TestServerContext server) {
		return server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Resident.class, new AABB(CENTER).inflate(220)).size());
	}

	private static int diamonds(TestServerContext server) {
		return server.computeOnServer(s -> s.overworld().getBlockEntity(CHEST) instanceof Container chest ? chest.getItem(0).getCount() : 0);
	}

	/** Walks the middle of each road without ever stepping up or down more than a block. */
	private static boolean roadsOpen(MinecraftServer server) {
		ServerLevel level = server.overworld();
		for (int[] way : List.of(new int[] {0, 1}, new int[] {1, 0}, new int[] {-1, 0}, new int[] {0, -1})) {
			int y = CENTER.getY();
			for (int d = Plan.LAKE + 3; d < (way[1] < 0 ? 108 : way[1] > 0 ? Plan.RADIUS + 6 : 108); d++) {
				int next = Integer.MIN_VALUE;
				for (int h = y + 1; h >= y - 1 && next == Integer.MIN_VALUE; h--) {
					if (solid(level, way[0] * d, h, way[1] * d)) {
						next = h;
					}
				}
				if (next == Integer.MIN_VALUE || solid(level, way[0] * d, next + 1, way[1] * d) || solid(level, way[0] * d, next + 2, way[1] * d)) {
					System.out.println("[HM-TEST] road " + way[0] + "," + way[1] + " blocked at " + d + " y=" + y);
					return false;
				}
				y = next;
			}
		}
		return true;
	}

	private static boolean solid(ServerLevel level, int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	private static void shot(ClientGameTestContext context, TestServerContext server, String name, String where) {
		server.runCommand("tp @a " + where);
		context.waitTicks(50);
		context.takeScreenshot(name);
	}
}
