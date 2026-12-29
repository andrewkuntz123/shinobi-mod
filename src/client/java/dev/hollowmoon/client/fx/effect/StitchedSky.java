package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** A needle of lightning runs a thread between cloud and ground, over and under. Then someone pulls the thread. */
public record StitchedSky(Vec3 origin, long seed) implements FxEffect {
	private static final int STITCHES = 14;
	private static final double START = 0.8;
	private static final double EACH = 0.15;
	private static final double PULL = 3.0;
	private static final double HIT = 3.3;
	private static final double SKY = 19;
	private static final int VOLT = 0xB285FF;
	private static final int WHITE = 0xF4ECFF;
	private static final int BRUISE = 0x3A2CA8;
	private static final int ROSE = 0xFF7BD5;
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);

	@Override
	public double duration() {
		return 4.8;
	}

	@Override
	public void tick(double age, double before) {
		for (int i = 0; i < STITCHES; i++) {
			double lands = START + i * EACH;
			if (before < lands && age >= lands) {
				ScreenShake.add(point(i), 0.3, 30);
			}
		}
		if (before < HIT && age >= HIT) {
			ScreenShake.add(origin, 1, 70);
		}
	}

	private Vec3 point(int i) {
		double a = i * 2.399963;
		double r = 2 + 8.5 * Math.sqrt(i / (double) STITCHES);
		return origin.add(Math.cos(a) * r, 0.08, Math.sin(a) * r);
	}

	private Vec3 hole(int i) {
		double a = i * 2.399963 + 1.1;
		double r = 3 + 6 * rand(seed, i);
		return origin.add(Math.cos(a) * r, SKY, Math.sin(a) * r);
	}

	/** Jagged when fresh, straight and thin once it is only thread. */
	private void thread(FxCanvas c, Vec3 from, Vec3 to, double fresh, double width, double alpha, int salt, double age) {
		Vec3 last = from;
		int parts = 9;
		int beat = (int) (age * 24);
		for (int s = 1; s <= parts; s++) {
			double k = s / (double) parts;
			Vec3 jitter = s == parts ? Vec3.ZERO : onSphere(seed + salt * 31L + beat, s).scale(0.12 + 1.15 * fresh);
			Vec3 next = from.lerp(to, k).add(jitter);
			c.beam(FxSurface.BEAM, last, next, width, width, color(WHITE, alpha), color(VOLT, alpha));
			c.beam(FxSurface.GLOW, last, next, width * 5, width * 5, color(VOLT, alpha * 0.6), color(VOLT, alpha * 0.6));
			if (fresh > 0.3 && s % 3 == 0) {
				Vec3 fork = next.add(onSphere(seed + salt + beat, s + 40).scale(2.6 * fresh));
				c.beam(FxSurface.BEAM, next, fork, width * 0.6, 0.01, color(ROSE, alpha), color(VOLT, 0));
			}
			last = next;
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double open = ramp(age, 0, 0.9);
		double pull = Math.pow(ramp(age, PULL, HIT), 2);
		double fade = 1 - ramp(age, HIT, HIT + 0.7);
		Vec3 cloud = origin.add(0, SKY - 9 * pull, 0);
		// A wheel of storm, with a seam torn through it.
		for (int i = 0; i < 34; i++) {
			double a = i * 2.4 + age * (0.5 + 0.3 * (i % 3));
			double r = (3 + 11 * Math.sqrt(i / 34.0)) * open * (1 - 0.55 * pull);
			Vec3 at = cloud.add(Math.cos(a) * r, 0.8 * Math.sin(i * 1.7), Math.sin(a) * r);
			double flash = Math.pow(Math.max(0, Math.sin(age * 9 + i * 2.1)), 14);
			c.disc(FxSurface.PUFF, at, new Vec3(Math.cos(a), 0.1, Math.sin(a)), new Vec3(-Math.sin(a), 0, Math.cos(a)), 4.6, color(BRUISE, fade * open));
			c.sprite(FxSurface.GLOW, at, 3.4, color(flash > 0.3 ? WHITE : BRUISE, fade * open * (0.4 + 0.5 * flash)));
		}
		c.disc(FxSurface.BROKEN_RING, cloud, X, Z, 15.5 * open * (1 - 0.5 * pull), color(VOLT, fade * open));
		c.disc(FxSurface.BROKEN_RING, cloud.add(0, -0.5, 0), Z, X, 9 * open * (1 - 0.5 * pull), color(ROSE, fade * open));
		c.disc(FxSurface.BROKEN_RING, origin.add(0, 0.07, 0), X, Z, 12.5 * open, color(VOLT, fade * open * 0.8));
		for (int i = 0; i < STITCHES; i++) {
			double t = age - (START + i * EACH);
			if (t < -0.12) {
				continue;
			}
			Vec3 low = point(i).lerp(origin, pull * 0.9);
			Vec3 high = hole(i).add(0, -9 * pull, 0).lerp(cloud, pull * 0.8);
			double fresh = Math.max(0, 1 - Math.max(0, t) * 3.4);
			double alpha = fade * (0.5 + 0.5 * fresh);
			if (t < 0) {
				// The needle itself, on its way down.
				Vec3 tip = high.lerp(low, 1 + t / 0.12);
				c.shard(tip, low.subtract(high), 1.9, 0.18, 0, color(WHITE, 1));
				c.beam(FxSurface.BEAM, tip, high, 0.12, 0.02, color(WHITE, 1), color(VOLT, 0.4));
				continue;
			}
			thread(c, high, low, fresh, 0.08 + 0.24 * fresh + 0.1 * pull, alpha, i, age);
			if (i > 0) {
				// Each stitch comes back up somewhere else.
				thread(c, point(i - 1).lerp(origin, pull * 0.9), high, fresh * 0.5, 0.04 + 0.09 * fresh, alpha * 0.8, i + 50, age);
			}
			c.sprite(FxSurface.GLOW, low.add(0, 0.5, 0), 1.2 + 3.4 * fresh, color(fresh > 0.2 ? WHITE : VOLT, alpha * 0.8));
			for (int s = 0; s < 2; s++) {
				// A cross-stitch burned into the ground.
				double a = 0.8 + s * Math.PI / 2 + i;
				Vec3 n = new Vec3(Math.cos(a), 0, Math.sin(a)).scale(0.9);
				c.beam(FxSurface.BEAM, low.subtract(n), low.add(n), 0.11, 0.11, color(ROSE, alpha), color(ROSE, alpha));
			}
			if (t < 0.5) {
				double r = 3.4 * outExpo(t * 4);
				c.band(FxSurface.FLOW, low, r, 0, r + 0.5, 0.9, 18, i, color(VOLT, 1 - t * 2), color(BRUISE, 0));
				for (int s = 0; s < 6; s++) {
					Vec3 d = onSphere(seed + i, s);
					Vec3 p = low.add(d.x * 7 * t, Math.abs(d.y) * 7 * t, d.z * 7 * t);
					c.beam(FxSurface.BEAM, p, p.add(d.x * 0.8, 0.5, d.z * 0.8), 0.06, 0.01, color(WHITE, 1 - t * 2), color(VOLT, 0));
				}
			}
		}
		double t = age - HIT;
		if (t > 0) {
			double out = 1 - ramp(t, 0.3, 1.4);
			c.sprite(FxSurface.GLOW, origin.add(0, 2, 0), 14, color(WHITE, Math.max(0, 0.9 - t * 3.4)));
			c.beam(FxSurface.BEAM, origin, origin.add(0, 34, 0), 2.2 * out, 0.4 * out, color(WHITE, out), color(VOLT, 0));
			c.beam(FxSurface.FLOW, origin, origin.add(0, 30, 0), 5 * out, 1.5 * out, color(VOLT, out), color(BRUISE, 0));
			for (int i = 0; i < 3; i++) {
				double r = 16 * outExpo(Math.max(0, t - i * 0.1) * 0.9) * (1 - i * 0.22);
				c.band(FxSurface.FLOW, origin.add(0, 0.1, 0), r, 0, r + 1.2, 2.4 * out, 42, i, color(i == 1 ? ROSE : VOLT, out), color(BRUISE, 0));
			}
			for (int i = 0; i < 16; i++) {
				double a = i * Math.TAU / 16;
				thread(c, origin.add(0, 0.6, 0), origin.add(Math.cos(a) * 14 * outExpo(t * 2), 0.3 + 3 * rand(seed, i), Math.sin(a) * 14 * outExpo(t * 2)), out, 0.12 * out, out, i + 90, age);
			}
		}
	}
}
