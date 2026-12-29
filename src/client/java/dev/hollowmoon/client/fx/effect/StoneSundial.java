package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Twelve monoliths and a clock face. A shadow made of light sweeps round, and each hour falls as it is struck. */
public record StoneSundial(Vec3 origin, Vec3 facing, long seed) implements FxEffect {
	private static final double START = 1.2;
	private static final double HOUR = 0.15;
	private static final double HIT = 3.4;
	private static final int SAND = 0xE0A64B;
	private static final int PALE = 0xFFF0CC;
	private static final int UMBER = 0x9A4E1E;
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);
	private static final Vec3 UP = new Vec3(0, 1, 0);

	@Override
	public double duration() {
		return 5;
	}

	@Override
	public void tick(double age, double before) {
		if (age < 0.8) {
			ScreenShake.add(origin, 0.1, 36);
		}
		for (int i = 0; i < 12; i++) {
			double lands = START + i * HOUR;
			if (before < lands && age >= lands) {
				ScreenShake.add(origin, 0.26, 36);
			}
		}
		if (before < HIT && age >= HIT) {
			ScreenShake.add(origin, 1, 60);
		}
	}

	/** A four-sided standing stone with a pointed cap, leaning by an angle toward the middle. */
	private static void stone(FxCanvas c, Vec3 foot, Vec3 in, double lean, double height, double wide, double alpha) {
		Vec3 up = UP.scale(Math.cos(lean)).add(in.scale(Math.sin(lean)));
		Vec3 depth = in.scale(Math.cos(lean)).subtract(UP.scale(Math.sin(lean)));
		Vec3 side = in.cross(UP);
		Vec3[] low = new Vec3[4];
		Vec3[] high = new Vec3[4];
		for (int i = 0; i < 4; i++) {
			double sx = i == 0 || i == 3 ? -1 : 1;
			double sz = i < 2 ? -1 : 1;
			low[i] = foot.add(side.scale(sx * wide)).add(depth.scale(sz * wide * 0.6));
			high[i] = foot.add(up.scale(height)).add(side.scale(sx * wide * 0.72)).add(depth.scale(sz * wide * 0.42));
		}
		Vec3 cap = foot.add(up.scale(height * 1.16));
		for (int i = 0; i < 4; i++) {
			int j = (i + 1) % 4;
			Vec3 middle = low[i].add(low[j]).add(high[i]).add(high[j]).scale(0.25);
			if (!c.faces(middle, middle.subtract(foot.add(up.scale(height / 2))))) {
				continue;
			}
			c.quad(FxSurface.MOLTEN, low[i], low[j], high[j], high[i], color(UMBER, alpha), color(UMBER, alpha));
			c.quad(FxSurface.FACET, low[i], low[j], high[j], high[i], color(SAND, alpha * 0.4), color(SAND, alpha * 0.4));
			c.quad(FxSurface.FACET, high[i], high[j], cap, cap, color(SAND, alpha * 0.8), color(PALE, alpha * 0.8));
			c.beam(FxSurface.BEAM, low[i], high[i], 0.045, 0.045, color(SAND, alpha), color(PALE, alpha));
			c.beam(FxSurface.BEAM, high[i], high[j], 0.045, 0.045, color(PALE, alpha), color(PALE, alpha));
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		Vec3 g = origin.add(0, 0.08, 0);
		double grow = outExpo(age * 1.6);
		double fade = 1 - ramp(age, 3.7, 5);
		c.disc(FxSurface.GLOW, g, X, Z, 14 * grow, color(UMBER, fade * 0.7));
		c.disc(FxSurface.BROKEN_RING, g.add(0, 0.02, 0), X, Z, 12.6 * grow, color(SAND, fade));
		c.disc(FxSurface.BROKEN_RING, g.add(0, 0.04, 0), Z, X, 7 * grow, color(PALE, fade));
		double hand = Math.clamp((age - START) / (HOUR * 12), 0, 1) * Math.TAU;
		for (int m = 0; m < 60; m++) {
			double a = m * Math.TAU / 60;
			Vec3 n = new Vec3(Math.cos(a), 0, Math.sin(a));
			boolean hour = m % 5 == 0;
			c.beam(FxSurface.BEAM, g.add(n.scale(hour ? 8.1 : 8.9)), g.add(n.scale(9.5 * grow)), hour ? 0.14 : 0.05, 0.03, color(a <= hand ? 0xFFFFFF : SAND, fade * grow), color(SAND, fade * grow));
		}
		// The hand, dragging a wedge of light behind it.
		if (age > 0.7 && age < HIT) {
			for (int i = 0; i < 16; i++) {
				double a = hand - i * 0.05;
				double b = a - 0.05;
				double k = 0.8 * (1 - i / 16.0);
				c.quad(FxSurface.FLOW, g, g, g.add(Math.cos(b) * 9, 0.03, Math.sin(b) * 9), g.add(Math.cos(a) * 9, 0.03, Math.sin(a) * 9), color(PALE, k), color(SAND, k));
			}
			c.beam(FxSurface.BEAM, g.add(0, 0.2, 0), g.add(Math.cos(hand) * 9.4, 0.2, Math.sin(hand) * 9.4), 0.4, 0.05, color(0xFFFFFF, 1), color(PALE, 1));
		}
		for (int i = 0; i < 12; i++) {
			double a = i * Math.TAU / 12;
			Vec3 n = new Vec3(Math.cos(a), 0, Math.sin(a));
			double lands = START + i * HOUR;
			double up = outExpo((age - 0.05 * i) * 1.9);
			double lean = Math.pow(Math.clamp((age - lands + 0.28) / 0.28, 0, 1), 2.4) * 1.5;
			double gone = 1 - ramp(age, lands + 0.5, lands + 1.3);
			double tall = 6.4 + (i % 3 == 0 ? 1.7 : 0);
			stone(c, g.add(n.scale(9)).add(0, -7 * (1 - up), 0), n.scale(-1), lean, tall, 0.95, gone);
			double t = age - lands;
			if (t > 0 && t < 1) {
				Vec3 at = g.add(n.scale(5));
				double puff = 1 - t;
				c.band(FxSurface.FLOW, at, 3.6 * outExpo(t * 2), 0, 3.6 * outExpo(t * 2) + 0.9, 1.1 * puff, 20, i, color(SAND, puff), color(UMBER, 0));
				for (int s = 0; s < 7; s++) {
					Vec3 d = onSphere(seed + i, s);
					Vec3 p = at.add(d.x * 5 * t, Math.abs(d.y) * 7 * t - 7 * t * t + 0.3, d.z * 5 * t);
					c.shard(p, d, 0.42, 0.24, t * 8 + s, color(SAND, puff));
				}
			}
		}
		// The gnomon: one blade of stone hanging over the middle until noon.
		double drop = Math.pow(Math.clamp((age - HIT + 0.3) / 0.3, 0, 1), 3);
		double there = ramp(age, 0.6, 1.4) * (1 - ramp(age, 4, 4.8));
		Vec3 blade = origin.add(0, 14 - 11.4 * drop, 0);
		c.shard(blade, UP.scale(-1), 4.6, 1.5, age * (1 - drop) * 0.9 + 0.4, color(UMBER, there));
		c.shard(blade, UP.scale(-1), 3.7, 1.0, -age * (1 - drop), color(SAND, there * 0.6));
		c.sprite(FxSurface.GLOW, blade, 4.6, color(SAND, there * 0.6));
		if (age < HIT) {
			c.beam(FxSurface.BEAM, blade.add(0, -4, 0), g, 0.05, 0.2, color(PALE, there * 0.7), color(PALE, there * 0.4));
		}
		double t = age - HIT;
		if (t > 0) {
			double out = 1 - ramp(t, 0.4, 1.5);
			c.sprite(FxSurface.GLOW, origin.add(0, 1.5, 0), 12, color(PALE, Math.max(0, 0.9 - t * 3)));
			for (int i = 0; i < 2; i++) {
				double r = 15 * outExpo(Math.max(0, t - i * 0.15) * 0.9);
				c.band(FxSurface.MOLTEN, g, r, 0, r + 1.6, 2.6 * out, 40, i, color(SAND, out * 0.8), color(UMBER, 0));
			}
			for (int i = 0; i < 14; i++) {
				double a = i * Math.TAU / 14 + rand(seed, i) * 0.3;
				Vec3 last = g;
				for (int s = 1; s <= 5; s++) {
					double b = a + (rand(seed, i * 5 + s) - 0.5) * 0.5;
					Vec3 next = g.add(Math.cos(b) * 2.4 * s * outExpo(t * 3), 0.02, Math.sin(b) * 2.4 * s * outExpo(t * 3));
					c.beam(FxSurface.BEAM, last, next, 0.42 * (1 - s / 6.0), 0.36 * (1 - s / 6.0), color(PALE, out), color(UMBER, out));
					last = next;
				}
			}
		}
	}
}
