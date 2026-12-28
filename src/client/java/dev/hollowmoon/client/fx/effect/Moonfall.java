package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Signature technique: moon shards gather overhead, fuse, and are driven into the ground. */
public record Moonfall(Vec3 origin, long seed) implements FxEffect {
	private static final double FUSE = 1.7;
	private static final double DROP = 2.5;
	private static final double HIT = 2.8;
	private static final int MOON = 0xDCE4FF;
	private static final int INDIGO = 0x5A4BFF;
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);

	@Override
	public double duration() {
		return 5.6;
	}

	@Override
	public void tick(double age, double before) {
		if (age < FUSE) {
			ScreenShake.add(origin, 0.05, 24);
		}
		if (before < HIT && age >= HIT) {
			ScreenShake.add(origin, 1.0, 70);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double fall = Math.pow(Math.clamp((age - DROP) / (HIT - DROP), 0, 1), 3);
		Vec3 core = origin.add(0, 9 - 8.4 * fall, 0);
		if (age < HIT) {
			gather(c, core, age);
		} else {
			impact(c, age - HIT);
		}
	}

	private void gather(FxCanvas c, Vec3 core, double age) {
		double in = ramp(age, 0, FUSE);
		double fused = ramp(age, FUSE - 0.35, FUSE + 0.15);
		c.disc(FxSurface.BROKEN_RING, origin.add(0, 0.06, 0), X, Z, 2 + 5 * in, color(INDIGO, 0.8 * in));
		for (int i = 0; i < 26; i++) {
			double lag = rand(seed, i) * 0.4;
			double p = ramp(age, lag, FUSE);
			double turn = rand(seed, i + 100) * Math.TAU + age * (1.5 + 5 * p);
			double r = 0.7 + 7.5 * (1 - p) * (0.6 + rand(seed, i + 200) * 0.6);
			double lift = (rand(seed, i + 300) - 0.5) * 5 * (1 - p) - 7 * (1 - ramp(age, 0, 1.1));
			Vec3 at = core.add(Math.cos(turn) * r, lift, Math.sin(turn) * r);
			Vec3 along = new Vec3(-Math.sin(turn), 0.35, Math.cos(turn));
			c.shard(at, along, 0.35 + rand(seed, i + 400) * 0.6, 0.18, age * 4 + i, color(MOON, 0.9 * (1 - fused * 0.6)));
			c.beam(FxSurface.BEAM, at, at.subtract(along.scale(1.6 + 1.4 * p)), 0.16, 0.01, color(INDIGO, 0.8), color(INDIGO, 0));
			if (i % 3 == 0) {
				c.beam(FxSurface.FLOW, at, core, 0.08, 0.35, color(INDIGO, 0.1), color(MOON, 0.5 * p));
			}
		}
		double pulse = 1 + 0.06 * Math.sin(age * 31);
		c.sprite(FxSurface.GLOW, core, (1 + 5.5 * in + 3 * fused) * pulse, color(INDIGO, 0.75 * in));
		c.sprite(FxSurface.GLOW, core, (0.6 + 1.5 * fused) * pulse, color(MOON, 0.7 * in));
		if (fused > 0) {
			for (int i = 0; i < 14; i++) {
				Vec3 n = onSphere(seed, i);
				c.shard(core.add(n.scale(0.5)), n, 1.25 * fused, 0.7 * fused, age * 1.5 + i, color(MOON, 0.26 * fused));
			}
			for (int i = 0; i < 3; i++) {
				double a = age * (2.2 + i) + i * 2.1;
				Vec3 u = new Vec3(Math.cos(a), 0.35 * i, Math.sin(a)).normalize();
				Vec3 v = u.cross(new Vec3(0.3, 1, 0.2 * i)).normalize();
				c.disc(FxSurface.BROKEN_RING, core, u, v, (2.6 + i * 0.8) * fused, color(i == 1 ? MOON : INDIGO, 0.9));
			}
		}
		if (age > DROP) {
			c.beam(FxSurface.BEAM, core, origin.add(0, 24, 0), 1.6, 0.1, color(MOON, 0.9), color(INDIGO, 0));
		}
	}

	private void impact(FxCanvas c, double t) {
		double fade = 1 - ramp(t, 0.5, 2.7);
		Vec3 ground = origin.add(0, 0.08, 0);
		double flash = Math.max(0, 1 - t * 3.5);
		c.sprite(FxSurface.GLOW, origin.add(0, 1.5, 0), 16 * (0.4 + outExpo(t * 2)), color(MOON, flash));
		for (int i = 0; i < 3; i++) {
			double w = t - i * 0.14;
			if (w > 0) {
				double r = 17 * outExpo(w * 0.75) * (1 - i * 0.18);
				double a = Math.max(0, 1 - w * 0.95);
				c.band(FxSurface.FLOW, ground, r, 0, r + 1.1, 2.8 * a, 48, i, color(MOON, a), color(INDIGO, 0));
				c.disc(FxSurface.BROKEN_RING, ground.add(0, i * 0.03, 0), X, Z, r * 1.2, color(INDIGO, a));
			}
		}
		double pillar = Math.max(0, 1 - t * 1.1);
		c.beam(FxSurface.FLOW, ground, ground.add(0, 34, 0), 4.5 * pillar, 1.2 * pillar, color(MOON, pillar), color(INDIGO, 0));
		c.beam(FxSurface.BEAM, ground, ground.add(0, 40, 0), 1.6 * pillar, 0.3, color(MOON, pillar), color(MOON, 0));
		for (int i = 0; i < 16; i++) {
			double a = i * Math.TAU / 16 + rand(seed, i + 500) * 0.3;
			double reach = (6 + rand(seed, i + 600) * 7) * outExpo(t * 2.5);
			Vec3 prev = ground;
			for (int s = 1; s <= 5; s++) {
				double bend = a + (rand(seed, i * 7 + s + 700) - 0.5) * 0.45;
				Vec3 next = ground.add(Math.cos(bend) * reach * s / 5, 0.02, Math.sin(bend) * reach * s / 5);
				c.beam(FxSurface.BEAM, prev, next, 0.34 * (1 - s / 6.0), 0.28 * (1 - s / 5.5), color(MOON, fade), color(INDIGO, fade));
				prev = next;
			}
		}
		for (int i = 0; i < 44; i++) {
			Vec3 dir = onSphere(seed + 9, i);
			double speed = 8 + rand(seed, i + 800) * 12;
			double travel = speed * (1 - Math.exp(-t * 1.8)) / 1.8;
			double y = Math.abs(dir.y) * travel * 1.4 - 4.2 * t * t;
			Vec3 at = ground.add(dir.x * travel, Math.max(0.1, y), dir.z * travel);
			c.shard(at, dir.add(0, 0.4, 0), 0.25 + rand(seed, i + 900) * 0.55, 0.16, t * 9 + i, color(MOON, fade));
			c.sprite(FxSurface.GLOW, at, 0.7, color(INDIGO, 0.6 * fade));
		}
	}
}
