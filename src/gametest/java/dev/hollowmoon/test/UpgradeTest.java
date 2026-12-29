package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.entity.Role;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.Ruin;
import dev.hollowmoon.world.WorldSetup;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/** Opens a world saved by an older version of the mod. HM_OLD_WORLD is its folder, as left behind by that version's SaveTest. */
public final class UpgradeTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		String old = System.getenv("HM_OLD_WORLD");
		if (old == null || old.isBlank()) {
			return;
		}
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
		}
		// tools/test.sh UpgradeTest:0.13.0-half opens world-0.13.0-half in that folder.
		String which = System.getenv("HM_SEED") == null ? "" : System.getenv("HM_SEED");
		replace(which.isBlank() ? Path.of(old) : Path.of(old, "world-" + which), save.getSaveDirectory());
		if (which.contains("half") || which.contains("ruined")) {
			unfinished(context, save);
			return;
		}
		try (TestSingleplayerContext world = save.open()) {
			TestServerContext server = world.getServer();
			context.waitTicks(220);
			ShinobiData data = ask(server, ShinobiData::of);
			check(data.clan() == Clan.ASAGIRI && data.xp() >= 500 && data.masteryOf("crescent_gale") == 1, "progress from the older version is intact");
			List<Role> roles = ask(server, p -> p.level().getEntitiesOfClass(Resident.class, p.getBoundingBox().inflate(120)).stream().map(Resident::role).toList());
			System.out.println("[HM-TEST] residents after the upgrade: " + roles);
			check(roles.size() == 20 && roles.stream().filter(r -> r == Role.SORREL).count() == 1 && roles.stream().filter(r -> r == Role.ODALYS).count() == 1, "the captain and the examiner have moved in, once");
			check(server.computeOnServer(s -> dev.hollowmoon.world.WorldSetup.stage(s.overworld())) == dev.hollowmoon.world.Chapter.COMPLETE && !server.computeOnServer(s -> dev.hollowmoon.story.Attack.running()), "a village from before the attack is left standing");
			check(context.computeOnClient(c -> dev.hollowmoon.client.state.Watched.stage()) == dev.hollowmoon.world.Chapter.COMPLETE, "and the client knows it");
			check(dev.hollowmoon.tutorial.Lesson.CLAN.learned(data) && dev.hollowmoon.tutorial.Lesson.CAST.learned(data) && dev.hollowmoon.tutorial.Lesson.NEXT.learned(data) && !dev.hollowmoon.tutorial.Lesson.DASH.learned(data), "lessons the player clearly knows are ticked off");
			server.runCommand("execute as @a at @e[type=hollowmoon:resident,limit=1] run tp @s ~ ~ ~2 facing entity @e[type=hollowmoon:resident,limit=1]");
			context.waitTicks(20);
			context.takeScreenshot("upgraded_world");
			check(server.computeOnServer(s -> s.getLevel(dev.hollowmoon.moon.InnerMoon.KEY) != null), "the inside of the moon exists in an older world");
			ready(server, 1200);
			check(ask(server, dev.hollowmoon.moon.InnerMoon::knock), "and the shard over its village opens");
			context.waitFor(c -> c.level != null && c.level.dimension() == dev.hollowmoon.moon.InnerMoon.KEY, 1200);
		}
	}

	/** A village that was still in ruins when the larger one came: it is finished, and the larger one can be raised elsewhere. */
	private static void unfinished(ClientGameTestContext context, TestWorldSave save) {
		context.runOnClient(client -> client.options.renderDistance().set(12));
		try (TestSingleplayerContext world = save.open()) {
			TestServerContext server = world.getServer();
			context.waitTicks(40);
			server.waitFor(s -> BuildQueue.isIdle(), 2000);
			context.waitTicks(10);
			BlockPos center = server.computeOnServer(s -> WorldSetup.village(s.overworld()));
			check(server.computeOnServer(s -> WorldSetup.stage(s.overworld())) == Chapter.COMPLETE && !server.computeOnServer(s -> WorldSetup.large(s.overworld())), "a small village left in ruins is finished as it was");
			server.runCommand("gamemode spectator @a");
			server.runCommand("time set 1000");
			server.runCommand("tp @a " + (center.getX() + 62) + " " + (center.getY() + 56) + " " + (center.getZ() + 88) + " 145 32");
			context.waitTicks(60);
			context.takeScreenshot("upgraded_small");
			int rubble = server.computeOnServer(s -> {
				int count = 0;
				for (BlockPos pos : BlockPos.betweenClosed(center.offset(-68, 1, -68), center.offset(68, 24, 68))) {
					// The shard is made of what counts as rubble elsewhere.
					count += Math.hypot(pos.getX() - center.getX(), pos.getZ() - center.getZ()) > 14 && Ruin.isRubble(s.overworld().getBlockState(pos)) ? 1 : 0;
				}
				return count;
			});
			check(rubble < 20, "no rubble is left: " + rubble);
			int people = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Resident.class, new AABB(center).inflate(100)).size());
			check(people == 20, "its twenty residents are home: " + people);
			server.runCommand("tsukikage ruin");
			context.waitTicks(5);
			check(server.computeOnServer(s -> WorldSetup.stage(s.overworld())) == Chapter.COMPLETE, "it cannot be ruined with the new commands");
			server.runCommand("tp @a " + (center.getX() + 700) + " " + (center.getY() + 10) + " " + center.getZ());
			context.waitTicks(20);
			server.runCommand("execute as @a at @s run tsukikage build");
			context.waitTicks(5);
			server.waitFor(s -> BuildQueue.isIdle(), 4000);
			context.waitTicks(20);
			check(server.computeOnServer(s -> WorldSetup.large(s.overworld())) && server.computeOnServer(s -> WorldSetup.village(s.overworld())).getX() > center.getX() + 600, "a large one can be raised in the same world");
		}
	}

	private static void replace(Path from, Path to) {
		try (Stream<Path> files = Files.walk(from)) {
			for (Path file : (Iterable<Path>) files::iterator) {
				Path target = to.resolve(from.relativize(file).toString());
				if (Files.isDirectory(file)) {
					Files.createDirectories(target);
				} else if (!file.getFileName().toString().equals("session.lock")) {
					Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
				}
			}
		} catch (IOException e) {
			throw new AssertionError("Failed: could not copy the old world", e);
		}
	}
}
