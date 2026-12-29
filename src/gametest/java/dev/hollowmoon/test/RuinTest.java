package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.WorldSetup;
import java.util.HashMap;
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
	private static final BlockPos CHEST = new BlockPos(6, -47, 24);

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(client -> client.options.renderDistance().set(10));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamemode spectator @a");
			server.runCommand("time set 1000");
			server.runCommand("tp @a 0 -20 0");
			server.runOnServer(s -> WorldSetup.place(s.overworld(), CENTER));
			server.waitFor(s -> BuildQueue.isIdle(), 1200);
			server.runOnServer(s -> {
				s.overworld().setBlockAndUpdate(CHEST, Blocks.CHEST.defaultBlockState());
				((Container) s.overworld().getBlockEntity(CHEST)).setItem(0, new ItemStack(Items.DIAMOND, 7));
			});
			Map<BlockPos, BlockState> whole = server.computeOnServer(RuinTest::blocks);
			if (runs("ruin")) {
				shot(context, server, "ruin_0_before", "62 8 88 145 32");
			}
			server.runCommand("tsukikage ruin");
			int ticks = server.waitFor(s -> BuildQueue.isIdle(), 1200);
			context.waitTicks(20);
			check(server.computeOnServer(s -> WorldSetup.stage(s.overworld())) == 0, "the village is ruined, in " + ticks + " ticks");
			check(people(server) == 5, "five survivors: " + people(server));
			check(server.computeOnServer(RuinTest::roadsOpen), "every road can be walked from the plaza to the wall");
			check(diamonds(server) == 7, "a player's chest is untouched by the ruin");
			long lost = server.computeOnServer(s -> whole.entrySet().stream().filter(entry -> s.overworld().getBlockState(entry.getKey()) != entry.getValue()).count());
			System.out.println("[HM-TEST] blocks changed by the ruin: " + lost + " of " + whole.size());
			if (runs("ruin")) {
				shot(context, server, "ruin_1_overview", "62 8 88 145 32");
				shot(context, server, "ruin_2_gate", "0.5 -34 78 180 8");
				shot(context, server, "ruin_3_plaza", "-20 -43 24 -130 -8");
				shot(context, server, "ruin_4_spire", "14 -34 -30 155 -10");
				shot(context, server, "ruin_5_claws", "36 -26 30 120 35");
				if (System.getenv("HM_SEED") != null && !System.getenv("HM_SEED").isBlank()) {
					return;
				}
			}
			for (Chapter chapter : Chapter.values()) {
				server.runCommand("tsukikage rebuild");
				if (!runs(chapter.ordinal() < 4 ? "first" : "last")) {
					server.waitFor(s -> BuildQueue.isIdle(), 1200);
					context.waitTicks(3);
					continue;
				}
				String where = switch (chapter) {
					case ROAD, SHARD -> "46 0 66 145 30";
					case MENDER -> "10 -36 10 -45 14";
					case SCHOOL -> "34 -36 16 -128 12";
					case MARKET -> "-4 -38 4 -45 20";
					case GATE -> "10 -30 36 -12 14";
					case HOMES -> "14 -22 20 40 24";
					case SPIRE -> "16 -30 -20 155 -8";
				};
				server.runCommand("tp @a " + where);
				context.waitTicks(55);
				context.takeScreenshot("rebuild_" + (chapter.ordinal() + 1) + "_rising");
				server.waitFor(s -> BuildQueue.isIdle(), 1200);
				context.waitTicks(35);
				context.takeScreenshot("rebuild_" + (chapter.ordinal() + 1) + "_done");
				System.out.println("[HM-TEST] after " + chapter + ": residents=" + people(server));
				if (chapter == Chapter.MARKET && !runs("last")) {
					return;
				}
			}
			check(server.computeOnServer(s -> WorldSetup.stage(s.overworld())) == Chapter.COMPLETE, "the last chapter completes the village");
			check(people(server) == 20, "all twenty residents are home: " + people(server));
			check(diamonds(server) == 7, "a player's chest is untouched by the rebuilding");
			Map<String, Integer> wrong = server.computeOnServer(s -> {
				Map<String, Integer> count = new TreeMap<>();
				whole.forEach((pos, state) -> {
					BlockState now = s.overworld().getBlockState(pos);
					// Shape and distance settle in their own order, and grass comes and goes by itself.
					boolean lawn = (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)) && (now.is(Blocks.GRASS_BLOCK) || now.is(Blocks.DIRT));
					if (now.getBlock() != state.getBlock() && !lawn) {
						count.merge(name(state) + " -> " + name(now), 1, Integer::sum);
					}
				});
				return count;
			});
			int total = wrong.values().stream().mapToInt(Integer::intValue).sum();
			System.out.println("[HM-TEST] still different: " + total + " " + wrong.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(16).toList());
			shot(context, server, "rebuild_9_overview", "62 8 88 145 32");
			check(total <= 60, "the rebuilt village is the village it was");
		}
	}

	private static String name(BlockState state) {
		return state.getBlock().getDescriptionId().replace("block.minecraft.", "");
	}

	private static Map<BlockPos, BlockState> blocks(MinecraftServer server) {
		Map<BlockPos, BlockState> blocks = new HashMap<>();
		for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-70, -4, -70), CENTER.offset(70, 64, 70))) {
			if (Math.hypot(pos.getX(), pos.getZ()) <= 69.5) {
				blocks.put(pos.immutable(), server.overworld().getBlockState(pos));
			}
		}
		return blocks;
	}

	private static int people(TestServerContext server) {
		return server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Resident.class, new AABB(CENTER).inflate(100)).size());
	}

	private static int diamonds(TestServerContext server) {
		return server.computeOnServer(s -> s.overworld().getBlockEntity(CHEST) instanceof Container chest ? chest.getItem(0).getCount() : 0);
	}

	/** Walks the middle of each road without ever stepping up or down more than a block. */
	private static boolean roadsOpen(MinecraftServer server) {
		ServerLevel level = server.overworld();
		for (int[] way : List.of(new int[] {0, 1}, new int[] {1, 0}, new int[] {-1, 0}, new int[] {0, -1})) {
			int y = CENTER.getY();
			for (int d = 18; d < (way[1] < 0 ? 46 : way[1] > 0 ? 74 : 46); d++) {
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
