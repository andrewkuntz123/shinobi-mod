package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Spiral arms of water drag inward. */
public record Undertow(Vec3 origin, double radius, long seed) implements FxEffect {
	@Override
	public double duration() {
		return 2.2;
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double fade = ramp(age, 0, 0.3) * (1 - ramp(age, 1.8, 2.2));
		for (int arm = 0; arm < 7; arm++) {
			Vec3 prev = null;
			for (int i = 0; i <= 18; i++) {
				double k = i / 18.0;
				double r = radius * (1 - k) + 0.5;
				double a = arm * Math.TAU / 7 + k * 3.6 + age * 3.4;
				Vec3 p = origin.add(Math.cos(a) * r, 0.18 + k * k * 1.8, Math.sin(a) * r);
				if (prev != null) {
					c.beam(FxSurface.FLOW, prev, p, 0.42 * (1 - k * 0.6), 0.42 * (1 - k * 0.6), color(0x1FC7C0, fade * k), color(0x8CFFE6, fade * k));
				}
				prev = p;
			}
		}
		for (int i = 0; i < 40; i++) {
			double k = (age * 0.8 + rand(seed, i)) % 1;
			double a = rand(seed, i + 50) * Math.TAU + k * 3.6 + age * 3.4;
			double r = radius * (1 - k);
			c.sprite(FxSurface.GLOW, origin.add(Math.cos(a) * r, 0.3 + k * k * 2, Math.sin(a) * r), 0.15, color(0xE4FFF8, fade));
		}
	}
}
