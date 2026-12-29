package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import dev.hollowmoon.jutsu.Sign;
import net.minecraft.world.phys.Vec3;

/** A contract being signed (the ring closes) or a beast going home (the ring opens and scatters). */
public record SealMark(Vec3 origin, boolean leaving, long seed) implements FxEffect {
	@Override
	public double duration() {
		return 1.6;
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double fade = 1 - ramp(age, 0.7, 1.6);
		double size = leaving ? 1 + 4 * outExpo(age * 1.5) : 4.5 - 3 * outExpo(age * 1.5);
		Vec3 at = leaving ? origin : origin.add(0, 1.1, 0);
		c.sprite(FxSurface.BROKEN_RING, at, size, color(0xFFD27A, fade));
		c.sprite(FxSurface.GLOW, at, size * 0.9, color(0xDCE4FF, fade * 0.6));
		for (Sign sign : Sign.values()) {
			double a = sign.ordinal() * Math.TAU / 6 + age * (leaving ? 1 : 3);
			c.glyph(sign, at.add(Math.cos(a) * size * 0.8, leaving ? age : 0, Math.sin(a) * size * 0.8), 0.34, 0.04, color(sign.color, fade));
		}
		for (int i = 0; i < 20; i++) {
			Vec3 way = onSphere(seed, i);
			c.shard(at.add(way.scale(size * 0.7)), way, 0.22, 0.08, age * 6 + i, color(0xDCE4FF, fade));
		}
	}
}
