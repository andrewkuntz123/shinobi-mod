package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Water climbs into ten pillars, bends into ribs, meets at a rose window, and the whole nave comes down. */
public record SunkenCathedral(Vec3 origin, Vec3 facing, long seed) implements FxEffect {
	private static final int PILLARS = 10;
	private static final double RADIUS = 8;
	private static final double FALL = 2.55;
	private static final double HIT = 2.9;
	private static final int FOAM = 0xE8FFFB;
	private static final int TIDE = 0x3DD6C8;
	private static final int ABYSS = 0x1458A8;
	private static final int GLASS = 0xFFD27A;
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);

	@Override
	public double duration() {
		return 5;
	}

	@Override
	public void tick(double age, double before) {
		if (age < 1.2) {
			ScreenShake.add(origin, 0.07, 36);
		}
		if (before < HIT && age >= HIT) {
			ScreenShake.add(origin, 1, 60);
		}
	}

	private static Vec3 rib(Vec3 base, double angle, double k, double rise) {
		// Straight for a while, then leaning in to meet over the middle.
		double lean = ramp(k, 0.45, 1);
		double r = RADIUS * (1 - Math.pow(lean, 1.5));
		return base.add(Math.cos(angle) * r, 13.5 * Math.sin(Math.min(1, k * 1.02) * Math.PI / 2) * rise, Math.sin(angle) * r);
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double up = outExpo(age * 0.95);
		double drop = Math.pow(ramp(age, FALL, HIT), 2);
		double stand = 1 - ramp(age, HIT - 0.05, HIT + 0.2);
		Vec3 g = origin.add(0, 0.08, 0);
		double pool = 1 - ramp(age, 3.6, 5);
		c.disc(FxSurface.GLOW, g, X, Z, 13 * up, color(ABYSS, pool * 0.8));
		c.disc(FxSurface.BROKEN_RING, g.add(0, 0.03, 0), X, Z, 10.5 * up, color(TIDE, pool));
		for (int i = 0; i < 4; i++) {
			double w = (age * 0.5 + i / 4.0) % 1;
			c.band(FxSurface.WATER, g, 11 * w, 0, 11 * w + 0.7, 0.4, 40, i, color(TIDE, (1 - w) * pool * 0.8), color(FOAM, 0));
		}
		if (stand > 0) {
			Vec3 base = origin.add(0, -11.5 * drop, 0);
			double built = ramp(age, 0.25, 1.25);
			for (int p = 0; p < PILLARS; p++) {
				double a = p * Math.TAU / PILLARS;
				Vec3 foot = origin.add(Math.cos(a) * RADIUS, 0, Math.sin(a) * RADIUS);
				double h = 7.2 * up * (1 - drop);
				c.band(FxSurface.WATER, foot, 1.35, 0, 0.72, h, 12, age * 1.6 + p, color(ABYSS, stand), color(TIDE, stand));
				c.band(FxSurface.WATER, foot, 0.8, 0, 0.42, h, 10, -age * 2.1, color(ABYSS, stand * 0.6), color(TIDE, stand * 0.5));
				c.band(FxSurface.FLOW, foot, 2.1, 0, 1.1, 0.9, 12, age * 3, color(FOAM, stand * 0.8), color(TIDE, 0));
				Vec3 last = null;
				for (int s = 0; s <= 14 * built; s++) {
					double k = 0.45 + s / 14.0 * 0.55;
					Vec3 at = rib(base, a, k, 1);
					if (last != null) {
						c.beam(FxSurface.FLOW, last, at, 0.75, 0.7, color(TIDE, stand), color(TIDE, stand));
						c.beam(FxSurface.BEAM, last, at, 0.15, 0.15, color(FOAM, stand), color(FOAM, stand));
					}
					last = at;
				}
				// Tall windows between the pillars, each in its own colour.
				double next = (p + 1) * Math.TAU / PILLARS;
				double lit = built * stand;
				int hue = new int[] {0x4AA8FF, 0xB285FF, 0x3DD6C8, 0xFFD27A, 0xFF7BA8}[p % 5];
				Vec3 b = origin.add(Math.cos(next) * RADIUS, 0, Math.sin(next) * RADIUS);
				Vec3 l0 = foot.lerp(b, 0.22).add(0, 0.8 - 6 * drop, 0);
				Vec3 r0 = foot.lerp(b, 0.78).add(0, 0.8 - 6 * drop, 0);
				Vec3 tip = foot.lerp(b, 0.5).add(0, 7.4 * built - 7 * drop, 0);
				Vec3 l1 = l0.add(0, 4.4 * built, 0);
				Vec3 r1 = r0.add(0, 4.4 * built, 0);
				c.quad(FxSurface.FACET, l0, r0, r1, l1, color(hue, lit * 0.6), color(hue, lit * 0.6));
				c.quad(FxSurface.FACET, l1, r1, tip, tip, color(hue, lit * 0.6), color(FOAM, lit * 0.6));
				c.beam(FxSurface.BEAM, l0, l1, 0.07, 0.07, color(FOAM, lit), color(FOAM, lit));
				c.beam(FxSurface.BEAM, l1, tip, 0.07, 0.07, color(FOAM, lit), color(FOAM, lit));
				c.beam(FxSurface.BEAM, r1, tip, 0.07, 0.07, color(FOAM, lit), color(FOAM, lit));
				// Coloured light on the floor.
				c.beam(FxSurface.GLOW, foot.lerp(b, 0.5).add(0, 0.1, 0), origin.add(0, 0.1, 0), 1.6, 0.5, color(hue, lit * 0.6), color(hue, 0));
			}
			// The rose window turns where the ribs meet.
			Vec3 rose = base.add(0, 13.4 * built, 0);
			c.disc(FxSurface.BROKEN_RING, rose, X, Z, 3.4 * built, color(GLASS, stand));
			c.disc(FxSurface.BROKEN_RING, rose.add(0, 0.05, 0), Z, X, 2.1 * built, color(FOAM, stand));
			for (int i = 0; i < 12; i++) {
				double a = i * Math.TAU / 12 + age * 0.6;
				Vec3 n = new Vec3(Math.cos(a), 0, Math.sin(a));
				c.shard(rose.add(n.scale(1.5 * built)), n, 1.0 * built, 0.32 * built, 0, color(i % 2 == 0 ? GLASS : TIDE, stand * 0.8));
			}
			c.beam(FxSurface.FLOW, rose, g, 0.9 * built, 2.6 * built, color(GLASS, stand * 0.5), color(TIDE, stand * 0.12));
			for (int i = 0; i < 60; i++) {
				// Bubbles, going the wrong way.
				double life = (age * 0.45 + rand(seed, i)) % 1;
				double a = rand(seed, i + 100) * Math.TAU;
				double r = 7 * Math.sqrt(rand(seed, i + 200));
				Vec3 at = origin.add(Math.cos(a) * r, life * 11 * up * (1 - drop), Math.sin(a) * r);
				c.sprite(FxSurface.BROKEN_RING, at, 0.12 + 0.2 * rand(seed, i + 300), color(FOAM, stand * Math.sin(life * Math.PI)));
			}
		}
		double t = age - HIT;
		if (t > 0) {
			double fade = 1 - ramp(t, 0.5, 2);
			c.sprite(FxSurface.GLOW, origin.add(0, 1.6, 0), 13, color(FOAM, Math.max(0, 0.9 - t * 3.2)));
			for (int i = 0; i < 3; i++) {
				double w = Math.max(0, t - i * 0.16);
				double r = 2 + 15 * outExpo(w * 0.7) * (1 - i * 0.2);
				double h = (4.8 - i) * Math.sin(Math.PI * Math.min(1, w * 0.9 + 0.12));
				c.band(FxSurface.WATER, g, r, 0, r + 1.8, Math.max(0, h), 44, i * 0.3, color(ABYSS, fade), color(TIDE, fade * 0.45));
				c.band(FxSurface.FLOW, g, r + 1.8, Math.max(0, h) - 0.5, r + 3.2, Math.max(0, h) + 0.2, 44, i, color(FOAM, fade), color(FOAM, 0));
			}
			for (int i = 0; i < 80; i++) {
				Vec3 n = onSphere(seed + 1, i);
				double v = 6 + 8 * rand(seed, i + 400);
				Vec3 at = origin.add(n.x * v * t, Math.abs(n.y) * v * 1.4 * t - 8 * t * t + 0.5, n.z * v * t);
				if (at.y > origin.y) {
					c.shard(at, n.add(0, -t * 1.4, 0), 0.4, 0.1, i, color(i % 5 == 0 ? GLASS : FOAM, fade));
				}
			}
		}
	}
}
