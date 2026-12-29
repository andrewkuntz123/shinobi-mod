package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.entity.Role;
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
		replace(Path.of(old), save.getSaveDirectory());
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
