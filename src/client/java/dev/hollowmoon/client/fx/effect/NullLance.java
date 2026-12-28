package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** A straight line of nothing, edged in white. */
public record NullLance(Vec3 origin, Vec3 target, long seed) implements FxEffect {
	@Override
	public double duration() {
		return 0.7;
	}

	@Override
	public void tick(double age, double before) {
		if (before == 0) {
			ScreenShake.add(target, 0.35, 20);
		}
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double k = age / 0.7;
		double fade = 1 - k * k;
		c.beam(FxSurface.FLOW, origin, target, 0.5 * (1 - k), 0.5 * (1 - k), color(0x5A2BFF, fade), color(0x8F5BFF, fade));
		c.beam(FxSurface.BEAM, origin, target, 0.09, 0.09, color(0xFFFFFF, fade), color(0xFFFFFF, fade));
		c.sprite(FxSurface.BROKEN_RING, origin, 0.7 + k, color(0xDCE4FF, fade));
		c.sprite(FxSurface.BROKEN_RING, target.add(0, 0.4, 0), 0.6 + 2.2 * outExpo(k), color(0x8F5BFF, fade));
		for (int i = 0; i < 9; i++) {
			Vec3 v = onSphere(seed, i);
			c.shard(target.add(v.x * (0.4 + k * 2), Math.abs(v.y) * (0.4 + k * 2.4), v.z * (0.4 + k * 2)), v, 0.5, 0.1, age * 8 + i, color(0xB79BFF, fade));
		}
	}
}
