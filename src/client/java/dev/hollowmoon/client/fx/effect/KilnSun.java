package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Somebody makes a sun on a potter's wheel. It is lopsided, it is glorious, and it cracks in the firing. */
public record KilnSun(Vec3 origin, long seed) implements FxEffect {
	private static final double SHRINK = 2.9;
	private static final double HIT = 3.4;
	private static final int EMBER = 0xFF6A1E;
	private static final int GOLD = 0xFFC24A;
	private static final int WHITE = 0xFFF6DC;
	private static final int CRIMSON = 0xC41E3A;
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);
	private static final Vec3 UP = new Vec3(0, 1, 0);

	@Override
	public double duration() {
		return 6;
	}

	@Override
	public void tick(double age, double before) {
		if (age < HIT) {
			ScreenShake.add(origin, 0.05 + 0.03 * age, 44);
		}
		if (before < HIT && age >= HIT) {
			ScreenShake.add(origin, 1, 90);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		Vec3 g = origin.add(0, 0.08, 0);
		Vec3 sun = origin.add(0, 9.5, 0);
		if (age < HIT) {
			firing(c, g, sun, age);
		} else {
			burst(c, g, sun, age - HIT);
		}
	}

	private void firing(FxCanvas c, Vec3 g, Vec3 sun, double age) {
		double size = 3.7 * ramp(age, 0.2, 2.5) * (1 - 0.72 * Math.pow(ramp(age, SHRINK, HIT), 2)) * (1 + 0.025 * Math.sin(age * 17));
		double heat = ramp(age, 0, 2.4);
		double strain = ramp(age, 2, HIT);
		c.sprite(FxSurface.GLOW, sun, size * 3.4, color(EMBER, 0.5 * heat));
		c.sprite(FxSurface.GLOW, sun, size * 1.7, color(EMBER, 0.4 * heat));
		c.ball(FxSurface.MOLTEN, sun, size, 12, 26, age * 1.4, color(EMBER, heat), color(EMBER, heat * 0.9));
		c.ball(FxSurface.MOLTEN, sun, size * 0.86, 10, 20, -age * 2.1, color(EMBER, heat * 0.5), color(CRIMSON, heat * 0.5));
		c.sprite(FxSurface.GLOW, sun, size * 0.95, color(GOLD, heat * (0.12 + 0.8 * strain * strain)));
		for (int i = 0; i < 12; i++) {
			// Prominences: loops of fire that leave the surface and fall back.
			Vec3 n = onSphere(seed, i);
			Vec3 m = n.cross(UP.add(0.1, 0, 0)).normalize();
			double wave = (age * 0.8 + rand(seed, i + 30)) % 1;
			double high = size * (0.35 + 0.6 * Math.sin(wave * Math.PI));
			Vec3 last = null;
			for (int s = 0; s <= 9; s++) {
				double k = s / 9.0;
				Vec3 p = sun.add(n.scale(Math.cos((k - 0.5) * 1.1)).add(m.scale(Math.sin((k - 0.5) * 1.1))).normalize().scale(size * 0.97 + high * Math.sin(k * Math.PI)));
				if (last != null) {
					c.beam(FxSurface.FLOW, last, p, 0.28, 0.28, color(GOLD, heat), color(EMBER, heat));
				}
				last = p;
			}
		}
		for (int i = 0; i < 4; i++) {
			// The kiln: hoops of brick-red glass, each turning on its own pin.
			double a = age * (0.7 + 0.25 * i) * (i % 2 == 0 ? 1 : -1) + i;
			Vec3 u = new Vec3(Math.cos(a), 0.45 * Math.sin(age + i), Math.sin(a)).normalize();
			Vec3 v = u.cross(new Vec3(0.2 * i, 1, 0.3)).normalize();
			c.disc(FxSurface.BROKEN_RING, sun, u, v, (size + 1.6 + i * 0.75) * 1.25 * ramp(age, 0.3 + i * 0.2, 1 + i * 0.2), color(i % 2 == 0 ? GOLD : CRIMSON, 0.9));
		}
		for (int i = 0; i < 9; i++) {
			// Light escaping through the cracks once it starts to go.
			Vec3 n = onSphere(seed + 7, i);
			double turn = age * 0.9;
			Vec3 d = new Vec3(n.x * Math.cos(turn) - n.z * Math.sin(turn), n.y, n.x * Math.sin(turn) + n.z * Math.cos(turn));
			c.beam(FxSurface.BEAM, sun.add(d.scale(size * 0.6)), sun.add(d.scale(size + 15 * strain)), 0.1 + 0.5 * strain, 1.5 * strain, color(WHITE, strain), color(GOLD, 0));
		}
		c.disc(FxSurface.GLOW, g, X, Z, 15 * heat, color(EMBER, 0.75 * heat));
		c.disc(FxSurface.BROKEN_RING, g.add(0, 0.03, 0), X, Z, 13.5 * heat, color(GOLD, heat));
		for (int i = 0; i < 70; i++) {
			// Everything loose on the ground is drawn up into it.
			double life = (age * 0.6 + rand(seed, i + 100)) % 1;
			double a = rand(seed, i + 200) * Math.TAU + life * 5;
			double r = (3 + 9 * rand(seed, i + 300)) * (1 - life * life);
			Vec3 at = g.add(Math.cos(a) * r, 9.5 * Math.pow(life, 1.5), Math.sin(a) * r);
			c.shard(at, new Vec3(-Math.sin(a), 0.8, Math.cos(a)), 0.3, 0.1, age * 6 + i, color(i % 3 == 0 ? WHITE : GOLD, heat * Math.sin(life * Math.PI)));
			c.beam(FxSurface.BEAM, at, at.add(Math.sin(a) * 0.7, -0.9, -Math.cos(a) * 0.7), 0.07, 0.01, color(EMBER, heat * (1 - life)), color(CRIMSON, 0));
		}
	}

	private void burst(FxCanvas c, Vec3 g, Vec3 sun, double t) {
		double fade = 1 - ramp(t, 0.7, 2.6);
		double flash = Math.max(0, 1 - t * 2.6);
		c.sprite(FxSurface.GLOW, sun.add(0, -3, 0), 24 * (0.5 + 0.5 * outExpo(t * 3)), color(WHITE, flash));
		double shell = 13 * outExpo(t * 0.85);
		c.ball(FxSurface.MOLTEN, sun.add(0, -4 * outExpo(t), 0), shell, 12, 30, t * 0.4, color(EMBER, fade * 0.95), color(EMBER, fade * 0.95));
		c.ball(FxSurface.MOLTEN, sun.add(0, -4 * outExpo(t), 0), shell * 0.8, 10, 24, -t * 0.7, color(CRIMSON, fade * 0.6), color(CRIMSON, fade * 0.6));
		c.disc(FxSurface.BROKEN_RING, sun, new Vec3(0.94, 0.34, 0), Z, 26 * outExpo(t * 0.8), color(WHITE, fade));
		c.disc(FxSurface.BROKEN_RING, sun, X, new Vec3(0, 0.3, 0.95), 21 * outExpo(t * 0.8), color(GOLD, fade));
		for (int i = 0; i < 3; i++) {
			double w = Math.max(0, t - i * 0.15);
			double r = 21 * outExpo(w * 0.65) * (1 - i * 0.2);
			c.band(FxSurface.MOLTEN, g, r, 0, r + 1.8, (2.2 + i) * fade, 48, i, color(i == 0 ? GOLD : EMBER, fade * 0.7), color(CRIMSON, 0));
		}
		double pillar = Math.max(0, 1 - t * 0.9);
		c.beam(FxSurface.FLOW, g, g.add(0, 44, 0), 5.5 * pillar, 2 * pillar, color(GOLD, pillar), color(CRIMSON, 0));
		c.beam(FxSurface.BEAM, g, g.add(0, 48, 0), 1.7 * pillar, 0.4, color(WHITE, pillar), color(GOLD, 0));
		for (int i = 0; i < 90; i++) {
			// Glazed shards, trailing fire, falling in arcs.
			Vec3 n = onSphere(seed + 2, i);
			double v = 7 + 11 * rand(seed, i + 500);
			double go = v * (1 - Math.exp(-t * 1.5)) / 1.5;
			Vec3 at = sun.add(n.x * go * 1.4, n.y * go - 5.5 * t * t, n.z * go * 1.4);
			if (at.y < g.y) {
				at = new Vec3(at.x, g.y + 0.1, at.z);
			}
			c.shard(at, n.add(0, -t, 0), 0.3 + 0.5 * rand(seed, i + 600), 0.18, t * 7 + i, color(i % 4 == 0 ? WHITE : GOLD, fade));
			c.beam(FxSurface.BEAM, at, at.subtract(n.scale(1.9)).add(0, 1.4 * t, 0), 0.16, 0.01, color(EMBER, fade), color(CRIMSON, 0));
		}
	}
}
