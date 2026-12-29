package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.entity.RivalShinobi;
import dev.hollowmoon.entity.Style;
import dev.hollowmoon.progression.Rank;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.Finger;
import dev.hollowmoon.world.Hunt;
import dev.hollowmoon.world.Raid;
import dev.hollowmoon.world.WorldSetup;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** The five rival schools, the hunt for the Ashen Hand, and a raid on a real village. */
public final class RivalTest implements FabricClientGameTest {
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
			if (runs(part, "schools")) {
				schools(context, server);
			}
			if (runs(part, "hunt")) {
				hunt(context, server);
			}
			if (runs(part, "raid")) {
				raid(context, server);
			}
		}
	}

	private static boolean runs(String part, String name) {
		return part == null || part.isBlank() || part.equals(name);
	}

	private static List<RivalShinobi> rivals(ServerPlayer player, double radius) {
		return player.level().getEntitiesOfClass(RivalShinobi.class, player.getBoundingBox().inflate(radius), RivalShinobi::isAlive);
	}

	private static void slay(TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer player = player(s);
			for (int tries = 0; tries < 8; tries++) {
				rivals(player, 150).forEach(rival -> {
					rival.damageCooldownTime = 0;
					rival.hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player), 9000);
				});
			}
		});
	}

	private static void schools(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("time set 6000");
		for (Style style : Style.values()) {
			server.runCommand("tp @a 0.5 -60 0.5 0 0");
			server.runCommand("summon hollowmoon:rival_shinobi 0.5 -60 6.5 {Rotation:[180f,0f]}");
			server.runOnServer(s -> {
				rivals(player(s), 20).getFirst().school(style).setTarget(player(s));
				player(s).setHealth(20);
			});
			context.waitTicks(12);
			context.takeScreenshot("rival_" + style.name().toLowerCase());
			boolean braced = false;
			boolean shot = false;
			float lowest = 20;
			for (int i = 0; i < 60 && (lowest > 14 || !shot || style == Style.IRON && !braced); i++) {
				context.waitTicks(5);
				braced |= ask(server, p -> !rivals(p, 40).isEmpty() && rivals(p, 40).getFirst().braced());
				if (!shot && context.computeOnClient(c -> dev.hollowmoon.client.fx.FxEngine.activeCount()) > 0) {
					context.waitTicks(3);
					context.takeScreenshot("rival_attack_" + style.name().toLowerCase());
					shot = true;
				}
				lowest = Math.min(lowest, ask(server, p -> p.getHealth()));
				if (ask(server, p -> p.getHealth()) < 11) {
					server.runOnServer(s -> player(s).setHealth(20));
				}
			}
			check(shot && lowest < 20, style.title + " uses their school and hurts: " + lowest);
			check(style != Style.IRON || braced, "Ironflowers brace");
			slay(server);
			server.runOnServer(s -> player(s).setHealth(20));
			context.waitTicks(30);
			check(ask(server, p -> rivals(p, 60).isEmpty()), style.title + " can be beaten");
		}
	}

	private static void hunt(ClientGameTestContext context, TestServerContext server) {
		ready(server, 0);
		check(!ask(server, p -> Hunt.track(p, "CINDER")), "initiates have no trail to follow");
		ready(server, Rank.SHADE.xpNeeded);
		check(!ask(server, p -> Hunt.track(p, "WEN")), "the trail starts at the little finger");
		server.runCommand("effect give @a resistance infinite 5 true");
		for (Finger finger : Finger.values()) {
			check(ask(server, p -> Hunt.track(p, finger.name())), "pick up the trail of " + finger.title);
			context.waitTicks(15);
			BlockPos goal = ask(server, Hunt::goal);
			check(goal != null && ask(server, p -> Math.sqrt(goal.distSqr(p.blockPosition()))) > 100, "it leads far away");
			server.runCommand("tp @a " + (goal.getX() + 0.5) + " -60 " + (goal.getZ() - 14.5) + " 0 0");
			for (int i = 0; i < 30 && ask(server, p -> rivals(p, 40).isEmpty()); i++) {
				context.waitTicks(5);
			}
			check(ask(server, p -> rivals(p, 40).stream().anyMatch(r -> r.finger() == finger)), finger.title + " is there");
			context.waitTicks(40);
			context.takeScreenshot("finger_" + finger.ordinal());
			int xp = ask(server, p -> ShinobiData.of(p).xp());
			slay(server);
			server.runCommand("kill @e[type=hollowmoon:ashen_rogue]");
			context.waitTicks(5);
			check(ask(server, p -> finger.caught(ShinobiData.of(p)) && ShinobiData.of(p).xp() > xp), finger.title + " is finished and pays");
		}
		check(!ask(server, p -> Hunt.track(p, "NOBODY")), "nobody is hunted twice");
	}

	private static void raid(ClientGameTestContext context, TestServerContext server) {
		context.runOnClient(client -> client.options.renderDistance().set(10));
		server.runCommand("gamemode creative @a");
		server.runCommand("tp @a 0 -20 0");
		server.runOnServer(s -> WorldSetup.place(s.overworld(), new BlockPos(0, -48, 0)));
		server.waitFor(s -> BuildQueue.isIdle(), 1200);
		ready(server, Rank.BLADE.xpNeeded);
		server.runCommand("tp @a 0.5 -37 37.5 180 18");
		context.waitTicks(40);
		check(server.computeOnServer(s -> Raid.start(s.overworld())), "a raid begins");
		check(!server.computeOnServer(s -> Raid.start(s.overworld())), "only one raid at a time");
		server.waitFor(s -> Raid.wave() == 1, 300);
		context.waitTicks(60);
		context.takeScreenshot("raid_wave");
		int ticks = server.waitFor(s -> Raid.light() < 99, 1200);
		System.out.println("[HM-TEST] raiders reached the ward lamp after " + ticks + " ticks");
		context.takeScreenshot("raid_lamp");
		int xp = ask(server, p -> ShinobiData.of(p).xp());
		for (int wave = 1; wave <= Raid.WAVES; wave++) {
			int now = wave;
			server.waitFor(s -> Raid.wave() == now, 400);
			context.waitTicks(10);
			check(ask(server, p -> rivals(p, 150).size()) >= 2 + wave, "wave " + wave + " is bigger");
			slay(server);
		}
		server.waitFor(s -> !Raid.running(), 400);
		check(ask(server, p -> ShinobiData.of(p).xp()) >= xp + 220, "holding the lamp pays");
		check(server.computeOnServer(s -> Raid.start(s.overworld())), "a second raid can begin");
		server.waitFor(s -> !Raid.running(), 5000);
		check(ask(server, p -> rivals(p, 150).isEmpty()), "raiders who win go home");
	}
}
