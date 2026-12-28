package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** A ring of corona closes over the ground for three seconds, then the light falls. */
public record Eclipse(Vec3 origin, double radius, long seed) implements FxEffect {
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);

	@Override
	public double duration() {
		return 4.6;
	}

	@Override
	public void tick(double age, double before) {
		if (age < 3) {
			ScreenShake.add(origin, 0.03, 30);
		}
		if (before < 3 && age >= 3) {
			ScreenShake.add(origin, 1.3, 70);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		Vec3 ground = origin.add(0, 0.09, 0);
		Vec3 sun = origin.add(0, 15 - ramp(age, 2.6, 3) * 13, 0);
		double grow = ramp(age, 0, 1.4);
		if (age < 3) {
			double k = age / 3;
			c.disc(FxSurface.BROKEN_RING, ground, X, Z, radius * 1.12, color(0xFF4F6B, 0.5 + 0.5 * k));
			c.disc(FxSurface.GLOW, ground, X, Z, radius * 1.25 * k, color(0x7A2BFF, 0.7));
			c.band(FxSurface.FLOW, ground, radius, 0, radius, 1.2 + k, 48, age * 0.4, color(0xFF4F6B, 0.45), color(0x7A2BFF, 0));
			double size = 4.6 * grow;
			for (int i = 0; i < 26; i++) {
				double a = i * Math.TAU / 26 + age * 0.12;
				double len = size * (0.35 + 0.5 * rand(seed, i)) * (0.8 + 0.2 * Math.sin(age * 6 + i));
				Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
				c.beam(FxSurface.FLOW, sun.add(way.scale(size)), sun.add(way.scale(size + len)), 0.5, 0.02, color(0xDCE4FF, 0.8 * grow), color(0x7A2BFF, 0));
			}
			for (int ring = 0; ring < 3; ring++) {
				c.band(FxSurface.BEAM, sun, size + ring * 0.12, -0.25, size + ring * 0.12, 0.25, 48, -age, color(0xFFFFFF, grow), color(0xDCE4FF, grow));
			}
			for (int i = 0; i < 30; i++) {
				double life = (age * 0.5 + rand(seed, i + 40)) % 1;
				double a = rand(seed, i + 80) * Math.TAU;
				double r = Math.sqrt(rand(seed, i + 120)) * radius;
				Vec3 p = ground.add(Math.cos(a) * r, life * 13, Math.sin(a) * r);
				c.beam(FxSurface.BEAM, p, p.add(0, 0.8, 0), 0.05, 0, color(0xB79BFF, (1 - life) * k), color(0xFFFFFF, 0));
			}
			return;
		}
		double t = age - 3;
		double fade = 1 - ramp(t, 0.3, 1.6);
		for (int layer = 0; layer < 3; layer++) {
			double r = radius * (0.35 + layer * 0.32) * (0.9 + 0.1 * outExpo(t * 3));
			c.band(FxSurface.FLOW, ground, r, 0, r * 0.92, 26, 40, age * (layer % 2 == 0 ? 0.8 : -0.8), color(0xB79BFF, fade * 0.6), color(0x5A2BFF, 0));
		}
		c.band(FxSurface.FLOW, ground, radius + 9 * outExpo(t), 0, radius + 1 + 10 * outExpo(t), 2.6, 48, 0, color(0xDCE4FF, fade), color(0x7A2BFF, 0));
		c.disc(FxSurface.BROKEN_RING, ground, X, Z, radius * (1 + outExpo(t)), color(0xFFFFFF, fade));
		c.sprite(FxSurface.GLOW, origin.add(0, 2, 0), radius * 0.8, color(0xDCE4FF, Math.max(0, 0.7 - t * 1.6)));
	}
}
