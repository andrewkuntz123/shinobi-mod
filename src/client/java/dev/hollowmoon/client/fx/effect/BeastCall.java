package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import dev.hollowmoon.entity.Beast;
import dev.hollowmoon.jutsu.Sign;
import net.minecraft.world.phys.Vec3;

/** Six signs are written in a ring on the ground, a pillar of moonlight answers, and the seal bursts open. */
public record BeastCall(Vec3 origin, long seed) implements FxEffect {
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);
	private static final double OPEN = Beast.ARRIVAL / 20.0;

	@Override
	public double duration() {
		return 3;
	}

	@Override
	public void tick(double age, double previousAge) {
		if (age < OPEN) {
			ScreenShake.add(origin, 0.05, 24);
		}
		if (previousAge < OPEN && age >= OPEN) {
			ScreenShake.add(origin, 0.95, 50);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double fade = 1 - ramp(age, 2, 3);
		Vec3 ground = origin.add(0, 0.08, 0);
		double grow = outExpo(age * 2);
		c.disc(FxSurface.BROKEN_RING, ground, X, Z, 5.2 * grow, color(0xDCE4FF, fade));
		c.disc(FxSurface.BROKEN_RING, ground.add(0, 0.02, 0), Z, X, 3.4 * grow, color(0xFFD27A, fade));
		c.disc(FxSurface.GLOW, ground, X, Z, 6.5 * grow, color(0x5A4BFF, fade * 0.7));
		for (Sign sign : Sign.values()) {
			int i = sign.ordinal();
			double a = i * Math.TAU / 6 + age * 0.35;
			Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
			double lit = ramp(age, i * 0.13, i * 0.13 + 0.15);
			c.glyphFlat(sign, ground.add(out.scale(4.3)), new Vec3(-out.z, 0, out.x), out.scale(-1), 0.62 * lit, 0.07, color(sign.color, fade * lit));
			c.beam(FxSurface.BEAM, ground.add(out.scale(4.3)), ground.add(out.scale(4.3)).add(0, 2.6 * lit, 0), 0.12, 0, color(sign.color, fade * 0.7), color(sign.color, 0));
		}
		if (age < OPEN + 0.5) {
			double k = ramp(age, 0.45, OPEN);
			double thin = 1 - ramp(age, OPEN, OPEN + 0.5);
			c.band(FxSurface.FLOW, ground, 2.6 * k, 0, 1.7 * k, 13, 24, age * 2, color(0xDCE4FF, thin * k), color(0x5A4BFF, 0));
			c.beam(FxSurface.BEAM, ground, ground.add(0, 18, 0), 1.3 * k * thin, 0.4 * k * thin, color(0xFFFFFF, thin * 0.8), color(0xDCE4FF, 0));
		}
		double t = age - OPEN;
		if (t > 0) {
			double burst = 1 - ramp(t, 0.2, 1.3);
			double r = 9 * outExpo(t * 1.6);
			c.band(FxSurface.FLOW, ground, r, 0, r + 1.4, 1.7, 40, 0, color(0xFFD27A, burst), color(0xDCE4FF, 0));
			c.sprite(FxSurface.GLOW, origin.add(0, 1.6, 0), 6 * (0.4 + outExpo(t * 3)), color(0xDCE4FF, burst * 0.8));
			for (int i = 0; i < 12; i++) {
				// Billows rolling outward along the ground.
				double a = i * Math.TAU / 12 + rand(seed, i);
				Vec3 puff = origin.add(Math.cos(a) * r * 0.62, 0.6 + 0.9 * rand(seed, i + 20) + t * 0.8, Math.sin(a) * r * 0.62);
				c.sprite(FxSurface.GLOW, puff, 1.6 + t, color(0xB9C2F0, burst * 0.55));
			}
			for (int i = 0; i < 26; i++) {
				Vec3 way = onSphere(seed, i).multiply(1, 0.6, 1).add(0, 0.55, 0);
				Vec3 p = origin.add(way.scale(7 * t)).add(0, 0.5 - 4.5 * t * t, 0);
				c.shard(p, way, 0.42, 0.13, age * 7 + i, color(i % 3 == 0 ? 0xFFD27A : 0xDCE4FF, burst));
			}
		}
	}
}
