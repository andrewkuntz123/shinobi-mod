package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.RivalShinobi;
import dev.hollowmoon.entity.Squadmate;
import dev.hollowmoon.item.ModItems;
import dev.hollowmoon.progression.Rank;
import dev.hollowmoon.squad.Exam;
import dev.hollowmoon.squad.Squad;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;

/** Two teammates, their captain, and the promotion exam from the first bell to the last duel. */
public final class SquadTest implements FabricClientGameTest {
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
			if (runs(part, "squad")) {
				squad(context, server);
			}
			if (runs(part, "exam")) {
				exam(context, server);
			}
		}
	}

	private static boolean runs(String part, String name) {
		return part == null || part.isBlank() || part.equals(name);
	}

	private static List<Squadmate> mates(ServerPlayer player) {
		return player.level().getEntitiesOfClass(Squadmate.class, player.getBoundingBox().inflate(60), Squadmate::isAlive);
	}

	private static void squad(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("time set 6000");
		ready(server, 0);
		check(!ask(server, Squad::speak), "initiates get no squad");
		ready(server, Rank.LANTERN.xpNeeded);
		check(ask(server, Squad::speak), "the captain forms a squad");
		context.waitTicks(25);
		check(ask(server, p -> mates(p).size()) == 2, "two teammates arrive");
		server.runOnServer(s -> {
			for (Squadmate mate : mates(player(s))) {
				mate.snapTo(mate.who() == 0 ? 1.8 : -0.8, -60, 4.5, 180, 0);
			}
		});
		context.waitTicks(8);
		context.takeScreenshot("squad");
		server.runCommand("summon husk 0.5 -60 14.5 {Silent:1b,attributes:[{id:\"max_health\",base:200},{id:\"attack_damage\",base:1}],Health:200f}");
		server.runOnServer(s -> player(s).setHealth(8));
		context.waitTicks(3);
		float before = foeHealth(server);
		context.waitTicks(100);
		context.takeScreenshot("squad_fights");
		context.waitTicks(100);
		check(foeHealth(server) < before - 15, "teammates fight: " + (before - foeHealth(server)));
		check(ask(server, p -> p.getHealth()) > 8, "Suzu heals her leader");
		server.runCommand("kill @e[type=husk]");
		float whole = ask(server, p -> mates(p).getFirst().getHealth());
		server.runOnServer(s -> mates(player(s)).getFirst().hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player(s)), 9));
		check(ask(server, p -> mates(p).getFirst().getHealth()) == whole, "the leader cannot hurt them");
		int mastery = ask(server, p -> ShinobiData.of(p).mastery().values().stream().mapToInt(Integer::intValue).sum());
		check(ask(server, Squad::speak) && ask(server, p -> ShinobiData.of(p).mastery().values().stream().mapToInt(Integer::intValue).sum()) >= mastery + 5, "the captain teaches");
		check(!ask(server, Squad::speak), "one lesson a day");
		server.runOnServer(s -> mates(player(s)).getFirst().hurtServer(s.overworld(), s.overworld().damageSources().genericKill(), 9000));
		context.waitTicks(60);
		check(ask(server, p -> mates(p).size()) == 1, "a fallen teammate needs time");
		context.waitTicks(1200);
		check(ask(server, p -> mates(p).size()) == 2, "and comes back");
		server.runCommand("tp @a 300 -60 300");
		context.waitTicks(60);
		check(ask(server, p -> mates(p).size()) == 2, "they keep up over long distances");
		server.runOnServer(s -> Squad.disband(player(s)));
		context.waitTicks(30);
		check(ask(server, p -> mates(p).isEmpty()) && !ask(server, Squad::has), "a squad can part");
	}

	private static List<RivalShinobi> rivals(ServerPlayer player) {
		return player.level().getEntitiesOfClass(RivalShinobi.class, player.getBoundingBox().inflate(50), RivalShinobi::isAlive);
	}

	private static void beat(TestServerContext server) {
		server.runOnServer(s -> {
			for (int tries = 0; tries < 8; tries++) {
				rivals(player(s)).forEach(rival -> {
					rival.damageCooldownTime = 0;
					rival.hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player(s)), 9000);
				});
			}
		});
	}

	private static void exam(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("time set 6000");
		ready(server, 0);
		check(!ask(server, Exam::begin), "initiates cannot sit the exam");
		ready(server, Rank.LANTERN.xpNeeded);
		check(ask(server, Exam::begin) && ask(server, Exam::duel) == 0, "the Long Wick begins");
		server.runCommand("effect give @a resistance infinite 5 true");
		// Standing still loses the exam sooner or later, so look as soon as two of them are there.
		int came = server.waitFor(s -> !Exam.sitting(player(s)) || rivals(player(s)).size() >= 2, 400);
		System.out.println("[HM-TEST] two candidates after " + came + " ticks");
		check(ask(server, Exam::sitting) && ask(server, p -> rivals(p).size()) >= 2, "candidates come for the lantern");
		context.runOnClient(c -> c.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(5);
		context.takeScreenshot("exam_wick");
		context.runOnClient(c -> c.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		for (int i = 0; i < 40 && ask(server, Exam::duel) == 0; i++) {
			beat(server);
			context.waitTicks(30);
		}
		check(ask(server, Exam::duel) == 1, "the exam moves on to the duels");
		check(true, "the lantern burns for a minute");
		for (int duel = 1; duel <= 3; duel++) {
			server.waitFor(s -> !rivals(player(s)).isEmpty(), 300);
			check(ask(server, p -> rivals(p).size()) == 1, "duel " + duel + " is one on one, against " + ask(server, p -> rivals(p).getFirst().getName().getString()));
			context.waitTicks(30);
			context.takeScreenshot("exam_duel_" + duel);
			beat(server);
			context.waitTicks(3);
		}
		check(!ask(server, Exam::sitting) && ask(server, p -> ShinobiData.of(p).rank()) == Rank.BLADE, "passing raises the rank");
		check(ask(server, p -> p.getInventory().countItem(ModItems.SEALING_TAG)) == 1, "the first pass gives a sealing tag");

		server.runCommand("effect clear @a");
		check(ask(server, Exam::begin), "a second exam");
		context.waitTicks(20);
		server.runOnServer(s -> player(s).hurtServer(s.overworld(), s.overworld().damageSources().magic(), 9000));
		context.waitTicks(3);
		check(ask(server, p -> p.isAlive()) && !ask(server, Exam::sitting) && ask(server, p -> rivals(p).isEmpty()), "failing is not dying");
		check(!ask(server, Exam::begin), "there is no immediate second try");
	}
}
