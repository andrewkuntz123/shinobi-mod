package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.Boss;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.RegentNull;
import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.entity.Role;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.EntitySpawnReason;

/** The Drowned Bell and Regent Null: looks, attacks that land, the rank-locked summons and the reward. */
public final class BossTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty normal");
			server.runCommand("time set 18000");
			server.runCommand("gamemode survival @a");
			server.runCommand("attribute @p max_health base set 1000");
			server.runCommand("attribute @p knockback_resistance base set 1");

			portrait(context, server, "drowned_bell");
			fight(context, server, "drowned_bell", 14);
			reward(context, server, "drowned_bell", 450);

			server.runOnServer(s -> {
				Resident nettle = ModEntities.RESIDENT.create(s.overworld(), EntitySpawnReason.STRUCTURE);
				nettle.setRole(Role.NETTLE);
				nettle.setNoAi(true);
				nettle.snapTo(3.5, -60, 0.5, 90, 0);
				s.overworld().addFreshEntity(nettle);
			});
			server.runCommand("tp @a 0.5 -60 0.5 0 0");
			ready(server, 0);
			check(!ask(server, p -> Resident.serve(p, "SEAL")), "the seal refuses a low rank");
			ready(server, 1200);
			check(ask(server, p -> Resident.serve(p, "SEAL")), "a Shade can break the seal");
			check(!ask(server, p -> Resident.serve(p, "SEAL")), "only one Regent at a time");
			check(ask(server, p -> !p.level().getEntitiesOfClass(RegentNull.class, p.getBoundingBox().inflate(40)).isEmpty()), "Regent Null appears");
			server.runCommand("kill @e[type=hollowmoon:regent_null]");

			portrait(context, server, "regent_null");
			fight(context, server, "regent_null", 10);
			boss(server, 0.45F);
			context.waitTicks(2);
			for (int wait = 0; wait < 90 && ask(server, p -> !live(p).isEnraged()); wait++) {
				context.waitTick();
			}
			context.waitTicks(95);
			context.takeScreenshot("regent_eclipse");
			context.waitTicks(40);
			reward(context, server, "regent_null", 1200);
		}
	}

	private static Boss live(net.minecraft.server.level.ServerPlayer player) {
		return player.level().getEntitiesOfClass(Boss.class, player.getBoundingBox().inflate(80), Boss::isAlive).getFirst();
	}

	private static void boss(TestServerContext server, float share) {
		server.computeOnServer(s -> {
			Boss boss = live(player(s));
			boss.setHealth(boss.getMaxHealth() * share);
			return true;
		});
	}

	private static void portrait(ClientGameTestContext context, TestServerContext server, String type) {
		server.runCommand("gamemode creative @a");
		server.runCommand("tp @a 0.5 -60 0.5 0 -6");
		server.runCommand("summon hollowmoon:" + type + " 0.5 -60 7.5 {NoAI:1b,Rotation:[160f,0f]}");
		context.waitTicks(40);
		context.takeScreenshot(type);
		server.runCommand("kill @e[type=hollowmoon:" + type + "]");
		context.waitTicks(25);
		server.runCommand("gamemode survival @a");
	}

	private static void fight(ClientGameTestContext context, TestServerContext server, String type, int distance) {
		server.runOnServer(s -> player(s).setHealth(1000));
		server.runCommand("summon hollowmoon:" + type + " 0.5 -60 " + distance + ".5");
		float before = ask(server, p -> p.getHealth());
		for (int shot = 0; shot < 6; shot++) {
			context.waitTicks(shot == 0 ? 85 : 42);
			context.takeScreenshot(type + "_fight_" + shot);
		}
		float lost = before - ask(server, p -> p.getHealth());
		System.out.println("[HM-TEST] " + type + " dealt " + lost + " in 15 seconds to a player who stands still");
		check(lost > 15, type + " attacks land");
	}

	private static void reward(ClientGameTestContext context, TestServerContext server, String type, int amount) {
		int before = ask(server, p -> ShinobiData.of(p).xp());
		server.runOnServer(s -> {
			Boss boss = live(player(s));
			boss.damageCooldownTime = 0;
			boss.hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player(s)), 9000);
		});
		context.waitTicks(5);
		check(ask(server, p -> ShinobiData.of(p).xp()) >= before + amount, type + " pays renown");
		server.runCommand("kill @e[type=!player,type=!hollowmoon:resident]");
		context.waitTicks(40);
	}
}
