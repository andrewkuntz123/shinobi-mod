package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Lantern dust. Falling on enemies it kindles; drifting to the caller it mends. */
public record MothDust(Vec3 origin, Vec3 target, boolean mending, long seed) implements FxEffect {
	private static final double LAND = 0.6;

	@Override
	public double duration() {
		return mending ? 1.3 : 1.7;
	}

	@Override
	public void draw(FxCanvas c, double age) {
		int tint = mending ? 0x9CFFC0 : 0xFFB04A;
		double fade = 1 - ramp(age, duration() - 0.6, duration());
		for (int i = 0; i < 46; i++) {
			double late = rand(seed, i) * 0.3;
			double t = Math.clamp((age - late) / LAND, 0.0, 1.0);
			Vec3 spread = onSphere(seed, i).multiply(1, 0.15, 1).scale(mending ? 0.7 : 4.2 * rand(seed, i + 90));
			Vec3 end = target.add(spread).add(0, mending ? 1 : 0.15, 0);
			Vec3 at = origin.lerp(end, t * t).add(Math.sin(age * 8 + i) * 0.25 * (1 - t), Math.sin(t * Math.PI) * 0.8, Math.cos(age * 7 + i) * 0.25 * (1 - t));
			c.sprite(FxSurface.GLOW, at, 0.17 + 0.1 * Math.sin(age * 20 + i), color(tint, fade));
			if (t < 1) {
				c.beam(FxSurface.BEAM, at, at.add(origin.subtract(end).normalize().scale(0.5)), 0.03, 0, color(0xFFF0C8, fade), color(tint, 0));
			}
		}
		double t = age - LAND;
		if (t > 0) {
			double burn = 1 - ramp(t, 0.1, 0.9);
			double r = (mending ? 1.6 : 4.6) * outExpo(t * 2.5);
			c.disc(FxSurface.BROKEN_RING, target.add(0, 0.08, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), r, color(tint, burn));
			if (!mending) {
				c.band(FxSurface.FLOW, target, r, 0, r * 0.8, 1.8 * burn, 28, age, color(0xFF7A2E, burn), color(tint, 0));
			}
		}
	}
}
