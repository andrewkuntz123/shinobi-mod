package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** A visible wave of sound that rolls outward along the ground. Its edge matches the server's hit exactly. */
public record Toll(Vec3 origin, double radius) implements FxEffect {
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);

	@Override
	public double duration() {
		return 2.4;
	}

	@Override
	public void tick(double age, double before) {
		if (before < 0.7 && age >= 0.7) {
			ScreenShake.add(origin, 0.6, 34);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		Vec3 ground = origin.add(0, 0.08, 0);
		if (age < 0.7) {
			double k = age / 0.7;
			c.disc(FxSurface.BROKEN_RING, ground, X, Z, 5 - 3.5 * k, color(0x6BFFD0, k));
			c.sprite(FxSurface.GLOW, origin.add(0, 2, 0), 2.6 * k, color(0x2E9C86, k * 0.7));
			return;
		}
		double k = (age - 0.7) / 1.4;
		double r = radius * Math.min(1, k);
		double fade = 1 - ramp(k, 0.9, 1.2);
		c.band(FxSurface.FLOW, ground, r, 0, r + 0.35, 0.95, 48, 0, color(0x6BFFD0, fade), color(0xE4FFF8, fade * 0.8));
		c.band(FxSurface.BEAM, ground, r - 0.12, 0.02, r + 0.12, 0.02, 48, 0, color(0xFFFFFF, fade), color(0xFFFFFF, fade));
		for (int echo = 1; echo <= 3; echo++) {
			double e = r - echo * 1.3;
			if (e > 0.3) {
				c.band(FxSurface.FLOW, ground, e, 0, e + 0.2, 0.5 / echo, 36, 0, color(0x2E9C86, fade * 0.7 / echo), color(0x6BFFD0, 0));
			}
		}
	}
}
