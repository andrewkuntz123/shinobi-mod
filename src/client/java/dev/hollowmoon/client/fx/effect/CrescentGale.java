package dev.hollowmoon.client.fx.effect;

import static dev.hollowmoon.client.fx.FxCanvas.color;
import static dev.hollowmoon.client.fx.FxMath.*;

import dev.hollowmoon.client.fx.*;
import net.minecraft.world.phys.Vec3;

/** Wide cutting arcs of wind, each tilted differently from the last. */
public record CrescentGale(Vec3 origin, Vec3 direction, long seed) implements FxEffect {
	private static final int MINT = 0x7CFFD0;
	private static final int SILVER = 0xE8FFF8;

	@Override
	public double duration() {
		return 1.8;
	}

	@Override
	public void draw(FxCanvas c, double age) {
		Vec3 f = direction.normalize();
		Vec3 flat = Math.abs(f.y) > 0.95 ? new Vec3(1, 0, 0) : f.cross(new Vec3(0, 1, 0)).normalize();
		Vec3 up = flat.cross(f);
		for (int wave = 0; wave < 3; wave++) {
			double t = age - wave * 0.2;
			if (t <= 0 || t > 1.2) {
				continue;
			}
			double fade = 1 - ramp(t, 0.6, 1.2);
			double roll = (wave - 1) * 0.6;
			Vec3 side = flat.scale(Math.cos(roll)).add(up.scale(Math.sin(roll)));
			for (int echo = 0; echo < 4; echo++) {
				crescent(c, origin.add(f.scale(24 * Math.max(0, t - echo * 0.035))), bow(f, side), side, 2 + 3.5 * outExpo(t * 2), fade / (1 + echo * 1.3));
			}
		}
	}

	/** Leans the blade back so its full curve is visible from behind the caster. */
	private static Vec3 bow(Vec3 f, Vec3 side) {
		return f.scale(0.35).add(side.cross(f).scale(0.94));
	}

	private static void crescent(FxCanvas c, Vec3 at, Vec3 f, Vec3 side, double size, double alpha) {
		Vec3 prevOut = null;
		Vec3 prevIn = null;
		for (int i = 0; i <= 20; i++) {
			double a = (i / 20.0 - 0.5) * 2.7;
			double thick = 0.6 * Math.cos(a / 2.7 * Math.PI);
			Vec3 ray = f.scale(Math.cos(a)).add(side.scale(Math.sin(a)));
			Vec3 out = at.add(ray.scale(size));
			Vec3 in = at.add(ray.scale(size * (1 - thick)));
			if (prevOut != null) {
				c.quad(FxSurface.FLOW, prevIn, prevOut, out, in, (i - 1) * 0.2, i * 0.2, color(MINT, alpha), color(MINT, alpha));
				c.beam(FxSurface.BEAM, prevOut, out, 0.09, 0.09, color(SILVER, alpha), color(SILVER, alpha));
			}
			prevOut = out;
			prevIn = in;
		}
	}
}
