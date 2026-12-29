package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;
import static dev.hollowmoon.client.fx.effect.MawFight.hue;

import dev.hollowmoon.client.fx.*;
import dev.hollowmoon.story.Script;
import net.minecraft.world.phys.Vec3;

/** Everything that glows on the night of the attack, and in the rebuilding after it. Sizes are in whole houses. */
public final class Maw {
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Y = new Vec3(0, 1, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);
	static final int PALE = 0xE2ECFF;
	static final int COLD = 0x7FC8FF;
	static final int VOID = 0x7A4BFF;
	static final int WARM = 0xFFE2A0;

	private Maw() {
	}

	static void wave(FxCanvas c, Vec3 at, double t, double reach, double high, int tint) {
		for (int i = 0; i < 3; i++) {
			double w = t - i * 0.13;
			if (w > 0 && w < 2) {
				double r = reach * outExpo(w * 0.8) * (1 - i * 0.22);
				double a = 1 - w / 2;
				c.band(FxSurface.FLOW, at.add(0, 0.2, 0), r, 0, r + reach * 0.09, high * a, 56, i, color(i == 1 ? PALE : tint, a), color(tint, 0));
			}
		}
	}

	static void splinters(FxCanvas c, Vec3 at, long seed, int count, double t, double speed, double size, int tint, double alpha) {
		for (int i = 0; i < count; i++) {
			Vec3 n = onSphere(seed, i);
			double go = speed * (0.5 + rand(seed, i + 400)) * (1 - Math.exp(-t * 1.9));
			Vec3 p = at.add(n.x * go, Math.abs(n.y) * go * 0.9 - 5 * t * t, n.z * go);
			c.shard(p, n.add(Math.sin(t * 4 + i) * 0.7, 0.2, 0), size * (0.5 + rand(seed, i + 900)), size * 0.28, t * 5 + i, color(i % 3 == 0 ? PALE : tint, alpha * c.clear(p, 5)));
		}
	}

	/** The sky opens: rings turn against each other round a hole, and light falls out of it. */
	public record Rift(Vec3 origin, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 7.5;
		}

		@Override
		public void tick(double age, double before) {
			if (before < 0.7 && age >= 0.7) {
				ScreenShake.add(origin, 0.7, 260);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double open = outExpo(Math.max(0, age - 0.6) * 1.1);
			double fade = 1 - ramp(age, 5.6, 7.5);
			if (age < 0.9) {
				// A crack first, thin as a hair and very bright.
				double k = ramp(age, 0, 0.6);
				for (int i = 0; i < 9; i++) {
					double a = i * Math.TAU / 9 + rand(seed, i);
					Vec3 from = origin;
					for (int j = 0; j < 4; j++) {
						a += (rand(seed, i * 7 + j) - 0.5) * 1.1;
						Vec3 to = from.add(Math.cos(a) * 5 * k, 0, Math.sin(a) * 5 * k);
						c.beam(FxSurface.BEAM, from, to, 0.5, 0.35, color(PALE, 1), color(COLD, 1));
						from = to;
					}
				}
			}
			double r = 17 * open;
			c.sprite(FxSurface.GLOW, origin, 34 * open, color(VOID, 0.55 * fade));
			for (int i = 0; i < 5; i++) {
				double turn = age * (i % 2 == 0 ? 0.7 : -0.5) + i;
				Vec3 a = new Vec3(Math.cos(turn), 0.06 * i, Math.sin(turn)).normalize();
				Vec3 b = new Vec3(-Math.sin(turn), 0, Math.cos(turn));
				c.disc(FxSurface.BROKEN_RING, origin.add(0, -i * 0.8, 0), a, b, r * (1.25 - i * 0.12), color(i % 2 == 0 ? PALE : VOID, 0.95 * fade));
			}
			c.band(FxSurface.FLOW, origin, r * 0.95, 0, r * 0.55, -16 * open, 48, age, color(COLD, 0.8 * fade), color(VOID, 0));
			// Light, all the way to the ground.
			c.beam(FxSurface.BEAM, origin, origin.add(0, -66, 0), 10 * open, 15 * open, color(VOID, 0.5 * fade), color(COLD, 0));
			for (int i = 0; i < 46; i++) {
				double a = rand(seed, i) * Math.TAU + age * 0.5;
				double d = r * (0.85 + 0.55 * rand(seed, i + 60));
				double y = -3 + 8 * rand(seed, i + 120) - Math.max(0, age - 1) * 2.5 * rand(seed, i + 180);
				c.shard(origin.add(Math.cos(a) * d, y, Math.sin(a) * d), onSphere(seed, i + 9), 1.3 + 2 * rand(seed, i + 240), 0.6, age + i, color(i % 3 == 0 ? WARM : PALE, 0.9 * open * fade));
			}
		}
	}

	public record Step(Vec3 origin) implements FxEffect {
		@Override
		public double duration() {
			return 0.9;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 0.28, 150);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double r = 11 * outExpo(age * 1.6);
			c.band(FxSurface.FLOW, origin.add(0, 0.3, 0), r, 0, r + 1.4, 2 * (1 - age / 0.9), 40, 0, color(COLD, 0.6 * (1 - age / 0.9)), color(VOID, 0));
		}
	}

	public record Land(Vec3 origin, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 2.4;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 1, 260);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double fade = 1 - ramp(age, 0.5, 2.4);
			wave(c, origin, age, 46, 9, VOID);
			c.sprite(FxSurface.GLOW, origin.add(0, 5, 0), 30 * outExpo(age * 3), color(PALE, Math.max(0, 1 - age * 2.6)));
			for (int i = 0; i < 18; i++) {
				double a = i * Math.TAU / 18 + rand(seed, i) * 0.3;
				double reach = (14 + 20 * rand(seed, i + 40)) * outExpo(age * 2);
				Vec3 from = origin.add(0, 0.25, 0);
				c.beam(FxSurface.BEAM, from, from.add(Math.cos(a) * reach, 0, Math.sin(a) * reach), 0.9, 0.1, color(PALE, fade), color(VOID, fade * 0.4));
			}
			splinters(c, origin.add(0, 2, 0), seed, 70, age, 30, 2, COLD, fade);
		}
	}

	public record Roar(Vec3 origin, Vec3 facing) implements FxEffect {
		@Override
		public double duration() {
			return 2.6;
		}

		@Override
		public void tick(double age, double before) {
			if (age < 2) {
				ScreenShake.add(origin, 0.12, 200);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			Vec3 side = facing.cross(Y).normalize();
			Vec3 up = side.cross(facing).normalize();
			Vec3 mouth = origin.add(facing.scale(14));
			for (int i = 0; i < 12; i++) {
				double t = age - i * 0.15;
				if (t > 0 && t < 0.9) {
					double a = 1 - t / 0.9;
					c.disc(FxSurface.BROKEN_RING, mouth.add(facing.scale(t * 34)), side, up, 4 + 25 * t, color(i % 2 == 0 ? PALE : VOID, a * 0.85));
				}
			}
			c.sprite(FxSurface.GLOW, mouth, 9, color(COLD, 0.8 * (1 - ramp(age, 1.8, 2.6))));
		}
	}

	/** Three raking cuts, taller than the roofs. */
	public record Claws(Vec3 origin, Vec3 facing, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 1.1;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 0.95, 220);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			Vec3 side = facing.cross(Y).normalize();
			double fade = 1 - ramp(age, 0.25, 1.1);
			for (int cut = -1; cut <= 1; cut++) {
				double drawn = outExpo((age - Math.abs(cut) * 0.03) * 4.5);
				Vec3 last = null;
				double wideLast = 0;
				for (int i = 0; i <= 22; i++) {
					double k = i / 22.0 * drawn;
					double bend = Math.sin(Math.PI * k);
					Vec3 at = origin.add(side.scale(-17 + 34 * k)).add(0, 17 - 22 * k + cut * 4.6, 0).add(facing.scale(9 * bend + age * 6));
					double wide = 1.7 * bend;
					if (last != null) {
						c.beam(FxSurface.FLOW, last, at, wideLast * 1.9, wide * 1.9, color(VOID, fade * 0.8), color(VOID, fade * 0.8));
						c.beam(FxSurface.BEAM, last, at, wideLast * 0.6, wide * 0.6, color(0xFFFFFF, fade), color(PALE, fade));
					}
					last = at;
					wideLast = wide;
				}
			}
			splinters(c, origin.add(0, -3, 0), seed, 50, age, 26, 1.6, PALE, fade);
			wave(c, origin.add(0, -5, 0), age, 30, 5, COLD);
		}
	}

	/** Six tails cross the plaza together. */
	public record Sweep(Vec3 origin, Vec3 facing, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 1.9;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 0.95, 220);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double start = Math.atan2(facing.z, facing.x) + Math.PI - 1.5;
			double fade = 1 - ramp(age, 0.5, 1.9);
			for (int tail = 0; tail < 6; tail++) {
				double turned = 4.6 * outExpo((age - tail * 0.025) * 2.6);
				double r = 16 + tail * 3.2;
				Vec3 last = null;
				for (int i = 0; i <= 26; i++) {
					double a = start + turned * i / 26;
					Vec3 at = origin.add(Math.cos(a) * r, 1 + tail * 1.5 + Math.sin(a * 3 + tail) * 0.7, Math.sin(a) * r);
					if (last != null) {
						double k = i / 26.0;
						c.beam(FxSurface.FLOW, last, at, 1.7 * k, 1.8 * k, color(tail % 2 == 0 ? VOID : COLD, fade * k), color(PALE, fade * k));
					}
					last = at;
				}
				c.shard(last, new Vec3(-Math.sin(start + turned), 0, Math.cos(start + turned)), 4, 1.1, 0, color(PALE, fade));
			}
			wave(c, origin.subtract(0, 3, 0), age, 40, 5, VOID);
		}
	}

	/** Light is dragged out of every lantern nearby and packed into one point. */
	public record Charge(Vec3 origin, double seconds, long seed) implements FxEffect {
		@Override
		public double duration() {
			return seconds;
		}

		@Override
		public void tick(double age, double before) {
			ScreenShake.add(origin, 0.05 + 0.05 * age, 160);
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double k = age / duration();
			for (int i = 0; i < 120; i++) {
				double life = (age * (0.7 + rand(seed, i)) + rand(seed, i + 300)) % 1;
				Vec3 n = onSphere(seed, i);
				double r = 34 * Math.pow(1 - life, 1.6);
				Vec3 at = origin.add(n.scale(r));
				c.beam(FxSurface.BEAM, at, at.add(n.scale(2.5 + 4 * (1 - life))), 0.22, 0, color(i % 4 == 0 ? WARM : hue(COLD), life * k), color(hue(VOID), 0));
			}
			double size = 1 + 3.8 * k * k;
			c.ball(FxSurface.FLOW, origin, size * 1.25, 12, 22, age * 6, color(hue(VOID), 0.9), color(hue(COLD), 0.9));
			c.ball(FxSurface.GLOW, origin, size * 0.8, 8, 14, 0, color(0xFFFFFF, 0.9), color(0xFFFFFF, 0.9));
			c.sprite(FxSurface.GLOW, origin, size * 4, color(hue(VOID), 0.8 * k));
			for (int i = 0; i < 3; i++) {
				double turn = age * (4 + i) + i * 2;
				Vec3 a = new Vec3(Math.cos(turn), Math.sin(i * 1.3), Math.sin(turn)).normalize();
				c.disc(FxSurface.BROKEN_RING, origin, a, a.cross(X.add(0, 0.3 * i, 0.2)).normalize(), size * (2.2 + i * 0.5), color(hue(PALE), k));
			}
		}
	}

	/** A river of light from its mouth, drawn across the roofs until it cuts through the spire. */
	public record Burn(Vec3 origin, long seed) implements FxEffect {
		private static final double SWEPT = (Script.CUTS - Script.FIRES) / 20.0;
		private static final double HELD = (Script.SPENT - Script.FIRES) / 20.0;

		@Override
		public double duration() {
			return HELD + 2.6;
		}

		private static Vec3 struck(double age) {
			return Script.BURNS_FROM.lerp(Script.SPIRE, Math.clamp(age / SWEPT, 0.0, 1.0));
		}

		@Override
		public void tick(double age, double before) {
			if (age < HELD) {
				ScreenShake.add(origin.lerp(origin.subtract(Script.mouth(Script.FIRES)).add(struck(age)), 0.6), 0.2, 320);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			Vec3 center = origin.subtract(Script.mouth(Script.FIRES));
			// What it has touched goes on burning.
			for (int i = 0; i < 90; i++) {
				double lit = SWEPT * i / 90;
				double t = age - lit;
				if (t < 0) {
					break;
				}
				double burn = Math.max(0, 1 - t / (1.3 + 1.6 * rand(seed, i)));
				Vec3 at = center.add(struck(lit)).add(6 * (rand(seed, i + 100) - 0.5), t * (5 + 9 * rand(seed, i + 200)), 6 * (rand(seed, i + 300) - 0.5));
				c.sprite(FxSurface.PUFF, at, 5 + 9 * rand(seed, i + 400) + 4 * t, color(i % 3 == 0 ? WARM : i % 3 == 1 ? VOID : COLD, burn * 0.7));
				if (i % 3 == 0) {
					c.beam(FxSurface.BEAM, at.subtract(0, 6, 0), at.add(0, 16 * burn, 0), 2.6 * burn, 0.3, color(PALE, burn), color(VOID, 0));
				}
			}
			double width = 1.6 * (1 - ramp(age, HELD, HELD + 0.5)) * (1 + 0.12 * Math.sin(age * 70));
			if (width <= 0) {
				return;
			}
			Vec3 from = center.add(Script.mouth(Script.FIRES + age * 20));
			Vec3 way = center.add(struck(age)).subtract(from);
			double far = way.length();
			Vec3 n = way.normalize();
			Vec3 end = from.add(way.scale(Math.min(1, age / 0.25)));
			c.beam(FxSurface.BEAM, from, end, 5.5 * width, 7.5 * width, color(VOID, 0.75), color(VOID, 0.6));
			c.beam(FxSurface.FLOW, from, end, 3.6 * width, 4.6 * width, color(COLD, 1), color(PALE, 1));
			c.beam(FxSurface.BEAM, from, end, 1.7 * width, 2.4 * width, color(0xFFFFFF, 1), color(0xFFFFFF, 1));
			Vec3 side = n.cross(Y).normalize();
			Vec3 up = side.cross(n);
			for (int i = 0; i < 14; i++) {
				double k = (i / 14.0 + age * 1.6) % 1;
				if (far * k < end.distanceTo(from)) {
					c.disc(FxSurface.BROKEN_RING, from.add(n.scale(far * k)), side, up, (5 + 5 * k) * width, color(i % 2 == 0 ? PALE : VOID, 0.85));
				}
			}
			c.sprite(FxSurface.GLOW, from, 17 * width, color(PALE, 0.9));
			c.sprite(FxSurface.GLOW, end, 30 * width, color(PALE, 0.85));
			for (int i = 0; i < 36; i++) {
				// Thrown up from where it bites.
				double t = (age * 2.2 + rand(seed, i + 500)) % 1;
				Vec3 out = onSphere(seed, i + 40);
				Vec3 at = end.add(out.x * 34 * t, 30 * t * Math.abs(out.y) + 12 * t - 22 * t * t, out.z * 34 * t);
				c.shard(at, out, 2.2 * (1 - t), 0.7 * (1 - t), age * 9 + i, color(i % 3 == 0 ? WARM : PALE, 1 - t));
			}
		}
	}

	/** One piece of the shard comes down and stands in the ground. */
	public record Splinter(Vec3 origin, long seed) implements FxEffect {
		private static final double FALLS = 0.45;

		@Override
		public double duration() {
			return 2;
		}

		@Override
		public void tick(double age, double before) {
			if (before < FALLS && age >= FALLS) {
				ScreenShake.add(origin, 0.3, 160);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			Vec3 way = new Vec3(rand(seed, 1) - 0.5, 1.6, rand(seed, 2) - 0.5).normalize();
			double left = 1 - Math.min(1, age / FALLS);
			Vec3 at = origin.add(way.scale(60 * left));
			double fade = 1 - ramp(age, 1.2, 2);
			c.shard(at.add(way.scale(3)), way, 5, 1.4, seed, color(PALE, fade));
			c.beam(FxSurface.BEAM, at, at.add(way.scale(14 + 30 * left)), 1.4, 0.1, color(WARM, fade * (0.3 + 0.7 * left)), color(VOID, 0));
			double t = age - FALLS;
			if (t > 0) {
				c.sprite(FxSurface.GLOW, origin, 14 * outExpo(t * 3), color(PALE, Math.max(0, 1 - t * 2)));
				wave(c, origin, t, 13, 3, COLD);
				splinters(c, origin, seed, 16, t, 12, 1, PALE, fade);
			}
		}
	}

	public record Blast(Vec3 origin, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 3.4;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 1, 300);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double grow = outExpo(age * 1.8);
			double fade = 1 - ramp(age, 0.7, 3.2);
			// A core that burns out quickly, then a crown of fire thrown up and out.
			double core = 1 - ramp(age, 0.25, 0.9);
			c.sprite(FxSurface.GLOW, origin, 26 * grow, color(0xFFFFFF, core));
			for (int i = 0; i < 64; i++) {
				Vec3 n = onSphere(seed + 5, i);
				double go = (9 + 20 * rand(seed, i + 60)) * grow;
				double burn = Math.max(0, 1 - age / (0.9 + 1.6 * rand(seed, i + 130)));
				Vec3 at = origin.add(n.scale(go)).add(0, age * 2.5, 0);
				c.sprite(FxSurface.PUFF, at, (5 + 7 * rand(seed, i + 190)) * (0.5 + 0.5 * grow), color(i % 3 == 0 ? WARM : i % 3 == 1 ? VOID : COLD, burn * 0.75));
				c.beam(FxSurface.BEAM, origin.add(n.scale(go * 0.3)), at, 0.2, 1.1, color(PALE, burn * core), color(WARM, burn * 0.7));
			}
			c.sprite(FxSurface.GLOW, origin, 55 * grow, color(PALE, 0.8 * Math.max(0, 1 - age * 0.9)));
			for (int i = 0; i < 4; i++) {
				double tilt = i * 0.7;
				Vec3 a = new Vec3(Math.cos(tilt), Math.sin(tilt) * 0.5, 0).normalize();
				c.disc(FxSurface.BROKEN_RING, origin, a, a.cross(Z).add(0, 0, 1).normalize(), (20 + 13 * i) * grow, color(i % 2 == 0 ? PALE : VOID, fade));
			}
			splinters(c, origin, seed, 110, age, 48, 2.6, WARM, fade);
		}
	}

	/** Chains of light from the shard take hold of it and draw it in. */
	public record Bind(Vec3 origin, long seed) implements FxEffect {
		private static final int CHAINS = 22;

		@Override
		public double duration() {
			return (Script.SEALED - Script.BINDS) / 20.0;
		}

		@Override
		public void tick(double age, double before) {
			ScreenShake.add(origin, age > 1.4 ? 0.13 : 0.05, 320);
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double tick = Script.BINDS + age * 20;
			Vec3 center = origin.subtract(Script.SHARD);
			double size = Script.size(tick);
			Vec3 beast = center.add(Script.pose(tick).at()).add(0, 12 * size, 0);
			double drawn = outExpo(age * 1.5);
			for (int i = 0; i < CHAINS; i++) {
				double a = i * Math.TAU / CHAINS;
				Vec3 from = origin.add(Math.cos(a) * 14, 18 * Math.sin(i * 2.4), Math.sin(a) * 14);
				Vec3 hold = beast.add(onSphere(seed, i).multiply(8, 8, 8).scale(size));
				Vec3 last = from;
				for (int j = 1; j <= 20; j++) {
					double k = j / 20.0 * drawn;
					double slack = Math.sin(Math.PI * k) * (11 * (1 - ramp(age, 1.2, 2)) + 0.4) * Math.sin(i * 1.9 + age * 3);
					Vec3 at = from.lerp(hold, k).add(0, slack, 0);
					c.beam(FxSurface.BEAM, last, at, 0.9, 0.9, color(WARM, 0.95), color(0xFFFFFF, 0.95));
					if (j % 2 == 0) {
						Vec3 way = at.subtract(last).normalize();
						Vec3 side = way.cross(Y.add(0.01, 0, 0)).normalize();
						c.disc(FxSurface.BROKEN_RING, at, side, side.cross(way), 2.2, color(WARM, 0.9));
					}
					last = at;
				}
			}
			for (int i = 0; i < 4; i++) {
				double turn = age * (2.4 + i) + i;
				c.band(FxSurface.FLOW, beast.add(0, (i * 5 - 8) * size, 0), 13 * size * drawn, 0, 13 * size * drawn, 1.4, 40, turn, color(WARM, 0.9), color(PALE, 0.7));
			}
			double glare = 0.7 + 0.3 * Math.sin(age * 20);
			c.sprite(FxSurface.GLOW, origin, 40 + 40 * ramp(age, 1.4, 3.6), color(WARM, glare * drawn));
			c.disc(FxSurface.BROKEN_RING, origin.subtract(0, 56.4, 0), X, Z, 33 * drawn, color(WARM, 0.9));
			c.disc(FxSurface.BROKEN_RING, origin.subtract(0, 56, 0), X, Z, 22 * drawn, color(PALE, 0.9));
		}
	}

	public record Sealed(Vec3 origin, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 3;
		}

		@Override
		public void tick(double age, double before) {
			if (before == 0) {
				ScreenShake.add(origin, 0.9, 260);
			}
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double fade = 1 - ramp(age, 0.4, 3);
			c.sprite(FxSurface.GLOW, origin, 70 * outExpo(age * 2), color(PALE, fade * 0.8));
			wave(c, origin.subtract(0, 28, 0), age, 80, 12, WARM);
			splinters(c, origin, seed, 90, age, 40, 1.8, PALE, fade);
		}
	}

	/** The shard burns again: a column of light, and petals of it coming down over the roofs. */
	public record Lit(Vec3 origin, long seed) implements FxEffect {
		@Override
		public double duration() {
			return 9;
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double on = ramp(age, 0, 1.4);
			double fade = 1 - ramp(age, 5.5, 9);
			c.beam(FxSurface.BEAM, origin.subtract(0, 20, 0), origin.add(0, 140 * on, 0), 7, 3, color(PALE, 0.8 * fade), color(WARM, 0));
			c.beam(FxSurface.FLOW, origin.subtract(0, 20, 0), origin.add(0, 120 * on, 0), 3, 1, color(WARM, fade), color(PALE, 0));
			c.sprite(FxSurface.GLOW, origin, 30 * on, color(WARM, 0.6 * fade));
			for (int i = 0; i < 4; i++) {
				double t = age - 1 - i * 0.6;
				if (t > 0 && t < 3) {
					c.band(FxSurface.FLOW, origin.subtract(0, 20, 0), 66 * outExpo(t * 0.6), 0, 68 * outExpo(t * 0.6), 6 * (1 - t / 3), 60, i, color(i % 2 == 0 ? WARM : COLD, 1 - t / 3), color(PALE, 0));
				}
			}
			for (int i = 0; i < 190; i++) {
				double t = age - 1 - 2.5 * rand(seed, i + 700);
				if (t < 0) {
					continue;
				}
				double a = rand(seed, i) * Math.TAU + t * 0.25;
				double r = 60 * Math.sqrt(rand(seed, i + 200)) * Math.min(1, t);
				Vec3 at = origin.add(Math.cos(a) * r, 26 - t * (6 + 3 * rand(seed, i + 500)), Math.sin(a) * r);
				Vec3 way = new Vec3(Math.cos(t * 3 + i), -0.5, Math.sin(t * 3 + i)).normalize();
				c.feather(at, way, way.cross(Y).normalize(), 1.1, 0.5, color(i % 3 == 0 ? 0xFFB9DE : WARM, fade), color(PALE, fade));
			}
		}
	}

	/** Something is being put back: a ring on the ground and lines of light climbing where walls will stand. */
	public record Raise(Vec3 origin, double size, long seed) implements FxEffect {
		@Override
		public double duration() {
			return size > 5 ? 6 : 1.6;
		}

		@Override
		public void draw(FxCanvas c, double age) {
			double end = duration();
			double fade = ramp(age, 0, 0.4) * (1 - ramp(age, end - 1.2, end));
			double r = Math.min(20, size) * 0.9;
			c.disc(FxSurface.BROKEN_RING, origin.add(0, 0.12, 0), X, Z, r * (0.8 + 0.2 * outExpo(age)), color(WARM, fade));
			c.disc(FxSurface.BROKEN_RING, origin.add(0, 0.16, 0), Z, X, r * 0.7, color(COLD, fade * 0.8));
			int lines = size > 5 ? 60 : 16;
			for (int i = 0; i < lines; i++) {
				double k = (age * (0.35 + 0.4 * rand(seed, i)) + rand(seed, i + 80)) % 1;
				double a = rand(seed, i + 160) * Math.TAU;
				double d = r * Math.sqrt(rand(seed, i + 240));
				Vec3 at = origin.add(Math.cos(a) * d, size * 0.9 * k, Math.sin(a) * d);
				c.beam(FxSurface.BEAM, at, at.add(0, 0.6 + size * 0.09, 0), 0.09 + size * 0.003, 0.02, color(i % 3 == 0 ? COLD : WARM, fade * (1 - k)), color(0xFFFFFF, 0));
			}
		}
	}
}
