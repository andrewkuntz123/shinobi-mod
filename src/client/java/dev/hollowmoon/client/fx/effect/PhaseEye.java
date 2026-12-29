package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** A great eye opens in the air behind its owner. Its pupil is the moon, as full as the phase they have reached. */
public record PhaseEye(Vec3 origin, Vec3 facing, int phase, long seed) implements FxEffect {
	private static final int SILVER = 0xDFF6FF;
	private static final int DEEP = 0x5FA8D8;
	private static final int GOLD = 0xFFE2A0;

	@Override
	public double duration() {
		return 2.2;
	}

	@Override
	public void tick(double age, double previousAge) {
		if (previousAge < 0.25 && age >= 0.25) {
			ScreenShake.add(origin, 0.3, 20);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double open = ramp(age, 0.1, 0.4);
		double fade = 1 - ramp(age, 1.4, 2.2);
		Vec3 flat = facing.multiply(1, 0, 1).lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : facing.multiply(1, 0, 1).normalize();
		Vec3 side = new Vec3(flat.z, 0, -flat.x);
		Vec3 up = new Vec3(0, 1, 0);
		Vec3 at = origin.add(0, 2.9, 0).subtract(flat.scale(1.3));
		double wide = 3.1;
		double tall = 1.55 * open;
		Vec3 lastTop = null;
		Vec3 lastLow = null;
		for (int i = 0; i <= 24; i++) {
			double k = i / 12.0 - 1;
			double lid = Math.pow(Math.cos(k * Math.PI / 2), 0.8);
			Vec3 top = at.add(side.scale(k * wide)).add(up.scale(lid * tall));
			Vec3 low = at.add(side.scale(k * wide)).subtract(up.scale(lid * tall * 0.82));
			if (lastTop != null) {
				c.beam(FxSurface.BEAM, lastTop, top, 0.13, 0.13, color(SILVER, fade), color(SILVER, fade));
				c.beam(FxSurface.BEAM, lastLow, low, 0.09, 0.09, color(DEEP, fade), color(DEEP, fade));
			}
			if (i % 3 == 0 && i > 0 && i < 24) {
				// Lashes drawn like strokes of a clock.
				Vec3 out = side.scale(k * 0.5).add(up).normalize();
				c.beam(FxSurface.BEAM, top.add(out.scale(0.15)), top.add(out.scale(0.15 + 0.6 * open * lid)), 0.06, 0, color(SILVER, fade * 0.8), color(DEEP, 0));
			}
			lastTop = top;
			lastLow = low;
		}
		double iris = 1.2 * open;
		c.disc(FxSurface.BROKEN_RING, at, side, up, iris * 1.25, color(DEEP, fade));
		c.disc(FxSurface.GLOW, at, side, up, iris * 1.9, color(DEEP, fade * 0.7));
		moon(c, at, side, up, iris * 0.62, fade);
		for (int i = 0; i < 12; i++) {
			double a = i * Math.TAU / 12 + age * 0.5;
			Vec3 ray = side.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
			c.beam(FxSurface.BEAM, at.add(ray.scale(iris * 0.74)), at.add(ray.scale(iris * (phase == 4 ? 1.35 : 0.98))), 0.045, 0.01, color(phase == 4 ? GOLD : SILVER, fade), color(DEEP, 0));
		}
		Vec3 ground = origin.add(0, 0.07, 0);
		c.disc(FxSurface.BROKEN_RING, ground, new Vec3(1, 0, 0), new Vec3(0, 0, 1), 3.4 * outExpo(age * 1.6), color(SILVER, fade));
		for (int i = 0; i < 18; i++) {
			double a = rand(seed, i) * Math.TAU;
			double r = 1.9 + rand(seed, i + 30) * 1.5;
			Vec3 p = origin.add(Math.cos(a) * r, age * (0.8 + rand(seed, i + 60)), Math.sin(a) * r);
			c.shard(p, up, 0.13, 0.04, age * 3 + i, color(SILVER, fade));
		}
	}

	/** The lit part of the disc, built from slices between the limb and the terminator. Totality leaves only the rim. */
	private void moon(FxCanvas c, Vec3 at, Vec3 side, Vec3 up, double r, double fade) {
		double terminator = switch (phase) {
			case 1 -> 0.55;
			case 2 -> 0;
			default -> -1;
		};
		if (phase == 4) {
			for (int i = 0; i < 3; i++) {
				c.disc(FxSurface.BROKEN_RING, at, side, up, r * (1.22 + i * 0.05), color(GOLD, fade));
			}
			return;
		}
		int slices = 14;
		for (int i = 0; i < slices; i++) {
			double y0 = -1 + 2.0 * i / slices;
			double y1 = -1 + 2.0 * (i + 1) / slices;
			double x0 = Math.sqrt(1 - y0 * y0);
			double x1 = Math.sqrt(Math.max(0, 1 - y1 * y1));
			Vec3 a = at.add(side.scale(x0 * terminator * r)).add(up.scale(y0 * r));
			Vec3 b = at.add(side.scale(x0 * r)).add(up.scale(y0 * r));
			Vec3 d = at.add(side.scale(x1 * terminator * r)).add(up.scale(y1 * r));
			Vec3 e = at.add(side.scale(x1 * r)).add(up.scale(y1 * r));
			for (int layer = 0; layer < 2; layer++) {
				c.quad(FxSurface.FACET, a, b, e, d, 0.3, 0.7, color(SILVER, fade), color(SILVER, fade));
			}
		}
	}
}
