package dev.hollowmoon.test;

import static dev.hollowmoon.test.TestKit.*;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.client.config.VisualConfig;
import dev.hollowmoon.client.ui.ScrollScreen;
import dev.hollowmoon.entity.Hollowmaw;
import dev.hollowmoon.entity.ModEntities;
import dev.hollowmoon.entity.WakingMaw;
import dev.hollowmoon.item.ModItems;
import dev.hollowmoon.jutsu.Jutsu;
import dev.hollowmoon.jutsu.JutsuCaster;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.moon.InnerMoon;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.tutorial.Lesson;
import dev.hollowmoon.world.BuildQueue;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.WorldSetup;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Hollowmaw awake: the way in, its moves, the way out, and what winning brings. */
public final class MoonTest implements FabricClientGameTest {
	private static final int PATIENCE = 1200;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (runs("door")) {
			door(context);
		}
		if (runs("fall")) {
			fall(context);
		}
		if (runs("dodge")) {
			dodge(context);
		}
		if (runs("break")) {
			breakIt(context);
		}
		if (runs("win")) {
			win(context);
		}
		if ("bout".equals(System.getenv("HM_SEED"))) {
			bout(context);
		}
		for (String part : new String[] {"look_start", "look_moves", "look_end"}) {
			if (part.equals(System.getenv("HM_SEED"))) {
				look(context, part);
			}
		}
	}

	/** Steps in and waits until it fights. */
	private static void begin(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("execute as @p run tsukikage moon");
		server.waitFor(s -> InnerMoon.state() == InnerMoon.State.FIGHT, PATIENCE);
		beast(server, WakingMaw::isAwake);
	}

	private static void beast(TestServerContext server, Predicate<WakingMaw> what) {
		server.waitFor(s -> InnerMoon.beast() != null && what.test(InnerMoon.beast()), PATIENCE);
	}

	private static int perform(TestServerContext server, String move) {
		return ask(server, p -> InnerMoon.beast().perform(p.level(), move));
	}

	private static void shots(ClientGameTestContext context, String name, int... ticks) {
		int now = 0;
		for (int tick : ticks) {
			context.waitTicks(tick - now);
			now = tick;
			context.takeScreenshot(name + "_" + tick);
		}
	}

	private static void stand(TestServerContext server, double x, double z, double yaw, double pitch) {
		server.runCommand("execute in hollowmoon:inner_moon run tp @p " + x + " 65 " + z + " " + yaw + " " + pitch);
	}

	private static void put(TestServerContext server, double x, double z, float yaw) {
		server.runOnServer(s -> InnerMoon.beast().snapTo(x, InnerMoon.FLOOR, z, yaw, 0));
	}

	private static float health(TestServerContext server) {
		return ask(server, ServerPlayer::getHealth);
	}

	private static float beastHealth(TestServerContext server) {
		return ask(server, p -> InnerMoon.beast().getHealth());
	}

	private static boolean inMoon(TestServerContext server) {
		return ask(server, p -> p.level().dimension() == InnerMoon.KEY);
	}

	/** Full health, a clean floor and a beast that has just been put in its place. */
	private static void round(ClientGameTestContext context, TestServerContext server, double bx, double bz, double x, double z) {
		server.runOnServer(s -> {
			InnerMoon.beast().perform(player(s).level(), "nothing");
			player(s).setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
			player(s).setHealth(20);
			player(s).clearFire();
			InnerMoon.raisePillars(player(s).level());
		});
		put(server, bx, bz, 0);
		stand(server, x, z, 180, 0);
		context.waitTicks(12);
	}

	private static void flat(TestServerContext server, int xp) {
		server.runCommand("gamemode survival @a");
		server.runCommand("gamerule natural_health_regeneration false");
		server.runCommand("tp @a 0.5 -60 0.5 0 0");
		ready(server, xp);
	}

	/** Who may enter, and from where. */
	private static void door(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			flat(server, 1200);
			check(!ask(server, InnerMoon::knock), "the shard does not open away from the village");
			server.runCommand("summon hollowmoon:waking_maw 0 -60 20");
			context.waitTicks(5);
			check(server.computeOnServer(s -> s.overworld().getEntities(ModEntities.WAKING_MAW, e -> true).isEmpty()), "and the beast cannot be summoned outside the moon");
			server.runOnServer(s -> WorldSetup.place(s.overworld(), new BlockPos(0, -48, 0)));
			server.waitFor(s -> BuildQueue.isIdle(), PATIENCE);
			server.runCommand("tp @a 0.5 -38 40.5 180 0");
			context.waitTicks(10);
			ready(server, 500);
			check(!ask(server, InnerMoon::knock), "it stays shut below the rank of Shade");
			ready(server, 1200);
			server.runCommand("difficulty peaceful");
			check(!ask(server, InnerMoon::knock), "and on Peaceful");
			server.runCommand("difficulty normal");
			server.runOnServer(s -> WorldSetup.setStage(s.overworld(), 3));
			context.waitTicks(5);
			check(!ask(server, InnerMoon::knock), "and while the village is in ruins");
			server.waitFor(s -> BuildQueue.isIdle(), PATIENCE);
			server.runOnServer(s -> WorldSetup.setStage(s.overworld(), Chapter.COMPLETE));
			server.waitFor(s -> BuildQueue.isIdle(), PATIENCE);
			server.runCommand("tp @a 0.5 -38 40.5 180 0");
			context.waitTicks(20);
			context.runOnClient(c -> c.gui.hud.getChat().clearMessages(false));
			for (ScrollScreen.Tab tab : new ScrollScreen.Tab[] {ScrollScreen.Tab.TECHNIQUES, ScrollScreen.Tab.GUIDE, ScrollScreen.Tab.VILLAGE}) {
				context.setScreen(() -> {
					ScrollScreen screen = new ScrollScreen(tab);
					screen.read(Lesson.HOLLOWMAW);
					return screen;
				});
				context.waitTicks(3);
				context.takeScreenshot("scroll_" + tab);
			}
			context.runOnClient(c -> {
				ClientPlayNetworking.send(new Payloads.Choose("shard", ""));
				c.gui.screen().onClose();
			});
			context.waitFor(c -> c.level != null && c.level.dimension() == InnerMoon.KEY, PATIENCE);
			check(true, "a Shade steps through from the scroll");
			context.waitTicks(5);
			check(ask(server, p -> p.getAttributeValue(Attributes.GRAVITY)) < 0.05, "it is easier to jump in there");
			check(ask(server, p -> {
				for (int i = 0; i < InnerMoon.PILLARS; i++) {
					if (!p.level().getBlockState(BlockPos.containing(InnerMoon.pillar(i))).isSolid()) {
						return false;
					}
				}
				return p.level().getBlockState(p.blockPosition().below()).isSolid();
			}), "the floor and all six pillars stand");
			check(ask(server, p -> !p.gameMode.destroyBlock(p.blockPosition().below())), "the floor cannot be mined");
			// Nobody can be hurt until their game has finished loading the new place.
			server.waitFor(s -> player(s).connection.hasClientLoaded(), PATIENCE);
			server.runOnServer(s -> player(s).setHealth(20));
			server.runCommand("execute in hollowmoon:inner_moon run tp @p 52 60 0");
			server.waitFor(s -> player(s).getY() >= InnerMoon.FLOOR - 1 && Math.hypot(player(s).getX(), player(s).getZ()) < InnerMoon.RADIUS, 200);
			check(health(server) == 16, "whoever goes over the edge is carried back, a little hurt");
			server.waitFor(s -> InnerMoon.state() == InnerMoon.State.FIGHT, PATIENCE);
			server.runCommand("execute in minecraft:overworld run tp @p 0.5 -38 40.5");
			server.waitFor(s -> InnerMoon.state() == InnerMoon.State.QUIET, PATIENCE);
			check(ask(server, p -> p.getAttributeValue(Attributes.GRAVITY)) > 0.07, "leaving gives back your weight and ends the fight");
		}
	}

	/** Losing, and leaving the game in the middle. */
	private static void fall(ClientGameTestContext context) {
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
			TestServerContext server = world.getServer();
			flat(server, 1200);
			server.runCommand("give @p diamond 7");
			server.runCommand("tp @a 12.5 -60 7.5 0 0");
			begin(context, server);
			server.runOnServer(s -> player(s).hurtServer(player(s).level(), player(s).damageSources().magic(), 100));
			server.waitFor(s -> player(s).level().dimension() == Level.OVERWORLD, 100);
			context.waitTicks(5);
			check(ask(server, p -> p.isAlive() && p.getHealth() >= 10), "whoever falls wakes outside, alive");
			check(ask(server, p -> p.position().distanceTo(new Vec3(12.5, -60, 7.5)) < 2), "at the place they left from");
			check(ask(server, p -> p.getInventory().countItem(Items.DIAMOND)) == 7, "with everything they carried");
			server.waitFor(s -> InnerMoon.state() == InnerMoon.State.QUIET, PATIENCE);
			check(server.computeOnServer(s -> s.getLevel(InnerMoon.KEY).getEntities(ModEntities.WAKING_MAW, e -> e.isAlive()).isEmpty()), "and the beast is gone when nobody is left");
			begin(context, server);
			check(inMoon(server) && beastHealth(server) == 1000, "they can try again, and it is whole");
			server.runCommand("save-all flush");
		}
		try (TestSingleplayerContext world = save.open()) {
			TestServerContext server = world.getServer();
			server.waitFor(s -> !s.getPlayerList().getPlayers().isEmpty() && player(s).level().dimension() == Level.OVERWORLD, PATIENCE);
			context.waitTicks(20);
			check(ask(server, p -> p.position().distanceTo(new Vec3(12.5, -60, 7.5)) < 2), "whoever quits in there comes back where they went in");
			check(server.computeOnServer(s -> s.getLevel(InnerMoon.KEY).getEntities(ModEntities.WAKING_MAW, e -> true).isEmpty()), "and nothing is left behind in the moon");
		}
	}

	/** Every blow lands on someone who stands still, and misses someone who does what it asks. */
	private static void dodge(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			flat(server, 1200);
			begin(context, server);
			strike(context, server, "claws", 0.5, -8.5, 0.5, 10, 40, true, "claws reach what is in front");
			round(context, server, 0.5, -8.5, 0.5, 10);
			perform(server, "claws");
			stand(server, 0.5, 28, 180, 0);
			context.waitTicks(40);
			check(health(server) == 20, "and miss who steps out of the cone");
			strike(context, server, "waves", 0.5, -8.5, 0.5, 14, 60, true, "the ring hits feet on the ground");
			round(context, server, 0.5, -8.5, 0.5, 14);
			perform(server, "waves");
			// Off the ground from tick 29 to about 60. The ring arrives between 36 and 46, depending on how far the beast has walked.
			context.waitTicks(28);
			context.getInput().holdKeyFor(options -> options.keyJump, 3);
			context.waitTicks(35);
			check(health(server) == 20, "and passes under a jump");
			strike(context, server, "hooks", 0.5, -8.5, 0.5, 20, 34, true, "a hook hits who stands on its mark");
			strike(context, server, "rush", 0.5, -8.5, 0.5, 25, 60, true, "the rush runs over who is in its lane");
			round(context, server, 0.5, -8.5, 0.5, 25);
			perform(server, "rush");
			context.waitTicks(4);
			stand(server, 12, 12, 180, 0);
			context.waitTicks(60);
			check(health(server) == 20, "and past who leaves it");
			strike(context, server, "leap", 0.5, -8.5, 0.5, 20, 70, true, "the leap lands on who waits for it");
			strike(context, server, "breath", 0.5, 0.5, 0.5, 30, 112, true, "the breath burns the open floor");
			strike(context, server, "breath", 0.5, 0.5, 32, 0.5, 112, false, "but not behind a pillar");
			check(!server.computeOnServer(s -> InnerMoon.stands(0)), "which falls once the breath has passed");
			strike(context, server, "breath", 0.5, 0.5, 0.5, 8, 112, false, "nor under its chin");
			strike(context, server, "rain", 0.5, -8.5, 0.5, 30, 42, true, "falling shards hit who does not move");
			round(context, server, 0.5, -8.5, 0.5, 30);
			perform(server, "rain");
			context.waitTicks(16);
			stand(server, 0.5, 36.5, 180, 0);
			int hurt = Math.round(20 - health(server));
			check(hurt == 0, "and nobody before they land");
		}
	}

	private static void strike(ClientGameTestContext context, TestServerContext server, String move, double bx, double bz, double x, double z, int wait, boolean hits, String what) {
		round(context, server, bx, bz, x, z);
		perform(server, move);
		context.waitTicks(wait);
		float now = health(server);
		System.out.println("[HM-TEST] " + move + " leaves " + now + " health");
		check(hits == now < 20, what);
	}

	/** The ways to open it up, and the phases. */
	private static void breakIt(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			flat(server, 1200);
			begin(context, server);
			round(context, server, 0.5, 0.5, 38, 0.5);
			perform(server, "rush");
			beast(server, b -> b.act() == Hollowmaw.Act.STAGGER);
			check(health(server) == 20 && !server.computeOnServer(s -> InnerMoon.stands(0)), "a rush into a pillar breaks the pillar and stops there");
			float before = beastHealth(server);
			server.runOnServer(s -> InnerMoon.beast().hurtServer(player(s).level(), player(s).damageSources().playerAttack(player(s)), 20));
			float open = before - beastHealth(server);
			round(context, server, 0.5, -8.5, 0.5, 30);
			float again = beastHealth(server);
			server.runOnServer(s -> InnerMoon.beast().hurtServer(player(s).level(), player(s).damageSources().playerAttack(player(s)), 20));
			float shut = again - beastHealth(server);
			System.out.println("[HM-TEST] a blow of 20 does " + open + " while it is down and " + shut + " otherwise");
			check(open > shut * 1.4 && shut > 5, "it takes half as much again while it is down");
			round(context, server, 0.5, -8.5, 0.5, 30);
			server.runCommand("effect give @a resistance infinite 255 true");
			perform(server, "hooks");
			beast(server, b -> !b.limbs().isEmpty());
			float whole = beastHealth(server);
			server.runOnServer(s -> InnerMoon.beast().limbs().getFirst().hurtServer(player(s).level(), player(s).damageSources().playerAttack(player(s)), 60));
			context.waitTicks(3);
			check(ask(server, p -> InnerMoon.beast().tailsLeft()) == 5 && beastHealth(server) < whole - 30, "cutting a stuck hook costs it a tail and health");
			check(context.computeOnClient(c -> {
				for (Entity entity : c.level.entitiesForRendering()) {
					if (entity instanceof WakingMaw maw) {
						return Integer.bitCount(maw.severed());
					}
				}
				return -1;
			}) == 1, "and everyone can see it is gone");
			round(context, server, 0.5, -8.5, 0.5, 30);
			perform(server, "sun");
			beast(server, b -> b.limbs().size() == 3);
			whole = beastHealth(server);
			for (int i = 0; i < 3; i++) {
				server.runOnServer(s -> InnerMoon.beast().limbs().getFirst().hurtServer(player(s).level(), player(s).damageSources().playerAttack(player(s)), 60));
				context.waitTicks(2);
			}
			context.waitTicks(20);
			check(beastHealth(server) <= whole - 69 && ask(server, p -> InnerMoon.beast().isOpen()), "with all three hearts broken the sun falls on its maker");
			round(context, server, 0.5, -8.5, 36.5, 0.5);
			server.runCommand("effect clear @a");
			perform(server, "sun");
			context.waitTicks(WakingMaw.SUN_TICKS + 75);
			check(health(server) == 20, "a pillar shields from the sun");
			server.runOnServer(s -> InnerMoon.beast().setHealth(1));
			check(beastHealth(server) > 660, "no single blow can skip a phase");
			beast(server, b -> b.phase() == 2);
			context.waitTicks(20);
			float turning = beastHealth(server);
			server.runOnServer(s -> InnerMoon.beast().hurtServer(player(s).level(), player(s).damageSources().playerAttack(player(s)), 50));
			check(beastHealth(server) == turning, "nothing hurts it while it changes");
			round(context, server, 0.5, -8.5, 0.5, 36);
			perform(server, "sun");
			context.waitTicks(WakingMaw.SUN_TICKS + 60);
			server.waitFor(s -> player(s).level().dimension() == Level.OVERWORLD, 200);
			check(true, "and in the open the whole sun throws you out");
		}
	}

	/** Winning, what it leaves, and doing it again. */
	private static void win(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			flat(server, 3000);
			check(!ask(server, p -> ShinobiData.of(p).knows(JutsuRegistry.get(InnerMoon.BREATH))), "no rank teaches Hollow Breath");
			for (int go = 0; go < 2; go++) {
				int xp = ask(server, p -> ShinobiData.of(p).xp());
				begin(context, server);
				server.runCommand("effect give @a resistance infinite 255 true");
				for (int phase = 1; phase <= 3; phase++) {
					int now = phase;
					beast(server, b -> b.phase() == now);
					server.runOnServer(s -> InnerMoon.beast().setHealth(1));
				}
				server.waitFor(s -> InnerMoon.state() == InnerMoon.State.WON, PATIENCE);
				check(ask(server, p -> ShinobiData.of(p).xp()) - xp >= 1500, "winning pays 1500 renown" + (go == 0 ? "" : ", every time"));
				server.waitFor(s -> InnerMoon.state() == InnerMoon.State.QUIET, PATIENCE);
				check(!inMoon(server), "and then the shard lets you go");
			}
			check(ask(server, p -> ShinobiData.of(p).knows(JutsuRegistry.get(InnerMoon.BREATH)) && Lesson.HOLLOWMAW.learned(ShinobiData.of(p))), "it leaves its breath, and the lesson is learned");
			check(ask(server, p -> p.getInventory().countItem(ModItems.MOONSTEEL)) == 8, "and moonsteel");
			server.runCommand("effect clear @a");
			server.runCommand("tp @a 0.5 -60 0.5 0 0");
			server.runCommand("summon husk 0.5 -60 14.5 {NoAI:1b,attributes:[{id:\"minecraft:max_health\",base:200}],Health:200f}");
			ready(server, 5000);
			context.waitTicks(10);
			check(cast(server, InnerMoon.BREATH) == JutsuCaster.Result.CAST, "Hollow Breath can be cast");
			context.waitTicks(90);
			float left = foeHealth(server);
			System.out.println("[HM-TEST] Hollow Breath does " + (200 - left));
			check(left < 160, "and burns what is in front");
		}
	}

	/** A plain fighter who never dodges and takes no harm, to see how long the fight is and how much it hurts. */
	private static void bout(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			flat(server, 1200);
			server.runCommand("item replace entity @p weapon with diamond_sword");
			begin(context, server);
			int ticks = 0;
			int falls = 0;
			float taken = 0;
			int[] phases = new int[4];
			while (server.computeOnServer(s -> InnerMoon.state() == InnerMoon.State.FIGHT && !InnerMoon.beast().isEnding()) && ticks < 9000) {
				float hurt = ask(server, p -> {
					float lost = 40 - p.getHealth() - p.getAbsorptionAmount() > 20 ? 20 - p.getHealth() : 0;
					p.setHealth(20);
					WakingMaw beast = InnerMoon.beast();
					LivingEntity aim = beast.limbs().isEmpty() ? beast : beast.limbs().getFirst();
					p.lookAt(EntityAnchorArgument.Anchor.EYES, aim.position().add(0, aim.getBbHeight() * 0.4, 0));
					Vec3 way = aim.position().subtract(p.position()).multiply(1, 0, 1);
					double reach = aim.getBbWidth() / 2 + 2;
					if (way.length() > reach) {
						Vec3 step = way.normalize().scale(Math.min(1.1, way.length() - reach));
						p.teleportTo(p.getX() + step.x, InnerMoon.FLOOR, p.getZ() + step.z);
					} else if (p.getAttackStrengthScale(0) >= 1) {
						p.attack(aim);
						p.resetAttackStrengthTicker();
					}
					for (Jutsu jutsu : JutsuRegistry.all()) {
						if (JutsuCaster.tryCast(p, jutsu.id()) == JutsuCaster.Result.CAST) {
							break;
						}
					}
					return lost;
				});
				taken += hurt;
				falls += hurt >= 20 ? 1 : 0;
				phases[ask(server, p -> InnerMoon.beast() == null ? 0 : InnerMoon.beast().phase())] += 5;
				context.waitTicks(5);
				ticks += 5;
			}
			System.out.println("[HM-TEST] bout: " + ticks / 20 + " s (" + phases[1] / 20 + ", " + phases[2] / 20 + ", " + phases[3] / 20 + "), " + Math.round(taken) + " damage taken without dodging, state " + server.computeOnServer(s -> InnerMoon.state()));
		}
	}

	private static void view(ClientGameTestContext context) {
		context.runOnClient(c -> {
			c.options.renderDistance().set(12);
			VisualConfig.get().showHud = false;
			VisualConfig.get().showLessons = false;
			c.gui.hud.getChat().clearMessages(false);
		});
	}

	private static void prepare(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("gamemode survival @a");
		server.runCommand("tp @a 0.5 -60 0.5 0 0");
		server.runCommand("effect give @a resistance infinite 255 true");
		ready(server, 1500);
		context.waitTicks(20);
		view(context);
	}

	private static void act(ClientGameTestContext context, TestServerContext server, String move, double z, double pitch, int... ticks) {
		put(server, 0.5, -8.5, 0);
		stand(server, 0.5, z, 180, pitch);
		context.waitTicks(5);
		perform(server, move);
		shots(context, move, ticks);
		context.waitTicks(10);
	}

	/** Pictures of everything, for looking at. */
	private static void look(ClientGameTestContext context, String part) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			prepare(context, server);
			if (part.equals("look_start")) {
				server.runCommand("execute as @p run tsukikage moon");
				context.waitTicks(12);
				context.takeScreenshot("door");
				server.waitFor(s -> InnerMoon.state() == InnerMoon.State.WAITING, PATIENCE);
				context.waitFor(c -> c.level != null && c.level.dimension() == InnerMoon.KEY, PATIENCE);
				shots(context, "arrive", 20, 45);
				server.waitFor(s -> InnerMoon.state() == InnerMoon.State.FIGHT, PATIENCE);
				shots(context, "wake", 12, 34, 42, 48, 64, 100);
				beast(server, WakingMaw::isAwake);
			} else {
				begin(context, server);
			}
			context.waitTicks(60);
			switch (part) {
				case "look_start" -> {
					act(context, server, "claws", 14, -14, 8, 16, 24, 30);
					act(context, server, "waves", 32, -8, 12, 20, 30, 45);
					act(context, server, "hooks", 32, -8, 18, 32, 60, 100, 140);
					act(context, server, "rush", 34, -8, 10, 22, 34);
				}
				case "look_moves" -> {
					act(context, server, "leap", 32, -8, 24, 45, 62, 68, 76);
					act(context, server, "breath", 30, -10, 20, 45, 54, 70, 90);
					act(context, server, "rain", 32, -8, 10, 25, 32);
					act(context, server, "sun", 40, -30, 90, 200, 440, 454, 465);
				}
				default -> {
					put(server, 0.5, -8.5, 0);
					stand(server, 0.5, 38, 180, -18);
					perform(server, "sun");
					context.waitTicks(110);
					for (int i = 0; i < 3; i++) {
						server.runOnServer(s -> InnerMoon.beast().limbs().getFirst().kill(player(s).level()));
						shots(context, "heart" + i, 6);
					}
					shots(context, "falls", 4, 12, 20, 40, 90);
					stand(server, 30, 0.5, 90, -10);
					context.waitTicks(80);
					perform(server, "hooks");
					beast(server, b -> !b.limbs().isEmpty());
					context.waitTicks(10);
					context.takeScreenshot("stuck");
					server.runOnServer(s -> InnerMoon.beast().limbs().getFirst().kill(player(s).level()));
					shots(context, "cut", 3, 10, 30);
					for (int i = 0; i < 2; i++) {
						server.runOnServer(s -> InnerMoon.beast().setHealth(1));
						shots(context, "turn" + i, 24, 60, 100);
					}
					perform(server, "breath");
					shots(context, "red", 45, 70);
					context.waitTicks(60);
					server.runOnServer(s -> InnerMoon.beast().setHealth(1));
					shots(context, "end", 14, 40, 70, 100, 122, 130, 150, 190);
					server.waitFor(s -> InnerMoon.state() == InnerMoon.State.QUIET, PATIENCE);
					context.waitTicks(20);
					ready(server, 4000);
					context.runOnClient(c -> dev.hollowmoon.client.input.ShinobiInput.select(dev.hollowmoon.jutsu.JutsuRegistry.get(InnerMoon.BREATH)));
					for (int i = 0; i < 2; i++) {
						int side = i;
						ready(server, 4000);
						context.runOnClient(c -> c.options.setCameraType(side == 0 ? net.minecraft.client.CameraType.FIRST_PERSON : net.minecraft.client.CameraType.THIRD_PERSON_BACK));
						server.runCommand("time set 18000");
						server.runOnServer(s -> dev.hollowmoon.jutsu.JutsuRegistry.get(InnerMoon.BREATH).behavior().cast(new dev.hollowmoon.jutsu.CastContext(player(s).level(), player(s), 1)));
						shots(context, "breath" + i, 14, 24, 40);
						context.waitTicks(30);
					}
				}
			}
		}
	}
}
