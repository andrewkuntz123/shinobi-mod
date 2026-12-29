package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Bloodline;
import dev.hollowmoon.clan.PhaseEyes;
import dev.hollowmoon.client.fx.FxPreviewCommand;
import dev.hollowmoon.client.input.ShinobiInput;
import dev.hollowmoon.client.state.Watched;
import dev.hollowmoon.client.ui.ScreenFx;
import dev.hollowmoon.client.ui.ScrollScreen;
import dev.hollowmoon.combat.Guard;
import dev.hollowmoon.entity.AshenRogue;
import dev.hollowmoon.entity.Beast;
import dev.hollowmoon.jutsu.Clash;
import dev.hollowmoon.jutsu.HandSigns;
import dev.hollowmoon.jutsu.JutsuCaster;
import dev.hollowmoon.jutsu.JutsuCaster.Result;
import dev.hollowmoon.jutsu.JutsuRegistry;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/** Hand signs, the Phase Eyes, contracted beasts and clashes. */
public final class LegacyTest implements FabricClientGameTest {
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
			// "LegacyTest:eyes" runs one part, so tools/test.sh can run the parts side by side.
			String part = System.getenv("HM_SEED");
			if (runs(part, "signs")) {
				signs(context, server);
				screen(context, server);
			}
			if (runs(part, "eyes")) {
				eyes(context, server);
			}
			if (runs(part, "clash")) {
				clash(context, server);
			}
			if (runs(part, "beasts")) {
				beasts(context, server);
			}
			if (runs(part, "gallery")) {
				gallery(context, server);
			}
		}
	}

	private static boolean runs(String part, String name) {
		return part == null || part.isBlank() || part.equals(name);
	}

	private static void screen(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("tp @a 0.5 -60 0.5 0 0");
		ready(server, 0);
		context.getInput().pressKey(ShinobiInput.DASH);
		context.waitTicks(3);
		context.takeScreenshot("speed_lines");
		context.waitTicks(20);
		context.runOnClient(c -> ScreenFx.impact());
		context.takeScreenshot("impact_white");
		context.waitTick();
		context.takeScreenshot("impact_black");
		context.waitTicks(5);
		server.runCommand("tp @a 0.5 -60 0.5 0 0");
		server.runCommand("summon hollowmoon:glass_stag 0.5 -60 16.5");
		context.waitFor(c -> ScreenFx.introducing(), 100);
		context.waitTicks(24);
		context.takeScreenshot("boss_intro");
		check(context.computeOnClient(c -> ScreenFx.introducing()), "a boss makes its entrance");
		server.runCommand("kill @e[type=hollowmoon:glass_stag]");
	}

	private static void signs(ClientGameTestContext context, TestServerContext server) {
		ready(server, 1200);
		check(JutsuRegistry.get("moonfall").weaveTicks(0) == 12 && JutsuRegistry.get("moonfall").weaveTicks(100) == 5, "mastery makes signs faster");
		check(cast(server, "moonfall") == Result.CAST, "signs begin");
		check(cast(server, "thornbolt") == Result.WEAVING, "one set of signs at a time");
		context.waitTicks(3);
		check(context.computeOnClient(c -> Watched.weaveOf(c.player.getId()) != null), "the client shows the signs");
		context.takeScreenshot("signs_first_person");
		float before = ask(server, p -> ShinobiData.of(p).chakra());
		server.runOnServer(s -> Guard.set(player(s), true));
		check(!ask(server, HandSigns::busy) && ask(server, p -> ShinobiData.of(p).chakra()) > before + 40, "guarding breaks the signs and returns half the chakra");
		server.runOnServer(s -> Guard.set(player(s), false));
		context.waitTicks(4);
		check(context.computeOnClient(c -> Watched.weaveOf(c.player.getId()) == null), "broken signs disappear");
		context.waitTicks(10);
		check(context.computeOnClient(c -> dev.hollowmoon.client.fx.FxEngine.activeCount()) == 0, "a broken technique never happens");

		context.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		ready(server, 1200);
		cast(server, "cinder_bloom");
		context.waitTicks(3);
		context.takeScreenshot("signs_third_person_1");
		context.waitTicks(3);
		context.takeScreenshot("signs_third_person_2");
		context.waitTicks(80);
		context.runOnClient(c -> c.options.setCameraType(CameraType.FIRST_PERSON));
	}

	private static void eyes(ClientGameTestContext context, TestServerContext server) {
		check(ask(server, p -> Bloodline.join(p, "KAGAMORI")), "join the Kagamori");
		ready(server, 1200);
		context.getInput().pressKey(ShinobiInput.BLOODLINE);
		context.waitTicks(3);
		check(ask(server, PhaseEyes::isOpen) && context.computeOnClient(c -> Watched.ownEyes()) == 1, "the bloodline key opens the eyes");
		float chakra = ask(server, p -> ShinobiData.of(p).chakra());
		server.runCommand("summon husk 5.5 -60 11.5 {Silent:1b}");
		context.waitTicks(25);
		check(ask(server, p -> ShinobiData.of(p).chakra()) < chakra - 4, "open eyes drain chakra");
		for (int i = 0; i < 60 && !ask(server, p -> TestKit.foe(p).getDeltaMovement().horizontalDistance() > 0.03); i++) {
			context.waitTick();
		}
		context.waitTicks(4);
		context.takeScreenshot("eyes_foresight");
		server.runCommand("kill @e[type=husk]");
		check(!ask(server, PhaseEyes::evades), "the crescent phase cannot slip");
		server.runOnServer(s -> PhaseEyes.grow(player(s), 50));
		check(ask(server, PhaseEyes::phase) == PhaseEyes.Phase.FULL, "deeds make the eyes wax");
		context.waitTicks(2);
		check(context.computeOnClient(c -> Watched.ownEyes()) == 3, "the new phase reaches the client");

		foe(context, server, 3);
		server.runOnServer(s -> player(s).setHealth(20));
		check(!hit(server) && ask(server, p -> p.getHealth()) == 20, "the first blow slips past");
		check(hit(server), "the second blow lands");
		foe(context, server, 7);
		server.runCommand("tp @a 0.5 -60 0.5 0 0");
		ready(server, 1200);
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(4);
		context.getInput().pressKey(ShinobiInput.BLOODLINE);
		context.waitTicks(6);
		context.takeScreenshot("standstill");
		check(ask(server, p -> TestKit.foe(p).hasEffect(MobEffects.SLOWNESS)) && ask(server, PhaseEyes::isOpen), "standstill holds enemies");
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(4);
		server.runOnServer(s -> PhaseEyes.grow(player(s), 70));
		context.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(16);
		context.takeScreenshot("eyes_eclipse_third_person");
		context.runOnClient(c -> c.options.setCameraType(CameraType.FIRST_PERSON));
		context.setScreen(() -> new ScrollScreen(ScrollScreen.Tab.PATH));
		context.waitTicks(3);
		context.takeScreenshot("scroll_phase_eyes");
		context.setScreen(() -> null);
		server.runOnServer(s -> ShinobiData.of(player(s)).withChakra(1).save(player(s)));
		context.waitTicks(8);
		check(!ask(server, PhaseEyes::isOpen) && context.computeOnClient(c -> Watched.ownEyes()) == 0, "eyes close without chakra");
		server.runCommand("kill @e[type=husk]");
		context.waitTicks(40);
	}

	private static void clash(ClientGameTestContext context, TestServerContext server) {
		for (int round = 0; round < 2; round++) {
			boolean fight = round == 0;
			server.runCommand("kill @e[type=hollowmoon:ashen_rogue]");
			server.runCommand("tp @a 0.5 -60 0.5 0 0");
			server.runCommand("summon hollowmoon:ashen_rogue 0.5 -60 12.5 {NoAI:1b,Rotation:[180f,0f],attributes:[{id:\"max_health\",base:200}],Health:200f}");
			context.waitTicks(100);
			ready(server, 0);
			server.runOnServer(s -> player(s).setHealth(20));
			context.runOnClient(c -> ShinobiInput.select(JutsuRegistry.get("thornbolt")));
			context.getInput().pressKey(ShinobiInput.CAST);
			context.waitTicks(2);
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				AshenRogue rogue = player.level().getEntitiesOfClass(AshenRogue.class, player.getBoundingBox().inflate(40)).getFirst();
				Clash.launch(player.level(), rogue, rogue.getEyePosition(), player.getBoundingBox().getCenter(), 16, 1, 0xFFFF6A4D);
			});
			context.waitTicks(12);
			check(ask(server, p -> Clash.locked(p)), "facing techniques clash, round " + (round + 1));
			float foeBefore = foeHealth(server);
			for (int i = 0; i < 70 && ask(server, p -> Clash.locked(p)); i++) {
				if (fight && i % 3 == 0) {
					context.getInput().pressKey(ShinobiInput.CAST);
				} else {
					context.waitTick();
				}
				if (i == 8) {
					check(context.computeOnClient(c -> Watched.clashing()), "the clash bar is showing");
					context.takeScreenshot("clash_" + (fight ? "fight" : "yield"));
				}
			}
			context.waitTicks(3);
			context.takeScreenshot("clash_end_" + (fight ? "win" : "loss"));
			if (fight) {
				check(foeHealth(server) < foeBefore - 8 && ask(server, p -> p.getHealth()) == 20, "hammering the key wins the clash");
			} else {
				check(ask(server, p -> p.getHealth()) < 14, "standing idle loses the clash");
			}
		}
		server.runCommand("kill @e[type=hollowmoon:ashen_rogue]");
		context.waitTicks(40);
	}

	private static void beasts(ClientGameTestContext context, TestServerContext server) {
		ready(server, 1200);
		check(cast(server, "beast_call") == Result.UNABLE, "no beast without a contract");
		for (String beast : List.of("pangolin", "moth")) {
			String type = beast.equals("pangolin") ? "gate_pangolin" : "lantern_moth";
			server.runCommand("clear @a");
			server.runCommand("tp @a 0.5 -60 0.5 0 0");
			server.runCommand("give @a hollowmoon:" + beast + "_contract");
			context.waitTicks(5);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			context.waitTicks(5);
			check(ask(server, p -> ShinobiData.of(p).contract()).equals(type) && ask(server, p -> p.getMainHandItem().isEmpty()), "signing binds the " + beast);
			context.waitTicks(30);
			server.runOnServer(s -> player(s).setHealth(10));
			foe(context, server, 16);
			ready(server, 1200);
			server.runOnServer(s -> JutsuCaster.clearCooldowns(player(s)));
			check(cast(server, "beast_call") == Result.CAST, "call the " + beast);
			context.waitTicks(26);
			context.takeScreenshot(beast + "_seal");
			context.waitTicks(14);
			context.takeScreenshot(beast + "_arrives");
			check(count(server) == 1, "the " + beast + " arrives");
			float before = foeHealth(server);
			context.waitTicks(30);
			context.takeScreenshot(beast + "_stands");
			context.waitTicks(130);
			context.takeScreenshot(beast + "_fights");
			check(foeHealth(server) < before - 8, "the " + beast + " fights for its caller");
			if (beast.equals("moth")) {
				check(ask(server, p -> p.getHealth()) > 10, "the moth mends its caller");
			}
			float whole = ask(server, p -> beast(p).getHealth());
			server.runOnServer(s -> beast(player(s)).hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player(s)), 50));
			check(ask(server, p -> beast(p).getHealth()) == whole, "its caller cannot hurt the " + beast);
			portrait(context, server, type);
		}
		server.runOnServer(s -> beast(player(s)).leave());
		context.waitTicks(4);
		check(count(server) == 0, "a beast can go home");
		server.runCommand("kill @e[type=husk]");
	}

	private static void portrait(ClientGameTestContext context, TestServerContext server, String type) {
		server.runCommand("kill @e[type=husk]");
		server.runOnServer(s -> {
			Beast beast = beast(player(s));
			beast.setNoAi(true);
			beast.setDeltaMovement(Vec3.ZERO);
			beast.snapTo(0.5, type.equals("lantern_moth") ? -58.5 : -60, 7.5, 150, 0);
			beast.yBodyRot = 150;
		});
		server.runCommand("tp @a 0.5 -60 0.5 0 -4");
		context.waitTicks(30);
		context.takeScreenshot(type);
		server.runOnServer(s -> beast(player(s)).setNoAi(false));
	}

	private static void gallery(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("gamemode creative @a");
		server.runCommand("tp @a 0.5 -60 0.5 0 -8");
		context.waitTicks(60);
		for (String effect : List.of("eyes_1", "eyes_2", "eyes_3", "eyes_4", "beast_call", "clash", "clash_end", "moth_dust")) {
			check(context.computeOnClient(c -> FxPreviewCommand.play(effect)) == 1, "effect plays: " + effect);
			context.waitTicks(effect.equals("clash_end") ? 6 : effect.equals("beast_call") ? 20 : 16);
			context.takeScreenshot("fx_" + effect);
			context.waitTicks(48);
		}
	}

	private static Beast beast(ServerPlayer player) {
		return player.level().getEntitiesOfClass(Beast.class, player.getBoundingBox().inflate(80), Beast::isAlive).getFirst();
	}

	private static int count(TestServerContext server) {
		return ask(server, p -> p.level().getEntitiesOfClass(Beast.class, p.getBoundingBox().inflate(80), Beast::isAlive).size());
	}

	private static void foe(ClientGameTestContext context, TestServerContext server, int distance) {
		server.runCommand("kill @e[type=husk]");
		context.waitTicks(25);
		server.runCommand("summon husk 0.5 -60 " + distance + ".5 {NoAI:1b,Rotation:[180f,0f],Silent:1b,attributes:[{id:\"max_health\",base:300}],Health:300f}");
		context.waitTicks(3);
	}

	private static boolean hit(TestServerContext server) {
		return ask(server, p -> {
			p.damageCooldownTime = 0;
			return p.hurtServer(p.level(), p.level().damageSources().mobAttack(TestKit.foe(p)), 5);
		});
	}
}
