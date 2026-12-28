package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.combat.Guard;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Guarding, Afterimage and the four-hit combo. */
public final class DuelTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty normal");
			server.runCommand("time set 18000");
			server.runCommand("gamerule natural_health_regeneration false");
			server.runCommand("gamemode survival @a");
			reset(context, server);

			check(hit(server) && health(server) < 20, "an unguarded hit hurts");
			reset(context, server);
			context.getInput().holdKey(ShinobiInput.GUARD);
			context.waitTicks(3);
			check(ask(server, Guard::isRaised), "holding the key raises guard");
			check(!hit(server) && health(server) == 20, "perfect guard takes no damage");
			context.waitTicks(3);
			context.takeScreenshot("afterimage_in_play");
			check(ask(server, p -> p.getZ() > foe(p).getZ()), "afterimage moves the defender behind the attacker");
			context.getInput().releaseKey(ShinobiInput.GUARD);
			context.waitTicks(3);
			check(!ask(server, Guard::isRaised), "releasing the key lowers guard");

			reset(context, server);
			server.runOnServer(s -> Guard.set(player(s), true));
			context.waitTicks(14);
			float chakra = ask(server, p -> ShinobiData.of(p).chakra());
			check(!hit(server) && health(server) == 20, "held guard blocks");
			check(ask(server, p -> ShinobiData.of(p).chakra()) < chakra - 5, "blocking costs chakra");
			context.waitTicks(12);
			server.runCommand("tp @a 0.5 -60 0.5 180 0");
			context.waitTicks(3);
			check(hit(server), "guard does not cover the back");
			reset(context, server);
			server.runOnServer(s -> Guard.set(player(s), true));
			context.waitTicks(14);
			server.runOnServer(s -> ShinobiData.of(player(s)).withChakra(1).save(player(s)));
			check(hit(server) && !ask(server, Guard::isRaised), "guard breaks without chakra");

			reset(context, server);
			float before = foeHealth(server);
			double height = ask(server, p -> foe(p).getY());
			double highest = height;
			float third = 0;
			for (int i = 1; i <= 4; i++) {
				float from = foeHealth(server);
				server.runOnServer(s -> player(s).attack(foe(player(s))));
				context.waitTicks(3);
				float dealt = from - foeHealth(server);
				System.out.println("[HM-TEST] combo hit " + i + " dealt " + dealt);
				if (i == 3) {
					third = dealt;
				}
				if (i == 4) {
					check(dealt > third + 3, "combo finisher hits harder");
				}
				for (int t = 0; t < 9; t++) {
					context.waitTick();
					highest = Math.max(highest, ask(server, p -> foe(p).getY()));
				}
			}
			check(before > foeHealth(server) && highest > height + 0.8, "combo finisher launches");
		}
	}

	private static void reset(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> Guard.set(player(s), false));
		server.runCommand("kill @e[type=husk]");
		server.runCommand("effect clear @a");
		server.runCommand("tp @a 0.5 -60 0.5 0 0");
		server.runCommand("summon husk 0.5 -60 2.5 {Rotation:[180f,0f],Silent:1b,active_effects:[{id:\"slowness\",amplifier:9b,duration:9999}],attributes:[{id:\"attack_damage\",base:0},{id:\"max_health\",base:200},{id:\"follow_range\",base:0}],Health:200f}");
		context.waitTicks(25);
		server.runCommand("tp @e[type=husk] 0.5 -60 2.5 180 0");
		server.runOnServer(s -> {
			player(s).setHealth(20);
			player(s).damageCooldownTime = 0;
			player(s).getInventory().clearContent();
		});
		ready(server, 0);
	}

	private static boolean hit(TestServerContext server) {
		return ask(server, p -> {
			p.damageCooldownTime = 0;
			return p.hurtServer(p.level(), p.level().damageSources().mobAttack(foe(p)), 5);
		});
	}

	private static float health(TestServerContext server) {
		return ask(server, p -> p.getHealth());
	}
}
