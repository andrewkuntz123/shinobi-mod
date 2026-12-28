package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Rolling violet smoke, thick enough to vanish in. */
public record InkCloud(Vec3 origin, long seed) implements FxEffect {
	@Override
	public double duration() {
		return 4.2;
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double fade = (1 - ramp(age, 2.8, 4.2)) * ramp(age, 0, 0.12);
		double grow = outExpo(age * 1.4);
		for (int i = 0; i < 16; i++) {
			Vec3 v = onSphere(seed, i);
			double r = (1.6 + rand(seed, i + 40) * 2.8) * grow;
			double turn = age * (0.3 + rand(seed, i) * 0.4);
			double x = v.x * Math.cos(turn) - v.z * Math.sin(turn);
			double z = v.x * Math.sin(turn) + v.z * Math.cos(turn);
			Vec3 at = origin.add(x * r, 0.8 + Math.abs(v.y) * r * 0.7, z * r);
			c.sprite(FxSurface.GLOW, at, 1.7 + rand(seed, i + 80), color(0x3A2A8C, fade * 0.55));
			c.sprite(FxSurface.BROKEN_RING, at, 0.7 + 0.5 * rand(seed, i + 90), color(0x7A6BE0, fade * 0.3));
		}
		c.band(FxSurface.FLOW, origin, 4.6 * grow, 0, 4.1 * grow, 2.6, 30, age * 0.6, color(0x5A4BC0, fade * 0.7), color(0x3A2A8C, 0));
	}
}
