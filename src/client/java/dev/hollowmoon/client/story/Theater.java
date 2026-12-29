package dev.hollowmoon.client.story;

import dev.hollowmoon.client.ui.CutsceneScreen;
import dev.hollowmoon.network.Payloads;
import dev.hollowmoon.story.Script;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** The viewer's side of the attack: waits until the village has loaded, keeps time with the server, and flies the camera. */
public final class Theater {
	private static final int OFF = -1;
	private static final int WAITING = -2;
	private static int tick = OFF;
	private static int waited;
	private static boolean told;
	private static Vec3 center = Vec3.ZERO;

	public record View(Vec3 at, float yaw, float pitch) {
	}

	/** One camera move. The camera glides from one place to the next while its gaze does the same; heed is how far the gaze is drawn to the beast. */
	private record Shot(int from, Vec3 start, Vec3 end, Vec3 lookFrom, Vec3 lookTo, double heed) {
	}

	private static Vec3 v(double x, double y, double z) {
		return new Vec3(x, y, z);
	}

	private static final Shot[] SHOTS = {
		new Shot(0, v(62, 34, 66), v(38, 24, 58), v(0, 24, 0), v(0, 22, 4), 0),
		new Shot(66, v(-5, 23, 8), v(-5, 24, 14), v(0, 20, 60), v(0, 50, 54), 0),
		new Shot(Script.OPENS + 6, v(-20, 12, 4), v(-17, 12, 8), Script.RIFT, v(0, 14, 50), 0.6),
		new Shot(Script.ROARS - 6, v(-24, 21, 10), v(-16, 24, 19), v(0, 19, 48), v(0, 22, 46), 0),
		new Shot(Script.ROARS + 50, v(26, 30, 34), v(8, 26, 34), v(-10, 14, 40), v(-34, 12, 16), 0.8),
		new Shot(Script.CLAWS - 10, v(-66, 22, -20), v(-68, 20, -14), v(-34, 12, 16), v(-38, 11, 10), 0.5),
		new Shot(Script.SWEEPS - 18, v(14, 36, 44), v(10, 34, 40), v(-24, 8, 4), v(-14, 7, 4), 0.4),
		new Shot(Script.SWEEPS + 22, v(0, 19, 54), v(3, 20, 54), v(-10, 18, 10), v(28, 14, -2), 0.9),
		new Shot(Script.BREATHES - 6, v(6, 15, -40), v(9, 14, -37), v(33, 16, -4), v(31, 17, -8), 0.7),
		new Shot(Script.FIRES + 2, v(-44, 34, -20), v(-48, 38, -16), v(6, 24, -34), v(2, 28, -52), 0),
		new Shot(Script.BINDS - 4, v(-22, 15, 36), v(-26, 20, 40), v(14, 20, 0), v(0, 24, 0), 0.25),
		new Shot(Script.DAWN - 4, v(-50, 40, 62), v(-22, 30, 58), v(0, 6, 0), v(4, 8, -20), 0),
		new Shot(Script.DAWN + 100, v(-1, 13, 72), v(-3, 12, 60), v(0, 14, 0), v(0, 16, -20), 0),
	};

	private Theater() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Scene.TYPE, (payload, context) -> receive(context.client(), payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> tick = OFF);
		ClientTickEvents.END_CLIENT_TICK.register(Theater::tick);
	}

	private static void receive(Minecraft client, Payloads.Scene payload) {
		center = payload.center();
		if (payload.tick() == OFF) {
			tick = OFF;
			if (client.gui.screen() instanceof CutsceneScreen) {
				client.gui.setScreen(null);
			}
		} else if (payload.tick() == WAITING) {
			tick = WAITING;
			waited = 0;
			told = false;
			client.gui.setScreen(new CutsceneScreen());
		} else if (tick != OFF && (tick < 0 || Math.abs(tick - payload.tick()) > 4)) {
			tick = payload.tick();
		}
	}

	private static void tick(Minecraft client) {
		if (tick == OFF || client.level == null || client.player == null) {
			return;
		}
		if (!(client.gui.screen() instanceof CutsceneScreen) && client.gui.screen() == null) {
			client.gui.setScreen(new CutsceneScreen());
		}
		// Nobody touches the mouse while watching. Without this, Minecraft drops to 30 frames a second after a minute.
		client.getFramerateLimitTracker().onInputReceived();
		if (tick == WAITING) {
			boolean drawn = client.levelExtractor.countRenderedSections() > 10 && client.levelRenderer.hasRenderedAllSections();
			if (!told && ++waited > 30 && (drawn || waited > 300)) {
				told = true;
				send("ready");
			}
			return;
		}
		if (client.isPaused()) {
			return;
		}
		tick++;
	}

	public static void send(String word) {
		if (ClientPlayNetworking.canSend(Payloads.Choose.TYPE)) {
			ClientPlayNetworking.send(new Payloads.Choose("scene", word));
		}
	}

	/** Whether the camera belongs to the scene. */
	public static boolean playing() {
		return tick >= 0;
	}

	public static boolean waiting() {
		return tick == WAITING;
	}

	public static Vec3 center() {
		return center;
	}

	public static double time(float partial) {
		return tick + partial;
	}

	public static View view(float partial) {
		double now = time(partial);
		int index = 0;
		while (index + 1 < SHOTS.length && SHOTS[index + 1].from <= now) {
			index++;
		}
		Shot shot = SHOTS[index];
		int end = index + 1 < SHOTS.length ? SHOTS[index + 1].from : Script.END;
		double k = Math.clamp((now - shot.from) / (end - shot.from), 0.0, 1.0);
		double smooth = k * k * (3 - 2 * k) * 0.6 + k * 0.4;
		Vec3 at = shot.start.lerp(shot.end, smooth);
		Vec3 look = shot.lookFrom.lerp(shot.lookTo, smooth);
		if (shot.heed > 0) {
			look = look.lerp(Script.pose(now).at().add(0, 13, 0), shot.heed);
		}
		Vec3 way = look.subtract(at);
		return new View(center.add(at), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))));
	}
}
