package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Twin ribbons of water spiral out, wrap the target, and wring it tight. */
public record Coilwave(Vec3 origin, Vec3 target, long seed) implements FxEffect {
	private static final int TEAL = 0x1FC7C0;
	private static final int PEARL = 0xE4FFF8;

	@Override
	public double duration() {
		return 1.7;
	}

	@Override
	public void tick(double age, double before) {
		if (before < 0.3 && age >= 0.3) {
			ScreenShake.add(target, 0.3, 26);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		Vec3 along = target.subtract(origin);
		Vec3 dir = along.normalize();
		Vec3 x = dir.cross(Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
		Vec3 y = dir.cross(x);
		double reach = outExpo(age / 0.3 * 0.8);
		double fade = 1 - ramp(age, 0.9, 1.7);
		double turns = Math.max(2, along.length() * 0.28) * Math.TAU;
		int steps = 48;
		for (int ribbon = 0; ribbon < 3; ribbon++) {
			double phase = ribbon * Math.TAU / 3 - age * 11;
			Vec3 prev = null;
			for (int i = 0; i <= steps; i++) {
				double k = i / (double) steps * reach;
				double r = 0.25 + 0.75 * Math.sin(Math.PI * Math.min(1, k * 0.9 + 0.1));
				double a = phase + k * turns;
				Vec3 p = origin.add(along.scale(k)).add(x.scale(Math.cos(a) * r)).add(y.scale(Math.sin(a) * r));
				if (prev != null) {
					c.beam(FxSurface.FLOW, prev, p, 0.36, 0.36, color(TEAL, fade), color(TEAL, fade));
					c.beam(FxSurface.BEAM, prev, p, 0.05, 0.05, color(PEARL, fade), color(PEARL, fade));
				}
				prev = p;
			}
		}
		if (age < 0.3) {
			return;
		}
		double t = age - 0.3;
		double squeeze = 1.9 - 0.9 * ramp(t, 0, 0.7);
		for (int coil = 0; coil < 4; coil++) {
			double h = -1.1 + coil * 0.7;
			c.band(FxSurface.FLOW, target, squeeze, h, squeeze * 0.94, h + 0.42, 24, age * (coil % 2 == 0 ? 7 : -7), color(TEAL, fade), color(PEARL, fade));
		}
		c.band(FxSurface.FLOW, target.add(0, -1, 0), 1 + 4 * outExpo(t * 1.5), 0, 1.4 + 4.6 * outExpo(t * 1.5), 1.1, 32, 0, color(TEAL, fade), color(PEARL, 0));
		for (int i = 0; i < 26; i++) {
			Vec3 v = onSphere(seed, i).multiply(3.4, 0, 3.4);
			Vec3 p = target.add(v.scale(t)).add(0, (2.5 + rand(seed, i) * 3) * t - 5 * t * t, 0);
			c.sprite(FxSurface.GLOW, p, 0.16, color(PEARL, fade));
		}
	}
}
