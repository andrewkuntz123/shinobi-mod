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
	/** The village is not standing yet. */
	private static final int BUILDING = -3;
	/** A village this large needs to be seen from far away. Anyone who sees less is lent a longer view until it is over. */
	private static final int VIEW = 20;
	private static final int LENT = 8;
	private static int tick = OFF;
	private static int waited;
	private static boolean told;
	private static Vec3 center = Vec3.ZERO;
	private static double built;
	private static int ownView;

	public record View(Vec3 at, float yaw, float pitch) {
	}

	private Theater() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Scene.TYPE, (payload, context) -> receive(context.client(), payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			tick = OFF;
			giveBack(client);
		});
		ClientTickEvents.END_CLIENT_TICK.register(Theater::tick);
	}

	private static void receive(Minecraft client, Payloads.Scene payload) {
		center = payload.center();
		if (payload.tick() == OFF) {
			tick = OFF;
			giveBack(client);
			if (client.gui.screen() instanceof CutsceneScreen) {
				client.gui.setScreen(null);
			}
		} else if (payload.tick() <= -100) {
			tick = BUILDING;
			built = Math.clamp((-100 - payload.tick()) / 100.0, 0.0, 1.0);
			lend(client);
			if (!(client.gui.screen() instanceof CutsceneScreen)) {
				client.gui.setScreen(new CutsceneScreen());
			}
		} else if (payload.tick() == WAITING) {
			tick = WAITING;
			lend(client);
			waited = 0;
			told = false;
			if (!(client.gui.screen() instanceof CutsceneScreen)) {
				client.gui.setScreen(new CutsceneScreen());
			}
		} else if (tick != OFF && (tick < 0 || Math.abs(tick - payload.tick()) > 4)) {
			tick = payload.tick();
		}
	}

	/** Only in a world of one's own: elsewhere the server decides how far anyone sees. The setting is not saved. */
	private static void lend(Minecraft client) {
		int now = client.options.renderDistance().get();
		if (ownView == 0 && client.hasSingleplayerServer() && now < VIEW) {
			ownView = now;
			client.options.renderDistance().set(Math.min(VIEW, now + LENT));
		}
	}

	private static void giveBack(Minecraft client) {
		if (ownView != 0) {
			client.options.renderDistance().set(ownView);
			ownView = 0;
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
		if (tick == BUILDING) {
			return;
		}
		if (tick == WAITING) {
			boolean drawn = client.levelExtractor.countRenderedSections() > 10 && client.levelRenderer.hasRenderedAllSections();
			if (!told && ++waited > 30 && (drawn || waited > 400)) {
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

	public static boolean building() {
		return tick == BUILDING;
	}

	/** How much of the village stands, from 0 to 1. */
	public static double built() {
		return built;
	}

	public static Vec3 center() {
		return center;
	}

	public static double time(float partial) {
		return tick + partial;
	}

	public static View view(float partial) {
		Script.View view = Script.camera(time(partial));
		Vec3 way = view.look().subtract(view.at());
		// Whoever cannot see that far is brought closer.
		double sees = 12.0 * Minecraft.getInstance().options.getEffectiveRenderDistance();
		double far = Math.hypot(way.x, way.z);
		Vec3 at = far > sees ? view.at().add(way.scale(1 - sees / far)) : view.at();
		return new View(center.add(at), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, far)));
	}
}
