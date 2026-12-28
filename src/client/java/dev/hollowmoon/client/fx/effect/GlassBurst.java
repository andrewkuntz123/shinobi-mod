package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** A warning ring fills for one second, then the ground erupts in glass spears. */
public record GlassBurst(Vec3 origin, double radius, long seed) implements FxEffect {
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);

	@Override
	public double duration() {
		return 2.3;
	}

	@Override
	public void tick(double age, double before) {
		if (before < 1 && age >= 1) {
			ScreenShake.add(origin, 0.12 + radius * 0.06, 36);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		Vec3 ground = origin.add(0, 0.08, 0);
		if (age < 1) {
			c.disc(FxSurface.BROKEN_RING, ground, X, Z, radius * 1.2, color(0xFF4F6B, 0.9));
			c.disc(FxSurface.GLOW, ground, X, Z, radius * 1.3 * age, color(0x7FD8FF, 0.8));
			return;
		}
		double t = age - 1;
		double fade = 1 - ramp(t, 0.5, 1.3);
		int spears = (int) (radius * 5);
		for (int i = 0; i < spears; i++) {
			double a = rand(seed, i) * Math.TAU;
			double r = Math.sqrt(rand(seed, i + 100)) * radius;
			Vec3 lean = new Vec3(Math.cos(a) * 0.5, 1, Math.sin(a) * 0.5).normalize();
			double height = (1.4 + rand(seed, i + 200) * 2.2) * outExpo(t * 4);
			c.shard(ground.add(Math.cos(a) * r, height * 0.35, Math.sin(a) * r), lean, height, 0.3, i, color(0xBFEFFF, fade));
		}
		c.band(FxSurface.FLOW, ground, radius * outExpo(t * 2), 0, radius * outExpo(t * 2) + 0.8, 1.8, 32, 0, color(0xBFEFFF, fade), color(0x5A9BFF, 0));
	}
}
