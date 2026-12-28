package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Two figures rise from pools of ink-light and hold until they fray apart. */
public record InkDoublesFx(Vec3 origin, Vec3 facing, long seed) implements FxEffect {
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);

	@Override
	public double duration() {
		return 10;
	}

	@Override
	public void draw(FxCanvas c, double age) {
		Vec3 flat = facing.multiply(1, 0, 1).normalize();
		Vec3 side = new Vec3(-flat.z, 0, flat.x).scale(2.6);
		double rise = outExpo(age * 1.5);
		double fade = 1 - ramp(age, 9, 10);
		double flicker = 0.85 + 0.15 * Math.sin(age * 9);
		for (int s = -1; s <= 1; s += 2) {
			Vec3 feet = origin.add(side.scale(s));
			c.disc(FxSurface.BROKEN_RING, feet.add(0, 0.06, 0), X, Z, 1.1 + 0.8 * (1 - rise), color(0xDCE4FF, fade * 0.8));
			c.disc(FxSurface.GLOW, feet.add(0, 0.05, 0), X, Z, 1.3, color(0x4A3BFF, fade * 0.7));
			Silhouette.draw(c, feet.add(0, (rise - 1) * 1.2, 0), flat, age + s, 0, 0x6A5BFF, 0xDCE4FF, fade * rise * flicker);
			for (int i = 0; i < 10; i++) {
				double life = (age * 0.5 + rand(seed + s, i)) % 1;
				double a = rand(seed, i + 40) * Math.TAU;
				c.sprite(FxSurface.GLOW, feet.add(Math.cos(a) * 0.5, life * 2.4, Math.sin(a) * 0.5), 0.09, color(0x8F80FF, (1 - life) * fade));
			}
		}
	}
}
