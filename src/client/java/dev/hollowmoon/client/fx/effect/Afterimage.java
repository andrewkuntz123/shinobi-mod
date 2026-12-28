package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** The struck image tears upward into strips of light. */
public record Afterimage(Vec3 origin, Vec3 facing, long seed) implements FxEffect {
	@Override
	public double duration() {
		return 1.1;
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double fade = 1 - ramp(age, 0.15, 1.1);
		Vec3 flat = facing.multiply(1, 0, 1).lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : facing.multiply(1, 0, 1).normalize();
		for (int i = 0; i < 3; i++) {
			Vec3 drift = onSphere(seed, i).multiply(0.5, 0, 0.5).scale(age);
			Silhouette.draw(c, origin.add(drift), flat, age, age * (0.5 + i * 0.4), 0x5A4BFF, 0xDCE4FF, fade * (0.9 - i * 0.25));
		}
		c.sprite(FxSurface.BROKEN_RING, origin.add(0, 1, 0), 0.6 + 2.4 * outExpo(age * 2), color(0xDCE4FF, fade));
		for (int i = 0; i < 14; i++) {
			Vec3 p = origin.add(0, 1, 0).add(onSphere(seed, i + 9).scale(0.5 + age * 2));
			c.beam(FxSurface.BEAM, p, p.add(0, 0.5, 0), 0.05, 0, color(0x8F80FF, fade), color(0xDCE4FF, 0));
		}
	}
}
