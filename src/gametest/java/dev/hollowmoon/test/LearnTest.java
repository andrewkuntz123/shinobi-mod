package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.client.config.VisualConfig;
import dev.hollowmoon.client.ui.Guide;
import dev.hollowmoon.client.ui.ScrollScreen;
import dev.hollowmoon.jutsu.JutsuCaster;
import dev.hollowmoon.jutsu.JutsuCaster.Result;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.progression.Rank;
import dev.hollowmoon.seal.Vessel;
import dev.hollowmoon.squad.Squad;
import dev.hollowmoon.tutorial.Lesson;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** The /shinobi commands, the lessons, and every page of the scroll. */
public final class LearnTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("time set 6000");
			server.runCommand("tp @a 0.5 -60 0.5 0 0");
			context.waitTicks(20);

			// Lessons, by doing.
			check(ask(server, p -> Lesson.next(ShinobiData.of(p))) == Lesson.CLAN, "the first lesson is choosing a clan");
			context.takeScreenshot("learn_hud");
			for (ScrollScreen.Tab tab : ScrollScreen.Tab.values()) {
				page(context, tab, "new_");
			}
			server.runOnServer(s -> dev.hollowmoon.clan.Bloodline.join(player(s), "HOSHIKAWA"));
			check(learned(server, Lesson.CLAN) && ask(server, p -> Lesson.next(ShinobiData.of(p))) == Lesson.CAST, "joining one ticks it off, and casting is next");
			check(cast(server, "crescent_gale") == Result.CAST && learned(server, Lesson.CAST) && !learned(server, Lesson.NEXT), "casting is learned by casting");
			context.waitTicks(40);
			server.runCommand("shinobi chakra @a");
			check(cast(server, "thornbolt") == Result.CAST && learned(server, Lesson.NEXT), "switching is learned by casting another");
			check(ask(server, p -> JutsuCaster.dash(p, false)) == Result.CAST && learned(server, Lesson.DASH), "so is dashing");
			context.waitTicks(20);
			server.runOnServer(s -> ShinobiData.of(player(s)).withChakra(10).save(player(s)));
			context.getInput().holdKey(options -> options.keyShift);
			context.waitTicks(25);
			context.getInput().releaseKey(options -> options.keyShift);
			check(learned(server, Lesson.REST), "and resting");
			int xp = ask(server, p -> ShinobiData.of(p).xp());
			check(xp >= 25, "each lesson pays renown: " + xp);
			check(context.computeOnClient(c -> java.util.Arrays.stream(Lesson.values()).noneMatch(lesson -> Guide.text(lesson).contains("{"))), "every key in the lessons is filled in");

			context.runOnClient(c -> java.util.Arrays.stream(dev.hollowmoon.world.Chapter.values()).forEach(chapter -> System.out.println("[HM-TEST] " + chapter + " brief " + c.font.width(chapter.brief) + "/" + (ScrollScreen.W - 38) + " title " + c.font.width(chapter.title) + "/130 restores " + c.font.width(chapter.restores) + "/150")));
			check(context.computeOnClient(c -> java.util.Arrays.stream(dev.hollowmoon.world.Chapter.values()).allMatch(chapter -> c.font.width(chapter.brief) <= ScrollScreen.W - 38 && c.font.width(chapter.title) <= 130 && c.font.width(chapter.restores) <= 150)), "every chapter's text fits its page");

			// Commands.
			check(cast(server, "moonfall") == Result.RANK_TOO_LOW, "an Initiate cannot cast Moonfall");
			server.runCommand("shinobi learn moonfall @a");
			server.runCommand("shinobi chakra @a");
			context.waitTicks(3);
			check(ask(server, p -> ShinobiData.of(p).knows(JutsuRegistry.get("moonfall"))) && context.computeOnClient(c -> ShinobiData.of(c.player).knows(JutsuRegistry.get("moonfall"))), "/shinobi learn teaches it, and the client knows");
			check(cast(server, "moonfall") == Result.CAST, "and now it can be cast");
			context.waitTicks(100);
			server.runCommand("shinobi forget moonfall @a");
			server.runCommand("shinobi chakra @a");
			check(cast(server, "moonfall") == Result.RANK_TOO_LOW, "/shinobi forget takes it away");
			server.runCommand("shinobi learn all @a");
			check(ask(server, p -> JutsuRegistry.all().stream().allMatch(ShinobiData.of(p)::knows)), "/shinobi learn all teaches every technique");
			for (String id : JutsuRegistry.all().stream().map(dev.hollowmoon.jutsu.Jutsu::id).toList()) {
				check(ask(server, p -> ShinobiData.of(p).costOf(JutsuRegistry.get(id)) <= ShinobiData.of(p).maxChakra()), "an Initiate can pay for " + id);
			}
			server.runCommand("shinobi learn no_such_thing @a");
			server.runCommand("shinobi forget all @a");
			server.runCommand("shinobi rank set blade @a");
			check(rank(server) == Rank.BLADE, "/shinobi rank set");
			server.runCommand("shinobi rank up @a");
			check(rank(server) == Rank.SHADE, "/shinobi rank up");
			server.runCommand("shinobi rank down @a");
			check(rank(server) == Rank.BLADE, "/shinobi rank down");
			server.runCommand("shinobi renown 100 @a");
			check(ask(server, p -> ShinobiData.of(p).xp()) >= Rank.BLADE.xpNeeded + 100, "/shinobi renown");
			server.runCommand("shinobi mastery thornbolt 100 @a");
			check(ask(server, p -> ShinobiData.of(p).masteryOf("thornbolt")) == 100, "/shinobi mastery");
			server.runCommand("shinobi clan kagamori @a");
			check(ask(server, p -> ShinobiData.of(p).clan()) == Clan.KAGAMORI, "/shinobi clan");
			server.runCommand("shinobi beast lantern_moth @a");
			check(ask(server, p -> ShinobiData.of(p).contract()).equals("lantern_moth"), "/shinobi beast");
			server.runCommand("shinobi squad join @a");
			check(ask(server, Squad::has), "/shinobi squad join");
			server.runCommand("shinobi owl seal @a");
			server.runCommand("shinobi owl crack @a");
			check(ask(server, p -> Vessel.bound(p) && Vessel.leak(p) >= 99), "/shinobi owl seal and crack");
			server.runCommand("execute as @a run shinobi show");
			context.waitTicks(10);
			context.takeScreenshot("learn_commands");
			for (ScrollScreen.Tab tab : ScrollScreen.Tab.values()) {
				page(context, tab, "blade_");
			}
			server.runCommand("shinobi owl remove @a");
			server.runCommand("shinobi squad leave @a");
			check(!ask(server, Vessel::bound) && !ask(server, Squad::has), "/shinobi owl remove and squad leave");
			server.runCommand("shinobi lessons finish @a");
			context.waitTicks(3);
			check(ask(server, p -> Lesson.next(ShinobiData.of(p))) == null, "/shinobi lessons finish");
			server.runCommand("shinobi lessons restart @a");
			context.waitTicks(3);
			check(context.computeOnClient(c -> Lesson.next(ShinobiData.of(c.player))) == Lesson.CLAN, "/shinobi lessons restart");
			context.runOnClient(c -> VisualConfig.get().showLessons = false);
			context.waitTicks(3);
			context.takeScreenshot("learn_panel_hidden");
			context.runOnClient(c -> VisualConfig.get().showLessons = true);

			// Not for everyone.
			server.runCommand("deop @a");
			context.runOnClient(c -> c.getConnection().sendCommand("shinobi rank set eclipse"));
			context.waitTicks(10);
			check(rank(server) == Rank.BLADE, "players who are not operators cannot use it");
		}
	}

	private static void page(ClientGameTestContext context, ScrollScreen.Tab tab, String prefix) {
		context.setScreen(() -> new ScrollScreen(tab));
		context.waitTicks(3);
		context.takeScreenshot(prefix + tab.name().toLowerCase(java.util.Locale.ROOT));
		context.setScreen(() -> null);
	}

	private static Rank rank(TestServerContext server) {
		return ask(server, p -> ShinobiData.of(p).rank());
	}

	private static boolean learned(TestServerContext server, Lesson lesson) {
		return ask(server, p -> lesson.learned(ShinobiData.of(p)));
	}
}
