package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** A festival toy, nine blocks across. It unfolds, spins until it sings, and rolls away through everybody. */
public record HeavenPinwheel(Vec3 origin, Vec3 look, long seed) implements FxEffect {
	private static final double SIZE = 4.6;
	private static final int[] PAPER = {0x7CFFD0, 0xFFE58A, 0xFF8FB4, 0x8FC7FF, 0x7CFFD0, 0xFFE58A, 0xFF8FB4, 0x8FC7FF};
	private static final Vec3 UP = new Vec3(0, 1, 0);

	@Override
	public double duration() {
		return 3.6;
	}

	@Override
	public void tick(double age, double before) {
		if (age > 0.35 && age < 2.9) {
			ScreenShake.add(origin.add(look.scale(roll(age))), 0.09, 26);
		}
	}

	private static double roll(double age) {
		return Math.clamp((age - 0.4) / 2.4, 0, 1) * 27;
	}

	@Override
	public void draw(FxCanvas c, double age) {
		Vec3 way = new Vec3(look.x, 0, look.z).normalize();
		Vec3 side = way.cross(UP).normalize();
		double open = outExpo(age * 2.2);
		double fade = 1 - ramp(age, 2.9, 3.6);
		double far = roll(age);
		Vec3 hub = origin.add(way.scale(far)).add(0, SIZE * 1.08, 0);
		double turn = -(far / SIZE) - age * 7;
		for (int layer = 0; layer < 2; layer++) {
			// Two wheels on one stick, turning against each other a little apart.
			Vec3 at = hub.add(side.scale(layer == 0 ? 0.35 : -0.35));
			double spin = layer == 0 ? turn : turn * 0.8 + 0.4;
			for (int i = 0; i < 8; i++) {
				double a = spin + i * Math.TAU / 8;
				Vec3 n = way.scale(Math.cos(a)).add(UP.scale(Math.sin(a)));
				Vec3 m = way.scale(Math.cos(a + 0.72)).add(UP.scale(Math.sin(a + 0.72)));
				Vec3 q = way.scale(Math.cos(a + 0.36)).add(UP.scale(Math.sin(a + 0.36)));
				double r = SIZE * open * (layer == 0 ? 1 : 0.72);
				// A folded sail: flat half, then the corner tucked back to the pin.
				c.quad(FxSurface.FLOW, at, at.add(n.scale(r * 0.5)).add(side.scale(0.5)), at.add(m.scale(r * 0.98)), at.add(n.scale(r)), color(PAPER[i], fade * 0.3), color(PAPER[i], fade * 0.95));
				c.quad(FxSurface.FACET, at, at.add(q.scale(r * 0.42)).add(side.scale(0.65)), at.add(q.scale(r * 0.8)).add(side.scale(0.4)), at.add(n.scale(r * 0.95)), color(PAPER[i], fade * 0.2), color(PAPER[(i + 1) % 8], fade * 0.6));
				c.beam(FxSurface.BEAM, at.add(n.scale(r * 0.2)), at.add(n.scale(r * 1.04)), 0.05, 0.12, color(0xFFFFFF, fade), color(PAPER[i], fade));
				// Curved streaks peeling off the rim.
				Vec3 last = at.add(n.scale(r));
				for (int s = 1; s <= 7; s++) {
					double b = a + s * 0.13;
					Vec3 next = at.add(way.scale(Math.cos(b) * r * (1 + s * 0.025))).add(UP.scale(Math.sin(b) * r * (1 + s * 0.025)));
					c.beam(FxSurface.BEAM, last, next, 0.2 * (1 - s / 8.0), 0.2 * (1 - (s + 1) / 8.0), color(PAPER[i], fade * (1 - s / 8.0)), color(PAPER[i], fade * (1 - (s + 1) / 8.0)));
					last = next;
				}
			}
			c.disc(FxSurface.BROKEN_RING, at, way, UP, SIZE * open * 1.32, color(layer == 0 ? 0xFFFFFF : 0x7CFFD0, fade * 0.8));
		}
		c.sprite(FxSurface.GLOW, hub, 0.8, color(0xFFFFFF, fade * 0.7));
		c.sprite(FxSurface.GLOW, hub, SIZE * 1.5, color(0x7CFFD0, fade * 0.2));
		// Wind torn along behind it, close to the ground, and petals of paper in the wake.
		for (int i = 0; i < 26; i++) {
			double back = rand(seed, i) * Math.min(far, 14);
			double x = (rand(seed, i + 50) - 0.5) * 7;
			double h = 0.3 + rand(seed, i + 100) * 6;
			Vec3 at = hub.subtract(0, SIZE * 0.98, 0).subtract(way.scale(back)).add(side.scale(x)).add(0, h, 0);
			c.beam(FxSurface.BEAM, at, at.subtract(way.scale(3 + 3 * rand(seed, i + 150))), 0.09, 0.01, color(0xD8FFF2, fade * 0.8), color(0x7CFFD0, 0));
		}
		for (int i = 0; i < 70; i++) {
			double at0 = rand(seed, i + 300) * 27;
			double t = far - at0;
			if (t < 0) {
				continue;
			}
			double life = Math.min(1, t / 13);
			double a = rand(seed, i + 400) * Math.TAU + age * 5;
			double r = 0.8 + life * 4;
			Vec3 p = origin.add(way.scale(at0 + life * 4)).add(side.scale(Math.cos(a) * r)).add(0, 0.6 + Math.abs(Math.sin(a * 0.5)) * 5 * Math.sin(life * Math.PI), 0);
			Vec3 dir = new Vec3(Math.cos(a * 2), Math.sin(age * 9 + i), Math.sin(a * 2)).normalize();
			c.quad(FxSurface.FACET, p, p.add(dir.scale(0.34)), p.add(dir.scale(0.34)).add(side.scale(0.3)), p.add(side.scale(0.3)), color(PAPER[i % 8], fade * (1 - life)), color(PAPER[i % 8], fade * (1 - life)));
		}
		c.beam(FxSurface.FLOW, origin.add(0, 0.08, 0), origin.add(way.scale(far)).add(0, 0.08, 0), 0.4, 1.4, color(0x7CFFD0, 0), color(0xFFFFFF, fade * 0.8));
	}
}
