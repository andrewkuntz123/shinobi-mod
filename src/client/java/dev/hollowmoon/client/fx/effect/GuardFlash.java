package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** A crescent plate that catches a hit, or shatters when chakra runs out. */
public record GuardFlash(Vec3 origin, Vec3 facing, boolean broken, long seed) implements FxEffect {
	@Override
	public double duration() {
		return broken ? 0.8 : 0.45;
	}

	@Override
	public void draw(FxCanvas c, double age) {
		double k = age / duration();
		double fade = 1 - k * k;
		int tint = broken ? 0xFF4F6B : 0x9FD8FF;
		Vec3 side = new Vec3(-facing.z, 0, facing.x).normalize();
		Vec3 up = side.cross(facing).normalize();
		double size = 0.9 + 0.7 * outExpo(k * 2);
		c.disc(FxSurface.BROKEN_RING, origin, side, up, size, color(tint, fade));
		c.disc(FxSurface.GLOW, origin, side, up, size * 0.9, color(tint, fade * 0.5));
		for (int i = 0; i < (broken ? 22 : 10); i++) {
			double a = rand(seed, i) * Math.TAU;
			Vec3 v = side.scale(Math.cos(a)).add(up.scale(Math.sin(a))).add(facing.scale(0.5));
			Vec3 p = origin.add(v.scale(0.4 + k * (broken ? 2.6 : 1.4)));
			if (broken) {
				c.shard(p, v, 0.3, 0.09, age * 12 + i, color(tint, fade));
			} else {
				c.beam(FxSurface.BEAM, p, p.add(v.scale(0.35)), 0.04, 0, color(0xFFFFFF, fade), color(tint, 0));
			}
		}
	}
}
