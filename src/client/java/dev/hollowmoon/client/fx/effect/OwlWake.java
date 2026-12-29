package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** The seal lets go: feathers rush inward, an egg of light closes, and it breaks. Backwards, softly, when she is folded away. */
public record OwlWake(Vec3 origin, Vec3 facing, boolean rest, long seed) implements FxEffect {
	private static final double BREAK = 0.8;
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);
	private static final Vec3 UP = new Vec3(0, 1, 0);

	@Override
	public double duration() {
		return rest ? 1.6 : 3;
	}

	@Override
	public void tick(double age, double before) {
		if (!rest && age < BREAK) {
			ScreenShake.add(origin, 0.08, 30);
		}
		if (!rest && before < BREAK && age >= BREAK) {
			ScreenShake.add(origin, 1, 60);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		Vec3 core = origin.add(0, 1.4, 0);
		if (rest) {
			double fade = 1 - ramp(age, 0.2, 1.6);
			for (int i = 0; i < 70; i++) {
				Vec3 n = onSphere(seed, i);
				double fall = age * (1 + rand(seed, i + 90));
				Vec3 at = core.add(n.scale(1 + 2.6 * outExpo(age))).add(0, 1 - fall * 1.6, 0);
				Vec3 way = new Vec3(Math.cos(age * 3 + i), -0.6, Math.sin(age * 3 + i)).normalize();
				c.feather(at, way, way.cross(UP).normalize(), 0.7, 0.2, color(Owl.SNOW, fade), color(Owl.DUSK, fade));
			}
			c.sprite(FxSurface.GLOW, core, 3, color(Owl.SNOW, fade * 0.5));
			return;
		}
		if (age < BREAK) {
			double k = age / BREAK;
			for (int i = 0; i < 110; i++) {
				Vec3 n = onSphere(seed, i);
				double r = 0.9 + 9 * Math.pow(1 - Math.min(1, k * (0.8 + 0.5 * rand(seed, i + 200))), 2);
				double turn = age * 6 + r * 0.25;
				Vec3 spun = new Vec3(n.x * Math.cos(turn) - n.z * Math.sin(turn), n.y, n.x * Math.sin(turn) + n.z * Math.cos(turn));
				Vec3 way = spun.scale(-1).add(new Vec3(-spun.z, 0, spun.x)).normalize();
				c.feather(core.add(spun.scale(r)), way, way.cross(UP.add(0.01, 0, 0)).normalize(), 0.9, 0.26, color(Owl.SNOW, k), color(Owl.DUSK, k * 0.4));
			}
			c.ball(FxSurface.FACET, core, 1.5 * ramp(k, 0.4, 1), 8, 14, age, color(Owl.SNOW, k * 0.7), color(Owl.DUSK, k * 0.7));
			c.disc(FxSurface.BROKEN_RING, origin.add(0, 0.07, 0), X, Z, 5 * k, color(Owl.GOLD, k));
			return;
		}
		double t = age - BREAK;
		double fade = 1 - ramp(t, 0.5, 2.1);
		c.sprite(FxSurface.GLOW, core.add(0, 2, 0), 11 * (0.4 + outExpo(t * 2)), color(Owl.SNOW, Math.max(0, 1 - t * 3) * 0.8));
		for (int i = 0; i < 3; i++) {
			double w = t - i * 0.12;
			if (w > 0) {
				double r = 15 * outExpo(w * 0.8) * (1 - i * 0.2);
				double a = Math.max(0, 1 - w * 0.9);
				c.band(FxSurface.FLOW, origin.add(0, 0.1, 0), r, 0, r + 1.4, 2.6 * a, 44, i, color(i == 1 ? Owl.GOLD : Owl.SNOW, a), color(Owl.DEEP, 0));
			}
		}
		// Two enormous wings open once, taller than the owl herself.
		Vec3 out = facing.cross(UP).normalize();
		double open = outExpo(t * 1.7);
		for (int s = -1; s <= 1; s += 2) {
			Owl.wing(c, core.add(0, 2.4, 0).subtract(facing.scale(1.4)), facing, out.scale(s), 13, -0.4 + 1.5 * open, 0.3 + 0.8 * open, fade * 0.65);
		}
		for (int i = 0; i < 90; i++) {
			Vec3 n = onSphere(seed + 3, i);
			double go = (5 + 9 * rand(seed, i + 300)) * (1 - Math.exp(-t * 2.2)) / 1.4;
			Vec3 at = core.add(n.x * go, Math.abs(n.y) * go * 0.9 - t * t * 0.9, n.z * go);
			Vec3 way = n.add(Math.sin(t * 5 + i) * 0.6, 0.2, Math.cos(t * 5 + i) * 0.6).normalize();
			c.feather(at, way, way.cross(UP).normalize(), 0.95, 0.27, color(i % 7 == 0 ? Owl.GOLD : Owl.SNOW, fade), color(Owl.DUSK, fade));
		}
	}
}
