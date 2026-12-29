package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** The gaze itself: clock-like rings thrown forward, slowing as they go until they hang still. */
public record Standstill(Vec3 origin, Vec3 look, long seed) implements FxEffect {
	@Override
	public double duration() {
		return 2.5;
	}

	@Override
	public void draw(FxCanvas c, double age) {
		Vec3 f = look.normalize();
		Vec3 side = Math.abs(f.y) > 0.95 ? new Vec3(1, 0, 0) : f.cross(new Vec3(0, 1, 0)).normalize();
		Vec3 up = side.cross(f);
		double fade = 1 - ramp(age, 1.7, 2.5);
		for (int i = 0; i < 6; i++) {
			double reach = (4 + i * 2.4) * outExpo(age * 1.8);
			double r = reach * 0.42 + 0.3;
			Vec3 at = origin.add(f.scale(reach));
			c.disc(FxSurface.BROKEN_RING, at, side, up, r, color(0xDFF6FF, fade * (0.6 - i * 0.06)));
			for (int tick = 0; tick < 12; tick++) {
				double a = tick * Math.TAU / 12 + i * 0.26;
				Vec3 ray = side.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
				c.beam(FxSurface.BEAM, at.add(ray.scale(r * 0.84)), at.add(ray.scale(r * 0.98)), 0.05, 0.05, color(0x5FA8D8, fade), color(0xDFF6FF, fade));
			}
		}
		for (int i = 0; i < 40; i++) {
			// Dust that stopped falling.
			double reach = 5 + rand(seed, i) * 11;
			double a = rand(seed, i + 50) * Math.TAU;
			double r = rand(seed, i + 100) * reach * 0.42;
			Vec3 p = origin.add(f.scale(reach)).add(side.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
			c.shard(p, new Vec3(0, 1, 0), 0.12, 0.05, i, color(0xDFF6FF, fade * ramp(age, 0.1, 0.4)));
		}
	}
}
