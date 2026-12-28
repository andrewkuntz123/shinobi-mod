package dev.hollowmoon.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

public final class FxEngine {
	private static final int MAX_EFFECTS = 96;
	private static final double VIEW_RANGE = 160;
	private static final List<Active> ACTIVE = new ArrayList<>();
	private static final FxCanvas CANVAS = new FxCanvas();
	private static Object lastLevel;

	private FxEngine() {
	}

	private static final class Active {
		final FxEffect effect;
		int ticks;

		Active(FxEffect effect) {
			this.effect = effect;
		}
	}

	public static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(FxEngine::tick);
		LevelRenderEvents.COLLECT_SUBMITS.register(FxEngine::collect);
	}

	public static void play(FxEffect effect) {
		if (ACTIVE.size() >= MAX_EFFECTS) {
			ACTIVE.removeFirst();
		}
		ACTIVE.add(new Active(effect));
	}

	private static void tick(Minecraft client) {
		if (client.level != lastLevel) {
			lastLevel = client.level;
			ACTIVE.clear();
		}
		if (client.level == null || client.isPaused()) {
			return;
		}
		ScreenShake.tick();
		ACTIVE.removeIf(active -> {
			double before = active.ticks / 20.0;
			active.ticks++;
			active.effect.tick(active.ticks / 20.0, before);
			return active.ticks / 20.0 >= active.effect.duration();
		});
	}

	private static void collect(LevelSubmitContext context) {
		if (ACTIVE.isEmpty()) {
			return;
		}
		CameraRenderState camera = context.levelState().cameraRenderState;
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		CANVAS.begin(camera.pos, camera.orientation);
		for (Active active : ACTIVE) {
			Vec3 origin = active.effect.origin();
			if (origin.distanceToSqr(camera.pos) < VIEW_RANGE * VIEW_RANGE) {
				active.effect.draw(CANVAS, (active.ticks + partial) / 20.0);
			}
		}
		if (!CANVAS.isEmpty()) {
			context.submitNodeCollector().submitCustomGeometry(context.poseStack(), FxPipelines.CHAKRA, CANVAS::flush);
		}
	}
}
