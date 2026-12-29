package dev.hollowmoon.test;

import dev.hollowmoon.client.story.Theater;
import dev.hollowmoon.story.Script;
import dev.hollowmoon.world.Chapter;
import dev.hollowmoon.world.WorldSetup;
import dev.hollowmoon.client.fx.FxEngine;
import dev.hollowmoon.client.fx.FxPreviewCommand;
import dev.hollowmoon.entity.Resident;
import dev.hollowmoon.entity.WakingMaw;
import dev.hollowmoon.moon.InnerMoon;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;

/** With HM_PERF set, measures real frame times in a normal game session, prints them, and quits. */
public final class PerfProbe implements ClientModInitializer {
	private static final int WARMUP = 300;
	private static final int PHASE = 200;
	private static final String[] PHASES = {"village, no effects", "village, 1 technique at a time", "village, 10 techniques at once", "village, 40 techniques at once"};
	private final List<Long> frames = new ArrayList<>();
	private long last;
	private int ticks;
	private boolean scene;
	private boolean measuring;
	private int moonStep;
	private int mark;

	@Override
	public void onInitializeClient() {
		if (System.getenv("HM_PERF") == null) {
			return;
		}
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			long now = System.nanoTime();
			if (last != 0) {
				frames.add(now - last);
			}
			last = now;
		});
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
	}

	private void tick(Minecraft client) {
		if (client.player == null || client.level == null) {
			return;
		}
		if (ticks == 0) {
			client.options.framerateLimit().set(260);
			client.options.enableVsync().set(false);
			client.options.pauseOnLostFocus = false;
			client.gui.setScreen(null);
			// Run by the server itself: the saved world has cheats off, so the player may not use these.
			for (String command : new String[] {"gamemode spectator @a", "time set 6000", "tp @a 0.5 -32 128.5 180 10"}) {
				client.getSingleplayerServer().execute(() -> client.getSingleplayerServer().getCommands()
					.performPrefixedCommand(client.getSingleplayerServer().createCommandSourceStack(), command));
			}
		}
		if ("moon".equals(System.getenv("HM_PERF"))) {
			moon(client);
			return;
		}
		if (scene) {
			scene(client);
			return;
		}
		int into = ticks++ - WARMUP;
		if (into < 0) {
			return;
		}
		int phase = into / PHASE;
		int step = into % PHASE;
		if (step == 0) {
			if (phase > 0) {
				report(client, PHASES[phase - 1]);
			}
			frames.clear();
			if (phase == PHASES.length) {
				// Last, the attack, for real: this is a copy of the world.
				scene = true;
				client.getSingleplayerServer().execute(() -> WorldSetup.setStage(client.getSingleplayerServer().overworld(), Chapter.BEFORE));
				return;
			}
		}
		if (step == PHASE - 10) {
			Screenshot.grab(client, false);
		}
		if (phase == 1 && step % 60 == 0) {
			FxPreviewCommand.play("moonfall");
		}
		String[] heavy = {"moonfall", "cinder_bloom", "lantern_colossus", "basalt_crown", "eclipse", "kiln_sun", "sunken_cathedral", "stone_sundial", "stitched_sky", "heaven_pinwheel"};
		int wanted = phase == 2 ? 10 : phase == 3 ? 40 : 0;
		for (int i = FxEngine.activeCount(); i < wanted; i++) {
			FxPreviewCommand.play(heavy[(i + step) % heavy.length]);
		}
	}

	/** The fight inside the moon: quiet, under the black sun with shards falling, and through the breath. */
	private void moon(Minecraft client) {
		MinecraftServer server = client.getSingleplayerServer();
		ticks++;
		if (ticks == 60) {
			server.execute(() -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.setGameMode(GameType.SURVIVAL);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20000, 255));
				InnerMoon.enter(player);
			});
		}
		WakingMaw beast = InnerMoon.beast();
		if (moonStep == 0 && (beast == null || !beast.isAwake())) {
			mark = ticks;
			return;
		}
		int since = ticks - mark;
		switch (moonStep) {
			case 0 -> next(client, since == 200, "Hollowmaw, first phase", null);
			case 1 -> {
				if (beast.phase() < 3) {
					server.execute(() -> beast.setHealth(1));
					mark = ticks;
				} else {
					next(client, since == 130, null, "sun");
				}
			}
			case 2 -> next(client, since == 420, "Hollowmaw, black sun and falling shards", "breath");
			default -> {
				next(client, since == 115, "Hollowmaw, the breath", null);
				if (moonStep == 4) {
					client.stop();
				}
			}
		}
	}

	private void next(Minecraft client, boolean now, String name, String move) {
		if (!now) {
			return;
		}
		if (name != null) {
			Screenshot.grab(client, false);
			times(client, name);
		}
		if (move != null) {
			client.getSingleplayerServer().execute(() -> InnerMoon.beast().perform(client.getSingleplayerServer().getLevel(InnerMoon.KEY), move));
		}
		frames.clear();
		moonStep++;
		mark = ticks;
	}

	private void scene(Minecraft client) {
		double now = Theater.playing() ? Theater.time(0) : -1;
		if (!measuring && now >= Script.OPENS) {
			measuring = true;
			frames.clear();
		} else if (measuring && (now < 0 || now >= Script.DAWN - 5)) {
			report(client, "the attack scene, with the village falling");
			client.stop();
		}
	}

	private void report(Minecraft client, String name) {
		int residents = client.level.getEntitiesOfClass(Resident.class, client.player.getBoundingBox().inflate(100)).size();
		if (client.player.getY() < -55 || residents < 10) {
			System.out.printf("[HM-PERF] INVALID: player at %s sees %d residents, so this is not the village%n", client.player.position(), residents);
			client.stop();
			return;
		}
		System.out.printf("[HM-PERF] at %s, %d residents, game's own counter %d fps%n", client.player.position(), residents, client.getFps());
		times(client, name);
	}

	private void times(Minecraft client, String name) {
		List<Long> sorted = frames.stream().sorted().toList();
		double average = frames.stream().mapToLong(Long::longValue).average().orElse(0) / 1e6;
		double slow = sorted.get((int) (sorted.size() * 0.99)) / 1e6;
		System.out.printf("[HM-PERF] %s: %.0f fps average, slowest 1%% of frames %.1f ms, %d frames, window %dx%d, server tick %.2f ms%n", name, 1000 / average, slow, frames.size(),
			client.getWindow().getWidth(), client.getWindow().getHeight(), client.getSingleplayerServer() == null ? 0 : client.getSingleplayerServer().getAverageTickTimeNanos() / 1e6);
	}
}
