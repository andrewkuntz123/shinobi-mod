package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** A fire flower that opens layer by layer, then detonates petal by petal. */
public record CinderBloom(Vec3 origin, long seed) implements FxEffect {
	private static final int GOLD = 0xFFC247;
	private static final int CRIMSON = 0xFF2B1F;
	private static final int PETALS = 8;

	@Override
	public double duration() {
		return 4.0;
	}

	@Override
	public void tick(double age, double before) {
		for (int i = 0; i < PETALS; i++) {
			double at = 1.6 + i * 0.13;
			if (before < at && age >= at) {
				ScreenShake.add(origin, 0.35, 45);
			}
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		Vec3 heart = origin.add(0, 1.2, 0);
		double open = ramp(age, 0.1, 1.4);
		double gone = 1 - ramp(age, 2.6, 3.4);
		c.sprite(FxSurface.GLOW, heart, 1.5 + 4 * open, color(CRIMSON, 0.4 * gone));
		c.sprite(FxSurface.GLOW, heart, 1.0 + 0.4 * open, color(GOLD, 0.7 * gone));
		for (int layer = 0; layer < 3; layer++) {
			double tilt = open * (0.35 + layer * 0.42);
			double length = (2.4 + layer * 1.3) * ramp(age, layer * 0.18, 0.9 + layer * 0.18);
			for (int i = 0; i < PETALS; i++) {
				double blast = age - (1.6 + i * 0.13);
				if (blast < 0) {
					petal(c, heart, i * Math.TAU / PETALS + layer * 0.39 + age * 0.25, tilt, length, 1 - layer * 0.18);
				}
			}
		}
		for (int i = 0; i < PETALS; i++) {
			double t = age - (1.6 + i * 0.13);
			if (t > 0 && t < 1.3) {
				double a = i * Math.TAU / PETALS + 0.4;
				Vec3 at = heart.add(Math.cos(a) * 3.8, 0.6, Math.sin(a) * 3.8);
				double fade = 1 - t / 1.3;
				c.sprite(FxSurface.GLOW, at, 5.5 * outExpo(t * 3), color(GOLD, fade * fade));
				c.sprite(FxSurface.BROKEN_RING, at, 5 * outExpo(t * 2), color(CRIMSON, fade));
				for (int k = 0; k < 9; k++) {
					Vec3 dir = onSphere(seed + i, k);
					double d = 5 * outExpo(t * 1.4);
					Vec3 tip = at.add(dir.scale(d)).add(0, t * 1.5, 0);
					c.beam(FxSurface.FLOW, at.add(dir.scale(d * 0.35)), tip, 0.75 * fade, 0.1, color(GOLD, fade), color(CRIMSON, 0));
				}
			}
		}
		for (int i = 0; i < 40; i++) {
			double life = (age * 0.6 + rand(seed, i)) % 1;
			double a = rand(seed, i + 60) * Math.TAU + life * 3;
			double r = rand(seed, i + 120) * 5 * open;
			c.sprite(FxSurface.GLOW, origin.add(Math.cos(a) * r, life * 7, Math.sin(a) * r), 0.22, color(GOLD, (1 - life) * open * (1 - ramp(age, 3, 4))));
		}
	}

	private static void petal(FxCanvas c, Vec3 heart, double angle, double tilt, double length, double alpha) {
		Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
		Vec3 side = new Vec3(-Math.sin(angle), 0, Math.cos(angle));
		Vec3 prev = heart;
		double prevWidth = 0.1;
		for (int s = 1; s <= 6; s++) {
			double k = s / 6.0;
			double bend = tilt * (0.5 + k);
			Vec3 next = prev.add(out.scale(Math.sin(bend) * length / 6)).add(0, Math.cos(bend) * length / 6, 0);
			double width = 0.95 * Math.sin(Math.PI * Math.min(0.97, 0.08 + k * 0.92));
			Vec3 w0 = side.scale(prevWidth);
			Vec3 w1 = side.scale(width);
			c.quad(FxSurface.FLOW, prev.subtract(w0), prev.add(w0), next.add(w1), next.subtract(w1), (s - 1) * 0.35, s * 0.35, color(GOLD, alpha), color(CRIMSON, alpha));
			c.beam(FxSurface.BEAM, prev.add(w0), next.add(w1), 0.06, 0.06, color(GOLD, alpha), color(GOLD, alpha));
			c.beam(FxSurface.BEAM, prev.subtract(w0), next.subtract(w1), 0.06, 0.06, color(GOLD, alpha), color(GOLD, alpha));
			prev = next;
			prevWidth = width;
		}
	}
}
