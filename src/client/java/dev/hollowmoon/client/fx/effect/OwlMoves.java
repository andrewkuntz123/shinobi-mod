package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** What she does when she is loose: a foot the size of a cart, a storm of quills, and a silence. */
public final class OwlMoves {
	private static final Vec3 UP = new Vec3(0, 1, 0);
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);

	private OwlMoves() {
	}

	/** Four talons of light come down together and close. */
	public record Talons(Vec3 origin, Vec3 facing, long seed) implements FxEffect {
		private static final double HIT = 0.45;

		@Override
		public double duration() {
			return 1.8;
		}

		@Override
		public void tick(double age, double before) {
			if (before < HIT && age >= HIT) {
				ScreenShake.add(origin, 0.75, 34);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double down = Math.pow(Math.min(1, age / HIT), 3);
			double t = Math.max(0, age - HIT);
			double fade = 1 - ramp(t, 0.3, 1.3);
			double squeeze = ramp(t, 0, 0.18);
			Vec3 palm = origin.add(0, 18 - 13.6 * down, 0);
			// A feathered leg reaching out of the dark.
			c.beam(FxSurface.FLOW, palm.add(0, 13, 0), palm, 2.4, 1.3, color(Owl.DUSK, 0), color(Owl.SNOW, fade * 0.8));
			for (int i = 0; i < 24; i++) {
				double a = i * 2.4;
				Vec3 n = new Vec3(Math.cos(a), 0, Math.sin(a));
				Vec3 way = n.scale(0.35).add(0, -1, 0).normalize();
				c.feather(palm.add(n.scale(0.7)).add(0, 1.6 + i * 0.36, 0), way, n.cross(UP), 2.6, 0.8, color(Owl.SNOW, fade * (1 - i / 30.0)), color(Owl.DUSK, fade * (1 - i / 30.0)));
			}
			c.sprite(FxSurface.GLOW, palm, 3.6, color(Owl.DUSK, fade * 0.6));
			for (int i = 0; i < 4; i++) {
				double a = i * Math.TAU / 4 + 0.6;
				Vec3 n = new Vec3(Math.cos(a), 0, Math.sin(a));
				Vec3 knee = palm.add(n.scale(5.4 - 1.4 * squeeze)).add(0, 0.7, 0);
				Vec3 joint = palm.add(n.scale(5.6 - 2.6 * squeeze)).add(0, -2, 0);
				Vec3 tip = palm.add(n.scale(4 - 3 * squeeze)).add(0, -4.5, 0);
				c.beam(FxSurface.FLOW, palm, knee, 1.1, 0.95, color(Owl.DUSK, fade), color(Owl.SNOW, fade));
				c.beam(FxSurface.BEAM, palm, knee, 0.35, 0.3, color(Owl.SNOW, fade), color(Owl.GOLD, fade));
				c.sprite(FxSurface.GLOW, knee, 1.4, color(Owl.GOLD, fade * 0.7));
				c.beam(FxSurface.BEAM, knee, joint, 0.95, 0.8, color(Owl.GOLD, fade), color(Owl.GOLD, fade));
				c.beam(FxSurface.BEAM, joint, tip, 0.8, 0.02, color(Owl.GOLD, fade), color(0xFFFFFF, fade));
				if (t > 0) {
					// The furrow each one leaves.
					Vec3 g = origin.add(0, 0.08, 0);
					c.beam(FxSurface.BEAM, g.add(n.scale(6 * outExpo(t * 5))), g.add(n.scale(0.6)), 0.05, 0.5, color(Owl.GOLD, fade), color(0xFFFFFF, fade));
				}
			}
			if (t > 0) {
				double r = 9 * outExpo(t * 1.7);
				c.band(FxSurface.FLOW, origin.add(0, 0.1, 0), r, 0, r + 1.1, 1.9 * fade, 36, 0, color(Owl.SNOW, fade), color(Owl.DEEP, 0));
				c.sprite(FxSurface.GLOW, origin.add(0, 1, 0), 7, color(Owl.SNOW, Math.max(0, 1 - t * 4)));
				for (int i = 0; i < 30; i++) {
					Vec3 n = onSphere(seed, i);
					Vec3 at = origin.add(n.x * 8 * t, Math.abs(n.y) * 9 * t - 6 * t * t + 0.4, n.z * 8 * t);
					c.feather(at, n, n.cross(UP).normalize(), 0.8, 0.24, color(Owl.SNOW, fade), color(Owl.DUSK, fade));
				}
			}
		}
	}

	/** Eight volleys of quills from two rows of wheels. */
	public record Quills(Vec3 origin, Vec3 look, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 2.3;
		}

		@Override
		public void tick(double age, double before) {
			if (age > 0.2 && age < 1.4) {
				ScreenShake.add(origin, 0.05, 20);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			Vec3 way = look.normalize();
			Vec3 out = way.cross(UP).normalize();
			Vec3 up = out.cross(way).normalize();
			double fade = 1 - ramp(age, 1.6, 2.3);
			for (int s = -1; s <= 1; s += 2) {
				Vec3 wheel = origin.add(out.scale(3.1 * s)).add(up.scale(1.2)).add(way.scale(0.8));
				double open = outExpo(age * 4);
				c.disc(FxSurface.BROKEN_RING, wheel, out, up, 2.3 * open, color(Owl.GOLD, fade));
				for (int i = 0; i < 20; i++) {
					double a = i * Math.TAU / 20 + age * 5 * s;
					Vec3 n = out.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
					c.feather(wheel.add(n.scale(0.5)), n, n.cross(way), 1.7 * open, 0.4, color(Owl.SNOW, fade), color(Owl.DUSK, fade));
				}
			}
			for (int i = 0; i < 190; i++) {
				double born = 0.15 + i / 190.0 * 1.25;
				double t = age - born;
				if (t < 0 || t > 0.62) {
					continue;
				}
				int s = i % 2 * 2 - 1;
				Vec3 from = origin.add(out.scale((3.1 + (rand(seed, i) - 0.5) * 2.6) * s)).add(up.scale(1.2 + (rand(seed, i + 200) - 0.5) * 2.6));
				Vec3 to = origin.add(way.scale(28)).add(out.scale((rand(seed, i + 400) - 0.5) * 17)).add(up.scale((rand(seed, i + 600) - 0.45) * 9 - 1.2));
				Vec3 dir = to.subtract(from).normalize();
				Vec3 at = from.lerp(to, t / 0.62);
				c.feather(at, dir, dir.cross(up).normalize(), 1.7, 0.3, color(Owl.SNOW, 1), color(0xFFFFFF, 1));
				c.beam(FxSurface.BEAM, at, at.subtract(dir.scale(4)), 0.1, 0.01, color(i % 6 == 0 ? Owl.GOLD : Owl.DUSK, 0.9), color(Owl.DEEP, 0));
			}
		}
	}

	/** A dome goes up and nothing moves. Down hangs in the air. Then the dome is gone, all at once. */
	public record Hush(Vec3 origin, long seed) implements FxEffect {
		private static final double END = 2.4;

		@Override
		public double duration() {
			return 3.2;
		}

		@Override
		public void tick(double age, double before) {
			if (before < END && age >= END) {
				ScreenShake.add(origin, 0.8, 40);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double grow = outExpo(age * 2.4);
			double t = Math.max(0, age - END);
			double fade = 1 - ramp(t, 0, 0.75);
			double r = 16 * grow * (1 - 0.25 * ramp(t, 0, 0.12)) + 14 * ramp(t, 0.12, 0.8);
			c.ball(FxSurface.FACET, origin, r, 12, 30, 0, color(Owl.DUSK, fade * 0.24), color(Owl.DEEP, fade * 0.3));
			for (int i = 0; i < 4; i++) {
				double h = -0.35 + i * 0.36;
				double w = Math.sqrt(Math.max(0, 1 - h * h)) * r;
				c.disc(FxSurface.BROKEN_RING, origin.add(0, h * r, 0), i % 2 == 0 ? X : Z, i % 2 == 0 ? Z : X, w * 1.21, color(i == 1 ? Owl.GOLD : Owl.SNOW, fade));
			}
			// Two closed eyes over the middle, as wide as a house.
			double shut = ramp(age, 0.3, 0.7) * fade;
			for (int s = -1; s <= 1; s += 2) {
				Vec3 last = null;
				for (int i = 0; i <= 14; i++) {
					double k = i / 14.0 * Math.PI;
					Vec3 p = origin.add(s * 3 + Math.cos(k) * 2.1, 8 - Math.sin(k) * 1.1, 0);
					if (last != null) {
						c.beam(FxSurface.BEAM, last, p, 0.14, 0.14, color(Owl.GOLD, shut), color(Owl.GOLD, shut));
					}
					if (i % 2 == 0) {
						c.beam(FxSurface.BEAM, p, p.add(Math.cos(k) * 0.5, -0.7, 0), 0.1, 0.01, color(Owl.GOLD, shut), color(Owl.SNOW, 0));
					}
					last = p;
				}
			}
			for (int i = 0; i < 150; i++) {
				Vec3 n = onSphere(seed, i);
				double far = (0.25 + 0.7 * rand(seed, i + 500)) * r;
				if (far < 3) {
					continue;
				}
				Vec3 way = onSphere(seed + 5, i);
				c.feather(origin.add(n.scale(far)), way, way.cross(UP).normalize(), 0.8, 0.24, color(Owl.SNOW, fade * 0.95), color(Owl.DUSK, fade));
			}
			if (t > 0) {
				c.sprite(FxSurface.GLOW, origin, 9, color(Owl.SNOW, Math.max(0, 0.8 - t * 3)));
			}
		}
	}
}
