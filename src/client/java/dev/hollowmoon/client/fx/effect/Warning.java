package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Brief red mark: something is about to land here. */
public record Warning(Vec3 origin) implements FxEffect {
	@Override
	public double duration() {
		return 0.8;
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double k = age / 0.8;
		c.sprite(FxSurface.BROKEN_RING, origin, 2.6 - 1.6 * k, color(0xFF4F6B, 1 - k * 0.4));
		c.sprite(FxSurface.GLOW, origin, 0.8, color(0xFF4F6B, 0.7 * k));
	}
}
