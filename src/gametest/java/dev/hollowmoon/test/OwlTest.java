package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.client.ui.ScrollScreen;
import dev.hollowmoon.jutsu.JutsuCaster.Result;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.progression.Rank;
import dev.hollowmoon.seal.Vessel;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/** The sealed owl: cracking, letting loose, its attacks, and losing hold of it. */
public final class OwlTest implements FabricClientGameTest {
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
			if (runs(part, "seal")) {
				seal(context, server);
			}
			if (runs(part, "wild")) {
				wild(context, server);
			}
		}
	}

	private static boolean runs(String part, String name) {
		return part == null || part.isBlank() || part.equals(name);
	}

	private static void foe(TestServerContext server, int distance) {
		server.runCommand("kill @e[type=husk]");
		server.runCommand("summon husk 0.5 -60 " + distance + ".5 {NoAI:1b,Rotation:[180f,0f],Silent:1b,attributes:[{id:\"max_health\",base:500},{id:\"knockback_resistance\",base:1}],Health:500f}");
	}

	private static void hit(TestServerContext server, float damage) {
		server.runOnServer(s -> {
			player(s).damageCooldownTime = 0;
			player(s).hurtServer(s.overworld(), s.overworld().damageSources().mobAttack(TestKit.foe(player(s))), damage);
		});
	}

	private static void seal(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("give @a hollowmoon:sealing_tag");
		ready(server, 0);
		context.waitTicks(5);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(5);
		check(!ask(server, Vessel::bound), "an initiate cannot hold the owl");
		ready(server, Rank.SHADE.xpNeeded);
		context.waitTicks(5);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(5);
		check(ask(server, Vessel::bound) && ask(server, p -> p.getMainHandItem().isEmpty()), "the tag seals the owl inside");
		context.waitTicks(70);
		foe(server, 14);
		context.waitTicks(3);
		context.getInput().pressKey(ShinobiInput.UNSEAL);
		context.waitTicks(4);
		check(ask(server, Vessel::stage) == 0, "an unbroken seal holds");
		hit(server, 5);
		context.waitTicks(3);
		check(ask(server, Vessel::stage) == 0, "one wound is not enough");
		hit(server, 5);
		context.waitTicks(5);
		check(ask(server, Vessel::stage) == Vessel.CLOAKED && context.computeOnClient(c -> Watched.ownOwl().stage()) == 1, "wounds bring out the mantle");
		check(ask(server, p -> p.hasEffect(MobEffects.STRENGTH)), "the mantle lends strength");
		context.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(10);
		context.takeScreenshot("owl_mantle_front");
		context.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(5);
		context.takeScreenshot("owl_mantle_back");
		check(cast(server, "talon_fall") != Result.CAST, "her attacks need her loose");
		server.runOnServer(s -> Vessel.press(player(s), 100));
		context.waitTicks(3);
		context.getInput().pressKey(ShinobiInput.UNSEAL);
		context.waitTicks(10);
		context.takeScreenshot("owl_wake_10");
		context.waitTicks(12);
		context.takeScreenshot("owl_wake_22");
		check(ask(server, Vessel::stage) == Vessel.LOOSED && context.computeOnClient(c -> Watched.ownOwl().stage()) == 2, "the key lets her loose");
		context.waitTicks(60);
		context.takeScreenshot("owl_back");
		context.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(8);
		context.getInput().pressKey(options -> options.keyToggleGui);
		context.waitTicks(2);
		context.takeScreenshot("owl_front");
		context.getInput().pressKey(options -> options.keyToggleGui);
		context.getInput().holdKeyFor(options -> options.keyJump, 6);
		context.waitTicks(4);
		context.takeScreenshot("owl_airborne");
		context.waitTicks(40);
		context.runOnClient(c -> c.options.setCameraType(CameraType.FIRST_PERSON));
		context.waitTicks(5);
		context.takeScreenshot("owl_first_person");
		check(cast(server, "thornbolt") != Result.CAST, "ordinary techniques wait while she is loose");
		check(context.computeOnClient(c -> ShinobiInput.kit().size()) == 3, "the cast key holds her three attacks");
		server.runCommand("tp @a 0.5 -60 0.5 0 0");
		context.waitTicks(5);
		for (String move : java.util.List.of("talon_fall", "thousand_feathers", "hush")) {
			server.runCommand("execute as @a at @s run tp @s ~ ~ ~ facing entity @e[type=husk,limit=1]");
			context.waitTicks(3);
			float before = foeHealth(server);
			float grip = ask(server, Vessel::grip);
			context.runOnClient(c -> ShinobiInput.select(JutsuRegistry.get("thornbolt")));
			for (int i = 0; i < 3 && !context.computeOnClient(c -> ShinobiInput.selected().id()).equals(move); i++) {
				context.getInput().pressKey(ShinobiInput.NEXT);
				context.waitTick();
			}
			context.getInput().pressKey(ShinobiInput.CAST);
			context.waitTicks(12);
			context.takeScreenshot("owl_" + move);
			context.waitTicks(48);
			check(foeHealth(server) < before - 12, move + " hurts: " + (before - foeHealth(server)));
			check(ask(server, Vessel::grip) < grip - 4, move + " costs grip");
		}
		context.getInput().pressKey(ShinobiInput.UNSEAL);
		context.waitTicks(5);
		check(ask(server, Vessel::stage) == 0 && context.computeOnClient(c -> Watched.ownOwl().stage()) == 0, "the key folds her away");
		context.setScreen(() -> new ScrollScreen(ScrollScreen.Tab.BONDS));
		context.waitTicks(3);
		context.takeScreenshot("scroll_bonds");
		context.setScreen(() -> new ScrollScreen(ScrollScreen.Tab.TECHNIQUES));
		context.waitTicks(3);
		context.takeScreenshot("scroll_techniques");
		context.setScreen(() -> null);
	}

	private static void wild(ClientGameTestContext context, TestServerContext server) {
		ready(server, Rank.SHADE.xpNeeded);
		server.runOnServer(s -> {
			Vessel.bind(player(s));
			Vessel.press(player(s), 100);
			player(s).setHealth(5);
		});
		foe(server, 6);
		context.waitTicks(3);
		hit(server, 2);
		context.waitTicks(4);
		check(ask(server, Vessel::stage) == Vessel.LOOSED && ask(server, p -> p.getHealth()) >= 10, "near death she comes out by herself");
		check(ask(server, Vessel::grip) < 60, "and is harder to hold");
		context.waitTicks(40);
		context.getInput().holdKey(options -> options.keyShift);
		float low = ask(server, Vessel::grip);
		context.waitTicks(40);
		check(ask(server, Vessel::grip) > low + 5, "kneeling steadies the grip");
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(4);
		float before = foeHealth(server);
		server.runOnServer(s -> Vessel.strain(player(s), 100));
		context.waitTicks(6);
		check(ask(server, Vessel::wild) && context.computeOnClient(c -> Watched.ownOwl().wild()), "without a grip she flies alone");
		context.getInput().holdKey(options -> options.keyLeft);
		context.waitTicks(3);
		check(context.computeOnClient(c -> !c.player.input.keyPresses.left()), "the player cannot steer");
		context.getInput().releaseKey(options -> options.keyLeft);
		check(cast(server, "talon_fall") != Result.CAST, "nor cast");
		context.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(30);
		context.takeScreenshot("owl_wild");
		context.waitTicks(100);
		check(foeHealth(server) < before - 10, "she attacks what is near");
		check(ask(server, Vessel::stage) == 0 && ask(server, p -> p.hasEffect(MobEffects.WEAKNESS)) && ask(server, p -> ShinobiData.of(p).chakra()) < 20, "then the player wakes up spent");
		context.runOnClient(c -> c.options.setCameraType(CameraType.FIRST_PERSON));
	}
}
