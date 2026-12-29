package dev.hollowmoon.client.fx;

import dev.hollowmoon.client.config.VisualConfig;
import dev.hollowmoon.client.fx.effect.People;
import dev.hollowmoon.client.story.Theater;
import dev.hollowmoon.moon.InnerMoon;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

public final class FxEngine {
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
		if (ACTIVE.size() >= VisualConfig.get().maxEffects) {
			ACTIVE.removeFirst();
		}
		ACTIVE.add(new Active(effect));
	}

	/** Ends matching effects at once. */
	public static void drop(Predicate<FxEffect> which) {
		ACTIVE.removeIf(active -> which.test(active.effect));
	}

	/** How many effects are playing right now. */
	public static int activeCount() {
		return ACTIVE.size();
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
		CameraRenderState camera = context.levelState().cameraRenderState;
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		// In the moon the marks on the ground are the fight, so a short effect distance must not hide them.
		boolean must = Theater.playing() || Minecraft.getInstance().level.dimension() == InnerMoon.KEY;
		double range = must ? 500 : VisualConfig.get().effectDistance;
		CANVAS.begin(camera.pos, camera.orientation);
		for (Active active : ACTIVE) {
			Vec3 origin = active.effect.origin();
			double seen = Math.max(range, active.effect.reach());
			if (origin.distanceToSqr(camera.pos) < seen * seen) {
				active.effect.draw(CANVAS, (active.ticks + partial) / 20.0);
			}
		}
		People.draw(CANVAS, partial);
		if (!CANVAS.isEmpty()) {
			context.submitNodeCollector().submitCustomGeometry(context.poseStack(), FxPipelines.CHAKRA, CANVAS::flush);
		}
	}
}
