package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.check;
import static dev.hollowmoon.test.TestKit.runs;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.client.fx.FxEngine;
import dev.hollowmoon.client.input.ShinobiInput;
import com.mojang.blaze3d.platform.InputConstants;
import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.client.story.Theater;
import dev.hollowmoon.entity.Hollowmaw;
import dev.hollowmoon.entity.WakingMaw;
import dev.hollowmoon.moon.InnerMoon;
import dev.hollowmoon.story.Attack;
import dev.hollowmoon.story.Script;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.Rebuild;
import dev.hollowmoon.world.WorldSetup;
import net.minecraft.core.BlockPos;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.seal.Vessel;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Two real clients in one world. Started twice by tools/test_release.sh: "Aoi" hosts and attacks, "Ren" joins and defends.
 * The host listens on this computer only.
 */
public final class PartyTest implements FabricClientGameTest {
	private static final int PATIENCE = 2400;

	@Override
	public void runTest(ClientGameTestContext context) {
		String port = System.getenv("HM_PARTY");
		if (port == null) {
			return;
		}
		if (runs("moon") && !runs("fight")) {
			moon(context, Integer.parseInt(port), "Aoi".equals(System.getenv("HM_NAME")));
		} else if (runs("scene") && !runs("fight")) {
			scene(context, Integer.parseInt(port), "Aoi".equals(System.getenv("HM_NAME")));
		} else if ("Aoi".equals(System.getenv("HM_NAME"))) {
			host(context, Integer.parseInt(port));
		} else {
			join(context, Integer.parseInt(port));
		}
	}

	private static void host(ClientGameTestContext context, int port) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("tp @a 0.5 -60 0.5 0 0");
			listen(server, port);
			context.waitFor(c -> c.getConnection().getOnlinePlayers().size() == 2, PATIENCE);
			context.waitTicks(40);
			server.runCommand("gamemode creative Aoi");
			server.runCommand("gamemode survival Ren");
			server.runCommand("gamerule natural_health_regeneration false");
			server.runCommand("tp Ren 0.5 -60 8.5 180 0");
			context.waitFor(c -> other(c) != null && Math.abs(other(c).getZ() - 8.5) < 0.6, PATIENCE);
			attack(context, server);
		}
	}

	private static void join(ClientGameTestContext context, int port) {
		connect(context, port);
		context.waitFor(c -> other(c) != null && Math.abs(c.player.getZ() - 8.5) < 0.6, PATIENCE);
		defend(context);
	}

	private static void listen(TestServerContext server, int port) {
		server.runOnServer(s -> {
			s.setUsesAuthentication(false);
			try {
				s.getConnection().startTcpServerListener(InetAddress.getLoopbackAddress(), port);
			} catch (IOException e) {
				throw new AssertionError("Failed: could not open the world on port " + port, e);
			}
		});
	}

	private static void connect(ClientGameTestContext context, int port) {
		for (int tries = 0; !open(port); tries++) {
			if (tries > PATIENCE / 20) {
				throw new AssertionError("Failed: the host never opened its world");
			}
			context.waitTicks(20);
		}
		String address = "127.0.0.1:" + port;
		context.runOnClient(c -> ConnectScreen.startConnecting(new TitleScreen(), c, ServerAddress.parseString(address), new ServerData("test", address, ServerData.Type.OTHER), false, null));
		context.waitFor(c -> c.player != null && c.gui.screen() == null, PATIENCE);
	}

	private static void leave(ClientGameTestContext context) {
		context.runOnClient(c -> c.getConnection().getConnection().disconnect(net.minecraft.network.chat.Component.literal("done")));
		context.waitTicks(40);
		context.setScreen(TitleScreen::new);
		context.waitTicks(5);
	}

	/** Both watch the village fall. One leaves early, the other sees it out, and then they rebuild it together. */
	private static void scene(ClientGameTestContext context, int port, boolean host) {
		if (!host) {
			connect(context, port);
			await(context, c -> Theater.playing() && !Theater.waiting(), "guest sees the scene start");
			await(context, c -> Theater.time(0) > Script.ROARS + 30, "guest sees the beast");
			context.takeScreenshot("party_scene_guest");
			skip(context);
			await(context, c -> !Theater.playing() && c.gui.screen() == null, "guest can leave early");
			await(context, c -> Watched.stage() == 0, "guest knows the village has fallen");
			await(context, c -> Watched.progress(0) >= 5, "guest sees the host's work counted");
			await(context, c -> Watched.stage() == 1, "guest sees the first chapter done");
			check(context.computeOnClient(c -> ShinobiData.of(c.player).xp()) >= 40, "and is paid for it too");
			leave(context);
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			BlockPos center = new BlockPos(0, -48, 0);
			server.runCommand("gamemode survival @a");
			server.runCommand("tp @a 0.5 -60 230.5 180 0");
			server.runOnServer(s -> WorldSetup.place(s.overworld(), center));
			server.waitFor(s -> BuildQueue.isIdle(), PATIENCE);
			listen(server, port);
			context.waitFor(c -> c.getConnection().getOnlinePlayers().size() == 2, PATIENCE);
			context.waitTicks(80);
			server.runOnServer(s -> WorldSetup.setStage(s.overworld(), Chapter.BEFORE));
			await(context, c -> Theater.playing() && !Theater.waiting(), "host sees the scene start");
			server.waitFor(s -> !s.getPlayerList().getPlayerByName("Ren").isSpectator(), PATIENCE);
			check(server.computeOnServer(s -> Attack.running()) && context.computeOnClient(c -> Theater.playing()), "it goes on for the host when the guest leaves");
			check(server.computeOnServer(s -> s.getPlayerList().getPlayerByName("Ren").position().distanceTo(new net.minecraft.world.phys.Vec3(0.5, -35, 150.5)) < 8), "the guest wakes at the gate");
			skip(context);
			await(context, c -> !Theater.playing() && c.gui.screen() == null, "host leaves too");
			server.waitFor(s -> WorldSetup.stage(s.overworld()) == 0 && BuildQueue.isIdle(), PATIENCE);
			check(server.computeOnServer(s -> s.getPlayerList().getPlayers().stream().allMatch(p -> p.gameMode.isSurvival())), "both are back in survival");
			server.runOnServer(s -> Rebuild.advance(s.getPlayerList().getPlayerByName("Aoi"), Chapter.Kind.LIGHT, 5));
			context.waitTicks(20);
			server.runOnServer(s -> Rebuild.advance(s.getPlayerList().getPlayerByName("Ren"), Chapter.Kind.LIGHT, 3));
			server.runOnServer(s -> Rebuild.advance(s.getPlayerList().getPlayerByName("Ren"), Chapter.Kind.CLEAR, 40));
			check(server.computeOnServer(s -> WorldSetup.stage(s.overworld())) == 1, "work by both players counts for the same chapter");
			await(context, c -> c.getConnection().getOnlinePlayers().size() == 1, "guest finished and left");
		}
	}

	/** Both step into the shard. One falls, the other finishes it, and both come home. */
	private static void moon(ClientGameTestContext context, int port, boolean host) {
		if (!host) {
			connect(context, port);
			await(context, c -> c.level.dimension() == InnerMoon.KEY, "guest follows into the shard");
			await(context, c -> beast(c) != null && beast(c).act() == Hollowmaw.Act.ROAR, "guest sees it wake");
			await(context, c -> other(c) != null, "and the host beside it");
			context.takeScreenshot("party_moon_guest");
			await(context, c -> c.level.dimension() != InnerMoon.KEY, "guest is thrown out when they fall");
			check(context.computeOnClient(c -> c.player.isAlive() && c.player.getHealth() >= 10), "alive");
			int before = context.computeOnClient(c -> ShinobiData.of(c.player).xp());
			await(context, c -> ShinobiData.of(c.player).xp() >= before + 500, "guest is paid a share when the host wins");
			leave(context);
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("tp @a 0.5 -60 0.5 0 0");
			listen(server, port);
			context.waitFor(c -> c.getConnection().getOnlinePlayers().size() == 2, PATIENCE);
			context.waitTicks(40);
			server.runCommand("gamemode survival @a");
			server.runCommand("tp Ren 6.5 -60 0.5 0 0");
			server.runCommand("execute as Aoi run tsukikage moon");
			server.waitFor(s -> InnerMoon.state() == InnerMoon.State.WAITING, PATIENCE);
			server.runCommand("execute as Ren run tsukikage moon");
			server.waitFor(s -> InnerMoon.standing() == 2, PATIENCE);
			server.runCommand("effect give @a resistance infinite 255 true");
			server.waitFor(s -> InnerMoon.beast() != null && InnerMoon.beast().isAwake(), PATIENCE);
			context.waitTicks(10);
			context.takeScreenshot("party_moon_host");
			float whole = server.computeOnServer(s -> InnerMoon.beast().getHealth());
			server.runOnServer(s -> InnerMoon.beast().hurtServer(s.getLevel(InnerMoon.KEY), s.getLevel(InnerMoon.KEY).damageSources().magic(), 32));
			check(Math.abs(whole - server.computeOnServer(s -> InnerMoon.beast().getHealth()) - 20) < 1.5, "a blow counts for less against two");
			server.runCommand("effect clear Ren");
			server.waitFor(s -> s.getPlayerList().getPlayerByName("Ren").connection.hasClientLoaded(), PATIENCE);
			server.runOnServer(s -> {
				ServerPlayer ren = s.getPlayerList().getPlayerByName("Ren");
				ren.hurtServer(ren.level(), ren.damageSources().magic(), 100);
			});
			server.waitFor(s -> InnerMoon.standing() == 1, PATIENCE);
			check(server.computeOnServer(s -> InnerMoon.state() == InnerMoon.State.FIGHT), "the fight goes on for the one who still stands");
			check(server.computeOnServer(s -> !InnerMoon.enter(s.getPlayerList().getPlayerByName("Ren"))), "and the fallen cannot walk back in");
			context.waitTicks(60);
			for (int phase = 1; phase <= 3; phase++) {
				int now = phase;
				server.waitFor(s -> InnerMoon.beast().phase() == now, PATIENCE);
				server.runOnServer(s -> InnerMoon.beast().setHealth(1));
			}
			server.waitFor(s -> InnerMoon.state() == InnerMoon.State.QUIET, PATIENCE);
			await(context, c -> c.level.dimension() != InnerMoon.KEY, "host comes home after winning");
			check(context.computeOnClient(c -> ShinobiData.of(c.player).knows(JutsuRegistry.get(InnerMoon.BREATH))), "and has learned its breath");
			await(context, c -> c.getConnection().getOnlinePlayers().size() == 1, "guest finished and left");
		}
	}

	private static WakingMaw beast(Minecraft client) {
		for (net.minecraft.world.entity.Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof WakingMaw maw) {
				return maw;
			}
		}
		return null;
	}

	private static void skip(ClientGameTestContext context) {
		context.getInput().pressKey(InputConstants.KEY_SPACE);
		context.waitTicks(4);
		context.getInput().pressKey(InputConstants.KEY_SPACE);
		context.waitTicks(4);
	}

	private static boolean open(int port) {
		try (Socket socket = new Socket()) {
			socket.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 300);
			return true;
		} catch (IOException e) {
			return false;
		}
	}

	/** The attacker turns into the owl and back, then runs up a wall, while the other player watches. */
	private static void show(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer aoi = s.getPlayerList().getPlayerByName("Aoi");
			Vessel.bind(aoi);
			Vessel.press(aoi, 100);
			Vessel.toggle(aoi);
		});
		context.waitTicks(120);
		server.runOnServer(s -> Vessel.fold(s.getPlayerList().getPlayerByName("Aoi")));
		context.waitTicks(40);
		server.runCommand("fill -2 -60 3 3 -50 3 stone");
		server.runCommand("tp Aoi 0.5 -60 2.5 0 0");
		context.waitTicks(10);
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(18);
		context.getInput().releaseKey(options -> options.keyJump);
		context.getInput().releaseKey(options -> options.keyUp);
		context.waitTicks(30);
		server.runCommand("fill -2 -60 3 3 -50 3 air");
		server.runCommand("effect give Ren instant_health 1 4");
		server.runCommand("tp Ren 0.5 -60 8.5 180 0");
		server.runCommand("tp Aoi 0.5 -60 0.5 0 0");
		server.runCommand("gamemode creative Aoi");
		context.waitTicks(40);
	}

	private static void attack(ClientGameTestContext context, TestServerContext server) {
		show(context, server);
		context.waitTicks(60);
		cast(context, "crescent_gale");
		context.waitTicks(10);
		context.takeScreenshot("party_attacker");
		check(context.computeOnClient(c -> ShinobiData.of(c.player).masteryOf("crescent_gale")) == 1, "attacker's technique was accepted by the server");
		server.waitFor(s -> s.getPlayerList().getPlayerByName("Ren").getHealth() < 20, PATIENCE);
		context.waitTicks(60);
		server.runCommand("effect give Ren instant_health 1 4");
		server.runCommand("tp Ren 0.5 -60 8.5 180 0");
		await(context, c -> other(c) != null && other(c).isCrouching(), "attacker sees the defender crouch");
		context.waitTicks(20);
		cast(context, "thornbolt");
		await(context, c -> c.getConnection().getOnlinePlayers().size() == 1, "defender finished and left");
		check(context.computeOnClient(c -> ShinobiData.of(c.player).clan().name()).equals("NONE"), "the defender's clan did not leak to the attacker");
	}

	private static void defend(ClientGameTestContext context) {
		await(context, c -> Watched.owlOf(other(c).getId()).stage() == Vessel.LOOSED, "defender sees the owl come loose");
		context.waitTicks(50);
		context.takeScreenshot("party_owl");
		await(context, c -> Watched.owlOf(other(c).getId()).stage() == 0, "defender sees the owl fold away");
		await(context, c -> !Watched.walls().isEmpty(), "defender sees the attacker run up a wall");
		await(context, c -> Watched.walls().isEmpty(), "defender sees the attacker let go");
		await(context, c -> c.player.getHealth() == 20 && FxEngine.activeCount() == 0, "both are ready to fight");
		int before = context.computeOnClient(c -> FxEngine.activeCount());
		await(context, c -> !Watched.weaves().isEmpty(), "defender sees the attacker's hand signs");
		await(context, c -> FxEngine.activeCount() > before, "defender sees the attacker's effect");
		context.takeScreenshot("party_defender");
		await(context, c -> c.player.getHealth() < 20, "defender is hurt by another player");
		await(context, c -> c.player.getHealth() == 20, "defender healed");
		context.getInput().holdKey(ShinobiInput.GUARD);
		context.waitTicks(20);
		float chakra = context.computeOnClient(c -> ShinobiData.of(c.player).chakra());
		context.getInput().holdKey(options -> options.keyShift);
		await(context, c -> ShinobiData.of(c.player).chakra() < chakra - 15, "defender's guard absorbs the bolt");
		check(context.computeOnClient(c -> c.player.getHealth()) == 20, "guarded player takes no damage from another player");
		context.getInput().releaseKey(options -> options.keyShift);
		context.getInput().releaseKey(ShinobiInput.GUARD);
		context.runOnClient(c -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new dev.hollowmoon.network.Payloads.Choose("clan", "HOSHIKAWA")));
		await(context, c -> ShinobiData.of(c.player).clan().name().equals("HOSHIKAWA"), "defender joins a clan through the server");
		leave(context);
	}

	private static void await(ClientGameTestContext context, Predicate<Minecraft> what, String name) {
		context.waitFor(what, PATIENCE);
		check(true, name);
	}

	private static void cast(ClientGameTestContext context, String id) {
		context.runOnClient(c -> ShinobiInput.select(JutsuRegistry.get(id)));
		context.getInput().pressKey(ShinobiInput.CAST);
	}

	private static Player other(Minecraft client) {
		return client.level.players().stream().filter(player -> player != client.player).findFirst().orElse(null);
	}
}
