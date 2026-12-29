package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Bloodline;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.entity.AshenRogue;
import dev.hollowmoon.entity.DrownedBell;
import dev.hollowmoon.entity.GlassStag;
import dev.hollowmoon.jutsu.CastContext;
import dev.hollowmoon.mission.MissionLog;
import dev.hollowmoon.world.WorldEvents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;

/** Night encounters, scouting missions, the clans' element bonus, and the bloodline powers in play. */
public final class WildsTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty normal");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 18000");
			server.runCommand("gamemode survival @a");
			server.runCommand("tp @a 0.5 -60 0.5 0 0");
			context.waitTicks(10);

			bonus(context, server);
			bloodlines(context, server);

			ready(server, 130);
			check(ask(server, p -> MissionLog.accept(p, "far_signal")), "accept a scouting mission");
			server.runCommand("tp @a 150 -60 0.5 0 0");
			context.waitTicks(25);
			int walked = ask(server, p -> MissionLog.of(p).progress());
			check(walked >= 149 && walked <= 152, "scouting counts distance: " + walked);
			server.runCommand("tp @a 310 -60 0.5 0 0");
			context.waitTicks(25);
			check(ask(server, p -> MissionLog.of(p).completed() == 1 && ShinobiData.of(p).xp() == 220 + dev.hollowmoon.tutorial.Lesson.REWARD), "scouting completes and pays renown, and the first mission is a lesson");

			ready(server, 0);
			check(!meet(server, 0.2F), "an Initiate is left alone");
			ready(server, 130);
			check(meet(server, 0.2F) && count(server, AshenRogue.class) == 2, "two rogues ambush a Lantern");
			server.runCommand("kill @e[type=!player]");
			context.waitTicks(25);
			ready(server, 500);
			check(!meet(server, 0.9F), "most nights are quiet");
			check(meet(server, 0.01F) && count(server, GlassStag.class) == 1, "the Glass Stag appears for a Blade");
			server.runCommand("kill @e[type=!player]");
			server.runCommand("weather rain");
			context.waitTicks(120);
			check(meet(server, 0.01F) && count(server, DrownedBell.class) == 1, "the Drowned Bell takes its place in the rain");
			server.runCommand("kill @e[type=!player]");
			server.runCommand("weather clear");
			context.waitTicks(30);

			server.runCommand("effect give @a resistance infinite 4 true");
			int found = nights(server);
			check(found >= 4 && found <= 22, "about 3 in 10 night checks bring something: " + found + " of 40");
			server.runCommand("kill @e[type=!player]");
			server.runCommand("gamemode creative @a");
			check(nights(server) == 0, "creative players are left alone");
			server.runCommand("gamemode survival @a");
			server.runCommand("time set 6000");
			context.waitTicks(5);
			check(nights(server) == 0, "nothing comes by day");
		}
	}

	private static int nights(TestServerContext server) {
		return server.computeOnServer(s -> {
			int found = 0;
			for (int i = 0; i < 40; i++) {
				found += WorldEvents.patrol(s.overworld());
			}
			return found;
		});
	}

	private static void bonus(ClientGameTestContext context, TestServerContext server) {
		float[] dealt = new float[2];
		for (int i = 0; i < 2; i++) {
			Clan clan = i == 0 ? Clan.KUROGANE : Clan.HOSHIKAWA;
			server.runCommand("summon ravager 0.5 -60 8.5 {NoAI:1b}");
			context.waitTicks(5);
			ready(server, 130);
			server.runOnServer(s -> ShinobiData.of(player(s)).withClan(clan).save(player(s)));
			float before = foeHealth(server);
			cast(server, "thornbolt");
			context.waitTicks(100);
			dealt[i] = before - foeHealth(server);
			server.runCommand("kill @e[type=ravager]");
			context.waitTicks(25);
		}
		System.out.println("[HM-TEST] thornbolt without and with the Volt bonus: " + dealt[0] + ", " + dealt[1]);
		check(dealt[0] > 0 && Math.abs(dealt[1] / dealt[0] - 1.2F) < 0.06F, "a clan's element deals 20% more damage");
	}

	private static void bloodlines(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("summon husk 0.5 -60 12.5 {NoAI:1b}");
		context.waitTicks(5);
		awaken(server, Clan.ASAGIRI);
		check(ask(server, p -> foe(p).hasEffect(MobEffects.GLOWING) && p.hasEffect(MobEffects.SPEED)), "Asagiri reveals enemies and speeds you up");
		server.runCommand("kill @e[type=husk]");
		server.runCommand("effect clear @a");
		awaken(server, Clan.YORUKAZE);
		check(ask(server, p -> p.hasEffect(MobEffects.INVISIBILITY) && p.getEffect(MobEffects.STRENGTH).getAmplifier() == 1), "Yorukaze hides you, stronger in the dark");
		server.runCommand("effect clear @a");
		double from = ask(server, Entity::getZ);
		awaken(server, Clan.HOSHIKAWA);
		context.waitTicks(25);
		double flown = ask(server, Entity::getZ) - from;
		check(flown > 6, "Hoshikawa launches you forward: " + flown + " blocks");
		check(ask(server, p -> p.getHealth() == p.getMaxHealth()), "and you land unhurt");
	}

	private static void awaken(TestServerContext server, Clan clan) {
		server.runOnServer(s -> Bloodline.awaken(new CastContext(s.overworld(), player(s), 1), clan, 1));
	}

	private static boolean meet(TestServerContext server, float luck) {
		return ask(server, p -> WorldEvents.encounter(p.level(), p, luck));
	}

	private static int count(TestServerContext server, Class<? extends Entity> type) {
		return ask(server, p -> p.level().getEntitiesOfClass(type, p.getBoundingBox().inflate(60)).size());
	}
}
