package dev.hollowmoon.client.fx;

import dev.hollowmoon.client.config.VisualConfig;
import dev.hollowmoon.client.ui.ScreenFx;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Distance-scaled camera trauma. Squared on use so small hits stay subtle. */
public final class ScreenShake {
	private static double trauma;

	private ScreenShake() {
	}

	public static void add(Vec3 source, double amount, double range) {
		Vec3 viewer = Minecraft.getInstance().gameRenderer.mainCamera().position();
		double near = 1 - Math.min(1, source.distanceTo(viewer) / range);
		trauma = Math.min(1, trauma + amount * near);
		if (amount * near > 0.5) {
			ScreenFx.impact();
		}
	}

	static void tick() {
		trauma = Math.max(0, trauma - 0.045);
	}

	public static float angle(double time, int axis) {
		double wave = Math.sin(time * 47 + axis * 1.9) * 0.6 + Math.sin(time * 83 + axis * 4.1) * 0.4;
		return (float) (trauma * trauma * wave * 3.5 * VisualConfig.get().screenShake);
	}
}
